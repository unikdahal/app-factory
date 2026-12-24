"""The great ground of the last chapter, at night. Seen from the grass, upright like a phone. python3 stadium.py out.png"""
import bpy, math, sys, random, mathutils
import numpy as np
random.seed(4); rng = np.random.default_rng(4)
bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene
def mat(name, col=(1,1,1), rough=.8, emit=None, strength=1, vcol=False):
    m = bpy.data.materials.new(name); m.use_nodes = True; t = m.node_tree; b = t.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = (*col, 1); b.inputs['Roughness'].default_value = rough
    if emit: b.inputs['Emission Color'].default_value = (*emit, 1); b.inputs['Emission Strength'].default_value = strength
    if vcol: a = t.nodes.new('ShaderNodeVertexColor'); a.layer_name = 'c'; t.links.new(a.outputs[0], b.inputs['Base Color']); t.links.new(a.outputs[0], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = strength
    return m
def mesh(name, v, f, m, col=None):
    me = bpy.data.meshes.new(name); me.from_pydata(v, [], f); o = bpy.data.objects.new(name, me); sc.collection.objects.link(o); me.materials.append(m)
    if col is not None:
        a = me.color_attributes.new('c', 'FLOAT_COLOR', 'POINT'); a.data.foreach_set('color', np.asarray(col, np.float32).ravel())
    return o
def ring(prof, n=120, a0=0, a1=2*math.pi, sq=1.12):
    v, f = [], []
    for i in range(n + 1):
        a = a0 + (a1 - a0) * i / n
        for r, z in prof: v.append((math.sin(a) * r, math.cos(a) * r * sq, z))
    k = len(prof)
    for i in range(n):
        for j in range(k - 1): f.append((i*k+j, (i+1)*k+j, (i+1)*k+j+1, i*k+j+1))
    return v, f
# grass with stripes
G = bpy.data.materials.new('grass'); G.use_nodes = True; t = G.node_tree; b = t.nodes['Principled BSDF']; b.inputs['Roughness'].default_value = .9
co = t.nodes.new('ShaderNodeTexCoord'); w = t.nodes.new('ShaderNodeTexWave'); w.inputs['Scale'].default_value = .055; w.wave_profile = 'SIN'; n = t.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value = 9; n.inputs['Detail'].default_value = 8
r = t.nodes.new('ShaderNodeValToRGB'); r.color_ramp.elements[0].position = .47; r.color_ramp.elements[1].position = .53; r.color_ramp.elements[0].color = (.030, .085, .020, 1); r.color_ramp.elements[1].color = (.055, .135, .030, 1)
mx = t.nodes.new('ShaderNodeMixRGB'); mx.blend_type = 'MULTIPLY'; mx.inputs[0].default_value = .55; t.links.new(co.outputs['Object'], w.inputs[0]); t.links.new(co.outputs['Object'], n.inputs[0]); t.links.new(w.outputs[1], r.inputs[0]); t.links.new(r.outputs[0], mx.inputs[1]); t.links.new(n.outputs[0], mx.inputs[2]); t.links.new(mx.outputs[0], b.inputs['Base Color'])
mesh('field', [(-95,-105,0),(95,-105,0),(95,105,0),(-95,105,0)], [(0,1,2,3)], G)
mesh('pitch', [(-1.6,-11,.012),(1.6,-11,.012),(1.6,11,.012),(-1.6,11,.012)], [(0,1,2,3)], mat('pitch', (.42,.33,.20), .9))
for y in (-10, 10):
    for x in (-.11, 0, .11):
        bpy.ops.mesh.primitive_cylinder_add(radius=.02, depth=.72, location=(x, y, .36)); bpy.context.object.data.materials.append(mat('st', (.9,.85,.7), .5, (1,.95,.8), .5))
v, f = ring([(66, .0), (66.25, .12), (66.5, 0)]); mesh('rope', v, f, mat('rope', (.9,.9,.9), .6, (1,1,1), .35))
# boards with light, two tiers, a roof
v, f = ring([(71, 0), (71, 1.0)]); mesh('board', v, f, mat('board', (.02,.05,.10), .4, (.05,.42,.55), 1.6))
conc = mat('conc', (.10,.11,.14), .9)
T1 = [(74, 1.8), (100, 15)]; T2 = [(102, 21), (128, 40)]
for tier in (T1, T2): v, f = ring([(tier[0][0], tier[0][1]-1.6), tier[0], tier[1], (tier[1][0], tier[1][1]+2.5)]); mesh('tier', v, f, conc)
v, f = ring([(101.8, 17.2), (101.8, 19.6)]); mesh('band', v, f, mat('band', (.05,.03,.02), .4, (1.0,.55,.12), 1.8))
# a roof that floats over the upper tier: thin ribs, a skin that lets some light through, and lamps along its whole edge
v, f = ring([(98, 55), (110, 57.5), (136, 50), (136, 40)], 180); mesh('roof', v, f, mat('roof', (.20,.24,.32), .5, (.10,.16,.30), .35))
v, f = ring([(97.6, 54.2), (97.6, 55.6)], 180); mesh('edge', v, f, mat('edge', (.1,.1,.1), .4, (.10,.72,.85), 5))
RIB = mat('rib', (.42,.45,.50), .5)
for i in range(72):
    a = 2 * math.pi * i / 72; y0 = math.cos(a)
    if y0 < -.2: continue
    q = [(98, 54.6), (110, 57.0), (136, 49.4)]; pts = [mathutils.Vector((math.sin(a) * r_, math.cos(a) * r_ * 1.12, z_)) for r_, z_ in q]
    for p0, p1 in zip(pts, pts[1:]):
        d_ = p1 - p0; bpy.ops.mesh.primitive_cylinder_add(radius=.28, depth=d_.length, location=(p0 + p1) / 2, rotation=d_.to_track_quat('Z', 'Y').to_euler(), vertices=6); bpy.context.object.data.materials.append(RIB)
HOT = mat('hot', emit=(1, .96, .88), strength=95)
for i in range(116):
    a = 2 * math.pi * (i + .5) / 116
    if math.cos(a) < -.15 or i % 6 == 5: continue
    for k_ in (0, 1.25):
        bpy.ops.mesh.primitive_circle_add(radius=.52, fill_type='NGON', location=(math.sin(a) * (98.5 + k_), math.cos(a) * (98.5 + k_) * 1.12, 53.6), rotation=(math.radians(28) * math.cos(a), -math.radians(28) * math.sin(a), 0)); bpy.context.object.data.materials.append(HOT)
# the people: small upright cards in many colours, some hold a light
V, F, C = [], [], []; pal = [(.05,.42,.45),(.06,.50,.52),(.03,.30,.36),(.9,.88,.8),(.85,.55,.10),(.55,.14,.12),(.12,.16,.30),(.35,.30,.28),(.70,.68,.66)]; pw = np.array([5,5,4,2,1.3,1,2,2,1]); pw = pw / pw.sum()
for (r0, z0), (r1, z1) in (T1, T2):
    rows = int((r1 - r0) / .95)
    for i in range(rows):
        k = i / rows; rr = r0 + (r1 - r0) * k; z = z0 + (z1 - z0) * k; m = int(2 * math.pi * rr / .62)
        for j in range(m):
            if rng.random() < .10 or (j * 2 * math.pi / m) % .262 < .012: continue
            a = 2 * math.pi * (j + rng.random() * .4) / m; y = math.cos(a) * rr * 1.12
            if y < -20: continue
            x = math.sin(a) * rr; h = .62 + .25 * rng.random(); wd = .22; tx, ty = math.cos(a), -math.sin(a); c = np.array(pal[rng.choice(len(pal), p=pw)]) * rng.uniform(.5, 1.25); b0 = len(V)
            V += [(x - tx*wd, y - ty*wd, z), (x + tx*wd, y + ty*wd, z), (x + tx*wd, y + ty*wd, z + h*.72), (x - tx*wd, y - ty*wd, z + h*.72)]; F.append((b0, b0+1, b0+2, b0+3)); C += [(*c, 1)] * 4
            hd = np.array([.30,.19,.13]) * rng.uniform(.6, 1.3); s = .10; V += [(x - tx*s, y - ty*s, z + h*.75), (x + tx*s, y + ty*s, z + h*.75), (x + tx*s, y + ty*s, z + h*.75 + .24), (x - tx*s, y - ty*s, z + h*.75 + .24)]; F.append((b0+4, b0+5, b0+6, b0+7)); C += [(*hd, 1)] * 4
            if rng.random() < .035:
                b1 = len(V); q = z + h + .15; V += [(x-.10, y, q), (x+.10, y, q), (x+.10, y, q+.16), (x-.10, y, q+.16)]; F.append((b1, b1+1, b1+2, b1+3)); C += [(14, 13, 11, 1)] * 4
mesh('crowd', V, F, mat('crowd', rough=.9, vcol=True, strength=.22), C); print('people', len(F) // 2)
# four towers of light
lamp = mat('lamp', emit=(1, .97, .90), strength=60); steel = mat('steel', (.2,.22,.25), .5)
for a in ():
    x, y = math.sin(a) * 142, math.cos(a) * 142 * 1.1
    bpy.ops.mesh.primitive_cylinder_add(radius=1.2, depth=84, location=(x, y, 42)); bpy.context.object.data.materials.append(steel)
    d = mathutils.Vector((-x, -y, -70)).normalized(); q = d.to_track_quat('-Z', 'Y')
    for i in range(6):
        for j in range(5):
            o = mathutils.Vector(((i - 2.5) * 2.5, (j - 2) * 2.3, 0)); p = mathutils.Vector((x, y, 88)) + q @ o
            bpy.ops.mesh.primitive_circle_add(radius=.95, fill_type='NGON', location=p, rotation=q.to_euler()); bpy.context.object.data.materials.append(lamp)
    L = bpy.data.objects.new('L', bpy.data.lights.new('L', 'SPOT')); sc.collection.objects.link(L); L.location = (x * .97, y * .97, 87); L.rotation_euler = mathutils.Vector((-x, -y * .85, -87)).to_track_quat('-Z', 'Y').to_euler(); L.data.energy = 1.35e6; L.data.spot_size = 1.25; L.data.spot_blend = .8; L.data.shadow_soft_size = 4; L.data.color = (.95, .97, 1)
for a in np.arange(-1.6, 1.61, .4):
    x, y = math.sin(a) * 96, math.cos(a) * 96 * 1.12; L = bpy.data.objects.new('L', bpy.data.lights.new('L', 'SPOT')); sc.collection.objects.link(L); L.location = (x, y, 52); L.rotation_euler = mathutils.Vector((-x, -y - 20, -52)).to_track_quat('-Z', 'Y').to_euler(); L.data.energy = 5.2e5; L.data.spot_size = 1.5; L.data.spot_blend = .9; L.data.shadow_soft_size = 3; L.data.color = (.95, .97, 1)
W = bpy.data.worlds.new('w'); sc.world = W; W.use_nodes = True; W.node_tree.nodes['Background'].inputs[0].default_value = (.010, .022, .060, 1); W.node_tree.nodes['Background'].inputs[1].default_value = 1.0
c = bpy.data.objects.new('c', bpy.data.cameras.new('c')); sc.collection.objects.link(c); sc.camera = c; c.location = (0, -40, 1.55); c.data.sensor_fit = 'VERTICAL'; c.data.angle = math.radians(74); c.rotation_euler = (math.radians(90 + 13.5), 0, 0)
sc.render.engine = 'CYCLES'; sc.cycles.samples = 72; sc.cycles.use_denoising = True; sc.render.resolution_x, sc.render.resolution_y = 900, 1950; sc.view_settings.view_transform = 'AgX'; sc.view_settings.look = 'AgX - Punchy'; sc.view_settings.exposure = 0.3
sc.render.filepath = sys.argv[1]; bpy.ops.render.render(write_still=True)
