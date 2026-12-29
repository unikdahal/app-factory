"""The grounds of chapter 2 seen from above, and the photographs of their grass and clay. python3 turf.py
turf.webp, turf_n.webp: 0 short grass, 1 longer grass with single blades, 2 dry grass, 3 clay with cracks (slope in red and green, height in blue)
ground_<name>_far.png  128 m wide: red shade, green how worn it is, blue chalk, alpha how much sky is seen
ground_<name>_near.png the pitch, 8 x 28 m: the same, finer"""
import cv2
from kit import *

L = lambda c: np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
S = lambda c: np.where(np.clip(c, 0, 1) <= .0031308, np.clip(c, 0, 1) * 12.92, 1.055 * np.clip(c, 0, 1) ** (1 / 2.4) - .055)


def even(c, big=150, much=.75):
    p = 2 * big
    q = cv2.GaussianBlur(cv2.copyMakeBorder(c.astype(np.float32), p, p, p, p, cv2.BORDER_WRAP), (0, 0), big / 2)[p:-p, p:-p]
    return c * ((1 - much) + much * c.mean((0, 1)) / np.maximum(q, 1e-3))


def photographs():
    ac = lambda n: [next((SRC / 'ambientcg-materials-grass' / n / '1K-JPG').glob(f'*_{k}.jpg')) for k in ('Color', 'NormalGL', 'Displacement')]
    ph = lambda p, n: [SRC / f'polyhaven-textures-{p}' / n / '1k' / f'{n}_{k}_1k.jpg' for k in ('diff', 'nor_gl', 'disp')]
    cs, ns = [], []
    for f, mean in ((ac('Grass005'), (.062, .118, .022)), (ac('Grass004'), (.058, .092, .024)), (ph('ground-and-terrain-5', 'withered_grass'), (.235, .180, .105)), (ph('ground-and-terrain-2', 'dry_ground_01'), (.330, .262, .175))):
        c, n, h = [cv2.resize(cv2.imread(str(x)), (1024, 1024), interpolation=cv2.INTER_AREA) for x in f]
        c = even(L(c[..., ::-1] / 255.))
        c = c / c.mean((0, 1)) * mean                              # every surface gets the tone it has in this light
        h = h[..., 0] / 255.
        h = (h - h.mean()) / (h.std() * 5) + .5
        cs.append(S(c))
        ns.append(np.stack([n[..., 2] / 255., n[..., 1] / 255., np.clip(h, 0, 1)], -1))
    grid = lambda a: np.vstack([np.hstack(a[:2]), np.hstack(a[2:])])
    for name, a in (('turf', cs), ('turf_n', ns)):
        cv2.imwrite(str(OUT / f'{name}.webp'), (np.clip(grid(a), 0, 1)[..., ::-1] * 255 + .5).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 92])


PITCH = 15.0


def grid(x0, x1, z0, z1, w, h):
    x = x0 + (np.arange(w) + .5) / w * (x1 - x0)
    z = z0 + (np.arange(h) + .5) / h * (z1 - z0)
    return np.meshgrid(x, z)


def line(X, Z, x0, x1, z0, z1, soft):
    dx = np.maximum(np.maximum(x0 - X, X - x1), 0)
    dz = np.maximum(np.maximum(z0 - Z, Z - z1), 0)
    ins = np.minimum(np.minimum(X - x0, x1 - X), np.minimum(Z - z0, z1 - Z))
    d = np.where(ins > 0, -ins, np.hypot(dx, dz))
    return 1 - step(-soft, soft, d)


def marks(X, Z, soft):
    """The lines of a real pitch at both ends: behind the sticks, in front of the batter, and the two short ones at the side."""
    c = np.zeros_like(X)
    for wicket, way in ((1.1, -1), (-PITCH, 1)):
        c = np.maximum(c, line(X, Z, -1.32, 1.32, wicket - .025, wicket + .025, soft))
        crease = wicket + way * 1.22
        c = np.maximum(c, line(X, Z, -1.83, 1.83, crease - .025, crease + .025, soft))
        a, b = sorted((crease, wicket - way * 1.2))
        for s in (-1, 1):
            c = np.maximum(c, line(X, Z, s * 1.32 - .025, s * 1.32 + .025, a, b, soft))
    return c


def worn(X, Z, name):
    """Where feet have been: the batter's mark, the bowler's landing, his run-up, and paths of people who carry water."""
    n = fbm(X * .9, Z * .9, 5, 31) - .5
    w = np.zeros_like(X)
    for x, z, a, b, k in ((-.42, -.15, .62, .55, 1.0), (.38, -.05, .5, .45, .6), (.45, -13.6, .55, 1.1, .95), (-.55, -13.9, .5, .8, .55), (0, -4.2, 1.0, 2.2, .45), (0, -9.8, .9, 1.6, .35), (.42, -1.9, .3, .8, .4)):
        q = ((X - x) / a) ** 2 + ((Z - z) / b) ** 2
        w = np.maximum(w, k * step(1.15, .15, q + n * 1.1))
    run = line(X, Z, -.15, 1.15, -30, -15.5, .5) * .40
    w = np.maximum(w, run * step(-.25, .25, n + .1))
    return w


def ground(name, shade=None):
    def both(X, Z, soft, wide):
        chalk = marks(X, Z, soft)
        if name in ('yard', 'garden'):
            chalk = np.maximum(line(X, Z, -.9, .9, -.145, -.095, soft * 1.5), 0) * (name == 'garden')
        rough = .62 + .55 * fbm(X * 5, Z * 7, 4, 7)
        chalk = np.clip(chalk * rough, 0, 1)
        w = worn(X, Z, name)
        sky = np.ones_like(X)
        return chalk, w, sky

    W = 2048
    X, Z = grid(-64, 64, -64, 64, W, W)
    chalk, w, sky = both(X, Z, .035, True)
    sh = np.zeros_like(X)
    f = WORK / f'shade_{name}.exr'
    if f.exists():
        c, _ = read_exr(f)
        full = np.percentile(c[..., 1], 90)
        sh = np.clip(1 - cv2.resize(c[..., 1], (W, W), interpolation=cv2.INTER_CUBIC) / full, 0, 1)
        sky = 1 - .30 * cv2.GaussianBlur(sh.astype(np.float32), (0, 0), 14)
    enc = lambda *a: (np.clip(np.stack(a, -1), 0, 1) * 255 + .5).astype(np.uint8)
    cv2.imwrite(str(OUT / f'ground_{name}_far.png'), enc(chalk, w, sh, sky / 1.275))          # OpenCV keeps blue first
    X, Z = grid(-4, 4, -20, 8, 1024, 3584)
    chalk, w, sky = both(X, Z, .006, False)
    m = cv2.warpAffine(sh.astype(np.float32), np.float32([[8 / 1024 * W / 128, 0, (60) * W / 128], [0, 28 / 3584 * W / 128, (44) * W / 128]]), (1024, 3584), flags=cv2.INTER_LINEAR | cv2.WARP_INVERSE_MAP)
    cv2.imwrite(str(OUT / f'ground_{name}_near.png'), enc(chalk, w, m, sky / 1.275))
    print('GROUND', name)


if __name__ == '__main__':
    photographs()
    for n in sys.argv[1:] or ['school', 'hill', 'river', 'garden', 'yard']:
        ground(n)
