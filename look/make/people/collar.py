"""The collar lies on the neck: moves the cloth of name.man out where the neck comes through. Run after cast.py, before lods.py."""
import json, struct, sys, glob, numpy as np, trimesh
SIZE = dict(P=3, N=3, T=4, U=2, col=4, ix=4, w=4)
for path in sys.argv[1:] or sorted(glob.glob('out/*.man')):
    b = bytearray(open(path, 'rb').read()); n = struct.unpack('<I', b[:4])[0]; head = json.loads(b[4:4 + n]); at = 4 + n; q = {}
    for p in head['parts']:
        c, t = p['points'], p['tris']; i = at + c * 4 * sum(SIZE.values()); q[p['name']] = (at, np.frombuffer(b, '<f4', c * 3, at).reshape(-1, 3).copy(), np.frombuffer(b, '<i4', t * 3, i).reshape(-1, 3).copy()); at = i + t * 12 + len(p['shapes']) * c * 12
    neck = np.array(head['rest'][head['bones'].index('neck')]); S, I = q['skin'][1:]; o, C, _ = q['cloth']
    keep = (np.abs(S[I].mean(1)[:, 0]) < .14) & (S[I].mean(1)[:, 1] > neck[1] - .12) & (S[I].mean(1)[:, 1] < neck[1] + .10); m = trimesh.Trimesh(S, I[keep][:, ::-1], process=False)
    near = np.where((np.abs(C[:, 0]) < .13) & (C[:, 1] > neck[1] - .055))[0]; total = 0
    for again in range(3):
        P = C[near]; at_, d, ti = trimesh.proximity.closest_point(m, P); N = m.face_normals[ti]; out = np.stack([P[:, 0] - neck[0], 0 * P[:, 0], P[:, 2] - neck[2]], 1); out /= np.linalg.norm(out, axis=1, keepdims=True) + 1e-9
        N = np.where(((N * out).sum(1) < 0)[:, None], -N, N); s = ((P - at_) * N).sum(1); by = np.where((d < .03) & (s > -.0145), np.clip(.0055 - s, 0, .02), 0)
        # equal places (seams of the picture) move alike, and neighbours a little too
        C[near] = P + N * by[:, None]; total = max(total, by.max())
    b[o:o + C.size * 4] = C.astype('<f4').tobytes(); open(path, 'wb').write(bytes(b)); print(path, 'moved', round(float(total) * 1000, 1), 'mm', int((by > 0).sum()))
