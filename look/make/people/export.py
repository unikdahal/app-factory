"""Turns a finished person into light game parts: meshes with bones, baked folds, shadows and painted cloth."""
from person import *
import trimesh, struct, json
from PIL import Image, ImageDraw, ImageFont
FONT = '/home/claude/app-factory/look/font/'
MAIN = ["pelvis", "spine", "chest", "neck", "head", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r", "leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r"]
FING = [f + '_0' + k + '_' + s for s in 'lr' for f in ('thumb', 'index', 'middle', 'ring', 'pinky') for k in '123']
HALF = ["half_sl", "half_sr", "half_el", "half_er", "half_kl", "half_kr", "half_hl", "half_hr"]      # half way between two bones of a joint, so that it bends round
BONES = MAIN + ["clav_l", "clav_r", "twist_l", "twist_r", "toe_l", "toe_r"] + FING + ["armt_l", "armt_r"] + HALF
SRC = {"pelvis": "pelvis", "spine": "spine_01", "chest": "spine_02", "neck": "neck_01", "head": "head"}
for s_ in 'lr':
    SRC.update({"arm_" + s_: "upperarm_" + s_, "fore_" + s_: "lowerarm_" + s_, "hand_" + s_: "hand_" + s_, "leg_" + s_: "thigh_" + s_, "shin_" + s_: "calf_" + s_, "foot_" + s_: "foot_" + s_, "clav_" + s_: "clavicle_" + s_, "twist_" + s_: "lowerarm_" + s_, "armt_" + s_: "upperarm_" + s_, "toe_" + s_: "ball_" + s_})
for f in FING: SRC[f] = f
for s_ in 'lr': SRC.update({'half_s' + s_: 'upperarm_' + s_, 'half_e' + s_: 'lowerarm_' + s_, 'half_k' + s_: 'calf_' + s_, 'half_h' + s_: 'thigh_' + s_})
FROM = {v: k for k, v in SRC.items() if not k.startswith(('twist', 'armt', 'half'))}; FROM.update({'spine_03': 'chest', 'Root': 'pelvis'})
G = lambda a: np.stack([a[..., 0], a[..., 2], -a[..., 1]], -1)     # Blender to game: looks along +z, y up
SHAPES = {'smile': {'mouth-corner-puller': 1.0, 'mouth-retraction': .25, 'mouth-part-later': .30, 'eye-left-slit': .35, 'eye-right-slit': .35}, 'blink': {'eye-left-closure': 1, 'eye-right-closure': 1}, 'open': {'mouth-open': .8, 'eyebrows-left-up': .4, 'eyebrows-right-up': .4},
          'up': {'eyebrows-left-up': .9, 'eyebrows-right-up': .9, 'eye-left-opened-up': .8, 'eye-right-opened-up': .8}, 'down': {'eyebrows-left-down': 1, 'eyebrows-right-down': 1, 'eye-left-slit': .4, 'eye-right-slit': .4, 'mouth-compression': .5}, 'sad': {'mouth-depression': .8, 'eyebrows-left-inner-up': .9, 'eyebrows-right-inner-up': .9},
          # four mouths for speaking: e and i, o and u, m b p, f and v
          'wide': {'mouth-retraction': .80, 'mouth-part-later': .42, 'mouth-open': .20, 'mouth-corner-puller': .15}, 'round': {'mouth-protusion': .85, 'mouth-pursing': .75, 'mouth-open': .30}, 'press': {'mouth-compression': .9}, 'bite': {'mouth-upward-retraction': .30, 'mouth-part-later': .30, 'mouth-elevation': .55}}

def tris(o):
    """Triangles with one point per corner that differs in uv: place, normal, uv, index."""
    me = o.data; me.calc_loop_triangles(); L = np.array([t.loops[:] for t in me.loop_triangles]).ravel(); LV = np.zeros(len(me.loops), np.int64); me.loops.foreach_get('vertex_index', LV)
    uv = np.zeros(len(me.loops) * 2, np.float32); me.uv_layers.active.data.foreach_get('uv', uv); uv = uv.reshape(-1, 2); P = cos(o)
    N = np.zeros(len(me.loops) * 3, np.float32); me.corner_normals.foreach_get('vector', N); N = N.reshape(-1, 3)
    key = np.concatenate([LV[L, None], np.round(uv[L] * 8192)], 1).astype(np.int64); _, first, inv = np.unique(key, axis=0, return_index=True, return_inverse=True); l = L[first]
    return LV[l], P[LV[l]], N[l], uv[l], inv.reshape(-1, 3)

def tangents(P, N, U, I):
    a, b, c = P[I[:, 0]], P[I[:, 1]], P[I[:, 2]]; ua, ub, uc = U[I[:, 0]], U[I[:, 1]], U[I[:, 2]]; e1, e2 = b - a, c - a; d1, d2 = ub - ua, uc - ua
    r = d1[:, 0] * d2[:, 1] - d2[:, 0] * d1[:, 1]; r = np.where(np.abs(r) < 1e-12, 1e-12, r); t = (e1 * d2[:, 1:2] - e2 * d1[:, 1:2]) / r[:, None]; bt = (e2 * d1[:, 0:1] - e1 * d2[:, 0:1]) / r[:, None]
    ar = np.linalg.norm(np.cross(e1, e2), axis=1)[:, None]; t = t / (np.linalg.norm(t, axis=1, keepdims=True) + 1e-12) * ar; bt = bt / (np.linalg.norm(bt, axis=1, keepdims=True) + 1e-12) * ar
    T, B = np.zeros_like(P), np.zeros_like(P)
    for k in range(3): np.add.at(T, I[:, k], t); np.add.at(B, I[:, k], bt)
    T -= N * (T * N).sum(1, keepdims=True); T /= np.linalg.norm(T, axis=1, keepdims=True) + 1e-12; s = np.sign((np.cross(N, T) * B).sum(1)); s[s == 0] = 1; return np.concatenate([T, s[:, None]], 1).astype(np.float32)

def weights(o, vi, P, fore):
    """Four bones for every point. Part of the forearm turns with the hand."""
    names = [g.name for g in o.vertex_groups]; W = np.zeros((len(o.data.vertices), len(BONES)), np.float32)
    for v in o.data.vertices:
        for g in v.groups:
            n = names[g.group]
            if n == 'spine_02': W[v.index, 1] += g.weight * .35; W[v.index, 2] += g.weight * .65
            elif n in FROM: W[v.index, BONES.index(FROM[n])] += g.weight
    if o.name.startswith(('shirt', 'trousers')): W = soften(o, W / (W.sum(1, keepdims=True) + 1e-9), 9 if o.name.startswith('shirt') else 2)
    if o.name.startswith('trousers'): LOWER['t'] = cKDTree(cos(o)); LOWER['w'] = W
    if o.name.startswith('shirt') and 't' in LOWER:
        C = cos(o); d, i = LOWER['t'].query(C, k=4); q = LOWER['w'][i].mean(1); k = (1 - ss(LOWER['z'], LOWER['z'] + .10, C[:, 2])) * (1 - ss(.05, .10, d[:, 0])); W = W * (1 - k[:, None]) + q * k[:, None]
        # the end of a shirt is one piece round both legs: it goes over from one leg to the other little by little, and never tears in the middle
        LS = [BONES.index('leg_' + q) for q in 'lr']; T = W[:, LS].sum(1); r_ = ss(-.17, .17, C[:, 0]); W[:, LS[0]], W[:, LS[1]] = T * r_, T * (1 - r_)
        # it hangs from the hips: a leg only pushes it a little from inside, and before the seat it hangs straight down
        k = np.ones(len(C)) if LOWER['long'] else .42 * ss(.015, .11, np.abs(C[:, 0]));                       # a long shirt goes with the legs W[:, BONES.index('pelvis')] += W[:, LS].sum(1) * (1 - k); W[:, LS] *= k[:, None]
    if o.name.startswith(('shirt', 'trousers')):                              # the waist turns little by little, and shirt and trousers turn alike
        z = cos(o)[:, 2]; f = 1 - ss(fore['z'][0] - .01, fore['z'][0] + .10, z); LG = [BONES.index('leg_' + q) for q in 'lr']; T = W[:, :3].sum(1) + W[:, LG].sum(1) * (1 - f); W[:, LG] *= f[:, None]; a = ss(fore['z'][1] - .11, fore['z'][1] + .11, z); b = np.minimum(a, ss(fore['z'][2] - .11, fore['z'][2] + .11, z)); W[:, 0] = T * (1 - a); W[:, 1] = T * (a - b); W[:, 2] = T * b
    W = halves(W, cos(o)); W = W[vi]
    for s, sg in (('l', 1), ('r', -1)):
        a, b = fore[s]; t = np.clip((P - a) @ (b - a) / ((b - a) @ (b - a)), 0, 1); k = ss(.15, 1.0, t); f = BONES.index('fore_' + s); w = W[:, f].copy(); W[:, BONES.index('twist_' + s)] += w * k; W[:, f] = w * (1 - k)
        a, b = fore['a' + s]; t = (P - a) @ (b - a) / ((b - a) @ (b - a)); k = 1 - ss(.05, .85, t); f = BONES.index('arm_' + s); w = W[:, f].copy(); W[:, BONES.index('armt_' + s)] += w * k; W[:, f] = w * (1 - k)
    ix = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, ix, 1); w[w < .02] = 0; t = w.sum(1, keepdims=True); bad = t[:, 0] == 0; w[bad] = [1, 0, 0, 0]; ix[bad] = 2; w /= w.sum(1, keepdims=True); return ix.astype(np.int32), w.astype(np.float32)

LOWER = {}
def halves(W, C):
    """Where two bones share a point, a third one that stands half way takes most of it."""
    ix = BONES.index
    for s, sg in (('l', 1), ('r', -1)):
        on = C[:, 0] * sg > -.004
        for name, a, c in (('half_s', ['arm_' + s], ['chest', 'clav_' + s, 'spine']), ('half_e', ['fore_' + s], ['arm_' + s]), ('half_k', ['shin_' + s], ['leg_' + s])):
            a, c = [ix(x) for x in a], [ix(x) for x in c]; A, B = W[:, a].sum(1), W[:, c].sum(1); T = A + B; q = A / (T + 1e-9); k = on & (A > .004) & (B > .004)
            W[:, a] *= np.where(k, np.maximum(0, 2 * q - 1) / (q + 1e-9), 1)[:, None]; W[:, c] *= np.where(k, np.maximum(0, 1 - 2 * q) / (1 - q + 1e-9), 1)[:, None]; W[:, ix(name + s)] += np.where(k, T * (1 - np.abs(2 * q - 1)), 0)
    # the hips: in the middle of the seat both sides have the same share, so no seam opens there when the legs stand apart
    a, c = [ix('leg_l'), ix('leg_r')], [ix('pelvis'), ix('spine')]; A, B = W[:, a].sum(1), W[:, c].sum(1); T = A + B; q = A / (T + 1e-9); H = T * (1 - np.abs(2 * q - 1)); m = np.clip((C[:, 0] + .03) / .06, 0, 1); m = m * m * (3 - 2 * m)
    W[:, a] *= (np.maximum(0, 2 * q - 1) / (q + 1e-9))[:, None]; W[:, c] *= (np.maximum(0, 1 - 2 * q) / (1 - q + 1e-9))[:, None]; W[:, ix('half_hl')] += H * m; W[:, ix('half_hr')] += H * (1 - m)
    return W

def soften(o, W, rounds):
    """Neighbours share their bones, so cloth bends in curves and does not tear at a joint."""
    e = np.array([x.vertices[:] for x in o.data.edges]); n = len(W); cnt = np.bincount(e.ravel(), minlength=n)[:, None] + 1e-9
    for _ in range(rounds):
        A = np.zeros_like(W); np.add.at(A, e[:, 0], W[e[:, 1]]); np.add.at(A, e[:, 1], W[e[:, 0]]); W = W * .4 + A / cnt * .6
    return W

def dec(o, ratio, keep=None):
    only(o); m = o.modifiers.new('d', 'DECIMATE'); m.ratio = ratio; m.use_symmetry = False
    if 'rim' in o.vertex_groups: m.vertex_group = 'rim'; m.invert_vertex_group = True; m.vertex_group_factor = 3.0
    bpy.ops.object.modifier_apply(modifier='d')
def smooth_all(o): o.data.polygons.foreach_set('use_smooth', [True] * len(o.data.polygons))
def T3(o):
    o.data.calc_loop_triangles(); return np.array([t.vertices[:] for t in o.data.loop_triangles])

class Game:
    def __init__(g, p, out, wear, tex=1024):
        g.p, g.out, g.wear, g.tex = p, out, wear, tex; B = p.rig.data.bones; g.rest = {b: np.array(B[SRC[b]].head_local) for b in BONES}
        g.fore = {s: (g.rest['fore_' + s], g.rest['hand_' + s]) for s in 'lr'}; g.fore.update({'a' + s: (g.rest['arm_' + s], g.rest['fore_' + s]) for s in 'lr'}); g.parts = []; g.fore['z'] = [g.rest[b][2] for b in ('pelvis', 'spine', 'chest')]; print('WAIST', g.fore['z'])
    def build(g):
        p = g.p; hi = {}
        for o, f in ((p.shirt_o, p.shirt_hi), (p.trousers_o, p.trousers_hi), (p.shoes_o, p.shoes_o)): smooth_all(o); smooth_all(f); hi[o.name] = (cos(f), T3(f), np.array([v.normal[:] for v in f.data.vertices], np.float32))
        # what can be seen of the skin
        o = p.skin_o; c = np.array([f.center[:] for f in o.data.polygons]); sl = g.wear.get('sleeve', .62); arm = p.limb('l-shoulder', 'l-elbow', c); fa = p.limb('l-elbow', 'l-hand', c); far = p.on_arm(c)
        zc = p.shirt_o.data and np.array(cos(p.shirt_o))[:, 2].max(); vis = np.where(far, (arm > sl - .28) if sl <= 1 else (fa > sl - 1.22), c[:, 2] > zc - .085)
        bm = bmesh.new(); bm.from_mesh(o.data); bm.faces.ensure_lookup_table(); bmesh.ops.delete(bm, geom=[f for f in bm.faces if not vis[f.index]], context='FACES'); bm.to_mesh(o.data); bm.free(); smooth_all(o)
        full = cos(o).copy(); shapes = g.faces(o)
        # hands and scalp need fewer points than the face
        vg = o.vertex_groups.new(name='thin'); X = np.abs(full[:, 0]); eye = p.j['l-eye']; fr = 1 - np.clip(np.linalg.norm((full - [0, eye[1], eye[2] - .03]) / [1.0, 1.15, 1.0], axis=1) / .115, 0, 1); hand = ss(p.j['l-hand'][0] - .03, p.j['l-hand'][0] + .01, X) * (full[:, 2] < p.j['l-elbow'][2]); keep = np.maximum(ss(0, .5, fr), g.wear.get('hands', .8) * hand); zh = (full[:, 2] - p.chin) / p.H; keep = np.maximum(keep, (X > p.half * .90) * (zh > .22) * (zh < .62) * (full[:, 1] > eye[1] + .035) * (full[:, 1] < eye[1] + .125))      # and an ear is more than a flat leaf
        for i, k in enumerate(keep): vg.add([i], float(max(.0, 1 - k)), 'REPLACE')
        only(o)
        if g.wear.get('skin_ratio', .68) < 1: m = o.modifiers.new('d', 'DECIMATE'); m.ratio = g.wear.get('skin_ratio', .68); m.vertex_group = 'thin'; m.vertex_group_factor = g.wear.get('thin', 1.6); bpy.ops.object.modifier_apply(modifier='d')
        o.vertex_groups.remove(o.vertex_groups['thin'])
        near = cKDTree(full); d, ix = near.query(cos(o), k=3); w = 1 / (d + 1e-6); w /= w.sum(1, keepdims=True); sh = {k: (v[ix] * w[..., None]).sum(1) for k, v in shapes.items()}
        # clothes: fewer points, one picture for all three
        zt = cos(p.shirt_o)[:, 2].min() + g.wear.get('under', .085); t = p.trousers_o; bm = bmesh.new(); bm.from_mesh(t.data); bmesh.ops.delete(bm, geom=[f for f in bm.faces for c_ in [f.calc_center_median()] if c_.z > zt - (g.wear.get('under', .085) - .012) * max(0, 1 - abs(c_.x) / .13) * (c_.y > .0)], context='FACES'); bm.to_mesh(t.data); bm.free()
        [g.rims(o) for o in (p.shirt_o, t)]; [dec(q, r_) for q, n_ in ((p.shirt_o, 5200), (t, 3600)) for r_ in [g.wear.get('fine', 1.0) * n_ / len(T3(q))] if r_ < .85]; dec(p.shoes_o, 2000 / len(T3(p.shoes_o)))
        for o in (p.shirt_o, t, p.shoes_o):
            for u in list(o.data.uv_layers): o.data.uv_layers.remove(u)
            o.data.uv_layers.new(name='UV'); smooth_all(o); g.seams(o)
        bpy.ops.object.select_all(action='DESELECT'); L = [p.shirt_o, t, p.shoes_o]; [o.select_set(True) for o in L]; bpy.context.view_layer.objects.active = L[0]
        bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.select_all(action='SELECT'); bpy.ops.uv.average_islands_scale(); bpy.ops.uv.pack_islands(margin=.004, rotate=True); bpy.ops.object.mode_set(mode='OBJECT')
        cloth = [tris(o) for o in L]; skin = tris(p.skin_o); g.bake(cloth, L, hi, skin); cloth, skin = g.tuck(L, cloth, skin)
        skin, sh, Ws = g.mouth(p.skin_o, skin, sh, full, shapes)
        g.add('skin', p.skin_o, skin, shapes=sh, W=Ws); g.join('cloth', L, cloth); g.plain('eyes', p.eyes_o); g.plain('lashes', p.lash_o, near, shapes); g.plain('hair', p.hair_o, col=True); g.shade(L); g.save()

    def rims(g, o):
        """Hems and collars become clean lines: each edge is smoothed along itself, and keeps its points when the rest gets lighter."""
        bm = bmesh.new(); bm.from_mesh(o.data); rim = [v for v in bm.verts if v.is_boundary]; near = {v: [e.other_vert(v) for e in v.link_edges if e.is_boundary] for v in rim}
        for it in range(24):
            new = {v: v.co * .5 + (n[0].co + n[1].co) * .25 for v, n in near.items() if len(n) == 2}
            for v, c in new.items(): v.co = c
        ring = set(rim); inner = {w for v in rim for e in v.link_edges for w in [e.other_vert(v)]} - ring
        for it in range(3):
            for v in inner: v.co = v.co * .5 + sum((e.other_vert(v).co for e in v.link_edges), V((0, 0, 0))) / len(v.link_edges) * .5
        idx = [v.index for v in rim]; idx2 = [v.index for v in inner]; bm.to_mesh(o.data); bm.free(); vg = o.vertex_groups.new(name='rim'); vg.add(idx, .75, 'REPLACE'); vg.add(idx2, .4, 'REPLACE')

    def tuck(g, L, cloth, skin):
        """What lies under the shirt goes a little inward, so it never shows through."""
        p = g.p; S = cos(p.shirt_o); hem = S[:, 2].min(); LOWER.clear(); LOWER['z'] = hem + .16; LOWER['long'] = hem < p.j['l-upper-leg'][2] - .11; zc = np.percentile(S[np.abs(S[:, 0]) < .08][:, 2], 99); weights(p.trousers_o, np.arange(1), np.zeros((1, 3)), g.fore)
        vi, P, N, U, I = cloth[1]; k = ss(hem - .015, hem + .035, P[:, 2]); back = ss(-.02, .06, P[:, 1]); P = P - N * (k * (.024 + .018 * back))[:, None]; cloth[1] = (vi, P, N, U, I)
        vi, P, N, U, I = skin; sh, el = p.j['l-shoulder'], p.j['l-elbow']; far = p.on_arm(P); near, _ = cKDTree(S).query(P); neck = ~far & (P[:, 2] < zc + .02); d = S[cKDTree(S).query(P)[1]] - P; under = (d * N).sum(1) > -.002
        k = np.where(neck & under & (P[:, 2] < zc - .012), .012, 0) + np.where(far & under & (near < .03) & (p.limb('l-shoulder', 'l-elbow', P) < g.wear.get('sleeve', .62) - .05), .008, 0)
        P = P - N * k[:, None]; bm = bmesh.new(); bm.from_mesh(p.shirt_o.data); rim = np.array([v.co[:] for v in bm.verts if v.is_boundary and v.co.z > p.j['neck'][2] - .10 and abs(v.co.x) < .13]); SN = np.array([v.normal[:] for v in bm.verts]); bm.free()
        if len(rim) > 8:
            ang = lambda q: np.arctan2(q[:, 1] - p.j['neck'][1], q[:, 0]); a = ang(rim); o_ = np.argsort(a); edge = np.interp(ang(P), a[o_], rim[o_, 2], period=2 * math.pi); d, i = cKDTree(S).query(P); s = ((P - S[i]) * SN[i]).sum(1)
            low = ~far & (P[:, 2] < edge - .001) & (d < .05); need = np.where(low, np.clip(s + np.interp(edge - P[:, 2], [0, .02], [.003, .012]), 0, .035), 0); P = P - SN[i] * need[:, None]
        return cloth, (vi, P, N, U, I)

    def seams(g, o):
        if o != g.p.shoes_o: return g.pattern(o)
        only(o); bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.smart_project(angle_limit=math.radians(80), island_margin=.004); bpy.ops.object.mode_set(mode='OBJECT')

    def pattern(g, o):
        """Cut like a tailor cuts: front, back, two halves of each sleeve or leg. Few large pieces, no crumbs."""
        p = g.p; me = o.data; c = np.array([f.center[:] for f in me.polygons]); n = np.array([f.normal[:] for f in me.polygons]); lab = np.zeros(len(c), int)
        if o == p.shirt_o:
            sh, el = p.j['l-shoulder'], p.j['l-elbow']; ax = (el - sh) / np.linalg.norm(el - sh); q = np.stack([np.abs(c[:, 0]), c[:, 1], c[:, 2]], 1) - sh; t = q @ ax; arm = g.sleeve(c) > .5
            z = np.linspace(c[:, 2].min(), c[:, 2].max(), 24); m = np.array([np.mean([b[:, 1].min(), b[:, 1].max()]) if len(b) > 3 else np.nan for b in (c[~arm & (np.abs(c[:, 2] - h) < .035)] for h in z)]); ok = ~np.isnan(m); back = c[:, 1] > np.interp(c[:, 2], z[ok], m[ok])
            rad = q - t[:, None] * ax; lab = np.where(arm, 2 + 2 * (c[:, 0] > 0) + (rad[:, 1] > 0), back * 1)
        else:
            an, kn, hi = p.j['l-ankle'], p.j['l-knee'], p.j['l-upper-leg']; y0 = np.interp(c[:, 2], [an[2], kn[2], hi[2]], [an[1], kn[1], hi[1]]); lab = 2 * (c[:, 0] > 0) + (c[:, 1] > y0)
        fe = {}
        for f in me.polygons:
            for k in f.edge_keys: fe.setdefault(k, []).append(f.index)
        for _ in range(4):                                                    # single faces join their neighbours, so seams run straight
            new = lab.copy()
            for f in me.polygons:
                nb = [lab[j] for k in f.edge_keys for j in fe[k] if j != f.index]
                if nb and nb.count(lab[f.index]) <= len(nb) // 2 - (len(nb) % 2 == 0): new[f.index] = max(set(nb), key=nb.count)
            lab = new
        for e in me.edges: fs = fe.get(tuple(sorted(e.vertices)), []); e.use_seam = bool(len(fs) == 2 and lab[fs[0]] != lab[fs[1]])
        only(o); bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.unwrap(method='ANGLE_BASED', margin=.004); bpy.ops.object.mode_set(mode='OBJECT'); print('PATTERN', o.name, len(set(lab.tolist())), 'pieces', len(c), 'faces')

    def faces(g, o):
        """How each expression moves every point of the head."""
        p = g.p; full = p.co; base = TargetService; res = {}; near = cKDTree(full[:13380]); ix = near.query(cos(o))[1]; h = p.h
        import gzip
        for name, mixd in SHAPES.items():
            D = np.zeros_like(full)
            for unit, w in mixd.items():
                f = '/home/claude/engine/mpfb2/src/mpfb/data/targets/expression/units/caucasian/%s.target.gz' % unit
                for ln in gzip.open(f, 'rt'):
                    q = ln.split()
                    if len(q) == 4 and q[0].isdigit(): D[int(q[0])] += np.array([float(q[1]), -float(q[3]), float(q[2])]) * .1 * w
            res[name] = D[ix].astype(np.float32)
        return res

    def bake(g, cloth, L, hi, skin):
        W = g.tex; p = g.p; col = np.zeros((W, W, 3), np.float32); nor = np.zeros((W, W, 3), np.float32); nor[..., 2] = 1; mask = np.zeros((W, W), np.uint8); ao = np.ones((W, W), np.float32)
        # everything that can throw a shadow on the person
        V_, F_, k = [], [], 0
        for o in [p.skin_o] + L: v, f = cos(o), T3(o); V_.append(v); F_.append(f + k); k += len(v)
        near = trimesh.Trimesh(np.concatenate(V_), np.concatenate(F_), process=False); rng = np.random.default_rng(0)
        def shut(P, N, n=48, far=.35):
            """How open a place is to the sky, 0 to 1."""
            acc = np.zeros(len(P)); wt = 0; up = np.where(np.abs(N[:, 2:3]) < .9, [[0, 0, 1.]], [[1., 0, 0]]); t = np.cross(up, N); t /= np.linalg.norm(t, axis=1, keepdims=True); b = np.cross(N, t); O = P + N * .004
            for i in range(n):
                r = math.sqrt((i + .5) / n); a = i * 2.39996 + rng.random(len(P)) * 6.28; d = t * (r * np.cos(a))[:, None] + b * (r * np.sin(a))[:, None] + N * math.sqrt(1 - r * r)
                hit = near.ray.intersects_any(O, d) if False else near.ray.intersects_first(O, d) >= 0; acc += ~hit
            return acc / n
        g.hem = cos(p.shirt_o)[:, 2].min()
        for o, (vi, P, N, U, I) in zip(L, cloth):
            hp, hf, hn = hi[o.name]; hm = trimesh.Trimesh(hp, hf, process=False); T = tangents(P, N, U, I); val = np.concatenate([P, N, T], 1)[I]; M, m = raster(U[I], val, W, W); y, x = np.nonzero(m); q = M[y, x]
            pp, nn, tt, sg = q[:, :3], q[:, 3:6], q[:, 6:9], q[:, 9]; nn = nn / np.linalg.norm(nn, axis=1, keepdims=True); off = .018
            loc, ri, ti = hm.ray.intersects_location(pp + nn * off, -nn, multiple_hits=False); dd = np.linalg.norm(loc - pp[ri], axis=1); ok = dd < off * 1.05; ri, ti, loc = ri[ok], ti[ok], loc[ok]
            bc = trimesh.triangles.points_to_barycentric(hm.triangles[ti], loc); hnr = (hn[hf[ti]] * bc[..., None]).sum(1); hnr /= np.linalg.norm(hnr, axis=1, keepdims=True) + 1e-9; fl = (hnr * nn[ri]).sum(1) < 0; hnr[fl] *= -1
            tb = tt - nn * (tt * nn).sum(1, keepdims=True); tb /= np.linalg.norm(tb, axis=1, keepdims=True) + 1e-9; bb = np.cross(nn, tb) * np.sign(sg)[:, None]
            tn = np.stack([(hnr * tb[ri]).sum(1), (hnr * bb[ri]).sum(1), np.maximum((hnr * nn[ri]).sum(1), .2)], 1); nor[y[ri], x[ri]] = tn / np.linalg.norm(tn, axis=1, keepdims=True)
            av = shut(pp, nn, 40); ao[y, x] = np.where((o.name.startswith('trousers')) & (pp[:, 2] > cos(p.shirt_o)[:, 2].min() - .01), np.maximum(av, .55), av); ap = p.j['l-shoulder']; arm_pit = np.exp(-(np.linalg.norm(np.stack([np.abs(pp[:, 0]) - ap[0] + .01, pp[:, 1] - ap[1], pp[:, 2] - ap[2] + .09], 1), axis=1) / .10) ** 2); arm_pit = np.minimum(1, arm_pit * 1.6) * o.name.startswith('shirt'); ao[y, x] = ao[y, x] * (1 - arm_pit) + np.maximum(ao[y, x], .74) * arm_pit; q_ = nor[y, x] * (1 - arm_pit[:, None]) + np.array([0, 0, 1.]) * arm_pit[:, None]; nor[y, x] = q_ / np.linalg.norm(q_, axis=1, keepdims=True); Pm = np.zeros((W, W, 3), np.float32); Pm[y, x] = pp; Nm = np.zeros((W, W, 3), np.float32); Nm[y, x] = nn; g.sl_map = None
            if o.name.startswith('shirt'): g.sleeve(P[:1]); g.sl_map = raster(U[I], g.sl_[1][vi].astype(np.float32)[:, None][I], W, W)[0].reshape(W, W)
            c = getattr(g, 'paint_' + o.name.split('.')[0])(Pm, Nm, m); col[m > 0] = c[m > 0]; mask |= m
        nor = cv2.GaussianBlur(nor, (0, 0), .6); nor /= np.linalg.norm(nor, axis=2, keepdims=True); ao = cv2.GaussianBlur(bleed(ao.astype(np.float32), mask, 4), (0, 0), 1.0); ao = np.clip(ao * 1.12, .30, 1)
        g.write(bleed(col, mask), bleed(ao, mask), 'cloth_c'); g.write(bleed(nor, mask) * .5 + .5, None, 'cloth_n')
        vi, P, N, U, I = skin; S = p.size; val = np.concatenate([P, N], 1)[I]; h = 512; M, m = raster(U[I], val, h, h); y, x = np.nonzero(m); nn = M[y, x, 3:6]; nn /= np.linalg.norm(nn, axis=1, keepdims=True); a = np.ones((h, h), np.float32); a[y, x] = shut(M[y, x, :3], nn, 64)
        X_ = np.zeros((h, h), bool); X_[y, x] = (np.abs(M[y, x, 0]) > p.j['l-shoulder'][0] * .6) & (M[y, x, 2] < p.chin - .02); a = np.where(X_, np.maximum(a, .58), a)      # hands and arms move out of the shade they were made in
        a = np.clip(cv2.resize(cv2.GaussianBlur(bleed(a, m, 6), (0, 0), .9), (W, W), interpolation=cv2.INTER_CUBIC) * 1.15, 0, 1)
        sk = cv2.resize(p.skin_c, (W, W), interpolation=cv2.INTER_AREA).copy(); y0, y1, x0, x1 = int(W * .945), int(W * .997), int(W * .645), int(W * .855)          # the teeth
        u_ = (np.arange(x0, x1) / W - .66) / .18 * 10; gap = np.abs(u_ - np.round(u_)); e_ = ss(.0, .13, gap)[None, :, None] * .30 + .70; gum = ss(W * .957, W * .963, np.arange(y0, y1))[:, None, None]
        sk[y0:y1, x0:x1] = (np.array([.90, .87, .80]) * e_) * gum + np.array([.62, .30, .28]) * (1 - gum); a[y0:y1, x0:x1] = .62; a[int(W * .54):int(W * .70), int(W * .79):int(W * .985)] = np.minimum(a[int(W * .54):int(W * .70), int(W * .79):int(W * .985)], .42)
        g.write(sk, a, 'skin_c'); n = cv2.resize(p.skin_n, (W, W), interpolation=cv2.INTER_AREA); g.write(n / np.linalg.norm(n, axis=2, keepdims=True) * .5 + .5, None, 'skin_n')
        g.write(cv2.resize(p.eye_c, (256, 256), interpolation=cv2.INTER_AREA), None, 'eye_c'); g.write(np.dstack([p.hair_l] * 3), p.hair_a, 'hair_c'); g.write(p.lash_c[..., :3], p.lash_c[..., 3], 'lash_c')

    def write(g, rgb, a, name):
        im = np.clip(rgb, 0, 1)[..., ::-1]; im = im if a is None else np.dstack([im, np.clip(a, 0, 1)]); cv2.imwrite('%s_%s.png' % (g.out, name), (im * 255 + .5).astype(np.uint8))

    # ---- cloth colours ----
    def weave(g, P, c, dirt=.0, k=1.0):
        n = noise(P, 30, 4); f = noise(P * [1, 1, 1], 700, 2); c = c * (1 + (n - .5) * .16 * k + (f - .5) * .20 * k)[..., None]
        if dirt: c = mix(c, np.array([.50, .38, .27], np.float32), dirt * ss(.45, .8, noise(P + 7, 9, 5)))
        return c
    def sleeve(g, P):
        """Is this place on a sleeve? Asks the nearest point of the shirt which bone carries it."""
        p = g.p
        if not hasattr(g, 'sl_'):
            o = p.shirt_o; names = [x.name for x in o.vertex_groups]; w = np.zeros(len(o.data.vertices))
            for v in o.data.vertices:
                for q in v.groups:
                    if names[q.group].startswith(('upperarm', 'lowerarm')): w[v.index] += q.weight
            e = np.array([x.vertices[:] for x in o.data.edges]); cnt = np.bincount(e.ravel(), minlength=len(w)) + 1e-9
            for _ in range(9): a = np.zeros_like(w); np.add.at(a, e[:, 0], w[e[:, 1]]); np.add.at(a, e[:, 1], w[e[:, 0]]); w = w * .4 + a / cnt * .6
            g.sl_ = (cKDTree(cos(o)), w)
        if getattr(g, 'sl_map', None) is not None and P.ndim == 3: return g.sl_map
        t, w = g.sl_; d, i = t.query(P.reshape(-1, 3), k=4); q = 1 / (d + 1e-4); q /= q.sum(1, keepdims=True); return (w[i] * q).sum(1).reshape(P.shape[:-1])
    def paint_shirt(g, P, N, m):
        w = g.wear; p = g.p; base = np.array(w['shirt'], np.float32); two = np.array(w.get('second', (.9, .88, .82)), np.float32); c = np.ones(P.shape, np.float32) * base; z = P[..., 2]; X = P[..., 0]; kind = w.get('pattern', 'plain')
        S = cos(p.shirt_o); hem = S[:, 2].min(); arm = p.limb('l-shoulder', 'l-elbow', P); far = g.sleeve(P) > .5; ch = p.j['l-shoulder'][2] - .105; neck = p.j['neck']
        body = ~far; A = lambda d, w=.0016: np.clip(.5 + d / w, 0, 1)                      # a clean edge, d metres inside
        L1 = np.linalg.norm(p.j['l-elbow'] - p.j['l-shoulder']); se = w.get('sleeve', .62)
        # the middle and the size of the body at every height, so that a seam runs down in one line
        Sb = S[np.abs(S[:, 0]) < p.j['l-shoulder'][0] - .01]; zz = np.linspace(hem, neck[2], 40); q_ = np.array([[(b[:, 1].min() + b[:, 1].max()) / 2, np.ptp(b[:, 1]) / 2, np.abs(b[:, 0]).max()] if len(b) > 5 else [np.nan] * 3 for b in (Sb[np.abs(Sb[:, 2] - h_) < .02] for h_ in zz)])
        for k_ in range(3): v_ = q_[:, k_]; ok_ = ~np.isnan(v_); v_[:] = np.interp(zz, zz[ok_], v_[ok_]); q_[:, k_] = np.polyval(np.polyfit(zz, v_, 3), zz)
        th = np.abs(np.arctan2((P[..., 1] - np.interp(z, zz, q_[:, 0])) / np.interp(z, zz, q_[:, 1]), np.abs(X) / np.interp(z, zz, q_[:, 2])))      # 0 at the side seam
        dark = np.array(w.get('panel', (.05, .12, .22)), np.float32)
        if kind == 'band':
            c = mix(c, two, body * np.maximum(A(np.minimum(z - ch + .055, ch + .01 - z)), A(np.minimum(z - ch - .020, ch + .032 - z)))); c = mix(c, two, far * A(np.minimum(arm - se + .20, se - .12 - arm) * L1))
        elif kind == 'sport':
            # a cricket shirt: dark sides with a thin white line, dark cuffs, a line across the shoulders
            sh_, el_ = p.j['l-shoulder'], p.j['l-elbow']; ax_ = np.abs(X); pit = sh_[2] - .125                                             # the side piece ends in a round arch under the arm
            u_ = P[..., 1] - np.interp(z, zz, q_[:, 0]); v_ = np.maximum(0, z - pit + .047); ds = .047 - np.hypot(u_, v_); flank = ax_ > .05; side = body * flank * A(ds); line = body * flank * A(.0032 - np.abs(ds + .0032)); c = mix(c, dark, side); c = mix(c, two, line)
            yc = np.interp(ax_, [neck[0], sh_[0], el_[0]], [neck[1], sh_[1], el_[1]]); top = z > np.interp(ax_, [0, sh_[0] - .06, sh_[0], el_[0]], [sh_[2] - .02, sh_[2] - .02, sh_[2] - .005, el_[2]])      # one strip from the collar over the shoulder to the cuff
            ds = .021 - np.abs(P[..., 1] - yc); c = mix(c, dark, top * A(ds)); c = mix(c, two, top * A(.0028 - np.abs(ds + .0028)))
            cu = far * A((arm - se + .115) * L1); c = mix(c, dark, cu); c = mix(c, two, far * A(.0032 - np.abs((arm - se + .135) * L1)))
            yoke = body * A(.0030 - np.abs(z - ch - .055 - .25 * np.maximum(0, .10 - np.abs(X)))) * (N[..., 1] > 0); c = mix(c, two, yoke * .9)
        elif kind == 'stripes': f_ = np.where(far, arm * .24, z) * 15 % 1; c = mix(c, two, A(np.minimum(f_, .34 - f_) / 15))
        elif kind == 'check':
            u = (np.where(np.abs(N[..., 1]) > .5, X, P[..., 1]) * 26) % 1; v = (np.where(far, arm * .24, z) * 26) % 1; c *= (1 - .22 * (u < .3) - .22 * (v < .3))[..., None]; c = mix(c, two, ((u > .6) & (u < .66) | (v > .6) & (v < .66)) * .6)
        elif kind == 'raglan': c = mix(c, two, A((np.abs(X) - p.j['l-shoulder'][0] - .03) * .8))
        def text(t, size, zc, back, colour):
            f = ImageFont.truetype([os.path.join(FONT, q) for q in os.listdir(FONT) if q.endswith('latin-700.ttf')][0], 240); im = Image.new('L', (1024, 320), 0); d = ImageDraw.Draw(im); b = d.textbbox((0, 0), t, font=f); d.text((512 - (b[0] + b[2]) / 2, 160 - (b[1] + b[3]) / 2), t, 255, font=f); a = np.array(im, np.float32) / 255
            u = (X * (-1 if back else 1)) / size * 240 + 512; v = 160 - (z - zc) / size * 240; k = cv2.remap(a, u.astype(np.float32), v.astype(np.float32), cv2.INTER_LINEAR); k = k * body * ((N[..., 1] > .15) if back else (N[..., 1] < -.15)); return mix(c, np.array(colour, np.float32), k * .95)
        if 'name' in w: c = text(w['name'], .075, ch + .045, True, w.get('ink', two))
        if 'number' in w: c = text(str(w['number']), .215, ch - .075, True, w.get('ink', two))
        if 'front' in w: c = text(w['front'], w.get('front_size', .075), ch - .02, False, w.get('ink', two))
        c = g.weave(P, c, w.get('dirt', .10)); st = lambda d: 1 - .30 * np.exp(-(d / .0011) ** 2)
        bm = bmesh.new(); bm.from_mesh(p.shirt_o.data); low = np.array([v.co[:] for v in bm.verts if v.is_boundary and v.co.z < hem + .09 and abs(v.co.x) < p.j['l-shoulder'][0] + .06]); bm.free(); dl = np.full(P.shape[:2], 1., np.float32)
        if len(low) > 2: k = body & (m > 0) & (z < hem + .14); dl[k] = cKDTree(np.concatenate([low, (low[1:] + low[:-1]) / 2])).query(P[k])[0]
        for e in (.018, .021): c *= st(dl - e)[..., None]
        L0 = np.linalg.norm(p.j['l-elbow'] - p.j['l-shoulder']); c *= np.where(far, st((arm - (w.get('sleeve', .62) - .085)) * L0), 1)[..., None]
        # the collar follows the real edge of the cloth
        bm = bmesh.new(); bm.from_mesh(p.shirt_o.data); rim = np.array([v.co[:] for v in bm.verts if v.is_boundary and v.co.z > neck[2] - .10 and abs(v.co.x) < .13]); bm.free(); rim = np.concatenate([rim, (rim[1:] + rim[:-1]) / 2]) if len(rim) > 2 else S[:1]
        d = np.full(P.shape[:2], 1., np.float32); k = body & (m > 0) & (z > neck[2] - .16); d[k] = cKDTree(rim).query(P[k])[0]; k = ss(.0205, .0185, d)
        c = mix(c, (dark if kind == 'sport' else two if w.get('collar', True) else base) * (1 - .12 * (np.sin(np.arctan2(P[..., 1] - neck[1], X) * 170) > 0))[..., None], k); c *= st(d - .0215)[..., None]; return np.clip(c, 0, 1)
    def paint_trousers(g, P, N, m):
        w = g.wear; p = g.p; c = np.ones(P.shape, np.float32) * np.array(w['trousers'], np.float32); z = P[..., 2]; hem = cos(p.trousers_o)[:, 2].min(); side = np.abs(P[..., 0]); hipx = np.interp(z, [p.j['l-ankle'][2], p.j['l-knee'][2], p.j['l-upper-leg'][2]], [p.j['l-ankle'][0], p.j['l-knee'][0], p.j['l-upper-leg'][0]]); ox = side - hipx
        ang = np.arctan2(P[..., 1] - np.interp(z, [p.j['l-ankle'][2], p.j['l-knee'][2], p.j['l-upper-leg'][2]], [p.j['l-ankle'][1], p.j['l-knee'][1], p.j['l-upper-leg'][1]]), ox)
        if 'pipe' in w: q_ = np.abs(ang); c = mix(c, np.array(w['pipe'], np.float32), np.clip(.5 + (.15 - q_) * 45, 0, 1) - (np.clip(.5 + (.045 - q_) * 45, 0, 1) if w.get('twice') else 0))
        c = g.weave(P, c, w.get('dirt', .10) * 1.2 + .25 * 0); fade = np.exp(-((z - p.j['l-knee'][2]) / .10) ** 2) * ss(0, -.05, P[..., 1]); c *= (1 + .22 * fade * w.get('worn', 1))[..., None]
        c = mix(c, np.array([.52, .40, .29], np.float32), ss(hem + .16, hem, z) * .30 * noise(P, 60, 3)); s = 1 - .30 * np.exp(-((z - hem - .02) / .0012) ** 2) - .25 * np.exp(-(ang / .012) ** 2); return np.clip(c * s[..., None], 0, 1)
    def paint_shoes(g, P, N, m):
        w = g.wear; p = g.p; q = p.shoe; X = np.abs(P[..., 0]); a = np.dstack([X, P[..., 1]]) - q['heel'][:2]; t = a @ q['d'] / q['ln']; s = a @ q['sd']; z = P[..., 2]; c = np.ones(P.shape, np.float32) * np.array(w.get('shoes', (.86, .85, .82)), np.float32); two = np.array(w.get('shoe2', (.16, .20, .30)), np.float32)
        mid = np.interp(t, [0, .5, 1], [0, .004, .004]); lace = (t > .40) & (t < .70) & (np.abs(s - mid) < .026) & (z > .035); c[lace] = c[lace] * .80; rows = lace & ((t * 26 % 1) < .42) & (np.abs(s - mid) < .021); c[rows] = [.95, .94, .90]
        c[(t > .80) & (z > .012)] *= .93; sw = (np.abs((t - .33) - (z - .02) * 4.0) < .035) & (z > .012) & (z < .062) & (np.abs(s - mid) > .022); c[sw] = two; c[(t < .10) & (z > .02)] = two; hole = (N[..., 2] > .55) & (t > .02) & (t < .36); c[hole] = [.10, .10, .11]
        sole = z < .0105; c[sole] = np.array(w.get('sole', (.88, .86, .80)), np.float32); c[(z < .0125) & (z > .0095)] *= .55; c[sole & (z < -q['th'] + .006)] *= .62
        return np.clip(g.weave(P, c, 0) * 1 + 0, 0, 1) * 1 if w.get('clean') else np.clip(mix(g.weave(P, c, 0), np.array([.55, .42, .30], np.float32), ss(.05, -.01, z) * .45 * ss(.3, .8, noise(P, 50, 4)) + .12), 0, 1)

    def mouth(g, o, skin, sh, full, shapes):
        """Ten upper teeth on a bow and a tongue. The teeth stay with the head, the tongue goes down with the jaw."""
        p = g.p; vi, P, N, U, I = skin; ix, w = weights(o, vi, P, g.fore); D = shapes['open']; mid = (np.abs(full[:, 0]) < .007) & (full[:, 2] > p.chin) & (full[:, 2] < p.ntip[2])
        A = full[mid]; d = D[mid]; k = A[:, 1] < A[:, 1].min() + .022; A, d = A[k], d[k]; up = A[d[:, 2] > -.0035]; lo = A[d[:, 2] < -.0075]; slit = .5 * (up[:, 2].min() + lo[:, 2].max()) if len(up) and len(lo) else p.chin + .20 * p.H
        near = A[np.abs(A[:, 2] - slit) < .010]; fr = near[:, 1].min(); jaw = d[:, 2].min(); print('MOUTH slit', round(slit - p.chin, 4), 'front', round(fr, 4), 'jaw', round(float(jaw), 4))
        PP, NN, UU, II = [], [], [], []; n = 10; a, b = .0215, .0200; hi_, lo_ = slit + .0105, slit + .0030
        def grid(f, uv, nu, nv):
            k = sum(map(len, PP)); q = np.array([[f(i / nu, j / nv) for i in range(nu + 1)] for j in range(nv + 1)]); PP.append(q[..., :3].reshape(-1, 3)); NN.append(q[..., 3:].reshape(-1, 3)); UU.append(np.array([[uv(i / nu, j / nv) for i in range(nu + 1)] for j in range(nv + 1)]).reshape(-1, 2))
            II.append(np.array([t for j in range(nv) for i in range(nu) for m in [k + j * (nu + 1) + i] for t in ((m, m + 1, m + nu + 2), (m, m + nu + 2, m + nu + 1))]))
        def tooth(u, v):
            ph = math.radians(-74 + 148 * u); q = (u * n) % 1.0 if 0 < u < 1 else 0; bulge = .0007 * math.sin(math.pi * q) * math.sin(math.pi * min(1, v + .15)); low = lo_ + (.0011 if abs(u - .5) > .11 else 0) + .0012 * (abs(u - .5) > .33)
            nx, ny = math.sin(ph) * b, -math.cos(ph) * a; l = math.hypot(nx, ny); nx, ny = nx / l, ny / l
            return [a * math.sin(ph) + nx * bulge, fr + .0092 + b * (1 - math.cos(ph)) + ny * bulge, hi_ + (low - hi_) * v, nx + .35 * math.cos(math.pi * q) * -ny * .0, ny, -.15 + .3 * (.5 - v)]
        grid(tooth, lambda u, v: (.66 + .18 * u, .045 - .036 * v), n * 4, 2)
        def tongue(u, v):
            x, y = (u - .5) * 2, v; h = math.sqrt(max(0, 1 - x * x)); return [x * .0150, fr + .012 + .030 * y, slit - .0075 + .0050 * h * (.55 + .45 * math.sin(min(1, y * 1.6) * math.pi * .5)) - .0012 * math.exp(-(x / .12) ** 2), x * .5, -.4 * (1 - y), 1.]
        grid(tongue, lambda u, v: (.86 + .10 * u, .400 + .03 * v), 6, 4)
        T_, NT = len(PP[0]), len(PP[0]) + len(PP[1]); X = np.concatenate(PP).astype(np.float32); Q = np.concatenate(NN).astype(np.float32); Q /= np.linalg.norm(Q, axis=1, keepdims=True); base = len(P); old = max(len(v) for v in sh.values()); J = np.concatenate(II)
        fn = np.cross(X[J[:, 1]] - X[J[:, 0]], X[J[:, 2]] - X[J[:, 0]]); flip = (fn * Q[J].mean(1)).sum(1) < 0; J[flip] = J[flip][:, ::-1]
        out = {}
        for k, v in sh.items():
            e = np.zeros((NT, 3), np.float32); e[T_:, 2] = {'open': jaw * .80, 'wide': jaw * .16, 'round': jaw * .28}.get(k, 0); e[T_:, 1] = {'open': .002}.get(k, 0); e[:T_, 2] = {'open': -.0052, 'wide': -.0040, 'smile': -.0030, 'round': -.0028, 'bite': -.0034}.get(k, 0); out[k] = np.concatenate([v, e])
        ix2 = np.zeros((NT, 4), np.int32); ix2[:, 0] = 4; w2 = np.zeros((NT, 4), np.float32); w2[:, 0] = 1
        return (np.concatenate([vi, old + np.arange(NT)]), np.concatenate([P, X]).astype(np.float32), np.concatenate([N, Q]).astype(np.float32), np.concatenate([U, np.concatenate(UU)]).astype(np.float32), np.concatenate([I, base + J])), out, (np.concatenate([ix, ix2]), np.concatenate([w, w2]))

    # ---- meshes ----
    def add(g, name, o, t, shapes=None, col=None, W=None):
        vi, P, N, U, I = t; ix, w = W or weights(o, vi, P, g.fore); T = tangents(P, N, U, I); g.parts.append(dict(name=name, P=G(P), N=G(N), T=np.concatenate([G(T[:, :3]), T[:, 3:]], 1), U=np.stack([U[:, 0], 1 - U[:, 1]], 1), I=I[:, ::-1], ix=ix, w=w, col=col if col is not None else np.ones((len(P), 4), np.float32), sh={k: G(v[vi]) for k, v in (shapes or {}).items()})); print('PART', name, 'points', len(P), 'tris', len(I))
    def join(g, name, L, ts):
        V_, k = [[] for _ in range(7)], 0
        for o, (vi, P, N, U, I) in zip(L, ts):
            ix, w = weights(o, vi, P, g.fore)
            for a, x in zip(V_, (vi, P, N, U, I + k, ix, w)): a.append(x)
            k += len(P)
        vi, P, N, U, I, ix, w = [np.concatenate(a) for a in V_]; g.add(name, None, (vi, P, N, U, I), W=(ix, w))
    def plain(g, name, o, near=None, shapes=None, col=False):
        smooth_all(o); t = tris(o); ix = np.zeros((len(t[1]), 4), np.int32); ix[:, 0] = 4; w = np.zeros((len(t[1]), 4), np.float32); w[:, 0] = 1; c = None; sh = None
        if col: a = np.zeros(len(o.data.vertices) * 4, np.float32); o.data.color_attributes['shade'].data.foreach_get('color', a); c = np.clip(a.reshape(-1, 4)[t[0]] * .6, 0, 1); c[:, 3] = 1
        if name == 'hair':                                                    # a braid lies on the chest and does not turn with the head
            z = t[1][:, 2]; k = ss(g.p.chin + .035, g.p.chin - .10, z) if g.p.spec.get('chest_hair') else np.zeros(len(z)); ix[:, 1] = 2; w[:, 0] = 1 - k; w[:, 1] = k
        if near is not None: i = near.query(cos(o))[1]; sh = {k: v[i] for k, v in shapes.items()}
        g.add(name, o, t, shapes=sh, col=c, W=(ix, w))
    def shade(g, L):
        """A rough body of few triangles that only throws the shadow."""
        c = []
        for o in [g.p.skin_o] + L:
            q = o.copy(); q.data = o.data.copy(); bpy.context.collection.objects.link(q)
            if q.data.shape_keys: q.shape_key_clear()
            for u in list(q.data.uv_layers): q.data.uv_layers.remove(u)
            q.data.uv_layers.new(name='UV'); dec(q, .22 if o in L else .12); c.append(q)
        [q.data.uv_layers.active.data.foreach_set('uv', np.zeros(len(q.data.loops) * 2, np.float32)) for q in c]; ts = [tris(q) for q in c]; g.join('shade', c, ts)
    def save(g):
        """One file: joints, then every part. Read by look/make/bake.gd."""
        with open(g.out + '.man', 'wb') as f:
            head = dict(bones=BONES, rest=[[float(x) for x in G(g.rest[b])] for b in BONES], tips={s: [float(x) for x in G(np.array(g.p.rig.data.bones['middle_01_' + s].head_local))] for s in 'lr'}, sole=g.p.shoe['th'], top=float(g.p.top), cap=getattr(g.p, 'hair_cap', 0), parts=[dict(name=q['name'], points=len(q['P']), tris=len(q['I']), shapes=list(q['sh'])) for q in g.parts])
            j = json.dumps(head).encode(); f.write(struct.pack('<I', len(j)) + j)
            for q in g.parts:
                for k, t in (('P', '<f4'), ('N', '<f4'), ('T', '<f4'), ('U', '<f4'), ('col', '<f4'), ('ix', '<i4'), ('w', '<f4'), ('I', '<i4')): f.write(np.ascontiguousarray(q[k]).astype(t).tobytes())
                for k in q['sh']: f.write(q['sh'][k].astype('<f4').tobytes())
        print('SAVED', g.out, os.path.getsize(g.out + '.man'))
