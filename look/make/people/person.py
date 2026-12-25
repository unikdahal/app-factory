"""Builds one dressed person: body, painted skin, eyes, hair made of strands, draped clothes, shoes."""
from base import *
from paint import *
import bmesh, random
from scipy.spatial import cKDTree
V = mathutils.Vector
MASKS = '/home/claude/engine/mpfb2/src/mpfb/data/textures/'

def cos(o):
    a = np.zeros(len(o.data.vertices) * 3, np.float32); o.data.vertices.foreach_get('co', a); return a.reshape(-1, 3)
def group(o, n):
    i = o.vertex_groups[n].index
    return np.array([v.index for v in o.data.vertices if any(g.group == i and g.weight > .01 for g in v.groups)])
def only(o):
    bpy.ops.object.select_all(action='DESELECT'); o.select_set(True); bpy.context.view_layer.objects.active = o
def part(src, faces, name):
    """A copy of some faces of an object, as its own object with the same weights."""
    o = src.copy(); o.data = src.data.copy(); o.name = name; bpy.context.collection.objects.link(o)
    for m in list(o.modifiers):
        o.modifiers.remove(m)
    bm = bmesh.new(); bm.from_mesh(o.data); bm.faces.ensure_lookup_table()
    keep = set(int(f) for f in faces)
    bmesh.ops.delete(bm, geom=[f for f in bm.faces if f.index not in keep], context='FACES')
    bm.to_mesh(o.data); bm.free(); o.data.materials.clear(); return o
def image(arr, name, data=False):
    h, w = arr.shape[:2]; a = np.ones((h, w, 4), np.float32); a[..., :arr.shape[2]] = arr
    im = bpy.data.images.new(name, w, h, alpha=True, float_buffer=False)
    if data: im.colorspace_settings.name = 'Non-Color'
    im.alpha_mode = 'CHANNEL_PACKED'; im.pixels.foreach_set(a[::-1].ravel()); im.update(); return im
def material(o, name, colour, normal=None, rough=.6, sss=0, alpha=False, bump=1.0, two=False):
    m = bpy.data.materials.new(name); m.use_nodes = True; t = m.node_tree; b = t.nodes['Principled BSDF']
    b.inputs['Roughness'].default_value = rough
    if isinstance(colour, bpy.types.Image):
        i = t.nodes.new('ShaderNodeTexImage'); i.image = colour; t.links.new(i.outputs[0], b.inputs['Base Color'])
        if alpha: t.links.new(i.outputs[1], b.inputs['Alpha'])
    else: b.inputs['Base Color'].default_value = (*colour, 1)
    if normal:
        i = t.nodes.new('ShaderNodeTexImage'); i.image = normal; n = t.nodes.new('ShaderNodeNormalMap'); n.inputs[0].default_value = bump
        t.links.new(i.outputs[0], n.inputs[1]); t.links.new(n.outputs[0], b.inputs['Normal'])
    if sss:
        b.inputs['Subsurface Weight'].default_value = sss; b.inputs['Subsurface Radius'].default_value = (.008, .003, .0015); b.inputs['Subsurface Scale'].default_value = 1
    o.data.materials.clear(); o.data.materials.append(m); return m

class Person:
    def __init__(s, spec):
        s.spec = spec; s.rng = np.random.default_rng(spec.get('seed', 1)); s.size = spec.get('tex', 2048)
        h = human(spec['body'], spec.get('details', {})); TargetService.bake_targets(h); s.h = h; h.name = 'human'
        for m in list(h.modifiers): h.modifiers.remove(m)
        s.co = cos(h); s.rig = HumanService.add_builtin_rig(h, 'game_engine')
        J = lambda n: s.co[group(h, 'joint-' + n)].mean(0)
        s.j = {n: J(n) for n in ['l-eye', 'r-eye', 'head', 'neck', 'l-shoulder', 'l-elbow', 'l-hand', 'l-upper-leg', 'l-knee', 'l-ankle', 'jaw', 'pelvis', 'spine-2', 'spine-1']}
        body = group(h, 'body'); s.top = s.co[body][:, 2].max(); s.body = set(body.tolist())
        s.chin = s.j['jaw'][2]; s.H = s.top - s.chin                      # height of the head
        s.fc = np.array([s.co[list(p.vertices)].mean(0) for p in h.data.polygons])
        s.fg = np.array([p.vertices[0] in s.body for p in h.data.polygons])
        tights = set(group(h, 'helper-tights').tolist()); s.ft = np.array([p.vertices[0] in tights for p in h.data.polygons])

    # ---- skin -------------------------------------------------------------
    def skin(s):
        c = s.fc; sh, el = s.j['l-shoulder'], s.j['l-elbow']
        ax = np.abs(c[:, 0]); arm = (ax > sh[0] + .55 * (el[0] - sh[0])) | s.on_arm(c); neck = (c[:, 2] > s.j['neck'][2] - .13) & (ax < .16)
        o = part(s.h, np.nonzero(s.fg & (arm & (c[:, 2] > .6) | neck))[0], 'skin'); s.skin_o = o
        me = o.data; me.uv_layers[0].name = 'old'; new = me.uv_layers.new(name='UV'); me.uv_layers.active = new; new.active_render = True
        n = len(me.loops); ou = np.zeros(n * 2, np.float32); me.uv_layers['old'].data.foreach_get('uv', ou); ou = ou.reshape(-1, 2); uv = ou.copy()
        # one fixed layout for everybody: the face gets the upper half
        fo = np.repeat(np.array([ou[p.loop_start:p.loop_start + p.loop_total].mean(0) for p in me.polygons]), [p.loop_total for p in me.polygons], 0); u, v = fo.T
        def put(sel, x, y, w, turn=False, high=None):
            q = ou[sel]; lo, hi = q.min(0), q.max(0); r = q - lo; d = hi - lo
            if turn: r = np.stack([r[:, 1], d[0] - r[:, 0]], 1); d = d[::-1]
            if high: w = min(w, high * d[0] / d[1])
            uv[sel] = np.array([x, y]) + r * w / d[0]; print('ISLAND', x, y, w, round(w / d[0] * d[1], 3), int(sel.sum()))
        head = (u > .64) & (v > .15) & (v < .83); ear = (u < .16) & (v > .54) & (v < .64); mouth = (u > .75) & (v < .15)
        hl, hr = (u > .36) & (u < .56) & (v < .2), (u >= .56) & (u < .76) & (v < .2); torso = (u < .64) & (v > .64); fx = np.repeat(np.array([np.mean([me.vertices[k].co.x for k in p.vertices]) for p in me.polygons]), [p.loop_total for p in me.polygons]); al, ar = torso & (fx > .2) , torso & (fx < -.2)
        put(head, .004, .47, .992, True); put(hl, .004, .218, .235, high=.245); put(hr, .245, .218, .235, high=.245); put(al, .004, .004, .23, high=.205); put(ar, .245, .004, .23, high=.205)
        put(ear, .50, .29, .27); put(mouth, .80, .32, .17); put(torso & ~al & ~ar, .50, .01, .49)
        rest = ~(head | ear | mouth | hl | hr | torso); uv[rest] = (.25, .50); print('REST', int(rest.sum()))
        me.uv_layers['UV'].data.foreach_set('uv', uv.ravel())
        s.paint_skin(o)
        for a in ('old',): me.uv_layers.remove(me.uv_layers[a])
        return o

    def paint_skin(s, o):
        me = o.data; me.calc_loop_triangles(); T = np.array([t.loops[:] for t in me.loop_triangles]); VI = np.array([t.vertices[:] for t in me.loop_triangles])
        uv = np.zeros(len(me.loops) * 2, np.float32); me.uv_layers['UV'].data.foreach_get('uv', uv); uv = uv.reshape(-1, 2)
        ou = np.zeros(len(me.loops) * 2, np.float32); me.uv_layers['old'].data.foreach_get('uv', ou); ou = ou.reshape(-1, 2)
        P = cos(o); N = np.zeros(len(P) * 3, np.float32); me.vertices.foreach_get('normal', N); N = N.reshape(-1, 3)
        W = s.size; val = np.concatenate([P[VI], N[VI], ou[T]], 2); M, mask = raster(uv[T], val, W, W)
        P, N, O = M[..., :3], M[..., 3:6], M[..., 6:8]; s.P, s.mask = P, mask
        sample = lambda f: cv2.remap(cv2.imread(MASKS + f, 0).astype(np.float32) / 255, O[..., 0] * 1024 * (cv2.imread(MASKS + f, 0).shape[1] / 1024), (1 - O[..., 1]) * cv2.imread(MASKS + f, 0).shape[0], cv2.INTER_LINEAR)
        lips, ears = sample('mpfb_lips.jpg'), sample('mpfb_ears.jpg'); nails = sample('mpfb_fingernails.jpg'); lids = sample('mpfb_eyelids.jpg')
        sp = s.spec; base = np.array(sp.get('skin', (.60, .425, .315)), np.float32)       # sRGB / 255
        H, chin, e = s.H, s.chin, s.j['l-eye']; X = np.abs(P[..., 0]); Q = np.dstack([X, P[..., 1], P[..., 2]]); z = P[..., 2]; front = ss(-.02, -.09, P[..., 1])
        n1, n2, n3 = noise(P, 14, 3), noise(P, 60, 4), noise(P + 3, 220, 3)
        col = np.ones(P.shape, np.float32) * base; col *= (1 + (n1 - .5) * .22 + (n2 - .5) * .16 + (n3 - .5) * .10)[..., None]
        red = np.array([1.07, .95, .93]); dark = np.array([.72, .66, .64]); pale = np.array([1.10, 1.09, 1.06])
        nose = np.array([0, P[(X < .012) & (z > chin + .3 * H) & (z < e[2]) & (mask > 0)][:, 1].min(), 0]); ntip = np.array([0, nose[1], chin + .345 * H]); s.ntip = ntip
        T2 = lambda t, w, a: col * (1 + (t - 1) * (np.clip(w, 0, 1) * a)[..., None])
        col = T2(red, ball(Q, (.040, e[1] + .0, e[2] - .038), (.034, .05, .030)), 1.0)             # cheeks
        col = T2(red, ball(P, ntip, .024), 1.1); col = T2(red, ears, .8)
        col = T2(dark, ball(Q, (e[0] + .002, e[1] - .012, e[2] - .003), (.030, .03, .021)), .75)  # around the eyes
        col = T2(dark, ball(Q, (e[0] - .010, e[1] - .012, e[2] - .012), (.018, .03, .009)), .55)
        col = T2(dark, ball(Q, (.021, ntip[1] + .022, ntip[2] - .010), (.010, .02, .012)), .5)     # beside the nose
        col = T2(pale, ball(P, (0, ntip[1] + .012, e[2] + .040), (.05, .06, .035)), .8)              # forehead
        col = T2(pale, ball(P, (0, ntip[1], (ntip[2] + e[2]) / 2), (.008, .03, .024)), .8)
        knuck = noise(P, 90, 2); hand = ss(s.j['l-hand'][0] - .02, s.j['l-hand'][0] + .02, X)
        col = T2(pale * [1.12, 1.0, .96], hand * ss(.25, .7, -N[..., 2] * .6 - N[..., 1] * .2 + .1), .6)
        col = T2(dark, ss(.45, .8, knuck) * hand, .06)
        lip = np.array(sp.get('lips', (.52, .30, .265)), np.float32); col = mix(col, lip * (1 + (noise(P * [3, 1, .4], 260, 2) - .5) * .35)[..., None], np.clip(lips * 1.05, 0, 1) * .88)
        col = mix(col, base * [1.32, 1.22, 1.22], np.clip(nails, 0, 1) * .75)
        # fine height: pores, creases of the lips, little lines of the skin
        pores = cells(P, 520); hgt = ss(0, .55, pores) * .5 + n3 * .55 + noise(P * [1, 1, 3], 420, 2) * .35
        hgt = hgt * (1 - lips) + lips * noise(P * [4, 1, .5], 330, 2) * 1.3
        # beard shade
        beard = sp.get('beard', 0); jawl = ss(.52, .30, (z - chin) / H) * front * ss(.115, .06, np.abs(P[..., 1] - (e[1] + .02))) * (1 - lips)
        jawl *= 1 - ball(P, ntip, .024); under = ss(chin - .055, chin - .01, z); jawl = np.clip(jawl * under, 0, 1)
        if beard:
            # A grey man has a grey beard, and it ends in one line under the cheek.
            own = np.array(sp['hair'], float) * .62 + .02 if sp.get('hair') else np.array([.10, .085, .08]); jawl = jawl * ss(.50, .43, (z - chin) / H + .10 * ss(.045, .0, np.abs(P[..., 0])))
            col = mix(col, own, jawl * beard * (.35 + .65 * ss(.35, .75, noise(P, 900, 2))))
        # the mouth is dark red inside
        W_ = col.shape[0]; my, mx = slice(int(W_ * .54), int(W_ * .70)), slice(int(W_ * .79), int(W_ * .985)); col[my, mx] = np.where((np.abs(P[my, mx][..., 0]) < .045)[..., None] & (P[my, mx][..., 1] < s.j['neck'][1] - .01)[..., None], np.array([.36, .115, .10]) * (.8 + .4 * n2[my, mx])[..., None], col[my, mx])      # only the mouth, not the neck that lies beside it in the picture
        # scalp under the hair
        s.hairw = s.hairline(P); black = np.array(sp.get('hair', (.035, .028, .025)), np.float32)
        # short fine hairs grow out of the edge, so the hair doesn't end like a cut piece of paper
        streak = ss(.40, .62, noise(P * [1, 1, .14], 1000, 2)) * .7 + .3 * ss(.3, .7, noise(P, 500, 2))
        col = mix(col, black * .85 + col * .15, np.clip(s.hairline(P, 1, .060) * (.25 + .75 * streak) * .80, 0, 1) * sp.get('hair_amount', 1))
        col = mix(col, black, np.clip(s.hairw * 1.25 - .25 * noise(P, 800, 2), 0, 1) * sp.get('hair_amount', 1))
        col = np.clip(col, 0, 1); up = 2 if W < 2048 else 1
        col = s.brows(col, black, P, N, mask, hgt)
        s.skin_c = bleed(col, mask); s.skin_n = bleed(normal_map(bleed(hgt, mask), 1.5 * W / 2048), mask)
        s.im_c = image(s.skin_c, 'skin_c'); s.im_n = image(s.skin_n * .5 + .5, 'skin_n', True)
        material(o, 'skin', s.im_c, s.im_n, .56, sss=.30, bump=.45)

    def hairline(s, P, rough=1, below=0.):
        """1 where hair grows on the head, falling softly to 0 at the hair line."""
        H, c, e = s.H, s.chin, s.j['l-eye']; X = np.abs(P[..., 0]); z = (P[..., 2] - c) / H; y = P[..., 1]
        hx = s.half = getattr(s, 'half', .073); yf, yb = e[1], s.j['neck'][1] + .07
        t = np.clip((y - yf) / (yb - yf), 0, 1)                                              # 0 at the face, 1 at the back
        line = np.interp(t, [0, .10, .22, .30, .36, .44, .62, .80, 1], [.850, .835, .74, .50, .34, .45, .30, .13, .08])
        low = s.spec.get('hairlow', 0)
        if low: arc = np.interp(X, [0, .022, .040, .052, .061, .070], [.855, .843, .805, .755, .68, .56]) - low; line = arc + (line - arc) * ss(.24, .40, t)      # one round line from ear to ear
        line = line - .035 * (1 - min(1, low * 18)) * ss(.028, 0, X) * (t < .2) + .02 * (low == 0) * ss(.03, .055, X) * (t < .2)
        w = ss(line - .02 - below, line + .035 - below * .4, z + (noise(P, 260, 2) - .5) * .045 * rough)
        return w * ss(hx * 1.17, hx * 1.06, X)                                                # nothing grows on the ears

    def brows(s, col, black, P, N, mask, hgt):
        """Every hair of the eyebrows drawn as its own stroke, following the bone above the eye."""
        e = s.j['l-eye']; ys, xs = np.nonzero((mask > 0) & (P[..., 1] < e[1] + .035) & (np.abs(P[..., 2] - e[2] - .02) < .03)); pts = P[ys, xs]; tree = cKDTree(pts)
        k = s.spec.get('brow', 1.0); G = 2; lay = np.zeros((col.shape[0] * G, col.shape[1] * G), np.uint8); r = s.rng
        def at(p):
            d, ix = tree.query(p, k=6); w = 1 / (d + 1e-5); w /= w.sum(); return np.array([(xs[ix] * w).sum(), (ys[ix] * w).sum()]) * G + G / 2
        ycache = tree.query((0, -1, e[2]))[0]
        for side in (1, -1):
            for i in range(int(230 * k)):
                t = r.random() ** .9; th = (.0036 * (1 - .8 * t ** 1.5) + .0007) * (.65 + .35 * k)
                x = e[0] - .0150 + .043 * t; zc = e[2] + .0178 + .0052 * math.sin(min(t, .68) / .68 * math.pi * .5) - .0062 * max(0, t - .62) / .38
                off = np.clip(r.normal(0, .5), -1, 1) * th; ang = np.interp(t, [0, .2, .55, 1], [1.15, .55, .10, -.30]) + r.normal(0, .12) - off / th * .35
                L0 = .0068 * (.7 + .5 * r.random()) * (1 - .35 * t); pl = []
                for q in np.linspace(0, 1, 5):
                    a = ang - .3 * q; X, Z = side * (x + math.cos(a) * L0 * q), zc + off + math.sin(a) * L0 * q
                    y = e[1] - .02
                    for _ in range(3):
                        d, ix = tree.query((X, y, Z)); y = pts[ix][1]
                    pl.append(at((X, y, Z)))
                pl = np.array(pl)
                if np.abs(np.diff(pl, axis=0)).max() < 40: cv2.polylines(lay, [(pl * 16).astype(np.int32)], False, int(120 + 110 * r.random()), 1, cv2.LINE_AA, 4)
        lay = cv2.resize(lay, col.shape[1::-1], interpolation=cv2.INTER_AREA).astype(np.float32) / 255; g = s.size / 2048
        a = np.clip(cv2.GaussianBlur(lay, (0, 0), .45) * 1.35 + cv2.GaussianBlur(lay, (0, 0), 4 * g) * .55, 0, .93); hgt += a * .25; return mix(col, black * 1.25, a)

    # ---- eyes -------------------------------------------------------------
    def eyes(s):
        o = HumanService.add_mhclo_asset(MH + '/eyes/high-poly/high-poly.mhclo', s.h, asset_type='Eyes', subdiv_levels=0, material_type='MAKESKIN', set_up_rigging=False)
        o.name = 'eyes'; im = cv2.imread(MH + '/eyes/materials/brown_eye.png', cv2.IMREAD_UNCHANGED).astype(np.float32) / 255; al = im[..., 3]; im = im[..., 2::-1].copy()
        bm = bmesh.new(); bm.from_mesh(o.data); L0 = bm.loops.layers.uv.active; n = im.shape[0]
        clear = [f for f in bm.faces if al[int((1 - sum(l[L0].uv[1] for l in f.loops) / len(f.loops)) * n) % n, int(sum(l[L0].uv[0] for l in f.loops) / len(f.loops) * n) % n] < .5]
        print('EYE', len(bm.faces), 'clear', len(clear)); bmesh.ops.delete(bm, geom=clear, context='FACES'); bm.to_mesh(o.data); bm.free()
        sat = im.max(2) - im.min(2); ir = ss(.10, .22, sat)[..., None]; im = np.clip(im * np.array([.90, .875, .85]) * (1 - ir) + ir * (im.mean(2, keepdims=True) * np.array([1.05, .68, .42])), 0, 1); s.eyes_o = o; s.eye_c = im; cv2.imwrite('out/eye.jpg', im[..., ::-1] * 255)
        material(o, 'eye', image(im.copy(), 'eye_c'), None, .06); return o

    def lashes(s):
        h = s.h; idx = set(np.concatenate([group(h, 'helper-%s-eyelashes-%d' % (a, b)) for a in 'lr' for b in (1, 2)]).tolist())
        o = part(h, [p.index for p in h.data.polygons if p.vertices[0] in idx], 'lashes'); me = o.data; P = cos(o)
        # along = place around the eye, out = 0 at the lid, 1 at the tip
        body = P * 0; tree = cKDTree(s.co[list(s.body)]); d = tree.query(P)[0]; uvl = me.uv_layers[0].data; W = 256
        lid = np.array(s.co[list(s.body)])[tree.query(P)[1]]; up = P[:, 2] > s.j['l-eye'][2] - .001; wing = ss(s.j['l-eye'][0] + .004, s.j['l-eye'][0] + .017, np.abs(P[:, 0])); Q = lid + (P - lid) * np.where(up, .72 - .34 * wing, .8)[:, None]      # short lashes, and no black wing at the outer corner
        for p in me.polygons:
            for i in p.loop_indices:
                v = me.loops[i].vertex_index; low = P[v][2] < s.j['l-eye'][2] - .001; uvl[i].uv = (abs(P[v][0]) * (7 if low else 14), min(1, d[v] / (.0030 if low else .0065)))
        im = np.zeros((W, W), np.uint8); r = s.rng
        for i in range(34):
            x = r.random() * W; ln = W * (.55 + .4 * r.random()); dx = r.normal(6, 9)
            for ox in (-W, 0, W): cv2.line(im, (int((x + ox) * 16), W * 16), (int((x + ox + dx) * 16), int((W - ln) * 16)), 235, 2, cv2.LINE_AA, 4)
        a = im.astype(np.float32) / 255; s.lash_c = np.dstack([np.full((W, W, 3), .015, np.float32), a])
        [setattr(v, 'co', tuple(map(float, Q[v.index]))) for v in me.vertices]; print('LASH', len(me.polygons), d.min(), d.max()); material(o, 'lash', image(s.lash_c, 'lash_c'), None, .7, alpha=True); s.lash_o = o; return o

    # ---- hair -------------------------------------------------------------
    def strands(s):
        """A picture with four locks of hair side by side: colour, see-through, and light along the hair."""
        W, H = 1024, 512; a = np.zeros((H, W), np.uint8); lum = np.zeros((H, W), np.uint8); r = np.random.default_rng(5)
        for lock in range(4):
            cx = W * (lock + .5) / 4
            for i in range([75, 60, 46, 30][lock]):
                x0 = cx + np.clip(r.normal(0, .42), -.95, .95) * W * .105; end = H * (.02 + .5 * r.random() ** 1.5 + .22 * (abs(x0 - cx) / (W * .105))); bend = r.normal(0, 9); tip = (cx - x0) * .35
                q = np.linspace(0, 1, 9); pl = np.stack([x0 + bend * np.sin(q * 2.6) + tip * q ** 2, H - q * (H - end)], 1)
                g = int(70 + 185 * r.random()); 
                for k in range(8):
                    w = 3 if k < 5 else (2 if k < 7 else 1); seg = [(pl[k:k + 2] * 16).astype(np.int32)]
                    cv2.polylines(lum, seg, False, g, w, cv2.LINE_AA, 4); cv2.polylines(a, seg, False, 255, w, cv2.LINE_AA, 4)
        s.hair_a = a.astype(np.float32) / 255; s.hair_l = lum.astype(np.float32) / 255
        c = np.array(s.spec.get('hair', (.06, .045, .038)), np.float32) * 1.0; k_ = float(ss(.12, .35, c.mean())); c = c[None, None] * ((.55 + .28 * k_) + (.95 - .50 * k_) * s.hair_l)[..., None]; return np.dstack([c, s.hair_a])

    def hair(s, style):
        """Hair cards rooted on the scalp and combed: each is a narrow strip with a lock of hair on it."""
        h = s.h; P = s.co; r = s.rng; c, H, e = s.chin, s.H, s.j['l-eye']; me = h.data
        tri = []; 
        for p in me.polygons:
            v = p.vertices
            if v[0] in s.body and s.fc[p.index][2] > c + .05 * H: tri += [(v[0], v[1], v[2]), (v[0], v[2], v[3])] if len(v) == 4 else [tuple(v)]
        tri = np.array(tri); A, B, C = P[tri[:, 0]], P[tri[:, 1]], P[tri[:, 2]]; nr = np.cross(B - A, C - A); ar = np.linalg.norm(nr, axis=1) / 2
        VN = np.zeros_like(P); me.vertices.foreach_get('normal', VN.ravel()) if False else None
        vn = np.array([v.normal[:] for v in me.vertices], np.float32); tree = cKDTree(P[np.unique(tri)]); ti = np.unique(tri)
        verts, faces, uvs, nor, shade = [], [], [], [], []
        mid = np.array([0, (e[1] + s.j['neck'][1] + .07) / 2 + .01, c + .62 * H]); crown = np.array(style.get('crown', (.012, .055, 1.0))); crown = np.array([crown[0], mid[1] + crown[1], c + H * crown[2]])
        N = style['count']; pick = r.choice(len(tri), N * 6, p=ar / ar.sum()); done = 0; roots = []
        for i in pick:
            u, v = r.random(2); 
            if u + v > 1: u, v = 1 - u, 1 - v
            p = A[i] + u * (B[i] - A[i]) + v * (C[i] - A[i]); w = float(s.hairline(p[None])[0])
            if w < .45 or r.random() > w: continue
            if abs(p[0]) > s.half * .985 and (p[2] - c) / H < .66 and p[1] > e[1] + .045 and p[1] < e[1] + .105: continue      # not through the ear
            n = vn[tri[i, 0]] * (1 - u - v) + vn[tri[i, 1]] * u + vn[tri[i, 2]] * v; n = n / np.linalg.norm(n); roots.append((p, n))
            if len(roots) >= N: break
        roots.sort(key=lambda q: q[0][2])                                                  # low hairs first, so the top lies over them
        s.head_tri = tri; s.capw = s.hairline(P, 0 if style.get('tied') else 1)
        if style.get('tied'): s.tied(style, roots, tree, ti, vn, P, mid, (verts, faces, uvs, nor, shade)); roots = []
        if not style.get('tied'):
            # Two layers: a closed one like shorn hair, over it the locks, and on top some large soft ones that give the outline.
            s.cap(vn, P, mid, (verts, faces, uvs, nor, shade), .0055)
            hi = [q for q in roots if (q[0][2] - c) / H > .66]; big = [hi[int(k)] for k in r.choice(len(hi), min(len(hi), style.get('big', 70)), replace=False)] if hi else []
            roots = [(p, n, 0) for p, n in roots] + [(p, n, 1) for p, n in sorted(big, key=lambda q: q[0][2])]
        for p, n, huge in roots:
            zz = (p[2] - c) / H; top = float(ss(.72, .92, zz)); front = float(ss(mid[1] + .01, e[1] - .0, p[1])); side = 1 if p[0] > 0 else -1
            away = p - crown; away -= n * away @ n; away /= np.linalg.norm(away) + 1e-6
            comb = np.array(style.get('comb', (-.55, -.75, 0.))); comb = comb - n * (comb @ n); comb /= np.linalg.norm(comb) + 1e-6
            down = np.array([0, .25, -1.]); down -= n * (down @ n); down /= np.linalg.norm(down) + 1e-6
            d = away * (1 - top) * .4 + down * (1 - top) + top * (comb * (.35 + .65 * front) + away * (1 - front) * .8); d += r.normal(0, style.get('mess', .22), 3); d -= n * (d @ n); d /= np.linalg.norm(d)
            L0 = np.interp(zz, [.15, .45, .70, .88, 1.0], style['length']) * (.75 + .5 * r.random()); lift = np.interp(zz, [.4, .7, .95], style['lift']) * (.6 + .8 * r.random()) + style.get('quiff', 0) * front * top
            L0 *= 1 + .35 * huge; lift *= 1 + .25 * huge; wd = style.get('width', .011) * (.75 + .5 * r.random()) * (.65 + .35 * min(1, L0 / .03)) * (1 + .75 * huge); K = 5 if huge else 4 if L0 > .03 else 3; q = p - n * .0015; dirv = d * math.cos(lift) + n * math.sin(lift); lock = int(r.integers(0, 4)); line = []
            for k in range(K):
                line.append(q.copy()); dirv = dirv + np.array([0, 0, -style.get('fall', .30)]) * (k + 1) / K - n * lift * style.get('hug', .75) * (k + .5) / K; dirv /= np.linalg.norm(dirv); q = q + dirv * L0 / (K - 1)
                dd, ix = tree.query(q); g = ti[ix]; under = (q - P[g]) @ vn[g]
                if under < .0025: q = q + vn[g] * (.0025 - under + .001 * r.random())
            tw = r.normal(0, .25); b0 = len(verts); sh = r.uniform(.75, 1.25)
            for k, q in enumerate(line):
                t = line[min(k + 1, K - 1)] - line[max(k - 1, 0)]; t /= np.linalg.norm(t); nn = q - mid; nn = nn / np.linalg.norm(nn); nn = nn * .55 + n * .45; sd = np.cross(t, nn); sd /= np.linalg.norm(sd); sd = sd * math.cos(tw) + np.cross(t, sd) * math.sin(tw)
                ww = wd * (1 - .30 * (k / (K - 1)) ** 2) / 2; bulge = nn * wd * .10
                for sg in (-1, 1): verts.append(q + sd * sg * ww - bulge * .5); nor.append(nn + sd * sg * .35); uvs.append(((lock + .5 + sg * .47) / 4, k / (K - 1))); shade.append(sh)
                if k: a = b0 + 2 * k; faces.append((a - 2, a - 1, a + 1, a))
        tail = style.get('tail')
        if tail:                                                                         # hair tied together at the back, hanging down or rolled up
            bk = P[np.unique(tri)]; near = bk[(np.abs(bk[:, 0]) < .012) & (np.abs(bk[:, 2] - (c + tail['at'] * H)) < .008)]; knot = near[near[:, 1].argmax()] + np.array([0, .010, 0])
            for i in range(tail['count']):
                a = r.random() * 2 * math.pi; rad = math.sqrt(r.random()); nn0 = np.array([math.cos(a), .35 * math.sin(a) + .3, .25 * math.sin(a)]); nn0 /= np.linalg.norm(nn0); K = 7; line = []; L0 = tail['length'] * (.82 + .3 * r.random()); lock = int(r.integers(0, 2)); sh = r.uniform(.75, 1.25)
                for k in range(K):
                    t = k / (K - 1)
                    if tail.get('bun'):
                        th = t * 4.6 + a; R0 = tail['bun'] * (.55 + .5 * rad); q = knot + np.array([math.cos(th) * R0, .010 + .022 * math.sin(a * 2 + t * 3) * rad + tail['bun'] * .45, math.sin(th) * R0])
                    else:
                        w0 = tail['wide'] * (.45 + .9 * math.sin(min(1, t * 1.15) * math.pi * .80)) * rad; q = knot + np.array([math.cos(a) * w0, .012 + .030 * math.sin(min(1, t * 2.4) * math.pi * .5) + math.sin(a) * w0 * .7, .006 - L0 * t ** 1.12])
                    line.append(q)
                b0 = len(verts)
                for k, q in enumerate(line):
                    t = line[min(k + 1, K - 1)] - line[max(k - 1, 0)]; t /= np.linalg.norm(t) + 1e-9; nn = nn0 if not tail.get('bun') else (q - knot - np.array([0, -.02, 0])) / (np.linalg.norm(q - knot - np.array([0, -.02, 0])) + 1e-9); sd = np.cross(t, nn); sd /= np.linalg.norm(sd) + 1e-9; ww = .013 * (1 - .45 * (k / (K - 1)) ** 3) / 2
                    for sg in (-1, 1): verts.append(q + sd * sg * ww); nor.append(nn + sd * sg * .3); uvs.append(((lock + .5 + sg * .47) / 4, k / (K - 1) * .85)); shade.append(sh)
                    if k: a2 = b0 + 2 * k; faces.append((a2 - 2, a2 - 1, a2 + 1, a2))
        m = bpy.data.meshes.new('hair'); m.from_pydata([tuple(map(float, v)) for v in verts], [], faces); ul = m.uv_layers.new(name='UV'); ca = m.color_attributes.new('shade', 'FLOAT_COLOR', 'POINT')
        for l in m.loops: ul.data[l.index].uv = uvs[l.vertex_index]
        for i, x in enumerate(shade): ca.data[i].color = (x, x, x, 1)
        nor = np.array(nor); nor /= np.linalg.norm(nor, axis=1, keepdims=True); m.polygons.foreach_set('use_smooth', [True] * len(m.polygons)); m.normals_split_custom_set_from_vertices([tuple(map(float, x)) for x in nor])
        o = bpy.data.objects.new('hair', m); bpy.context.collection.objects.link(o); s.hair_c = s.strands(); mt = material(o, 'hair', image(s.hair_c, 'hair_c'), None, .42, alpha=True); s.hair_o = o; print('HAIR cards', len(roots), 'tris', len(faces) * 2); return o

    def cap(s, vn, P, mid, out, high=.0028):
        verts, faces, uvs, nor, shade = out; c, H = s.chin, s.H
        # under the locks lies a thin cap with the same picture of hair, so no skin shines through
        num = {}; rimmed = []
        for a, b, d in s.head_tri:
            if min(float(s.capw[a]), float(s.capw[b]), float(s.capw[d])) < .62:
                ws = [float(s.capw[v]) for v in (a, b, d)]
                if max(ws) >= .62: rimmed.append(((a, b, d), ws))
                continue
            for v in (a, b, d):
                if v not in num:
                    q = P[v] + vn[v] * high; an = math.atan2(q[0], q[1] - mid[1]); num[v] = len(verts); verts.append(q); nor.append(vn[v]); uvs.append(((.5 + .30 * math.sin(an * 9)) / 4, .06 + .30 * float(np.clip((q[2] - c) / H, 0, 1)))); shade.append(.8)
            faces.append((num[a], num[b], num[d]))
        for t_, ws in rimmed:                                                               # triangles on the border are cut exactly where the hair ends
            poly = []
            for k in range(3):
                a, b = t_[k], t_[(k + 1) % 3]; wa, wb = ws[k], ws[(k + 1) % 3]
                if wa >= .62: poly.append((P[a], vn[a], high))
                if (wa >= .62) != (wb >= .62): f = (.62 - wa) / (wb - wa); poly.append((P[a] + (P[b] - P[a]) * f, vn[a] + (vn[b] - vn[a]) * f, .0006))
            ids = []
            for q0, n0, up in poly:
                q = q0 + n0 * up; an = math.atan2(q[0], q[1] - mid[1]); ids.append(len(verts)); verts.append(q); nor.append(n0); uvs.append(((.5 + .30 * math.sin(an * 9)) / 4, .06 + .30 * float(np.clip((q[2] - c) / H, 0, 1)))); shade.append(.8)
            for k in range(1, len(ids) - 1): faces.append((ids[0], ids[k], ids[k + 1]))
        s.hair_cap = len(faces)

    def tied(s, st, roots, tree, ti, vn, P, mid, out):
        """Long hair: parted in the middle, combed flat to a knot or two braids, some loose hair at the temples."""
        verts, faces, uvs, nor, shade = out; r = s.rng; c, H, e = s.chin, s.H, s.j['l-eye']; hd = P[np.unique(ti)]; body = P[:13380]; bt = cKDTree(body)
        def at(x, z):
            q = hd[(np.abs(hd[:, 0] - x) < .012) & (np.abs(hd[:, 2] - (c + z * H)) < .010)]; return q[q[:, 1].argmax()] + np.array([0, .008, 0])
        two = 'braids' in st; z0 = st.get('knot', .50)
        knots = [at(.040, z0), at(-.040, z0)] if two else [at(0, z0)] * 2
        def card(line, nn, wd, lock, sh, v1=1., taper=.30):
            K = len(line); b0 = len(verts)
            for k, q in enumerate(line):
                t = line[min(k + 1, K - 1)] - line[max(k - 1, 0)]; t = t / (np.linalg.norm(t) + 1e-9); n = nn[k] if isinstance(nn, list) else nn; sd = np.cross(t, n); sd /= np.linalg.norm(sd) + 1e-9; ww = wd * (1 - taper * (k / (K - 1)) ** 2) / 2
                for sg in (-1, 1): verts.append(q + sd * sg * ww - n * wd * .05); nor.append(n + sd * sg * .35); uvs.append(((lock + .5 + sg * .47) / 4, k / (K - 1) * v1)); shade.append(sh)
                if k: a = b0 + 2 * k; faces.append((a - 2, a - 1, a + 1, a))
        def rest(q, up):
            d, i = tree.query(q, k=3); g = ti[i]; w = 1 / (d + 1e-5); w /= w.sum(); n = (vn[g] * w[:, None]).sum(0); n /= np.linalg.norm(n); h = (q - (P[g] * w[:, None]).sum(0)) @ n; return q + n * (up - h), n
        s.cap(vn, P, mid, out)
        more = []
        for p, n in roots:                                                                # the top and the parting are thick, no scalp shines through
            if (p[2] - c) / H > .74:
                for _ in range(7 if abs(p[0]) < .022 else 2):
                    q, m = rest(p + np.array([r.normal(0, .009), r.normal(0, .014), 0]), .0022)
                    if float(s.hairline(q[None])[0]) > .35: more.append((q, m))
        roots = sorted(roots + more, key=lambda a: a[0][2])
        for p, n in roots:
            side = 1 if p[0] > 0 else -1; knot = knots[0 if side > 0 else 1]; zz = (p[2] - c) / H; far = np.linalg.norm(knot - p)
            if far < .012: continue
            front = float(ss(mid[1] - .01, e[1], p[1])) * float(ss(.60, .85, zz)); K = 6; L0 = far * 1.12; q = p.copy(); line, ns = [], []; up1 = r.uniform(.003, .0085)
            for k in range(K):
                t = k / (K - 1); q, m = rest(q, .0024 + up1 * math.sin(min(1, t * 1.5) * math.pi * .5)); line.append(q.copy()); ns.append(m)
                to = knot - q; left = np.linalg.norm(to); d = to / (left + 1e-6)
                down = np.array([side * 1.0, .38, -.72]); d = d * (1 - front * (1 - t) ** 1.5 * .85) + down * front * (1 - t) ** 1.5 * .85 + r.normal(0, .02, 3); d -= m * (d @ m) * .8; d /= np.linalg.norm(d) + 1e-9
                q = q + d * min(L0 / (K - 1) * 1.1, left)
            card(line, ns, .0225 * r.uniform(.8, 1.3), int(r.integers(0, 3)), r.uniform(.75, 1.2), .72, .2)
        for i in range(st.get('baby', 46)):                                                # the short soft hair at the edge
            p, n = roots[int(r.integers(0, len(roots)))]
            w = float(s.hairline(p[None])[0])
            if w > .8 or p[1] > mid[1]: continue
            q = p.copy(); d = np.array([np.sign(p[0]) * .6, .3, r.uniform(-.9, .2)]) + r.normal(0, .3, 3); line = []
            for k in range(3): q, m = rest(q, .001 + .002 * k); line.append(q.copy()); q = q + d / np.linalg.norm(d) * .008
            card(line, n, .007, 3, .9)
        for side in (1, -1):                                                              # loose locks beside the face
            for i in range(st.get('loose', 9)):
                a0 = np.array([side * (.058 + .006 * r.random()), e[1] + .034 + .010 * r.random(), c + (.66 + .05 * r.random()) * H]); q, m = rest(a0, .003); L0 = st.get('loose_long', .105) * r.uniform(.7, 1.1); line = []; ns = []
                for k in range(7):
                    t = k / 6; line.append(q.copy()); ns.append(np.array([side * .9, -.45, .1])); q = q + np.array([side * (.18 - .42 * t), -.14 + .10 * math.sin(t * 5 + i), -1.]) * L0 / 6; d, g = bt.query(q); u = (q - body[g]) @ vn[g] if g < len(vn) else 1
                    if u < .006: q = q + vn[g] * (.006 - u)
                card(line, ns, .010, int(r.integers(1, 4)), r.uniform(.8, 1.2))
        def rope(way, wide, turns, sh=1., thin=.45):
            """Three strands laid over each other along a line."""
            n = 34; T_ = np.linspace(0, 1, n); way = np.array(way); seg = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(way, axis=0), axis=1))]); seg /= seg[-1]; C = np.stack([np.interp(T_, seg, way[:, a]) for a in range(3)], 1)
            for _ in range(6): C[1:-1] = C[1:-1] * .5 + (C[:-2] + C[2:]) * .25
            for j in range(3):
                b0 = len(verts); W = 6
                for k in range(n):
                    t = T_[k]; tg = C[min(k + 1, n - 1)] - C[max(k - 1, 0)]; tg /= np.linalg.norm(tg); _, g = bt.query(C[k]); o = C[k] - body[g]; o -= tg * (o @ tg); o /= np.linalg.norm(o) + 1e-9; sd = np.cross(tg, o); f = wide * (1 - thin * t); ph = t * turns * 2 * math.pi + j * 2 * math.pi / 3
                    q = C[k] + sd * math.sin(ph) * f * .52 + o * math.sin(2 * ph) * f * .26
                    for v in range(W):
                        a = v / (W - 1) * 2 * math.pi; m = sd * math.cos(a) + o * math.sin(a); verts.append(q + m * f * .50 * (1 if k not in (0, n - 1) else .3)); nor.append(m + o * .25); uvs.append(((0 + .5 + (v / (W - 1) - .5) * .62) / 4, .03 + .42 * abs((t * 5 + j * .3) % 1 * 2 - 1))); shade.append(sh * (.62 + .62 * max(0, math.sin(2 * ph))))
                        if k and v: b = b0 + k * W + v; faces.append((b - W - 1, b - W, b, b - 1))
            return C
        def brush(p0, d, L0, n, wide):
            for i in range(n):
                q = p0 + r.normal(0, .003, 3); dd = d + r.normal(0, .16, 3); line = []
                for k in range(4): line.append(q.copy()); q = q + dd * L0 / 3; dd = dd * .8 + np.array([0, 0, -.25])
                a = r.random() * 6.28; card(line, np.array([math.cos(a), math.sin(a), .1]), wide, int(r.integers(0, 3)), 1.)
        if two:
            for side, knot in zip((1, -1), knots):
                sh = s.j['l-shoulder']; zt = st['braids']; S = []
                for x, y, z in ((.050, 0, None), (.062, -.016, .030), (.074, -.045, -.030), (.080, -.080, -.10), (.078, -.10, -.19), (.070, -.10, -zt)):
                    S.append(np.array([side * x, knot[1] + y, knot[2] if z is None else c + z]))
                for i in range(1, len(S)):
                    q = S[i]
                    if i >= 3: q[1] = body[(np.abs(body[:, 0] - q[0]) < .02) & (np.abs(body[:, 2] - q[2]) < .02)][:, 1].min() - .046
                    d, g = bt.query(q); u = (q - body[g]) @ vn[g]; need = .024 if i < 3 else .040
                    if u < need: S[i] = q + vn[g] * (need - u)
                C = rope(S, st.get('wide', .021), 6.5); brush(C[-1], np.array([0, 0, -1.]), .045, 26, .009); brush(C[-2], np.array([0, 0, -.2]), .008, 14, .012)
        elif st.get('bun'):
            k0 = knots[0] + np.array([0, .016, 0]); R0 = st['bun']
            for q in range(3):
                way = [k0 + np.array([math.cos(a) * R0 * (1.05 - .33 * q), .012 * q, math.sin(a) * R0 * (.95 - .33 * q)]) for a in np.linspace(q * 2, q * 2 + 6.1, 18)]
                b = len(verts); rope(way, .026, 5, .95, .1)
        else:
            k0 = knots[0]; way = [k0, k0 + [0, .030, -.004], k0 + [0, .046, -.05], k0 + [.004, .036, -.14], k0 + [0, .030, -st['pony']]]; rope(way, st.get('wide', .030), 6.0); brush(np.array(way[-1]), np.array([0, 0, -1.]), .06, 34, .011)

    # ---- clothes ----------------------------------------------------------
    def on_arm(s, P, wide=.088):
        """Is this place on an arm? Measured from the bone, because an arm that hangs down is under the shoulder, not beside it."""
        P = np.asarray(P); X = np.abs(P[..., 0]); a, b = s.j['l-shoulder'], s.j['l-elbow']; d = b - a; L = np.linalg.norm(d); d = d / L; q = np.stack([X - a[0], P[..., 1] - a[1], P[..., 2] - a[2]], -1); t = q @ d; r = np.sqrt(np.maximum((q * q).sum(-1) - t * t, 0))
        return (X > a[0] + .02) | ((t > .16 * L) & (r < wide))

    def limb(s, a, b, P):
        """How far along the limb a-b each point lies, for the left side (points are mirrored)."""
        a, b = s.j[a], s.j[b]; Q = P.copy(); Q[..., 0] = np.abs(Q[..., 0]); d = b - a; return (Q - a) @ d / (d @ d)

    def cut(s, o, co, no, sel):
        """Cuts away what lies beyond a plane, but only among the chosen points."""
        bm = bmesh.new(); bm.from_mesh(o.data); bm.verts.ensure_lookup_table()
        g = [v for v in bm.verts if sel(v.co)]; gs = set(g); f = [x for x in bm.faces if all(v in gs for v in x.verts)]; e = {q for x in f for q in x.edges}
        bmesh.ops.bisect_plane(bm, geom=list(gs) + list(e) + f, plane_co=co, plane_no=no, clear_outer=True, dist=1e-6)
        bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context='VERTS'); bm.to_mesh(o.data); bm.free()

    def bodyblock(s):
        """The body as a wall for the cloth."""
        o = part(s.h, np.nonzero(s.fg)[0], 'block'); o.parent = None; s.block = o
        a = o.modifiers.new('a', 'ARMATURE'); a.object = s.rig
        m = o.modifiers.new('c', 'COLLISION'); o.collision.thickness_outer = .003; o.collision.cloth_friction = 12; return o

    def raise_arms(s, deg, down):
        """The rig lifts both arms at frame 1 and has them back at rest at frame `down`."""
        bpy.context.scene.frame_set(1); s.rig.animation_data_clear()
        for side, sg in (('l', 1), ('r', -1)):
            b = s.rig.pose.bones['upperarm_' + side]; b.rotation_mode = 'QUATERNION'; ax = b.bone.matrix_local.to_3x3().inverted() @ V((0, 1, 0))
            for f, d in ((1, deg), (4, deg), (down, 0)): b.rotation_quaternion = mathutils.Quaternion(ax, math.radians(-d * sg)); b.keyframe_insert('rotation_quaternion', frame=f)
        bpy.context.scene.frame_set(1); bpy.context.view_layer.update()
    def pose_now(s, o):
        """Fixes the pose of this moment into the shape of a piece of cloth."""
        only(o); m = o.modifiers.new('a', 'ARMATURE'); m.object = s.rig; bpy.ops.object.modifier_apply(modifier='a')

    def shoes(s, c=None):
        """A sports shoe around each foot: sections across the foot joined into one skin, then a thick sole."""
        an = s.j['l-ankle']; B = s.co[sorted(s.body)]; F = B[(B[:, 0] > .02) & (B[:, 2] < an[2] + .05)]; heel = F[F[:, 1].argmax()]; toe = F[F[:, 1].argmin()]
        d = toe[:2] - heel[:2]; ln = np.linalg.norm(d); d /= ln; sd = np.array([-d[1], d[0]]); S = (F[:, :2] - heel[:2]) @ d / ln; W = (F[:, :2] - heel[:2]) @ sd
        n, m = 26, 22; vs = []; info = []; q = np.linspace(-.045, 1.055, n)
        for i, t in enumerate(q):
            k = np.abs(S - np.clip(t, .03, .96)) < .05; lo, hi = W[k].min(), W[k].max(); mid, hw = (lo + hi) / 2, (hi - lo) / 2 + .0055; low = F[k & (F[:, 2] < an[2] + .05)]; top = min(np.percentile(low[:, 2], 96), an[2] + .03)
            top = np.interp(t, [-.05, 0, .12, .30, .42, .62, .82, 1.0, 1.06], [an[2] - .012, an[2] + .012, an[2] + .012, an[2] + .010, an[2] + .000, .066, .050, .042, .030]) + .004
            en = math.sqrt(max(0, 1 - np.clip((abs(t - .5) - .40) / .16, 0, 1) ** 2.6)); hw *= max(en, .16)
            for j in range(m):
                a = math.pi * (j / (m - 1)); ca, sa = math.cos(a), math.sin(a); p = np.interp(t, [0, .35, .7, 1], [3.2, 2.5, 2.4, 2.3])
                x = np.sign(ca) * abs(ca) ** (2 / p) * hw * (1 - .30 * np.interp(t, [0, .3, .5], [1, 1, 0]) * sa ** 3); z = sa ** (2 / p) * top
                xy = heel[:2] + d * ln * t + sd * (mid + x); vs.append((xy[0], xy[1], z)); info.append((t, a, 1))
        bm = bmesh.new(); bv = [bm.verts.new(v) for v in vs]; G = lambda i, j: bv[i * m + j]
        for i in range(n - 1):
            for j in range(m - 1): bm.faces.new((G(i, j), G(i, j + 1), G(i + 1, j + 1), G(i + 1, j)))
        bm.faces.new([G(0, j) for j in range(m)]); bm.faces.new([G(n - 1, j) for j in reversed(range(m))])
        # sole: the outline, a little wider, going below the ground line by its thickness
        th = .021; out = [G(i, 0) for i in range(n)] + [G(i, m - 1) for i in reversed(range(n))]; c0 = np.mean([v.co[:] for v in out], 0); rings = []
        for off, z in ((.0045, .010), (.0058, .002), (.0050, -th + .004), (.0015, -th)):
            r = []
            for v in out: u = np.array(v.co[:2]) - c0[:2]; u = np.array(v.co[:2]) + u / np.linalg.norm(u) * off; r.append(bm.verts.new((u[0], u[1], z)))
            rings.append(r)
        for a, b in zip(rings, rings[1:]):
            for i in range(len(a)): bm.faces.new((a[i], a[(i + 1) % len(a)], b[(i + 1) % len(a)], b[i]))
        bm.faces.new(rings[-1]); bm.normal_update(); bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
        g = bmesh.ops.duplicate(bm, geom=bm.verts[:] + bm.edges[:] + bm.faces[:]); nv = [x for x in g['geom'] if isinstance(x, bmesh.types.BMVert)]; nf = [x for x in g['geom'] if isinstance(x, bmesh.types.BMFace)]
        for v in nv: v.co.x *= -1
        bmesh.ops.reverse_faces(bm, faces=nf)
        me = bpy.data.meshes.new('shoes'); bm.to_mesh(me); bm.free(); o = bpy.data.objects.new('shoes', me); bpy.context.collection.objects.link(o)
        for p in me.polygons: p.use_smooth = True
        for side, sg in (('l', 1), ('r', -1)):
            f = o.vertex_groups.new(name='foot_' + side); b = o.vertex_groups.new(name='ball_' + side)
            for v in me.vertices:
                if v.co.x * sg > 0:
                    t = float((np.array([v.co.x * sg, v.co.y]) - heel[:2]) @ d / ln); w = float(ss(.62, .80, np.array(t))); f.add([v.index], 1 - w, 'REPLACE'); b.add([v.index], w, 'REPLACE')
        s.shoe = dict(heel=heel, d=d, ln=ln, sd=sd, th=th); s.shoes_o = o; return o

    def loose(s, o, amount, smooth=8):
        """Moves cloth out from the body; `amount` is a function of the points."""
        for it in range(2):
            bm = bmesh.new(); bm.from_mesh(o.data)
            for _ in range(smooth): bmesh.ops.smooth_vert(bm, verts=[v for v in bm.verts if not v.is_boundary], factor=.5, use_axis_x=True, use_axis_y=True, use_axis_z=True)
            bm.normal_update(); P = np.array([v.co[:] for v in bm.verts]); a = amount(P) / 2
            for v, d in zip(bm.verts, a): v.co += v.normal * float(d)
            bm.to_mesh(o.data); bm.free()

    straight = .055                                                       # how much the waist still shows
    def hang(s, o, hem, ch, sh):
        """Pulls the cloth of the body out to a tight band around it, so it never follows a hollow."""
        from scipy.spatial import ConvexHull
        P = cos(o); far = np.abs(P[:, 0]) > sh[0] + .015; Q = P.copy()
        for i in np.nonzero(~far & (P[:, 2] < sh[2] - .10))[0]:
            z = P[i, 2]; k = ~far & (np.abs(P[:, 2] - z) < .018); S = P[k][:, :2]
            if len(S) < 8: continue
            H = ConvexHull(S); c = S[H.vertices].mean(0); d = P[i, :2] - c; r = np.linalg.norm(d); d /= r + 1e-9; den = H.equations[:, :2] @ d; num = -(H.equations[:, :2] @ c + H.equations[:, 2]); t = np.min(np.where(den > 1e-6, num / np.maximum(den, 1e-6), 9))
            Q[i, :2] = c + d * (r + (t - r) * float(ss(sh[2] - .10, sh[2] - .20, np.array(z))))
        low_ = ~far & (P[:, 2] < ch + .02); mid = np.array([0, np.median(Q[low_][:, 1])]); d = Q[:, :2] - mid; r = np.linalg.norm(d, axis=1); a = np.arctan2(d[:, 1], d[:, 0]); top = ch - .01; bins = np.linspace(-np.pi, np.pi, 49)
        def ring(z0, z1):
            k = ~far & (Q[:, 2] > z0) & (Q[:, 2] < z1); m = (bins[1:] + bins[:-1]) / 2; v = np.array([r[k & (a >= x) & (a < y)].max() if (k & (a >= x) & (a < y)).any() else np.nan for x, y in zip(bins, bins[1:])]); g = ~np.isnan(v); v = np.interp(m, m[g], v[g], period=2 * np.pi); v = np.convolve(np.concatenate([v[-3:], v, v[:3]]), np.ones(7) / 7, 'valid'); return lambda x: np.interp(x, m, v, period=2 * np.pi)
        up, down = ring(top - .03, top + .03), ring(hem, hem + .05); t = np.clip((top - Q[:, 2]) / max(top - hem, .05), 0, 1); want = (up(a) * (1 - t) + down(a) * t) * (1 - s.straight * np.sin(np.pi * t)); g = low_ & (Q[:, 2] < top); f = np.where(g, np.maximum(r, want) / (r + 1e-9), 1); Q[:, :2] = mid + d * f[:, None]
        o.data.vertices.foreach_set('co', Q.astype(np.float32).ravel()); o.data.update()

    def skirt(s, o, hem, long, sh, rings=5):
        """A long shirt goes on below the hips as one round piece, a little wider at its end, never between the legs."""
        from scipy.spatial import ConvexHull
        B = s.co[sorted(s.body)]; B = B[np.abs(B[:, 0]) < sh[0] + .05]
        def out(v, z):
            S = B[np.abs(B[:, 2] - z) < .022][:, :2]; H = ConvexHull(S); c = np.array(mid[:2]); d = np.array(v.co[:2]) - c; r = np.linalg.norm(d); d /= r + 1e-9; den = H.equations[:, :2] @ d; num = -(H.equations[:, :2] @ c + H.equations[:, 2])
            t = np.min(np.where(den > 1e-6, num / np.maximum(den, 1e-6), 9)) + .016
            if t > r: v.co.x, v.co.y = c + d * t
        bm = bmesh.new(); bm.from_mesh(o.data)
        e = [x for x in bm.edges if x.is_boundary and all(v.co.z < hem + .05 and abs(v.co.x) < sh[0] + .06 for v in x.verts)]
        mid = sum((v.co for x in e for v in x.verts), V((0, 0, 0))) / (2 * len(e))
        for v in {v for x in e for v in x.verts}: v.co.z = hem
        for i in range(rings):
            new = [g for g in bmesh.ops.extrude_edge_only(bm, edges=e)['geom']]
            for v in (g for g in new if isinstance(g, bmesh.types.BMVert)):
                v.co.z -= long / rings; v.co.x = mid.x + (v.co.x - mid.x) * 1.014; v.co.y = mid.y + (v.co.y - mid.y) * 1.022; out(v, v.co.z)
            e = [g for g in new if isinstance(g, bmesh.types.BMEdge)]
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bm.to_mesh(o.data); bm.free()

    def drape(s, o, frames, mass=.18, stiff=12, bend=.12, pin=None, walls=(), shrink=0.0):
        only(o)
        for v in o.data.polygons: v.use_smooth = True
        c = o.modifiers.new('cloth', 'CLOTH'); q = c.settings; q.quality = 7; q.mass = mass; q.tension_stiffness = q.compression_stiffness = stiff; q.shear_stiffness = stiff * .4; q.bending_stiffness = bend; q.air_damping = 2.0; q.shrink_min = shrink
        q.tension_damping = q.compression_damping = 8; q.bending_damping = .5
        k = c.collision_settings; k.collision_quality = 3; k.distance_min = .003; k.use_self_collision = False
        if pin is not None:
            g = o.vertex_groups.new(name='pin'); P = cos(o); w = pin(P)
            for i in np.nonzero(w > 0)[0]: g.add([int(i)], float(w[i]), 'REPLACE')
            q.vertex_group_mass = 'pin'
        c.point_cache.frame_end = frames; sc = bpy.context.scene; sc.frame_end = frames
        for f in range(1, frames + 1): sc.frame_set(f)
        dg = bpy.context.evaluated_depsgraph_get(); e = o.evaluated_get(dg); P = np.zeros(len(o.data.vertices) * 3, np.float32); e.data.vertices.foreach_get('co', P)
        o.modifiers.remove(c); o.data.vertices.foreach_set('co', P); o.data.update(); sc.frame_set(1)
        if pin is not None: o.vertex_groups.remove(o.vertex_groups['pin'])

    def fine(s, o, n):
        only(o); m = o.modifiers.new('s', 'SUBSURF'); m.levels = n; m.boundary_smooth = 'PRESERVE_CORNERS'; bpy.ops.object.modifier_apply(modifier='s')

    def before(s, o):
        """Remembers the even net of a piece of cloth, before it gets finer."""
        low = o.copy(); low.data = o.data.copy(); low.name = o.name + '_low'; bpy.context.collection.objects.link(low)
        for m in list(low.modifiers): low.modifiers.remove(m)
        return low

    def clean(s, o, low, C, quiet=None, gap=.0045, rounds=90):
        """The game gets a cloth without any fold: the shape before the fall, moved by a very soft picture of how it fell. The folds only go into the bumps."""
        D = cos(o); e = np.array([x.vertices[:] for x in o.data.edges]); n = len(D); cnt = np.bincount(e.ravel(), minlength=n)[:, None].astype(np.float32); d = D - C
        for _ in range(rounds):
            A = np.zeros_like(d); np.add.at(A, e[:, 0], d[e[:, 1]]); np.add.at(A, e[:, 1], d[e[:, 0]]); d = d * .3 + A / cnt * .7
        E = C + d; B = s.co[sorted(s.body)]; bn = np.array([v.normal[:] for v in s.h.data.vertices], np.float32)[sorted(s.body)]; t = cKDTree(B)
        for _ in range(3):
            q, i = t.query(E); inn = ((E - B[i]) * bn[i]).sum(1); push = np.clip(gap - inn, 0, .03) * (q < .06); E = E + bn[i] * push[:, None]
            A = np.zeros_like(E); np.add.at(A, e[:, 0], E[e[:, 1]]); np.add.at(A, e[:, 1], E[e[:, 0]]); rim = np.zeros(n, bool)
            fc = np.zeros(len(o.data.edges), np.int32); ek = {k: i for i, k in enumerate(o.data.edge_keys)}
            for p in o.data.polygons:
                for k in p.edge_keys: fc[ek[k]] += 1
            rim[e[fc == 1].ravel()] = True; E = np.where(rim[:, None], E, E * .6 + A / cnt * .4)
        k = np.ones(n, np.float32) if quiet is None else 1 - quiet(E); f = (D - E) * k[:, None]; ln = np.linalg.norm(f, axis=1, keepdims=True); f *= np.minimum(1, .012 / (ln + 1e-9)); hi = E + f
        o.data.vertices.foreach_set('co', hi.astype(np.float32).ravel()); o.data.update(); m = len(low.data.vertices); low.data.vertices.foreach_set('co', E[:m].astype(np.float32).ravel()); low.data.update()
        low.name = o.name; print('CLEAN', low.name, 'points', m, 'tris', sum(len(p.vertices) - 2 for p in low.data.polygons)); return low, o

    def trousers(s, c):
        co = s.fc; o = part(s.h, np.nonzero(s.ft & (co[:, 2] < s.j['l-upper-leg'][2] + .16) & (np.abs(co[:, 0]) < .32))[0], 'trousers'); o.parent = None; o.data.uv_layers.new(name='x')
        waist = s.j['l-upper-leg'][2] + c.get('rise', .115); an = s.j['l-ankle']; end = c.get('end'); hem = an[2] + c.get('up', .025) if end is None else end
        s.cut(o, (0, 0, waist), (0, 0, 1), lambda v: True); s.cut(o, (0, 0, hem), (0, 0, -1), lambda v: True); s.fine(o, 1)
        hip, kn = s.j['l-upper-leg'][2], s.j['l-knee'][2]; w = c.get('loose', .020)
        s.loose(o, lambda P: w * np.interp(P[:, 2], [hem, (hem + kn) / 2, kn, hip - .08, hip + .05, waist], c.get('cut', [1.45, 1.27, 1.1, .75, .45, .10]))); low = s.before(o); s.fine(o, 1); C = cos(o)
        zmax = cos(o)[:, 2].max(); s.drape(o, c.get('frames', 40), .28, 12, .16, pin=lambda P: ss(zmax - .05, zmax - .015, P[:, 2]), shrink=-c.get('extra', .085))
        s.trousers_o, s.trousers_hi = s.clean(o, low, C, quiet=lambda P: ss(hip - .02, hip - .06, P[:, 2]) * ss(hip - .22, hip - .12, P[:, 2]) * ss(.07, .03, np.abs(P[:, 0]))); return s.trousers_o

    def shirt(s, c):
        s.straight = c.get('straight', .055)
        s.raise_arms(c.get('raise_', 14), 22)
        co = s.fc; t = s.limb('l-shoulder', 'l-elbow', co); arm = (np.abs(co[:, 0]) > s.j['l-shoulder'][0] + .01) & (co[:, 2] > s.j['l-elbow'][2] - .3)
        hip = s.j['l-upper-leg'][2]; o = part(s.h, np.nonzero(s.ft & (co[:, 2] > hip - .12) & ~((np.abs(co[:, 0]) > s.j['l-shoulder'][0] + .01) & (s.limb('l-elbow', 'l-hand', co) > .97)))[0], 'shirt'); o.parent = None
        sh, el, ha = s.j['l-shoulder'], s.j['l-elbow'], s.j['l-hand']; L0 = c.get('sleeve', .62)
        a, b, q = (sh, el, L0) if L0 <= 1 else (el, ha, L0 - 1)
        for m in (1, -1):
            f = np.array([m, 1, 1]); s.cut(o, V((a + (b - a) * q) * f), V((b - a) * f).normalized(), lambda v: v.x * m > sh[0] + .02)
        nk = s.j['neck']; s.cut(o, V((0, nk[1] - .03, nk[2] + c.get('neck', -.012))), V((0, -.42, .9)).normalized(), lambda v: v.z > nk[2] - .16 and abs(v.x) < .16)
        hem = hip + c.get('hem', -.045); s.cut(o, (0, 0, hem), (0, 0, -1), lambda v: abs(v.x) < sh[0] + .08); s.fine(o, 1)
        w = c.get('loose', .016); ch = s.j['spine-2'][2]
        def am(P):
            tt = s.limb('l-shoulder', 'l-elbow', P); arm = ss(sh[0] - .02, sh[0] + .05, np.abs(P[:, 0])); r = np.linalg.norm(P[:, :2] - nk[:2], axis=1)
            tor = np.interp(P[:, 2], [hem, hip + .06, ch, sh[2] - .06, sh[2] + .04, nk[2]], c.get('cut', [1.9, 1.75, 1.5, .8, .30, .10])); return w * (tor * (1 - arm) + arm * np.interp(tt, [0, .4, 1, 2], [.5, 1.1, 1.3, .9]))
        s.loose(o, am); s.hang(o, hem, ch, sh); c.get('skirt') and s.skirt(o, hem, c['skirt'], sh); low = s.before(o); s.fine(o, 1); C = cos(o); s.pose_now(o); s.drape(o, c.get('frames', 44), .15, 9, .035, shrink=-c.get('extra', .055)); s.rig.animation_data_clear(); [setattr(b, 'rotation_quaternion', (1, 0, 0, 0)) for b in s.rig.pose.bones]; bpy.context.view_layer.update()
        pit = np.array([sh[0] - .015, sh[1], sh[2] - .085]); s.shirt_o, s.shirt_hi = s.clean(o, low, C, quiet=lambda P: np.maximum(ss(.15, .07, np.linalg.norm(np.stack([np.abs(P[:, 0]), P[:, 1], P[:, 2]], 1) - pit, axis=1)), ss(.085, .035, np.abs(P[:, 0])) * ss(hip + .17, hip + .09, P[:, 2]))); return s.shirt_o
