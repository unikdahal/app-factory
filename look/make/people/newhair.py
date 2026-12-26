"""Hair from photographs: a shell of real short hair (MakeHuman, CC0) fitted to the head, and around it the single locks that were there before, fewer of them.
python3 newhair.py picture | python3 newhair.py name [name ...]   (then: people.gd -- out hair)"""
import sys, os, json, struct
import numpy as np, cv2
HAIR = '/home/claude/src/mhsys/x/hair/'
OUT = '/home/claude/app-factory/look/people/hair_c.png'
# where each photograph lies in the one picture: x, y, width, height
SPOT = dict(short02=(0, 0, .5, .5), short04=(.5, 0, .5, .5), locks=(0, .5, .5, .25), short01=(.5, .5, .5, .5))
STYLE = dict(you='short02', bablu='short02', boy='short02', student='short02', gopi='short02', sunny='short02', neel='short02', rafi='short04', small='short04', driver='short04', uncle='short04', father='short04', coach='short04', tailor='short04', grandpa='short04')


def even(l, a, s):
    """Takes the broad light and shade out of a photograph: only the hairs stay."""
    w = cv2.GaussianBlur(a, (0, 0), s) + 1e-3; m = cv2.GaussianBlur(l * a, (0, 0), s) / w; d = l / np.maximum(m, .004)
    return np.clip(.42 * d ** .85, 0, 1)


def picture():
    W = 2048; im = np.zeros((W, W, 2), np.float32)
    for k in ('short02', 'short04', 'short01'):
        p = cv2.imread(HAIR + f'{k}/{k}_diffuse.png', -1).astype(np.float32) / 255; a = p[..., 3]; l = p[..., :3].mean(-1)
        p[1960:, 1600:] = 0
        a[1960:, :] *= (np.arange(2048) < 1500) if k != 'short01' else (np.arange(2048) > 500)
        l = even(l, a, 26); x, y, w, h = [int(v * W) for v in SPOT[k]]
        g = np.dstack([l * a, a]); g = cv2.resize(g, (w, h), interpolation=cv2.INTER_AREA); g[..., 0] /= np.maximum(g[..., 1], 1e-3); f = g[..., 1] > .02
        lum = g[..., 0].copy(); m = f.astype(np.float32)
        for s in (2, 6, 20): b = cv2.GaussianBlur(m, (0, 0), s); v = cv2.GaussianBlur(lum * m, (0, 0), s) / np.maximum(b, 1e-4); n = (m < .5) & (b > .02); lum[n] = v[n]; m[n] = 1
        im[y:y + h, x:x + w] = np.dstack([lum, g[..., 1]])
    p = cv2.imread(HAIR + 'ponytail01/ponytail01_diffuse.png', -1).astype(np.float32) / 255
    lab = cv2.connectedComponents((p[..., 3] > .24).astype(np.uint8))[1]
    for i, (x, y, w, h) in enumerate(((31, 1063, 195, 914), (926, 1019, 153, 945), (208, 1165, 176, 794), (1874, 1076, 157, 892))):
        q = p[y:y + h, x:x + w]; k = lab[y:y + h, x:x + w]; k = k == np.bincount(k[k > 0]).argmax(); a = q[..., 3] * cv2.dilate(k.astype(np.uint8), np.ones((5, 5), np.uint8)); l = even(q[..., :3].mean(-1), a, 14)
        # straighten it: every row is laid out to the same width
        g = np.zeros((512, 256, 2), np.float32)
        for r in range(512):
            s = (.035 + .965 * r / 511) * (h - 1); row = a[int(s)]; on = np.nonzero(row > .15)[0]
            if len(on) < 3: continue
            c, half = (on[0] + on[-1]) / 2, max((on[-1] - on[0]) / 2, 8) * (1.05); t = np.interp(r / 511, [0, .25, 1], [1.10, 1.05, .80]); u = (np.arange(256) - 127.5) / 118 / t
            xs = c + u * max(half, 26); f = lambda z: np.interp(xs, np.arange(w), z[int(s)], 0, 0); g[r] = np.stack([f(l), f(a)], 1)
        # it gets thinner hair by hair
        rng = np.random.default_rng(i); fade = cv2.GaussianBlur(np.repeat(rng.random((1, 256)), 512, 0).astype(np.float32), (0, 0), 1.2); fade = (fade - fade.min()) / np.ptp(fade); v = np.linspace(0, 1, 512)[:, None]
        g[..., 1] *= np.clip((1.12 + .25 * fade - v * (.72 + .5 * (1 - fade))) * 5 - 1.1, 0, 1)
        X, Y, Wd, Hd = [int(t_ * W) for t_ in SPOT['locks']]; im[Y:Y + Hd, X + i * Wd // 4:X + (i + 1) * Wd // 4] = g
    l, a = (np.clip(im, 0, 1) * 255 + .5).astype(np.uint8).transpose(2, 0, 1); cv2.imwrite(OUT, np.dstack([l, l, l, a])); cv2.imwrite('/tmp/hairpic.jpg', cv2.resize(np.dstack([l * (a > 90)] * 3), (1000, 1000), interpolation=cv2.INTER_AREA)); print('picture', a.mean())


SIZE = dict(P=3, N=3, T=4, U=2, col=4, ix=4, w=4); ORDER = ('P', 'N', 'T', 'U', 'col', 'ix', 'w')


def read(path):
    b = open(path, 'rb').read(); n = struct.unpack_from('<I', b)[0]; head = json.loads(b[4:4 + n]); at = 4 + n; parts = []
    for p in head['parts']:
        c, t = p['points'], p['tris']; q = dict(name=p['name'])
        for k in ORDER: q[k] = np.frombuffer(b, '<i4' if k == 'ix' else '<f4', c * SIZE[k], at).reshape(-1, SIZE[k]).copy(); at += c * 4 * SIZE[k]
        q['I'] = np.frombuffer(b, '<i4', t * 3, at).reshape(-1, 3).copy(); at += t * 12; q['sh'] = {k: np.frombuffer(b, '<f4', c * 3, at + i * c * 12) for i, k in enumerate(p['shapes'])}; at += len(p['shapes']) * c * 12; parts.append(q)
    return head, parts


def write(path, head, parts):
    head = dict(head, parts=[dict(name=q['name'], points=len(q['P']), tris=len(q['I']), shapes=list(q['sh'])) for q in parts]); j = json.dumps(head).encode()
    with open(path, 'wb') as f:
        f.write(struct.pack('<I', len(j)) + j)
        for q in parts:
            for k in ORDER: f.write(np.ascontiguousarray(q[k]).astype('<i4' if k == 'ix' else '<f4').tobytes())
            f.write(np.ascontiguousarray(q['I']).astype('<i4').tobytes())
            for k in q['sh']: f.write(q['sh'][k].astype('<f4').tobytes())


def one(w):
    head, parts = read(f'bak4/{w}.man'); h = [q for q in parts if q['name'] == 'hair'][0]; skin = [q for q in parts if q['name'] == 'skin'][0]; cap = head.get('cap', 0)
    sx, sy, sw, sh_ = SPOT['locks']; U = h['U'].copy(); root = 1 - np.clip(U[:, 1:], 0, 1); h["U"] = np.stack([sx + U[:, 0] * sw, sy + (1 - U[:, 1]) * sh_], 1)
    # r how light, g 0 at the root and 1 at the tip, b 1 on the shell
    h['col'] = np.concatenate([h['col'][:, :1], np.clip(1 - U[:, 1:], 0, 1), np.zeros_like(root), np.ones_like(root)], 1)
    if w in STYLE:
        from export import tris, tangents, G, cKDTree, smooth_all, Person, HumanService, cos, bpy
        from cast import P_, HEAD
        k = STYLE[w]; spec = P_[w][0]; s = Person(dict(spec, tex=256, details={**HEAD, **spec['details']})); o = HumanService.add_mhclo_asset(HAIR + f'{k}/{k}.mhclo', s.h, asset_type='Hair', subdiv_levels=0, material_type='MAKESKIN', set_up_rigging=False)
        smooth_all(o); vi, P, N, Uv, I = tris(o); body = s.co[list(s.body)]; hd = skin['P']; P, N = G(P), G(N); I = I[:, ::-1]
        # it lies close on the head: no closer than two millimetres, and not farther than short hair stands
        t = cKDTree(hd); d, i = t.query(P); n = skin['N'][i]; over = ((P - hd[i]) * n).sum(1); mid = hd[(hd[:, 1] > head['top'] - .16)].mean(0); out = P - mid; out /= np.linalg.norm(out, axis=1, keepdims=True)
        want = np.clip(over, .0026, .017 if k == 'short02' else .011); P = P + n * (want - over)[:, None]
        N = N * .6 + out * .4; N /= np.linalg.norm(N, axis=1, keepdims=True)
        x, y, ww, hh = SPOT[k]; Uv = np.stack([x + Uv[:, 0] * ww, y + (1 - Uv[:, 1]) * hh], 1); m = len(P); print(w, k, 'shell', m, len(I), 'over', np.percentile(over, [5, 50, 95]).round(4))
        T = tangents(P, N, np.stack([Uv[:, 0], 1 - Uv[:, 1]], 1), I[:, ::-1]); ix = np.zeros((m, 4), np.int32); ix[:, 0] = 4; wt = np.zeros((m, 4), np.float32); wt[:, 0] = 1
        # where the hair line runs: below it the shell gets thin, hair by hair
        import photoskin as ph; q = ph.S(); q.spec, q.eye, q.neck, q.H, q.chin = spec, s.j['l-eye'], s.j['neck'], s.H, s.chin; g_ = np.stack([P[:, 0], -P[:, 2], P[:, 1]], 1)
        face = g_[:, 1] < s.j['l-eye'][1] + .075; z_ = (g_[:, 2] - s.chin) / s.H; X_ = np.abs(g_[:, 0])
        edge = np.interp(X_, [0, .02, .035, .048, .056, .064, .074], [.835, .845, .835, .795, .70, .55, .34]); line = np.where(face, np.clip((z_ - edge) / .115 + .5, 0, 1), 1.)
        shell = dict(P=P, N=N, T=T, U=Uv, col=np.concatenate([np.tile([[.62, 1.]], (m, 1)), (.25 + .75 * line)[:, None], np.ones((m, 1))], 1), ix=ix, w=wt)
        # of the single locks only those stay that break the outline
        J = h['I'][cap:].reshape(-1, 2, 3); lock = J.reshape(len(J), 6); par = np.arange(len(h['P']))
        def f(a):
            while par[a] != a: par[a] = par[par[a]]; a = par[a]
            return a
        for q in h['I'][cap:]: r = f(q[0]); par[f(q[1])] = r; par[f(q[2])] = r
        ids = np.array([f(q[0]) for q in h['I'][cap:]]); uq = np.unique(ids); rng = np.random.default_rng(4); keep = set(rng.permutation(uq)[:int(len(uq) * (.42 if k == 'short02' else .03))].tolist()); K = h['I'][cap:][np.array([a in keep for a in ids])]
        used, inv = np.unique(K, return_inverse=True); new = {}
        for a in ORDER: new[a] = np.concatenate([shell[a].astype(np.float32 if a != 'ix' else np.int32), h[a][used]])
        new['I'] = np.concatenate([I, inv.reshape(-1, 3) + m]); h.update(new); head['cap'] = len(I)
    write(f'out/{w}.man', head, parts)


if __name__ == '__main__':
    if sys.argv[1] == 'picture': picture()
    else: one(sys.argv[1])
