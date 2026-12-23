"""Lighter versions of every part, for people far away. Reads name.man, writes name.lod."""
import json, struct, sys, glob, numpy as np, meshoptimizer as mo
SIZE = dict(P=3, N=3, T=4, U=2, col=4, ix=4, w=4)
for path in sys.argv[1:] or sorted(glob.glob('out/*.man')):
    b = open(path, 'rb').read(); n = struct.unpack('<I', b[:4])[0]; head = json.loads(b[4:4 + n]); at = 4 + n; out = b''; said = []
    for p in head['parts']:
        c, t = p['points'], p['tris']; P = np.frombuffer(b, '<f4', c * 3, at).reshape(-1, 3).copy(); at += c * 4 * sum(SIZE.values()); I = np.frombuffer(b, '<i4', t * 3, at).astype(np.uint32).copy(); at += t * 12 + len(p['shapes']) * c * 12
        levels = []; size = float((P.max(0) - P.min(0)).max())
        if p['name'] not in ('shade', 'lashes'):
            for part in ((.5, .2, .08) if p['name'] != 'hair' else (.6, .35)):
                if p['name'] == 'hair':                                     # fewer locks, not thinner ones
                    cap = head.get('cap', 0) * 3; q = I[cap:].reshape(-1, 6); rng = np.random.default_rng(1); J = np.concatenate([I[:cap], q[np.sort(rng.permutation(len(q))[:int(len(q) * part)])].ravel()]); err = .004 / part
                else:
                    d = np.zeros_like(I); e = np.zeros(1, np.float32); k = mo.simplify(d, I, P, target_index_count=int(len(I) * part) // 3 * 3, target_error=.08, result_error=e); J = d[:k]; err = max(float(e[0]) * size, .0008)
                if len(J) < len(I if not levels else levels[-1][1]) * .92: levels.append((max(err, (levels[-1][0] * 1.6) if levels else 0), J.astype(np.int32)))
        out += struct.pack('<I', len(levels))
        for e, J in levels: out += struct.pack('<fI', e, len(J)) + J.tobytes(); said.append('%s %d %.4f' % (p['name'], len(J) // 3, e))
    assert at == len(b), (at, len(b)); open(path[:-4] + '.lod', 'wb').write(out); print(path, said)
