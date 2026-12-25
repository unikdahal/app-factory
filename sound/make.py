"""Makes every sound of the street. python3 sound/make.py
Nothing is recorded: wood, leather, dust, children without words, an evening.
Every short sound exists in four versions, every crowd stands around the listener (two channels), and all of them reach the same peak:
how loud each one is played stands in one table in services/sounds.gd."""
import pathlib
import subprocess
import sys
import wave

import numpy as np
from numba import njit
from scipy.signal import butter, lfilter, sosfilt, resample_poly

SR = 44100
OUT = pathlib.Path(__file__).resolve().parent / "made"
r = np.random.default_rng(8)


def t(sec):
    return np.arange(int(sec * SR)) / SR


def noise(sec):
    return r.normal(size=int(sec * SR))


def band(x, lo, hi, order=2):
    if lo <= 0:
        return sosfilt(butter(order, hi, "low", fs=SR, output="sos"), x)
    if hi >= SR / 2:
        return sosfilt(butter(order, lo, "high", fs=SR, output="sos"), x)
    return sosfilt(butter(order, [lo, hi], "band", fs=SR, output="sos"), x)


def ring(sec, modes):
    """Wood or metal: a few tones that die away at their own speed. (hertz, loudness, seconds to die)"""
    x = t(sec)
    return sum(a * np.exp(-x / d) * np.sin(2 * np.pi * f * x + p) for (f, a, d), p in zip(modes, r.uniform(0, .6, len(modes))))


def hit(sec, attack, decay):
    x = t(sec)
    return np.minimum(1, x / attack) * np.exp(-x / decay)


def room(x, amount=.18, size=.045):
    """Walls of the street answer once or twice."""
    y = np.concatenate([x, np.zeros(int(SR * .35))])
    for k, d in enumerate([size, size * 1.7, size * 2.9, size * 4.1]):
        n = int(d * SR)
        y[n:n + len(x)] += amount * .62 ** k * band(x, 0, 2600 - 400 * k)[: len(y) - n]
    return y


VERSION = 1
PEAK = 10 ** (-1 / 20)


def write(path, x, rate):
    x = np.atleast_2d(x.T).T if x.ndim == 2 else x[:, None]
    with wave.open(str(path), "wb") as w:
        w.setnchannels(x.shape[1]); w.setsampwidth(2); w.setframerate(rate)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())


def ogg(name, x, rate, quality=4):
    """Long things are stored small."""
    tmp = OUT / f"_{name}.wav"
    write(tmp, x, rate)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(tmp), "-c:a", "libvorbis", "-q:a", str(quality), "-map_metadata", "-1", str(OUT / f"{name}.ogg")], check=True)
    tmp.unlink()


def save(name, x, level=.9, soft=1.2, long_=False):
    """`level` is no longer in the file: all peaks are at -1 dB. Another version is a little higher or lower and starts a little sharper or softer."""
    if VERSION > 1 and x.ndim == 1:
        k = {2: 1.045, 3: .955, 4: 1.02}[VERSION]
        x = np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)
        n = int(SR * {2: .0004, 3: .0020, 4: .0010}[VERSION])
        x[:n] *= np.linspace(.35, 1, n)
    x = np.tanh(soft * x / np.abs(x).max())
    n = min(len(x), int(.012 * SR))
    x[-n:] *= np.linspace(1, 0, n) if x.ndim == 1 else np.linspace(1, 0, n)[:, None]
    x = x / np.abs(x).max() * PEAK
    full = f"{name}_{VERSION}"
    if long_ or len(x) > .75 * SR:
        ogg(full, x, SR)
    else:
        write(OUT / f"{full}.wav", x, SR)


def around(voices, sec, spread=1.0):
    """[(sound, seconds, -1 left to 1 right)]: each one from his own place, the far ear hears him later and duller."""
    out = np.zeros((int(SR * (sec + .8)), 2))
    for x, at, side in voices:
        side *= spread
        a = (side + 1) * np.pi / 4
        late = int(abs(side) * .00055 * SR)
        for ch, g in ((0, np.cos(a)), (1, np.sin(a))):
            far = (ch == 0) == (side > 0)
            y = band(x, 0, 6500 - 3200 * abs(side), 1) if far else x
            i = int(at * SR) + (late if far else 0)
            n = min(len(y), len(out) - i)
            out[i:i + n, ch] += y[:n] * g
    for ch in (0, 1):                                                       # the walls left and right are not equally far away
        dry = out[:, ch].copy()
        for k, d in enumerate([(.055, .094, .160, .226), (.063, .108, .151, .241)][ch]):
            n = int(d * SR)
            out[n:, ch] += .22 * .64 ** k * band(dry, 0, 2600 - 400 * k)[:-n]
    return out


# ---- bat and ball: five contacts that can be told apart with closed eyes

def bat_perfect():
    crack = band(noise(.30), 1400, 7500) * hit(.30, .0004, .010) * 2.6
    wood = ring(.30, [(415, 1.0, .040), (905, 1.1, .026), (1530, .9, .017), (2380, .6, .010), (3650, .35, .006)])
    x = t(.30)
    # Low, but not lower than a small phone can play.
    thump = 1.25 * np.sin(2 * np.pi * (128 * x + 120 * .020 * (1 - np.exp(-x / .020)))) * np.exp(-x / .055)
    thump += .35 * np.sin(2 * np.pi * 256 * x) * np.exp(-x / .040)
    save("bat_perfect", room(crack * 1.35 + wood * 1.15 * hit(.30, .0005, .2) + thump, .20), 1.0, 2.2)


def bat_good():
    k = 1 + (VERSION - 1) * .02
    crack = band(noise(.22), 1100, 5200) * hit(.22, .0006, .008) * 1.7
    wood = ring(.22, [(520 * k, 1, .026), (1110 * k, .8, .018), (1820 * k, .5, .010), (2700 * k, .25, .006)])
    save("bat_good", room(crack + wood, .13), .78, 1.4)


def bat_edge():
    save("bat_edge", band(noise(.12), 2600, 9000) * hit(.12, .0003, .004) + ring(.12, [(2900, .5, .007), (4300, .4, .005)]), .5)


def bat_block():
    save("bat_block", room(ring(.18, [(330, 1, .020), (690, .7, .013), (1200, .3, .007)]) + band(noise(.18), 300, 1800) * hit(.18, .001, .007), .06), .55)


def miss():
    x = t(.30)
    air = band(noise(.30), 500, 2600) * np.exp(-((x - .085) / .042) ** 2) * .8
    save("air", air, .42)


def gloves():
    x = band(noise(.24), 180, 1700) * hit(.24, .0012, .016) * 1.5 + ring(.24, [(165, 1.2, .026), (290, .6, .017)])
    save("gloves", room(x, .10), .72)


def ground():
    f = [150, 172, 138, 161][VERSION - 1]
    x = ring(.16, [(f, 1, .018), (f * 2.1, .4, .010)]) + band(noise(.16), 400, 3000) * hit(.16, .0008, .009) * .5
    x += band(noise(.16), 3000, 9000) * hit(.16, .004, .030) * .06                    # dust settles
    save("ground", x, .5)


def stumps():
    out = np.zeros(int(SR * .8))
    for at, f, a in [(0, 760, 1.0), (.012, 980, .8), (.030, 640, .7), (.16, 880, .35), (.21, 700, .30), (.30, 1040, .20), (.37, 820, .14), (.50, 930, .08)]:
        q = ring(.14, [(f, a, .020), (f * 2.32, a * .7, .012), (f * 4.1, a * .35, .006)]) + a * .8 * band(noise(.14), 1500, 7000) * hit(.14, .0004, .005)
        n = int(at * SR)
        out[n:n + len(q)] += q
    save("stumps", room(out, .12), .95, 1.7)


def tin():
    x = ring(.7, [(287, .8, .10), (463, 1, .14), (791, .9, .09), (1207, .7, .07), (1873, .5, .05), (2911, .3, .03)]) * hit(.7, .0006, .3)
    save("roof", room(x + band(noise(.7), 800, 6000) * hit(.7, .0005, .012), .22, .06), .6, 1.6)


# ---- eight children, no words

VOWEL = {"a": (900, 1450, 2900), "e": (620, 2250, 3100), "i": (390, 2750, 3500), "o": (560, 980, 2900), "u": (400, 860, 2700)}


def voice(path, f0, sec, breath=.10, seed=0):
    """path: list of (moment 0 to 1, vowel). f0: pitch curve in hertz over the same moments."""
    q = np.random.default_rng(seed)
    n = int(sec * SR)
    u = np.linspace(0, 1, n)
    f = np.interp(u, np.linspace(0, 1, len(f0)), f0) * (1 + .012 * np.sin(2 * np.pi * q.uniform(5, 7) * u * sec) + .006 * np.convolve(q.normal(size=n), np.ones(700) / 26, "same"))
    ph = np.cumsum(f) / SR
    src = np.zeros(n)
    for h in range(1, 18):
        src += np.sin(2 * np.pi * h * ph + q.uniform(0, 6)) * h ** -1.25 * (f * h < SR * .45)
    src += breath * q.normal(size=n)
    size = q.uniform(1.02, 1.20)
    out = np.zeros(n)
    for i, (at, v) in enumerate(path):
        before = path[i - 1][0] if i else -1
        after = path[i + 1][0] if i + 1 < len(path) else 2
        w = np.clip(np.minimum((u - before) / max(at - before, 1e-3), (after - u) / max(after - at, 1e-3)), 0, 1)
        y = np.zeros(n)
        for k, (ff, bw, g) in enumerate(zip(VOWEL[v], (110, 150, 240), (1, .62, .30))):
            ff = ff * size
            rr = np.exp(-np.pi * bw / SR)
            y += g * lfilter([1 - rr], [1, -2 * rr * np.cos(2 * np.pi * ff / SR), rr * rr], src) * 6
        out += y * w
    env = np.minimum(1, u * sec / .045) * np.minimum(1, (1 - u) * sec / .16)
    return out * env


def crowd(name, count, sec, make, level, seed):
    q = np.random.default_rng(seed + 1000 * VERSION)
    all_ = []
    for i in range(count):
        x = make(q, i + 300 * VERSION)
        x = band(x, 180, q.uniform(3800, 9000)) * q.uniform(.55, 1)
        all_.append((x, q.uniform(0, .16), -1 + 2 * (i + q.uniform(.2, .8)) / count))
    save(name, around(all_, sec + .3), level, 1.3, sec > 1.2)


def crowds():
    crowd("cheer", 9, 1.7, lambda q, i: voice([(0, "e"), (.25, "a"), (.7, "e"), (1, "i")], q.uniform(300, 430) * np.array([.86, 1.18, 1.25, 1.10, .9]), q.uniform(1.0, 1.65), .16, i + 10), .80, 1)
    crowd("big_cheer", 14, 2.6, lambda q, i: voice([(0, "a"), (.12, "e"), (.5, "a"), (.8, "e"), (1, "i")], q.uniform(310, 470) * np.array([.8, 1.25, 1.38, 1.30, 1.34, 1.05, .85]), q.uniform(1.7, 2.6), .22, i + 40), .95, 2)
    crowd("ooh", 8, 1.0, lambda q, i: voice([(0, "u"), (1, "o")], q.uniform(250, 350) * np.array([1.08, 1.12, .95, .80]), q.uniform(.7, 1.0), .12, i + 70), .55, 3)
    crowd("aww", 8, 1.3, lambda q, i: voice([(0, "a"), (.6, "o"), (1, "u")], q.uniform(260, 360) * np.array([1.12, 1.0, .82, .68]), q.uniform(.9, 1.3), .12, i + 90), .60, 4)
    crowd("hey", 5, .5, lambda q, i: voice([(0, "e"), (1, "i")], q.uniform(320, 430) * np.array([.95, 1.15, 1.0]), q.uniform(.28, .42), .14, i + 120), .55, 5)
    # The breath that everyone takes.
    x = t(.55)
    save("breath", band(noise(.55), 700, 4200) * np.clip(x / .40, 0, 1) ** 1.6 * np.clip((.55 - x) / .07, 0, 1), .30)


# ---- a voice for everybody: no words, only the melody of talking. One vowel after the other, each with a soft consonant before it.

PEOPLE = {"bablu": (232, 1.10), "rafi": (178, 1.0), "small": (318, 1.24), "sunny": (150, .95), "girl": (246, 1.13), "boy": (205, 1.06), "neel": (190, 1.03),
          "sister": (300, 1.20), "mother": (214, 1.08), "father": (122, .90), "coach": (104, .86), "uncle": (114, .88), "you": (196, 1.04)}


def syllable(f0, size, vowel, sec, rise, q):
    n = int(sec * SR)
    u = np.linspace(0, 1, n)
    f = f0 * (1 + rise * (u - .3)) * (1 + .010 * np.sin(2 * np.pi * 5.5 * u * sec + q.uniform(0, 6)))
    ph = np.cumsum(f) / SR
    # The vocal folds open softly and close at once.
    p = ph % 1.0
    src = np.where(p < .62, np.sin(np.pi * p / .62) ** 2, 0.0)
    src = np.diff(src, prepend=0) * SR / f0 / 9 + .035 * q.normal(size=n)
    x = np.zeros(n)
    for ff, bw, g in zip(VOWEL[vowel], (95, 130, 210), (1, .55, .22)):
        ff = ff * size * .80
        rr = np.exp(-np.pi * bw / SR)
        x += g * lfilter([1 - rr], [1, -2 * rr * np.cos(2 * np.pi * ff / SR), rr * rr], src) * 6
    env = np.minimum(1, u * sec / .022) * np.minimum(1, (1 - u) * sec / .050)
    out = x * env
    c = int(.024 * SR)                                                       # lips or tongue
    out[:c] += band(q.normal(size=c), 900, 4200) * np.hanning(c) * .10 * np.abs(x).max()
    return out


def voices():
    q = np.random.default_rng(77 + VERSION)
    for who, (f0, size) in PEOPLE.items():
        v = "aeiou"[(VERSION * 2 + len(who)) % 5]
        x = band(syllable(f0 * q.uniform(.94, 1.10), size, v, q.uniform(.085, .125), [.10, -.12, .20, -.05][VERSION - 1], q), 130, 5200)
        save("voice_" + who, x, .5, 1.0)


def clapping(name, people, sec, level, seed):
    """Hands of many people. Each has an own size of hand, an own pace, an own place, and gets tired."""
    q = np.random.default_rng(seed + 1000 * VERSION)
    all_ = []
    for i in range(people):
        f = q.uniform(850, 1900); far = q.uniform(.35, 1); pace = q.uniform(3.4, 5.6); at = q.uniform(.02, .45); stop = sec * q.uniform(.62, 1)
        one = np.zeros(int(SR * (sec + .2)))
        while at < stop:
            n = int(.05 * SR); k = np.arange(n) / SR
            c = band(q.normal(size=n), f * .62, min(f * 2.1, 7000)) * np.exp(-k / q.uniform(.005, .010)) + .5 * band(q.normal(size=n), 300, 900) * np.exp(-k / .012)
            j = int(at * SR); g = far * q.uniform(.7, 1) * min(1, (stop - at) / (sec * .35) + .15); one[j:j + n] += (c * g)[: len(one) - j]
            at += q.normal(1, .09) / pace
        all_.append((one, 0, -1 + 2 * (i + .5) / people))
    save(name, around(all_, sec), level, 1.5, True)


def whistle(name, notes, sec, level):
    """Two fingers in the mouth."""
    k = t(sec); u = k / sec
    f = np.interp(u, [a for a, _ in notes], [b for _, b in notes]) * (1 + .008 * np.sin(2 * np.pi * 23 * k))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) + .22 * np.sin(4 * np.pi * np.cumsum(f) / SR) + .10 * band(noise(sec), 1800, 5200)
    x = x * np.minimum(1, k / .03) * np.minimum(1, (sec - k) / .09) * (1 - .97 * np.exp(-((u - .46) / .035) ** 2))
    save(name, around([(x, 0, [.7, -.6, .35, -.85][VERSION - 1])], sec), level, 1.1)


def praise():
    clapping("clap", 11, 2.6, .62, 21)
    clapping("clap_big", 26, 4.2, .85, 22)
    whistle("whistle", [(0, 1500), (.18, 2700), (.42, 2850), (.50, 1700), (.72, 3050), (1, 1900)], .95, .34)


# ---- music of the story: a bamboo flute, plucked strings, a low drone. Every note is worked out here.

MR = 44100
SCALES = {"major": [0, 2, 4, 5, 7, 9, 11], "minor": [0, 2, 3, 5, 7, 8, 10], "open": [0, 2, 4, 7, 9]}


def hz(scale, step, root):
    s = SCALES[scale]
    return root * 2 ** ((s[step % len(s)] + 12 * (step // len(s))) / 12)


@njit
def _run(b, k, keep):
    out = np.empty(k)
    n = len(b)
    j = 0
    last = b[n - 1]
    for i in range(k):
        v = b[j]
        out[i] = v
        b[j] = keep * (v + last)
        last = v
        j = j + 1 if j + 1 < n else 0
    return out


def string(f, sec, bright, q):
    """A plucked string: a burst that runs round and loses its high tones."""
    n = int(MR / f)
    k = int(sec * MR)
    b = q.uniform(-1, 1, n)
    w = np.concatenate([b, b])
    b = np.convolve(w, np.ones(6) / 6, "same")[:n] * bright + np.convolve(w, np.ones(18) / 18, "same")[:n] * (1 - bright)
    # In the higher rate the string has twice as many steps, so each one may lose only half as much.
    out = _run(b, k, .49925 if f > 200 else .4996)
    x = np.arange(k) / MR
    return out * np.exp(-x / (sec * .45)) * np.minimum(1, (sec - x) / .05) * np.minimum(1, x / .0015)


def flute(notes, q):
    """[(hertz, start, length, loudness)] on one breath each, sliding a little into the tone."""
    end = max(a + l for _, a, l, _ in notes) + .4
    out = np.zeros(int(end * MR))
    last = None
    for f, a, l, v in notes:
        k = int((l + .12) * MR)
        x = np.arange(k) / MR
        slide = (last / f if last else .94) if last is None or abs(np.log2(last / f)) < .5 else .97
        g = f * (1 + (slide - 1) * np.exp(-x / .045)) * (1 + .0055 * np.sin(2 * np.pi * 5.1 * x) * np.clip((x - .25) / .4, 0, 1))
        ph = 2 * np.pi * np.cumsum(g) / MR
        env = np.minimum(1, x / .07) * np.minimum(1, np.maximum(0, (l + .12 - x)) / .12) * (.86 + .14 * np.sin(np.pi * x / (l + .12)))
        air = sosfilt(butter(2, [min(f * 1.6, 7000), min(f * 4, 9800)], "band", fs=MR, output="sos"), q.normal(size=k))
        y = (np.sin(ph) + .22 * np.sin(2 * ph) + .07 * np.sin(3 * ph) + .05 * air) * env * v
        i = int(a * MR)
        out[i:i + k] += y[: len(out) - i]
        last = f
    return out


def second(tune, scale):
    """The answer to the first part: the same thought two steps higher, with longer rests, and at the end it comes home."""
    out, n = [], len(SCALES[scale])
    for i, (st, ln, v) in enumerate(tune):
        if st is None:
            out.append((st, ln, v))
        elif i % 7 == 5:
            out.append((None, ln, 0))
        else:
            up = [2, 2, 4, 2, 1, 3, 2][i % 7] if i < len(tune) * .7 else [1, 0, 0][i % 3]
            out.append((min(st + up, n * 2 + 1), ln, v * .92))
    return out


def theme(name, beat, bars, root, scale, tune, chords, pluck, drum=None, level=.62, fl=.30, seed=1):
    """tune: (step, beats, loudness), None is a rest. chords: one lowest step for each bar of four. After the first part comes a second one
    in which the strings answer the flute, and a short end that fits to every bar."""
    q = np.random.default_rng(seed)
    one = int(bars * 4 * beat * MR)
    L = one * 2
    out = np.zeros((L * 2 + MR * 6, 2))
    tail = np.zeros((int(5.5 * MR), 2))
    def add(x, sec, v, side=0.0, to=None):
        a = (side + 1) * np.pi / 4
        for z in ((0, L) if to is None else (0,)):
            i = max(0, int(sec * MR)) + z
            y = out if to is None else to
            n = min(len(x), len(y) - i)
            y[i:i + n, 0] += x[:n] * v * np.cos(a)
            y[i:i + n, 1] += x[:n] * v * np.sin(a)
    long_ = 2 * bars * 4 * beat
    count = int(long_ / 2.6) + 1
    for i in range(count):                                                       # the drone breathes
        for u, m in enumerate((1, 1.5, 2, 2)):
            add(string(root / 2 * m * (1 + q.normal(0, .0008)), 4.2, .25, q), i * long_ / count + u * .32, .16, [-.55, .5, -.2, .25][u])
    other = chords[len(chords) // 2:] + chords[: len(chords) // 2]
    for b in range(bars * 2):
        c = (chords if b < bars else other)[b % len(chords)]
        for u, (st, at, v) in enumerate(pluck):
            add(string(hz(scale, c + st, root), 2.6, .7, q), (b * 4 + at) * beat + q.normal(0, .006), .30 * v, .45 if u % 2 else .15)
            if b >= bars and u % 3 == 1:                                          # a second player answers from the other side
                add(string(hz(scale, c + st + 4, root * 2), 2.2, .85, q), (b * 4 + at + .5) * beat + q.normal(0, .008), .17 * v, -.6)
        if drum and not (b >= bars and (b - bars) % 8 < 2):
            for at, v in drum:
                x = np.arange(int(.5 * MR)) / MR
                add((np.sin(2 * np.pi * (62 * x + 9 * np.exp(-x / .03) * -.03)) * np.exp(-x / .14) * np.minimum(1, x / .005) + .10 * band_m(q.normal(size=len(x))) * np.exp(-x / .012)), (b * 4 + at) * beat, .5 * v, -.1)
    for part, t_ in enumerate((tune, second(tune, scale))):
        notes, at = [], part * bars * 4
        for st, ln, v in t_:
            if st is not None:
                notes.append((hz(scale, st, root * 2), at * beat, ln * beat * .97, v))
            at += ln
        add(flute(notes, q), 0, fl, -.12)
    for u, st in enumerate((0, 2, 4, 7)):                                         # the end: one chord, one long tone
        add(string(hz(scale, st, root), 4.8, .55, q), .05 + u * .09, .34, -.4 + .27 * u, tail)
    add(flute([(hz(scale, 7, root), .02, 2.6, .7)], q), 0, fl * .8, -.12, tail)
    def rooms(y):
        wet = y.copy()
        for k, d in enumerate((.061, .097, .149, .211, .307, .421)):             # a large soft room
            for ch in (0, 1):
                n = int((d + .006 * (k + 1) * ch) * MR)
                wet[n:, ch] += .34 * .72 ** k * sosfilt(butter(1, 2600 - 280 * k, "low", fs=MR, output="sos"), y[:, ch])[:-n]
        return wet
    x = rooms(out)[L:2 * L]
    top = np.abs(x).max()
    x = np.tanh(1.1 * x / top) / np.tanh(1.1) * level
    ogg("music_" + name, x, MR, 2)
    e = rooms(tail)
    e = np.tanh(1.1 * e / top) / np.tanh(1.1) * level
    n = int(1.2 * MR)
    e[-n:] *= np.linspace(1, 0, n)[:, None] ** 1.5
    ogg("end_" + name, e, MR, 2)
    print("music", name, round(L / MR, 1), "s, a bar has", round(4 * beat, 3), "s, seam", np.round(np.abs(x[0] - x[-1]).max(), 3))


def band_m(x):
    return sosfilt(butter(1, 9000, "low", fs=MR, output="sos"), x)


def music():
    R = None
    theme("warm", .46, 16, 146.8, "open", [(5, 1.5, .9), (6, .5, .7), (7, 2, .9), (6, 1, .8), (5, 1, .8), (3, 2, .7), (R, 2, 0), (4, 1, .8), (5, 1, .8), (6, 1.5, .9), (5, .5, .7), (4, 3, .8), (R, 1, 0),
          (5, 1.5, .9), (6, .5, .7), (8, 2, 1), (7, 1, .9), (6, 1, .8), (5, 2, .8), (R, 2, 0), (6, 1, .8), (5, 1, .7), (3, 4, .7), (R, 2, 0)], [0, 0, 3, 0, 1, 1, 3, 0],
          [(0, 0, 1), (3, .5, .6), (5, 1, .7), (3, 1.5, .5), (0, 2, .8), (4, 2.5, .6), (5, 3, .6), (3, 3.5, .5)], [(0, .8), (1.5, .4), (2, .6), (3.5, .35)], seed=3)
    theme("soft", .66, 16, 130.8, "major", [(4, 2, .8), (5, 1, .7), (7, 3, .9), (R, 2, 0), (6, 1, .7), (5, 1, .7), (4, 2, .8), (2, 3, .7), (R, 1, 0), (4, 2, .8), (5, 1, .7), (8, 3, .9), (7, 2, .8), (5, 1, .7), (4, 4, .7), (R, 3, 0)],
          [0, 0, 3, 3, 4, 4, 0, 0], [(0, 0, .9), (4, 1, .5), (7, 2, .6), (9, 3, .45)], fl=.26, level=.52, seed=5)
    theme("tense", .52, 16, 123.5, "minor", [(R, 4, 0), (7, 3, .7), (6, 1, .6), (7, 4, .7), (R, 4, 0), (5, 2, .7), (4, 2, .7), (2, 3, .7), (R, 5, 0), (1, 4, .6)], [0, 0, 0, 0, 5, 5, 4, 4],
          [(0, 0, .9), (0, 1.5, .5), (4, 2, .6), (0, 2.5, .4), (2, 3.5, .5)], [(0, .9), (.75, .3), (2, .7), (3, .35)], fl=.17, level=.56, seed=7)
    theme("sad", .74, 16, 116.5, "minor", [(7, 3, .8), (6, 1, .6), (4, 4, .8), (5, 2, .7), (4, 1, .6), (2, 5, .7), (4, 3, .8), (5, 1, .7), (7, 2, .8), (9, 2, .9), (8, 1, .7), (7, 4, .8), (R, 3, 0)], [0, 0, 5, 5, 3, 3, 4, 0],
          [(0, 0, .8), (4, 1.5, .45), (7, 2.5, .45)], fl=.30, level=.54, seed=9)
    theme("hope", .50, 16, 146.8, "major", [(4, 1, .8), (5, 1, .8), (7, 2, .9), (8, 1, .8), (9, 3, 1), (R, 1, 0), (9, 1, .9), (8, 1, .8), (7, 1, .8), (5, 4, .8), (4, 1, .8), (5, 1, .8), (7, 2, .9), (9, 1, .9), (11, 3, 1), (9, 2, .9), (8, 1, .8), (7, 5, .9), (R, 1, 0)],
          [0, 4, 5, 3, 0, 4, 3, 0], [(0, 0, 1), (4, .5, .6), (7, 1, .7), (9, 1.5, .6), (7, 2, .7), (4, 2.5, .6), (9, 3, .6), (7, 3.5, .5)], [(0, .9), (1, .35), (2, .7), (3, .35), (3.5, .3)], level=.62, seed=11)


def things_of_the_story():
    x = np.zeros(int(1.5 * SR))
    for i in range(26):                                                         # a pane, then the pieces
        at = 0 if i < 5 else int(SR * r.uniform(.05, .85) ** 1.4)
        f = r.uniform(1900, 7200)
        k = hit(.34, .0006, r.uniform(.02, .09)) * (np.sin(2 * np.pi * f * t(.34)) + .6 * np.sin(2 * np.pi * f * 1.51 * t(.34))) * (1.4 if i < 5 else r.uniform(.15, .6))
        x[at:at + len(k)] += k[: len(x) - at]
    n = noise(.16) * hit(.16, .0005, .03)
    x[: len(n)] += 1.6 * band(n, 900, 9000)
    save("glass", room(x, .16), .72)
    k = t(.42)
    save("page", band(noise(.42), 1400, 8200) * np.exp(-((k - .15) / .075) ** 2) * (1 + .7 * np.sin(2 * np.pi * 31 * k)) + .5 * band(noise(.42), 2600, 9000) * np.exp(-((k - .30) / .02) ** 2), .30)


def evening():
    """Twelve seconds that go round: warm air, swallows, a scooter far away, a pot in a kitchen."""
    n = 12 * SR
    x = np.arange(n) / SR
    ring_noise = np.fft.irfft(np.fft.rfft(r.normal(size=n)) * (1 / (1 + (np.fft.rfftfreq(n, 1 / SR) / 260) ** 2)) * (np.fft.rfftfreq(n, 1 / SR) > 60), n)
    out = ring_noise / ring_noise.std() * .035 * (1 + .3 * np.sin(2 * np.pi * x / 12))
    for at in [.8, 1.05, 1.3, 4.6, 4.8, 7.7, 7.95, 8.15, 10.4]:                       # swallows
        k = t(.11)
        c = np.sin(2 * np.pi * np.cumsum(3900 + 900 * np.sin(k * 90) + r.uniform(-300, 300)) / SR) * np.hanning(len(k)) * r.uniform(.02, .05)
        i = int(at * SR); out[i:i + len(c)] += c
    k = t(4.6)                                                                          # scooter
    f = 74 + 10 * np.tanh((2.2 - k) * 1.5)
    s = band(np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) + .4 * r.normal(size=len(k)), 70, 520) * np.exp(-((k - 2.2) / 1.0) ** 2) * .05
    i = int(5.2 * SR); out[i:i + len(s)] += s
    for at, f in [(3.1, 1560), (3.42, 1490), (9.5, 1610)]:                               # a pot
        c = ring(.3, [(f, .035, .07), (f * 2.4, .02, .04)]); i = int(at * SR); out[i:i + len(c)] += c
    for j in range(9):                                                                  # children talk, far
        v = voice([(0, "aeo"[j % 3]), (1, "iea"[j % 3])], r.uniform(260, 380) * np.array([1, 1.1, .92]), r.uniform(.18, .34), .1, 200 + j)
        i = int(r.uniform(.2, 11.4) * SR); v = band(v, 250, 1800) / np.abs(v).max() * .035; out[i:i + len(v)] += v[: n - i]
    m = int(.25 * SR)
    out[:m] = out[:m] * np.linspace(0, 1, m) + out[-m:] * np.linspace(1, 0, m)
    out = out[:-m]
    # Two ears: the same evening, but each place in it lies somewhere else, and the air itself is wide.
    f = np.fft.rfftfreq(len(out), 1 / SR)
    turn = np.exp(1j * 1.25 * np.sin(2 * np.pi * f / 173.0) * (f > 150))
    left = np.fft.irfft(np.fft.rfft(out) * turn, len(out)); right = np.fft.irfft(np.fft.rfft(out) * np.conj(turn), len(out))
    x = np.arange(len(out)) / len(out)
    side = .30 * np.sin(2 * np.pi * x) + .18 * np.sin(2 * np.pi * 3 * x + 1)
    two = np.stack([left * (1 - side), right * (1 + side)], 1)
    ogg("evening", two / np.abs(two).max() * PEAK, SR, 3)


def small():
    save("chalk", np.concatenate([band(noise(.07), 2400, 7000) * np.hanning(int(.07 * SR)), np.zeros(int(.02 * SR)), band(noise(.10), 1900, 6000) * np.hanning(int(.10 * SR))]), .26)
    save("tap", ring(.06, [(820, 1, .008), (1500, .4, .005)]), .32)
    save("lift", band(noise(.09), 300, 1500) * np.hanning(int(.09 * SR)), .16)
    save("step", band(noise(.09), 200, 1400) * hit(.09, .003, .015), .22)
    # The rope: a short rush, and a soft hand drum with two strokes.
    tune = [1, 1.03, .97, 1.015][VERSION - 1]                                   # each time the skin is a little warmer, the hand a little later
    d = lambda f, a: a * r.uniform(.8, 1.1) * ring(.4, [(f * tune, 1, .10), (f * 1.52 * tune, .5, .06), (f * 2.3 * tune, .25, .03)]) + a * .4 * band(noise(.4), 700, 3500) * hit(.4, .0008, .006)
    x = np.zeros(int(.9 * SR))
    for at, f, a in [(0, 146, 1), (.13, 196, .7), (.26, 146, .9), (.33, 220, .6), (.40, 262, .9)]:
        q = d(f, a); i = int((at + (r.uniform(0, .010) if at else 0)) * SR); x[i:i + len(q)] += q[: len(x) - i]
    save("drum_four", around([(x, 0, -.12), (band(noise(len(x) / SR), 200, 900)[: len(x)] * 0, 0, 0)], .9), .62)
    x = np.zeros(int(1.5 * SR))
    for at, f, a in [(0, 146, 1), (.11, 196, .7), (.22, 146, .8), (.30, 220, .7), (.37, 262, .8), (.48, 146, 1), (.59, 262, .8), (.66, 294, .8), (.74, 392, 1.0)]:
        q = d(f, a); i = int((at + (r.uniform(0, .010) if at else 0)) * SR); x[i:i + len(q)] += q[: len(x) - i]
    save("drum_six", around([(x, 0, .12)], 1.5), .72)


def beat():
    """Nine people clap once, together, but nobody quite at the same time."""
    q = np.random.default_rng(31 + VERSION)
    out = np.zeros(int(SR * .16))
    for i in range(9):
        f = q.uniform(850, 1800); n = int(.06 * SR); k = np.arange(n) / SR; j = int(q.uniform(0, .022) * SR)
        out[j:j + n] += q.uniform(.4, 1) * (band(q.normal(size=n), f * .62, min(f * 2.1, 7000)) * np.exp(-k / q.uniform(.006, .011)) + .7 * band(q.normal(size=n), 250, 800) * np.exp(-k / .014))
    save("beat", around([(out, 0, -.7), (np.roll(out[::1], int(.006 * SR)) * .9, 0, .7)], .2), .7, 1.5)


def later():
    """Walls that a ball can hit, more shouts, and the drum of the last over. With their own dice, so nothing older changes."""
    global r
    r = np.random.default_rng(900 + VERSION)
    k = 1 + (VERSION - 1) * .03
    save("brick", room(ring(.22, [(240 * k, 1, .016), (610 * k, .5, .010), (1350 * k, .3, .006)]) + band(noise(.22), 500, 3600) * hit(.22, .0006, .010) * 1.3, .26, .05), .6)
    save("door", room(ring(.9, [(148 * k, 1, .16), (233 * k, .9, .20), (389 * k, .8, .14), (642 * k, .6, .10), (1040 * k, .4, .07), (1710 * k, .3, .04)]) * hit(.9, .0008, .4) + band(noise(.9), 900, 5000) * hit(.9, .0005, .010), .20, .06), .7, 1.5)
    save("wood", room(ring(.26, [(196 * k, 1, .034), (420 * k, .8, .022), (880 * k, .5, .012)]) + band(noise(.26), 300, 2200) * hit(.26, .0008, .009), .20), .6)
    crowd("shout_a", 1, .55, lambda q, i: voice([(0, "o"), (.4, "a"), (1, "e")], q.uniform(230, 400) * np.array([1.0, 1.28, .92]), q.uniform(.32, .50), .15, i + 700), .55, 31)
    crowd("shout_b", 2, .60, lambda q, i: voice([(0, "a"), (1, "i")], q.uniform(180, 340) * np.array([1.18, 1.05, .82]), q.uniform(.24, .46), .18, i + 760), .55, 47)
    save("drum", ring(.34, [(98 * k, 1, .085), (152 * k, .5, .05), (236 * k, .22, .03)]) + .22 * band(noise(.34), 300, 1700) * hit(.34, .0015, .008), .5)


OUT.mkdir(exist_ok=True)
if "music" not in sys.argv:
    for VERSION in (1, 2, 3, 4):
        later()
    r = np.random.default_rng(8)
if "later" in sys.argv:
    sys.exit()
if "music" not in sys.argv:
    for VERSION in (1, 2, 3, 4):
        bat_perfect(); bat_good(); bat_edge(); bat_block(); miss(); gloves(); ground(); stumps(); tin(); crowds(); small(); praise(); things_of_the_story(); beat(); voices()
    evening()
if "short" not in sys.argv:
    music()
for f in sorted(list(OUT.glob("*.wav")) + list(OUT.glob("*.ogg"))):
    print(f.name, f.stat().st_size // 1024, "KB")
