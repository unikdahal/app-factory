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
SH = np.array([0.178, 1.285, 0.0])
J = {"pelvis": (0, .88, 0), "spine": (0, 1.0, 0), "chest": (0, 1.13, 0), "neck": (0, 1.335, .0), "head": (0, 1.405, .012),
     "arm_l": SH, "fore_l": SH + A * .255, "hand_l": SH + A * .495,
     "leg_l": (.092, .85, 0), "shin_l": (.100, .465, .008), "foot_l": (.104, .075, -.012)}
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


# ---- the parts, each as a distance field ----

def torso(style):
    def f(p):
        q = mir(p)
        body = ell(p, (0, 1.17, .0), (.176, .165, .108))
        body = su(body, ell(p, (0, 1.02, .004), (.150, .17, .104)), .06)
        body = su(body, cone(q, (.05, 1.315, -.004), SH + np.array([-.012, .0, 0]), .058, .062), .05)
        hem = cone(p, (0, 1.0, .002), (0, .855, .004), .150, .182, (1, 1, .74))
        body = su(body, hem, .05)
        sleeve = cone(q, SH + np.array([-.02, .002, 0]), SH + A * .165, .066, .076)
        sleeve = cut(sleeve, plane(q, SH + A * .150, A))
        body = su(body, sleeve, .035)
        body = cut(body, -plane(p, (0, .835, 0), (0, 1, .05)) * 1.0)      # open at the hem
        body = cut(body, -(np.linalg.norm((p - np.array([0, 1.375, .012])) * np.array([1, 1.1, 1]), axis=-1) - .066))
        # One clear fold, from the left hip to the ribs.
        fold = np.abs(plane(p, (.05, .95, 0), (.62, .78, 0)))
        body += .0075 * np.exp(-(fold / .013) ** 2) * smooth(.0, .06, p[..., 2]) * smooth(1.12, 1.0, p[..., 1])
        return body
    return f


def arms(p):
    q = mir(p)
    a, b, c = SH, J["fore_l"], J["hand_l"]
    d = cone(q, a, b, .050, .043)
    d = su(d, cone(q, b, c, .043, .031), .02)
    return cut(d, -plane(q, SH + A * .10, A))


def hands(p):
    q = mir(p)
    c = J["hand_l"]
    side = np.array([0, 0, 1.0])
    palm = cone(q, c + A * .012, c + A * .075, .040, .049, (1, 1, 1.18))
    fist = cone(q, c + A * .088 + side * .030, c + A * .088 - side * .038, .040, .036)
    d = su(palm, fist, .02)
    thumb = cone(q, c + A * .035 + side * .035, c + A * .085 + side * .070, .024, .018)
    return su(d, thumb, .012)


def pants(short):
    def f(p):
        q = mir(p)
        hip = ell(p, (0, .885, -.002), (.138, .105, .104))
        end = .52 if short else .095
        k = J["shin_l"]
        t = np.array([.106, end, -.004])
        if short:
            leg = cone(q, (.078, .85, 0), t, .078, .090)
        else:
            leg = su(cone(q, (.078, .85, 0), k, .079, .064), cone(q, k, t, .064, .060), .03)
        d = su(hip, leg, .03)
        d = cut(d, -plane(p, (0, end + .012, 0), (0, 1, 0)))
        d += .022 * smooth(.84, .90, p[..., 1])
        return cut(d, plane(p, (0, .915, 0), (0, 1, 0)))
    return f


def shins(p):
    q = mir(p)
    k, a = J["shin_l"], J["foot_l"]
    d = cone(q, k + np.array([0, .09, 0]), k, .058, .050)
    d = su(d, cone(q, k + np.array([0, -.06, -.012]), a + np.array([0, .04, 0]), .052, .034), .03)
    return d


def shoes(p):
    q = mir(p)
    a = J["foot_l"]
    d = ell(q, (.108, .062, .070), (.050, .046, .115))
    d = su(d, cone(q, a + np.array([0, .045, 0]), a + np.array([0, -.02, -.012]), .043, .048), .03)
    d = su(d, ell(q, (.110, .050, .128), (.049, .038, .066)), .02)
    return cut(d, -plane(p, (0, .017, 0), (0, 1, 0)))


def soles(p):
    q = mir(p)
    d = np.minimum(ell(q, (.109, .012, .100), (.056, .030, .102)), ell(q, (.106, .012, -.012), (.052, .030, .062)))
    d = su(d, ell(q, (.108, .012, .045), (.050, .030, .11)), .02)
    d = cut(d, plane(p, (0, .026, 0), (0, 1, 0)))
    return cut(d, -plane(p, (0, .002, 0), (0, 1, 0)))


HC = np.array([0, 1.545, .012])


def head(p):
    q = mir(p)
    d = ell(p, HC + np.array([0, .018, -.006]), (.122, .138, .134))
    d = su(d, ell(p, HC + np.array([0, -.075, .028]), (.086, .078, .088)), .06)        # jaw
    d = su(d, ell(q, HC + np.array([.120, -.020, -.008]), (.019, .036, .026)), .012)    # ears
    d = su(d, ell(p, HC + np.array([0, -.030, .134]), (.017, .021, .020)), .014)         # nose
    return su(d, cone(p, (0, 1.30, -.004), (0, 1.43, .004), .050, .048), .025)            # neck


def hair(kind):
    def f(p):
        q = p - HC
        cap = ell(p, HC + np.array([0, .030, -.014]), (.134, .146, .146))
        front = plane(p, HC + np.array([0, .078, .060]), (0, -.75, 1.0))       # line above the brow
        side = plane(p, HC + np.array([0, -.015, .0]), (0, -1, .55))
        cap = cut(cap, np.minimum(front, 1) * 1.0, .012)
        cap = cut(cap, side, .012)
        if kind == "short":
            wave = ell(p, HC + np.array([.030, .118, .078]), (.088, .046, .066))
            wave = su(wave, ell(p, HC + np.array([-.050, .112, .066]), (.060, .038, .058)), .02)
            return su(cap, wave, .03)
        if kind == "curly":
            n = .010 * (np.sin(q[..., 0] * 62) * np.sin(q[..., 1] * 58 + 1) * np.sin(q[..., 2] * 60))
            return su(cap, ell(p, HC + np.array([0, .105, .02]), (.118, .066, .110)), .03) - .004 - n
        if kind == "tail":
            tail = cone(p, HC + np.array([0, .05, -.135]), HC + np.array([0, -.13, -.185]), .040, .022)
            fringe = ell(p, HC + np.array([.020, .100, .080]), (.090, .038, .058))
            return su(su(cap, fringe, .03), tail, .02)
        if kind == "cap":
            crown = ell(p, HC + np.array([0, .045, -.010]), (.139, .128, .147))
            crown = cut(crown, -plane(p, HC + np.array([0, .046, 0]), (0, 1, .10)), .006)
            peak = ell(p, HC + np.array([0, .046, .150]), (.098, .012, .092))
            return su(crown, peak, .012)
        return cap
    return f


def nape(p):
    """Hair below a cap."""
    d = ell(p, HC + np.array([0, .018, -.016]), (.131, .125, .140))
    d = cut(d, plane(p, HC + np.array([0, .0, -.010]), (0, -.2, 1)), .01)
    d = cut(d, -plane(p, HC + np.array([0, -.075, 0]), (0, 1, 0)), .01)
    return d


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
    return chain(p, ["pelvis", "spine", "chest"], [np.array([0, .88, 0]), np.array([0, .99, 0]), np.array([0, 1.13, 0])], .07)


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
    h = smooth(.93, .84, p[:, 1]) * .15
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
        hip = smooth(.78, .90, q[:, 1]) * smooth(.12, .02, q[:, 0] * .55)
        hip = np.maximum(hip, smooth(.86, .92, q[:, 1]))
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
    k = smooth(1.36, 1.45, p[:, 1])
    c = smooth(1.36, 1.30, p[:, 1])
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


LOW, HIGH = (-.46, 0, -.24), (.46, 1.80, .30)


def body(name, parts):
    V, N, C, W, U, T = [], [], [], [], [], []
    base = 0
    for f, wf, place, keep, lo, hi, step in parts:
        v, n, t = mesh_of(f, lo, hi, step, keep)
        w = wf(v)
        c = np.full(len(v), place)
        u = np.zeros((len(v), 2))
        if place == SKIN and hi[1] > 1.7:                                   # the face is drawn on the front of the head
            u = np.stack([(v[:, 0] - HC[0]) / .26 + .5, .5 - (v[:, 1] - HC[1]) / .30], 1)
            u[v[:, 2] < HC[2] + .02] = -1
        V.append(v); N.append(n); C.append(c); W.append(w); U.append(u); T.append(t + base)
        base += len(v)
    V, N, C, W, U, T = map(np.concatenate, (V, N, C, W, U, T))
    top = np.argsort(-W, 1)[:, :4]
    wt = np.take_along_axis(W, top, 1)
    wt /= wt.sum(1, keepdims=True)
    path = OUT / f"{name}.fig"
    with open(path, "wb") as fh:
        fh.write(struct.pack("<4sII", b"FIG1", len(V), len(T)))
        for a, ty in [(V, "<f4"), (N, "<f4"), (U, "<f4"), (C, "<f4"), (top, "<i4"), (wt, "<f4"), (T[:, ::-1], "<i4")]:
            fh.write(a.astype(ty).tobytes())
    print(f"{name}: {len(V)} points, {len(T)} triangles, {path.stat().st_size // 1024} KB")


def bigger(f, by):
    return lambda p: f(p) - by


def person(name, rich=1.0, short=False, hair_kind="short"):
    k = lambda n: int(n * rich)
    parts = [
        (bigger(torso(0), 0 if rich > .5 else .006), w_torso, SHIRT, k(760), (-.42, .80, -.20), (.42, 1.40, .20), .011),
        (arms, w_arm, SKIN, k(420), (-.62, .84, -.09), (.62, 1.34, .09), .009),
        (hands, w_arm, SKIN, k(420), (-.70, .72, -.11), (.70, 1.0, .13), .007),
        (pants(short), w_leg, PANTS, k(560), (-.24, .06, -.16), (.24, 1.0, .16), .010),
        (shoes, w_foot, SHOE, k(260), (-.20, .0, -.10), (.20, .20, .24), .007),
        (soles, w_foot, SOLE, k(110), (-.20, -.02, -.12), (.20, .05, .24), .006),
        (head, w_head, SKIN, k(640), (-.17, 1.24, -.18), (.17, 1.74, .19), .008),
        (bigger(hair(hair_kind), .004 if rich > .5 else .011), rigid("head"), TRIM if hair_kind == "cap" else HAIR, k(420), (-.19, 1.30, -.27), (.19, 1.78, .29), .008),
    ]
    if hair_kind == "cap":
        parts.append((bigger(nape, .008), rigid("head"), HAIR, k(120), (-.17, 1.40, -.19), (.17, 1.75, .1), .009))
    if short:
        parts.append((shins, w_leg, SKIN, k(260), (-.20, .06, -.10), (.20, .62, .10), .009))
    body(name, parts)


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    only = sys.argv[1:]
    plan = {
        "batter": dict(rich=.98),
        "bowler": dict(rich=.62, hair_kind="curly"),
        "kid_a": dict(rich=.27, short=True),
        "kid_b": dict(rich=.27, hair_kind="tail"),
        "kid_c": dict(rich=.25, short=True, hair_kind="cap"),
    }
    for n, a in plan.items():
        if not only or n in only:
            person(n, **a)
