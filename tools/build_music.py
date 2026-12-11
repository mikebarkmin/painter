#!/usr/bin/env python3
"""Composes Painter's two music loops into painter-game/src/main/resources/assets/music/.

  menu.ogg   calm: soft pads and a plucked melody, 80 bpm
  arena.ogg  busy: marimba arpeggios, a walking bass and brushed drums, 118 bpm

Both are made from sine partials and noise (our own, no licence questions) and loop seamlessly:
the tail that rings past the last bar is folded back onto the start.

    python3 tools/build_music.py    # needs numpy, scipy and ffmpeg
"""
import os
import subprocess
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
    x = sum(a * np.sin(k * phase) for k, a in partials)
    e = np.clip(t / attack, 0, 1) * np.exp(-t / decay)
    return x * e


def low(x, hz):
    b, a = butter(2, hz / (RATE / 2), btype="low")
    return lfilter(b, a, x)


def high(x, hz):
    b, a = butter(2, hz / (RATE / 2), btype="high")
    return lfilter(b, a, x)


class Track:
    def __init__(self, bpm, bars):
        self.beat = 60 / bpm
        self.length = int(RATE * self.beat * 4 * bars)
        self.buf = np.zeros(self.length + RATE * 4)

    def put(self, beat, x, gain=1.0):
        i = int(RATE * self.beat * beat)
        self.buf[i:i + len(x)] += x * gain

    def loop(self):
        out = self.buf[: self.length].copy()
        tail = self.buf[self.length:]
        out[: len(tail)] += tail
        return out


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


PLUCK = ((1, 1.0), (2, 0.35), (3, 0.12), (4, 0.05))
MARIMBA = ((1, 1.0), (4, 0.25), (9.9, 0.05))
PAD = ((1, 1.0), (2, 0.2), (3, 0.08))
BASS = ((1, 1.0), (2, 0.45), (3, 0.15))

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


def arena():
    bars = 16
    t = Track(118, bars)
    for bar in range(bars):
        chord = CHORDS[bar % 4]
        root = chord[0] - 24
        # walking bass: root, fifth, octave, approach
        for k, n in enumerate([root, root + 7, root + 12, root + (2 if bar % 4 != 3 else -1)]):
            t.put(bar * 4 + k, note(midi(n), t.beat * 0.9, BASS, 0.01, 0.35), 0.32)
        # marimba arpeggio in eighths, up and down
        arp = chord + [chord[0] + 12] + chord[::-1][1:] + [chord[1] + 12]
        for k in range(8):
            n = arp[k % len(arp)] + (12 if bar % 8 >= 4 and k % 2 else 0)
            t.put(bar * 4 + k * 0.5, note(midi(n), t.beat * 0.8, MARIMBA, 0.002, 0.22), 0.16)
        # a short melodic hook every other bar
        if bar % 2 == 1:
            hook = [chord[2] + 12, chord[1] + 12, chord[0] + 12]
            for k, n in enumerate(hook):
                t.put(bar * 4 + 2 + k * 0.5, note(midi(n), t.beat, PLUCK, 0.004, 0.3), 0.2)
        # brushed drums: kick on 1 and 3, snare brush on 2 and 4, shaker eighths
        for k in range(4):
            if k % 2 == 0:
                kick = note(55, 0.25, ((1, 1),), 0.002, 0.08) * np.linspace(1.4, 0.6, int(RATE * 0.25))
                t.put(bar * 4 + k, kick, 0.5)
            else:
                n = int(RATE * 0.18)
                brush = high(RNG.uniform(-1, 1, n), 1500) * np.exp(-np.arange(n) / RATE / 0.05)
                t.put(bar * 4 + k, brush, 0.16)
        for k in range(8):
            n = int(RATE * 0.05)
            shaker = high(RNG.uniform(-1, 1, n), 6000) * np.exp(-np.arange(n) / RATE / 0.015)
            t.put(bar * 4 + k * 0.5, shaker, 0.07 if k % 2 else 0.04)
    return t.loop()


if __name__ == "__main__":
    save("menu", menu(), peak=0.55)
    save("arena", arena(), peak=0.6)
    print("music written to", os.path.normpath(OUT))
