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
    who = os.path.basename(f)[:-5]; S = np.fromfile(f, '<f4').reshape(-1, 3).astype(float); best = None
    for c in ('', '_w'):
        if not os.path.exists(D + who + c + '.cloth'): continue
        P, N, rim = shirt(who + c); d, i = cKDTree(P).query(S); r, _ = cKDTree(rim).query(S)
        side = ((S - P[i]) * N[i]).sum(1)                       # above the cloth: more than 0
        chest = (np.abs(S[:, 0]) < .13 * S[:, 1].max() / 1.8) & (S[:, 1] > .5)                 # arms go down, the neck turns: there the skin comes out by itself
        far = np.where(chest, np.clip((r - .003) * .7, 0, .022), np.clip((r - .004) * .3, 0, .006))   # nothing at the rim, most well under the shirt
        under = (d < .035) & (r > .005) & (np.abs(side) > d * .5) & (side < .008)
        move = np.where(under, np.clip(side + far, 0, .022), 0)[:, None] * -N[i]
        if best is None: best = (move, side, under, far)
        else: k = np.linalg.norm(best[0], axis=1) > np.linalg.norm(move, axis=1); best = (np.where(k[:, None], move, best[0]), side, under, far)
    move, side, under, far = best
    print(who, len(S), 'chest', int((under & (np.abs(S[:, 0]) < .2)).sum()), 'under', int(under.sum()), 'looked through', int((under & (side > -.001)).sum()), 'moved', int((np.linalg.norm(move, axis=1) > .0005).sum()), 'most', round(float(np.linalg.norm(move, axis=1).max()) * 1000, 1), 'mm')
    (S + move).astype('<f4').tofile(D + who + '.new')
