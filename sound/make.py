"""Makes every sound of the street. python3 sound/make.py
Nothing is recorded: wood, leather, dust, eight children without words, an evening."""
import pathlib
import wave

import numpy as np
from scipy.signal import butter, lfilter, sosfilt, resample_poly

SR = 32000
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


def save(name, x, level=.9, soft=1.2):
    x = np.tanh(soft * x / np.abs(x).max()) / np.tanh(soft) * level
    n = min(len(x), int(.012 * SR))
    x[-n:] *= np.linspace(1, 0, n)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767).astype("<i2").tobytes())


# ---- bat and ball: five contacts that can be told apart with closed eyes

def bat_perfect():
    crack = band(noise(.30), 1400, 7500) * hit(.30, .0004, .010) * 2.6
    wood = ring(.30, [(415, 1.0, .040), (905, 1.1, .026), (1530, .9, .017), (2380, .6, .010), (3650, .35, .006)])
    x = t(.30)
    # Low, but not lower than a small phone can play.
    thump = 1.25 * np.sin(2 * np.pi * (128 * x + 120 * .020 * (1 - np.exp(-x / .020)))) * np.exp(-x / .055)
    thump += .35 * np.sin(2 * np.pi * 256 * x) * np.exp(-x / .040)
    save("bat_perfect", room(crack * 1.35 + wood * 1.15 * hit(.30, .0005, .2) + thump, .20), 1.0, 2.2)


def bat_good(i):
    k = 1 + (i - 1) * .05
    crack = band(noise(.22), 1100, 5200) * hit(.22, .0006, .008) * 1.7
    wood = ring(.22, [(520 * k, 1, .026), (1110 * k, .8, .018), (1820 * k, .5, .010), (2700 * k, .25, .006)])
    save(f"bat_good_{i}", room(crack + wood, .13), .78, 1.4)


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


def ground(i):
    f = [150, 172, 138][i]
    x = ring(.16, [(f, 1, .018), (f * 2.1, .4, .010)]) + band(noise(.16), 400, 3000) * hit(.16, .0008, .009) * .5
    x += band(noise(.16), 3000, 9000) * hit(.16, .004, .030) * .06                    # dust settles
    save(f"ground_{i}", x, .5)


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
    q = np.random.default_rng(seed)
    out = np.zeros(int(SR * (sec + .5)))
    for i in range(count):
        x = make(q, i)
        at = int(q.uniform(0, .16) * SR)
        x = band(x, 180, q.uniform(3800, 7500)) * q.uniform(.55, 1)
        out[at:at + len(x)] += x[: len(out) - at]
    save(name, room(out, .24, .055), level, 1.3)


def crowds():
    crowd("cheer", 9, 1.7, lambda q, i: voice([(0, "e"), (.25, "a"), (.7, "e"), (1, "i")], q.uniform(300, 430) * np.array([.86, 1.18, 1.25, 1.10, .9]), q.uniform(1.0, 1.65), .16, i + 10), .80, 1)
    crowd("big_cheer", 14, 2.6, lambda q, i: voice([(0, "a"), (.12, "e"), (.5, "a"), (.8, "e"), (1, "i")], q.uniform(310, 470) * np.array([.8, 1.25, 1.38, 1.30, 1.34, 1.05, .85]), q.uniform(1.7, 2.6), .22, i + 40), .95, 2)
    crowd("ooh", 8, 1.0, lambda q, i: voice([(0, "u"), (1, "o")], q.uniform(250, 350) * np.array([1.08, 1.12, .95, .80]), q.uniform(.7, 1.0), .12, i + 70), .55, 3)
    crowd("aww", 8, 1.3, lambda q, i: voice([(0, "a"), (.6, "o"), (1, "u")], q.uniform(260, 360) * np.array([1.12, 1.0, .82, .68]), q.uniform(.9, 1.3), .12, i + 90), .60, 4)
    crowd("hey", 5, .5, lambda q, i: voice([(0, "e"), (1, "i")], q.uniform(320, 430) * np.array([.95, 1.15, 1.0]), q.uniform(.28, .42), .14, i + 120), .55, 5)
    # The breath that everyone takes.
    x = t(.55)
    save("breath", band(noise(.55), 700, 4200) * np.clip(x / .40, 0, 1) ** 1.6 * np.clip((.55 - x) / .07, 0, 1), .30)


def clapping(name, people, sec, level, seed):
    """Hands of many people. Each has an own size of hand, an own pace, and gets tired."""
    q = np.random.default_rng(seed)
    out = np.zeros(int(SR * (sec + .4)))
    for i in range(people):
        f = q.uniform(850, 1900); far = q.uniform(.35, 1); pace = q.uniform(3.4, 5.6); at = q.uniform(.02, .45); stop = sec * q.uniform(.62, 1)
        while at < stop:
            n = int(.05 * SR); k = np.arange(n) / SR
            c = band(q.normal(size=n), f * .62, min(f * 2.1, 7000)) * np.exp(-k / q.uniform(.005, .010)) + .5 * band(q.normal(size=n), 300, 900) * np.exp(-k / .012)
            j = int(at * SR); g = far * q.uniform(.7, 1) * min(1, (stop - at) / (sec * .35) + .15); out[j:j + n] += (c * g)[: len(out) - j]
            at += q.normal(1, .09) / pace
    save(name, room(out, .30, .06), level, 1.5)


def whistle(name, notes, sec, level):
    """Two fingers in the mouth."""
    k = t(sec); u = k / sec
    f = np.interp(u, [a for a, _ in notes], [b for _, b in notes]) * (1 + .008 * np.sin(2 * np.pi * 23 * k))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) + .22 * np.sin(4 * np.pi * np.cumsum(f) / SR) + .10 * band(noise(sec), 1800, 5200)
    save(name, room(x * np.minimum(1, k / .03) * np.minimum(1, (sec - k) / .09) * (1 - .97 * np.exp(-((u - .46) / .035) ** 2)), .34, .07), level, 1.1)


def praise():
    clapping("clap", 11, 2.6, .62, 21)
    clapping("clap_big", 26, 4.2, .85, 22)
    whistle("whistle", [(0, 1500), (.18, 2700), (.42, 2850), (.50, 1700), (.72, 3050), (1, 1900)], .95, .34)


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
    with wave.open(str(OUT / "evening.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(out * 3.2, -1, 1) * 32767).astype("<i2").tobytes())


def small():
    save("chalk", np.concatenate([band(noise(.07), 2400, 7000) * np.hanning(int(.07 * SR)), np.zeros(int(.02 * SR)), band(noise(.10), 1900, 6000) * np.hanning(int(.10 * SR))]), .26)
    save("tap", ring(.06, [(820, 1, .008), (1500, .4, .005)]), .32)
    save("lift", band(noise(.09), 300, 1500) * np.hanning(int(.09 * SR)), .16)
    save("step", band(noise(.09), 200, 1400) * hit(.09, .003, .015), .22)
    # The rope: a short rush, and a soft hand drum with two strokes.
    d = lambda f, a: a * ring(.4, [(f, 1, .10), (f * 1.52, .5, .06), (f * 2.3, .25, .03)]) + a * .4 * band(noise(.4), 700, 3500) * hit(.4, .0008, .006)
    x = np.zeros(int(.9 * SR))
    for at, f, a in [(0, 146, 1), (.13, 196, .7), (.26, 146, .9), (.33, 220, .6), (.40, 262, .9)]:
        q = d(f, a); i = int(at * SR); x[i:i + len(q)] += q
    save("drum_four", room(x, .15), .62)
    x = np.zeros(int(1.5 * SR))
    for at, f, a in [(0, 146, 1), (.11, 196, .7), (.22, 146, .8), (.30, 220, .7), (.37, 262, .8), (.48, 146, 1), (.59, 262, .8), (.66, 294, .8), (.74, 392, 1.0)]:
        q = d(f, a); i = int(at * SR); x[i:i + len(q)] += q
    save("drum_six", room(x, .18), .72)


OUT.mkdir(exist_ok=True)
bat_perfect(); [bat_good(i) for i in (1, 2)]; bat_edge(); bat_block(); miss(); gloves(); [ground(i) for i in range(3)]; stumps(); tin(); crowds(); evening(); small()
praise()
for f in sorted(OUT.glob("*.wav")):
    print(f.name, f.stat().st_size // 1024, "KB")
