#!/usr/bin/env python3
"""Synthesizes Painter's sound effects into painter-game/src/main/resources/assets/sfx/.

Every sound is made here from sine partials and filtered noise, so they are our own (no licence
questions). Sounds heard many times a wave come in variants (name_0, name_1, ...) that differ a
little in pitch and grain; Sfx.java picks one at random.

    python3 tools/build_sfx.py      # needs numpy, scipy and ffmpeg (for Ogg Vorbis)
"""
import os
import subprocess
import tempfile
import wave

import numpy as np
from scipy.signal import butter, lfilter

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "painter-game", "src", "main", "resources", "assets", "sfx")
RNG = np.random.default_rng(11)


def t_of(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def env(n, attack=0.005, decay=0.2, curve=4.0):
    """An envelope: a short linear attack, then an exponential decay over the rest."""
    t = np.arange(n) / RATE
    a = np.clip(t / max(attack, 1e-4), 0, 1)
    d = np.exp(-curve * np.clip(t - attack, 0, None) / max(decay, 1e-4))
    return a * d


def noise(n):
    return RNG.uniform(-1, 1, n)


def band(x, lo, hi, order=2):
    b, a = butter(order, [lo / (RATE / 2), min(hi, RATE / 2 - 100) / (RATE / 2)], btype="band")
    return lfilter(b, a, x)


def low(x, hz, order=2):
    b, a = butter(order, hz / (RATE / 2), btype="low")
    return lfilter(b, a, x)


def high(x, hz, order=2):
    b, a = butter(order, hz / (RATE / 2), btype="high")
    return lfilter(b, a, x)


def tone(freq, seconds, partials=((1, 1.0),), decay=0.3, attack=0.004, bend=0.0):
    t = t_of(seconds)
    f = freq * (1 + bend * t / seconds)
    phase = 2 * np.pi * np.cumsum(f) / RATE
    x = sum(a * np.sin(k * phase) for k, a in partials)
    return x * env(len(t), attack, decay)


def mix(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[: len(p)] += p
    return out


def at(x, seconds):
    return np.concatenate([np.zeros(int(RATE * seconds)), x])


def save(name, x, peak=0.8):
    x = np.asarray(x, dtype=float)
    fade = min(len(x), int(RATE * 0.01))
    x[-fade:] *= np.linspace(1, 0, fade)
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


def splat(v):
    """Wet paint hitting the floor: a low thump and a short squelch of filtered noise."""
    n = int(RATE * 0.22)
    body = tone(90 + 25 * v, 0.2, ((1, 1), (2, 0.3)), decay=0.06, bend=-0.4)
    wet = band(noise(n), 500 + 200 * v, 2600 + 300 * v) * env(n, 0.002, 0.05)
    drip = at(tone(900 + 160 * v, 0.06, decay=0.03, bend=0.6) * 0.25, 0.05)
    return mix(body * 0.9, wet * 0.7, drip)


def spray(v):
    """A short hiss of a spray can."""
    n = int(RATE * 0.13)
    hiss = high(band(noise(n), 2500, 9000 + 500 * v), 2000) * env(n, 0.01, 0.07, 3)
    return hiss


def pop(v):
    """A balloon bursting: a click and a fast body."""
    n = int(RATE * 0.3)
    click = noise(int(RATE * 0.01)) * 1.0
    body = tone(160 + 30 * v, 0.25, ((1, 1), (1.5, 0.4)), decay=0.07, bend=-0.5)
    splash = band(noise(n), 400, 3000) * env(n, 0.003, 0.09)
    return mix(click, body, splash * 0.6)


def hit(v):
    """Paint hitting a cleaner: a soft woody knock."""
    return mix(tone(220 + 40 * v, 0.12, ((1, 1), (2.7, 0.4), (5.1, 0.15)), decay=0.04),
               band(noise(int(RATE * 0.04)), 1500, 5000) * env(int(RATE * 0.04), 0.001, 0.01) * 0.4)


def poof(v):
    """A cleaner falls apart: a puff and a little rising sparkle."""
    n = int(RATE * 0.35)
    puff = low(noise(n), 1400) * env(n, 0.01, 0.12)
    sparkle = mix(*[at(tone(880 * 2 ** ((k * 4 + v) / 12), 0.12, ((1, 1), (3, 0.2)), decay=0.05) * 0.4, 0.04 * k)
                    for k in range(3)])
    return mix(puff, sparkle)


def pickup(v):
    """A paint drop collected: a bright little plink."""
    f = 1046.5 * 2 ** (v * 2 / 12)
    return mix(tone(f, 0.18, ((1, 1), (2, 0.25), (3, 0.08)), decay=0.07),
               at(tone(f * 1.5, 0.12, decay=0.05) * 0.3, 0.03))


def hurt():
    n = int(RATE * 0.3)
    return mix(tone(180, 0.28, ((1, 1), (1.06, 0.8)), decay=0.12, bend=-0.5),
               low(noise(n), 900) * env(n, 0.002, 0.06) * 0.8)


def click():
    return mix(tone(1400, 0.05, decay=0.015), band(noise(int(RATE * 0.02)), 2000, 6000) * 0.3)


def buy():
    return mix(tone(1318.5, 0.25, ((1, 1), (2, 0.2)), decay=0.1),
               at(tone(1760, 0.35, ((1, 1), (2, 0.2)), decay=0.14), 0.07),
               at(tone(2637, 0.3, decay=0.12) * 0.4, 0.14))


def deny():
    return mix(tone(150, 0.12, ((1, 1), (2, 0.4)), decay=0.05), at(tone(130, 0.14, ((1, 1), (2, 0.4)), decay=0.06), 0.11))


def stripe():
    """The Grid Master draws a line across the floor: a long ruler swoosh."""
    n = int(RATE * 0.6)
    sweep = band(noise(n), 300, 3000) * np.sin(np.linspace(0, np.pi, n)) ** 2
    return mix(sweep, tone(70, 0.6, decay=0.4, bend=0.5) * 0.6)


def chord(freqs, seconds, step=0.06, decay=0.6, partials=((1, 1), (2, 0.3), (3, 0.1))):
    return mix(*[at(tone(f, seconds, partials, decay=decay), i * step) for i, f in enumerate(freqs)])


def wave_start():
    return chord([523.25, 659.25, 783.99], 0.8, step=0.08, decay=0.35)


def wave_won():
    return mix(chord([523.25, 659.25, 783.99, 1046.5], 1.4, step=0.1, decay=0.7),
               at(chord([1318.5, 1568], 0.8, step=0.05, decay=0.4) * 0.5, 0.45))


def wave_lost():
    return chord([392, 349.23, 311.13, 261.63], 1.5, step=0.22, decay=0.6, partials=((1, 1), (2, 0.15)))


def boss():
    """The boss appears: a low gong."""
    return mix(tone(55, 2.5, ((1, 1), (2.76, 0.5), (5.4, 0.25), (8.9, 0.1)), decay=1.2, attack=0.01),
               tone(110, 2.0, ((1, 0.5), (1.5, 0.3)), decay=0.9))


def frame():
    """A painting goes into its frame: a shimmering bell."""
    return mix(*[at(tone(f, 1.2, ((1, 1), (2.01, 0.3), (4.2, 0.1)), decay=0.6) * 0.6, i * 0.05)
                 for i, f in enumerate([1568, 1975.5, 2349.3, 3136])])


if __name__ == "__main__":
    for v in range(4):
        save(f"splat_{v}", splat(v))
        save(f"spray_{v}", spray(v), peak=0.5)
        save(f"pop_{v}", pop(v))
        save(f"hit_{v}", hit(v), peak=0.6)
        save(f"poof_{v}", poof(v))
        save(f"pickup_{v}", pickup(v), peak=0.5)
    save("hurt", hurt())
    save("click", click(), peak=0.5)
    save("buy", buy(), peak=0.6)
    save("deny", deny(), peak=0.6)
    save("stripe", stripe())
    save("wave_start", wave_start(), peak=0.6)
    save("wave_won", wave_won(), peak=0.7)
    save("wave_lost", wave_lost(), peak=0.7)
    save("boss", boss(), peak=0.8)
    save("frame", frame(), peak=0.6)
    print("sounds written to", os.path.normpath(OUT))
