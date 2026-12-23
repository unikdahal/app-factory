"""The music of the title and of the dream: a full stadium at night. python3 sound/stadium.py
Forty thousand people, their hands, big drums, horns. Nothing is recorded, every tone is worked out here."""
import pathlib
import wave

import numpy as np
from scipy.signal import butter, sosfilt

SR = 22050
BEAT = 0.60
BARS = 8
L = int(BARS * 4 * BEAT * SR)
q = np.random.default_rng(14)
out = np.zeros(L * 2 + SR * 6)


def flt(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], "band", fs=SR, output="sos"), x)


def low(x, hi):
    return sosfilt(butter(2, hi, "low", fs=SR, output="sos"), x)


def put(x, beats, v):
    for z in (0, L):
        i = max(0, int(beats * BEAT * SR)) + z
        out[i:i + len(x)] += x * v


def crowd():
    """Many voices together are a noise with the colour of open mouths. It swells and falls and goes round without a seam."""
    n = L
    f = np.fft.rfftfreq(n, 1 / SR)
    colour = sum(g * np.exp(-((f - c) / w) ** 2) for c, w, g in [(420, 190, .8), (820, 230, 1.0), (1420, 330, .55), (2600, 620, .22)]) + .10 * (f > 120) * np.exp(-f / 2600)
    x = np.fft.irfft(np.exp(2j * np.pi * q.random(len(f))) * colour, n)
    y = np.fft.irfft(np.exp(2j * np.pi * q.random(len(f))) * colour * np.exp(-((f - 1150) / 700) ** 2), n)
    k = np.arange(n) / n
    x = x / x.std() * (.80 + .22 * np.sin(2 * np.pi * k - 1.2)) + y / y.std() * (.35 * np.clip(np.sin(2 * np.pi * 2 * k + .8), 0, 1) ** 2)
    return np.concatenate([x, x])


def drum(f, sec, noise):
    x = np.arange(int(sec * SR)) / SR
    return np.sin(2 * np.pi * (f * x + 1.1 * (1 - np.exp(-x / .035)))) * np.exp(-x / (sec * .28)) * np.minimum(1, x / .003) + noise * low(q.normal(size=len(x)), 1800) * np.exp(-x / .02)


def hands(people=70):
    """The whole stand claps once, never quite together."""
    y = np.zeros(int(.34 * SR))
    for _ in range(people):
        n = int(.05 * SR); c = q.uniform(700, 1700); j = int(abs(q.normal(0, .017)) * SR)
        y[j:j + n] += q.uniform(.3, 1) * flt(q.normal(size=n), c * .6, c * 2.1) * np.exp(-np.arange(n) / SR / q.uniform(.006, .014))
    return y / np.abs(y).max()


def horn(f, sec, bright, slide=.985):
    """Four players on one note: many overtones that open with the breath."""
    n = int((sec + .25) * SR)
    x = np.arange(n) / SR
    env = np.minimum(1, x / .055) * np.minimum(1, np.maximum(0, sec + .22 - x) / .22) * (.80 + .20 * np.minimum(1, x / .4))
    y = np.zeros(n)
    for p in range(4):
        g = f * (1 + q.normal(0, .0016)) * (1 + (slide - 1) * np.exp(-x / .03)) * (1 + .0035 * np.sin(2 * np.pi * (4.7 + .3 * p) * x + p) * np.clip((x - .3) / .4, 0, 1))
        ph = 2 * np.pi * np.cumsum(g) / SR
        for h in range(1, 13):
            if f * h > SR * .42:
                break
            y += np.sin(h * ph + p) / h ** (1.9 - .8 * bright * env)
    return y * env * .16


def note(semi, octave=0):
    return 146.83 * 2 ** (semi / 12 + octave)


# I  V  vi  IV, twice. The second time the tune goes up to the cup.
CHORDS = [(0, 4, 7), (-5, -1, 2), (-3, 0, 4), (-7, -3, 0), (0, 4, 7), (-5, -1, 2), (-3, 0, 4), (-5, 0, 2)]
TUNE = [(0, 7, 1.5), (1.5, 9, .5), (2, 12, 2), (4, 11, 1), (5, 7, 3), (8, 12, 1.5), (9.5, 14, .5), (10, 16, 2), (12, 12, 1), (13, 9, 3),
        (16, 7, 1.5), (17.5, 9, .5), (18, 12, 2), (20, 14, 1), (21, 11, 3), (24, 16, 1.5), (25.5, 14, .5), (26, 16, 1), (27, 17, 1), (28, 19, 3.6)]

c = crowd()
out[:len(c)] += .30 * c
for b, ch in enumerate(CHORDS):
    for s in ch:
        put(horn(note(s), 4 * BEAT * .98, .10, 1.0), b * 4, .42)
    put(horn(note(ch[0], -1), 4 * BEAT * .98, .25, 1.0), b * 4, .62)
    for at, v in [(0, 1.0), (1.5, .55), (2, .85), (3, .45), (3.5, .6)]:
        put(drum(58, .75, .35), b * 4 + at, 1.05 * v)
    for at, v in [(0, 1), (1, 1), (2, .9), (2.5, .9), (3, 1)]:               # clap, clap, clap-clap-clap
        put(hands(), b * 4 + at + .01, .52 * v)
for at, v in [(28, .4), (28.5, .45), (29, .5), (29.5, .55), (30, .6), (30.25, .6), (30.5, .7), (30.75, .7), (31, .8), (31.25, .8), (31.5, .9), (31.75, 1)]:
    put(drum(92, .32, .6), at, .8 * v)
for at, s, n in TUNE:
    put(horn(note(s, 1), n * BEAT * .96, .85), at, .72)
    put(horn(note(s), n * BEAT * .96, .55), at, .40)
wet = out.copy()
for k, d in enumerate((.083, .131, .197, .283, .391, .523)):                   # the bowl of the stands answers late
    n = int(d * SR)
    wet[n:] += .30 * .76 ** k * low(out, 2600 - 280 * k)[:-n]
x = wet[L:2 * L]
x = np.tanh(1.25 * x / np.abs(x).max()) / np.tanh(1.25) * .72
with wave.open(str(pathlib.Path(__file__).resolve().parent / "made" / "music_final.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((x * 32767).astype("<i2").tobytes())
print("music_final", round(len(x) / SR, 1), "s, rms", round(float(np.sqrt((x ** 2).mean())), 3), " seam", round(float(abs(x[0] - x[-1])), 3))
