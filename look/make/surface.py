"""Eight surfaces that repeat without a seam. python3 look/make/surface.py
Red and green: the small slope of the surface. Blue: how light it is there. Alpha: how rough and how deep.
Output: look/baked/surfaces.png, eight pictures side by side."""
import pathlib
import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
N = 512
Y, X = np.meshgrid(np.arange(N) / N, np.arange(N) / N, indexing="ij")


def noise(lo, hi, seed, stretch=(1, 1)):
    """Soft noise with waves between lo and hi for each tile, without a seam."""
    r = np.random.default_rng(seed)
    fy, fx = np.fft.fftfreq(N)[:, None] * N * stretch[1], np.fft.fftfreq(N)[None] * N * stretch[0]
    f = np.sqrt(fx ** 2 + fy ** 2) + 1e-6
    a = np.exp(-(lo / f) ** 4) * np.exp(-(f / hi) ** 2) / f ** 1.1
    q = np.fft.ifft2(np.fft.fft2(r.normal(size=(N, N))) * a).real
    return (q - q.mean()) / q.std()


def warp(img, ax, ay):
    m = lambda v, k: ((np.arange(N)[None] if k else np.arange(N)[:, None]) + v) % N
    return cv2.remap(np.pad(img.astype(np.float32), 2, mode="wrap"), (m(ax, 1) + 2).astype(np.float32), (m(ay, 0) + 2).astype(np.float32), cv2.INTER_LINEAR)


def blur(a, s):
    p = int(s * 3) + 1
    return cv2.GaussianBlur(np.pad(a.astype(np.float32), p, mode="wrap"), (0, 0), s)[p:-p, p:-p]


def cells(count, seed):
    """Distance to the nearest and second nearest of some points."""
    r = np.random.default_rng(seed)
    pts = r.random((count, 2))
    d = np.full((2, N, N), 9.0)
    who = np.zeros((N, N), int)
    for i, (px, py) in enumerate(pts):
        dx, dy = np.abs(X - px), np.abs(Y - py)
        q = np.hypot(np.minimum(dx, 1 - dx), np.minimum(dy, 1 - dy))
        near = q < d[0]
        d[1] = np.where(near, d[0], np.minimum(d[1], q))
        who = np.where(near, i, who)
        d[0] = np.where(near, q, d[0])
    return d[0], d[1], who


def save(n, height, light, rough, depth):
    """height in metres-like units; depth: how strong the slope shows."""
    gx = (np.roll(height, -1, 1) - np.roll(height, 1, 1)) * depth
    gy = (np.roll(height, -1, 0) - np.roll(height, 1, 0)) * depth
    im = np.stack([.5 - gx * .5, .5 + gy * .5, light, rough], -1)
    im = (np.clip(im, 0, 1) * 255).round().astype(np.uint8)
    cv2.imwrite(str(OUT / f"surface_{n}.png"), im[..., [2, 1, 0, 3]])


def plaster():
    big, mid, fine = noise(1, 6, 1), noise(6, 26, 2), noise(40, 200, 3)
    trowel = noise(2, 60, 4, (1, 5))
    d1, d2, _ = cells(16, 5)
    line = d2 - d1 + .012 * noise(12, 60, 6)
    crack = np.clip(1 - np.abs(line) / .0042, 0, 1) * (noise(1, 4, 7) > .55)
    chip = np.clip((noise(3, 18, 8) - 1.9) * 6, 0, 1)
    h = .35 * mid + .30 * fine + .35 * trowel - 3.2 * blur(crack, .8) - 2.4 * blur(chip, 1)
    drip = np.clip(noise(1, 40, 9, (4, .5)), 0, 3) / 3
    light = .50 + .040 * big + .022 * mid + .016 * fine - .10 * drip * np.clip(big, 0, 1) - .22 * crack - .10 * chip
    save(0, h, light, .82 + .04 * fine, .16)


def bricks():
    rows, per = 16, 6                                         # one tile is 1.44 x 1.28 m
    v = Y * rows
    row = np.floor(v).astype(int)
    u = X * per + .5 * (row % 2) + .010 * noise(4, 20, 11)
    v = v + .035 * noise(4, 20, 12)
    row = np.floor(v).astype(int) % rows
    col = np.floor(u).astype(int) % per
    fu, fv = u % 1, v % 1
    edge = np.minimum(np.minimum(fu, 1 - fu) * 240 / 75, np.minimum(fv, 1 - fv)) - .10 - .03 * noise(20, 80, 13)
    k = np.clip(edge / .10, 0, 1)
    k = k * k * (3 - 2 * k)
    r = np.random.default_rng(14)
    each, lift = r.normal(0, 1, (rows, per)), r.normal(0, 1, (rows, per))
    fine, pit = noise(40, 220, 15), np.clip(noise(20, 90, 16) - 1.3, 0, 2)
    h = k * (3.2 + .35 * lift[row, col]) + .30 * fine * (.4 + k) - .9 * pit * k
    light = np.where(k > .5, .47 + .055 * each[row, col] + .02 * fine - .05 * pit, .62 + .03 * fine) + .03 * noise(1, 5, 17)
    save(1, h, light, .80 + .10 * (1 - k), .13)


def wood():
    n = 4
    board = np.floor(X * n).astype(int)
    r = np.random.default_rng(21)
    fx = (X * n) % 1
    grain = np.zeros((N, N))
    for b in range(n):
        g = noise(2, 120, 22 + b, (.8, 14))
        grain = np.where(board == b, g, grain)
    gap = np.clip(1 - np.minimum(fx, 1 - fx) / .025, 0, 1)
    h = .6 * grain - 3 * gap
    light = .49 + .045 * grain + .05 * r.normal(0, 1, n)[board] - .28 * gap + .02 * noise(1, 6, 29)
    save(2, h, light, .66 + .05 * grain, .13)


def tin():
    wave = np.sin(X * 2 * np.pi * 10)
    rust = np.clip(noise(2, 30, 31) - .6, 0, 2) / 2
    light = .54 + .03 * wave - .17 * rust + .015 * noise(20, 120, 32) - .05 * np.clip(noise(1, 60, 33, (5, .4)), 0, 2)
    save(3, 2.6 * wave * N / 512 + .3 * noise(30, 120, 34), light, .45 + .4 * rust, .055)


def cloth():
    f = 2 * np.pi * 64
    weave = np.sin(X * f) * np.sin(Y * f)
    fold = noise(1, 7, 41, (1.6, .8))
    small = noise(5, 24, 42)
    save(4, .35 * weave + 5.0 * fold + 1.1 * small, .5 + .012 * weave + .012 * small + .012 * fold, np.full((N, N), .92), .055)


def leaves():
    r = np.random.default_rng(51)
    h, light = np.zeros((N, N), np.float32), np.full((N, N), .20, np.float32)
    for i in range(620):
        cx, cy, a, s = r.random() * N, r.random() * N, r.uniform(0, 6.3), r.uniform(17, 30)
        lum, tilt = .30 + .42 * i / 620 + r.normal(0, .05), r.normal(0, 1, 2)
        c, q = np.cos(a), np.sin(a)
        R = int(s * 1.2)
        yy, xx = np.mgrid[-R:R + 1, -R:R + 1]
        u, v = (xx * c + yy * q) / s, (-xx * q + yy * c) / s
        m = np.abs(v) < .30 * np.clip(1 - u * u, 0, 1) ** .8
        iy, ix = (int(cy) + yy) % N, (int(cx) + xx) % N
        H = i * .004 + (xx * tilt[0] + yy * tilt[1]) * .10 - 3 * np.abs(v)
        h[iy[m], ix[m]] = H[m]
        light[iy[m], ix[m]] = (lum - .10 * (np.abs(v) < .03) + .10 * u * .3)[m]
    save(5, h, np.clip(light, 0, 1), np.full((N, N), .55), .10)


def dust():
    big, mid, fine = noise(1, 7, 61), noise(7, 34, 62), noise(50, 230, 63)
    r = np.random.default_rng(64)
    stone, sl = np.zeros((N, N), np.float32), np.zeros((N, N), np.float32)
    for i in range(330):
        s = r.uniform(1.2, 2.4) if r.random() < .84 else r.uniform(2.6, 6.0)
        cx, cy, e, a = r.random() * N, r.random() * N, r.uniform(.65, 1), r.uniform(0, 3.1)
        R = int(s * 1.6) + 1
        yy, xx = np.mgrid[-R:R + 1, -R:R + 1]
        u, v = xx * np.cos(a) + yy * np.sin(a), (-xx * np.sin(a) + yy * np.cos(a)) / e
        q = np.clip(1 - (u * u + v * v) / (s * s), 0, 1)
        iy, ix = (int(cy) + yy) % N, (int(cx) + xx) % N
        m = q > stone[iy, ix]
        stone[iy[m], ix[m]] = q[m]
        sl[iy[m], ix[m]] = r.normal(0, .07) * 1 + .03
    h = .9 * big + 1.5 * mid + .55 * fine + 6.0 * np.sqrt(stone)
    light = .50 + .030 * big + .030 * mid + .020 * fine + np.where(stone > .05, sl, 0)
    save(6, h, light, .93 - .2 * (stone > .1), .10)


def concrete():
    big, mid, fine = noise(1, 8, 71), noise(8, 40, 72), noise(60, 240, 73)
    stain = np.clip(noise(1, 10, 74) - .3, 0, 2)
    save(7, .5 * mid + .5 * fine, .50 + .035 * big + .02 * mid + .025 * fine - .055 * stain, .85 + .03 * fine, .10)


if __name__ == "__main__":
    for f in (plaster, bricks, wood, tin, cloth, leaves, dust, concrete):
        f()
    a = [cv2.imread(str(OUT / f"surface_{i}.png"), -1) for i in range(8)]
    cv2.imwrite(str(OUT / "surfaces.png"), np.hstack(a))              # the engine cuts it into 8 layers, see surfaces.png.import
    for i in range(8):
        (OUT / f"surface_{i}.png").unlink()
    show = [np.vstack([cv2.cvtColor(i[..., 0], cv2.COLOR_GRAY2BGR), i[..., :3]]) for i in a]
    cv2.imwrite("/tmp/surf.jpg", cv2.resize(np.hstack(show), None, fx=.5, fy=.5))
