"""Builds the street: houses, wires, tree, cow, scooter, ground. python3 look/make/street.py
The light is followed with real rays (pip install embreex trimesh).
Output: look/baked/street.msh, street_sway.msh, ground_far.png, ground_near.png"""
import pathlib
import struct

import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
SUN = np.array([-.66, .60, .46])          # behind the batter's left shoulder: what he looks at lies in the light
SUN /= np.linalg.norm(SUN)
rng = np.random.default_rng(4)


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) / 255


BRICK, BRICK2, CREAM, ROSE, SAND, OCHRE = map(rgb, ("#9C5E48", "#8C4F3C", "#D6C9AE", "#B98F7C", "#C2AE8E", "#B8925A"))
WOOD, DARK, TIN, TANK, LEAF, LEAF2 = map(rgb, ("#6B4E3A", "#2C2B2E", "#B4B2AC", "#2B2C2E", "#5C6E3C", "#66743F"))
WHITE, SLATE, PLUM, STONE = map(rgb, ("#E4DFD3", "#87909C", "#6B4A58", "#A79F92"))
BARK, MORTAR, RUBBER, MOSS = map(rgb, ("#6F6152", "#9A948A", "#232124", "#5F6A40"))
LIT = np.array([1.06, .985, .88])
SHADE = np.array([.60, .47, .66])
LIFT = np.array([.030, .012, .070])


PLASTER, BRICKS, WOODEN, METAL, CLOTH, LEAFY, DUSTY, CONCRETE, GLASS, AIR, BARKY, FLAT, STREAK, SHEET = range(14)
CEMENT = rgb("#A8A196")


class Mesh:
    """Flat pieces first. Light and fine points come at the end, in bake()."""

    def __init__(self):
        self.f = []

    def poly(self, pts, col, sway=None, lit=None, cast=True, two=False, low=None, mat=None, nrm=None, keep=False, uv=None):
        pts = np.asarray(pts, float)
        n = np.cross(pts[1] - pts[0], pts[2] - pts[0])
        if np.linalg.norm(n) < 1e-9:
            n = np.cross(pts[2] - pts[0], pts[-1] - pts[0])
        n = n / (np.linalg.norm(n) + 1e-12)
        if mat is None:
            mat = GLASS if lit is False and np.allclose(col, DARK) else CLOTH if sway is not None else PLASTER
        N = np.tile(n, (len(pts), 1)) if nrm is None else np.asarray(nrm, float)
        S = np.zeros(len(pts)) if sway is None else np.asarray(sway, float)
        U = np.stack([S, S * 0], 1) if uv is None else np.asarray(uv, float)
        self.f.append((pts, np.clip(np.asarray(col, float), 0, 1), mat, S, cast, N, n, keep, U))
        if two:
            self.f.append((pts[::-1], np.clip(np.asarray(col, float), 0, 1), mat, S[::-1], False, -N[::-1], -n, keep, U[::-1]))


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


PINK, PINK2, SKYBLUE, MINT = map(rgb, ("#C23C74", "#A63580", "#88A6B2", "#97AA98"))


def window(h, x, y, z, w, t, col, shut, r=None):
    """A frame that stands out, glass that lies deep, a cross in it, sometimes a curtain."""
    r = r or np.random.default_rng(int(abs(x * 97 + y * 31)))
    f, g = getattr(h, 'frame', WHITE * .8), .07
    if getattr(h, 'slab', True):                                                 # a slab of concrete against sun and rain
        h.box((x - w / 2 - .24, y + t + .15, 0), (x + w / 2 + .24, y + t + .225, .50), getattr(h, 'cement', CEMENT), mat=CONCRETE)
    for lo, hi in (((x - w / 2 - g, y - g), (x - w / 2, y + t + g)), ((x + w / 2, y - g), (x + w / 2 + g, y + t + g)), ((x - w / 2, y + t), (x + w / 2, y + t + g)), ((x - w / 2, y - g), (x + w / 2, y))):
        h.box((*lo, z), (*hi, z + .10), f, mat=WOODEN)
    h.quad([(x - w / 2, y, z + .012), (x + w / 2, y, z + .012), (x + w / 2, y + t, z + .012), (x - w / 2, y + t, z + .012)], DARK, lit=False, cast=False)
    h.box((x - w / 2 - .12, y - .13, z), (x + w / 2 + .12, y - .07, z + .17), CEMENT, mat=CONCRETE)
    stain(h, x + r.uniform(-.2, .2), y - .13, w * r.uniform(1.0, 1.5), r.uniform(.5, .85), getattr(h, 'col', CEMENT), int(abs(x * 31 + y * 77)))
    if shut:
        for s in (-1, 1):                                                       # shutters stand open, each at its own angle
            a, k = x + s * (w / 2 + .02), r.uniform(.02, .34)
            if r.random() < .22:                                                # half closed: it leans over the window
                e_, zz_ = a - s * w * .36, z + .16 + w * .30
                q = [(a, y, z + .16), (e_, y, zz_), (e_, y + t, zz_), (a, y + t, z + .16)]
                h.quad(q if s < 0 else [q[1], q[0], q[3], q[2]], col, two=True, mat=WOODEN)
                continue
            q = [(a, y, z + .16), (a + s * w * .48, y, z + .16 + k), (a + s * w * .48, y + t, z + .16 + k), (a, y + t, z + .16)]
            h.quad(q if s > 0 else [q[1], q[0], q[3], q[2]], col, two=True, mat=WOODEN)
            for u in np.arange(.14, t - .05, .14):                                # slats
                e = [(a + s * w * .06, y + u, z + .170 + k * .1), (a + s * w * .42, y + u, z + .170 + k * .88), (a + s * w * .42, y + u + .03, z + .170 + k * .88), (a + s * w * .06, y + u + .03, z + .170 + k * .1)]
                h.quad(e if s > 0 else [e[1], e[0], e[3], e[2]], col * .62, cast=False, mat=WOODEN)
        if r.random() < .8:                                                     # a curtain, on one side or all the way
            c = [CREAM, ROSE, MINT, SKYBLUE][r.integers(0, 4)]
            e = r.uniform(.30, .52) * w if r.random() < .75 else w
            for i in range(4):
                q0, q1 = x - w / 2 + e * i / 4, x - w / 2 + e * (i + 1) / 4
                h.quad([(q0, y, z + .03 + .03 * (i % 2)), (q1, y, z + .03 + .03 * ((i + 1) % 2)), (q1, y + t, z + .03 + .03 * ((i + 1) % 2)), (q0, y + t, z + .03 + .03 * (i % 2))], c * (.72 + .12 * (i % 2)), cast=False, mat=CLOTH)
        h.box((x - .025, y, z + .02), (x + .025, y + t, z + .07), f * .9, cast=False)
        h.box((x - w / 2, y + t * .62, z + .02), (x + w / 2, y + t * .62 + .05, z + .07), f * .9, cast=False)
    else:
        for i in range(1, 6):
            q = x - w / 2 + w * i / 6
            h.box((q - .014, y, z + .09), (q + .014, y + t, z + .115), TIN * .50, cast=False, mat=METAL)
        for u in (.33, .67):
            h.box((x - w / 2, y + t * u - .014, z + .085), (x + w / 2, y + t * u + .014, z + .12), TIN * .50, cast=False, mat=METAL)


def house(m, x, z, yaw, w, d, floors, col, trim, door=True, tank=True, awning=False, bare=False, seed=0, door_at=None):
    r = np.random.default_rng(seed)
    h = Place(m, x, z, yaw)
    fh = 3.0
    H = floors * fh + .3
    wall = BRICKS if col[2] < .34 and col[1] < .42 else PLASTER
    trim = trim * .30 + CEMENT * r.uniform(.62, .74)
    h.col, h.wall = col, wall
    h.frame = [np.array([.40, .32, .25]), np.array([.66, .66, .61]), np.array([.33, .42, .40]), np.array([.47, .39, .32])][seed % 4]
    h.slab = seed % 5 != 0
    h.box((-w / 2, 0, -d), (w / 2, H, 0), col, top=CEMENT, low=.22, mat=wall)
    h.box((-w / 2 - .06, 0, -d - .06), (w / 2 + .06, .55, .06), trim * .85, low=.25, cast=False, mat=CONCRETE)     # foot of the wall
    for f in range(1, floors):
        h.box((-w / 2 - .10, f * fh, -d), (w / 2 + .10, f * fh + .22, .14), trim)
    h.box((-w / 2 - .16, H - .16, -d - .16), (w / 2 + .16, H + .02, .24), trim * 1.04)                      # the ledge under the roof
    if wall == PLASTER and r.random() < .45:                                    # the lower wall has its own paint, as every street has it
        c = [np.array([.42, .50, .52]), np.array([.50, .33, .28]), np.array([.43, .48, .41]), np.array([.55, .47, .36])][seed % 4]
        for lo, hi in (((-w / 2, 1.0), (w / 2, 1.0)),):
            h.quad([(-w / 2, .55, .013), (w / 2, .55, .013), (w / 2, .98, .013), (-w / 2, .98, .013)], c, cast=False)
    r.random()
    if d > 6 and floors < 3 and r.random() < .7:                                 # the hut over the stairs
        q = r.uniform(-w / 2 + 1.6, w / 2 - 1.6)
        h.box((q - 1.2, H, -d + .6), (q + 1.2, H + 2.3, -d + 3.0), col * .97, top=SAND)
        h.box((q - 1.35, H + 2.3, -d + .45), (q + 1.35, H + 2.42, -d + 3.25), trim)
        h.quad([(q - .42, H, -d + 3.01), (q + .42, H, -d + 3.01), (q + .42, H + 1.9, -d + 3.01), (q - .42, H + 1.9, -d + 3.01)], WOOD, cast=False, mat=WOODEN)
    p = .75                                                                    # wall round the flat roof, one colour, so its corners are closed
    edge_ = col if r.random() < .5 else trim
    for a, b in [((-w / 2 - .08, H, -.16), (w / 2 + .08, H + p, .10)), ((-w / 2 - .08, H, -d - .1), (w / 2 + .08, H + p, -d + .16)),
                 ((-w / 2 - .08, H, -d + .16), (-w / 2 + .16, H + p, -.16)), ((w / 2 - .16, H, -d + .16), (w / 2 + .08, H + p, -.16))]:
        h.box(a, b, edge_)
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
                for s_ in (-1, 1):                                               # panels and a ring to knock with
                    for y0, y1 in ((.22, .82), (.96, 1.52), (1.66, 2.06)):
                        h.box((q + s_ * .30 - .17, y0, .09), (q + s_ * .30 + .17, y1, .125), WOOD * 1.16, cast=False, mat=WOODEN)
                    h.box((q + s_ * .09 - .02, 1.06, .10), (q + s_ * .09 + .02, 1.18, .15), OCHRE, cast=False, mat=METAL)
                h.box((q - .95, 2.42, 0), (q + .95, 2.52, .62), trim)                # a small roof over the door
                h.box((q - .95, 0, 0), (q + .95, .16, .75), STONE, mat=CONCRETE)
            elif r.random() < .86:
                window(h, q, f * fh + 1.05, 0, 1.05, 1.25, [SKYBLUE * .8, PLUM, WOOD, MINT * .75, OCHRE * .85][(seed + (r.random() < .12)) % 5], r.random() < .62)
    if floors > 1 and r.random() < .8:                                           # balcony with its shadow below
        q = at[r.integers(0, n)]
        h.box((q - 1.35, fh - .02, 0), (q + 1.35, fh + .14, 1.05), trim)
        for k in np.linspace(-1.3, 1.3, 9):
            h.box((q + k - .025, fh + .14, .98), (q + k + .025, fh + 1.0, 1.03), DARK, cast=False)
        h.box((q - 1.35, fh + .98, .95), (q + 1.35, fh + 1.05, 1.05), DARK)
        if seed % 3 == 0:                                                       # plants, or washing over the rail, or a chair
            for u in (-1.1, -.55, 1.05):
                pot(h, q + u, fh + .14, .80, seed + int(u * 10), 1.1, BRICK)
        elif seed % 3 == 1:
            for u, c in ((-.8, WHITE), (.1, SKYBLUE), (.75, ROSE)):
                for i in range(3):
                    a, b = q + u + i * .18, q + u + (i + 1) * .18
                    h.quad([(a, fh + .38 + .05 * (i % 2), 1.075 + .03 * (i % 2)), (b, fh + .38 + .05 * ((i + 1) % 2), 1.075 + .03 * ((i + 1) % 2)), (b, fh + 1.06, 1.06), (a, fh + 1.06, 1.06)], c * (1 - .08 * (i % 2)), two=True, mat=CLOTH)
        else:
            h.box((q + .5, fh + .52, .30), (q + .95, fh + .57, .72), WOOD * 1.2, mat=WOODEN)
            h.box((q + .5, fh + .57, .28), (q + .95, fh + 1.05, .32), WOOD * 1.2, mat=WOODEN)
            for u, v in ((.54, .34), (.91, .34), (.54, .68), (.91, .68)):
                h.box((q + u - .02, fh + .14, v - .02), (q + u + .02, fh + .52, v + .02), WOOD, cast=False, mat=WOODEN)
    details(h, w, d, floors, fh, at, door_i, trim, col, seed)
    if seed % 3 != 2 and seed not in (3, 5):
        q = at[door_i] if door_i >= 0 else at[0]
        sign(h, q, 2.62, min(2.2, w / n * .9), .52, [np.array([.10, .34, .42]), OCHRE, BRICK * .9, MINT * .7][seed % 4], [WHITE, DARK, CREAM, WHITE][seed % 4], seed)
    if wall == PLASTER:
        for i in range(int(w / 2.2)):
            stain(h, -w / 2 + 1.1 + i * 2.2, H - .17, 2.2, min(r.uniform(1.4, 2.9), H - 1.2), col, seed * 31 + i)
    if awning:
        for i in range(8):
            a, b = -w / 2 + .3 + i * (w - .6) / 8, -w / 2 + .3 + (i + 1) * (w - .6) / 8
            c = [OCHRE, WHITE][i % 2]
            h.quad([(a, 2.35, 1.5), (b, 2.35, 1.5), (b, 2.95, .02), (a, 2.95, .02)], c, two=True, mat=CLOTH)
            h.quad([(a, 2.10, 1.5), (b, 2.10, 1.5), (b, 2.36, 1.5), (a, 2.36, 1.5)], c, cast=False, two=True, mat=CLOTH)
    if tank:
        q, e = r.uniform(-w / 2 + 1.2, w / 2 - 1.2), -d * .55
        for s in (-.5, .5):
            for u in (-.5, .5):
                h.box((q + s - .06, H, e + u - .06), (q + s + .06, H + 1.0, e + u + .06), DARK)
        h.box((q - .8, H + 1.0, e - .8), (q + .8, H + 1.1, e + .8), STONE)
        water_tank(h, q, H + 1.1, e, .72, 1.2)
    if r.random() < .6:                                                          # a dish and a pole
        q = r.uniform(-w / 2 + .6, w / 2 - .6)
        e = -d * .72                                                             # at the back edge, thin and grey: nobody looks through it
        h.tube((q, H, e), (q, H + 2.2, e), .016, TIN * .62, 6, mat=METAL)
        h.tube((q, H + 2.0, e), (q + .5, H + 2.0, e), .010, TIN * .62, 5, mat=METAL)
    return h, H


def water_tank(h, x, y, z, r_, hgt):
    """Black plastic that has stood in the sun: ribs, a dusty pale top, white lines where the water ran over."""
    n = 5
    for i in range(n):
        a, b = y + hgt * i / n, y + hgt * (i + 1) / n
        k = 1 - .08 * i / n
        h.tube((x, a, z), (x, b - .04, z), (r_ * k, r_ * k), TANK * (1 + .10 * i), 18, mat=DUSTY)
        h.tube((x, b - .04, z), (x, b, z), (r_ * k * 1.035, r_ * k * 1.035), TANK * (1.35 + .12 * i), 18, mat=DUSTY)
    h.tube((x, y + hgt, z), (x, y + hgt + .20, z), (r_ * .90, r_ * .34), TANK * 2.3, 18, mat=DUSTY)
    h.tube((x, y + hgt + .20, z), (x, y + hgt + .27, z), (r_ * .30, r_ * .28), TANK * 1.6, 12, cast=False, mat=DUSTY)
    for a in (.4, .7, 1.3, 2.0):
        c, s_ = np.cos(a) * r_ * 1.045, np.sin(a) * r_ * 1.045
        t = np.array([-np.sin(a), 0, np.cos(a)]) * .018
        o = np.array([x + c, 0, z + s_])
        lo = y + hgt * (.25 + .15 * np.sin(a * 9))
        h.quad([o - t + [0, lo, 0], o + t + [0, lo, 0], o + t * 1.6 + [0, y + hgt, 0], o - t * 1.6 + [0, y + hgt, 0]], STONE * .55, two=True, cast=False, mat=DUSTY)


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
            if k < .34 and not h.slab:                                                                                        # a tin sheet against sun and rain
                c = [TIN, ROSE * .8, SLATE, OCHRE * .85][r.integers(0, 4)]
                for u in range(7):
                    a, b = q - .85 + u * 1.7 / 7, q - .85 + (u + 1) * 1.7 / 7
                    m0 = (a + b) / 2
                    h.quad([(a, y + 1.38, .62), (m0, y + 1.42, .62), (m0, y + 1.66, .02), (a, y + 1.62, .02)], c, two=True, mat=SHEET)
                    h.quad([(m0, y + 1.42, .62), (b, y + 1.38, .62), (b, y + 1.62, .02), (m0, y + 1.66, .02)], c * .92, two=True, mat=SHEET)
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
        h.quad([(a, .56, .012), (a + 2.2, .56, .012), (a + 2.2, 1.0 + r.uniform(0, .7), .012), (a, .95 + r.uniform(0, .7), .012)], col * .93, cast=False)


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
            h.m.poly(h.w(pts), c, sway=[.02] * 3, two=True, mat=FLAT)


def bulb(h, x, y, z, up=.35):
    h.tube((x, y + .16, z), (x, y + up, z), .008, DARK, 4, cast=False, lit=False)
    h.tube((x, y + .06, z), (x, y + .16, z), (.13, .03), TIN * .6, 10, cast=False, mat=METAL)
    h.tube((x, y - .02, z), (x, y + .07, z), (.028, .035), np.array([1., .95, .80]), 8, cast=False, lit=True, mat=FLAT)


def bench(h, x0, x1, z, y=.45):
    for q in (x0 + .1, x1 - .1):
        for u in (-.13, .13):
            h.box((q - .03, 0, z + u - .03), (q + .03, y - .05, z + u + .03), WOOD * .8, mat=WOODEN)
    h.box((x0, y - .05, z - .18), (x1, y, z + .18), WOOD * 1.15, mat=WOODEN)


def sign(h, x, y, w, t, col, ink, seed):
    """A painted board over a door: big shapes, no words. Everybody knows what is sold there."""
    r = np.random.default_rng(seed)
    h.box((x - w / 2, y, .02), (x + w / 2, y + t, .10), col, mat=METAL)
    h.box((x - w / 2 - .04, y - .04, .01), (x + w / 2 + .04, y, .12), WOOD, cast=False, mat=WOODEN)
    h.box((x - w / 2 - .04, y + t, .01), (x + w / 2 + .04, y + t + .04, .12), WOOD, cast=False, mat=WOODEN)
    k = r.integers(0, 4)
    for i in range(3):
        q = x - w * .30 + i * w * .30
        if k == 0:                                                              # cups
            h.quad([(q - .10, y + t * .25, .105), (q + .10, y + t * .25, .105), (q + .14, y + t * .72, .105), (q - .14, y + t * .72, .105)], ink, cast=False, mat=METAL)
        elif k == 1:                                                            # a needle and thread, a shirt
            h.quad([(q - .12, y + t * .2, .105), (q + .12, y + t * .2, .105), (q + .12, y + t * .8, .105), (q - .12, y + t * .8, .105)], ink * (1 - .15 * i), cast=False, mat=METAL)
        elif k == 2:
            n = 12
            h.quad([(q + .15 * np.cos(2 * np.pi * u / n), y + t * .5 + .15 * np.sin(2 * np.pi * u / n), .105) for u in range(n)], ink, cast=False, mat=METAL)
        else:
            h.quad([(q - .16, y + t * .5, .105), (q, y + t * .2, .105), (q + .16, y + t * .5, .105), (q, y + t * .8, .105)], ink, cast=False, mat=METAL)


def stain(h, x, y, w, t, col, seed):
    """Where the rain runs down for years: the same wall once more, with a photograph of real streaks on it."""
    if getattr(h, "wall", PLASTER) != PLASTER:
        return
    u = (seed * .377) % 1
    h.quad([(x - w / 2, y - t, .010), (x + w / 2, y - t, .010), (x + w / 2, y, .010), (x - w / 2, y, .010)], col, cast=False, mat=STREAK,
           uv=[(u, 1), (u + w / 2.6, 1), (u + w / 2.6, 0), (u, 0)])


def trunk(h, x, y, z, open_=False):
    """Father's trunk: old tin over wood, iron bands, and the lock of brass."""
    T = np.array([.20, .34, .27])
    q_ = np.random.default_rng(12)
    for i in range(22):                                                          # scratches, most of them at the corners
        a = (-1 if i % 2 else 1) * (.50 - q_.uniform(0, 1) ** 2 * .34); b = q_.uniform(.03, .33); l_ = q_.uniform(.02, .07); u = q_.uniform(-.6, .6)
        h.quad([(x + a, y + b, z + .283), (x + a + l_, y + b + l_ * u, z + .283), (x + a + l_, y + b + l_ * u + .004, z + .283), (x + a, y + b + .006, z + .283)], T * 2.0 if i % 4 else rgb('#7A4A2C'), two=True, cast=False, mat=METAL)
    h.box((x - .50, y, z - .28), (x + .50, y + .36, z + .28), T, mat=METAL)
    for q in (-.42, 0, .42):
        h.box((x + q - .035, y - .01, z - .295), (x + q + .035, y + .37, z + .295), TIN * .5, mat=METAL)
    if not open_:
        h.box((x - .51, y + .37, z - .29), (x + .51, y + .48, z + .29), T * 1.12, mat=METAL)
        for q in (-.42, .42):
            h.box((x + q - .035, y + .36, z - .30), (x + q + .035, y + .495, z + .30), TIN * .5, mat=METAL)
        h.box((x - .055, y + .25, z + .295), (x + .055, y + .36, z + .34), OCHRE, cast=False, mat=METAL)
        h.tube((x - .035, y + .36, z + .318), (x - .035, y + .42, z + .318), .010, OCHRE * .8, 6, cast=False, mat=METAL)
        h.tube((x + .035, y + .36, z + .318), (x + .035, y + .42, z + .318), .010, OCHRE * .8, 6, cast=False, mat=METAL)
        h.tube((x - .035, y + .42, z + .318), (x + .035, y + .42, z + .318), .010, OCHRE * .8, 6, cast=False, mat=METAL)


def cot(m, x, z, yaw):
    h = Place(m, x, z, yaw)
    for a in (-.9, .9):
        for b in (-.38, .38):
            h.tube((a, 0, b), (a, .48, b), .034, WOOD, 7, mat=WOODEN)
    for b in (-.40, .40):
        h.tube((-.95, .40, b), (.95, .40, b), .030, WOOD, 7, mat=WOODEN)
    for i in range(14):
        h.box((-.88 + i * .127, .385, -.39), (-.88 + i * .127 + .085, .40, .39), CREAM * (.92 if i % 2 else .78), cast=i % 2 == 0, mat=CLOTH)


def cart(m, x, z, yaw):
    """A barrow with fruit under a cloth."""
    h = Place(m, x, z, yaw)
    for a in (-.62, .62):
        for b in (-.40, .40):
            t = np.linspace(0, 2 * np.pi, 15)
            for p, q in zip(t[:-1], t[1:]):
                h.tube((a + .245 * np.cos(p), .26 + .245 * np.sin(p), b), (a + .245 * np.cos(q), .26 + .245 * np.sin(q), b), .028, RUBBER, 5, mat=DUSTY)
            for p in np.arange(0, np.pi, np.pi / 4):
                h.tube((a - .23 * np.cos(p), .26 - .23 * np.sin(p), b), (a + .23 * np.cos(p), .26 + .23 * np.sin(p), b), .009, TIN * .7, 4, cast=False, mat=METAL)
            h.tube((a, .26, b - .05), (a, .26, b + .05), .035, TIN * .5, 8, cast=False, mat=METAL)
    h.box((-1.05, .62, -.55), (1.05, .72, .55), WOOD * 1.1, mat=WOODEN)
    for b in (-.55, .52):
        h.box((-1.05, .72, b), (1.05, .86, b + .03), WOOD, mat=WOODEN)
    r = np.random.default_rng(5)
    for i in range(38):
        a, b = r.uniform(-.92, .92), r.uniform(-.42, .42)
        c = OCHRE * 1.1 if a < -.3 else (np.array([.72, .20, .14]) if a < .35 else LEAF2 * 1.1)
        k = .055 * r.uniform(.85, 1.15)
        h.tube((a, .72, b), (a, .72 + k * 1.7, b), (k, k * .5), c, 7, cast=False, mat=FLAT)
    for a in (-1.0, 1.0):
        for b in (-.5, .5):
            h.tube((a, .72, b), (a, 1.95, b), .022, WOOD, 5, mat=WOODEN)
    for i in range(6):
        a, b = -1.15 + i * .383, -1.15 + (i + 1) * .383
        h.quad([(a, 1.92, .72), (b, 1.92, .72), (b, 2.10, 0), (a, 2.10, 0)], [ROSE, WHITE][i % 2], two=True, mat=CLOTH)
        h.quad([(a, 2.10, 0), (b, 2.10, 0), (b, 1.92, -.72), (a, 1.92, -.72)], [ROSE, WHITE][i % 2], two=True, mat=CLOTH)


def bricks(m, x, z, yaw, n=26, seed=3):
    h = Place(m, x, z, yaw)
    r = np.random.default_rng(seed)
    for i in range(n):
        lay = i // 10
        a, b = -.55 + (i % 5) * .26 + lay * .08, (-.14 if i % 10 < 5 else .14)
        a, b = a + r.uniform(-.02, .02), b + r.uniform(-.02, .02)
        h.box((a, lay * .085, b - .055), (a + .23, lay * .085 + .078, b + .055), BRICK * r.uniform(.8, 1.12), mat=CONCRETE)
    for i in range(5):                                                           # and some that fell down
        a, b = r.uniform(-1.0, 1.1), r.uniform(.35, .7)
        h.box((a, 0, b), (a + .23, .075, b + .11), BRICK * r.uniform(.8, 1.1), cast=False, mat=CONCRETE)


def shoes(h, x, z, col, y=0.0, turn=.1):
    for i, s_ in enumerate((-.07, .07)):
        h.box((x + s_ - .042, y, z - .12 + turn * i), (x + s_ + .042, y + .035, z + .13 + turn * i), WHITE * .85, cast=False, mat=CLOTH)
        h.box((x + s_ - .038, y + .035, z - .11 + turn * i), (x + s_ + .038, y + .095, z + .01 + turn * i), col, cast=False, mat=CLOTH)
        h.box((x + s_ - .036, y + .035, z + .01 + turn * i), (x + s_ + .036, y + .062, z + .12 + turn * i), col * .95, cast=False, mat=CLOTH)


def dog(m, x, z, yaw, col):
    """It lies in the shade with its head up: ears, a long nose, the tail round its side."""
    import solid as F
    h = Place(m, x, z, yaw)
    def f(p):
        q = F.mir(p)
        d = F.cone(p, (0, .16, -.26), (0, .19, .20), .125, .13, (1, .95, 1))
        d = F.su(d, F.ell(q, (.11, .11, -.27), (.09, .11, .15)), .05)
        d = F.su(d, F.cone(p, (0, .24, .22), (0, .42, .33), .085, .062), .06)
        d = F.su(d, F.ell(p, (0, .475, .36), (.070, .066, .085)), .03)
        d = F.su(d, F.cone(p, (0, .458, .40), (0, .435, .525), .043, .026), .025)
        d = F.su(d, F.cone(q, (.040, .52, .33), (.066, .600, .315), .026, .008, (1, 1, .55)), .012)
        d = F.su(d, F.cone(q, (.09, .12, .20), (.085, .035, .30), .048, .034), .04)
        d = F.su(d, F.cone(q, (.085, .034, .30), (.080, .030, .52), .032, .030), .02)
        d = F.su(d, F.cone(q, (.17, .045, -.24), (.17, .032, -.05), .040, .030), .03)
        d = F.su(d, F.cone(p, (0, .12, -.38), (.16, .040, -.46), .028, .022), .02)
        return F.su(d, F.cone(p, (.16, .040, -.46), (.30, .035, -.33), .022, .012), .02)
    def paint(c):
        if c[2] > .515 and c[1] > .40:
            return np.array([.08, .06, .06])
        belly = np.clip((.10 - c[1]) * 9, 0, 1) if c[2] < .25 else 0
        return (col * (1 - .35 * belly) + WHITE * .30 * belly) * (.78 if c[1] > .555 else 1)
    _solid(m, h, f, (-.35, -.02, -.62), (.40, .66, .60), .013, 1500, paint)
    for s_ in (-1, 1):
        h.tube((s_ * .050, .487, .432), (s_ * .056, .488, .440), (.011, .007), np.array([.05, .04, .04]), 7, cast=False, mat=METAL)


def low_wall(m, x, z, yaw, w, seed):
    """An old garden wall, half fallen."""
    h, q = Place(m, x, z, yaw), np.random.default_rng(seed)
    n = int(w / .5)
    for i in range(n):
        t = .75 + .30 * np.sin(i * .7 + seed) - (.4 if i > n - 3 else 0)
        h.box((-w / 2 + i * .5, 0, -.14), (-w / 2 + (i + 1) * .5, t, .14), [CREAM, ROSE, STONE][seed % 3] * q.uniform(.80, .92), top=MORTAR, mat=PLASTER if i % 4 else BRICKS)


def heap(m, x, z, yaw, r_, col, seed):
    """Sand or gravel that a builder has left, with his shovel in it."""
    import solid as F
    h = Place(m, x, z, yaw)
    q = np.random.default_rng(seed).uniform(-1, 1, (4, 2)) * r_ * .45
    f = lambda p: F.su(F.su(F.ell(p, (0, -.05, 0), (r_, r_ * .62, r_ * .9)), F.ell(p, (q[0, 0], 0, q[0, 1]), (r_ * .6, r_ * .5, r_ * .6)), .2), F.ell(p, (q[1, 0], 0, q[1, 1]), (r_ * .7, r_ * .36, r_ * .6)), .2)
    _solid(m, h, f, (-r_ * 1.3, -.02, -r_ * 1.3), (r_ * 1.3, r_ * .9, r_ * 1.3), r_ * .07, 420, lambda c: col * (.9 + .1 * np.sin(c[0] * 9)))
    h.tube((.25 * r_, .35 * r_, 0), (.55 * r_, 1.35, .1), .018, WOOD * 1.3, 6, mat=WOODEN)


def pump(m, x, z, yaw):
    """The hand pump of the street, and the wet place in front of it."""
    h, c = Place(m, x, z, yaw), np.array([.22, .42, .36])
    h.box((-.55, 0, -.55), (.55, .10, .75), MORTAR, mat=CONCRETE)
    h.tube((0, .10, 0), (0, .85, 0), .055, c, 10, mat=METAL); h.tube((0, .85, 0), (0, 1.12, 0), (.085, .075), c, 10, mat=METAL)
    h.tube((0, .78, .04), (0, .74, .30), .030, c, 8, mat=METAL); h.tube((0, .74, .30), (0, .66, .33), .030, c, 8, cast=False, mat=METAL)
    h.tube((0, 1.10, 0), (0, 1.02, -.75), .018, c * 1.2, 6, mat=METAL)
    h.tube((.02, .10, .33), (.02, .38, .33), (.13, .17), SKYBLUE * .8, 12, mat=METAL)


def edges(m):
    """What lies at the side of a ground that is really a street. Everything stands behind the rope of chalk."""
    cart(m, 27.5, -19.5, -.9)
    cart(m, -31.0, -13.5, 1.15)
    bricks(m, 31.6, -13.0, -1.2)
    bricks(m, -32.6, 6.5, 1.4, 20, 8)
    bricks(m, 13.8, 31.0, 3.0, 24, 9)
    cot(m, -29.6, -17.4, .75)
    cot(m, 33.2, 1.5, 1.45)
    cot(m, -9.5, 33.0, .2)
    for x, z, yaw, col in ((32.6, -4.5, -1.3, SKYBLUE * .7), (-32.7, -1.0, 1.7, PLUM), (22.0, 25.5, .6, OCHRE * .8), (-20.5, 26.5, -.5, np.array([.16, .34, .42])), (12.2, -33.4, .3, BRICK)):
        cycle(m, x, z, yaw, col)
    for x, z, yaw, c in ((-12.0, -32.6, .5, OCHRE * .62), (29.8, 9.0, 2.0, WOOD * 1.2), (3.0, 33.0, 1.0, CREAM * .8)):
        dog(m, x, z, yaw, c)
    for x, z, k in ((-32.0, 10.5, 3), (32.0, 14.0, 5), (-24.5, 23.5, 6), (18.0, 28.5, 7), (-32.9, -8.0, 9), (32.8, -8.5, 11)):
        h = Place(m, x, z, np.arctan2(-x, -z))
        pot(h, 0, 0, 0, k, 1.4, [TIN, BRICK, OCHRE][k % 3]); pot(h, .55, 0, .10, k + 1, 1.0, [BRICK, OCHRE, TIN][k % 3])
        bench(h, 1.2, 2.8, .1)
    for x, z, a in ((7.2, -32.9, 0), (7.6, -32.7, 1), (-6.9, -32.8, 2)):
        shoes(Place(m, x, z, a), 0, 0, [WHITE, BRICK, SLATE][a])
    # Something stands every few steps, all round, so that the ground is a place and not a plain.
    for x, z, w, k in ((-25.2, 21.8, 4.5, 0), (24.6, 22.6, 5.0, 1), (31.8, -16.4, 3.5, 2), (-33.4, 3.6, 3.0, 3), (-3.8, 33.6, 5.0, 4), (15.6, 30.4, 3.5, 5)):
        low_wall(m, x, z, np.arctan2(-x, -z), w, k)
    heap(m, 27.4, 18.6, .3, 1.15, OCHRE * .92, 1); heap(m, -30.2, -15.9, 1.0, .95, MORTAR * .85, 2); heap(m, -14.6, 30.2, 2.0, 1.25, OCHRE * .85, 3)
    pump(m, 33.0, -2.2, -1.5); pump(m, -24.6, -24.2, .7)
    scooter(m, 21.0, 26.6, 2.4, MINT * .8); scooter(m, 32.6, 11.2, -1.4, np.array([.20, .34, .52]))
    for x, z in ((-33.2, -5.4), (30.4, -14.6), (8.8, 32.8), (-28.4, 18.0)):
        h = Place(m, x, z, .4)
        for i, c in enumerate((SKYBLUE * .55, BRICK * .8, SKYBLUE * .5)[: 2 + int(x > 0)]):
            h.tube((i * .66, 0, .12 * (i % 2)), (i * .66, .86, .12 * (i % 2)), (.30, .30), c, 14, mat=METAL)
            for y in (.28, .58):
                h.tube((i * .66, y, .12 * (i % 2)), (i * .66, y + .03, .12 * (i % 2)), .312, c * .8, 14, cast=False, mat=METAL)
    # Bottles, paper and an old tyre in the grass.
    r_ = np.random.default_rng(88)
    for i in range(34):
        a, R = r_.uniform(0, 6.28), r_.uniform(32.6, 34.6)
        h = Place(m, R * np.sin(a), -R * np.cos(a), r_.uniform(0, 6))
        if abs(R * np.sin(a)) < 5 and np.cos(a) > 0:
            continue
        if i % 3 == 0:
            h.tube((0, .035, -.09), (0, .035, .07), .035, [SKYBLUE, MINT, WHITE][i % 9 // 3] * .9, 8, cast=False, mat=METAL); h.tube((0, .035, .07), (0, .035, .13), (.030, .012), WHITE, 7, cast=False)
        elif i % 3 == 1:
            h.quad([(-.10, .012, -.07), (.09, .03, -.08), (.11, .014, .07), (-.08, .05, .08)], WHITE * .92, two=True, cast=False, mat=CLOTH)
        else:
            stone(m, R * np.sin(a) + .3, -R * np.cos(a), .10, 4000 + i)
    for x, z in ((-26.6, 20.6), (30.9, 16.9)):
        h = Place(m, x, z, .8); t = np.linspace(0, 2 * np.pi, 15)
        for a, b in zip(t[:-1], t[1:]):
            h.tube((.27 * np.cos(a), .08, .27 * np.sin(a)), (.27 * np.cos(b), .08, .27 * np.sin(b)), .078, RUBBER, 7, mat=DUSTY)
    # The edge of the field: painted stones and a few bricks, as streets do it.
    for i in range(64):
        a = 2 * np.pi * i / 64 + .02 * np.sin(i * 5)
        x, z = 32.0 * np.sin(a), -32.0 * np.cos(a)
        h = Place(m, x, z, a + .6 * np.sin(i * 3.1))
        if i % 5 == 2:
            h.box((-.12, 0, -.055), (.12, .075, .055), BRICK * .9, cast=False, mat=CONCRETE)
        else:
            k = .085 + .03 * np.sin(i * 7)
            h.tube((0, -.01, 0), (0, k * .75, 0), (k * 1.25, k * .85), WHITE * (.86 + .08 * np.sin(i)), 7, cast=False, mat=CONCRETE)
    # A barrel, sacks, a ladder against a wall.
    for x, z in ((-28.2, -20.0), (33.0, 6.0), (-31.9, 12.4)):
        h = Place(m, x, z, .3)
        h.tube((0, 0, 0), (0, .86, 0), (.30, .30), SKYBLUE * .55, 14, mat=METAL)
        h.tube((.62, 0, .1), (.62, .48, .1), (.27, .20), CREAM * .75, 9, mat=CLOTH)
        h.tube((1.1, 0, -.05), (1.1, .42, -.05), (.25, .18), CREAM * .68, 9, mat=CLOTH)


def scene_things(m):
    """What makes a place a home, a shop, a corner where one meets. They stand there all the time."""
    # The wall under the tree: old scores in chalk, a forgotten cap, the end of a kite string, leaves, ants.
    h = Place(m, -13.9, -34.9, .12)
    for g in range(4):
        x = -1.75 + g * .42 + (.10 if g > 1 else 0)
        for i in range(4):
            h.quad([(x + i * .05 - .008, .62, .205), (x + i * .05 + .008, .62, .205), (x + i * .05 + .014, .84, .205), (x + i * .05 - .002, .84, .205)], WHITE, cast=False)
        h.quad([(x - .03, .66, .207), (x - .02, .64, .207), (x + .19, .80, .207), (x + .18, .82, .207)], WHITE, cast=False)
    for a, b in (((.55, .60), (.55, .92)), ((.68, .60), (.68, .92)), ((.81, .60), (.81, .92)), ((.50, .94), (.86, .94))):
        d = np.array(b) - a; u = np.array([-d[1], d[0]]) / np.linalg.norm(d) * .010
        h.quad([(a[0] - u[0], a[1] - u[1], .205), (b[0] - u[0], b[1] - u[1], .205), (b[0] + u[0], b[1] + u[1], .205), (a[0] + u[0], a[1] + u[1], .205)][::-1], WHITE, cast=False)
    h.tube((1.62, 1.20, .02), (1.62, 1.29, .02), (.105, .075), BRICK * 1.1, 12, cast=False, mat=CLOTH)
    h.box((1.54, 1.20, .08), (1.70, 1.212, .24), BRICK, cast=False, mat=CLOTH)
    r = np.random.default_rng(21)
    for i in range(46):
        a, b, k, t = r.uniform(-2.6, 2.6), .28 + r.uniform(0, 1) ** 1.6 * 2.4, r.uniform(.035, .06), r.uniform(0, 6.28)
        u, v = np.array([np.cos(t), 0, np.sin(t)]) * k, np.array([-np.sin(t), .25, np.cos(t)]) * k * .5
        o = np.array([a, .012, b])
        h.quad([o - u, o - v, o + u, o + v], [LEAF2 * 1.2, OCHRE * .8, WOOD * 1.3][i % 3], two=True, cast=False)
    for i in range(16):
        h.box((-.9 + i * .055, 0, .42 + .03 * np.sin(i * .8)), (-.9 + i * .055 + .016, .006, .428 + .03 * np.sin(i * .8)), DARK * .5, cast=False)
    # The coach's corner: his folding chair, the board he writes on, a whistle on a cord.
    for a in (2.02, 2.42):
        h.tube((a, 0, .30), (a, .84, .62), .013, TIN, 6, mat=METAL)
        h.tube((a, 0, .68), (a, .46, .34), .013, TIN, 6, mat=METAL)
    h.box((2.00, .43, .32), (2.44, .455, .70), np.array([.16, .30, .46]), mat=CLOTH)
    h.quad([(2.00, .56, .515), (2.44, .56, .515), (2.44, .84, .620), (2.00, .84, .620)], np.array([.16, .30, .46]), two=True, mat=CLOTH)
    h.box((2.10, .456, .40), (2.33, .468, .66), WOOD * 1.2, cast=False, mat=WOODEN)
    h.box((2.12, .469, .42), (2.31, .471, .62), WHITE, cast=False, mat=CLOTH)
    h.box((2.18, .470, .63), (2.25, .482, .665), TIN, cast=False, mat=METAL)
    h.tube((2.38, .462, .46), (2.42, .462, .46), .014, OCHRE, 8, cast=False, mat=METAL)
    pts = [(2.42, .462, .47), (2.40, .462, .55), (2.36, .462, .60), (2.40, .46, .66)]
    for a, b in zip(pts[:-1], pts[1:]):
        h.tube(a, b, .004, BRICK, 4, cast=False, mat=CLOTH)
    # The tea shop: glasses that are in use, a radio, today's paper, a rag, a bench that has seen many trousers.
    h = Place(m, -8.6, -37.5, .18)
    for i, (a, b) in enumerate([(1.05, 1.68), (1.62, 1.82), (2.30, 1.70), (-.75, 2.30), (-1.35, 2.42), (-1.95, 2.28)]):
        y = .45
        h.tube((a, y, b), (a, y + .095, b), (.026, .033), np.array([.80, .58, .38]) if i % 2 else WHITE * .95, 9, cast=False, mat=METAL)
        if i % 2:
            h.tube((a, y + .055, b), (a, y + .097, b), (.029, .034), WHITE, 9, cast=False, mat=METAL)
    h.box((-.62, .95, .60), (-.28, 1.14, .74), BRICK * .9, mat=WOODEN)                                         # the radio
    h.quad([(-.59, .98, .745), (-.44, .98, .745), (-.44, 1.11, .745), (-.59, 1.11, .745)], CREAM * .7, cast=False, mat=CLOTH)
    h.tube((-.36, 1.05, .74), (-.36, 1.05, .755), .026, TIN, 10, cast=False, mat=METAL)
    h.tube((-.60, 1.14, .67), (-.38, 1.48, .67), .005, TIN, 4, cast=False, mat=METAL)
    for i in range(3):                                                           # the newspaper hangs over the bench
        h.quad([(2.42 - .005 * i, .452 + .002 * i, 1.60), (2.42 - .005 * i, .452 + .002 * i, 1.92), (2.00 - .02 * i, .452 + .002 * i, 1.92), (2.00 - .02 * i, .452 + .002 * i, 1.60)][::-1], WHITE * (.90 - .06 * i), cast=False, mat=CLOTH)
    for i in range(7):
        h.box((2.06, .458, 1.64 + i * .036), (2.36 - (.10 if i % 3 == 0 else 0), .459, 1.650 + i * .036), SLATE * .6, cast=False, mat=CLOTH)
    h.quad([(-.95, .955, 1.10), (-.70, .955, 1.10), (-.72, .72, 1.135), (-.93, .74, 1.13)][::-1], ROSE, two=True, cast=False, mat=CLOTH)
    for q in (.95, 1.75, 2.45):
        h.box((q - .10, .4505, 1.60), (q + .10, .452, 1.90), WOOD * 1.45, cast=False, mat=WOODEN)
    # Home: a mat, a pot with cool water, the letter box, and the place where the plaster falls.
    h = Place(m, 9.2, -38.5, -.22)
    h.box((-.46, .162, .28), (.46, .176, .72), PLUM * 1.1, cast=False, mat=CLOTH)
    for i in range(5):
        h.box((-.40 + i * .18, .177, .30), (-.40 + i * .18 + .07, .180, .70), OCHRE * .9, cast=False, mat=CLOTH)
    prof = [(0, .10), (.05, .17), (.14, .225), (.24, .21), (.31, .13), (.35, .085), (.39, .11)]
    for (y0, r0), (y1, r1) in zip(prof[:-1], prof[1:]):
        h.tube((-1.02, y0, 1.02), (-1.02, y1, 1.02), (r0, r1), BRICK * 1.12, 14, mat=CONCRETE)
    h.tube((-1.02, .39, 1.02), (-1.02, .40, 1.02), .12, WOOD, 12, cast=False, mat=WOODEN)
    h.tube((-1.02, .40, 1.02), (-1.02, .49, 1.02), (.030, .036), TIN * 1.1, 9, cast=False, mat=METAL)
    h.box((.80, 1.12, .02), (1.08, 1.46, .14), np.array([.70, .16, .12]), cast=False, mat=METAL)
    h.box((.83, 1.36, .14), (1.05, 1.385, .150), DARK * .5, cast=False, mat=METAL)
    h.box((.80, 1.46, 0), (1.08, 1.485, .17), np.array([.60, .13, .10]), cast=False, mat=METAL)
    # A paper kite with a tail on a nail: somebody has made it here.
    kx, ky = -1.50, 1.85
    h.quad([(kx - .24, ky, .03), (kx, ky - .30, .03), (kx, ky + .30, .03)], np.array([.86, .30, .22]), two=True, cast=False, mat=CLOTH)
    h.quad([(kx, ky - .30, .03), (kx + .24, ky, .03), (kx, ky + .30, .03)], OCHRE * 1.12, two=True, cast=False, mat=CLOTH)
    for i in range(6):
        a, b = kx + .03 * np.sin(i * 1.4), kx + .03 * np.sin((i + 1) * 1.4)
        h.quad([(b - .010, ky - .30 - (i + 1) * .10, .03), (b + .010, ky - .30 - (i + 1) * .10, .03), (a + .010, ky - .30 - i * .10, .03), (a - .010, ky - .30 - i * .10, .03)], WHITE, two=True, cast=False, mat=CLOTH)
        if i % 2:
            h.quad([(b - .06, ky - .36 - i * .10, .034), (b, ky - .33 - i * .10, .034), (b - .06, ky - .30 - i * .10, .034)], SKYBLUE, two=True, cast=False, mat=CLOTH)
            h.quad([(b + .06, ky - .36 - i * .10, .034), (b, ky - .33 - i * .10, .034), (b + .06, ky - .30 - i * .10, .034)], SKYBLUE, two=True, cast=False, mat=CLOTH)
    # The roof: an antenna, a blanket over the wall, a candle in a glass.
    h, y = Place(m, -8.6, -37.5, .18), 6.3
    h.tube((-2.35, y, -4.9), (-2.35, y + 2.5, -4.9), .022, TIN * .7, 6, mat=METAL)
    for i in range(5):
        k = .55 - .07 * i
        h.tube((-2.35 - k, y + 2.42 - i * .0, -4.9 + .16 * i - .3), (-2.35 + k, y + 2.42, -4.9 + .16 * i - .3), .008, TIN * .8, 4, cast=False, mat=METAL)
    h.tube((-2.35, y + 2.42, -5.25), (-2.35, y + 2.42, -4.5), .010, TIN * .7, 4, cast=False, mat=METAL)
    h.tube((2.18, y, -2.45), (2.18, y + .12, -2.45), (.036, .042), WHITE * .9, 10, cast=False, mat=METAL)
    h.tube((2.18, y + .02, -2.45), (2.18, y + .075, -2.45), .024, CREAM, 8, cast=False)


def school(m):
    """The school, far behind the roofs: a gate, a long house, a flag, and a ground so green that one sees it from the roof."""
    h = Place(m, -33, -112, .30)
    h.box((-19, 0, -13), (19, 9.0, 27), STONE * .82, cast=False, mat=CONCRETE)                       # it stands on a hill
    h.box((-16, 9.0, -10), (16, 9.2, 26), np.array([.30, .50, .22]), top=np.array([.34, .56, .24]), cast=False, mat=CLOTH)
    h.box((-13, 9.2, -10), (13, 17.0, -4), CREAM, top=ROSE, cast=False)
    h.box((-2.4, 17.0, -10), (2.4, 21.0, -5), CREAM * .96, top=BRICK, cast=False)
    for f in (0, 1):
        for i in range(10):
            a = -11.8 + i * 2.55
            h.quad([(a - .55, 10.4 + f * 3.6, -3.98), (a + .55, 10.4 + f * 3.6, -3.98), (a + .55, 12.3 + f * 3.6, -3.98), (a - .55, 12.3 + f * 3.6, -3.98)], DARK, lit=False, cast=False)
    h.box((-13.3, 12.9, -4), (13.3, 13.3, -3.7), BRICK, cast=False)
    n = 14
    h.quad([(.9 * np.cos(2 * np.pi * i / n), 19.2 + .9 * np.sin(2 * np.pi * i / n), -4.95) for i in range(n)], WHITE, cast=False)
    h.tube((8, 9.2, 6), (8, 19.5, 6), .10, WHITE, 6, cast=False, mat=METAL)
    h.quad([(8.1, 17.8, 6), (11.0, 17.6, 6), (11.0, 19.2, 6), (8.1, 19.4, 6)], TEAL_FLAG, two=True, cast=False, mat=CLOTH)
    for s_ in (-1, 1):
        h.box((s_ * 3.2 - .6, 9.0, 25), (s_ * 3.2 + .6, 13.6, 26.2), BRICK, cast=False, mat=BRICKS)
        for i in range(8):
            a = s_ * (4.4 + i * 1.45)
            h.box((a - .06, 9.0, 25.5), (a + .06, 11.8, 25.7), DARK, cast=False, mat=METAL)
    h.box((-3.4, 13.0, 25.3), (3.4, 14.2, 25.9), OCHRE, cast=False)


TEAL_FLAG = np.array([.06, .55, .54])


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
    trunk(h, 3.05, y, -4.05)
    # stairs up from the house
    h.box((-4.4, y, -7.6), (-2.2, y + 2.25, -5.6), CREAM * .95, top=SAND)
    h.box((-4.55, y + 2.25, -7.75), (-2.05, y + 2.37, -5.40), ROSE)
    h.quad([(-3.75, y + .02, -5.59), (-2.85, y + .02, -5.59), (-2.85, y + 1.95, -5.59), (-3.75, y + 1.95, -5.59)], DARK, lit=False, cast=False)
    # water tank
    for a in (-.5, .5):
        for b in (-.5, .5):
            h.box((3.4 + a - .06, y, -6.6 + b - .06), (3.4 + a + .06, y + .9, -6.6 + b + .06), DARK)
    h.box((2.7, y + .9, -7.3), (4.1, y + 1.0, -5.9), STONE)
    water_tank(h, 3.4, y + 1.0, -6.6, .66, 1.1)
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
    h.quad([(.21, 1.52, .425), (.76, 1.52, .425), (.76, 1.96, .425), (.21, 1.96, .425)], np.array([.10, .45, .95]), cast=False, mat=GLASS)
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
        h.quad([(a, 2.62, 1.58), (a + .34, 2.62, 1.58), (a + .17, 2.38, 1.60)], [ROSE, OCHRE, WHITE, SLATE][i % 4], two=True, cast=False, mat=CLOTH)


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
    n = 8
    for i in range(n):                                                          # it hangs over the edge in folds
        a, b = 1.18 + .44 * i / n, 1.18 + .44 * (i + 1) / n
        za, zb = .045 * (.5 + .5 * np.sin(i * 1.9)), .045 * (.5 + .5 * np.sin((i + 1) * 1.9))
        la, lb = .32 - .05 * np.sin(i * .9), .32 - .05 * np.sin((i + 1) * .9)
        h.quad([(a, la, .955 + za), (b, lb, .955 + zb), (b, .725, .952), (a, .725, .952)], WHITE * (.97 - .07 * (i % 2)), two=True, mat=CLOTH)
        h.quad([(a, .725, .952), (b, .725, .952), (b, .746, .925), (a, .746, .925)], WHITE, cast=False, mat=CLOTH)
    bench(h, -2.75, -1.15, .55)
    for i, (a, b) in enumerate([(-.98, .30), (.98, .30), (-3.2, .35), (3.0, .35), (3.45, .4)]):
        pot(h, a, 0, b, 20 + i, 1.0 + .3 * (i % 2), [BRICK, TIN, OCHRE][i % 3])
    for a in (-.34, -.18):
        h.box((a, .16, .52), (a + .10, .22, .74), WHITE * .9, cast=False, mat=CLOTH)
    h.tube((0, 2.72, 0), (0, 2.72, .34), .015, DARK, 5, cast=False)
    bulb(h, 0, 2.48, .34, .24)


def cell(i):
    """The four corners of one of the eight bunches of leaves in leaves.webp."""
    a, b = (i % 4) / 4, (i // 4) / 2
    e = .004
    return [(a + e, b + .5 - e), (a + .25 - e, b + .5 - e), (a + .25 - e, b + e), (a + e, b + e)]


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
        m.poly(pts, col * q.uniform(.80, 1.18), sway=[sway] * 4, mat=LEAFY, nrm=out, keep=True, uv=cell(q.integers(0, 8)))


TREE = np.load(pathlib.Path(__file__).resolve().parent / "tree.npz")          # a real tree, measured (Poly Haven, CC0): see PHOTOS.md


def tree(m, x, z, s, seed, leaf=LEAF):
    """Trunk and branches of the real tree. Each of its 150 bunches of leaves becomes two crossed pictures of real bunches."""
    r = np.random.default_rng(seed)
    far = np.hypot(x, z) > 40 and not (abs(x) < 8 and z < 0)                   # the one at the end of the street is always seen
    k, a = s * .41, r.uniform(0, 6.28)
    turn = np.array([[np.cos(a), 0, np.sin(a)], [0, 1, 0], [-np.sin(a), 0, np.cos(a)]]) @ np.array([[1, 0, 0], [0, 0, 1], [0, -1, 0]])
    put = lambda p: p.astype(float) @ turn.T * k + [x, 0, z]
    for v, n, f in ((TREE["tv"], TREE["tn"], TREE["tf"]), (TREE["bv"], TREE["bn"], TREE["bf"]))[: 1 if far else 2]:
        P, N = put(v), n.astype(float) @ turn.T
        for t in f:
            m.poly(P[t], BARK, mat=BARKY, nrm=N[t], keep=True)
    cen, rad, cnt = put(TREE["cen"]), TREE["rad"].astype(float) * k, TREE["cnt"]
    mid = np.array([x, 0, z]) + [0, 9.5 * k, 0]
    tint = np.array([.5, .5, .5]) * r.uniform(.92, 1.08) * [1 + r.uniform(-.06, .06), 1, 1]
    for i in np.argsort(-cnt.astype(int))[: 95 if far else 150]:
        if cen[i][1] < 2.4 or cen[i][1] < 4.1 and np.hypot(cen[i][0] + 14.0, cen[i][2] + 34.9) < 2.0:   # none before the faces of those who sit on the wall
            continue
        d = (cen[i] - mid) * [1, .8, 1]
        d /= np.linalg.norm(d) + 1e-9
        e = max(rad[i] * 1.32, .42 * k * 2.4) * (1.25 if far else 1.12)
        base = r.uniform(0, 3.14)
        for w in (0, 1.45):
            f = np.array([np.cos(base + w), r.uniform(-.1, .35), np.sin(base + w)]) * .8 + d * .5
            f /= np.linalg.norm(f)
            u = np.cross([0, 1, 0], f); u /= np.linalg.norm(u)
            v = np.cross(f, u)
            pts = [cen[i] - u * e - v * e, cen[i] + u * e - v * e, cen[i] + u * e + v * e, cen[i] - u * e + v * e]
            out = [(p - mid) / np.linalg.norm(p - mid) * .6 + d * .4 + [0, .25, 0] for p in pts]
            q = cell(r.integers(0, 8))
            if r.random() < .5:
                q = [q[1], q[0], q[3], q[2]]
            m.poly(pts, tint, sway=[.25] * 4, mat=LEAFY, nrm=[o / np.linalg.norm(o) for o in out], keep=True, two=True, uv=q)


def wire(m, a, b, sag, th=.011, col=SLATE * .62):
    a, b = np.array(a, float), np.array(b, float)
    pts = [a + (b - a) * t - np.array([0, sag * 4 * t * (1 - t), 0]) for t in np.linspace(0, 1, 13)]
    for p, q in zip(pts[:-1], pts[1:]):
        u = np.array([0, th, 0])
        m.poly([p - u, q - u, q + u, p + u], col, lit=False, two=True)
        s = np.cross(q - p, [0, 1, 0]); s = s / np.linalg.norm(s) * th
        m.poly([p - s, q - s, q + s, p + s], col, lit=False, two=True)
    return pts


def pole(m, x, z, hgt=7.2, lamp=None):
    h = Place(m, x, z, 0)
    h.tube((0, 0, 0), (0, hgt, 0), (.14, .09), STONE * .9, 6)
    h.box((-.9, hgt - .7, -.05), (.9, hgt - .58, .05), WOOD)
    for q in (-.8, 0, .8):
        h.tube((q, hgt - .58, 0), (q, hgt - .36, 0), .05, WHITE, 5)
    if lamp:                                                                     # an arm over the ground, a tin hat, a warm bulb
        h.tube((0, 5.7, 0), (lamp[0], 5.9, lamp[1]), .025, TIN * .5, 6, mat=METAL)
        bulb(h, lamp[0], 5.62, lamp[1], .28)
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
        n, kind = 6, r.integers(0, 3)                                             # a sheet, a long cloth, a shirt on two pegs
        if kind == 1:
            ht = min(1.9, ht * 1.6); e = min(e, s + .55 / L)
        elif kind == 2:
            ht = .78; e = min(e, s + .82 / L)
        along = np.array(b) - np.array(a); side = np.cross(along / L, [0, 1, 0]); side /= np.linalg.norm(side)
        f0 = r.uniform(0, 6)
        def at(u, j):
            t = np.array([np.interp(s + (e - s) * u, np.linspace(0, 1, 13), pts[:, k]) for k in range(3)])
            hang = np.sin(np.pi * u * 2 + f0) * .5 + np.sin(np.pi * u * 5 + f0 * 2) * .5
            low = ht * j / 3 * (1 + (.05 * np.sin(u * 7 + f0) if j == 3 else 0)) + (.05 * np.sin(np.pi * u) if j else .025 * np.sin(np.pi * u))
            return t + side * hang * .075 * j / 3 - np.array([0, low, 0])
        for i in range(n):
            if kind == 2 and i in (0, n - 1):                                    # sleeves
                u0, u1 = i / n, (i + 1) / n
                p = [at(u0, 0) - [0, .02, 0], at(u1, 0), at(u1, 0) - [0, .26, 0], at(u0, 0) - [0, .34, 0]]
                m.poly(p[::-1], col * .95, sway=[.35, .3, .05, .05], two=True)
                continue
            for j in range(3):
                m.poly([at(i / n, j + 1), at((i + 1) / n, j + 1), at((i + 1) / n, j), at(i / n, j)], col * (.94 + .06 * (i % 2)), sway=[(j + 1) / 3, (j + 1) / 3, j / 3, j / 3], two=True, lit=i % 2 == 0)
        s = e + r.uniform(.02, .08)


def scooter(m, x, z, yaw, col=ROSE):
    h = Place(m, x, z, yaw)
    for q in (-.62, .62):
        h.tube((q, .24, -.07), (q, .24, .07), .24, RUBBER, 14, mat=DUSTY)
        h.tube((q, .24, -.08), (q, .24, .08), .12, TIN, 8)
    h.box((-.95, .34, -.17), (-.25, .72, .17), col)
    h.box((-.95, .72, -.15), (-.10, .84, .15), DARK)
    h.box((-.25, .28, -.16), (.36, .36, .16), col * .9)
    h.quad([(.34, .30, .20), (.34, .30, -.20), (.50, .98, -.16), (.50, .98, .16)], col, two=True)
    h.tube((.62, .24, 0), (.44, 1.05, 0), .035, TIN, 5)
    h.tube((.42, 1.05, -.30), (.42, 1.05, .30), .028, DARK, 5)
    h.box((.46, .86, -.10), (.60, 1.04, .10), WHITE)


def tuft(m, x, z, size, col, seed, y=0.0, n=9):
    """Grass that nobody planted."""
    q = np.random.default_rng(seed)
    for i in range(n):
        a, up = q.uniform(0, 6.28), q.uniform(.55, 1.35)
        d, k = np.array([np.cos(a), 0, np.sin(a)]), size * q.uniform(.6, 1.2)
        o = np.array([x, y, z]) + d * size * q.uniform(0, .35)
        s_ = np.array([-d[2], 0, d[0]]) * k * .07
        top = o + d * k * np.cos(up) + np.array([0, k * np.sin(up), 0])
        m.poly([o - s_, o + s_, top], col * q.uniform(.7, 1.25), two=True, cast=False, mat=FLAT, nrm=[(d * .4 + [0, .9, 0])] * 3)


def stone(m, x, z, r_, seed):
    q = np.random.default_rng(seed)
    h = Place(m, x, z, q.uniform(0, 3))
    a, b = r_ * q.uniform(.8, 1.3), r_ * q.uniform(.6, 1.0)
    h.tube((0, -.01, 0), (0, b * .5, 0), (a, a * .62), STONE * q.uniform(.62, 1.0), 6, cast=False, mat=CONCRETE)


def bunting(m, a, b, sag, seed, step=.62):
    """Small flags left over from a wedding."""
    a, b = np.array(a, float), np.array(b, float)
    n = int(np.linalg.norm(b - a) / step)
    f = lambda t: a + (b - a) * t - np.array([0, sag * 4 * t * (1 - t), 0])
    cols = [ROSE * 1.1, OCHRE * 1.08, WHITE, SKYBLUE, PINK, MINT]
    wire(m, a, b, sag, .010)
    for i in range(n):
        p, q = f((i + .12) / n), f((i + .80) / n)
        m.poly([p, q, (p + q) / 2 - [0, .46, 0]], cols[(i * 5 + seed) % 6], sway=[.02, .02, .30], two=True, cast=False, mat=CLOTH)


def climber(m, h, x, top, w, col, seed, long=2.6):
    """A flowering bush that hangs over the edge of a roof and down the wall, thick at the top, thin at its ends."""
    q = np.random.default_rng(seed)
    for i in range(int(w * 9)):
        u, t = q.uniform(-1, 1), q.uniform(0, 1) ** 1.6
        y = top + .75 - t * long * (1 - .55 * u * u) * q.uniform(.7, 1.1)
        p = h.w([(x + u * w / 2 * (1 - .25 * t), y, .18 + .22 * (1 - t) * q.uniform(.4, 1))])[0]
        blob(m, p, .40 - .22 * t, LEAF * (.75 + .3 * q.random()) if i % 5 < 2 else (col * .92 if i % 2 else PINK2 if col is PINK else col * .88), seed * 31 + i, .85, sway=.05 + .12 * t)


def cycle(m, x, z, yaw, col):
    h = Place(m, x, z, yaw)
    for q in (-.52, .52):
        t = np.linspace(0, 2 * np.pi, 17)
        for a, b in zip(t[:-1], t[1:]):
            h.tube((q + .33 * np.cos(a), .34 + .33 * np.sin(a), 0), (q + .33 * np.cos(b), .34 + .33 * np.sin(b), 0), .017, RUBBER, 4, mat=DUSTY)
        for a in np.arange(0, np.pi, np.pi / 5):
            h.tube((q - .32 * np.cos(a), .34 - .32 * np.sin(a), 0), (q + .32 * np.cos(a), .34 + .32 * np.sin(a), 0), .004, TIN, 3, cast=False, mat=METAL)
    for a, b in (((-.52, .34), (-.16, .80)), ((-.52, .34), (-.05, .32)), ((-.05, .32), (-.20, .90)), ((-.05, .32), (.36, .80)), ((-.18, .82), (.36, .84)), ((.52, .34), (.34, .96))):
        h.tube((*a, 0), (*b, 0), .020, col, 6, mat=METAL)
    h.tube((.34, .96, -.26), (.34, .96, .26), .014, TIN * .7, 5, mat=METAL)
    h.box((-.34, .90, -.08), (-.08, .96, .08), DARK, mat=CLOTH)


def rickshaw(m, x, z, yaw):
    """Three wheels, a yellow roof, a horn that everybody knows."""
    h, G, Y = Place(m, x, z, yaw), np.array([.13, .36, .24]), np.array([.93, .72, .17])
    for a, b in ((-.95, -.55), (-.95, .55), (1.05, 0)):
        h.tube((a, .22, b - .06), (a, .22, b + .06), .22, RUBBER, 14, mat=DUSTY)
        h.tube((a, .22, b - .065), (a, .22, b + .065), .10, TIN, 10, mat=METAL)
    h.box((-1.30, .26, -.64), (.45, .86, .64), G, mat=METAL)
    h.box((-1.30, .80, -.655), (.45, .88, .655), Y, cast=False, mat=METAL)
    h.quad([(.45, .26, .64), (1.22, .30, .22), (1.18, .92, .20), (.45, .92, .64)], G, two=True, mat=METAL)
    h.quad([(1.22, .30, -.22), (.45, .26, -.64), (.45, .92, -.64), (1.18, .92, -.20)], G, two=True, mat=METAL)
    h.quad([(1.22, .30, .22), (1.22, .30, -.22), (1.18, .92, -.20), (1.18, .92, .20)], G * 1.1, two=True, mat=METAL)
    h.tube((1.21, .74, 0), (1.27, .74, 0), .09, WHITE, 12, cast=False, mat=METAL)
    h.quad([(1.17, .92, .42), (1.17, .92, -.42), (.92, 1.62, -.50), (.92, 1.62, .50)], DARK, lit=False, two=True, cast=False)
    for s_ in (-1, 1):
        h.tube((1.17, .90, s_ * .44), (.90, 1.66, s_ * .55), .022, DARK, 5, mat=METAL)
        h.tube((-.30, .86, s_ * .62), (-.30, 1.66, s_ * .60), .022, DARK, 5, mat=METAL)
    h.box((-1.30, 1.62, -.62), (1.0, 1.74, .62), Y, mat=CLOTH)
    h.box((-1.32, .86, -.62), (-1.24, 1.66, .62), Y * .92, mat=CLOTH)
    h.box((-1.10, .86, -.55), (-.40, 1.02, .55), PLUM * .8, mat=CLOTH)
    h.box((-1.22, .98, -.55), (-1.05, 1.42, .55), PLUM * .9, mat=CLOTH)


def block(m, x, z, yaw, w, d, H, col, seed):
    """A house of the next street: only seen over the roofs, so it is simple."""
    r = np.random.default_rng(seed)
    h = Place(m, x, z, yaw)
    h.box((-w / 2, 0, -d), (w / 2, H, 0), col, top=SAND, cast=False)
    h.box((-w / 2 - .12, H - .1, -d - .1), (w / 2 + .12, H + .5, .14), col * .86, cast=False)
    n = max(2, int(w / 2.7))
    for f in range(int(H / 3)):
        for i in range(n):
            if r.random() < .86:
                q, y = -w / 2 + w * (i + .5) / n, f * 3 + 1.0
                h.box((q - .62, y - .1, 0), (q + .62, y + 1.4, .06), WHITE * .85, cast=False)
                h.quad([(q - .5, y, .065), (q + .5, y, .065), (q + .5, y + 1.3, .065), (q - .5, y + 1.3, .065)], DARK, lit=False, cast=False)
    # Its sides were bare and looked like pillars in the haze. A side has fewer windows, a pipe, and years of rain.
    for e in (-1, 1):
        g = Place(m, *(h.w((e * w / 2, 0, -d / 2))[[0, 2]]), yaw - e * np.pi / 2 if e > 0 else yaw + np.pi / 2)
        if ((g.w((0, 0, 1)) - g.o) @ (h.w((e, 0, 0)) - h.o)) < 0:
            g = Place(m, *(h.w((e * w / 2, 0, -d / 2))[[0, 2]]), yaw + e * np.pi / 2)
        for f in range(int(H / 3)):
            for q in (-d * .25, d * .22):
                if r.random() < .7:
                    y = f * 3 + 1.1
                    g.box((q - .55, y - .1, 0), (q + .55, y + 1.2, .06), CEMENT, cast=False, mat=CONCRETE)
                    g.quad([(q - .44, y, .065), (q + .44, y, .065), (q + .44, y + 1.1, .065), (q - .44, y + 1.1, .065)], DARK, lit=False, cast=False)
        g.tube((d * .02, 0, .10), (d * .02, H, .10), .07, TIN * .6, 5, cast=False, mat=METAL)
        g.col, g.wall = col, PLASTER
        for i in range(2):
            stain(g, -d / 4 + i * d / 2, H - .2, d / 2, min(3.0, H * .4), col, seed * 13 + i + e)
    if seed % 3 == 0 and H > 8:                                                  # every third one has balconies and stairs up to the roof
        for f in range(1, int(H / 3)):
            q = -w / 2 + w * ((f * 2 + seed) % n + .5) / n
            h.box((q - 1.1, f * 3 + .75, 0), (q + 1.1, f * 3 + .9, .9), col * .8, cast=False)
            h.box((q - 1.1, f * 3 + .9, .82), (q + 1.1, f * 3 + 1.5, .9), col * .62, cast=False)
        h.box((w * .12, H + .5, -d + 1), (w * .12 + 2.4, H + 2.9, -d + 4), col * .94, top=SAND, cast=False)
    elif seed % 3 == 1:                                                          # and some a big painted wall
        h.quad([(-w * .36, H - 2.6, .08), (w * .10, H - 2.6, .08), (w * .10, H - .7, .08), (-w * .36, H - .7, .08)], [OCHRE, SKYBLUE * .8, BRICK, MINT * .8][seed % 4], cast=False)
        h.quad([(-w * .25 + .62 * np.cos(i * .449), H - 1.65 + .62 * np.sin(i * .449), .10) for i in range(14)], WHITE * .95, cast=False)
        h.quad([(-w * .10, H - 1.9, .10), (w * .06, H - 1.9, .10), (w * .06, H - 1.4, .10), (-w * .10, H - 1.4, .10)], WHITE * .9, cast=False)
    if r.random() < .6:
        q = r.uniform(-w / 3, w / 3)
        h.tube((q, H + .5, -d / 2), (q, H + 2.0, -d / 2), (.8, .72), TANK * 1.3, 12, cast=False, mat=DUSTY)


def crate(m, x, z, yaw, s=.36, y=0, col=OCHRE):
    h = Place(m, x, z, yaw)
    h.box((-s / 2, y, -s * .36), (s / 2, y + s * .8, s * .36), col * .9)
    for k in (.18, .50, .82):
        for zf in (s * .36 + .006,):
            h.quad([(-s / 2, y + s * .8 * k - .02, zf), (s / 2, y + s * .8 * k - .02, zf), (s / 2, y + s * .8 * k + .02, zf), (-s / 2, y + s * .8 * k + .02, zf)], WOOD, cast=False)


def _solid(m, h, f, lo, hi, cell, count, paint, sway=None):
    import solid as F
    v, n, t = F.mesh_of(f, lo, hi, cell, count)
    w = h.w(v)
    for a in t:
        q = v[a]
        m.poly(w[a], paint(q.mean(0)), nrm=n[a] @ h.r.T, mat=DUSTY, sway=None if sway is None else sway(q), keep=False)


def cow(m, x, z, yaw):
    """Soft grey, a dark face, a bell. Her knees are bent a little, she has been standing here since the morning."""
    import solid as F
    def f(p):
        q = F.mir(p)
        d = F.cone(p, (0, 1.00, -.62), (0, 1.0, .46), .30, .28, (1, 1.12, 1))
        d = F.su(d, F.ell(p, (0, .88, -.05), (.27, .24, .42)), .10)                                     # the belly
        d = F.su(d, F.ell(q, (.13, 1.16, -.72), (.13, .13, .16)), .08)                                  # hips
        d = F.su(d, F.cone(p, (0, 1.10, .50), (0, 1.36, .96), .175, .125), .12)
        d = F.su(d, F.cone(p, (0, .95, .62), (0, 1.12, .86), .05, .06), .10)                            # loose skin at the neck
        d = F.su(d, F.cone(p, (0, 1.42, 1.0), (0, 1.17, 1.32), .118, .078), .05)
        d = F.su(d, F.cone(q, (.09, 1.47, .98), (.27, 1.42, .93), .028, .050, (1, .6, 1)), .02)
        d = F.su(d, F.ell(p, (0, 1.29, .26), (.11, .15, .16)), .08)
        for zz, k in ((.40, .05), (-.62, -.07)):
            d = F.su(d, F.cone(q, (.17, .84, zz), (.165, .44, zz + k), .105, .058), .07)
            d = F.su(d, F.cone(q, (.165, .44, zz + k), (.16, .09, zz + .01), .056, .042), .03)
            d = F.su(d, F.cone(q, (.16, .09, zz + .01), (.16, .02, zz + .03), .052, .062), .02)
        return F.su(d, F.cone(p, (0, 1.12, -.90), (0, .52, -1.0), .028, .024), .03)
    h = Place(m, x, z, yaw)
    base, dark = rgb("#C9C0B4"), rgb("#6E645C")
    def paint(c):
        if c[1] < .075:
            return rgb("#3A322C")                                                                       # hooves
        k = np.sin(c[0] * 6 + 1) + np.sin(c[1] * 5) + np.sin(c[2] * 5 + 2)
        k = np.clip((k - .7) / .5, 0, 1)
        col = base * (1 - k) + dark * k
        if c[2] > 1.18 and c[1] < 1.34:
            col = rgb("#4E4440")                                                                        # muzzle
        return col * (.80 + .20 * np.clip(c[1], 0, 1))
    def sway(q):
        return np.clip((-.93 - q[:, 2]) * 6, 0, 1) * np.clip((1.15 - q[:, 1]) * 1.6, 0, 1) * .8 + np.clip((np.abs(q[:, 0]) - .13) * 6, 0, 1) * (q[:, 2] > .85) * .22 + np.clip((q[:, 2] - .95) * 2, 0, 1) * .10
    _solid(m, h, f, (-.5, -.05, -1.2), (.5, 1.7, 1.55), .030, 1500, paint, sway)
    for s in (-1, 1):
        h.tube((s * .07, 1.50, .98), (s * .15, 1.60, .97), (.024, .018), STONE * .8, 7)
        h.tube((s * .15, 1.60, .97), (s * .13, 1.72, .96), (.018, .005), STONE * .6, 7)
        h.tube((s * .092, 1.40, 1.05), (s * .108, 1.40, 1.06), (.024, .012), np.array([.06, .05, .05]), 9, cast=False, mat=METAL)
        h.tube((s * .035, 1.17, 1.385), (s * .037, 1.17, 1.396), (.013, .008), np.array([.10, .07, .07]), 7, cast=False)
    h.tube((-.02, 1.02, .82), (.02, 1.02, .82), .010, BRICK, 5, cast=False, mat=CLOTH)
    h.tube((0, .98, .80), (0, .89, .80), (.026, .042), OCHRE * .9, 9, cast=False, mat=METAL)            # the bell


def build():
    m = Mesh()
    s = Mesh()
    cols = [CREAM, ROSE, BRICK, SAND, CREAM * .96, OCHRE * 1.02, ROSE * 1.05]
    # The view behind the bowler: a narrow street that runs away, houses on both sides.
    house(m, -8.6, -37.5, .18, 9.5, 8, 2, CREAM, ROSE, seed=3, awning=True, tank=False, door_at=2)
    hs, top = house(m, 9.2, -38.5, -.22, 9.0, 8, 3, BRICK, CREAM, seed=5, door_at=1)
    climber(m, hs, -3.3, 6.0, 1.6, PINK, 31, 3.0)
    house(m, -7.6, -52, .55, 9, 8, 3, ROSE, CREAM, seed=8, tank=True)
    house(m, 7.0, -54, -.55, 9, 8, 2, SAND, BRICK, seed=9)
    house(m, .5, -72, 0, 11, 7, 1, CREAM, BRICK, seed=12)
    # The rest of the ring.
    k = 0
    for deg in list(range(36, 172, 19)) + list(range(190, 330, 19)):
        a = np.radians(deg)
        R = 36.5 + 1.8 * np.sin(deg)
        x, z = R * np.sin(a), -R * np.cos(a)
        hs, top = house(m, x, z, np.arctan2(-x, -z) + .06 * np.sin(deg * 3), 9 + 2 * np.sin(deg * 7), 8, 1 + (k * 7 + 1) % 3, cols[k % len(cols)],
              [BRICK, CREAM, ROSE][k % 3], seed=20 + k, awning=k % 4 == 1, bare=cols[k % len(cols)][2] > .5 and k % 3 == 0, tank=k % 2 == 0)
        if k % 3 == 1:
            climber(m, hs, [-2.9, 3.0, 2.6][k // 3 % 3], top, 2.2, [PINK, PINK, OCHRE * 1.1][k // 3 % 3], 40 + k, min(top - 1.0, 3.2))
        k += 1
    roof(m, s)
    shop(m)
    doorstep(m)
    scene_things(m)
    edges(m)
    school(m)
    # A low brick wall, left and right of the street mouth.
    for x0, x1, z0 in [(-16.5, -12.4, -35.0), (13.0, 17.4, -34.6)]:
        h = Place(m, 0, z0, 0)
        q = np.random.default_rng(int(x0 * 10) + 900)
        h.box((x0 + .05, 0, -.135), (x1 + .35, 1.17, .135), MORTAR * .8, mat=CONCRETE)        # mortar between them, so no light comes through
        tones = [BRICK * .86, BRICK2 * .92, BRICK * .72, BRICK2 * 1.08, STONE * .72]
        for c in range(6):
            off = .22 * (c % 2)
            for i in np.arange(x0, x1, .46):
                if c == 5 and q.random() < .12:
                    continue
                k, w_ = (lambda u: u * .72 + u.mean() * .28)(tones[q.integers(0, 5)]) * q.uniform(.9, 1.08), .43 if q.random() > .10 else q.uniform(.22, .36)      # some are broken
                if c < 2 and q.random() < .3:
                    k = k * .55 + MOSS * .45
                j = q.uniform(-.012, .012)
                h.box((i + off, c * .2, -.16 + j), (i + off + w_, c * .2 + .185, .16 + j), k, cast=c in (0, 5), mat=CONCRETE)
    tree(m, -16.6, -30.4, 1.15, 2)
    tree(m, 22, -26, 1.0, 5, LEAF2)
    tree(m, -29, 13, 1.2, 6)
    tree(m, 9, 31.5, 1.1, 7, LEAF2)
    A, B, C, D = pole(m, -5.2, -34.0, lamp=(.15, 1.2)), pole(m, 14.6, -31.2, 7.6, lamp=(-.5, 1.1)), pole(m, -26.0, -21.5), pole(m, 30.5, -9)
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
    cow(m, -21.5, -27.0, .75)
    for x, z, yaw, y in [(8.4, -34.6, .2, 0), (8.85, -34.5, -.1, 0), (8.6, -34.55, .4, .3), (-3.4, -34.8, .1, 0), (28, 15, .3, 0), (28.4, 15.3, 1, 0)]:
        crate(m, x, z, yaw, .46, y, OCHRE if y == 0 else SLATE)
    for x, z in [(11.2, -33.9), (11.5, -33.7)]:
        h = Place(m, x, z, .2)
        h.tube((0, 0, 0), (0, .22, 0), .36, RUBBER, 14, mat=DUSTY)
    cycle(m, 6.6, -34.9, .12, np.array([.16, .34, .42]))
    cycle(m, 25.5, 17.5, 2.2, BRICK)
    cycle(m, -27.5, 17.0, .9, SLATE * .7)
    # Wicket of the little ones, painted on the wall.
    for q in (14.2, 14.42, 14.64):
        m.poly([(q - .025, .02, -34.43), (q + .025, .02, -34.43), (q + .025, .74, -34.43), (q - .025, .74, -34.43)], WHITE, cast=False)
    # The next streets, over the roofs.
    q = np.random.default_rng(77)
    for i, deg in enumerate(np.arange(-172, 180, 9.5)):
        a, R = np.radians(deg + q.uniform(-2, 2)), q.uniform(56, 82)
        if abs(deg) < 7:
            continue
        block(m, R * np.sin(a), -R * np.cos(a), np.arctan2(-np.sin(a), np.cos(a)) + q.uniform(-.3, .3), q.uniform(8, 13), 8, q.choice([7., 10., 10., 13., 16.]), [CREAM, SAND, ROSE, BRICK * 1.1, MINT, SKYBLUE * 1.05, OCHRE * .45 + CREAM * .52][i % 7] * q.uniform(.85, 1.0), 300 + i)
    for i, (x, z, k) in enumerate([(-19, -47, 1.5), (18, -50, 1.45), (-3.5, -66, 1.2), (36, -38, 1.6), (-41, -32, 1.6), (47, 4, 1.7), (-47, 6, 1.7), (30, 38, 1.6), (-31, 36, 1.6), (4, 50, 1.7), (20.5, -36.0, .8)]):
        tree(m, x, z, k, 60 + i, LEAF * .92 if i % 2 else LEAF2)
    bunting(s, (-5.2, 5.9, -34.0), (6.2, 5.4, -36.0), .85, 1)
    bunting(s, (-4.4, 6.4, -41.0), (6.0, 6.2, -42.5), .9, 4)
    bunting(s, (-26.0, 6.2, -21.5), (-16.6, 5.0, -30.4), .8, 2)
    bunting(s, (30.5, 6.4, -9), (32.0, 5.6, 6), .9, 3)
    # Grass and stones, where no feet go.
    for i in range(420):
        a = q.uniform(0, 2 * np.pi)                                               # in clumps, not in a line
        R = 35.0 - abs(q.normal(0, 1.0)) * (1.2 + 1.6 * (np.sin(a * 11 + 1) > .2)) - (q.uniform(0, 5) if i % 9 == 0 else 0)
        x, z = R * np.sin(a), -R * np.cos(a)
        if abs(x) < 4.5 and z < 0:
            continue
        if i % 3:
            tuft(m, x, z, q.uniform(.12, .34), [LEAF, LEAF2, OCHRE * .8][i % 3 if i % 7 else 2] * .9, 700 + i)
        else:
            stone(m, x, z, q.uniform(.03, .13), 1200 + i)
    for i in range(46):                                                          # dry grass in small islands, where nobody runs much
        a, R = q.uniform(0, 2 * np.pi), q.uniform(19, 31)
        x, z = R * np.sin(a), -R * np.cos(a)
        for j in range(q.integers(1, 4)):
            tuft(m, x + q.normal(0, .5), z + q.normal(0, .5), q.uniform(.08, .17), [OCHRE * .8, LEAF2 * .9, LEAF][i % 3], 5000 + i * 5 + j, n=6)
    for i in range(70):                                                          # a few that came out onto the ground
        a, R = q.uniform(0, 2 * np.pi), q.uniform(9, 30)
        stone(m, R * np.sin(a), -R * np.cos(a), q.uniform(.012, .035), 2200 + i)
    # Hills far away, one behind the other, already the colour of the air.
    for R, hgt, col, f in [(150, 13, rgb("#8F9CAB"), 1.0), (125, 6.5, rgb("#7F8C93"), 2.1)]:
        n = 260
        ring = [(R * np.sin(t), hgt * (.75 + .42 * np.sin(3 * t * f + 1) + .24 * np.sin(7 * t * f + 2) + .10 * np.sin(17 * t + 1) + .05 * np.sin(29 * t) + .03 * np.sin(61 * t + 2) + .022 * np.sin(113 * t) + .015 * np.sin(197 * t + 1)), -R * np.cos(t)) for t in np.linspace(0, 2 * np.pi, n + 1)]
        for a, b in zip(ring[:-1], ring[1:]):
            m.poly([(a[0], -1, a[2]), (b[0], -1, b[2]), b, a], col, mat=AIR, cast=False, keep=True)
    # A water tower and a chimney stand before them.
    for deg, R, kind in ((-63, 104, 0), (48, 108, 1), (128, 100, 0), (-140, 106, 1)):
        a = np.radians(deg); h = Place(m, R * np.sin(a), -R * np.cos(a), 0)
        c = rgb("#A9857A")
        if kind == 0:
            for u in range(4):
                h.tube((3 * np.cos(u * 1.571), 0, 3 * np.sin(u * 1.571)), (2 * np.cos(u * 1.571), 17, 2 * np.sin(u * 1.571)), .35, c, 5, cast=False, mat=AIR)
            h.tube((0, 17, 0), (0, 21.5, 0), (3.6, 3.6), c, 14, cast=False, mat=AIR); h.tube((0, 21.5, 0), (0, 23, 0), (3.6, .6), c * .95, 14, cast=False, mat=AIR)
        else:
            h.tube((0, 0, 0), (0, 29, 0), (1.7, 1.0), c, 10, cast=False, mat=AIR)
    return m, s


SUN_LIGHT = np.array([3.10, 2.86, 2.44])
SKY_UP, SKY_SIDE = np.array([.34, .47, .78]), np.array([.66, .74, .86])
GROUND = np.array([.36, .27, .185])


def linear(c):
    c = np.asarray(c)
    return np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)


def sky(d):
    """How bright the sky is in a direction."""
    k = np.clip(d[:, 1], 0, 1)[:, None] ** .6
    glow = np.clip(d @ (SUN * [1, .3, 1] / np.linalg.norm(SUN * [1, .3, 1])), 0, 1)[:, None] ** 3
    return SKY_SIDE * (1 - k) + SKY_UP * k + glow * np.array([.9, .82, .66])


class Light:
    """Follows real rays: is the sun seen from here, how much sky, and what the walls and the ground give back."""

    def __init__(self, *meshes):
        import trimesh
        from trimesh.ray.ray_pyembree import RayMeshIntersector
        v, t, col, nor = [np.array([(-95, 0, -95), (95, 0, -95), (95, 0, 95), (-95, 0, 95)], float)], [(0, 2, 1), (0, 3, 2)], [GROUND] * 2, [(0, 1, 0)] * 2
        k = 4
        hole = np.random.default_rng(8)
        for m in meshes:
            for pts, c, mat, S, cast, N, n, keep, U in m.f:
                if not cast or mat == AIR:
                    continue
                if mat == LEAFY:                                   # most of a leaf card is holes: the sun falls through in spots
                    o, a, b = pts[0], pts[1] - pts[0], pts[3] - pts[0]
                    big = np.linalg.norm(a) > .9
                    for _ in range(16 if big else 3):
                        q, w = (hole.uniform(.14, .80, 2) + hole.uniform(-.05, .05, 2)), hole.uniform(.05, .11) if big else hole.uniform(.16, .30)
                        t0 = hole.uniform(0, 6.3)
                        e0, e1 = (a * np.cos(t0) + b * np.sin(t0)) * w, (b * np.cos(t0) - a * np.sin(t0)) * w * hole.uniform(.4, 1)
                        z = o + a * q[0] + b * q[1]
                        v.append(np.array([z - e0 - e1, z + e0 - e1, z + e0 + e1, z - e0 + e1]))
                        for i in (1, 2):
                            t.append((k, k + i, k + i + 1)); col.append(np.array([.10, .16, .05])); nor.append(n)
                        k += 4
                    continue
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


def fine(m, step=1.05, atlas=None):
    """Cuts large pieces into small ones, so that soft light has points to live on. Drops what nobody can see."""
    P, N, C, M, S, T, W = [], [], [], [], [], [], []
    k = 0
    # Seen from the pitch, and from the places where scenes play.
    ring = np.array([(14 * np.cos(a), y, 14 * np.sin(a)) for a in np.linspace(0, 6.28, 9) for y in (0, 9)] + [(-8, 8.2, -34), (-11, 8.0, -41), (-5, 8.6, -43), (-8, 9.5, -45)])
    for number, (pts, c, mat, sw, cast, nn, n, keep, uv) in enumerate(m.f):
        if not keep and ((ring - pts[0]) @ n).max() < 0:
            continue
        own = None if atlas is None else atlas.get(number)
        if own is not None:
            nu = nv = 0
        elif len(pts) == 4 and mat != AIR and mat != LEAFY:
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
            q, qn, qs = w @ pts, w @ nn, w @ uv
        else:
            q, qn, qs = pts, nn, uv
            tri = [(0, i, i + 1) for i in range(1, len(pts) - 1)]
        P.append(q); N.append(qn); S.append(qs); W.append(np.full((len(q), 2), -1.) if own is None else own)
        C.append(np.tile(c, (len(q), 1))); M.append(np.full(len(q), mat)); T.append(np.array(tri) + k)
        k += len(q)
    return [np.concatenate(x) for x in (P, N, C, M, S, T, W)]


MAP_W, MAP_H = 4096, 2048


def lightmap(m, light, name):
    """Every flat piece one can come near to gets its own place in one picture: how much sky and bounced light (rgb), how much sun (alpha).
    So the shade of a balcony or of a tree on a wall has a real edge."""
    todo = []
    for i, (pts, c, mat, sw, cast, nn, n, keep, uv) in enumerate(m.f):
        if len(pts) != 4 or mat in (AIR, LEAFY, BARKY, FLAT, GLASS) or sw.any():
            continue
        ring = np.array([(14 * np.cos(a), y, 14 * np.sin(a)) for a in np.linspace(0, 6.28, 9) for y in (0, 9)] + [(-8, 8.2, -34), (-11, 8.0, -41), (-5, 8.6, -43), (-8, 9.5, -45)])
        if not keep and ((ring - pts[0]) @ n).max() < 0:
            continue
        a, b = max(np.linalg.norm(pts[1] - pts[0]), np.linalg.norm(pts[2] - pts[3])), max(np.linalg.norm(pts[3] - pts[0]), np.linalg.norm(pts[2] - pts[1]))
        far = np.linalg.norm(pts.mean(0)[[0, 2]])
        if far > 62 or min(a, b) < .13 or a * b < .06:
            continue
        t = .055 if far < 47 else .16
        todo.append((i, max(2, int(np.ceil(a / t))) + 1, max(2, int(np.ceil(b / t))) + 1))
    todo.sort(key=lambda q: -q[2])                                               # shelves, the high ones first
    x = y = h = 0
    at, atlas = [], {}
    for i, w_, h_ in todo:
        w_ = min(w_, MAP_W - 4)
        if x + w_ + 3 > MAP_W:
            x, y, h = 0, y + h, 0
        if y + h_ + 3 > MAP_H:
            print("no room left for", len(todo) - len(at), "pieces"); break
        at.append((i, x + 1, y + 1, w_, h_))
        x0, y0, x1, y1 = (x + 1.5) / MAP_W, (y + 1.5) / MAP_H, (x + .5 + w_) / MAP_W, (y + .5 + h_) / MAP_H
        atlas[i] = np.array([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])
        x, h = x + w_ + 3, max(h, h_ + 3)
    print(name, "light picture:", len(at), "pieces, filled to line", y + h)
    P, N, X, Y = [], [], [], []
    for i, x, y, w_, h_ in at:
        pts, n = m.f[i][0], m.f[i][6]
        u, v = np.meshgrid(np.clip(np.linspace(0, 1, w_), .004, .996), np.clip(np.linspace(0, 1, h_), .004, .996))
        w = np.stack([(1 - u) * (1 - v), u * (1 - v), u * v, (1 - u) * v], -1).reshape(-1, 4)
        P.append(w @ pts); N.append(np.tile(n, (len(w), 1)))
        gx, gy = np.meshgrid(np.arange(x, x + w_), np.arange(y, y + h_)); X.append(gx.ravel()); Y.append(gy.ravel())
    P, N, X, Y = map(np.concatenate, (P, N, X, Y))
    P[:, 1] = np.maximum(P[:, 1], .012)
    img = np.zeros((MAP_H, MAP_W, 4), np.float32); full = np.zeros((MAP_H, MAP_W), np.float32)
    full[Y, X] = 1
    some = np.where((X % 2 == 0) & (Y % 2 == 0))[0]                             # soft light is worked out at every second place
    edge = np.zeros(len(P), bool)
    for i in range(0, len(P), 400000):
        q = slice(i, i + 400000)
        img[Y[q], X[q], 3] = light.sun(P[q], N[q], 12)
    for i in range(0, len(some), 300000):
        q = some[i: i + 300000]
        img[Y[q], X[q], :3] = np.clip(light.around(P[q] + N[q] * .01, N[q], 48), 0, 2)
    # Fill between the places, and smooth, but never from one piece into another.
    soft, have = img[::2, ::2, :3].copy(), np.zeros((MAP_H // 2, MAP_W // 2), np.float32)
    have[Y[some] // 2, X[some] // 2] = 1
    label = np.zeros((MAP_H, MAP_W), np.int32)
    for k, (i, x, y, w_, h_) in enumerate(at):
        x2, y2 = (x + 1) // 2, (y + 1) // 2
        a = soft[y2: (y + h_ + 1) // 2, x2: (x + w_ + 1) // 2]
        if a.shape[0] < 1 or a.shape[1] < 1:
            img[y - 1: y + h_ + 1, x - 1: x + w_ + 1, :3] = light.around(m.f[i][0].mean(0)[None] + m.f[i][6] * .01, m.f[i][6][None], 60)
        else:
            a = cv2.GaussianBlur(a, (0, 0), 1.0, borderType=cv2.BORDER_REPLICATE)
            img[y: y + h_, x: x + w_, :3] = cv2.resize(a, (w_, h_), interpolation=cv2.INTER_LINEAR).reshape(h_, w_, 3)
        b = img[y: y + h_, x: x + w_].copy()
        img[y - 1: y + h_ + 1, x - 1: x + w_ + 1] = cv2.copyMakeBorder(b, 1, 1, 1, 1, cv2.BORDER_REPLICATE)
    out = np.concatenate([np.sqrt(np.clip(img[..., :3] / 2, 0, 1)), np.clip(img[..., 3:], 0, 1)], -1)
    out = (out * 255).round().astype(np.uint8); out[..., 3] = np.maximum(out[..., 3], 1)
    cv2.imwrite(str(OUT / f"{name}_light.webp"), out[..., [2, 1, 0, 3]], [cv2.IMWRITE_WEBP_QUALITY, 90])
    return atlas


def save(m, name, light, sectors=1, picture=False):
    P, N, C, M, S, T, W = fine(m, atlas=lightmap(m, light, name) if picture else None)
    ok = (M != AIR) & (W[:, 0] < 0)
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
        f.write(struct.pack("<4sI", b"MSH3", len(data)))
        for used, t in data:
            f.write(struct.pack("<II", len(used), len(t)))
            f.write(P[used].astype("<f4").tobytes()); f.write(N[used].astype("<f4").tobytes())
            f.write(np.concatenate([C[used], sun[used, None]], 1).astype("<f4").tobytes())
            f.write(np.concatenate([np.clip(amb[used] / 2, 0, 1), M[used, None] / 16], 1).astype("<f4").tobytes())
            f.write(S[used].astype("<f4").tobytes()); f.write(W[used].astype("<f4").tobytes()); f.write(t[:, ::-1].astype("<i4").tobytes())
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
    gw, gh = (256, 896) if near else (1400, 1400)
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
        edge = 1.32 + .07 * np.sin(zz * 2.3) + .05 * np.sin(zz * 5.1 + 1)
        strip = 1 / (1 + np.exp((np.abs(xx) - edge) * 16)) * (zz < 1.9) * (zz > -16.9)      # the beaten strip: lighter and harder than the rest
        tone += .30 * strip + .16 * np.clip(1 - np.abs(xx) / 1.0, 0, 1) ** .7
        tone -= .22 * np.exp(-((np.abs(xx) - edge - .06) / .05) ** 2) * (noise(n, 90, 12)[:H, :W] > .35)          # sand that the broom has left at its side
        crack = np.zeros((H, W), np.uint8)
        rc = np.random.default_rng(41)
        for _ in range(26):
            x, z, a = rc.uniform(-1.1, 1.1), rc.uniform(-16, 1.2), rc.uniform(0, 6.28)
            for _ in range(rc.integers(5, 14)):
                a += rc.normal(0, .55)
                x1_, z1_ = x + .09 * np.cos(a), z + .09 * np.sin(a)
                if abs(x1_) > 1.2:
                    break
                cv2.line(crack, tuple(int(v) for v in px(x, z)), tuple(int(v) for v in px(x1_, z1_)), 255, 1, cv2.LINE_AA)
                x, z = x1_, z1_
        tone -= .55 * cv2.GaussianBlur(crack, (0, 0), 1.1).astype(np.float32) / 255
        for cz in (-1.0, -14.6):
            tone += .28 * np.exp(-((xx + .35) ** 2 / .5 + (zz - cz) ** 2 / .9))
        tone -= .5 * (np.exp(-((xx - 1.9 - .12 * np.sin(zz * .9)) / .07) ** 2) + np.exp(-((xx - 2.45 - .12 * np.sin(zz * .9)) / .07) ** 2)) * (noise(n, 60, 9)[:H, :W] > .32)
    else:
        tone = .46 + .8 * (noise(n, 14, 5) - .5) + .45 * (noise(n, 40, 6) - .5) + .25 * (noise(n, 130, 7) - .5)
        tone = tone[:H, :W]
        # Everybody's ways over the ground: paths of feet, wheels of a scooter and of a cart, a wet place at the pump, ashes of a fire.
        way = np.zeros((H, W), np.float32); wheel = np.zeros((H, W), np.uint8)
        rc = np.random.default_rng(61)
        def curve(x_a, z_a, x_b, z_b, bend, n_=90):
            u = np.linspace(0, 1, n_); dx, dz = x_b - x_a, z_b - z_a; l_ = np.hypot(dx, dz)
            off = bend * np.sin(np.pi * u) + .25 * np.sin(u * 17 + bend)
            return x_a + dx * u - dz / l_ * off, z_a + dz * u + dx / l_ * off
        for q_ in ((-34, 8, 10, -34, 5), (34, 12, -6, -34, -7), (-20, 30, 33, -8, 6), (-34, -10, 24, 28, -5), (4, 34, 6, -34, 9)):
            X, Z = curve(*q_)
            one = np.zeros((H, W), np.float32)
            cv2.polylines(one, [np.round(px(X, Z)).astype(np.int32)], False, 1.0, int(1.1 * kx), cv2.LINE_AA)
            way = np.maximum(way, cv2.GaussianBlur(one, (0, 0), .35 * kx))
        tone += .26 * way
        for q_, gap in (((-33, 14, 30, -14, 8), .0), ((33, 20, -9, -34, 10), .0), ((-28, -18, 14, 33, -9), .95), ((-33, -2, 31, 5, 13), .95)):
            for e in ((0,) if gap == 0 else (-gap / 2, gap / 2)):
                X, Z = curve(*q_, 160)
                gx_, gz_ = np.gradient(X), np.gradient(Z); l_ = np.hypot(gx_, gz_)
                cv2.polylines(wheel, [np.round(px(X - gz_ / l_ * e, Z + gx_ / l_ * e)).astype(np.int32)], False, 255, max(2, int(.11 * kx)), cv2.LINE_AA)
        tone -= .34 * cv2.GaussianBlur(wheel, (0, 0), 1.2).astype(np.float32) / 255 * (noise(n, 50, 13)[:H, :W] > .30)
        zz, xx = np.meshgrid(np.linspace(z0, z1, H, dtype=np.float32), np.linspace(x0, x1, W, dtype=np.float32), indexing="ij")
        wob_ = noise(n, 60, 14)[:H, :W] - .5
        for x_, z_, r_, k_ in ((32.2, -3.4, 1.7, .55), (-24.0, -23.4, 1.6, .55), (-17.5, 17.0, .8, .6), (19.0, 15.0, .7, .55), (24.0, -12.0, 3.2, -.26), (-10.0, 27.0, 3.4, -.26), (13.0, 22.0, 3.2, .30), (-26.0, 3.0, 3.4, .28), (18.5, -20.0, 2.8, .28), (-15.0, -19.0, 3.0, .26), (6.0, 14.0, 2.6, .20), (26.0, 13.0, 3.0, .26)):
            tone -= k_ * np.clip(1.3 - (np.hypot(xx - x_, zz - z_) / r_ + wob_ * 1.6), 0, 1)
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
            if np.sin(a * 23) + np.sin(a * 9 + 2) > .1:                          # only here and there: the stones show the rest
                line(32 * np.sin(a), -32 * np.cos(a), 32 * np.sin(b), -32 * np.cos(b), .11)
        # What children draw: squares to hop, a sun, a wicket that nobody needed.
        for x_, z_, a in ((-13.5, 21.5, .4), (24.5, 4.0, 1.9), (-24.0, -9.0, 2.6)):
            c_, s_ = np.cos(a), np.sin(a)
            g = lambda u, v: (x_ + u * c_ - v * s_, z_ + u * s_ + v * c_)
            for i in range(6):
                w_ = .55 if i % 3 != 2 else 1.1
                line(*g(-w_ / 2, i * .55), *g(w_ / 2, i * .55), .05); line(*g(-w_ / 2, i * .55), *g(-w_ / 2, (i + 1) * .55), .05); line(*g(w_ / 2, i * .55), *g(w_ / 2, (i + 1) * .55), .05)
    # A match has gone over the lines: gaps where shoes were, and the chalk they carried on.
    q_ = noise(max(W, H), 60 if near else 90, 15)[:H, :W]
    worn = chalk.astype(np.float32) * np.clip((q_ - .26) * 5.0, 0, 1)
    if near:
        for dx, dz, k_ in ((.10, .05, .22), (-.07, .13, .18), (.03, -.12, .14)):
            worn = np.maximum(worn, k_ * np.roll(chalk, (int(dz * kz), int(dx * kx)), (0, 1)).astype(np.float32) * (q_ < .42))
    chalk = np.clip(worn, 0, 255).astype(np.uint8)
    soft = 9 if near else 5
    f = lambda a: cv2.resize(cv2.GaussianBlur(a, (0, 0), soft * .5), (w, h), interpolation=cv2.INTER_AREA)
    img = np.stack([f(chalk), np.clip(f(tone.astype(np.float32)) * 255, 0, 255).astype(np.uint8), np.clip(shadow * 255, 0, 255).astype(np.uint8), np.clip(open_ * 200, 1, 255).astype(np.uint8)], -1)
    cv2.imwrite(str(OUT / f"{name}.png"), img)
    print(name, img.shape, "shade", round(float((img[..., 2] > 127).mean()), 2))


def beside():
    """Things of their own: they are only there in some scenes, or they move. Built where they stand, or round their own middle."""
    out = {}
    m = Mesh()                                                                   # the pitch, when people talk there
    h = Place(m, 0, 0, 0)
    bricks(m, 1.75, -4.55, .3, 22, 4)
    h = Place(m, 4.55, -4.75, -.4)                                                # the bag with the bats
    h.tube((-.55, .15, 0), (.50, .15, 0), (.15, .165), np.array([.12, .22, .34]), 12, mat=CLOTH)
    h.tube((-.36, .15, 0), (-.30, .15, 0), .168, OCHRE, 12, cast=False, mat=CLOTH)
    h.tube((.22, .15, 0), (.28, .15, 0), .172, OCHRE, 12, cast=False, mat=CLOTH)
    for a, c in ((-.03, np.array([.76, .19, .17])), (.05, np.array([.24, .21, .34]))):
        h.tube((.48, .17 + a, a), (.80, .19 + a, a * 1.6), .017, c, 8, mat=CLOTH)
    h = Place(m, 3.95, -4.30, 0)
    h.tube((0, 0, 0), (0, .22, 0), .036, SKYBLUE * .8, 10, mat=METAL)
    h.tube((0, .22, 0), (0, .26, 0), (.030, .016), WHITE, 8, mat=METAL)
    shoes(Place(m, 2.55, -4.35, .5), 0, 0, WHITE * .95)
    h = Place(m, 2.90, -4.15, .2)
    h.box((-.09, 0, -.06), (.09, .07, .06), CREAM * .8, mat=CLOTH)
    for i in range(3):
        h.tube((-.05 + i * .045, .07, -.03), (-.05 + i * .045, .085, .035), .010, [WHITE, ROSE, SKYBLUE][i], 6, cast=False)
    cycle(m, 5.9, -3.6, .5, np.array([.16, .34, .42]))
    cycle(m, .55, -3.3, -.35, BRICK)
    out["set_pitch"] = m
    m = Mesh(); trunk(Place(m, 0, 0, 0), 0, 0, 0); out["trunk"] = m
    m = Mesh(); h = Place(m, 0, 0, 0); trunk(h, 0, 0, 0, True)                      # open: the lid leans back, letters lie in it
    T = np.array([.17, .27, .30])
    h.quad([(-.51, .37, -.29), (.51, .37, -.29), (.51, .90, -.46), (-.51, .90, -.46)], T * .8, two=True, mat=METAL)
    h.quad([(-.51, .37, -.31), (.51, .37, -.31), (.51, .90, -.48), (-.51, .90, -.48)][::-1], T * 1.1, two=True, mat=METAL)
    h.box((-.46, .30, -.24), (.46, .37, .24), DARK * .5, mat=WOODEN)
    r = np.random.default_rng(3)
    for i in range(12):
        a, b, t = -.30 + (i % 4) * .17 + r.uniform(-.03, .03), -.10 + (i // 4) * .11, r.uniform(-.35, .35)
        c, s_ = np.cos(t), np.sin(t)
        q = [(a + u * c - v * s_, .372 + i * .0022, b + u * s_ + v * c) for u, v in ((-.085, .055), (.085, .055), (.085, -.055), (-.085, -.055))]
        h.quad(q, CREAM * r.uniform(.9, 1.05), cast=False, mat=CLOTH)
    out["trunk_open"] = m
    m = Mesh(); rickshaw(m, 0, 0, 0); out["rickshaw"] = m
    m = Mesh(); cat(m); out["cat"] = m
    m = Mesh()                                                                   # a kite as children cut it
    for q, col in (([(0, .42, 0), (-.34, 0, 0), (0, -.42, 0)], np.array([.86, .22, .18])), ([(0, .42, 0), (0, -.42, 0), (.34, 0, 0)], OCHRE * 1.15)):
        m.poly(np.array(q, float), col, sway=[.02, .05, .02], two=True, mat=CLOTH)
    for i in range(8):
        a = np.array([.02 * np.sin(i), -.42 - i * .16, 0]); b = a + [.02 * np.sin(i + 1.) - .02 * np.sin(i), -.16, 0]
        m.poly([a - [.012, 0, 0], a + [.012, 0, 0], b + [.012, 0, 0], b - [.012, 0, 0]], WHITE, sway=[.05 + .05 * i] * 2 + [.10 + .05 * i] * 2, two=True, mat=CLOTH)
        if i % 2:
            m.poly([a - [.07, .03, 0], a, a - [.07, -.03, 0]], SKYBLUE, sway=[.05 + .05 * i] * 3, two=True, mat=CLOTH)
            m.poly([a + [.07, .03, 0], a, a + [.07, -.03, 0]], SKYBLUE, sway=[.05 + .05 * i] * 3, two=True, mat=CLOTH)
    out["kite"] = m
    return out


def cat(m):
    """A street cat that sits and looks. The tail sways."""
    h, c = Place(m, 0, 0, 0), np.array([.24, .20, .20])
    prof = [(0, .085), (.06, .105), (.14, .095), (.22, .066), (.27, .050)]
    for (y0, r0), (y1, r1) in zip(prof[:-1], prof[1:]):
        h.tube((0, y0, -.02 + y0 * .22), (0, y1, -.02 + y1 * .22), (r0, r1), c, 12, mat=CLOTH)
    prof = [(.255, .030), (.285, .056), (.325, .060), (.360, .038), (.372, .012)]
    for (y0, r0), (y1, r1) in zip(prof[:-1], prof[1:]):
        h.tube((0, y0, .065), (0, y1, .065), (r0, r1), c * 1.05, 12, mat=CLOTH)
    for s_ in (-1, 1):
        h.quad([(s_ * .012, .355, .06), (s_ * .050, .345, .06), (s_ * .040, .405, .06)], c, two=True, cast=False, mat=CLOTH)
        h.tube((s_ * .035, 0, .085), (s_ * .030, .16, .055), (.020, .022), c * 1.05, 7, mat=CLOTH)
        h.quad([(s_ * .022 - .009, .325, .124), (s_ * .022 + .009, .325, .124), (s_ * .022 + .006, .338, .122), (s_ * .022 - .006, .338, .122)], np.array([.85, .80, .25]), cast=False, lit=True)
    pts = [np.array(q) for q in ((0, .03, -.09), (.10, .025, -.15), (.19, .03, -.12), (.25, .06, -.06), (.27, .11, -.03))]
    for i, (a, b) in enumerate(zip(pts[:-1], pts[1:])):
        h.tube(a, b, .016 - .002 * i, c * .9, 7, cast=False, mat=CLOTH, sway=None)


def save_beside(all_):
    for name, m in all_.items():
        save(m, name, Light(m))


if __name__ == "__main__":
    import sys
    if "beside" in sys.argv:
        save_beside(beside())
        raise SystemExit
    m, s = build()
    save_beside(beside())
    light = Light(m, s)
    save(m, "street", light, 8, True)
    save(s, "street_sway", light)
    ground(light, "ground_far", -48, 48, -48, 48, 2048, 2048, False)
    ground(light, "ground_near", -4, 4, -20, 8, 768, 2688, True)
