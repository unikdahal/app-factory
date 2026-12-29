"""Second half of tuck.gd: which points of the skin are under the shirt, and how far in they go."""
import glob, os, numpy as np
from scipy.spatial import cKDTree
D = '/tmp/tuck/'
def shirt(name):
    P = np.fromfile(D + name + '.cloth', '<f4').reshape(-1, 3).astype(float); T = np.fromfile(D + name + '.tris', '<i4').reshape(-1, 3)
    _, same = np.unique(np.round(P, 5), axis=0, return_inverse=True); same = same.ravel(); t = same[T]
    e = np.sort(np.concatenate([t[:, [0, 1]], t[:, [1, 2]], t[:, [2, 0]]]), 1); u, first, n = np.unique(e, axis=0, return_index=True, return_counts=True)
    raw = np.concatenate([T[:, [0, 1]], T[:, [1, 2]], T[:, [2, 0]]])[first[n == 1]]
    rim = np.concatenate([P[raw[:, 0]] * (1 - k) + P[raw[:, 1]] * k for k in (0, .33, .66)])
    a, b, c = P[T[:, 0]], P[T[:, 1]], P[T[:, 2]]; N = np.cross(b - a, c - a); L = np.linalg.norm(N, axis=1, keepdims=True); N = -N / np.maximum(L, 1e-12)
    pts, nor = [], []
    for i in range(7):
        for j in range(7 - i): u_, v_ = i / 6, j / 6; pts.append(a + (b - a) * u_ + (c - a) * v_); nor.append(N)
    return np.concatenate(pts), np.concatenate(nor), rim
for f in sorted(glob.glob(D + '*.skin')):
    part = os.path.basename(f)[:-5]; who = part.rsplit('_', 1)[0]; S = np.fromfile(f, '<f4').reshape(-1, 3).astype(float); best = None; B = np.fromfile(D + part + '.bones', '<u2').reshape(len(S), -1).copy()
    for c in ('', '_w'):
        if not os.path.exists(D + who + c + '.cloth'): continue
        P, N, rim = shirt(who + c); tree = cKDTree(P); d, i = tree.query(S); r, e = cKDTree(rim).query(S)
        side = ((S - P[i]) * N[i]).sum(1)                       # above the cloth: more than 0
        chest = (np.abs(S[:, 0]) < .165 * S[:, 1].max() / 1.7) & (S[:, 1] > .5)                 # arms go down, the neck turns: there the skin comes out by itself
        far = np.where(chest, np.clip((r - .003) * .7, 0, .022), np.clip((r - .004) * .3, 0, .006))   # nothing at the rim, most well under the shirt
        under = (d < .035) & (r > .005) & (np.abs(side) > d * .5) & (side < .008)
        move = np.where(under, np.clip(side + far, 0, .022), 0)[:, None] * -N[i]
        # Between neck and shoulder the shirt is hollow, and a long flat piece of skin lies above it like a plank.
        # So what is far under the shirt comes near to its rim: the pieces get short, and stay below.
        long = under & chest & (r > .016); way = S - rim[e]; near = rim[e] + way / np.maximum(r, 1e-6)[:, None] * .016
        _, j = tree.query(near); near = P[j] - N[j] * .008; move = np.where(long[:, None], near - S, move)
        if c == '':                                             # and it moves with the shirt, not with the neck
            CP = np.fromfile(D + who + '.cloth', '<f4').reshape(-1, 3); CB = np.fromfile(D + who + '.cbones', '<u2').reshape(len(CP), -1); assert CB.shape[1] == B.shape[1], (CB.shape, B.shape)
            _, n = cKDTree(CP).query(S + move); same = under & chest & (r > .009); B[same] = CB[n[same]]
        if best is None: best = (move, side, under, far)
        else: k = np.linalg.norm(best[0], axis=1) > np.linalg.norm(move, axis=1); best = (np.where(k[:, None], move, best[0]), side, under, far)
    move, side, under, far = best
    print(part, len(S), 'chest', int((under & (np.abs(S[:, 0]) < .2)).sum()), 'under', int(under.sum()), 'looked through', int((under & (side > -.001)).sum()), 'moved', int((np.linalg.norm(move, axis=1) > .0005).sum()), 'pulled', int(long.sum()), 'most', round(float(np.linalg.norm(move, axis=1).max()) * 1000, 1), 'mm')
    B.tofile(D + part + '.hold')
    (S + move).astype('<f4').tofile(D + part + '.new')
