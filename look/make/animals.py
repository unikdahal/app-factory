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


def eyes(at=(.0415, .132, .118), way=(.90, .18, .40), r=.0115, col="#8F6526", lying=True):
    """Amber, with the pupil lying down. A dog has a round one."""
    v, n, t, c = [], [], [], []
    for s in (-1, 1):
        mid = np.array([at[0] * s, at[1], at[2]])
        out = np.array([way[0] * s, way[1], way[2]]); out /= np.linalg.norm(out)
        x = np.cross([0, 1, 0], out); x /= np.linalg.norm(x); y = np.cross(out, x)
        o = len(v)
        for i in range(17):
            for j in range(48):
                a, b = np.pi / 2 * i / 16, 2 * np.pi * j / 48
                u = out * np.cos(a) + (x * np.cos(b) + y * np.sin(b)) * np.sin(a)
                v.append(mid + u * r); n.append(u)
                pu, pv = np.sin(a) * np.cos(b), np.sin(a) * np.sin(b)
                c.append(DARK * .3 if (pv / .16) ** 2 + (pu / .60) ** 2 < 1 and lying or np.sin(a) < .5 and not lying or np.sin(a) > (.78 if lying else .84) else rgb(col))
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


TAN, PALE, SMOKE = map(rgb, ("#9A6B40", "#CDB797", "#4A3A2E"))


def dog(p):
    """It lies in the shade with its head up: a lean street dog with standing ears."""
    q = F.mir(p)
    d = F.cone(p, (0, .150, -.235), (0, .185, .130), .100, .112, (.92, 1, 1))
    d = F.su(d, F.ell(p, (0, .165, .150), (.092, .112, .115)), .05)                                  # chest
    d = F.su(d, F.ell(q, (.088, .118, -.235), (.058, .112, .135)), .045)                             # folded thigh
    d = F.su(d, F.ell(q, (.078, .160, .150), (.040, .090, .068)), .035)                              # shoulder blade
    d = F.su(d, F.cone(p, (0, .235, .175), (0, .392, .275), .078, .053, (.88, 1, 1)), .06)           # neck
    d = F.su(d, F.ell(p, (0, .430, .300), (.057, .054, .068)), .03)                                  # skull
    d = F.su(d, F.cone(p, (0, .418, .345), (0, .392, .455), .034, .021, (.92, 1, 1)), .025)          # muzzle
    d = F.su(d, F.cone(p, (0, .398, .330), (0, .374, .430), .026, .014), .014)                       # jaw
    d = F.su(d, F.ell(p, (0, .402, .472), (.013, .011, .011)), .006)                                 # nose
    d = F.su(d, F.cone(q, (.080, .112, .165), (.088, .038, .080), .036, .028), .03)                  # upper arm, elbow
    d = F.su(d, F.cone(q, (.088, .034, .085), (.074, .026, .345), .027, .019), .018)                 # forearm on the ground
    d = F.su(d, F.ell(q, (.074, .022, .372), (.024, .019, .036)), .010)                              # paw
    d = F.su(d, F.cone(q, (.128, .070, -.165), (.142, .030, -.285), .038, .021), .03)
    d = F.su(d, F.cone(q, (.142, .024, -.285), (.150, .020, -.075), .019, .017), .012)               # hind foot
    d = F.su(d, F.ell(q, (.150, .018, -.060), (.022, .017, .034)), .010)
    d = F.su(d, F.cone(p, (0, .135, -.325), (.115, .042, -.415), .026, .023), .025)
    d = F.su(d, F.cone(p, (.115, .042, -.415), (.250, .030, -.330), .025, .021), .02)
    d = F.su(d, F.cone(p, (.250, .030, -.330), (.285, .026, -.225), .020, .008), .02)
    ear = F.cone(q, (.034, .462, .292), (.052, .545, .288), .026, .006, (1, 1, .42))
    ear = F.cut(ear, -F.cone(q, (.036, .470, .306), (.052, .535, .300), .016, .003, (1, 1, .5)), .004)
    return F.su(d, ear, .012)


def dog_paint(p, n):
    side = np.abs(p[:, 0])
    c = TAN * (.92 + .13 * noise(p, 16, 4) + .05 * noise(p, 60, 5))[:, None]
    back = np.clip((n[:, 1] - .35) * 1.6, 0, 1)[:, None] * (p[:, 2] < .30)[:, None]
    c = c * (1 - .45 * back) + SMOKE * .45 * back
    k = np.clip((.075 - p[:, 1]) * 22, 0, 1)                                      # pale legs, chest, belly, cheeks
    k = np.maximum(k, np.clip((n[:, 2] - .25) * 2.5, 0, 1) * (p[:, 1] < .34) * (p[:, 2] > .15) * (side < .075))
    k = np.maximum(k, np.clip((.402 - p[:, 1]) * 40, 0, 1) * (p[:, 2] > .33))
    c = c * (1 - .8 * k[:, None]) + PALE * .8 * k[:, None]
    dark = np.clip((p[:, 2] - .385) * 14, 0, 1)[:, None] * .75
    c = c * (1 - dark) + SMOKE * .8 * dark
    c = np.where((np.linalg.norm((p - (0, .403, .474)) / (.017, .014, .014), axis=1) < 1.05)[:, None], DARK * .45, c)
    mouth = (np.abs(p[:, 1] - .3865 + (p[:, 2] - .40) * .22) < .0026) & (p[:, 2] > .375)
    c = np.where(mouth[:, None], DARK * .6, c)
    inside = (p[:, 1] > .475) & (n[:, 2] > .55)
    c = np.where(inside[:, None], PINK * .62, c)
    rim = np.linalg.norm((np.stack([side, p[:, 1], p[:, 2]], 1) - (.036, .441, .352)), axis=1) < .0155
    return np.where(rim[:, None], DARK * .8, c)


GREY, MUD = rgb("#BDB4A8"), rgb("#6B6158")


def cow(p):
    q = F.mir(p)
    d = F.cone(p, (0, 1.00, -.62), (0, 1.0, .46), .29, .27, (.94, 1.12, 1))
    d = F.su(d, F.ell(p, (0, .88, -.05), (.28, .25, .42)), .10)
    d = F.su(d, F.ell(q, (.15, 1.17, -.70), (.10, .11, .13)), .07)                                   # hip bones
    d = F.su(d, F.ell(q, (.15, .95, -.66), (.12, .26, .17)), .08)
    d = F.su(d, F.ell(q, (.16, .95, .40), (.10, .26, .15)), .08)
    d = F.su(d, F.ell(p, (0, 1.32, .24), (.095, .15, .16)), .09)                                     # hump
    d = F.su(d, F.cone(p, (0, 1.10, .50), (0, 1.36, .94), .165, .110, (.8, 1, 1)), .12)
    d = F.su(d, F.cone(p, (0, .92, .60), (0, 1.12, .88), .045, .045, (.6, 1.6, 1)), .10)             # loose skin
    d = F.su(d, F.ell(p, (0, 1.43, 1.00), (.095, .10, .12)), .05)
    d = F.su(d, F.cone(p, (0, 1.40, 1.04), (0, 1.17, 1.27), .080, .058, (.95, 1, 1)), .05)
    d = F.su(d, F.ell(p, (0, 1.135, 1.29), (.066, .050, .050)), .03)
    d = F.su(d, F.cone(q, (.08, 1.44, .98), (.255, 1.385, .95), .026, .046, (1, 1, .45)), .02)
    d = F.su(d, F.cone(q, (.065, 1.51, .985), (.130, 1.60, .985), .024, .018), .012)                 # horns
    d = F.su(d, F.cone(q, (.130, 1.60, .985), (.120, 1.70, 1.02), .018, .006), .008)
    for zz, k in ((.40, .05), (-.62, -.09)):
        d = F.su(d, F.cone(q, (.16, .80, zz), (.155, .45, zz + k), .095, .052), .07)
        d = F.su(d, F.ell(q, (.155, .44, zz + k), (.055, .065, .058)), .02)
        d = F.su(d, F.cone(q, (.155, .42, zz + k), (.15, .13, zz + .01), .043, .034), .02)
        d = F.su(d, F.cone(q, (.15, .12, zz + .01), (.15, .03, zz + .04), .043, .056, (1, 1, 1.15)), .015)
    d = F.su(d, F.cone(p, (0, 1.12, -.88), (0, .60, -.97), .026, .018), .03)
    return F.su(d, F.cone(p, (0, .60, -.97), (0, .42, -.97), .030, .022), .02)


def cow_paint(p, n):
    k = np.clip((noise(p, 3.2, 2) + .8 * np.clip((p[:, 2] - .1) * 1.4, 0, .5) - .10) / .30, 0, 1)[:, None] * .75
    c = GREY * (1 - k) + MUD * k
    c = c * (.95 + .08 * noise(p, 22, 6))[:, None] * (.74 + .26 * np.clip(p[:, 1:2], 0, 1))
    m = np.clip((p[:, 2] - 1.20) / .05, 0, 1)[:, None] * (p[:, 1] < 1.3)[:, None]
    c = c * (1 - m) + rgb("#3A3230") * m
    c = np.where((p[:, 1] < .075)[:, None], HOOF, c)
    c = np.where(((p[:, 1] > 1.53) & (p[:, 2] > .9))[:, None], HORN * .8, c)
    c = np.where(((p[:, 1] < .60) & (p[:, 2] < -.92))[:, None], DARK, c)
    hole = np.linalg.norm((np.stack([np.abs(p[:, 0]), p[:, 1], p[:, 2]], 1) - (.030, 1.150, 1.335)) / (.013, .010, .02), axis=1) < 1
    return np.where(hole[:, None], DARK * .3, c)


def part(f, lo, hi, cell, count, paint):
    v, n, t = F.mesh_of(f, lo, hi, cell, count)
    return v, n, t, paint(v, n)


if __name__ == "__main__":
    write("goat", [part(body, (-.2, .30, -.48), (.2, .80, .42), .008, 6000, body_paint), collar()])
    e = eyes()
    write("goat_head", [part(head, (-.14, -.16, -.16), (.14, .30, .27), .0045, 6500, head_paint), (e[0], e[1], e[2], e[3])])
    write("goat_leg", [part(upper, (-.06, -.25, -.08), (.06, .10, .08), .006, 500, leg_paint)])
    write("goat_shin", [part(lower, (-.04, -.26, -.05), (.04, .04, .06), .004, 900, shin_paint)])
    a = part(dog, (-.24, -.01, -.48), (.34, .58, .50), .0062, 5200, dog_paint)
    write("dog", [a, eyes((.0335, .4405, .347), (.62, .18, .78), .0092, "#5A3516", False)])
    a = part(cow, (-.42, -.03, -1.05), (.42, 1.75, 1.40), .017, 3600, cow_paint)
    write("cow", [a, eyes((.083, 1.405, 1.085), (.93, .10, .36), .017, "#2A1A10", False)])
