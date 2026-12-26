"""The goat of the street, called Minister. python3 look/make/animals.py, then godot --headless --path . -s look/make/animals.gd
Body, head, upper leg and lower leg are parts of their own, so it can walk, look round and shake its ears."""
import pathlib
import struct

import numpy as np

import solid as F

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
rgb = lambda h: np.array([int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)])
COAT, SPOT, DARK, PINK, HORN, HOOF, BAND = map(rgb, ("#CFC5B4", "#4B3529", "#2E211B", "#B48A7C", "#6B5F50", "#2C2420", "#8E2A22"))
NECK = np.array([0, .66, .30])                                                   # here the head turns


def noise(p, k, seed=0):
    r = np.random.default_rng(seed)
    s = 0
    for i in range(6):
        d = r.normal(size=3); d /= np.linalg.norm(d)
        s = s + np.sin(p @ d * k * r.uniform(.7, 1.6) + r.uniform(0, 6))
    return s / 6


def body(p):
    q = F.mir(p)
    d = F.cone(p, (0, .545, -.24), (0, .545, .17), .118, .112, (1, 1.18, 1))
    d = F.su(d, F.ell(p, (0, .500, -.05), (.142, .150, .215)), .07)                                  # the belly of one who eats homework
    d = F.su(d, F.ell(q, (.062, .610, -.285), (.052, .060, .080)), .05)                              # hips
    d = F.su(d, F.ell(q, (.072, .530, .165), (.055, .115, .080)), .05)                               # shoulders
    d = F.su(d, F.ell(q, (.075, .490, -.270), (.056, .125, .090)), .05)                              # thighs
    d = F.su(d, F.ell(p, (0, .455, .235), (.062, .080, .060)), .05)                                  # the breast
    d = F.su(d, F.cone(p, (0, .575, .200), NECK + [0, .015, .012], .094, .058, (.86, 1, 1)), .07)
    d = F.su(d, F.cone(p, (0, .625, -.345), (0, .690, -.400), .024, .015), .025)                     # a short tail that stands up
    return F.su(d, F.cone(p, (0, .690, -.400), (0, .715, -.440), .017, .006), .015)


def body_paint(p, n):
    k = noise(p, 9, 3) + .9 * np.clip((p[:, 2] - .02) * 5, -1, 1) * np.clip((p[:, 1] - .42) * 6, 0, 1)
    k = np.clip((k - .16) / .10, 0, 1)[:, None]
    c = COAT * (1 - k) + SPOT * k
    c = c * (.94 + .10 * noise(p, 40, 5))[:, None]
    low = np.clip((.50 - p[:, 1]) * 5 + .25 * noise(p, 18, 8), 0, 1)[:, None]
    c = c * (1 - low * [.22, .30, .42])                                                       # dust and shade below
    line = np.exp(-(p[:, 0] / .020) ** 2) * (n[:, 1] > .5)                       # a dark line along the back
    c = c * (1 - .50 * line[:, None])
    return c


def head(p):
    """Its nought is NECK."""
    q = F.mir(p)
    d = F.cone(p, (0, -.060, -.050), (0, .095, .050), .074, .052, (.84, 1, 1))                       # upper neck
    d = F.su(d, F.ell(p, (0, .140, .082), (.050, .055, .066)), .035)                                  # skull
    d = F.su(d, F.cone(p, (0, .132, .105), (0, .064, .212), .043, .026, (.86, 1, 1)), .025)          # long face
    d = F.su(d, F.ell(p, (0, .058, .214), (.026, .022, .024)), .014)                                 # nose
    d = F.su(d, F.cone(p, (0, .080, .075), (0, .034, .185), .032, .018, (.8, 1, 1)), .018)           # jaw
    d = F.su(d, F.ell(q, (.037, .146, .118), (.014, .014, .018)), .012)                              # brow over the eye
    # Ears hang down at the side, wide like leaves.
    d = F.su(d, F.cone(q, (.045, .165, .062), (.085, .145, .052), .014, .021, (1, 1, .55)), .012)
    d = F.su(d, F.cone(q, (.085, .145, .052), (.112, .058, .060), .022, .012, (.55, 1, 1)), .012)
    # Horns, back in one curve.
    a = [(.020, .180, .070), (.026, .226, .050), (.034, .256, .014), (.043, .264, -.030)]
    for i in range(3):
        d = F.su(d, F.cone(q, a[i], a[i + 1], .0135 - .0035 * i, .0100 - .0035 * i), .003)
    # A beard.
    d = F.su(d, F.cone(p, (0, .032, .150), (0, -.040, .148), .014, .004, (.7, 1, 1)), .010)
    return d


def head_paint(p, n):
    side = np.abs(p[:, 0])
    k = np.clip((noise(p, 14, 9) * .5 + (p[:, 1] - .03) * 9 + .1) / .15, 0, 1)
    k *= np.clip((side - .010) / .012, .0, 1) * (p[:, 1] < .2) + (p[:, 1] >= .2)  # a pale stripe down the face
    k = k[:, None]
    c = COAT * (1 - k) + SPOT * k
    c = c * (.94 + .10 * noise(p, 60, 5))[:, None]
    nose = np.clip((p[:, 2] - .222) / .008, 0, 1)[:, None]
    c = c * (1 - nose) + PINK * .72 * nose
    hole = (np.linalg.norm((p - np.stack([np.sign(p[:, 0]) * .012, p[:, 0] * 0 + .062, p[:, 0] * 0 + .234], 1)) / (.006, .006, .010), axis=1) < 1)[:, None]
    c = np.where(hole, DARK * .5, c)
    mouth = (np.abs(p[:, 1] - .047 - (p[:, 2] - .23) * .25) < .0032) & (p[:, 2] > .175)
    c = np.where(mouth[:, None], DARK, c)
    horn = ((p[:, 1] > .190) & (side < .06))[:, None]
    ring = .80 + .20 * np.sin(np.linalg.norm(p - (0, .18, .07), axis=1) * 520)
    c = np.where(horn, HORN * ring[:, None], c)
    ear = ((side > .062) & (p[:, 1] < .19))[:, None]
    c = np.where(ear, (SPOT * .8 * (n[:, 2:3] < .2) + (PINK * .8) * (n[:, 2:3] >= .2)), c)
    beard = ((p[:, 1] < .022) & (p[:, 2] > .10))[:, None]
    c = np.where(beard, COAT * 1.05, c)
    # Below, the neck goes over into the body: the same patches on both parts.
    k = np.clip((.065 - p[:, 1] - (p[:, 2] - .04) * .4) / .05, 0, 1)[:, None] * (p[:, 2] < .115)[:, None]
    return c * (1 - k) + body_paint(p + NECK, n) * k


def upper(p):
    """From the shoulder to the knee, nought at the top."""
    return F.su(F.ell(p, (0, .01, 0), (.040, .070, .052)), F.cone(p, (0, 0, 0), (0, -.205, .008), .040, .021), .03)


def lower(p):
    """Nought at the knee: shin, fetlock and the split hoof."""
    d = F.su(F.ell(p, (0, 0, .003), (.021, .026, .023)), F.cone(p, (0, 0, 0), (0, -.165, -.006), .0175, .0135), .012)
    d = F.su(d, F.ell(p, (0, -.172, -.004), (.017, .018, .020)), .010)
    q = F.mir(p)
    return F.su(d, F.cone(q, (.007, -.180, .002), (.010, -.222, .016), .0125, .0165, (.8, 1, 1.15)), .005)


def leg_paint(p, n):
    c = COAT * (.93 + .10 * noise(p, 50, 2))[:, None] * (1 - .12 * np.clip(-p[:, 1:2] * 4, 0, 1))
    return c


def shin_paint(p, n):
    c = COAT * .86 * (.93 + .10 * noise(p, 50, 4))[:, None]
    k = np.clip((-p[:, 1] - .120) / .03, 0, 1)[:, None]                          # dark socks
    c = c * (1 - k * .55) + SPOT * k * .45
    return np.where((p[:, 1] < -.192)[:, None], HOOF, c)


def eyes():
    """Amber, with the pupil lying down."""
    v, n, t, c = [], [], [], []
    for s in (-1, 1):
        mid = np.array([.0415 * s, .132, .118])
        out = np.array([.90 * s, .18, .40]); out /= np.linalg.norm(out)
        x = np.cross([0, 1, 0], out); x /= np.linalg.norm(x); y = np.cross(out, x)
        o = len(v)
        for i in range(17):
            for j in range(48):
                a, b = np.pi / 2 * i / 16, 2 * np.pi * j / 48
                u = out * np.cos(a) + (x * np.cos(b) + y * np.sin(b)) * np.sin(a)
                v.append(mid + u * .0115); n.append(u)
                pu, pv = np.sin(a) * np.cos(b), np.sin(a) * np.sin(b)
                c.append(DARK * .3 if (pv / .16) ** 2 + (pu / .60) ** 2 < 1 or np.sin(a) > .78 else rgb("#8F6526"))
        for i in range(16):
            for j in range(48):
                a, b, d, e = o + i * 48 + j, o + i * 48 + (j + 1) % 48, o + (i + 1) * 48 + (j + 1) % 48, o + (i + 1) * 48 + j
                t += [(a, b, d), (a, d, e)]
    return np.array(v), np.array(n), np.array(t), np.array(c)


def collar():
    """An old rope round the neck, with a small bell."""
    mid, up = np.array([0, .628, .262]), np.array([0, .74, .67])
    x, y = np.array([1., 0, 0]), np.cross(up, [1., 0, 0])
    v, n, t, c = [], [], [], []
    N, M = 40, 8
    for i in range(N):
        a = 2 * np.pi * i / N
        out = x * np.cos(a) + y * np.sin(a)
        lo, hi = 0.03, .16
        for _ in range(24):                                                      # as far out as the neck is wide there
            r = (lo + hi) / 2
            lo, hi = (r, hi) if body((mid + out * r)[None])[0] < 0 else (lo, r)
        for j in range(M):
            b = 2 * np.pi * j / M
            u = out * np.cos(b) + up * np.sin(b)
            v.append(mid + out * (r + .004) + u * .0075); n.append(u)
            c.append(BAND * (.75 + .35 * np.sin(b * 2 + i * 1.9)))
    for i in range(N):
        for j in range(M):
            a, b, d, e = i * M + j, (i + 1) % N * M + j, (i + 1) % N * M + (j + 1) % M, i * M + (j + 1) % M
            t += [(a, b, d), (a, d, e)]
    return np.array(v), np.array(n), np.array(t), np.array(c)


def write(name, parts):
    v, n, c, t, k = [], [], [], [], 0
    for a, b, d, e in parts:
        v.append(a); n.append(b); t.append(np.asarray(d) + k); c.append(np.c_[np.clip(e, 0, 1), np.ones(len(e))]); k += len(a)
    v, n, c, t = map(np.concatenate, (v, n, c, t))
    # The engine wants the front the other way round.
    face = np.cross(v[t[:, 1]] - v[t[:, 0]], v[t[:, 2]] - v[t[:, 0]])
    bad = (face * n[t].mean(1)).sum(1) > 0
    t[bad] = t[bad][:, ::-1]
    with open(OUT / f"{name}.ani", "wb") as f:
        f.write(struct.pack("<II", len(v), len(t)))
        for a in (v, n, c):
            f.write(a.astype("<f4").tobytes())
        f.write(t.astype("<i4").tobytes())
    print(name, len(v), "points", len(t), "triangles")


def part(f, lo, hi, cell, count, paint):
    v, n, t = F.mesh_of(f, lo, hi, cell, count)
    return v, n, t, paint(v, n)


if __name__ == "__main__":
    write("goat", [part(body, (-.2, .30, -.48), (.2, .80, .42), .008, 6000, body_paint), collar()])
    e = eyes()
    write("goat_head", [part(head, (-.14, -.16, -.16), (.14, .30, .27), .0045, 6500, head_paint), (e[0], e[1], e[2], e[3])])
    write("goat_leg", [part(upper, (-.06, -.25, -.08), (.06, .10, .08), .006, 500, leg_paint)])
    write("goat_shin", [part(lower, (-.04, -.26, -.05), (.04, .04, .06), .004, 900, shin_paint)])
