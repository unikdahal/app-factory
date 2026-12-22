"""Builds the street: houses, wires, tree, cow, scooter, ground. python3 look/make/street.py
The light is worked out here once: lit or in shade with a hard edge. The phone only shows colours.
Output: look/baked/street.msh, street_sway.msh, ground_far.png, ground_near.png"""
import pathlib
import struct

import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
SUN = np.array([-.80, .42, -.50])
SUN /= np.linalg.norm(SUN)
rng = np.random.default_rng(4)


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) / 255


BRICK, BRICK2, CREAM, ROSE, SAND, OCHRE = map(rgb, ("#B5563C", "#A24A35", "#F0D6A8", "#DE9A78", "#E3B98C", "#E0A04E"))
WOOD, DARK, TIN, TANK, LEAF, LEAF2 = map(rgb, ("#7A4A38", "#3A2C46", "#C9B4A6", "#4A4560", "#7F8F45", "#94A050"))
WHITE, SLATE, PLUM, STONE = map(rgb, ("#F6F0E2", "#8C93AD", "#7B4A62", "#CDA887"))
LIT = np.array([1.06, .985, .88])
SHADE = np.array([.60, .47, .66])
LIFT = np.array([.030, .012, .070])


def shade(c, lit):
    return np.clip(c * LIT, 0, 1) if lit else np.clip(c * SHADE + LIFT, 0, 1)


class Mesh:
    def __init__(self):
        self.p, self.c, self.t, self.cast = [], [], [], []
        self.n = 0

    def poly(self, pts, col, sway=None, lit=None, cast=True, two=False, low=None):
        """A flat piece. low: how much darker the lowest points are, for weight at the ground."""
        pts = np.asarray(pts, float)
        nrm = np.cross(pts[1] - pts[0], pts[2] - pts[0])
        nrm = nrm / (np.linalg.norm(nrm) + 1e-12)
        if lit is None:
            lit = nrm @ SUN > .02
        col = shade(np.asarray(col), lit)
        for i, q in enumerate(pts):
            k = 1.0
            if low is not None:
                k = 1 - low * np.clip(1 - q[1] / 1.6, 0, 1)
            self.p.append(q)
            self.c.append(np.append(np.clip(col * k, 0, 1), 0 if sway is None else sway[i]))
        for i in range(1, len(pts) - 1):
            self.t.append((self.n, self.n + i, self.n + i + 1))
            if two:
                self.t.append((self.n, self.n + i + 1, self.n + i))
            self.cast.append(cast)
        self.n += len(pts)

    def hull(self, a, b, col, **k):
        """Side walls between two rings of points, and the top."""
        n = len(a)
        for i in range(n):
            j = (i + 1) % n
            self.poly([a[i], a[j], b[j], b[i]], col, **k)
        self.poly(b, col, **k)


class Place:
    """A small local frame: x along the front, y up, z out of the front."""

    def __init__(self, m, x, z, yaw):
        self.m, self.o = m, np.array([x, 0, z], float)
        c, s = np.cos(yaw), np.sin(yaw)
        self.r = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])

    def w(self, p):
        return np.asarray(p, float) @ self.r.T + self.o

    def box(self, lo, hi, col, top=None, **k):
        (x0, y0, z0), (x1, y1, z1) = lo, hi
        a = self.w([(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)])
        b = self.w([(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)])
        for i in range(4):
            j = (i + 1) % 4
            self.m.poly([a[i], a[j], b[j], b[i]], col, **k)
        kk = {q: v for q, v in k.items() if q != "low"}
        self.m.poly(b, col if top is None else top, **kk)
        if y0 > .3:
            self.m.poly(a[::-1], col, **kk)

    def quad(self, pts, col, **k):
        self.m.poly(self.w(pts), col, **k)

    def tube(self, a, b, r, col, n=6, **k):
        a, b = np.array(a, float), np.array(b, float)
        d = (b - a) / np.linalg.norm(b - a)
        u = np.cross(d, [0, 1, 0] if abs(d[1]) < .9 else [1, 0, 0])
        u /= np.linalg.norm(u)
        v = np.cross(d, u)
        an = np.arange(n) * 2 * np.pi / n
        ra, rb = (r, r) if np.isscalar(r) else r
        A = [a + ra * (np.cos(t) * u + np.sin(t) * v) for t in an]
        B = [b + rb * (np.cos(t) * u + np.sin(t) * v) for t in an]
        A, B = self.w(A), self.w(B)
        for i in range(n):
            j = (i + 1) % n
            self.m.poly([A[i], A[j], B[j], B[i]], col, **k)
        self.m.poly(B, col, **k)
        self.m.poly(A[::-1], col, **k)


def window(h, x, y, z, w, t, col, shut):
    f = WHITE * .92
    h.box((x - w / 2 - .09, y - .09, z), (x + w / 2 + .09, y + t + .09, z + .07), f, cast=False)
    h.quad([(x - w / 2, y, z + .075), (x + w / 2, y, z + .075), (x + w / 2, y + t, z + .075), (x - w / 2, y + t, z + .075)], DARK, lit=False, cast=False)
    h.box((x - w / 2 - .16, y - .16, z), (x + w / 2 + .16, y - .08, z + .20), f, cast=False)
    if shut:
        for s in (-1, 1):
            a = x + s * w / 2
            h.box((min(a, a + s * w * .5), y, z + .08), (max(a, a + s * w * .5), y + t, z + .13), col, cast=False)
    else:
        for i in range(1, 4):
            q = x - w / 2 + w * i / 4
            h.quad([(q - .02, y, z + .085), (q + .02, y, z + .085), (q + .02, y + t, z + .085), (q - .02, y + t, z + .085)], TIN * .8, lit=False, cast=False)


def house(m, x, z, yaw, w, d, floors, col, trim, door=True, tank=True, awning=False, bare=False, seed=0):
    r = np.random.default_rng(seed)
    h = Place(m, x, z, yaw)
    fh = 3.0
    H = floors * fh + .3
    h.box((-w / 2, 0, -d), (w / 2, H, 0), col, top=SAND, low=.22)
    h.box((-w / 2 - .06, 0, -d - .06), (w / 2 + .06, .55, .06), trim * .85, low=.25, cast=False)     # foot of the wall
    for f in range(1, floors):
        h.box((-w / 2 - .10, f * fh, -d), (w / 2 + .10, f * fh + .22, .14), trim)
    p = .75                                                                    # wall round the flat roof
    for a, b in [((-w / 2 - .08, H, -.16), (w / 2 + .08, H + p, .10)), ((-w / 2 - .08, H, -d - .1), (w / 2 + .08, H + p, -d + .16)),
                 ((-w / 2 - .08, H, -d), (-w / 2 + .16, H + p, 0)), ((w / 2 - .16, H, -d), (w / 2 + .08, H + p, 0))]:
        h.box(a, b, col if r.random() < .5 else trim)
    n = max(2, int(w / 2.6))
    at = [(-w / 2 + w * (i + .5) / n) for i in range(n)]
    door_i = r.integers(0, n) if door else -1
    for f in range(floors):
        for i, q in enumerate(at):
            if f == 0 and i == door_i:
                h.box((q - .72, 0, 0), (q + .72, 2.35, .08), trim * .9, cast=False)
                h.quad([(q - .58, .06, .09), (q + .58, .06, .09), (q + .58, 2.2, .09), (q - .58, 2.2, .09)], WOOD, cast=False)
                h.quad([(q - .02, .06, .1), (q + .02, .06, .1), (q + .02, 2.2, .1), (q - .02, 2.2, .1)], DARK, lit=False, cast=False)
                h.box((q - .95, 0, 0), (q + .95, .16, .75), STONE)
            elif r.random() < .86:
                window(h, q, f * fh + 1.05, 0, 1.05, 1.25, [SLATE, PLUM, WOOD][r.integers(0, 3)], r.random() < .55)
    if floors > 1 and r.random() < .8:                                           # balcony with its shadow below
        q = at[r.integers(0, n)]
        h.box((q - 1.35, fh - .02, 0), (q + 1.35, fh + .14, 1.05), trim)
        for k in np.linspace(-1.3, 1.3, 9):
            h.box((q + k - .025, fh + .14, .98), (q + k + .025, fh + 1.0, 1.03), DARK, cast=False)
        h.box((q - 1.35, fh + .98, .95), (q + 1.35, fh + 1.05, 1.05), DARK)
        h.quad([(q - 1.35, fh - .75, .02), (q + 1.35, fh - .75, .02), (q + 1.35, fh, .02), (q - 1.35, fh, .02)], col, lit=False, cast=False)
    if awning:
        for i in range(8):
            a, b = -w / 2 + .3 + i * (w - .6) / 8, -w / 2 + .3 + (i + 1) * (w - .6) / 8
            c = [OCHRE, WHITE][i % 2]
            h.quad([(a, 2.35, 1.5), (b, 2.35, 1.5), (b, 2.95, .02), (a, 2.95, .02)], c, two=False)
            h.quad([(a, 2.10, 1.5), (b, 2.10, 1.5), (b, 2.36, 1.5), (a, 2.36, 1.5)], c, cast=False)
        h.quad([(-w / 2 + .3, 1.4, .1), (w / 2 - .3, 1.4, .1), (w / 2 - .3, 2.9, .1), (-w / 2 + .3, 2.9, .1)], col, lit=False, cast=False)
    if bare:                                                                     # plaster gone, brick shows
        for _ in range(16):
            q, y = r.uniform(-w / 2 + .3, w / 2 - .8), r.uniform(.6, H - .6)
            for k in range(r.integers(2, 5)):
                h.quad([(q + k * .34, y, .02), (q + k * .34 + .31, y, .02), (q + k * .34 + .31, y + .13, .02), (q + k * .34, y + .13, .02)], BRICK, cast=False)
                h.quad([(q + k * .34 + .17, y + .16, .02), (q + k * .34 + .48, y + .16, .02), (q + k * .34 + .48, y + .29, .02), (q + k * .34 + .17, y + .29, .02)], BRICK2, cast=False)
    if tank:
        q, e = r.uniform(-w / 2 + 1.2, w / 2 - 1.2), -d * .55
        for s in (-.5, .5):
            for u in (-.5, .5):
                h.box((q + s - .06, H, e + u - .06), (q + s + .06, H + 1.0, e + u + .06), DARK)
        h.box((q - .8, H + 1.0, e - .8), (q + .8, H + 1.1, e + .8), STONE)
        h.tube((q, H + 1.1, e), (q, H + 2.3, e), (.72, .66), TANK, 10)
        h.tube((q, H + 2.3, e), (q, H + 2.55, e), (.5, .22), TANK, 10)
    if r.random() < .6:                                                          # a dish and a pole
        q = r.uniform(-w / 2 + .6, w / 2 - .6)
        h.tube((q, H, -.8), (q, H + 2.2, -.8), .03, DARK, 4)
        h.tube((q, H + 2.0, -.8), (q + .5, H + 2.0, -.8), .02, DARK, 4)
    return h, H


def blob(m, c, r, col, seed, flat=.8, sway=0.0, n=2, dark=None):
    """A soft lump of leaves. Lit or in shade for each facet, so the edge is hard."""
    t = (1 + 5 ** .5) / 2
    v = np.array([(-1, t, 0), (1, t, 0), (-1, -t, 0), (1, -t, 0), (0, -1, t), (0, 1, t), (0, -1, -t), (0, 1, -t), (t, 0, -1), (t, 0, 1), (-t, 0, -1), (-t, 0, 1)], float)
    f = [(0, 11, 5), (0, 5, 1), (0, 1, 7), (0, 7, 10), (0, 10, 11), (1, 5, 9), (5, 11, 4), (11, 10, 2), (10, 7, 6), (7, 1, 8),
         (3, 9, 4), (3, 4, 2), (3, 2, 6), (3, 6, 8), (3, 8, 9), (4, 9, 5), (2, 4, 11), (6, 2, 10), (8, 6, 7), (9, 8, 1)]
    v /= np.linalg.norm(v, axis=1)[:, None]
    tri = [v[list(x)] for x in f]
    for _ in range(n):
        nt = []
        for a, b, c2 in tri:
            ab, bc, ca = [(q / np.linalg.norm(q)) for q in (a + b, b + c2, c2 + a)]
            nt += [np.array(q) for q in ((a, ab, ca), (ab, b, bc), (ca, bc, c2), (ab, bc, ca))]
        tri = nt
    ph = np.random.default_rng(seed).uniform(0, 6, 6)
    for q in tri:
        k = 1 + .13 * np.sin(q[:, 0] * 5 + ph[0]) * np.sin(q[:, 1] * 6 + ph[1]) + .08 * np.sin(q[:, 2] * 9 + ph[2])
        w = q * k[:, None] * r * np.array([1, flat, 1]) + c
        m.poly(w, col, sway=[sway] * 3)


def tree(m, x, z, s, seed, leaf=LEAF):
    r = np.random.default_rng(seed)
    h = Place(m, x, z, 0)
    h.tube((0, 0, 0), (.1 * s, 2.3 * s, .05), (.30 * s, .20 * s), WOOD, 8)
    for a in r.uniform(0, 6.28, 4):
        h.tube((.1 * s, 2.1 * s, 0), (1.3 * s * np.cos(a), 3.6 * s, 1.3 * s * np.sin(a)), (.15 * s, .07 * s), WOOD, 5)
    for i in range(7):
        a = i * 2.4 + r.uniform(0, .5)
        q = (0 if i == 0 else r.uniform(1.1, 1.8)) * s
        blob(m, np.array([x + q * np.cos(a), (4.6 if i == 0 else r.uniform(3.6, 4.7)) * s, z + q * np.sin(a)]),
             r.uniform(1.15, 1.55) * s, leaf if i % 2 else leaf * 1.08, seed * 10 + i, .78, sway=.35, n=2 if i < 1 else 1)


def wire(m, a, b, sag, th=.022, col=DARK):
    a, b = np.array(a, float), np.array(b, float)
    pts = [a + (b - a) * t - np.array([0, sag * 4 * t * (1 - t), 0]) for t in np.linspace(0, 1, 13)]
    for p, q in zip(pts[:-1], pts[1:]):
        u = np.array([0, th, 0])
        m.poly([p - u, q - u, q + u, p + u], col, lit=False, two=True)
        s = np.cross(q - p, [0, 1, 0]); s = s / np.linalg.norm(s) * th
        m.poly([p - s, q - s, q + s, p + s], col, lit=False, two=True)
    return pts


def pole(m, x, z, hgt=7.2):
    h = Place(m, x, z, 0)
    h.tube((0, 0, 0), (0, hgt, 0), (.14, .09), STONE * .9, 6)
    h.box((-.9, hgt - .7, -.05), (.9, hgt - .58, .05), WOOD)
    for q in (-.8, 0, .8):
        h.tube((q, hgt - .58, 0), (q, hgt - .36, 0), .05, WHITE, 5)
    return [np.array([x + q, hgt - .36, z]) for q in (-.8, 0, .8)]


def washing(m, a, b, seed):
    r = np.random.default_rng(seed)
    pts = np.array(wire(m, a, b, .35, .015))
    L = np.linalg.norm(np.array(b) - np.array(a))
    s = .06
    while s < .9:
        wd, ht = r.uniform(.6, 1.3), r.uniform(.7, 1.35)
        e = min(s + wd / L, .97)
        col = [ROSE, WHITE, OCHRE, SLATE, PLUM, CREAM][r.integers(0, 6)]
        n = 4
        for i in range(n):
            u0, u1 = s + (e - s) * i / n, s + (e - s) * (i + 1) / n
            t0, t1 = [np.array([np.interp(u, np.linspace(0, 1, 13), pts[:, k]) for k in range(3)]) for u in (u0, u1)]
            for j in range(3):
                d0, d1 = np.array([0, ht * j / 3, 0]), np.array([0, ht * (j + 1) / 3, 0])
                m.poly([t0 - d1, t1 - d1, t1 - d0, t0 - d0], col, sway=[(j + 1) / 3, (j + 1) / 3, j / 3, j / 3], two=True, lit=i % 2 == 0)
        s = e + r.uniform(.02, .08)


def scooter(m, x, z, yaw, col=ROSE):
    h = Place(m, x, z, yaw)
    for q in (-.62, .62):
        h.tube((q, .24, -.07), (q, .24, .07), .24, DARK, 12)
        h.tube((q, .24, -.08), (q, .24, .08), .12, TIN, 8)
    h.box((-.95, .34, -.17), (-.25, .72, .17), col)
    h.box((-.95, .72, -.15), (-.10, .84, .15), DARK)
    h.box((-.25, .28, -.16), (.36, .36, .16), col * .9)
    h.quad([(.34, .30, .20), (.34, .30, -.20), (.50, .98, -.16), (.50, .98, .16)], col, two=True)
    h.tube((.62, .24, 0), (.44, 1.05, 0), .035, TIN, 5)
    h.tube((.42, 1.05, -.30), (.42, 1.05, .30), .028, DARK, 5)
    h.box((.46, .86, -.10), (.60, 1.04, .10), WHITE)


def crate(m, x, z, yaw, s=.36, y=0, col=OCHRE):
    h = Place(m, x, z, yaw)
    h.box((-s / 2, y, -s * .36), (s / 2, y + s * .8, s * .36), col * .9)
    for k in (.18, .50, .82):
        for zf in (s * .36 + .006,):
            h.quad([(-s / 2, y + s * .8 * k - .02, zf), (s / 2, y + s * .8 * k - .02, zf), (s / 2, y + s * .8 * k + .02, zf), (-s / 2, y + s * .8 * k + .02, zf)], WOOD, cast=False)


def cow(m, x, z, yaw):
    from skimage.measure import marching_cubes
    import fast_simplification
    import figure as F
    def f(p):
        q = F.mir(p)
        d = F.cone(p, (0, 1.02, -.62), (0, 1.0, .52), .30, .29, (1, 1.1, 1))
        d = F.su(d, F.cone(p, (0, 1.12, .55), (0, 1.38, .98), .17, .12), .12)
        d = F.su(d, F.cone(p, (0, 1.40, 1.0), (0, 1.16, 1.34), .125, .075), .05)
        d = F.su(d, F.cone(q, (.08, 1.44, .98), (.25, 1.42, .94), .035, .045, (1, .7, 1)), .02)
        d = F.su(d, F.ell(p, (0, 1.30, .28), (.12, .14, .16)), .08)
        for zz in (.42, -.62):
            d = F.su(d, F.cone(q, (.17, .85, zz), (.16, .02, zz + .02), .10, .052), .06)
        return F.su(d, F.cone(p, (0, 1.15, -.90), (0, .55, -1.0), .03, .03), .03)
    v, n, t = F.mesh_of(f, (-.5, -.05, -1.2), (.5, 1.7, 1.55), .03, 900)
    h = Place(m, x, z, yaw)
    w = h.w(v)
    for a in t:
        c = v[a].mean(0)
        patch = np.sin(c[0] * 7 + 1) + np.sin(c[1] * 5) + np.sin(c[2] * 6 + 2) > 1.15
        m.poly(w[a], WOOD * 1.1 if patch else WHITE)
    for s in (-1, 1):
        h.tube((s * .07, 1.50, .98), (s * .15, 1.66, .96), (.022, .008), STONE, 5)


def build():
    m = Mesh()
    s = Mesh()
    cols = [CREAM, ROSE, BRICK, SAND, CREAM * .96, OCHRE * 1.02, ROSE * 1.05]
    # The view behind the bowler: a narrow street that runs away, houses on both sides.
    house(m, -8.6, -37.5, .18, 9.5, 8, 2, CREAM, ROSE, seed=3, awning=True)
    house(m, 9.2, -38.5, -.22, 9.0, 8, 3, BRICK, CREAM, seed=5)
    house(m, -7.6, -52, .55, 9, 8, 3, ROSE, CREAM, seed=8, tank=True)
    house(m, 7.0, -54, -.55, 9, 8, 2, SAND, BRICK, seed=9)
    house(m, .5, -72, 0, 11, 7, 2, CREAM, BRICK, seed=12)
    # The rest of the ring.
    k = 0
    for deg in list(range(36, 172, 19)) + list(range(190, 330, 19)):
        a = np.radians(deg)
        R = 36.5 + 1.8 * np.sin(deg)
        x, z = R * np.sin(a), -R * np.cos(a)
        house(m, x, z, np.arctan2(-x, -z) + .06 * np.sin(deg * 3), 9 + 2 * np.sin(deg * 7), 8, 1 + (k * 7 + 1) % 3, cols[k % len(cols)],
              [BRICK, CREAM, ROSE][k % 3], seed=20 + k, awning=k % 4 == 1, bare=cols[k % len(cols)][2] > .5 and k % 3 == 0, tank=k % 2 == 0)
        k += 1
    # A low brick wall, left and right of the street mouth.
    for x0, x1, z0 in [(-16.5, -12.4, -35.0), (13.0, 17.4, -34.6)]:
        h = Place(m, 0, z0, 0)
        for c in range(6):
            off = .22 * (c % 2)
            for i in np.arange(x0, x1, .46):
                h.box((i + off, c * .2, -.16), (i + off + .43, c * .2 + .185, .16), BRICK if (int(i * 7) + c) % 3 else BRICK2, cast=c in (0, 5))
    tree(m, -14.8, -31.5, 1.15, 2)
    tree(m, 22, -26, 1.0, 5, LEAF2)
    tree(m, -29, 13, 1.2, 6)
    tree(m, 9, 31.5, 1.1, 7, LEAF2)
    A, B, C, D = pole(m, -5.2, -34.0), pole(m, 14.6, -31.2, 7.6), pole(m, -26.0, -21.5), pole(m, 30.5, -9)
    E = pole(m, -4.2, -50, 7)
    for a, b, g in [(A, B, .9), (A, C, 1.0), (B, D, 1.0), (A, E, .7)]:
        for p, q in zip(a, b):
            last = wire(m, p, q, g)
    # The kite that has been in the wires since the first match.
    p = A[1] + (B[1] - A[1]) * .40 - np.array([0, .86 + .55, 0])
    for q, col in [([(0, .75, 0), (-.55, 0, 0), (0, -.75, 0)], OCHRE), ([(0, .75, 0), (0, -.75, 0), (.55, 0, 0)], BRICK * 1.15)]:
        r = np.array([[.82, -.57, 0], [.57, .82, 0], [0, 0, 1]])
        s.poly(np.array(q) @ r.T + p, col, sway=[.35, .5, .7], two=True, lit=True)
    tail = [p + np.array([.43, -.62, 0]) + np.array([.10 * np.sin(i * 1.3), -.26 * i, 0]) for i in range(6)]
    for i in range(5):
        s.poly([tail[i], tail[i] + [.07, 0, 0], tail[i + 1] + [.07, 0, 0], tail[i + 1]], WHITE, sway=[.7 + .06 * i] * 2 + [.76 + .06 * i] * 2, two=True, lit=True)
    washing(s, (-12.8, 6.0, -37.0), (-5.0, 5.6, -36.4), 3)
    washing(s, (6.0, 6.3, -37.6), (13.0, 6.0, -36.0), 5)
    washing(s, (31.5, 5.2, 4), (29.5, 5.0, 14), 8)
    washing(s, (-31, 5.2, -4), (-32, 5.0, -13), 9)
    scooter(m, 5.6, -34.4, .35)
    scooter(m, -30.8, 3, 1.3, SLATE)
    cow(m, -10.6, -33.6, 1.15)
    for x, z, yaw, y in [(8.4, -34.6, .2, 0), (8.85, -34.5, -.1, 0), (8.6, -34.55, .4, .3), (-3.4, -34.8, .1, 0), (28, 15, .3, 0), (28.4, 15.3, 1, 0)]:
        crate(m, x, z, yaw, .46, y, OCHRE if y == 0 else SLATE)
    for x, z in [(11.2, -33.9), (11.5, -33.7)]:
        h = Place(m, x, z, .2)
        h.tube((0, 0, 0), (0, .22, 0), .36, DARK, 10)
    # Hills far away, one behind the other, already the colour of the air.
    for R, base, hgt, col, f in [(150, 0, 15, rgb("#E79A73"), 1.0), (125, 0, 8.5, rgb("#D1866F"), 2.1)]:
        n = 72
        ring = [(R * np.sin(t), hgt * (.55 + .28 * np.sin(3 * t * f + 1) + .17 * np.sin(7 * t * f + 2)), -R * np.cos(t)) for t in np.linspace(0, 2 * np.pi, n + 1)]
        for a, b in zip(ring[:-1], ring[1:]):
            i = m.n
            for q in ((a[0], -1, a[2]), (b[0], -1, b[2]), b, a):
                m.p.append(np.array(q, float)); m.c.append(np.append(col, -1.0))
            m.t += [(i, i + 1, i + 2), (i, i + 2, i + 3)]; m.cast += [False, False]; m.n += 4
    # Clouds: flat shapes, soft on top, lit from below. They stand still, like on a warm evening.
    r = np.random.default_rng(11)
    for i in range(15):
        az, el = -3.05 + i * .43 + r.uniform(-.1, .1), r.uniform(.17, .52)
        wd, ht = r.uniform(.16, .34), r.uniform(.022, .045)
        for layer, (k, col) in enumerate([(1.0, rgb("#F0B98F") if el < .32 else rgb("#D9948A")), (.42, rgb("#FFDDA8") if el < .32 else rgb("#F2B08E"))]):
            n = 40
            u = np.linspace(-1, 1, n)
            top = np.zeros(n)
            rr = np.random.default_rng(100 + i)
            for _ in range(8):
                c, w, q = rr.uniform(-.75, .75), rr.uniform(.16, .40), rr.uniform(.5, 1)
                top = np.maximum(top, q * np.sqrt(np.clip(1 - ((u - c) / w) ** 2, 0, 1)))
            top = np.maximum(top, .16 * np.sqrt(np.clip(1 - u ** 2, 0, 1))) * k
            D = 200 - layer
            at = lambda a, e: np.array([D * np.sin(a), D * np.tan(e), -D * np.cos(a)])
            for j in range(n - 1):
                b = m.n
                for q in (at(az + u[j] * wd, el), at(az + u[j + 1] * wd, el), at(az + u[j + 1] * wd, el + top[j + 1] * ht), at(az + u[j] * wd, el + top[j] * ht)):
                    m.p.append(q); m.c.append(np.append(col, -1.0))
                m.t += [(b, b + 1, b + 2), (b, b + 2, b + 3)]; m.cast += [False, False]; m.n += 4
    return m, s


def save(m, name):
    p, c, t = np.array(m.p, "<f4"), np.array(m.c, "<f4"), np.array(m.t, "<i4")[:, ::-1]
    # Points with the same place and colour are one point.
    key = np.concatenate([np.round(p, 4), np.round(c, 3)], 1)
    _, i, inv = np.unique(key, axis=0, return_index=True, return_inverse=True)
    p, c, t = p[i], c[i], inv.reshape(-1)[t].astype("<i4")
    with open(OUT / f"{name}.msh", "wb") as f:
        f.write(struct.pack("<4sII", b"MSH1", len(p), len(t)))
        f.write(p.tobytes()); f.write(c.tobytes()); f.write(t.tobytes())
    print(name, len(p), "points", len(t), "triangles")


def noise(n, cells, seed):
    r = np.random.default_rng(seed).random((cells + 3, cells + 3)).astype(np.float32)
    g = np.linspace(1, cells + 1, n, dtype=np.float32)
    x, y = np.meshgrid(g, g)
    return cv2.remap(r, x, y, cv2.INTER_CUBIC)


def ground(m, s, name, x0, x1, z0, z1, w, h, near):
    """Three soft fields the phone cuts with a hard edge: red shade, green lighter dust, blue chalk."""
    S = 2
    W, H = w * S, h * S
    kx, kz = W / (x1 - x0), H / (z1 - z0)
    px = lambda x, z: np.stack([(np.asarray(x) - x0) * kx, (np.asarray(z) - z0) * kz], -1)
    shadow = np.zeros((H, W), np.uint8)
    for q in (m, s):
        P = np.array(q.p); T = np.array(q.t)
        keep = np.array(q.cast + [True] * (len(T) - len(q.cast))) if len(q.cast) >= len(T) else np.ones(len(T), bool)
        P2 = P - SUN * (P[:, 1] / SUN[1])[:, None]
        for a in T[keep[:len(T)]]:
            if P[a, 1].min() < -.5 or np.abs(P[a]).max() > 90:
                continue
            cv2.fillConvexPoly(shadow, (px(P2[a, 0], P2[a, 2]) * 16).astype(np.int32), 255, cv2.LINE_8, 4)
    n = max(W, H)
    if near:
        tone = .5 + .55 * (noise(n, 26, 1) - .5) + .45 * (noise(n, 70, 2) - .5) + .30 * (noise(n, 190, 3) - .5)
        tone = tone[:H, :W]
        zz, xx = np.meshgrid(np.linspace(z0, z1, H, dtype=np.float32), np.linspace(x0, x1, W, dtype=np.float32), indexing="ij")
        tone += .34 * np.clip(1 - np.abs(xx) / 1.25, 0, 1) ** .7                     # the beaten strip
        for cz in (-1.0, -14.6):
            tone += .28 * np.exp(-((xx + .35) ** 2 / .5 + (zz - cz) ** 2 / .9))
        tone -= .5 * (np.exp(-((xx - 1.9 - .12 * np.sin(zz * .9)) / .07) ** 2) + np.exp(-((xx - 2.45 - .12 * np.sin(zz * .9)) / .07) ** 2)) * (noise(n, 60, 9)[:H, :W] > .32)
    else:
        tone = .46 + .8 * (noise(n, 14, 5) - .5) + .45 * (noise(n, 40, 6) - .5) + .25 * (noise(n, 130, 7) - .5)
        tone = tone[:H, :W]
    chalk = np.zeros((H, W), np.uint8)
    def line(x_a, z_a, x_b, z_b, t):
        # A hand drew it: thick, thin, and not quite straight.
        k = max(8, int(np.hypot(x_b - x_a, z_b - z_a) * 14))
        u = np.linspace(0, 1, k)
        r = np.random.default_rng(int(abs(x_a * 91 + z_a * 37) * 10))
        wob = np.convolve(r.normal(0, 1, k + 8), np.ones(9) / 9, "valid") * .02
        th = t * (1 + .35 * np.convolve(r.normal(0, 1, k + 8), np.ones(9) / 9, "valid"))
        q = px(x_a + (x_b - x_a) * u + wob, z_a + (z_b - z_a) * u + wob)
        for a, b, c in zip(q[:-1], q[1:], th):
            cv2.line(chalk, tuple(int(v * 16) for v in a), tuple(int(v * 16) for v in b), 255, max(1, int(c * kx)), cv2.LINE_AA, 4)
    if near:
        line(-1.35, -.95, 1.35, -.95, .055); line(-1.25, 1.1, 1.25, 1.1, .05)
        line(-1.2, 1.35, -1.2, -1.0, .045); line(1.2, 1.35, 1.2, -1.0, .045)
        line(-1.35, -14.05, 1.35, -14.05, .055); line(-1.2, -16.0, 1.2, -16.0, .05)
        line(-1.2, -14.0, -1.2, -16.1, .045); line(1.2, -14.0, 1.2, -16.1, .045)
    else:
        t = np.radians(np.arange(0, 361, 1.5))
        for a, b in zip(t[:-1], t[1:]):
            line(32 * np.sin(a), -32 * np.cos(a), 32 * np.sin(b), -32 * np.cos(b), .17)
    soft = 9 if near else 5
    f = lambda a: cv2.resize(cv2.GaussianBlur(a, (0, 0), soft * .5), (w, h), interpolation=cv2.INTER_AREA)
    img = np.stack([f(chalk), np.clip(f(tone.astype(np.float32)) * 255, 0, 255).astype(np.uint8), f(shadow)], -1)
    cv2.imwrite(str(OUT / f"{name}.png"), img)
    print(name, img.shape, "shade", round(float((img[..., 2] > 127).mean()), 2))


if __name__ == "__main__":
    m, s = build()
    save(m, "street")
    save(s, "street_sway")
    ground(m, s, "ground_far", -48, 48, -48, 48, 2048, 2048, False)
    ground(m, s, "ground_near", -4, 4, -20, 8, 768, 2688, True)
