"""Tools for the places of chapter 2: a small workshop around Blender (as a Python library).
Game x, y, z are Blender x, z, -y: the bowler stands toward +y. Light is the light of the game (look/hours.gd, "day"),
so what is rendered here and what the game lights itself stand side by side without a seam."""
import math, os, sys, pathlib
import bpy, bmesh, mathutils
import numpy as np

SRC = pathlib.Path(os.environ.get('PHOTO_SRC', '/home/claude/src'))
OUT = pathlib.Path(__file__).resolve().parents[2] / 'baked'
WORK = pathlib.Path(os.environ.get('WORLD_WORK', '/home/claude/work/world')); WORK.mkdir(parents=True, exist_ok=True)
SUN = np.array([-.6576, -.4583, .5979])                       # to the sun, in Blender's space
SUN_LIGHT, SKY_UP, SKY_SIDE, BACK = (3.10, 2.86, 2.44), (.36, .48, .76), (.66, .72, .80), (.52, .43, .33)
V = mathutils.Vector


def fresh():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    s.render.engine = 'CYCLES'
    s.cycles.device = 'CPU'
    s.view_settings.view_transform = 'Raw'
    s.render.film_transparent = True
    s.cycles.max_bounces = 6
    s.cycles.diffuse_bounces = 3
    s.cycles.transparent_max_bounces = 12
    s.cycles.caustics_reflective = s.cycles.caustics_refractive = False
    return s


def daylight(sun=1.0, sky=1.0):
    """The sun of the game and a sky that gives the same light as the one in the shaders."""
    s = bpy.context.scene
    l = bpy.data.objects.new('sun', bpy.data.lights.new('sun', 'SUN'))
    l.data.energy = math.pi * sun * max(SUN_LIGHT)
    l.data.color = [c / max(SUN_LIGHT) for c in SUN_LIGHT]
    l.data.angle = .012
    l.rotation_euler = V(SUN).to_track_quat('Z', 'Y').to_euler()
    s.collection.objects.link(l)
    w = bpy.data.worlds.new('sky')
    s.world = w
    w.use_nodes = True
    t = w.node_tree
    bg = t.nodes['Background']
    bg.inputs[1].default_value = sky
    geo = t.nodes.new('ShaderNodeTexCoord')
    sep = t.nodes.new('ShaderNodeSeparateXYZ')
    ramp = t.nodes.new('ShaderNodeValToRGB')
    t.links.new(geo.outputs['Generated'], sep.inputs[0])
    t.links.new(sep.outputs[2], ramp.inputs[0])
    e = ramp.color_ramp.elements
    e[0].position, e[0].color = .0, (*SKY_SIDE, 1)
    e[1].position, e[1].color = .75, (*[c * 1.25 for c in SKY_UP], 1)
    t.links.new(ramp.outputs[0], bg.inputs[0])
    return l


def image(path, data=False):
    im = bpy.data.images.load(str(path), check_existing=True)
    if data:
        im.colorspace_settings.name = 'Non-Color'
    return im


def photo(pack, name):
    """The files of one photographed surface: colour, slope, roughness."""
    if pack.startswith('ambientcg'):
        d = SRC / pack / name / '1K-JPG'
        f = lambda k: next(iter(sorted(d.glob(f'*_{k}.jpg'))), None)
        return f('Color'), f('NormalGL'), f('Roughness')
    d = SRC / f'polyhaven-textures-{pack}' / name / '1k'
    f = lambda *k: next((p for q in k for p in [d / f'{name}_{q}_1k.jpg'] if p.exists()), None)
    return f('diff', 'diffuse', 'col'), f('nor_gl'), f('rough')


_mats = {}


def surface(name, pack=None, pic=None, size=1.0, tint=(1, 1, 1), bump=1.0, rough=.8, sat=1.0, bright=1.0, box=True, mix=None):
    """A material. `size` is how many metres one picture covers. `box`: laid on from the three sides of the world."""
    key = (name, pack, pic, size, tint, bump, rough, sat, bright, mix)
    if key in _mats:
        return _mats[key]
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    t = m.node_tree
    b = t.nodes['Principled BSDF']
    b.inputs['Roughness'].default_value = rough
    b.inputs['Specular IOR Level'].default_value = .25
    if pic is None:
        b.inputs['Base Color'].default_value = (*tint, 1)
    else:
        c, n, r = photo(pack, pic)
        geo = t.nodes.new('ShaderNodeTexCoord')
        mp = t.nodes.new('ShaderNodeMapping')
        mp.inputs['Scale'].default_value = [1 / size] * 3
        t.links.new(geo.outputs['Object' if box else 'UV'], mp.inputs[0])

        def tex(p, data):
            i = t.nodes.new('ShaderNodeTexImage')
            i.image = image(p, data)
            if box:
                i.projection = 'BOX'
                i.projection_blend = .15
            t.links.new(mp.outputs[0], i.inputs[0])
            return i
        i = tex(c, False)
        hsv = t.nodes.new('ShaderNodeHueSaturation')
        hsv.inputs['Saturation'].default_value = sat
        hsv.inputs['Value'].default_value = bright
        t.links.new(i.outputs[0], hsv.inputs['Color'])
        mul = t.nodes.new('ShaderNodeMix')
        mul.data_type = 'RGBA'
        mul.blend_type = 'MULTIPLY'
        mul.inputs[0].default_value = 1
        t.links.new(hsv.outputs[0], mul.inputs[6])
        mul.inputs[7].default_value = (*tint, 1)
        t.links.new(mul.outputs[2], b.inputs['Base Color'])
        if n and bump:
            q = tex(n, True)
            nm = t.nodes.new('ShaderNodeNormalMap')
            nm.inputs[0].default_value = bump
            t.links.new(q.outputs[0], nm.inputs[1])
            t.links.new(nm.outputs[0], b.inputs['Normal'])
    _mats[key] = m
    return m


def glow(name, colour, strength):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (*colour, 1)
    b.inputs['Emission Color'].default_value = (*colour, 1)
    b.inputs['Emission Strength'].default_value = strength
    return m


def glass(tint=(.75, .85, .85), alpha=.25):
    m = bpy.data.materials.new('glass')
    m.use_nodes = True
    b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (*tint, 1)
    b.inputs['Roughness'].default_value = .05
    b.inputs['Alpha'].default_value = alpha
    return m


def link(o, name=None):
    if name:
        o.name = name
    bpy.context.scene.collection.objects.link(o)
    return o


def mesh(name, verts, faces, mat=None, smooth=False):
    me = bpy.data.meshes.new(name)
    me.from_pydata([tuple(v) for v in verts], [], faces)
    if smooth:
        me.shade_smooth()
    me.update()
    o = bpy.data.objects.new(name, me)
    if mat:
        me.materials.append(mat)
    return link(o)


def box(lo, hi, mat, turn=0.0, at=(0, 0, 0), soft=.012, name='box'):
    """A box with edges that are a little round: only then light catches on them."""
    lo, hi = np.minimum(lo, hi), np.maximum(lo, hi)
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1)
    for v in bm.verts:
        v.co = V([(lo[i] + hi[i]) / 2 + v.co[i] * (hi[i] - lo[i]) for i in range(3)])
    soft = min(soft, float((hi - lo).min()) * .4)
    if soft > .001:
        bmesh.ops.bevel(bm, geom=bm.edges[:], offset=soft, segments=2, affect='EDGES', profile=.6)
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    bm.free()
    me.materials.append(mat)
    o = link(bpy.data.objects.new(name, me))
    o.location = at
    o.rotation_euler = (0, 0, turn)
    return o


def tube(a, b, r, mat, n=12, name='tube'):
    a, b = V(a), V(b)
    bm = bmesh.new()
    bmesh.ops.create_cone(bm, cap_ends=True, segments=n, radius1=r, radius2=r, depth=(b - a).length)
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    bm.free()
    me.materials.append(mat)
    me.shade_smooth()
    o = link(bpy.data.objects.new(name, me))
    o.location = (a + b) / 2
    o.rotation_euler = (b - a).to_track_quat('Z', 'Y').to_euler()
    return o


def ball(at, r, mat, n=16, flat=1.0):
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=n, v_segments=n // 2, radius=r)
    me = bpy.data.meshes.new('ball')
    bm.to_mesh(me)
    bm.free()
    me.materials.append(mat)
    me.shade_smooth()
    o = link(bpy.data.objects.new('ball', me))
    o.location = at
    o.scale.z = flat
    return o


_models = {}


def model(pack, name, thin=None):
    """One model of Poly Haven as one mesh, standing on the ground in the middle. Returns its mesh, to be placed as often as wanted."""
    key = (name, thin)
    if key in _models:
        return _models[key]
    f = next((SRC / f'polyhaven-models-{pack}' / name / '1k').glob('*.gltf'))
    was = set(bpy.data.objects)
    bpy.ops.import_scene.gltf(filepath=str(f))
    new = [o for o in bpy.data.objects if o not in was]
    parts = [o for o in new if o.type == 'MESH']
    bpy.context.view_layer.update()
    bpy.ops.object.select_all(action='DESELECT')
    for o in parts:
        o.select_set(True)
    bpy.context.view_layer.objects.active = parts[0]
    bpy.ops.object.parent_clear(type='CLEAR_KEEP_TRANSFORM')
    if len(parts) > 1:
        bpy.ops.object.join()
    o = bpy.context.view_layer.objects.active
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    if thin:
        d = o.modifiers.new('d', 'DECIMATE')
        d.ratio = thin
        bpy.ops.object.modifier_apply(modifier='d')
    me = o.data
    a = np.zeros(len(me.vertices) * 3, np.float32)
    me.vertices.foreach_get('co', a)
    a = a.reshape(-1, 3)
    mid = (a.min(0) + a.max(0)) / 2
    a -= [mid[0], mid[1], a[:, 2].min()]
    me.vertices.foreach_set('co', a.ravel())
    me.update()
    me['size'] = [float(x) for x in a.max(0) - a.min(0)]
    for q in new:
        try:
            bpy.data.objects.remove(q)
        except ReferenceError:
            pass
    me.use_fake_user = True
    _models[key] = me
    print('MODEL', name, len(me.polygons), [round(x, 2) for x in me['size']])
    return me


def leaves(me, bright=2.0, sat=1.1, tint=(1, 1, 1)):
    """Leaves let light through. Models of plants come without that, and stand there like burnt paper."""
    for m in me.materials:
        if m is None or m.get('leafy') or not m.use_nodes:
            continue
        t = m.node_tree
        b = next((n for n in t.nodes if n.type == 'BSDF_PRINCIPLED'), None)
        if b is None:
            continue
        cut = bool(b.inputs['Alpha'].links)
        inp = b.inputs['Base Color']
        if not inp.links:
            continue
        src = inp.links[0].from_socket
        h = t.nodes.new('ShaderNodeHueSaturation')
        h.inputs['Value'].default_value = bright if cut else 1.25
        h.inputs['Saturation'].default_value = sat if cut else .9
        t.links.new(src, h.inputs['Color'])
        x = t.nodes.new('ShaderNodeMix')
        x.data_type, x.blend_type = 'RGBA', 'MULTIPLY'
        x.inputs[0].default_value = 1 if cut else 0
        t.links.new(h.outputs[0], x.inputs[6])
        x.inputs[7].default_value = (*tint, 1)
        t.links.new(x.outputs[2], inp)
        b.inputs['Specular IOR Level'].default_value = .15
        if cut:
            out = next(n for n in t.nodes if n.type == 'OUTPUT_MATERIAL')
            tr = t.nodes.new('ShaderNodeBsdfTranslucent')
            t.links.new(x.outputs[2], tr.inputs[0])
            al = b.inputs['Alpha'].links[0].from_socket
            mixs = t.nodes.new('ShaderNodeMixShader')
            mixs.inputs[0].default_value = .42
            t.links.new(b.outputs[0], mixs.inputs[1])
            clear = t.nodes.new('ShaderNodeBsdfTransparent')
            m2 = t.nodes.new('ShaderNodeMixShader')
            t.links.new(al, m2.inputs[0])
            t.links.new(clear.outputs[0], m2.inputs[1])
            t.links.new(tr.outputs[0], m2.inputs[2])
            t.links.new(m2.outputs[0], mixs.inputs[2])
            t.links.new(mixs.outputs[0], out.inputs[0])
        m['leafy'] = 1
    return me


def models(pack, name):
    """A file that holds several plants side by side: each one for itself."""
    f = next((SRC / f'polyhaven-models-{pack}' / name / '1k').glob('*.gltf'))
    was = set(bpy.data.objects)
    bpy.ops.import_scene.gltf(filepath=str(f))
    new = [o for o in bpy.data.objects if o not in was]
    bpy.context.view_layer.update()
    out = []
    for o in [q for q in new if q.type == 'MESH']:
        me = o.data.copy()
        me.transform(o.matrix_world)
        a = np.zeros(len(me.vertices) * 3, np.float32)
        me.vertices.foreach_get('co', a)
        a = a.reshape(-1, 3)
        mid = (a.min(0) + a.max(0)) / 2
        a -= [mid[0], mid[1], a[:, 2].min()]
        me.vertices.foreach_set('co', a.ravel())
        me.update()
        me['size'] = [float(x) for x in a.max(0) - a.min(0)]
        me.use_fake_user = True
        out.append(me)
    for q in new:
        bpy.data.objects.remove(q)
    print('MODELS', name, [[round(x, 2) for x in m['size']] for m in out])
    return out


def put(me, at, turn=0.0, big=1.0, lean=(0, 0)):
    o = link(bpy.data.objects.new(me.name, me))
    o.location = at
    o.rotation_euler = (lean[0], lean[1], turn)
    o.scale = (big,) * 3 if np.isscalar(big) else big
    return o


# ---- numbers that look like hills

def _hash(ix, iy, seed):
    h = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 668265263 + seed * 982451653) & 0xffffffff
    h = ((h ^ (h >> 13)) * 1274126177) & 0xffffffff
    return ((h ^ (h >> 16)) & 0xffffff) / 0xffffff


def noise(x, y, seed=0):
    ix, iy = np.floor(x), np.floor(y)
    fx, fy = x - ix, y - iy
    fx, fy = fx * fx * fx * (fx * (fx * 6 - 15) + 10), fy * fy * fy * (fy * (fy * 6 - 15) + 10)
    a, b, c, d = (_hash(ix + i, iy + j, seed) for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)))
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy


def fbm(x, y, octaves=6, seed=0, ridged=False):
    s, a, t = 0, 1.0, 0
    for i in range(octaves):
        n = noise(x + 17.3 * i, y - 9.1 * i, seed + i)
        s = s + a * ((1 - np.abs(2 * n - 1)) ** 1.6 if ridged else n)
        t += a
        a *= .5
        x, y = 1.62 * x + 1.18 * y, -1.18 * x + 1.62 * y
    return s / t


def step(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ---- the picture all around

def around(path, wide=2048, low=-6, high=20, samples=32, eye=(0, 0, 1.8), clip=20000, parts=None):
    """Renders everything that is there into one long picture. Middle: toward the bowler. Saves colour, alpha and distance."""
    s = bpy.context.scene
    c = bpy.data.objects.new('eye', bpy.data.cameras.new('eye'))
    s.collection.objects.link(c)
    c.location = eye
    c.rotation_euler = (math.pi / 2, 0, 0)
    c.data.type = 'PANO'
    c.data.clip_end = clip
    c.data.clip_start = .1
    p = c.data
    p.panorama_type = 'EQUIRECTANGULAR'
    p.latitude_min, p.latitude_max = math.radians(low), math.radians(high)
    parts = parts or (3 if wide > 8000 else 1)                         # a picture that is too large for the memory comes in pieces
    s.camera = c
    s.render.resolution_x = wide // parts
    s.render.resolution_y = int(round(wide * (high - low) / 360))
    s.render.resolution_percentage = 100
    s.cycles.samples = samples
    s.cycles.use_adaptive_sampling = True
    s.cycles.adaptive_threshold = .03
    s.cycles.use_denoising = True
    s.cycles.denoiser = 'OPENIMAGEDENOISE'
    s.view_layers[0].use_pass_z = True
    s.render.use_persistent_data = False
    i = s.render.image_settings
    i.media_type = 'MULTI_LAYER_IMAGE'
    i.file_format = 'OPEN_EXR_MULTILAYER'
    i.color_depth = '16'
    for k in range(parts):
        if parts > 1 and int(os.environ.get('PART', k)) != k:             # each piece in its own run: the memory is not given back
            continue
        p.longitude_min, p.longitude_max = [math.pi * (2 * q / parts - 1) for q in (k, k + 1)]
        s.render.filepath = str(path).replace('.exr', f'_{k}.exr')
        bpy.ops.render.render(write_still=True)
        print('PART', k, flush=True)
    bpy.data.objects.remove(c)


def read_exr(path):
    """Colour (linear), alpha and distance of a picture made by `around`."""
    import OpenEXR
    path = pathlib.Path(path)
    pieces = [path.with_name(f'{path.stem}_{k}.exr') for k in range(9)]
    pieces = [q for q in pieces if q.exists()]
    if pieces and not path.exists():
        a = [read_exr(q) for q in pieces]
        return np.hstack([x[0] for x in a]), None if a[0][1] is None else np.hstack([x[1] for x in a])
    with OpenEXR.File(str(path)) as f:
        ch = f.channels()
        rgba = z = None
        for k, v in ch.items():
            if 'Combined' in k:
                rgba = v.pixels.astype(np.float32)
            elif 'Depth' in k or k.endswith('.Z') or k == 'Z':
                z = v.pixels.astype(np.float32)
        return rgba, z if z is None or z.ndim == 2 else z[..., 0]
