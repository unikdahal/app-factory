"""Shoes with what a real sports shoe has: a toe cap with stitches, a tongue, eyelets, laces and a bow, a padded collar, ribs in the sole.
Painted onto the finished cloth pictures from the place of every point. python3 shoepaint.py [name ...]"""
import glob, json, os, struct, sys
import numpy as np, cv2
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components
from paint import *
HERE = os.path.dirname(os.path.abspath(__file__)); KEEP = HERE + '/keep_people/'; OUT = os.environ.get('PEOPLE_OUT', '/home/claude/app-factory/look/people') + '/'
SIZE = 3 + 3 + 4 + 2 + 4 + 4 + 4
LEATHER = {'kanta', 'gray', 'mother', 'aunt', 'uncle', 'father', 'tailor', 'lady', 'driver', 'mina', 'grandpa'}


def cloth(name):
    b = open(f'{HERE}/out/{name}.man', 'rb').read(); n = struct.unpack('<I', b[:4])[0]; head = json.loads(b[4:4 + n]); at = 4 + n
    for p in head['parts']:
        c, t = p['points'], p['tris']; f = np.frombuffer(b, '<f4', c * 12, at)
        P, N, U = f[:c * 3].reshape(-1, 3), f[c * 3:c * 6].reshape(-1, 3), f[c * 10:c * 12].reshape(-1, 2); at += c * 4 * SIZE
        I = np.frombuffer(b, '<i4', t * 3, at).reshape(-1, 3); at += t * 12 + len(p['shapes']) * c * 12
        if p['name'] == 'cloth': return head, P, N, U, I


def shoe(name):
    head, P, N, U, I = cloth(name); wear = json.load(open(HERE + '/shoes.json')).get(name, {})
    key = np.unique(np.round(P * 2e4).astype(np.int64), axis=0, return_inverse=True)[1].ravel(); K = key[I]
    e = np.concatenate([K[:, :2], K[:, 1:]]); lab = connected_components(coo_matrix((np.ones(len(e)), (e[:, 0], e[:, 1])), shape=(key.max() + 1,) * 2))[1][K[:, 0]]
    low = -head['sole'] + .006 if P[:, 1].min() < -.004 else P[:, 1].min() + .006
    S = np.isin(lab, [k for k in np.unique(lab) if P[I[lab == k]][..., 1].max() < .17 and P[I[lab == k]][..., 1].min() < .06]); T = I[S]; Q = P[np.unique(T)]; print(name, 'shoe triangles', len(T), 'height', Q[:, 1].min().round(3), Q[:, 1].max().round(3))
    base = P[:, 1][np.unique(T)].min()
    img = cv2.imread(KEEP + name + '_cloth_c.png', -1); nor = cv2.imread(KEEP + name + '_cloth_n.png', -1)
    if img.shape[0] < 1024: img = cv2.resize(img, (1024, 1024), interpolation=cv2.INTER_CUBIC); nor = cv2.resize(nor, (640, 640), interpolation=cv2.INTER_CUBIC)
    G = 3 if img.shape[0] < 1500 else 2; W = img.shape[0] * G
    M, m = raster(np.stack([U[T][..., 0], 1 - U[T][..., 1]], -1), np.concatenate([P[T], N[T]], 2), W, W); m = m > 0
    mask = m; dx = np.linalg.norm(np.diff(M[..., :3], axis=1), axis=2); mpt = float(np.median(dx[(m[:, 1:] & m[:, :-1]) & (dx < .01)])); del dx; M = M[m][:, None, :]
    X, Y, Z = np.abs(M[..., 0]), M[..., 1] - base, M[..., 2]; A = np.stack([np.abs(Q[:, 0]), Q[:, 2]], 1); c0 = A.mean(0); d = np.linalg.eigh(np.cov((A - c0).T))[1][:, 1]; d = d * np.sign(d[1]); sd = np.array([d[1], -d[0]])
    a = (A - c0) @ d; heel, ln = a.min(), a.max() - a.min(); t = ((X - c0[0]) * d[0] + (Z - c0[1]) * d[1] - heel) / ln; s = (X - c0[0]) * sd[0] + (Z - c0[1]) * sd[1]
    mids = np.array([np.mean(((A - c0) @ sd)[np.abs((a - heel) / ln - q) < .06][[0, -1]]) if 0 else ((A - c0) @ sd)[np.abs((a - heel) / ln - q) < .06].min() * .5 + ((A - c0) @ sd)[np.abs((a - heel) / ln - q) < .06].max() * .5 for q in np.linspace(0, 1, 11)])
    s = s - np.interp(t, np.linspace(0, 1, 11), mids); r = np.abs(s); up = Y - .021                       # up: above the sole
    n_ = noise(np.dstack([X, Y, Z]), 900, 2); big = noise(np.dstack([X, Y, Z]), 55, 4)
    col = np.array(wear.get('shoes', (.86, .85, .82)), np.float32); two = np.array(wear.get('shoe2', (.16, .20, .30)), np.float32); sole_c = np.array(wear.get('sole', (.86, .84, .78)), np.float32)
    lea = name in LEATHER; dark = col.mean() < .4; px = ln / 1.0; w = .0004 * (1 if G == 2 else 1.8)
    band = lambda x, c, h: ss(h + w, h - w, np.abs(x - c))
    c = np.ones(M.shape[:2] + (3,), np.float32) * col; H = np.zeros(M.shape[:2], np.float32)
    # The cloth of the upper: small holes for the air in front, smooth panels behind.
    air = ss(.36, .42, t) * ss(.90, .84, t) * (up > .004) * (not lea); cell = np.sin(Z * 2600) * np.sin((X + Y) * 2600); c *= (1 - .10 * air * (cell > .2))[..., None]; H -= .0002 * air * (cell > .2)
    c *= (.95 + .10 * n_)[..., None]
    # The toe cap, and the line where the sole is glued on.
    cap = ss(.795, .805, t + r * r * 26); c = mix(c, c * .93 + .03, cap); H += .0007 * cap
    for q in (.792, .776): st = band(t + r * r * 26, q, .0006 / ln) * (np.sin(s * 2600) > -.2) * (up > .002); c = mix(c, c * .62 if not dark else c * 1.6 + .05, st); H -= .0004 * st
    # The panel at the side, with its stitches, and the piece round the heel.
    if not lea:
        x_ = (t - .33) - (up - .008) * 3.6; sw = ss(.036, .033, np.abs(x_)) * (up > .003) * (r > .021) * ss(.052, .048, up); c = mix(c, two * (.95 + .1 * n_)[..., None], sw); H += .0006 * sw
        st = band(np.abs(x_), .029, .0010) * (np.sin(up * 2600) > -.2) * sw; c = mix(c, c * .6 + .22, st * .8)
        hc = ss(.150, .140, t + up * .9); c = mix(c, two * (.95 + .1 * n_)[..., None], hc * (up > .002)); H += .0006 * hc; st = band(t + up * .9, .130, .0007 / ln) * (np.sin(up * 2600) > -.2) * (up > .003); c = mix(c, c * .6 + .22, st * .8)
    # Tongue, the two strips with eyelets, five rows of laces and a bow.
    L0, L1 = .43, .73; zone = ss(L0 - .02, L0, t) * ss(L1 + .012, L1, t) * (M[..., 4] > .15)
    if name not in ('mother', 'aunt', 'lady', 'mina'):
        half = np.interp(t, [L0, L1], [.0165, .0125]); strip = zone * ss(half + .0135, half + .0125, r); tongue = zone * ss(half, half - .001, r)
        c = mix(c, (two * .35 + col * .65) if not lea else col * .8, strip * .8); H += .0009 * strip * (1 - tongue); edge = band(r, half + .0118, .0006) * zone * (np.sin(t * ln * 2600) > -.2); c = mix(c, c * .6 + (.2 if dark else 0), edge)
        c = mix(c, col * .55, tongue); H -= .0010 * tongue; lace = np.array([.93, .92, .88] if not lea else col * .55 + .03, np.float32); lay = np.zeros_like(H); n = 5; step = (L1 - L0 - .05) / (n - 1)
        for i in range(n):
            q = L0 + .025 + step * i; eye = ss(.0026, .0020, np.hypot((t - q) * ln, r - half - .0055)); c = mix(c, np.array([.10, .10, .11] if not lea else [.35, .30, .22], np.float32), eye)
            for g in (-1, 1):                                                                             # crosswise from one side to the next row on the other
                if i == n - 1 and g > 0: continue
                k = np.clip((s * g / (half + .0055) + 1) / 2, 0, 1); line = q + step * k if i < n - 1 else q; dd = (t - line) * ln; one = ss(.0024, .0018, np.abs(dd)) * (r < half + .0062); tone = (.80 + .20 * ss(.0024, .0006, np.abs(dd))) * (.93 + .09 * np.sin(s * 3600 + dd * 2200))
                sh = ss(.0042, .0020, np.abs(dd - .0010)) * (r < half + .0062) * (1 - one); c = mix(c, c * .55, sh * .7); c = mix(c, lace * tone[..., None], one); lay = np.maximum(lay, one * (.0016 + .0004 * g) * np.sqrt(np.clip(1 - (dd / .0026) ** 2, 0, 1)))
        q0 = L0 + .012; dd = (t - q0) * ln                                                                # the bow: a knot, two loops, two ends
        for g in (-1, 1):
            u, v = s * g - .0125, dd + .0035 + .20 * (s * g); el = np.hypot(u / .0125, v / .0062); ring = ss(.30, .20, np.abs(el - .80)); c = mix(c, c * .6, ss(1.35, 1.0, el) * .5 * (s * g > 0)); c = mix(c, lace * (.88 + .1 * n_)[..., None], ring * (s * g > 0)); lay = np.maximum(lay, ring * .0016 * (s * g > 0))
            en = ss(.0020, .0014, np.abs(dd - .004 - .55 * s * g)) * (s * g > 0) * (s * g < .021); c = mix(c, lace * .92, en); lay = np.maximum(lay, en * .0014)
        kn = ss(.0040, .0032, np.hypot(s, dd)); c = mix(c, lace * .97, kn); lay = np.maximum(lay, kn * .0024); H += lay
    # Collar: padded, dark inside.
    hole = (M[..., 4] > .55) & (t > .02) & (t < .38); c[hole] = [.07, .07, .075]
    # The sole: a white side with ribs in front, a groove, and the dark rubber that touches the ground.
    so = Y < .0315; f = ss(.0310, .0318, Y); ribs = (np.sin(t * ln * 1500) > .1) * ((t > .74) | (t < .16)) * (Y > .009) * (Y < .024); sc = sole_c * (.95 + .08 * n_)[..., None] * (1 - .16 * ribs)[..., None]; c = np.where(so[..., None], sc, c); H = np.where(so, .0006 * (1 - ribs), H + .0002)
    g_ = band(Y, .0318, .0009); c *= (1 - .55 * g_)[..., None]; H -= .0012 * g_; g_ = band(Y, .0262, .0005) * (not lea); c *= (1 - .30 * g_)[..., None]
    if not lea: g_ = band(Y, .0225, .0011) * (t > .16) * (t < .74); c = mix(c, two, g_)
    under = Y < .0055; c[under] = c[under] * .25 + np.array([.16, .13, .11]) * .75
    # Dust from below, more on the toe and on the sole.
    if not wear.get('clean'): c = mix(c, np.array([.56, .44, .31], np.float32), np.clip(ss(.075, .0, Y) * ss(.30, .85, big + .25 * n_) * (.30 if lea else .46) + .05, 0, 1))
    c = np.clip(c, 0, 1)
    # Into the pictures.
    q = np.zeros((W, W, 3), np.float32); q[mask] = c[:, 0]; c = q; q = np.zeros((W, W), np.float32); q[mask] = H[:, 0]; H = q; m = mask
    c = bleed(c, m.astype(np.uint8), 10); small = cv2.resize(c, img.shape[1::-1], interpolation=cv2.INTER_AREA); a_ = cv2.resize(cv2.dilate(m.astype(np.uint8), np.ones((9, 9))) .astype(np.float32), img.shape[1::-1], interpolation=cv2.INTER_AREA)[..., None] > .5
    old = img[..., :3][..., ::-1] / 255.; new = np.where(a_, small, old); img = img.copy(); img[..., :3] = np.clip(new[..., ::-1] * 255 + .5, 0, 255).astype(np.uint8); cv2.imwrite(OUT + name + '_cloth_c.png', img)
    H = bleed(H, m.astype(np.uint8), 10); H = cv2.GaussianBlur(H, (0, 0), .7 * G); gx = cv2.Sobel(H, cv2.CV_32F, 1, 0, ksize=3) / 8 / mpt; gy = cv2.Sobel(H, cv2.CV_32F, 0, 1, ksize=3) / 8 / mpt
    v = np.dstack([-gx, gy, np.ones_like(gx)]); v /= np.linalg.norm(v, axis=2, keepdims=True); v = cv2.resize(v, nor.shape[1::-1], interpolation=cv2.INTER_AREA); an = cv2.resize(a_.astype(np.uint8), nor.shape[1::-1], interpolation=0)[..., None] > 0
    new = np.clip((v * .5 + .5) * 255 + .5, 0, 255).astype(np.uint8)[..., ::-1]; cv2.imwrite(OUT + name + '_cloth_n.png', np.where(an, new, nor[..., :3])); print('   millimetres a point', round(float(mpt) * G * 1000, 2), 'size', img.shape[0])


if __name__ == '__main__':
    for k in sys.argv[1:] or sorted(os.path.basename(f)[:-4] for f in glob.glob(HERE + '/out/*.man')): shoe(k)
