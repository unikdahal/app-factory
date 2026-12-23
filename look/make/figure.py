"""Builds the people from smooth body parts on one skeleton. python3 look/make/figure.py
Each part is a soft shape (a distance field), cut into triangles, made lighter, and tied to the bones.
Output: look/baked/<name>.fig, which look/make/bake.gd turns into engine files."""
import pathlib
import struct
import sys

import fast_simplification
import numpy as np
from skimage.measure import marching_cubes

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"

# The skeleton at rest: metres, y up, the figure looks along +z, its left side is +x.
BONES = ["pelvis", "spine", "chest", "neck", "head", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r",
         "leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r"]
PARENT = [-1, 0, 1, 2, 3, 2, 5, 6, 2, 8, 9, 0, 11, 12, 0, 14, 15]
A = np.array([np.sin(np.radians(42)), -np.cos(np.radians(42)), 0.0])
SH = np.array([0.170, 1.385, -0.004])
UP, LOW_ARM = .27, .52
J = {"pelvis": (0, .93, 0), "spine": (0, 1.06, 0), "chest": (0, 1.20, 0), "neck": (0, 1.435, -.010), "head": (0, 1.505, 0),
     "arm_l": SH, "fore_l": SH + A * UP, "hand_l": SH + A * LOW_ARM,
     "leg_l": (.088, .90, 0), "shin_l": (.094, .49, .006), "foot_l": (.098, .075, -.015)}
J = {k: np.array(v, float) for k, v in J.items()}
for k in ["arm", "fore", "hand", "leg", "shin", "foot"]:
    J[k + "_r"] = J[k + "_l"] * np.array([-1, 1, 1])
IDX = {n: i for i, n in enumerate(BONES)}

# Colour places. The material gives each one its colour, so one body can wear many clothes.
SKIN, SHIRT, PANTS, SHOE, HAIR, TRIM, SOLE, GEAR = range(8)


def ell(p, c, r):
    q = (p - np.array(c)) / np.array(r)
    k = np.linalg.norm(q, axis=-1)
    g = np.linalg.norm(q / np.array(r), axis=-1) + 1e-9
    return k * (k - 1.0) / g


def cone(p, a, b, ra, rb, flat=(1, 1, 1)):
    """A round stick from a to b that gets thinner."""
    a, b = np.array(a, float), np.array(b, float)
    f = np.array(flat, float)
    d = b - a
    h = np.clip(((p - a) @ d) / (d @ d), 0, 1)
    v = (p - a - h[..., None] * d) / f
    return np.linalg.norm(v, axis=-1) - (ra + (rb - ra) * h)


def box(p, c, h, r):
    q = np.abs(p - np.array(c)) - (np.array(h) - r)
    return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r


def su(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def cut(a, b, k=0.004):
    """a without the part where b is above zero."""
    return -su(-a, -b, k)


def plane(p, c, n):
    n = np.array(n, float)
    return (p - np.array(c)) @ (n / np.linalg.norm(n))


def smooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def mir(p):
    q = p.copy()
    q[..., 0] = np.abs(q[..., 0])
    return q


def wob(p, f, seed):
    """Cheap folds: waves that bend each other. About -1 to 1."""
    a = p[..., 0] * f + 1.7 * np.sin(p[..., 1] * f * .55 + seed) + seed
    b = p[..., 1] * f * .8 + 1.3 * np.sin(p[..., 2] * f * .9 + seed * 2)
    return .6 * np.sin(a + 1.1 * np.sin(b)) + .4 * np.sin(b * 1.6 + 1.3 * np.sin(a * .7))


P_IN = np.array([-np.cos(np.radians(42)), -np.sin(np.radians(42)), 0.])     # out of the palm, to the body
Z = np.array([0, 0, 1.])
HC = np.array([0, 1.600, .010])


# ---- the parts, each as a distance field ----

def torso(wide=1.0, long=0.0, belly=0.0):
    """A loose shirt. long: how far a tunic hangs below the hips."""
    def f(p):
        q = mir(p)
        k = np.array([wide, 1, wide])
        d = ell(p, (0, 1.255, -.004), np.array([.152, .165, .098]) * k)
        d = su(d, ell(p, (0, 1.08, .004 + belly * .4), np.array([.132 + belly * .5, .175, .086 + belly]) * k), .07)
        d = su(d, cone(q, (.040, 1.415, -.012), SH + np.array([-.012, -.004, 0]), .046, .051), .045)
        d = su(d, ell(p, (0, 1.290, .050), (.115 * wide, .075, .048)), .06)                     # chest
        d = su(d, ell(q, (.080, 1.300, -.082), (.062, .080, .026)), .05)                     # shoulder blades
        end = .835 - long
        hem = cone(p, (0, 1.08, .002), (0, end, .004), .136 * wide + belly * .4, (.166 + .10 * long + belly * .4) * wide, (1, 1, .80 + .14 * min(long * 3, 1)))
        d = su(d, hem, .05)
        d = su(d, ell(p, (0, .90, -.034), (.150 * wide, .110, .094)), .05)                        # room behind
        d += .0040 * wob(p, 24, 1) * smooth(1.30, 1.0, p[..., 1]) + .0030 * wob(p, 46, 3) * smooth(1.42, 1.15, p[..., 1])
        # Cloth pulls from the arm to the waist.
        pull = plane(q, (.10, 1.24, 0), (.80, -.60, 0))
        d += .0045 * np.sin(pull * 95) * np.exp(-(pull / .055) ** 2) * smooth(.05, .12, q[..., 0])
        sleeve = cone(q, SH + np.array([-.02, .000, 0]), SH + A * .185, .053, .060) + .0028 * wob(p, 50, 5)
        sleeve = cut(sleeve, plane(q, SH + A * .165, A))
        d = su(d, sleeve, .030)
        d = cut(d, -plane(p, (0, end - .02, 0), (0, 1, .04)))
        return cut(d, -(np.linalg.norm((p - np.array([0, 1.500, .004])) * np.array([1, .80, 1]), axis=-1) - .0585), .003)
    return f


def collar(p):
    q = p - np.array([0, 1.4400, -.002])
    y = q[..., 1] + q[..., 2] * .34 + 1.6 * q[..., 0] ** 2
    r = np.hypot(q[..., 0], q[..., 2])
    return np.hypot((r - .0570) * .9, y * .62) - .0078


def arms(strong=1.0):
    def f(p):
        q = mir(p)
        a, b, c = SH, J["fore_l"], J["hand_l"]
        d = cone(q, a, b, .044 * strong, .036)
        d = su(d, ell_along(q, a + A * .14 + P_IN * -.004 + Z * .010, .085, .041 * strong), .03)          # upper arm
        d = su(d, cone(q, b, c, .036, .0245), .02)
        d = su(d, ell_along(q, b + A * .075 + Z * .003, .078, .0415 * strong), .03)                        # lower arm
        return cut(d, -plane(q, SH + A * .10, A))
    return f


def ell_along(p, c, l, r):
    """A muscle: long along the arm, round across it."""
    v = p - c
    s = v @ A
    w = np.linalg.norm(v - s[..., None] * A, axis=-1)
    k = np.sqrt((s / l) ** 2 + (w / r) ** 2)
    return (k - 1) * min(l, r)


def hands(p):
    q = mir(p)
    c = J["hand_l"]
    d = cone(q, c - A * .01, c + A * .030, .025, .031, (1, 1, 1.15))
    palm = cone(q, c + A * .045 - Z * .020, c + A * .045 + Z * .020, .026, .026)
    palm = su(palm, cone(q, c + A * .080 - Z * .027, c + A * .080 + Z * .027, .0165, .0175), .02)
    d = su(d, palm, .022)
    for i, (z, l) in enumerate([(-.034, .82), (-.012, .97), (.011, 1.0), (.034, .93)]):
        o = c + A * .088 + Z * z
        k1 = o + (A * .034 + P_IN * .012) * l
        k2 = k1 + (A * .008 + P_IN * .027) * l
        k3 = k2 + (-A * .019 + P_IN * .010) * l
        d = su(d, cone(q, o, k1, .0112, .0102), .006)
        d = np.minimum(d, su(cone(q, k1, k2, .0100, .0092), cone(q, k2, k3, .0092, .0080), .003))
    t0, t1 = c + A * .022 + Z * .026, c + A * .056 + Z * .048 + P_IN * .016
    t2 = t1 + A * .020 + P_IN * .024 - Z * .010
    d = su(d, cone(q, t0, t1, .0165, .0125), .012)
    return su(d, cone(q, t1, t2, .0120, .0095), .003)


def pants(short, wide=1.0):
    def f(p):
        q = mir(p)
        d = ell(p, (0, .930, -.004), np.array([.134, .105, .096]) * wide)
        d = su(d, ell(q, (.054, .885, -.040), (.062, .070, .052)), .04)                       # behind
        end = .53 if short else .088
        k = J["shin_l"]
        t = np.array([.100, end, -.006])
        if short:
            leg = cone(q, (.076, .89, 0), t, .080 * wide, .086 * wide)
        else:
            leg = su(cone(q, (.076, .89, 0), k + [0, 0, .004], .082 * wide, .062 * wide), cone(q, k + [0, 0, .002], t, .060 * wide, .059 * wide), .05)
            leg = su(leg, ell(q, (.096, .36, -.026), (.048, .110, .040)), .03)                  # calf under the cloth
        d = su(d, leg, .03)
        d += .0030 * wob(p, 40, 7) * (.35 + smooth(.62, .44, p[..., 1]))
        for y0, w in [(.505, .030), (.150, .055), (.86, .035)]:                                  # folds at knee, shoe and hip
            d += .0026 * np.sin((p[..., 1] - y0) * 170 + 3 * q[..., 0] * 20) * np.exp(-((p[..., 1] - y0) / w) ** 2)
        d += .014 * smooth(.88, .95, p[..., 1])                                                   # slim under the shirt
        d = cut(d, -plane(p, (0, end + .010, 0), (0, 1, 0)))
        return cut(d, plane(p, (0, .985, 0), (0, 1, 0)))
    return f


def shins(p):
    q = mir(p)
    k, a = J["shin_l"], J["foot_l"]
    d = cone(q, k + np.array([0, .10, 0]), k, .056, .047)
    d = su(d, ell(q, k + np.array([0, .0, .030]), (.034, .040, .026)), .02)                    # knee cap
    d = su(d, cone(q, k + np.array([0, -.03, -.006]), a + np.array([0, .03, 0]), .044, .030), .03)
    return su(d, ell(q, k + np.array([.002, -.13, -.026]), (.044, .105, .040)), .03)            # calf


def shoes(p):
    q = mir(p)
    a = J["foot_l"]
    d = ell(q, (.101, .058, .066), (.041, .040, .112))
    d = su(d, cone(q, a + np.array([0, .042, .004]), a + np.array([0, -.020, -.012]), .037, .041), .03)
    d = su(d, ell(q, (.103, .046, .122), (.043, .032, .060)), .02)
    d = su(d, cone(q, (.100, .098, .050), (.101, .074, .105), .018, .016), .02)                 # tongue and laces
    d += .0022 * np.sin(q[..., 2] * 260) * np.exp(-((q[..., 2] - .078) / .035) ** 2) * smooth(.070, .085, q[..., 1])
    return cut(d, -plane(p, (0, .017, 0), (0, 1, 0)))


def soles(p):
    q = mir(p)
    d = np.minimum(ell(q, (.102, .012, .096), (.047, .030, .098)), ell(q, (.099, .012, -.014), (.045, .030, .058)))
    d = su(d, ell(q, (.101, .012, .042), (.042, .030, .11)), .02)
    d = cut(d, plane(p, (0, .026, 0), (0, 1, 0)))
    return cut(d, -plane(p, (0, .002, 0), (0, 1, 0)))


def head(old=0.0, wide=1.0, young=0.0, soft=0.0, nose=1.0, jaw=1.0):
    """young: rounder and shorter below. soft: finer brow and jaw."""
    def f(p):
        o = HC
        q = mir(p)
        at = lambda x, y, z: o + np.array([x * wide, y + (.014 * young * np.clip((-.02 - y) / .06, 0, 1.2) if y < -.02 else 0), z - (.006 * young if y < -.08 else 0)])
        d = ell(p, at(0, .032, -.014), (.0745 * wide, .086, .094))
        d = su(d, ell(p, at(0, -.028, .018), (.0600 * wide, .082, .070)), .035)
        d = su(d, cone(q, at(.045 * jaw, -.052, .004), at(.011, -.096, .052), .016 * jaw, .0145), .035)      # jaw
        d = su(d, ell(p, at(0, -.094, .058), (.024, .017, .019)), .022)                          # chin
        d = su(d, ell(q, at(.043, -.020, .053), (.021 + .004 * young, .017 + .006 * young, .018)), .028)                        # cheekbone
        d = su(d, cone(q, at(.010, .026, .080), at(.047, .027, .058), .0085 - .0035 * max(young, soft), .0085 - .0035 * max(young, soft)), .016)         # brow
        d = -su(-d, ell(q, at(.031, .004, .094), (.0185, .0115, .0150)), .011)                     # eye socket
        d = su(d, ell(q, at(.031, .004, .0660), (.0140, .0125, .0140)), .003)                      # eye
        d = su(d, cone(q, at(.017, .0085, .0765), at(.045, .0070, .0655), .0036, .0036), .004)      # upper lid
        d = su(d, cone(p, at(0, .020, .078), at(0, -.026, .096 - .005 * young), .0066 * nose, .0098 * nose), .012)               # nose
        d = su(d, ell(p, at(0, -.031, .098 - .006 * young), np.array([.0112, .0098, .0118]) * nose), .008)
        d = su(d, ell(q, at(.0122 * nose, -.0345, .0875 - .004 * young), np.array([.0072, .0070, .0095]) * nose), .006)
        d = su(d, ell(p, at(0, -.066, .070), (.028, .020, .017)), .014)                              # mouth
        d = su(d, cone(q, at(0, -.0600, .0855), at(.021, -.0645, .0735), .0052, .0030), .005)
        d = su(d, cone(q, at(0, -.0715, .0845), at(.017, -.0690, .0745), .0060, .0034), .005)
        d = -su(-d, cone(q, at(0, -.0657, .0935), at(.022, -.0660, .0800), .0016, .0014), .003)
        ear = ell(q, at(.0800, -.006, -.012), (.0105, .0310, .0190))
        ear = -su(-ear, ell(q, at(.0905, -.002, -.004), (.0072, .0190, .0105)), .004)
        d = su(d, ear, .006)
        if old:
            for y, z in ((.052, .084), (.062, .082)):
                d += .0012 * old * np.exp(-(((p[..., 1] - o[1] - y) / .0024) ** 2)) * smooth(.05, .02, q[..., 0])
            d -= .0024 * old * np.exp(-((plane(q, at(.030, -.040, .07), (.80, .60, 0)) / .0030) ** 2)) * smooth(-.075, -.05, p[..., 1] - o[1]) * smooth(-.015, -.03, p[..., 1] - o[1]) * -1
        neck = cone(p, (0, 1.395, -.014), (0, 1.52, -.004), .050 * wide, .0475 * wide)
        neck = su(neck, cone(q, (.012, 1.435, .036), (.052, 1.545, -.006), .010, .011), .014)
        return su(d, neck, .018)
    return f


def scalp(p, grow):
    return ell(p, HC + np.array([0, .032, -.014]), (.0745 + grow, .086 + grow, .094 + grow))


def strands(p, seed, f=150):
    q = p - HC
    a = np.arctan2(q[..., 0], q[..., 2])
    return np.sin(a * 23 + 5 * np.sin(q[..., 1] * 34 + seed) + seed) * .5 + np.sin(a * 41 + 4 * np.sin(q[..., 1] * 60) + 2 * seed) * .5


def hair(kind):
    def f(p):
        q = p - HC
        up = {"short": .066, "curly": .070, "tail": .080, "bun": .080, "thin": .088}.get(kind, .066)
        rag = {"short": .009, "curly": .006}.get(kind, .0015)
        line = up + rag * np.sin(q[..., 0] * 150 + 1) + rag * .7 * np.sin(q[..., 0] * 310) - 7.5 * q[..., 0] ** 2                  # where hair begins above the brow
        front = np.minimum(plane(p, HC + np.array([0, .0, .030]), (0, -.10, 1)), line - q[..., 1])
        side = np.minimum(-.028 - q[..., 1] + .9 * np.clip(q[..., 2], -1, .02) * -1.0, q[..., 2] + .10) - .0
        low = -.060 - q[..., 1]                                                                    # neck line
        burn = np.minimum(plane(p, HC + np.array([0, 0, .012]), (0, .25, 1)), .040 - q[..., 1])     # in front of the ear
        def shape(d, cuts):
            for c in cuts:
                d = cut(d, c, .006)
            return d
        n = strands(p, 1)
        if kind == "short":
            d = scalp(p, .0085) - .0010 * n
            top = ell(p, HC + np.array([.006, .088, .020]), (.068, .046, .080)) - .0030 * n
            top = su(top, ell(p, HC + np.array([.018, .098, .062]), (.050, .028, .036)) - .004 * n, .02)
            d = su(d, top, .022)
            return shape(d, [front, low, burn])
        if kind == "curly":
            c = .0065 * np.sin(q[..., 0] * 190) * np.sin(q[..., 1] * 180 + 1) * np.sin(q[..., 2] * 185)
            d = su(scalp(p, .014), ell(p, HC + np.array([0, .080, .004]), (.080, .052, .092)), .03) - c - .003 * wob(p, 120, 2)
            return shape(d, [front, low, burn])
        if kind == "tail":
            d = scalp(p, .0075) - .0012 * n
            tail = cone(p, HC + np.array([0, .040, -.120]), HC + np.array([.010, -.125, -.150]), .026, .012) - .0030 * n
            band = ell(p, HC + np.array([0, .040, -.108]), (.018, .018, .014))
            return su(shape(d, [front, low, burn]), su(tail, band, .01), .012)
        if kind == "bun":
            part = np.abs(q[..., 0]) * 90
            d = scalp(p, .0085) - .0010 * n + .0035 * np.exp(-part ** 2) * (q[..., 2] > 0)
            return su(shape(d, [front, low, burn]), ell(p, HC + np.array([0, .010, -.118]), (.044, .042, .034)) - .0025 * n, .012)
        if kind == "thin":
            return shape(scalp(p, .0050) - .0010 * n, [front - .018, low, burn])
        if kind == "cap":
            d = scalp(p, .0120)
            d = su(d, ell(p, HC + np.array([0, .060, .000]), (.082, .066, .098)), .02)
            d = cut(d, .036 - q[..., 1] + q[..., 2] * .10, .003)
            peak = np.maximum(np.linalg.norm((p - HC - np.array([0, .040, .080])) * np.array([1.0, 0, .92]), axis=-1) - .078, np.abs(q[..., 1] - .040 + 2.2 * (q[..., 0]) ** 2 + .22 * (q[..., 2] - .08)) - .0062)
            peak = np.maximum(peak, .050 - q[..., 2])
            return su(d, peak, .005)
        return scalp(p, .006)
    return f


def nape(p):
    """Hair below a cap."""
    q = p - HC
    d = scalp(p, .0060) - .0012 * strands(p, 3)
    d = cut(d, plane(p, HC + np.array([0, .0, .010]), (0, .1, 1)), .006)
    d = cut(d, -.055 - q[..., 1], .006)
    return cut(d, q[..., 1] - .050, .004)


def moustache(p):
    q = mir(p)
    o = HC + np.array([0, -.052, .0865])
    d = cone(q, o, o + np.array([.027, -.010, -.019]), .0078, .0042, (1, .8, 1))
    return d - .0010 * np.sin(q[..., 0] * 700)


# ---- how the parts follow the bones ----

def chain(p, names, points, soft):
    """Weights along a chain of bones: each one takes over at its joint."""
    w = np.zeros((len(p), len(BONES)))
    left = np.ones(len(p))
    for i in range(len(names) - 1, 0, -1):
        a, b = points[i - 1], points[i]
        d = (b - a) / np.linalg.norm(b - a)
        s = (p - b) @ d
        k = smooth(-soft, soft, s) * left
        w[:, IDX[names[i]]] = k
        left = left - k
    w[:, IDX[names[0]]] = left
    return w


def sided(p, fn):
    w = np.zeros((len(p), len(BONES)))
    left = p[:, 0] >= 0
    q = np.abs(p * [1, 0, 0]) + p * [0, 1, 1]
    w[left] = fn(q[left], "_l")
    w[~left] = fn(q[~left], "_r")
    return w


def w_trunk(p):
    return chain(p, ["pelvis", "spine", "chest"], [np.array([0, .93, 0]), np.array([0, 1.05, 0]), np.array([0, 1.19, 0])], .07)


def w_torso(p):
    w = w_trunk(p)
    x = np.abs(p[:, 0])
    q = np.stack([x, p[:, 1], p[:, 2]], 1) - SH
    s = q @ A
    off = np.linalg.norm(q - s[:, None] * A, axis=1)                     # only what lies around the arm goes with it
    k = smooth(-.05, .07, s) * smooth(.095, .165, x) * smooth(.150, .085, off)
    for sign, name in [(1, "arm_l"), (-1, "arm_r")]:
        m = np.where(np.sign(p[:, 0]) == sign, k, 0)
        w = w * (1 - m[:, None])
        w[:, IDX[name]] += m
    # The hem of the shirt goes a little with the legs.
    h = smooth(.98, .80, p[:, 1]) * .55 + smooth(.80, .60, p[:, 1]) * .40
    for sign, name in [(1, "leg_l"), (-1, "leg_r")]:
        m = h * smooth(.01, .07, sign * p[:, 0])
        w = w * (1 - m[:, None])
        w[:, IDX[name]] += m
    return w


def w_arm(p):
    return sided(p, lambda q, s: chain(q, ["arm" + s, "fore" + s, "hand" + s], [SH, J["fore_l"], J["hand_l"]], .035))


def w_leg(p):
    def one(q, s):
        w = chain(q, ["leg" + s, "shin" + s, "foot" + s], [J["leg_l"], J["shin_l"], J["foot_l"] + np.array([0, .0, 0])], .05)
        hip = smooth(.82, .95, q[:, 1]) * smooth(.12, .02, q[:, 0] * .55)
        hip = np.maximum(hip, smooth(.91, .975, q[:, 1]))
        w *= (1 - hip)[:, None]
        w[:, 0] += hip
        return w
    return sided(p, one)


def w_foot(p):
    def one(q, s):
        w = np.zeros((len(q), len(BONES)))
        k = smooth(.10, .16, q[:, 1])
        w[:, IDX["foot" + s]] = 1 - k
        w[:, IDX["shin" + s]] = k
        return w
    return sided(p, one)


def w_head(p):
    k = smooth(1.46, 1.54, p[:, 1])
    c = smooth(1.46, 1.40, p[:, 1])
    w = np.zeros((len(p), len(BONES)))
    w[:, IDX["head"]] = k
    w[:, IDX["chest"]] = c * (1 - k)
    w[:, IDX["neck"]] = 1 - w.sum(1)
    return w


def rigid(name):
    def f(p):
        w = np.zeros((len(p), len(BONES)))
        w[:, IDX[name]] = 1
        return w
    return f


def mesh_of(f, lo, hi, step, keep):
    lo, hi = np.array(lo, float), np.array(hi, float)
    n = np.ceil((hi - lo) / step).astype(int) + 1
    g = np.stack(np.meshgrid(*[lo[i] + np.arange(n[i]) * step for i in range(3)], indexing="ij"), -1)
    v, t, _, _ = marching_cubes(f(g), 0.0, spacing=(step,) * 3)
    v = v + lo
    if len(t) > keep:
        v, t = fast_simplification.simplify(v.astype(np.float32), t.astype(np.int32), target_count=keep, agg=4)
        v = v.astype(float)
    # Lay the points back on the shape, and take the light direction from it.
    e = 1e-3
    for _ in range(2):
        grad = np.stack([(f(v + e * np.eye(3)[i]) - f(v - e * np.eye(3)[i])) for i in range(3)], -1) / (2 * e)
        ln = np.linalg.norm(grad, axis=-1, keepdims=True) + 1e-9
        v = v - np.clip(f(v), -.004, .004)[:, None] * grad / ln
    nrm = grad / ln
    # Triangles face outwards.
    fn = np.cross(v[t[:, 1]] - v[t[:, 0]], v[t[:, 2]] - v[t[:, 0]])
    good = np.linalg.norm(fn, axis=1) > 1e-10
    t, fn = t[good], fn[good]
    flip = (fn * nrm[t].sum(1)).sum(1) < 0
    t[flip] = t[flip][:, ::-1]
    return v, nrm, t


def shut_in(V, N, T):
    """How open each point is to the light around, with real rays."""
    import trimesh
    from trimesh.ray.ray_pyembree import RayMeshIntersector
    ray = RayMeshIntersector(trimesh.Trimesh(V, T, process=False))
    r, out, n = np.random.default_rng(2), np.zeros(len(V)), 96
    for i in range(n):
        d = r.normal(size=(len(V), 3))
        d /= np.linalg.norm(d, axis=1)[:, None]
        d = d + N * 1.02
        d /= np.linalg.norm(d, axis=1)[:, None]
        hit = ray.intersects_location(V + N * .003, d, multiple_hits=False)
        far = np.full(len(V), 9.)
        far[hit[1]] = np.linalg.norm(hit[0] - V[hit[1]], axis=1)
        out += np.clip(far / .45, 0, 1)
    return out / n


def body(name, parts):
    V, N, C, W, U, T, U2 = [], [], [], [], [], [], []
    base = 0
    for f, wf, place, keep, lo, hi, step in parts:
        v, n, t = mesh_of(f, lo, hi, step, keep)
        u = np.zeros((len(v), 2)) - 1
        if place == SKIN and hi[1] > 1.7:                                   # the face is drawn on the front of the head
            u = np.stack([(v[:, 0] - HC[0]) / .170 + .5, .5 - (v[:, 1] - HC[1]) / .250], 1)
            u[(v[:, 2] < HC[2] + .012) | (v[:, 1] < HC[1] - .118)] = -1
        q = v.copy()
        limb = np.abs(v[:, 0]) > .20
        a = np.where(limb & (v[:, 1] > .75), np.arctan2(v[:, 2], np.abs(v[:, 0]) - .3), np.arctan2(v[:, 0] - np.sign(v[:, 0]) * (.094 if place in (PANTS, SHOE) else 0), v[:, 2]))
        V.append(v); N.append(n); C.append(np.full(len(v), place)); W.append(wf(v)); U.append(u); T.append(t + base)
        over = np.where(v[:, 1] > 1.25, np.abs(v[:, 0]) * 1.0, 0)                 # the way goes on over the shoulder
        U2.append(np.stack([a / np.pi, q[:, 1] - over], 1))
        base += len(v)
    V, N, C, W, U, T, U2 = map(np.concatenate, (V, N, C, W, U, T, U2))
    top = np.argsort(-W, 1)[:, :4]
    wt = np.take_along_axis(W, top, 1)
    wt /= wt.sum(1, keepdims=True)
    ao = shut_in(V, N, T)
    path = OUT / f"{name}.fig"
    with open(path, "wb") as fh:
        fh.write(struct.pack("<4sII", b"FIG2", len(V), len(T)))
        for a, ty in [(V, "<f4"), (N, "<f4"), (U, "<f4"), (U2, "<f4"), (C, "<f4"), (ao, "<f4"), (top, "<i4"), (wt, "<f4"), (T[:, ::-1], "<i4")]:
            fh.write(a.astype(ty).tobytes())
    print(f"{name}: {len(V)} points, {len(T)} triangles, {path.stat().st_size // 1024} KB")


def person(name, rich=1.0, short=False, hair_kind="short", wide=1.0, belly=0.0, tunic=0.0, old=0.0, lip=False, strong=1.0, **face):
    k = lambda n: int(n * rich)
    fine = 1.0 if rich > .7 else 1.5
    parts = [
        (torso(wide, tunic, belly), w_torso, SHIRT, k(3400 + 2600 * tunic), (-.44, .80 - tunic, -.25), (.44, 1.50, .27), .0085 * fine),
        (collar, w_torso, TRIM, k(420), (-.09, 1.37, -.09), (.09, 1.48, .09), .0045 * fine),
        (arms(strong), w_arm, SKIN, k(1300), (-.62, .92, -.07), (.62, 1.42, .08), .0070 * fine),
        (hands, w_arm, SKIN, k(3000), (-.66, .82, -.07), (.66, 1.05, .09), .0042 * fine),
        (pants(short, wide), w_leg, PANTS, k(2300), (-.24, .05, -.16), (.24, 1.04, .15), .0085 * fine),
        (shoes, w_foot, SHOE, k(1000), (-.18, .0, -.09), (.18, .18, .21), .0060 * fine),
        (soles, w_foot, SOLE, k(260), (-.18, -.02, -.10), (.18, .05, .22), .0060 * fine),
        (head(old, 1.0 + (wide - 1) * .5, **face), w_head, SKIN, k(4600), (-.105, 1.36, -.13), (.105, 1.74, .14), .0036 * (1 if rich > .7 else 1.35)),
        (hair(hair_kind), rigid("head"), TRIM if hair_kind == "cap" else HAIR, k(2400), (-.12, 1.42, -.21), (.12, 1.77, .19), .0048 * fine),
    ]
    if hair_kind == "cap":
        parts.append((nape, rigid("head"), HAIR, k(700), (-.10, 1.50, -.13), (.10, 1.70, .07), .0060 * fine))
    if lip:
        parts.append((moustache, rigid("head"), HAIR, 420, (-.05, 1.52, .055), (.05, 1.58, .125), .0022))
    if short:
        parts.append((shins, w_leg, SKIN, k(900), (-.18, .05, -.09), (.18, .64, .09), .0075 * fine))
    body(name, parts)


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    only = sys.argv[1:]
    plan = {
        "batter": dict(rich=1.0, young=.35),
        "bowler": dict(rich=.62, hair_kind="curly", young=.45, nose=1.12, jaw=1.05),
        "rich_boy": dict(rich=.62, hair_kind="short", nose=.90, jaw=.94, soft=.4),
        "kid_a": dict(rich=.28, short=True, young=.9),
        "kid_b": dict(rich=.42, hair_kind="tail", tunic=.16, young=1.0, soft=1.0, jaw=.88, nose=.88),
        "kid_c": dict(rich=.28, short=True, hair_kind="cap", young=1.0),
        "shade": dict(rich=.085),
        "man": dict(rich=.55, hair_kind="cap", wide=1.10, belly=.018, old=1.0, lip=True, strong=1.1, nose=1.22, jaw=1.08),
        "father": dict(rich=.55, hair_kind="thin", wide=1.06, belly=.012, old=1.0, lip=True, strong=1.05, nose=1.12),
        "mother": dict(rich=.55, hair_kind="bun", tunic=.36, old=.5, soft=1.0, jaw=.90, nose=.94, strong=.92),
    }
    for n, a in plan.items():
        if not only or n in only:
            person(n, **a)
