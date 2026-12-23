"""Builds the street: houses, wires, tree, cow, scooter, ground. python3 look/make/street.py
The light is followed with real rays (pip install embreex trimesh).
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


PLASTER, BRICKS, WOODEN, METAL, CLOTH, LEAFY, DUSTY, CONCRETE, GLASS, AIR = range(10)


class Mesh:
    """Flat pieces first. Light and fine points come at the end, in bake()."""

    def __init__(self):
        self.f = []

    def poly(self, pts, col, sway=None, lit=None, cast=True, two=False, low=None, mat=None, nrm=None, keep=False):
        pts = np.asarray(pts, float)
        n = np.cross(pts[1] - pts[0], pts[2] - pts[0])
        if np.linalg.norm(n) < 1e-9:
            n = np.cross(pts[2] - pts[0], pts[-1] - pts[0])
        n = n / (np.linalg.norm(n) + 1e-12)
        if mat is None:
            mat = GLASS if lit is False and np.allclose(col, DARK) else CLOTH if sway is not None else PLASTER
        N = np.tile(n, (len(pts), 1)) if nrm is None else np.asarray(nrm, float)
        S = np.zeros(len(pts)) if sway is None else np.asarray(sway, float)
        self.f.append((pts, np.clip(np.asarray(col, float), 0, 1), mat, S, cast, N, n, keep))
        if two:
            self.f.append((pts[::-1], np.clip(np.asarray(col, float), 0, 1), mat, S[::-1], cast, -N[::-1], -n, keep))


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
            h.box((min(a, a + s * w * .5), y, z + .08), (max(a, a + s * w * .5), y + t, z + .13), col, cast=False, mat=WOODEN)
    else:
        for i in range(1, 4):
            q = x - w / 2 + w * i / 4
            h.quad([(q - .02, y, z + .085), (q + .02, y, z + .085), (q + .02, y + t, z + .085), (q - .02, y + t, z + .085)], TIN * .55, lit=False, cast=False, mat=METAL)


def house(m, x, z, yaw, w, d, floors, col, trim, door=True, tank=True, awning=False, bare=False, seed=0, door_at=None):
    r = np.random.default_rng(seed)
    h = Place(m, x, z, yaw)
    fh = 3.0
    H = floors * fh + .3
    wall = BRICKS if col[2] < .3 and col[1] < .4 else PLASTER
    h.box((-w / 2, 0, -d), (w / 2, H, 0), col, top=SAND, low=.22, mat=wall)
    h.box((-w / 2 - .06, 0, -d - .06), (w / 2 + .06, .55, .06), trim * .85, low=.25, cast=False, mat=CONCRETE)     # foot of the wall
    for f in range(1, floors):
        h.box((-w / 2 - .10, f * fh, -d), (w / 2 + .10, f * fh + .22, .14), trim)
    p = .75                                                                    # wall round the flat roof
    for a, b in [((-w / 2 - .08, H, -.16), (w / 2 + .08, H + p, .10)), ((-w / 2 - .08, H, -d - .1), (w / 2 + .08, H + p, -d + .16)),
                 ((-w / 2 - .08, H, -d), (-w / 2 + .16, H + p, 0)), ((w / 2 - .16, H, -d), (w / 2 + .08, H + p, 0))]:
        h.box(a, b, col if r.random() < .5 else trim)
    n = max(2, int(w / 2.6))
    at = [(-w / 2 + w * (i + .5) / n) for i in range(n)]
    door_i = r.integers(0, n) if door else -1
    if door_at is not None:
        door_i = door_at
    for f in range(floors):
        for i, q in enumerate(at):
            if f == 0 and i == door_i:
                h.box((q - .72, 0, 0), (q + .72, 2.35, .08), trim * .9, cast=False)
                h.quad([(q - .58, .06, .09), (q + .58, .06, .09), (q + .58, 2.2, .09), (q - .58, 2.2, .09)], WOOD, cast=False, mat=WOODEN)
                h.quad([(q - .02, .06, .1), (q + .02, .06, .1), (q + .02, 2.2, .1), (q - .02, 2.2, .1)], DARK, lit=False, cast=False)
                h.box((q - .95, 0, 0), (q + .95, .16, .75), STONE, mat=CONCRETE)
            elif r.random() < .86:
                window(h, q, f * fh + 1.05, 0, 1.05, 1.25, [SLATE, PLUM, WOOD][r.integers(0, 3)], r.random() < .55)
    if floors > 1 and r.random() < .8:                                           # balcony with its shadow below
        q = at[r.integers(0, n)]
        h.box((q - 1.35, fh - .02, 0), (q + 1.35, fh + .14, 1.05), trim)
        for k in np.linspace(-1.3, 1.3, 9):
            h.box((q + k - .025, fh + .14, .98), (q + k + .025, fh + 1.0, 1.03), DARK, cast=False)
        h.box((q - 1.35, fh + .98, .95), (q + 1.35, fh + 1.05, 1.05), DARK)
    details(h, w, d, floors, fh, at, door_i, trim, col, seed)
    if awning:
        for i in range(8):
            a, b = -w / 2 + .3 + i * (w - .6) / 8, -w / 2 + .3 + (i + 1) * (w - .6) / 8
            c = [OCHRE, WHITE][i % 2]
            h.quad([(a, 2.35, 1.5), (b, 2.35, 1.5), (b, 2.95, .02), (a, 2.95, .02)], c, two=True, mat=CLOTH)
            h.quad([(a, 2.10, 1.5), (b, 2.10, 1.5), (b, 2.36, 1.5), (a, 2.36, 1.5)], c, cast=False, two=True, mat=CLOTH)
    if bare:                                                                     # plaster gone, brick shows
        for _ in range(3):
            q, y, k = r.uniform(-w / 2 + .9, w / 2 - .9), r.uniform(.7, H - .9), r.uniform(.45, .95)
            n = 11
            ring = [(q + k * (1 + .28 * np.sin(3.1 * i + y)) * np.cos(2 * np.pi * i / n), y + .7 * k * (1 + .25 * np.sin(2.3 * i)) * np.sin(2 * np.pi * i / n), .012) for i in range(n)]
            h.quad(ring, BRICK * 1.05, cast=False, mat=BRICKS)
    if tank:
        q, e = r.uniform(-w / 2 + 1.2, w / 2 - 1.2), -d * .55
        for s in (-.5, .5):
            for u in (-.5, .5):
                h.box((q + s - .06, H, e + u - .06), (q + s + .06, H + 1.0, e + u + .06), DARK)
        h.box((q - .8, H + 1.0, e - .8), (q + .8, H + 1.1, e + .8), STONE)
        h.tube((q, H + 1.1, e), (q, H + 2.3, e), (.72, .66), TANK, 16, mat=METAL)
        h.tube((q, H + 2.3, e), (q, H + 2.55, e), (.5, .22), TANK, 16, mat=METAL)
    if r.random() < .6:                                                          # a dish and a pole
        q = r.uniform(-w / 2 + .6, w / 2 - .6)
        h.tube((q, H, -.8), (q, H + 2.2, -.8), .03, DARK, 4)
        h.tube((q, H + 2.0, -.8), (q + .5, H + 2.0, -.8), .02, DARK, 4)
    return h, H


def details(h, w, d, floors, fh, at, door_i, trim, col, seed):
    """What people add to a house in thirty years: pipes, tin roofs over windows, plants, coolers, wires."""
    r = np.random.default_rng(seed + 500)
    H = floors * fh + .3
    for x in (-w / 2 + .22, w / 2 - .22)[:1 + int(r.random() < .5)]:                                  # rain pipe
        h.tube((x, .1, .10), (x, H - .1, .10), .05, [TIN * .7, col * .8, SLATE * .8][r.integers(0, 3)], 6, cast=False, mat=METAL)
        for y in np.arange(.8, H, 1.5):
            h.box((x - .09, y, 0), (x + .09, y + .07, .16), TIN * .5, cast=False, mat=METAL)
    for f in range(floors):
        for i, q in enumerate(at):
            if f == 0 and i == door_i:
                h.box((q + .82, 1.35, 0), (q + 1.04, 1.68, .09), TIN * .8, cast=False, mat=METAL)              # the meter
                h.tube((q + .93, 1.68, .05), (q + .93, H - .3, .05), .015, DARK, 4, cast=False)
                continue
            y = f * fh + 1.05
            k = r.random()
            if k < .34:                                                                                        # a tin sheet against sun and rain
                c = [TIN, ROSE * .8, SLATE, OCHRE * .85][r.integers(0, 4)]
                for u in range(7):
                    a, b = q - .85 + u * 1.7 / 7, q - .85 + (u + 1) * 1.7 / 7
                    m0 = (a + b) / 2
                    h.quad([(a, y + 1.38, .62), (m0, y + 1.42, .62), (m0, y + 1.66, .02), (a, y + 1.62, .02)], c, two=True, mat=METAL)
                    h.quad([(m0, y + 1.42, .62), (b, y + 1.38, .62), (b, y + 1.62, .02), (m0, y + 1.66, .02)], c * .92, two=True, mat=METAL)
            elif k < .50 and f > 0:                                                                            # a cooler in the window
                h.box((q - .36, y - .04, .05), (q + .36, y + .66, .58), WHITE * .85, mat=METAL)
                for u in range(5):
                    h.box((q - .30, y + .06 + u * .11, .58), (q + .30, y + .10 + u * .11, .60), TIN * .45, cast=False, mat=METAL)
            elif k < .72 and f > 0:                                                                            # flower pots on the sill
                for u in (-.32, 0, .30):
                    h.tube((q + u, y - .08, .15), (q + u, y + .10, .15), (.07, .09), BRICK, 7, cast=False)
                    plant(h, q + u, y + .12, .17, .20, LEAF if u else LEAF2, seed * 7 + int(q * 10) + f, 12)
    if r.random() < .55:                                                                                       # a strip of older paint
        a = r.uniform(-w / 2 + .3, w / 2 - 2.6)
        h.quad([(a, .56, .012), (a + 2.2, .56, .012), (a + 2.2, 1.0 + r.uniform(0, .7), .012), (a, .95 + r.uniform(0, .7), .012)], col * .84, cast=False)


def pot(h, x, y, z, seed, size=1.0, tin=TIN):
    h.tube((x, y, z), (x, y + .24 * size, z), (.12 * size, .15 * size), tin, 9, mat=METAL)
    plant(h, x, y + .22 * size, z, .34 * size, LEAF if seed % 2 else LEAF2, 900 + seed)


def plant(h, x, y, z, r, col, seed, n=26):
    """Leaves that come out of the earth one by one, bend over and end in a point."""
    q = np.random.default_rng(seed)
    for i in range(n):
        a = i * 2.39996 + q.uniform(-.3, .3)
        up = q.uniform(.45, 1.25) if i % 4 else q.uniform(1.25, 1.5)
        d = np.array([np.cos(a), 0, np.sin(a)])
        s = np.array([-d[2], 0, d[0]]) * r * q.uniform(.16, .24)
        k = r * q.uniform(.85, 1.25)
        o = np.array([x, y, z]) + d * r * .10
        p1 = o + d * k * .32 * np.cos(up) + np.array([0, k * .55 * np.sin(up), 0])
        p2 = o + d * k * .80 * np.cos(up) + np.array([0, k * .92 * np.sin(up), 0])
        p3 = o + d * k * (1.15 * np.cos(up) + .10) + np.array([0, k * (.92 * np.sin(up) - .10), 0])
        c = col * q.uniform(.75, 1.25)
        for pts in ([o, p1 - s, p2 - s * .8], [o, p2 - s * .8, p2 + s * .8], [o, p2 + s * .8, p1 + s], [p2 - s * .8, p3, p2 + s * .8]):
            h.m.poly(h.w(pts), c, sway=[.02] * 3, two=True, mat=PLASTER)


def bulb(h, x, y, z, up=.35):
    h.tube((x, y + .16, z), (x, y + up, z), .008, DARK, 4, cast=False, lit=False)
    h.tube((x, y + .06, z), (x, y + .16, z), (.13, .03), TIN * .6, 10, cast=False, mat=METAL)
    h.tube((x, y - .02, z), (x, y + .07, z), (.028, .035), np.array([1., .93, .70]), 8, cast=False, lit=False)


def bench(h, x0, x1, z, y=.45):
    for q in (x0 + .1, x1 - .1):
        for u in (-.13, .13):
            h.box((q - .03, 0, z + u - .03), (q + .03, y - .05, z + u + .03), WOOD * .8, mat=WOODEN)
    h.box((x0, y - .05, z - .18), (x1, y, z + .18), WOOD * 1.15, mat=WOODEN)


def roof(m, s):
    """Home. The flat roof of the house with the tea shop, where the evenings happen."""
    h, y = Place(m, -8.6, -37.5, .18), 6.3
    g = Place(s, -8.6, -37.5, .18)
    for a in (-.8, .8):                                                          # the rope bed
        for b in (-.36, .36):
            h.tube((.9 + a * 1.12, y, -3.0 + b), (.9 + a * 1.12, y + .50, -3.0 + b), .035, WOOD, 7, mat=WOODEN)
    for b in (-.40, .40):
        h.tube((-.02, y + .40, -3.0 + b), (1.82, y + .40, -3.0 + b), .032, WOOD, 7, mat=WOODEN)
    for a in (-.02, 1.82):
        h.tube((a, y + .40, -3.40), (a, y + .40, -2.60), .032, WOOD, 7, mat=WOODEN)
    for i in range(16):
        q = .04 + i * .11
        h.box((q, y + .385, -3.39), (q + .075, y + .40, -2.61), CREAM * (.94 if i % 2 else .80), cast=i % 2 == 0, mat=CLOTH)
    h.box((1.28, y + .40, -3.34), (1.76, y + .54, -2.68), ROSE * .8, mat=CLOTH)
    h.box((1.30, y + .54, -3.30), (1.72, y + .60, -2.72), OCHRE * .9, mat=CLOTH)
    # Father's trunk
    h.box((2.55, y, -4.35), (3.55, y + .46, -3.80), np.array([.17, .25, .27]), mat=METAL)
    for q in (2.62, 3.02, 3.42):
        h.box((q, y - .01, -4.37), (q + .07, y + .48, -3.78), TIN * .55, mat=METAL)
    h.box((3.00, y + .30, -3.79), (3.11, y + .42, -3.75), OCHRE * .9, cast=False, mat=METAL)
    # stairs up from the house
    h.box((-4.4, y, -7.6), (-2.2, y + 2.25, -5.6), CREAM * .95, top=SAND)
    h.box((-4.55, y + 2.25, -7.75), (-2.05, y + 2.37, -5.40), ROSE)
    h.quad([(-3.75, y + .02, -5.59), (-2.85, y + .02, -5.59), (-2.85, y + 1.95, -5.59), (-3.75, y + 1.95, -5.59)], DARK, lit=False, cast=False)
    # water tank
    for a in (-.5, .5):
        for b in (-.5, .5):
            h.box((3.4 + a - .06, y, -6.6 + b - .06), (3.4 + a + .06, y + .9, -6.6 + b + .06), DARK)
    h.box((2.7, y + .9, -7.3), (4.1, y + 1.0, -5.9), STONE)
    h.tube((3.4, y + 1.0, -6.6), (3.4, y + 2.1, -6.6), (.66, .61), TANK, 18, mat=METAL)
    h.tube((3.4, y + 2.1, -6.6), (3.4, y + 2.3, -6.6), (.48, .20), TANK, 18, mat=METAL)
    for i, (a, b) in enumerate([(-3.9, -.55), (-3.4, -.52), (-2.95, -.58), (3.0, -.55), (3.5, -.52), (4.0, -.6), (-1.7, -7.4), (-1.1, -7.45), (.2, -7.4)]):
        pot(h, a, y, b, i, .9 + .25 * (i % 3) / 2, [TIN, BRICK, OCHRE][i % 3])
    # the pole with the lamp
    h.tube((-.75, y, -3.75), (-.75, y + 2.35, -3.75), .035, WOOD, 6, mat=WOODEN)
    h.tube((-.75, y + 2.3, -3.75), (-.20, y + 2.3, -3.45), .020, WOOD, 5, mat=WOODEN)
    bulb(h, -.20, y + 1.95, -3.45)
    h.quad([(-1.9, y + .012, -2.7), (-.5, y + .012, -2.7), (-.5, y + .012, -1.8), (-1.9, y + .012, -1.8)], PLUM, cast=False, mat=CLOTH)
    h.quad([(-1.8, y + .016, -2.6), (-.6, y + .016, -2.6), (-.6, y + .016, -1.9), (-1.8, y + .016, -1.9)], ROSE, cast=False, mat=CLOTH)
    for a, b, c, k in [(-1.6, -2.4, BRICK, 0), (-1.58, -2.38, SLATE, 1), (-1.1, -2.15, OCHRE, 0)]:
        h.box((a, y + .02 + k * .045, b), (a + .22, y + .06 + k * .045, b + .30), c, cast=False, mat=CLOTH)
    washing(s, h.w([(-4.3, y + 2.0, -4.9)])[0], h.w([(2.2, y + 2.05, -5.9)])[0], 17)


def shop(m):
    """Uncle Das's tea shop, under the striped cloth."""
    h = Place(m, -8.6, -37.5, .18)
    h.box((-2.3, 0, .55), (-.2, .90, 1.05), OCHRE * .75, mat=WOODEN)
    h.box((-2.4, .90, .48), (-.1, .95, 1.12), WOOD * 1.1, mat=WOODEN)
    h.box((-2.1, .95, .62), (-1.6, 1.10, .98), DARK, mat=METAL)
    h.tube((-1.85, 1.10, .80), (-1.85, 1.30, .80), (.15, .11), TIN * 1.1, 12, mat=METAL)
    h.tube((-1.85, 1.30, .80), (-1.85, 1.35, .80), (.07, .02), TIN * .8, 10, mat=METAL)
    h.tube((-1.72, 1.18, .80), (-1.56, 1.30, .80), (.030, .016), TIN * 1.1, 6, mat=METAL)
    for i in range(5):
        h.tube((-1.30 + i * .11, .95, .92), (-1.30 + i * .11, 1.05, .92), (.026, .034), np.array([.78, .55, .36]) if i < 3 else WHITE, 8, cast=False, mat=METAL)
    h.box((-2.4, 1.50, .02), (-.2, 1.54, .34), WOOD, mat=WOODEN)
    for i, c in enumerate([ROSE, OCHRE, BRICK * 1.1, LEAF2, CREAM]):
        x = -2.15 + i * .42
        h.tube((x, 1.54, .18), (x, 1.80, .18), .115, c, 12, mat=METAL)
        h.tube((x, 1.80, .18), (x, 1.86, .18), .10, BRICK, 12, cast=False, mat=METAL)
    h.box((.15, 1.45, .02), (.95, 2.02, .42), DARK * .8, mat=WOODEN)                                         # the one television of the street
    h.quad([(.21, 1.52, .425), (.76, 1.52, .425), (.76, 1.96, .425), (.21, 1.96, .425)], DARK, lit=False, cast=False)
    h.box((.05, 1.40, .02), (1.05, 1.45, .46), WOOD, mat=WOODEN)
    bench(h, .75, 2.65, 1.75)
    bench(h, -2.4, -.6, 2.35)
    h.tube((2.95, 0, .55), (2.95, .62, .55), .19, BRICK, 12, mat=METAL)
    h.tube((2.95, .62, .55), (2.95, .74, .55), (.10, .06), BRICK * .8, 10, mat=METAL)
    for a, b, k in [(3.45, .5, .50), (3.75, .75, .42)]:
        h.tube((a, 0, b), (a, k, b), (.24, .19), CREAM * .8, 9, mat=CLOTH)
    bulb(h, .15, 2.0, 1.15, .75)
    for i in range(9):                                                                                         # a string of small flags
        a = -4.2 + i * 1.0
        h.quad([(a, 2.05, 1.52), (a + .34, 2.05, 1.52), (a + .17, 1.78, 1.52)], [ROSE, OCHRE, WHITE, SLATE][i % 4], two=True, cast=False, mat=CLOTH)


def doorstep(m):
    """In front of the home of the player: mother's sewing machine, pots, a bench."""
    h = Place(m, 9.2, -38.5, -.22)
    for a in (1.25, 2.20):
        for b in (.45, .85):
            h.box((a - .02, 0, b - .02), (a + .02, .70, b + .02), DARK, mat=METAL)
    h.box((1.15, .70, .36), (2.35, .74, .94), WOOD * 1.15, mat=WOODEN)
    h.box((1.45, .74, .56), (1.95, .80, .74), DARK * .9, mat=METAL)
    h.box((1.86, .80, .58), (1.95, 1.04, .72), DARK * .9, mat=METAL)
    h.box((1.50, .98, .59), (1.90, 1.07, .71), DARK * .9, mat=METAL)
    h.box((1.50, .82, .61), (1.56, .98, .69), DARK * .9, mat=METAL)
    h.tube((1.97, .98, .65), (2.00, .98, .65), .085, TIN, 14, mat=METAL)
    h.quad([(1.18, .745, .40), (1.62, .745, .40), (1.62, .745, .92), (1.18, .745, .92)], WHITE, cast=False, mat=CLOTH)
    h.quad([(1.18, .30, .945), (1.62, .24, .955), (1.62, .745, .945), (1.18, .745, .945)], WHITE, two=True, mat=CLOTH)
    bench(h, -2.75, -1.15, .55)
    for i, (a, b) in enumerate([(-.98, .30), (.98, .30), (-3.2, .35), (3.0, .35), (3.45, .4)]):
        pot(h, a, 0, b, 20 + i, 1.0 + .3 * (i % 2), [BRICK, TIN, OCHRE][i % 3])
    for a in (-.34, -.18):
        h.box((a, .16, .52), (a + .10, .22, .74), WHITE * .9, cast=False, mat=CLOTH)
    h.tube((0, 2.72, 0), (0, 2.72, .34), .015, DARK, 5, cast=False)
    bulb(h, 0, 2.48, .34, .24)


def blob(m, c, r, col, seed, flat=.8, sway=0.0, n=2, dark=None):
    """A crown of leaves: cards that lie around a lump, lit as if the lump were round."""
    q = np.random.default_rng(seed)
    c = np.asarray(c, float)
    for i in range(int(26 * r * r) + 8):
        d = q.normal(size=3)
        d[1] = abs(d[1]) * .9 - .25
        d /= np.linalg.norm(d)
        p = c + d * r * q.uniform(.55, 1.0) * np.array([1, flat, 1])
        u = np.cross(d + q.normal(0, .55, 3), q.normal(size=3))
        u /= np.linalg.norm(u)
        v = np.cross(d + q.normal(0, .35, 3), u)
        v /= np.linalg.norm(v)
        k = q.uniform(.45, .75) * (.7 + .3 * r)
        pts = [p - u * k - v * k, p + u * k - v * k, p + u * k + v * k, p - u * k + v * k]
        out = [(x - c) / np.linalg.norm(x - c) * .75 + d * .5 for x in pts]
        out = [o / np.linalg.norm(o) for o in out]
        m.poly(pts, col * q.uniform(.80, 1.18), sway=[sway] * 4, mat=LEAFY, nrm=out, keep=True)


def tree(m, x, z, s, seed, leaf=LEAF):
    r = np.random.default_rng(seed)
    h = Place(m, x, z, 0)
    h.tube((0, 0, 0), (.1 * s, 2.3 * s, .05), (.30 * s, .20 * s), WOOD, 9, mat=WOODEN)
    for a in r.uniform(0, 6.28, 4):
        h.tube((.1 * s, 2.1 * s, 0), (1.3 * s * np.cos(a), 3.6 * s, 1.3 * s * np.sin(a)), (.15 * s, .07 * s), WOOD, 6, mat=WOODEN)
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
    import solid as F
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
        m.poly(w[a], WOOD * 1.1 if patch else WHITE, nrm=n[a] @ h.r.T, mat=CLOTH)
    for s in (-1, 1):
        h.tube((s * .07, 1.50, .98), (s * .15, 1.66, .96), (.022, .008), STONE, 5)


def build():
    m = Mesh()
    s = Mesh()
    cols = [CREAM, ROSE, BRICK, SAND, CREAM * .96, OCHRE * 1.02, ROSE * 1.05]
    # The view behind the bowler: a narrow street that runs away, houses on both sides.
    house(m, -8.6, -37.5, .18, 9.5, 8, 2, CREAM, ROSE, seed=3, awning=True, tank=False, door_at=2)
    house(m, 9.2, -38.5, -.22, 9.0, 8, 3, BRICK, CREAM, seed=5, door_at=1)
    house(m, -7.6, -52, .55, 9, 8, 3, ROSE, CREAM, seed=8, tank=True)
    house(m, 7.0, -54, -.55, 9, 8, 2, SAND, BRICK, seed=9)
    house(m, .5, -72, 0, 11, 7, 1, CREAM, BRICK, seed=12)
    # The rest of the ring.
    k = 0
    for deg in list(range(36, 172, 19)) + list(range(190, 330, 19)):
        a = np.radians(deg)
        R = 36.5 + 1.8 * np.sin(deg)
        x, z = R * np.sin(a), -R * np.cos(a)
        house(m, x, z, np.arctan2(-x, -z) + .06 * np.sin(deg * 3), 9 + 2 * np.sin(deg * 7), 8, 1 + (k * 7 + 1) % 3, cols[k % len(cols)],
              [BRICK, CREAM, ROSE][k % 3], seed=20 + k, awning=k % 4 == 1, bare=cols[k % len(cols)][2] > .5 and k % 3 == 0, tank=k % 2 == 0)
        k += 1
    roof(m, s)
    shop(m)
    doorstep(m)
    # A low brick wall, left and right of the street mouth.
    for x0, x1, z0 in [(-16.5, -12.4, -35.0), (13.0, 17.4, -34.6)]:
        h = Place(m, 0, z0, 0)
        for c in range(6):
            off = .22 * (c % 2)
            for i in np.arange(x0, x1, .46):
                h.box((i + off, c * .2, -.16), (i + off + .43, c * .2 + .185, .16), BRICK if (int(i * 7) + c) % 3 else BRICK2, cast=c in (0, 5), mat=CONCRETE)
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
    for R, hgt, col, f in [(150, 15, rgb("#D98F6E"), 1.0), (125, 8.5, rgb("#A96A60"), 2.1)]:
        n = 90
        ring = [(R * np.sin(t), hgt * (.55 + .26 * np.sin(3 * t * f + 1) + .15 * np.sin(7 * t * f + 2) + .05 * np.sin(23 * t + 1)), -R * np.cos(t)) for t in np.linspace(0, 2 * np.pi, n + 1)]
        for a, b in zip(ring[:-1], ring[1:]):
            m.poly([(a[0], -1, a[2]), (b[0], -1, b[2]), b, a], col, mat=AIR, cast=False, keep=True)
    return m, s


SUN_LIGHT = np.array([3.10, 2.02, 1.10])
SKY_UP, SKY_SIDE = np.array([.40, .42, .66]), np.array([.92, .62, .44])
GROUND = np.array([.62, .40, .235])


def linear(c):
    c = np.asarray(c)
    return np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)


def sky(d):
    """How bright the sky is in a direction."""
    k = np.clip(d[:, 1], 0, 1)[:, None] ** .6
    glow = np.clip(d @ (SUN * [1, .3, 1] / np.linalg.norm(SUN * [1, .3, 1])), 0, 1)[:, None] ** 3
    return SKY_SIDE * (1 - k) + SKY_UP * k + glow * np.array([1.1, .66, .30])


class Light:
    """Follows real rays: is the sun seen from here, how much sky, and what the walls and the ground give back."""

    def __init__(self, *meshes):
        import trimesh
        from trimesh.ray.ray_pyembree import RayMeshIntersector
        v, t, col, nor = [np.array([(-95, 0, -95), (95, 0, -95), (95, 0, 95), (-95, 0, 95)], float)], [(0, 2, 1), (0, 3, 2)], [GROUND] * 2, [(0, 1, 0)] * 2
        k = 4
        for m in meshes:
            for pts, c, mat, S, cast, N, n, keep in m.f:
                if not cast or mat == AIR:
                    continue
                if mat == LEAFY:                                   # half of a leaf card is holes
                    pts = pts.mean(0) + (pts - pts.mean(0)) * .72
                v.append(pts)
                for i in range(1, len(pts) - 1):
                    t.append((k, k + i, k + i + 1)); col.append(linear(c)); nor.append(n)
                k += len(pts)
        self.mesh = trimesh.Trimesh(np.concatenate(v), np.array(t), process=False)
        self.ray, self.col, self.nor = RayMeshIntersector(self.mesh), np.array(col), np.array(nor, float)
        r = np.random.default_rng(1)
        self.r = r

    def sun(self, p, n, count=14, wide=.022):
        out = np.zeros(len(p))
        for i in range(count):
            d = SUN + self.r.normal(0, wide, (len(p), 3))
            d /= np.linalg.norm(d, axis=1)[:, None]
            out += ~self.ray.intersects_any(p + n * .012 + d * .02, d)
        return out / count

    def around(self, p, n, count=72):
        """Light from everywhere but the sun."""
        total = np.zeros((len(p), 3))
        for i in range(count):
            a, z = self.r.uniform(0, 2 * np.pi, len(p)), np.sqrt((i + self.r.uniform(0, 1, len(p))) / count)
            u = np.cross(n, np.where(np.abs(n[:, 1:2]) < .9, [[0, 1, 0]], [[1, 0, 0]]))
            u /= np.linalg.norm(u, axis=1)[:, None]
            w = np.cross(n, u)
            q = np.sqrt(1 - z ** 2)
            d = u * (q * np.cos(a))[:, None] + w * (q * np.sin(a))[:, None] + n * z[:, None]
            o = p + n * .012
            tri = self.ray.intersects_first(o, d)
            free = tri < 0
            total[free] += sky(d[free])
            hit = np.where(~free)[0]
            if len(hit):
                T = tri[hit]
                A = self.mesh.vertices[self.mesh.faces[T][:, 0]]
                N = self.nor[T]
                N = np.where((N * d[hit]).sum(1)[:, None] > 0, -N, N)
                den = (d[hit] * N).sum(1)
                dist = ((A - o[hit]) * N).sum(1) / np.where(np.abs(den) < 1e-6, -1e-6, den)
                at = o[hit] + d[hit] * dist[:, None]
                lit = ~self.ray.intersects_any(at + N * .02, np.tile(SUN, (len(hit), 1)))
                got = SUN_LIGHT * (lit * np.clip(N @ SUN, 0, 1))[:, None] + .30 * (SKY_UP + SKY_SIDE)
                total[hit] += self.col[T] * got
        return total / count


def fine(m, step=.8):
    """Cuts large pieces into small ones, so that soft light has points to live on. Drops what nobody can see."""
    P, N, C, M, S, T = [], [], [], [], [], []
    k = 0
    # Seen from the pitch, and from the places where scenes play.
    ring = np.array([(14 * np.cos(a), y, 14 * np.sin(a)) for a in np.linspace(0, 6.28, 9) for y in (0, 9)] + [(-8, 8.2, -34), (-11, 8.0, -41), (-5, 8.6, -43), (-8, 9.5, -45)])
    for pts, c, mat, sw, cast, nn, n, keep in m.f:
        if not keep and ((ring - pts[0]) @ n).max() < 0:
            continue
        if len(pts) == 4 and mat != AIR and mat != LEAFY:
            far = np.linalg.norm(pts.mean(0)[[0, 2]])
            s = step * (1 if far < 46 else 2.2) * (1 if abs(n[1]) < .5 else 1.6)
            nu = max(1, int(np.ceil(max(np.linalg.norm(pts[1] - pts[0]), np.linalg.norm(pts[2] - pts[3])) / s)))
            nv = max(1, int(np.ceil(max(np.linalg.norm(pts[3] - pts[0]), np.linalg.norm(pts[2] - pts[1])) / s)))
        else:
            nu = nv = 0
        if nu:
            u, v = np.meshgrid(np.linspace(0, 1, nu + 1), np.linspace(0, 1, nv + 1))
            w = np.stack([(1 - u) * (1 - v), u * (1 - v), u * v, (1 - u) * v], -1).reshape(-1, 4)
            tri = []
            for j in range(nv):
                for i in range(nu):
                    a = j * (nu + 1) + i
                    tri += [(a, a + 1, a + nu + 2), (a, a + nu + 2, a + nu + 1)]
            q, qn, qs = w @ pts, w @ nn, w @ sw
        else:
            q, qn, qs = pts, nn, sw
            tri = [(0, i, i + 1) for i in range(1, len(pts) - 1)]
        P.append(q); N.append(qn); S.append(qs)
        C.append(np.tile(c, (len(q), 1))); M.append(np.full(len(q), mat)); T.append(np.array(tri) + k)
        k += len(q)
    return [np.concatenate(x) for x in (P, N, C, M, S, T)]


def save(m, name, light, sectors=1):
    P, N, C, M, S, T = fine(m)
    ok = M != AIR
    sun, amb = np.ones(len(P)), np.ones((len(P), 3))
    # A point on an edge would look into the wall beside it: step a little towards the middle of its piece.
    mid = np.zeros_like(P); cnt = np.zeros(len(P))
    for i in range(3):
        np.add.at(mid, T[:, i], P[T].mean(1)); np.add.at(cnt, T[:, i], 1)
    at = P + (mid / np.maximum(cnt, 1)[:, None] - P) * .12
    at[:, 1] = np.maximum(at[:, 1], .01)
    sun[ok] = light.sun(at[ok], N[ok])
    amb[ok] = light.around(at[ok], N[ok])
    tri = P[T].mean(1)
    part = ((np.arctan2(tri[:, 0], -tri[:, 2]) / (2 * np.pi) + .5) * sectors).astype(int) % sectors
    part[M[T[:, 0]] == AIR] = 0
    data = []
    for q in range(sectors):
        t = T[part == q]
        used, inv = np.unique(t, return_inverse=True)
        if len(used):
            data.append((used, inv.reshape(-1, 3)))
    with open(OUT / f"{name}.msh", "wb") as f:
        f.write(struct.pack("<4sI", b"MSH2", len(data)))
        for used, t in data:
            f.write(struct.pack("<II", len(used), len(t)))
            f.write(P[used].astype("<f4").tobytes()); f.write(N[used].astype("<f4").tobytes())
            f.write(np.concatenate([C[used], sun[used, None]], 1).astype("<f4").tobytes())
            f.write(np.concatenate([np.clip(amb[used] / 2, 0, 1), M[used, None] / 16], 1).astype("<f4").tobytes())
            f.write(S[used].astype("<f4").tobytes()); f.write(t[:, ::-1].astype("<i4").tobytes())
    print(name, len(P), "points", len(T), "triangles in", len(data), "parts")


def noise(n, cells, seed):
    r = np.random.default_rng(seed).random((cells + 3, cells + 3)).astype(np.float32)
    g = np.linspace(1, cells + 1, n, dtype=np.float32)
    x, y = np.meshgrid(g, g)
    return cv2.remap(r, x, y, cv2.INTER_CUBIC)


def ground(light, name, x0, x1, z0, z1, w, h, near):
    """Three soft fields the phone cuts with a hard edge: red shade, green lighter dust, blue chalk."""
    S = 2
    W, H = w * S, h * S
    kx, kz = W / (x1 - x0), H / (z1 - z0)
    px = lambda x, z: np.stack([(np.asarray(x) - x0) * kx, (np.asarray(z) - z0) * kz], -1)
    gw, gh = (256, 896) if near else (640, 640)
    gx, gz = np.meshgrid(x0 + (np.arange(gw) + .5) / gw * (x1 - x0), z0 + (np.arange(gh) + .5) / gh * (z1 - z0))
    at = np.stack([gx.ravel(), np.full(gx.size, .004), gz.ravel()], 1)
    up = np.tile([0., 1, 0], (len(at), 1))
    grow = lambda a: cv2.resize(cv2.GaussianBlur(a.reshape(gh, gw).astype(np.float32), (0, 0), .7), (w, h), interpolation=cv2.INTER_CUBIC)
    shadow = 1 - grow(light.sun(at, up, 24))
    open_ = grow(light.around(at, up, 48).mean(1) / float((SKY_UP * .55 + SKY_SIDE * .45).mean()))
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
    img = np.stack([f(chalk), np.clip(f(tone.astype(np.float32)) * 255, 0, 255).astype(np.uint8), np.clip(shadow * 255, 0, 255).astype(np.uint8), np.clip(open_ * 200, 1, 255).astype(np.uint8)], -1)
    cv2.imwrite(str(OUT / f"{name}.png"), img)
    print(name, img.shape, "shade", round(float((img[..., 2] > 127).mean()), 2))


if __name__ == "__main__":
    m, s = build()
    light = Light(m, s)
    save(m, "street", light, 8)
    save(s, "street_sway", light)
    ground(light, "ground_far", -48, 48, -48, 48, 2048, 2048, False)
    ground(light, "ground_near", -4, 4, -20, 8, 768, 2688, True)
