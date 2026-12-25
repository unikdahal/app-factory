"""The music of the title and of the dream: a full stadium at night. python3 sound/stadium.py
Forty thousand people, their hands, big drums, horns. Nothing is recorded, every tone is worked out here."""
import pathlib
import subprocess
import wave

import numpy as np
from scipy.signal import butter, sosfilt

SR = 44100
BEAT = 0.60
BARS = 24
L = int(BARS * 4 * BEAT * SR)
q = np.random.default_rng(14)
out = np.zeros((L * 2 + SR * 6, 2))


def flt(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], "band", fs=SR, output="sos"), x)


def low(x, hi):
    return sosfilt(butter(2, hi, "low", fs=SR, output="sos"), x)


def put(x, beats, v, side=0.0, to=None):
    a = (side + 1) * np.pi / 4
    y = out if to is None else to
    for z in ((0, L) if to is None else (0,)):
        i = max(0, int(beats * BEAT * SR)) + z
        n = min(len(x), len(y) - i)
        y[i:i + n, 0] += x[:n] * v * np.cos(a) * 1.41
        y[i:i + n, 1] += x[:n] * v * np.sin(a) * 1.41


def crowd():
    """Many voices together are a noise with the colour of open mouths. It swells and falls and goes round without a seam."""
    n = L
    f = np.fft.rfftfreq(n, 1 / SR)
    colour = sum(g * np.exp(-((f - c) / w) ** 2) for c, w, g in [(420, 190, .8), (820, 230, 1.0), (1420, 330, .55), (2600, 620, .22)]) + .10 * (f > 120) * np.exp(-f / 2600)
    many = lambda: np.fft.irfft(np.exp(2j * np.pi * q.random(len(f))) * colour, n)
    x = many()
    y = np.fft.irfft(np.exp(2j * np.pi * q.random(len(f))) * colour * np.exp(-((f - 1150) / 700) ** 2), n)
    k = np.arange(n) / n
    x = x / x.std() * (.80 + .22 * np.sin(2 * np.pi * k - 1.2)) + y / y.std() * (.35 * np.clip(np.sin(2 * np.pi * 2 * k + .8), 0, 1) ** 2)
    other = many()
    left = x + .45 * other / other.std(); right = x - .45 * other / other.std()     # the stands are all around
    return np.concatenate([np.stack([left, right], 1)] * 2)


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

# The second part: the horns rest, low and quiet, the people carry it alone; then the tune climbs from step to step to the top.
QUIET = [(32, 0, 3), (35, 2, 1), (36, 4, 4), (40, 7, 3), (43, 4, 1), (44, 2, 4), (48, 0, 2), (50, 4, 2), (52, 7, 4), (56, 9, 3), (59, 11, 1), (60, 12, 4)]
CLIMB = [(64, 12, 1.5), (65.5, 14, .5), (66, 16, 2), (68, 14, 1), (69, 11, 3), (72, 16, 1.5), (73.5, 17, .5), (74, 19, 2), (76, 16, 1), (77, 14, 3),
         (80, 12, 1), (81, 14, 1), (82, 16, 1), (83, 19, 1), (84, 21, 2), (86, 19, 2), (88, 16, 1.5), (89.5, 17, .5), (90, 19, 2), (92, 24, 3.6)]
c = crowd()
out[:len(c)] += .30 * c
for b in range(BARS):
    ch = CHORDS[b % 8]
    part = b // 8
    loud = [1.0, .55, 1.12][part]
    for u, s in enumerate(ch):
        put(horn(note(s), 4 * BEAT * .98, .10, 1.0), b * 4, .42 * loud, [-.5, .1, .55][u])
    put(horn(note(ch[0], -1), 4 * BEAT * .98, .25, 1.0), b * 4, .62 * loud)
    for at, v in ([(0, 1.0), (2.5, .5)] if part == 1 else [(0, 1.0), (1.5, .55), (2, .85), (3, .45), (3.5, .6)]):
        put(drum(58, .75, .35), b * 4 + at, 1.05 * v * loud, -.1)
    for at, v in [(0, 1), (1, 1), (2, .9), (2.5, .9), (3, 1)]:               # clap, clap, clap-clap-clap
        for side in (-.8, .8):
            put(hands(40), b * 4 + at + .01, (.40 if part == 1 else .36) * v, side)
for end in (28, 60, 92):
    for at, v in [(0, .4), (.5, .45), (1, .5), (1.5, .55), (2, .6), (2.25, .6), (2.5, .7), (2.75, .7), (3, .8), (3.25, .8), (3.5, .9), (3.75, 1)]:
        put(drum(92, .32, .6), end + at, .8 * v, .25)
for at, s, n in TUNE + CLIMB:
    put(horn(note(s, 1), n * BEAT * .96, .85), at, .72, .22)
    put(horn(note(s), n * BEAT * .96, .55), at, .40, -.22)
for at, s, n in QUIET:
    put(horn(note(s), n * BEAT * .96, .22), at, .62, -.15)
end_ = np.zeros((int(5 * SR), 2))
for u, s in enumerate((0, 4, 7, 12)):
    put(horn(note(s), 2.6, .7), 0, .5, -.5 + .33 * u, end_)
put(horn(note(0, -1), 2.8, .3), 0, .7, 0, end_)
put(drum(58, .9, .5), 0, 1.3, 0, end_)


def bowl(y):
    wet = y.copy()
    for k, d in enumerate((.083, .131, .197, .283, .391, .523)):               # the bowl of the stands answers late
        for ch in (0, 1):
            n = int((d + .011 * ch) * SR)
            wet[n:, ch] += .30 * .76 ** k * low(y[:, ch], 2600 - 280 * k)[:-n]
    return wet


def ogg(name, x):
    d = pathlib.Path(__file__).resolve().parent / "made"
    with wave.open(str(d / "_x.wav"), "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(d / "_x.wav"), "-c:a", "libvorbis", "-q:a", "2", "-map_metadata", "-1", str(d / f"{name}.ogg")], check=True)
    (d / "_x.wav").unlink()


x = bowl(out)[L:2 * L]
top = np.abs(x).max()
x = np.tanh(1.25 * x / top) / np.tanh(1.25) * .72
ogg("music_final", x)
from scipy.signal import butter, sosfilt
e = sosfilt(butter(2, 40, "high", fs=SR, output="sos"), bowl(end_), axis=0)
e = np.tanh(1.25 * e / np.sqrt((e[: int(2 * SR)] ** 2).mean()) * np.sqrt((x ** 2).mean()) / .72) / np.tanh(1.25) * .72
n = int(1.4 * SR)
e[-n:] *= np.linspace(1, 0, n)[:, None] ** 1.5
ogg("end_final", e)
print("music_final", round(len(x) / SR, 1), "s, a bar has", 4 * BEAT, "s, rms", round(float(np.sqrt((x ** 2).mean())), 3), " seam", round(float(np.abs(x[0] - x[-1]).max()), 3))
