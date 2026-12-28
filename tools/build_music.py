#!/usr/bin/env python3
"""Composes Painter's music loops into painter-game/src/main/resources/assets/music/.

  menu.ogg               calm: soft pads and a plucked melody, 80 bpm
  arena.ogg              driving: pumping bass, marimba sixteenths, four-on-the-floor, 140 bpm
  boss_grid_master.ogg   rigid square-wave sequencer, A minor, 150 bpm
  boss_stamp_baron.ogg   heavy stomping brass march, E phrygian, 136 bpm
  boss_dot_queen.ogg     bouncy bells raining dots, D harmonic minor, 160 bpm
  boss_tide_keeper.ogg   rolling waves in 12/8, B minor
  boss_smudger.ogg       grimy driven bass and a smeared, gliding lead, C minor, 150 bpm
  boss_bloom_thief.ogg   sneaky chromatic heist at drum-and-bass speed, G minor, 172 bpm
  boss_critic.ogg        the finale: organ, double kicks and a key change, C minor, 176 bpm

Everything is made from sine partials and noise (our own, no licence questions) and loops
seamlessly: the tail that rings past the last bar is folded back onto the start.

    python3 tools/build_music.py            # needs numpy, scipy and ffmpeg
    python3 tools/build_music.py critic     # only the tracks whose name contains "critic"
"""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np
from scipy.signal import butter, lfilter

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "painter-game", "src", "main", "resources", "assets", "music")
RNG = np.random.default_rng(5)


def midi(n):
    return 440.0 * 2 ** ((n - 69) / 12)


def note(freq, seconds, partials, attack, decay, vibrato=0.0):
    t = np.arange(int(RATE * seconds)) / RATE
    f = freq * (1 + vibrato * np.sin(2 * np.pi * 5 * t))
    phase = 2 * np.pi * np.cumsum(f) / RATE
    x = sum(a * np.sin(k * phase) for k, a in partials if k * freq < 18000)
    e = np.clip(t / attack, 0, 1) * np.exp(-t / decay)
    return x * e


def tone(freq, seconds, partials, attack=0.004, release=0.04, decay=None, glide=None, detune=0.0):
    """A held note: attack, an optional decay, then a short release after `seconds`.
    `glide` slides in from that frequency; `detune` adds a second, slightly sharp voice."""
    n = int(RATE * (seconds + release))
    t = np.arange(n) / RATE
    f = np.full(n, float(freq))
    if glide:
        f = freq * (glide / freq) ** np.exp(-t / 0.035)
    x = np.zeros(n)
    for d in ([0.0, detune] if detune else [0.0]):
        phase = 2 * np.pi * np.cumsum(f * (1 + d)) / RATE + RNG.uniform(0, 6.28)
        x += sum(a * np.sin(k * phase) for k, a in partials if k * freq < 18000)
    e = np.clip(t / attack, 0, 1)
    if decay:
        e = e * np.exp(-t / decay)
    e = e * np.clip((seconds + release - t) / release, 0, 1)
    return x * e


def low(x, hz):
    b, a = butter(2, hz / (RATE / 2), btype="low")
    return lfilter(b, a, x)


def high(x, hz):
    b, a = butter(2, hz / (RATE / 2), btype="high")
    return lfilter(b, a, x)


def band(x, lo, hi):
    return low(high(x, lo), hi)


def drive(x, amount):
    return np.tanh(x * amount) / np.tanh(amount)


def noise(seconds):
    return RNG.uniform(-1, 1, int(RATE * seconds))


class Key:
    """Scale degrees to midi notes: 0 is the root, 7 the octave; "3#" and "3b" bend by a semitone."""
    MODES = {
        "major": [0, 2, 4, 5, 7, 9, 11],
        "minor": [0, 2, 3, 5, 7, 8, 10],
        "harmonic": [0, 2, 3, 5, 7, 8, 11],
        "phrygian": [0, 1, 3, 5, 7, 8, 10],
    }

    def __init__(self, root, mode):
        self.root = root
        self.steps = self.MODES[mode]

    def __call__(self, d):
        bend = 0
        if isinstance(d, str):
            bend = d.count("#") - d.count("b")
            d = int(d.rstrip("#b"))
        return self.root + self.steps[d % 7] + 12 * (d // 7) + bend

    def triad(self, d):
        return [self(d), self(d + 2), self(d + 4)]


class Track:
    """Notes go onto named buses, so each bus can be filtered or pumped as a whole."""

    def __init__(self, bpm, bars, beats=4):
        self.beat = 60 / bpm
        self.bar = beats
        self.bars = bars
        self.length = int(RATE * self.beat * beats * bars)
        self.bufs = {}

    def put(self, beat, x, gain=1.0, bus="main"):
        buf = self.bufs.setdefault(bus, np.zeros(self.length + RATE * 4))
        i = int(RATE * self.beat * beat)
        x = x[: len(buf) - i]
        buf[i:i + len(x)] += x * gain

    def steps(self, bar, pattern, sound, gain, bus="drums"):
        """A drum line: one character per step of the bar, "x" a hit, "X" an accent, "." nothing."""
        step = self.bar / len(pattern)
        for k, c in enumerate(pattern):
            if c in "xX":
                self.put(bar * self.bar + k * step, sound, gain * (1.35 if c == "X" else 1.0), bus)

    def melody(self, bar, text, step, key, inst, gain, bus="lead"):
        """A line in scale degrees: one token per step, "." holds the note before, "-" rests."""
        notes = []
        for k, tok in enumerate(text.replace("|", " ").split()):
            if tok == ".":
                if notes and notes[-1][3]:
                    notes[-1][2] += 1
            elif tok == "-":
                if notes:
                    notes[-1][3] = False
            else:
                notes.append([k, key(tok), 1, True])
        for pos, m, length, _ in notes:
            self.put(bar * self.bar + pos * step, inst(m, length * step * self.beat), gain, bus)

    def pump(self, x, depth=0.6, every=1.0):
        """Ducks a bus on every beat, like a sidechain to the kick."""
        t = np.arange(len(x)) / RATE
        phase = np.mod(t, self.beat * every)
        return x * (1 - depth * np.exp(-phase / 0.09))

    def loop(self, fx=None):
        fx = fx or {}
        out = np.zeros(self.length)
        for bus, buf in self.bufs.items():
            y = fx[bus](buf) if bus in fx else buf
            out += y[: self.length]
            tail = y[self.length:]
            out[: len(tail)] += tail
        return out


def master(x, heat=1.5):
    """Gentle soft clipping so the drums do not set the level of everything else."""
    return np.tanh(x / np.max(np.abs(x)) * heat)


def save(name, x, peak=0.7):
    m = np.max(np.abs(x)) or 1
    pcm = (x / m * peak * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4",
                    os.path.join(OUT, name + ".ogg")], check=True)
    os.unlink(tmp)


# --- instruments ---------------------------------------------------------------------------------

PLUCK = ((1, 1.0), (2, 0.35), (3, 0.12), (4, 0.05))
MARIMBA = ((1, 1.0), (4, 0.25), (9.9, 0.05))
PAD = ((1, 1.0), (2, 0.2), (3, 0.08))
BASS = ((1, 1.0), (2, 0.45), (3, 0.15))
SAW = tuple((k, 1 / k) for k in range(1, 16))
SQUARE = tuple((k, 1 / k) for k in range(1, 16, 2))
BELL = ((1, 1.0), (2.76, 0.45), (5.4, 0.2), (8.93, 0.08))
ORGAN = ((0.5, 0.5), (1, 1.0), (2, 0.7), (3, 0.45), (4, 0.3), (6, 0.2), (8, 0.12))


def kick(f0=150, f1=48, decay=0.14):
    t = np.arange(int(RATE * 0.4)) / RATE
    f = f1 + (f0 - f1) * np.exp(-t / 0.025)
    body = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / decay)
    click = high(noise(0.4), 3000) * np.exp(-t / 0.004) * 0.3
    return body + click


def snare(hz=185, decay=0.12):
    t = np.arange(int(RATE * 0.5)) / RATE
    return band(noise(0.5), 1200, 8000) * np.exp(-t / decay) + 0.5 * np.sin(2 * np.pi * hz * t) * np.exp(-t / 0.04)


def clap():
    t = np.arange(int(RATE * 0.4)) / RATE
    env = np.exp(-t / 0.11) + sum(np.exp(-np.clip(t - o, 0, None) / 0.006) * (t >= o) for o in (0, 0.011, 0.022))
    return band(noise(0.4), 900, 3500) * env * 0.6


def hat(decay=0.025):
    t = np.arange(int(RATE * max(0.1, decay * 6))) / RATE
    return high(RNG.uniform(-1, 1, len(t)), 7000) * np.exp(-t / decay)


def tom(hz):
    t = np.arange(int(RATE * 0.5)) / RATE
    f = hz * (1 + 0.6 * np.exp(-t / 0.04))
    return np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / 0.2)


def crash():
    t = np.arange(int(RATE * 2.2)) / RATE
    return high(noise(2.2), 4000) * np.exp(-t / 0.8)


def rim():
    t = np.arange(int(RATE * 0.1)) / RATE
    return (np.sin(2 * np.pi * 820 * t) + 0.6 * high(noise(0.1), 2000)) * np.exp(-t / 0.012)


def swell(seconds, lo=300, hi=3000):
    """A rising rush of noise, for the bar before a new section."""
    t = np.arange(int(RATE * seconds)) / RATE
    return band(noise(seconds), lo, hi) * (t / seconds) ** 2


KICK, SNARE, CLAP, HAT, OPEN_HAT, CRASH, RIM = kick(), snare(), clap(), hat(), hat(0.12), crash(), rim()


def roll(t, bar, sound=SNARE, gain=0.5, start=2):
    """A snare roll from beat `start` to the bar's end, getting louder."""
    n = int((t.bar - start) * 4)
    for k in range(n):
        t.put(bar * t.bar + start + k / 4, sound, gain * (0.4 + 0.6 * k / n), "drums")


# --- the old arena and the menu -------------------------------------------------------------------

# I - vi - IV - V in C major, each chord as midi notes
CHORDS = [[60, 64, 67], [57, 60, 64], [53, 57, 60], [55, 59, 62]]


def menu():
    bars = 16
    t = Track(80, bars)
    melody = [72, 76, 74, 72, 69, 71, 72, 74, 77, 76, 74, 72, 71, 72, 74, 79]
    for bar in range(bars):
        chord = CHORDS[bar % 4]
        for n in chord:
            t.put(bar * 4, note(midi(n), t.beat * 4.5, PAD, 0.4, 2.2, vibrato=0.002), 0.11)
        t.put(bar * 4, note(midi(chord[0] - 12), t.beat * 4, BASS, 0.02, 1.2), 0.25)
        for k in range(4):
            if (bar + k) % 3 != 2:
                m = melody[(bar * 4 + k) % len(melody)] - (12 if bar % 8 >= 4 else 0)
                t.put(bar * 4 + k, note(midi(m), t.beat * 2, PLUCK, 0.005, 0.45), 0.22)
    return low(t.loop(), 6000)


# --- the arena ------------------------------------------------------------------------------------

def arena():
    """Am F C G at 140: the marimba of the old loop, now over a pumping bass and a dance beat."""
    bars = 32
    t = Track(140, bars)
    key = Key(57, "minor")
    prog = [0, 5, 2, 6]
    hook = ["4 - 4 - 2 . 4 - | 7 . . 6 . . 4 . ", "5 - 5 - 4 . 2 . | 4 . . . - - 2 3 ",
            "4 - 4 - 2 . 4 - | 7 . . 6 . . 9 . ", "8 . 7 . 6 . 4 . | 4 . . . . . - - "]
    for bar in range(bars):
        b = bar % 16
        chord = key.triad(prog[bar % 4])
        root = chord[0] - 24
        # pumping offbeat bass and a root on every beat
        for k in range(8):
            n = root + (12 if k % 2 else 0)
            t.put(bar * 4 + k * 0.5, tone(midi(n), t.beat * 0.42, SAW, release=0.03), 0.22, "bass")
        # marimba sixteenths, up and down the chord
        arp = chord + [chord[0] + 12, chord[2], chord[1]]
        for k in range(16):
            if bar < 2 and k % 2:
                continue
            n = arp[k % len(arp)] + (12 if b >= 8 and k % 4 == 2 else 0)
            t.put(bar * 4 + k * 0.25, note(midi(n + 12), t.beat * 0.5, MARIMBA, 0.002, 0.13), 0.14, "keys")
        # chords on the off beats
        for k in (0.5, 1.5, 2.5, 3.5):
            for n in chord:
                t.put(bar * 4 + k, tone(midi(n), t.beat * 0.22, PAD, release=0.05), 0.05, "keys")
        # the hook over the second half of each eight bars
        if b % 8 >= 4 and b % 2 == 0 and (bar >= 16 or b < 8):
            t.melody(bar, hook[(b // 2) % 4 if bar >= 16 else (b // 2) % 2], 0.5, Key(69, "minor"),
                     lambda m, s: tone(midi(m), s, SQUARE, release=0.06, decay=0.6, detune=0.004), 0.09)
        # drums
        t.steps(bar, "x...x...x...x...", KICK, 0.55)
        t.steps(bar, "....x.......x...", CLAP, 0.4)
        t.steps(bar, "..x...x...x...x.", OPEN_HAT, 0.07)
        if bar >= 8:
            t.steps(bar, "xxXxxxXxxxXxxxXx", HAT, 0.05)
        if b == 15:
            roll(t, bar)
            t.put(bar * 4, swell(t.beat * 4), 0.12, "fx")
        if b == 0:
            t.put(bar * 4, CRASH, 0.18, "drums")
    return t.loop({"bass": lambda x: t.pump(low(drive(x, 2), 700), 0.55),
                   "keys": lambda x: t.pump(x, 0.35), "lead": lambda x: low(x, 4500)})


# --- the bosses -----------------------------------------------------------------------------------

def grid_master():
    """Precise and mechanical: a square-wave sequencer locked to the grid, a trance pulse."""
    bars = 32
    t = Track(150, bars)
    key = Key(57, "minor")
    prog = [0, 0, 5, 5, 2, 2, 6, 6]
    seq = [0, 2, 1, 2, 3, 2, 1, 2, 0, 2, 1, 3, 2, 1, 0, 2]
    lead = ["4 . 4 2 4 . 7 . | 6 . 4 . 2 . 1 . ", "2 . 2 0 2 . 5 . | 4 . . . 6 . 7 . ",
            "9 . 9 7 9 . 11 . | 10 . 9 . 7 . 6 . ", "7 . 6 . 4 . 2 . | 4 . . . . . . . "]
    for bar in range(bars):
        b = bar % 16
        chord = key.triad(prog[bar % 8])
        tones = chord + [chord[0] + 12]
        for k in range(16):
            n = tones[seq[k]] + (12 if bar >= 16 and k % 8 == 7 else 0)
            t.put(bar * 4 + k * 0.25, tone(midi(n), t.beat * 0.18, SQUARE, release=0.02), 0.1, "seq")
        root = chord[0] - 24
        for k in range(4):
            t.put(bar * 4 + k + 0.5, tone(midi(root), t.beat * 0.4, SAW, release=0.03), 0.3, "bass")
            t.put(bar * 4 + k, tone(midi(root - 12), t.beat * 0.3, BASS, release=0.03), 0.3, "bass")
        if bar >= 16 and bar % 2 == 0:
            t.melody(bar, lead[(bar // 2) % 4], 0.5, Key(69, "minor"),
                     lambda m, s: tone(midi(m), s, SQUARE, release=0.04, detune=0.006), 0.1)
        # a blip on each grid line
        t.put(bar * 4, note(1760, 0.08, ((1, 1),), 0.001, 0.02), 0.08, "fx")
        t.steps(bar, "x...x...x...x...", KICK, 0.6)
        t.steps(bar, "....x.......x...", CLAP, 0.4)
        t.steps(bar, "..x...x...x...x.", OPEN_HAT, 0.08)
        t.steps(bar, "xxxxXxxxxxxxXxxx", HAT, 0.045 if bar < 8 else 0.065)
        if b == 15:
            t.steps(bar, "........xxxxxxxx", SNARE, 0.35)
            t.put(bar * 4, swell(t.beat * 4), 0.14, "fx")
        if b == 0:
            t.put(bar * 4, CRASH, 0.2, "drums")
    sweep = lambda x: low(x, 1200) * 0.6 + low(x, 3200) * (0.4 + 0.4 * np.sin(np.arange(len(x)) / RATE * 0.4) ** 2)
    return t.loop({"seq": lambda x: t.pump(sweep(x), 0.6), "bass": lambda x: t.pump(low(x, 600), 0.4),
                   "lead": lambda x: low(x, 5000)})


def stamp_baron():
    """Heavy and pompous: a stomping march, brass stabs on every stamp, a phrygian swagger."""
    bars = 32
    t = Track(136, bars)
    key = Key(52, "phrygian")
    prog = [0, 1, 0, 6]
    stamp = "x..x..x.x...x..."
    lead = ["7 . . . 8 . . . 7 . 6 . 5 . 4 . ", "5 . . . 4 . 3 . 4 . . . . . . . ",
            "7 . . . 8 . . . 9 . 8 . 7 . 8 . ", "7 . . . . . . . 4 . 5 . 6 . 7 . "]
    for bar in range(bars):
        b = bar % 16
        chord = key.triad(prog[bar % 4])
        if prog[bar % 4] == 0:
            chord[1] += 1  # the major tonic of phrygian dominant
        brass = lambda m, s: tone(midi(m), s, SAW, attack=0.02, release=0.08, decay=0.35, detune=0.005)
        for k, c in enumerate(stamp):
            if c == "x":
                for n in chord + [chord[0] + 12]:
                    t.put(bar * 4 + k * 0.25, brass(n, t.beat * 0.4), 0.07, "brass")
                t.put(bar * 4 + k * 0.25, CLAP, 0.22, "drums")
        root = chord[0] - 24
        for k in range(8):
            n = root + (12 if k % 2 else 0)
            t.put(bar * 4 + k * 0.5, tone(midi(n), t.beat * 0.4, SAW, release=0.03), 0.28, "bass")
        if bar >= 16 or b >= 8:
            t.melody(bar, lead[bar % 4], 0.25, Key(64, "phrygian"), brass, 0.12)
        t.steps(bar, "x...x...x...x...", kick(110, 40, 0.22), 0.7)
        t.steps(bar, "....X.......X...", snare(160, 0.2), 0.45)
        t.steps(bar, "x.x.x.x.x.x.x.x.", HAT, 0.04)
        if b % 4 == 3:
            for k, hz in enumerate([160, 160, 120, 120, 90, 90, 70, 70]):
                t.put(bar * 4 + 2 + k * 0.25, tom(hz), 0.35, "drums")
        if b % 8 == 0:
            t.put(bar * 4, CRASH, 0.22, "drums")
            t.put(bar * 4, tom(45), 0.6, "drums")
    return t.loop({"brass": lambda x: low(x, 2400), "bass": lambda x: low(drive(x, 2.5), 500),
                   "lead": lambda x: low(x, 3500)})


def dot_queen():
    """Bouncy and regal: bells rain staccato dots, a harpsichord twirls, the bass hops octaves."""
    bars = 32
    t = Track(160, bars)
    key = Key(62, "harmonic")
    prog = [0, 3, 4, 0, 5, 3, 4, 4]
    rng = np.random.default_rng(11)
    lead = ["0 1 2 3 4 . 2 . 4 . 7 . 6 . 4 . ", "5 . 3 . 6 . 4 . 4 3 2 1 2 . . . ",
            "7 8 9 8 7 . 4 . 5 . 7 . 6 . 4 . ", "3 . 2 . 1 . 4 . 0 . . . - - - - "]
    for bar in range(bars):
        b = bar % 16
        chord = key.triad(prog[bar % 8])
        # dots: chord tones at random sixteenths, high and short
        for k in range(16):
            if rng.random() < (0.45 if bar >= 8 else 0.3):
                n = chord[rng.integers(3)] + 12 * (1 + rng.integers(2))
                t.put(bar * 4 + k * 0.25, note(midi(n), 0.3, BELL, 0.001, 0.07), 0.06 + 0.06 * rng.random(), "dots")
        # harpsichord eighths
        arp = [chord[0], chord[2], chord[1] + 12, chord[2]]
        for k in range(8):
            t.put(bar * 4 + k * 0.5, note(midi(arp[k % 4]), t.beat * 0.5, SAW[:8], 0.001, 0.09), 0.08, "keys")
        root = chord[0] - 24
        for k in range(8):
            t.put(bar * 4 + k * 0.5, tone(midi(root + 12 * (k % 2)), t.beat * 0.25, BASS, release=0.02), 0.35, "bass")
        if bar >= 16 and bar % 2 == 0:
            t.melody(bar, lead[(bar // 2) % 4], 0.25, Key(74, "harmonic"),
                     lambda m, s: note(midi(m), s + 0.1, PLUCK, 0.002, 0.15), 0.22)
        t.steps(bar, "x.....x.x.......", KICK, 0.55)
        t.steps(bar, "....x.......x...", SNARE, 0.35)
        t.steps(bar, "x.xxx.xxx.xxx.xx", HAT, 0.05)
        t.steps(bar, "..x...x...x...x.", RIM, 0.08)
        if b == 15:
            roll(t, bar, start=3)
        if b == 0:
            t.put(bar * 4, CRASH, 0.2, "drums")
    return t.loop({"bass": lambda x: low(x, 900), "keys": lambda x: low(x, 3500), "dots": lambda x: low(x, 9000)})


def tide_keeper():
    """Rolling and swelling: everything in triplets, arpeggios rise and fall like waves."""
    bars = 32
    t = Track(100, bars)  # a beat is a dotted quarter: twelve eighths to the bar
    key = Key(59, "minor")
    prog = [0, 5, 2, 6]
    lead = ["4 . . . . 2 3 . . 4 . . | 7 . . . . . 6 . . 4 . . ", "5 . . . . 4 2 . . . . . | 4 . . . . . . . . - - - "]
    for bar in range(bars):
        b = bar % 16
        chord = key.triad(prog[bar % 4])
        wave = chord + [chord[0] + 12, chord[1] + 12, chord[2] + 12]
        for k in range(12):
            i = k if k < 6 else 11 - k
            g = 0.06 + 0.07 * np.sin(np.pi * k / 12)
            t.put(bar * 4 + k / 3, note(midi(wave[i] + 12), t.beat * 0.5, MARIMBA, 0.002, 0.18), g, "keys")
        for n in chord:
            t.put(bar * 4, tone(midi(n), t.beat * 4, PAD, attack=t.beat * 2, release=0.4, detune=0.003), 0.06, "pad")
        root = chord[0] - 24
        for pos in (0, 1, 5 / 3, 2, 3, 11 / 3):
            n = root + (12 if pos in (1, 3) else 0)
            t.put(bar * 4 + pos, tone(midi(n), t.beat * 0.3, SAW, release=0.03), 0.28, "bass")
        if bar >= 8 and bar % 2 == 0:
            t.melody(bar, lead[(bar // 2) % 2], 1 / 3, Key(71, "minor"),
                     lambda m, s: tone(midi(m), s, SQUARE[:4], attack=0.02, release=0.1), 0.11)
        if bar % 2 == 0:
            t.put(bar * 4 + 4, swell(t.beat * 4, 200, 1500), 0.08, "fx")
        t.steps(bar, "x.....x..x..x.....x..x..", KICK, 0.6)
        t.steps(bar, "......x...........x.....", SNARE, 0.4)
        t.steps(bar, "xxXxxXxxXxxXxxXxxXxxXxxX", HAT, 0.045)
        if b % 4 == 3:
            for k, hz in enumerate([150, 150, 150, 110, 110, 110, 80, 80, 80]):
                t.put(bar * 4 + 1 + k / 3, tom(hz), 0.3, "drums")
        if b % 8 == 0:
            t.put(bar * 4, CRASH, 0.22, "drums")
    return t.loop({"bass": lambda x: low(drive(x, 1.5), 650), "pad": lambda x: low(x, 2000),
                   "lead": lambda x: low(x, 4000)})


def smudger():
    """Grimy: a driven bass whose filter wobbles, a broken beat and a lead that smears between notes."""
    bars = 32
    t = Track(150, bars)
    key = Key(48, "harmonic")
    prog = [0, 5, 3, 4]
    groove = "x.xx.x.xx.x.x.xx"
    lead = [(0, 7), (1.5, 9), (2.5, 8), (4, 7), (6, 4), (7, 3), (8, 7), (9.5, 10), (10.5, 9), (12, 7),
            (13, 11), (14, 10), (14.5, 9), (15, 7)]
    lead_key = Key(60, "harmonic")
    for bar in range(bars):
        b = bar % 16
        chord = key.triad(prog[bar % 4])
        root = chord[0] - 12
        for k, c in enumerate(groove):
            if c == "x":
                n = root + (12 if k in (3, 11) else 0) + (7 if k == 14 else 0)
                x = tone(midi(n), t.beat * 0.22, SAW, release=0.02, detune=0.01)
                cutoff = 300 + 1800 * (0.5 + 0.5 * np.sin(2 * np.pi * (bar * 16 + k) / 6))
                t.put(bar * 4 + k * 0.25, low(x, cutoff), 0.32, "bass")
        for n in chord:
            t.put(bar * 4, tone(midi(n + 12), t.beat * 3.8, SAW, attack=0.3, release=0.2, detune=0.007), 0.025, "pad")
        if bar >= 8 and bar % 4 == 0:
            prev = None
            for i, (pos, d) in enumerate(lead):
                end = lead[i + 1][0] if i + 1 < len(lead) else 16
                m = lead_key(d)
                t.put(bar * 4 + pos, tone(midi(m), (end - pos) * t.beat * 0.95, SAW, attack=0.01, release=0.08,
                                         glide=midi(prev) if prev else None, detune=0.008), 0.08, "lead")
                prev = m
        t.steps(bar, "x.....x...x.....", KICK, 0.65)
        t.steps(bar, "....x.......x..x", SNARE, 0.42)
        t.steps(bar, "x.x.x.xxx.x.x.xx", HAT, 0.05)
        t.steps(bar, ".......x.......x", hat(0.01), 0.1)
        if bar % 4 == 3:
            t.put(bar * 4 + 2, swell(t.beat * 2, 150, 900), 0.1, "fx")
        if b == 15:
            roll(t, bar)
        if b == 0:
            t.put(bar * 4, CRASH, 0.2, "drums")
    return t.loop({"bass": lambda x: t.pump(drive(x, 4) * 0.6, 0.3), "lead": lambda x: low(drive(x, 1.6), 3000),
                   "pad": lambda x: low(x, 1500)})


def bloom_thief():
    """Sneaky and quick: a chromatic tiptoe over a drum-and-bass break."""
    bars = 32
    t = Track(172, bars)
    key = Key(55, "harmonic")
    prog = [0, 5, 3, 4]
    walk = {0: ["0", "1", "1#", "2"], 5: ["5", "4", "3", "3#"], 3: ["3", "4", "4#", "5"], 4: ["4", "3#", "3", "2#"]}
    sneak = ["4 - 3# - 4 - - 6 | - 4 - 3# 3 - 2 - ", "0 - 1 - 2 - - 4 | 4b - - 3 - - 2# - ",
             "7 - 6# - 7 - - 9 | - 7 - 6 5 - 4 - ", "4 - 3 - 2 - 1# - | 2 . . . - - - - "]
    pizz = lambda m, s: note(midi(m), s + 0.15, PLUCK, 0.002, 0.08)
    for bar in range(bars):
        b = bar % 16
        d = prog[bar % 4]
        chord = key.triad(d)
        for k, step in enumerate(walk[d]):
            t.put(bar * 4 + k, note(midi(key(step) - 24), t.beat, BASS, 0.004, 0.25), 0.45, "bass")
        if bar >= 4:
            for k in (1.5, 3.5):
                for n in chord:
                    t.put(bar * 4 + k, tone(midi(n), t.beat * 0.15, ORGAN, release=0.03), 0.03, "keys")
        if bar >= 8 and bar % 2 == 0:
            t.melody(bar, sneak[(bar // 2) % 4], 0.25, Key(67, "harmonic"), pizz, 0.2)
        for k in range(4):
            if (bar + k) % 2:
                t.put(bar * 4 + k + 0.75, note(midi(chord[k % 3] + 24), 0.25, BELL, 0.001, 0.05), 0.05, "keys")
        t.steps(bar, "x.........x.....", KICK, 0.6)
        t.steps(bar, "....X.......X...", SNARE, 0.45)
        t.steps(bar, ".......x.x......", snare(200, 0.04), 0.12)
        t.steps(bar, "x.x.x.x.x.x.x.x.", HAT, 0.055)
        t.steps(bar, ".x...x...x...x.x", RIM, 0.05)
        if b == 15:
            roll(t, bar, start=3)
        if b == 0:
            t.put(bar * 4, CRASH, 0.18, "drums")
    return t.loop({"bass": lambda x: low(x, 1100), "keys": lambda x: low(x, 5000)})


def critic():
    """The finale: pulsing organ, an epic lead, double kicks, and the second half a step higher."""
    bars = 32
    t = Track(176, bars)
    prog = [0, 5, 2, 6, 0, 5, 3, 4]
    theme = ["0 . . . 2 . 4 . | 7 . . . 6 . 4 . ", "5 . . . 4 . 2 . | 4 . . . . . 3 . ",
             "0 . . . 2 . 4 . | 9 . . . 8 . 7 . ", "8 . 7 . 5 . 4 . | 4 . . . . . . . "]
    for bar in range(bars):
        b = bar % 16
        up = 2 if bar >= 16 else 0
        key = Key(48 + up, "harmonic")
        chord = key.triad(prog[bar % 8])
        for k in range(8):
            for n in chord:
                t.put(bar * 4 + k * 0.5, tone(midi(n + 12), t.beat * 0.4, ORGAN, release=0.03), 0.04, "organ")
        root = chord[0] - 12
        for k in range(8):
            t.put(bar * 4 + k * 0.5, tone(midi(root + (12 if k % 4 == 3 else 0)), t.beat * 0.4, SAW, release=0.03), 0.3, "bass")
        if bar % 2 == 0 and (bar >= 4):
            t.melody(bar, theme[(bar // 2) % 4], 0.5, Key(72 + up, "harmonic"),
                     lambda m, s: tone(midi(m), s, SAW, attack=0.01, release=0.1, detune=0.006), 0.1)
        if bar >= 16:
            t.steps(bar, "x.x.x.x.x.x.x.x.", KICK, 0.5)
        else:
            t.steps(bar, "x...x...x...x...", KICK, 0.6)
        t.steps(bar, "....X.......X...", SNARE, 0.45)
        t.steps(bar, "x.x.x.x.x.x.x.x.", hat(0.06), 0.045)
        if b % 4 == 0:
            t.put(bar * 4, CRASH, 0.22, "drums")
        if b % 8 == 7:
            roll(t, bar, start=2)
            if b == 15:
                t.put(bar * 4, swell(t.beat * 4, 400, 4000), 0.15, "fx")
    return t.loop({"organ": lambda x: t.pump(low(x, 3000), 0.35, 0.5), "bass": lambda x: low(drive(x, 2), 700),
                   "lead": lambda x: low(drive(x, 1.4), 4200)})


# peaks chosen so every loop but the menu sits near -16 LUFS
TRACKS = {
    "menu": (menu, 0.55, None),
    "arena": (arena, 0.49, 1.4),
    "boss_grid_master": (grid_master, 0.62, 1.5),
    "boss_stamp_baron": (stamp_baron, 0.6, 1.5),
    "boss_dot_queen": (dot_queen, 0.67, 1.5),
    "boss_tide_keeper": (tide_keeper, 0.62, 1.5),
    "boss_smudger": (smudger, 0.57, 1.6),
    "boss_bloom_thief": (bloom_thief, 0.76, 1.5),
    "boss_critic": (critic, 0.55, 1.6),
}

if __name__ == "__main__":
    only = sys.argv[1:]
    for name, (make, peak, heat) in TRACKS.items():
        if only and not any(o in name for o in only):
            continue
        x = make()
        save(name, master(x, heat) if heat else x, peak=peak)
        print(f"{name}: {len(x) / RATE:.1f} s")
    print("music written to", os.path.normpath(OUT))
