"""The country around a ground: hills, forests, fields, villages, mountains with snow. python3 far.py school|hill|river [wide] [samples]
Followed with real light rays into one long picture, and packed for the game by pack.py."""
from kit import *

WHAT = sys.argv[1] if len(sys.argv) > 1 else 'school'
WIDE = int(sys.argv[2]) if len(sys.argv) > 2 else 2048
N = int(sys.argv[3]) if len(sys.argv) > 3 else 24
rng = np.random.default_rng({'school': 5, 'hill': 9, 'river': 14}[WHAT])


def bearing(x, y):
    """0 toward the bowler (+y), clockwise, -180..180."""
    return np.degrees(np.arctan2(x, y))


def bump(b, mid, half, soft=25):
    d = np.abs((b - mid + 180) % 360 - 180)
    return 1 - step(half, half + soft, d)


def height(x, y):
    r = np.hypot(x, y)
    b = bearing(x, y)
    if WHAT == 'school':
        # A wide green valley. Hills on both sides, and behind the bowler the high mountains.
        h = 3.0 * (fbm(x / 160, y / 160, 4, 3) - .5) * step(60, 260, r)
        hills = fbm(x / 1500, y / 1500, 7, 11) * .75 + .55 * fbm(x / 900, y / 900, 6, 29, True)
        side = .42 + .75 * bump(b, 95, 40, 45) + .80 * bump(b, -95, 45, 45) + .35 * bump(b, 180, 40, 40)
        h = h + step(260, 1900, r) * hills * 215 * side
        rock = fbm(x / 3600 + 4, y / 3600 + 9, 9, 41, True)
        high = bump(b, 6, 62, 42)
        h = h + step(4200, 8200, r) * (190 + 1750 * rock ** 1.5) * (.13 + .87 * high)
        return h
    if WHAT == 'hill':
        # A shelf high on a hillside. It drops into a deep valley on the left, and climbs on the right.
        b2 = np.radians(b)
        out = r * np.sin(b2)                                        # to the right
        h = step(62, 420, r) * (np.where(out > 0, out * .46, out * .62)) * step(60, 240, np.abs(out))
        h = h + 26 * (fbm(x / 170, y / 170, 5, 3) - .5) * step(70, 240, r)
        h = np.minimum(h, 420) + step(700, 2600, r) * (fbm(x / 1300, y / 1300, 7, 11) * 420 + 330 * fbm(x / 1000, y / 1000, 7, 29, True) - 190)
        h = np.maximum(h, -330 + 40 * fbm(x / 500, y / 500, 4, 5))
        rock = fbm(x / 3300 + 2, y / 3300 + 5, 9, 47, True)
        return h + step(4200, 8200, r) * (300 + 2100 * rock ** 1.5) * (.30 + .70 * bump(b, -40, 85, 40))
    # river: flat dry land, a broad river on the right hand and low hills far away
    h = 2.2 * (fbm(x / 120, y / 120, 4, 3) - .5) * step(60, 200, r)
    line = 86 + 26 * np.sin(y / 210 + .4) + 14 * np.sin(y / 77)
    bed = step(line - 14, line + 4, x) * (1 - step(line + 150, line + 176, x))
    h = h * (1 - bed) - 3.4 * bed
    h = h + step(500, 3200, r) * fbm(x / 1900, y / 1900, 7, 11) * 120 * (.35 + .65 * bump(b, 60, 80, 40))
    return h + step(3800, 9000, r) * 330 * fbm(x / 3000, y / 3000, 8, 21, True)


def land():
    """One net around the ground, fine near and coarse far away."""
    na, nr = (2200, 260) if WIDE > 4000 else (1600, 220)
    a = np.linspace(-math.pi, math.pi, na, endpoint=False)
    r = np.concatenate([40 * (3600 / 40) ** np.linspace(0, 1, nr, endpoint=False), np.linspace(3600, 12500, 210 if WIDE > 4000 else 150)])   # finer where the mountains stand
    nr = len(r)
    A, R = np.meshgrid(a, r)
    X, Y = R * np.sin(A), R * np.cos(A)
    Z = height(X, Y) - .12
    P = np.stack([X, Y, Z], -1).reshape(-1, 3)
    i = np.arange(na * (nr - 1)).reshape(nr - 1, na)
    j = (i // na) * na + (i % na + 1) % na
    F = np.stack([i, j, j + na, i + na], -1).reshape(-1, 4)[:, ::-1]
    me = bpy.data.meshes.new('land')
    me.vertices.add(len(P))
    me.vertices.foreach_set('co', P.astype(np.float32).ravel())
    me.loops.add(F.size)
    me.loops.foreach_set('vertex_index', F.astype(np.int32).ravel())
    me.polygons.add(len(F))
    me.polygons.foreach_set('loop_start', np.arange(0, F.size, 4, dtype=np.int32))
    me.update(calc_edges=True)
    me.shade_smooth()
    o = link(bpy.data.objects.new('land', me))
    me.materials.append(country())
    return o


def country():
    """Meadow near by, fields in the valley, forest on the slopes, rock where it is steep, snow on top."""
    m = bpy.data.materials.new('country')
    m.use_nodes = True
    t = m.node_tree
    b = t.nodes['Principled BSDF']
    b.inputs['Roughness'].default_value = .95
    b.inputs['Specular IOR Level'].default_value = .05
    n = lambda k, **q: [setattr(x := t.nodes.new(k), a, v) for a, v in q.items()] and x if q else t.nodes.new(k)
    L = t.links.new
    geo = n('ShaderNodeNewGeometry')
    sep = n('ShaderNodeSeparateXYZ')
    L(geo.outputs['Position'], sep.inputs[0])
    nor = n('ShaderNodeSeparateXYZ')
    L(geo.outputs['Normal'], nor.inputs[0])

    def pic(pack, name, size, k=0, data=False):
        mp = n('ShaderNodeMapping')
        mp.inputs['Scale'].default_value = [1 / size] * 3
        L(geo.outputs['Position'], mp.inputs[0])
        i = n('ShaderNodeTexImage')
        i.image = image(photo(pack, name)[k], data)
        i.projection = 'BOX'
        i.projection_blend = .3
        L(mp.outputs[0], i.inputs[0])
        return i.outputs[0]

    def mixc(f, a, c, how='MIX'):
        x = n('ShaderNodeMix')
        x.data_type = 'RGBA'
        x.blend_type = how
        for s, v in ((0, f), (6, a), (7, c)):
            if hasattr(v, 'links'):
                L(v, x.inputs[s])
            else:
                x.inputs[s].default_value = v if s == 0 else (*v, 1)
        return x.outputs[2]

    def ramp(v, a, c, inv=False):
        x = n('ShaderNodeMapRange')
        x.interpolation_type = 'SMOOTHSTEP'
        L(v, x.inputs[0])
        x.inputs[1].default_value, x.inputs[2].default_value = a, c
        x.inputs[3].default_value, x.inputs[4].default_value = (1, 0) if inv else (0, 1)
        return x.outputs[0]

    def math_(op, a, c):
        x = n('ShaderNodeMath')
        x.operation = op
        for s, v in ((0, a), (1, c)):
            if hasattr(v, 'links'):
                L(v, x.inputs[s])
            else:
                x.inputs[s].default_value = v
        return x.outputs[0]

    def cloud(size, detail=6, rough=.6):
        x = n('ShaderNodeTexNoise')
        x.inputs['Scale'].default_value = 1 / size
        x.inputs['Detail'].default_value = detail
        x.inputs['Roughness'].default_value = rough
        L(geo.outputs['Position'], x.inputs['Vector'])
        return x.outputs[0]
    dist = n('ShaderNodeVectorMath')
    dist.operation = 'LENGTH'
    L(geo.outputs['Position'], dist.inputs[0])
    far = dist.outputs['Value']
    dry = WHAT == 'river'
    meadow = mixc(cloud(38), (.046, .105, .022) if not dry else (.24, .185, .085), (.088, .135, .034) if not dry else (.33, .25, .125))
    meadow = mixc(.55, meadow, mixc(1.0, pic('stone', 'aerial_grass_rock', 26), (.95, 1.75, .75) if not dry else (2.6, 2.1, 1.2), 'MULTIPLY'))
    # Fields: patches of their own colour, with narrow borders.
    vor = n('ShaderNodeTexVoronoi')
    vor.distance = 'CHEBYCHEV'
    vor.inputs['Scale'].default_value = 1 / 95
    L(geo.outputs['Position'], vor.inputs['Vector'])
    hue = n('ShaderNodeValToRGB')
    e = hue.color_ramp.elements
    cols = [(.065, .13, .028), (.16, .17, .05), (.045, .10, .024), (.25, .21, .09), (.08, .14, .035), (.13, .10, .055)]
    e[0].color, e[1].color = (*cols[0], 1), (*cols[-1], 1)
    for i, c in enumerate(cols[1:-1]):
        q = e.new((i + 1) / len(cols))
        q.color = (*c, 1)
    hue.color_ramp.interpolation = 'CONSTANT'
    sepc = n('ShaderNodeSeparateColor')
    L(vor.outputs['Color'], sepc.inputs[0])
    L(sepc.outputs[0], hue.inputs[0])
    flat = math_('MULTIPLY', ramp(nor.outputs[2], .965, .992), math_('MULTIPLY', ramp(far, 240, 520), ramp(cloud(420, 3), .40, .52)))
    c = mixc(flat, meadow, hue.outputs[0])
    # Forest far away: only its colour and the lumps of its crowns are seen.
    trees = mixc(cloud(26, 8, .75), (.010, .026, .009), (.040, .078, .022))
    woods = math_('MULTIPLY', ramp(far, 620, 1100), math_('MULTIPLY', ramp(cloud(300, 5), .36, .50), ramp(sep.outputs[2], 760, 560, False) if False else ramp(sep.outputs[2], 620, 860, True)))
    if dry:
        woods = math_('MULTIPLY', woods, .55)
    c = mixc(woods, c, trees)
    # Rock, and snow that lies where it is not too steep.
    stone = mixc(.6, mixc(1.0, pic('stone', 'aerial_rocks_02', 420), (.80, .84, .92), 'MULTIPLY'), mixc(cloud(160, 9, .7), (.075, .080, .092), (.19, .19, .20)))
    steep = math_('MULTIPLY', ramp(nor.outputs[2], .90, .74), ramp(sep.outputs[2], 150, 420))
    c = mixc(steep, c, stone)
    bare = ramp(math_('ADD', sep.outputs[2], math_('MULTIPLY', cloud(500, 8, .65), 300)), 760, 1010)
    c = mixc(bare, c, stone)
    line = {'school': 900, 'hill': 1050, 'river': 9000}[WHAT]
    snow = math_('MULTIPLY', ramp(math_('ADD', sep.outputs[2], math_('MULTIPLY', cloud(600, 9, .7), 520)), line, line + 260), ramp(math_('ADD', nor.outputs[2], math_('MULTIPLY', math_('SUBTRACT', cloud(260, 9, .7), .5), .60)), .40, .64))
    c = mixc(snow, c, (.56, .60, .67))
    L(c, b.inputs['Base Color'])
    # Crowns and stones throw small shadows.
    bp = n('ShaderNodeBump')
    bp.inputs['Strength'].default_value = 1.0
    bp.inputs['Distance'].default_value = 1.0
    lump = math_('ADD', math_('MULTIPLY', math_('MULTIPLY', cloud(17, 5, .7), 26), woods), math_('MULTIPLY', math_('MULTIPLY', cloud(420, 14, .74), 420), math_('MAXIMUM', bare, steep)))
    L(lump, bp.inputs['Height'])
    L(bp.outputs[0], b.inputs['Normal'])
    return m


def forest():
    broad = [leaves(model('nature-2', 'island_tree_01', .14), 2.6, 1.15, (.80, 1.12, .75)), leaves(model('nature-2', 'island_tree_02', .2), 2.4, 1.1, (.88, 1.08, .8)), leaves(model('nature-5', 'tree_small_02', .16), 2.3, 1.1, (.9, 1.05, .8))]
    firs = [leaves(m, 1.7, 1.0, (.85, 1.05, .9)) for m in models('nature', 'fir_sapling') if m['size'][2] > .6]
    bush = [leaves(m, 1.8) for i in (1, 2, 4) for m in models('nature-5', 'shrub_0%d' % i) if m['size'][2] > .15]
    n = {'school': 5200, 'hill': 6800, 'river': 1500}[WHAT]
    placed = 0
    r = 78 * (1500 / 78) ** rng.random(n * 9) ** .80
    a = rng.random(n * 9) * 2 * math.pi
    x, y = r * np.sin(a), r * np.cos(a)
    z = height(x, y)
    dens = fbm(x / 210, y / 210, 4, 77)
    gx = (height(x + 6, y) - height(x - 6, y)) / 12
    gy = (height(x, y + 6) - height(x, y - 6)) / 12
    slope = np.hypot(gx, gy)
    want = step(.44, .56, dens) * (.35 + step(.05, .25, slope)) + .03
    if WHAT == 'school':
        want *= 1 - .92 * bump(bearing(x, y), 3, 7, 8) * (r < 420)                # one looks past the bowler into the valley
    if WHAT == 'hill':
        want = np.maximum(want, .75 * step(.10, .35, slope))
    if WHAT == 'river':
        want *= (z > -1) * (.5 + 1.5 * step(60, 20, np.abs(x - 66)))
    ok = rng.random(len(r)) < want
    for i in np.where(ok)[0][:n]:
        conifer = rng.random() < {'school': .55, 'hill': .85, 'river': 0}[WHAT] * step(70, 200, r[i]) + (.35 if WHAT == 'hill' else 0)
        me = firs[int(rng.integers(len(firs)))] if conifer else broad[int(rng.integers(3))]
        tall = (rng.uniform(9, 17) if conifer else rng.uniform(6, 11)) * (1 if r[i] > 110 else .75)
        k = tall / me['size'][2]
        o = put(me, (x[i], y[i], z[i] - .3), rng.random() * 6.28, (k * (.75 if conifer else 1), k * (.75 if conifer else 1), k))
        placed += 1
    for i in range(700):
        r_ = rng.uniform(64, 210)
        a_ = rng.random() * 6.28
        x_, y_ = r_ * math.sin(a_), r_ * math.cos(a_)
        z_ = float(height(np.array([x_]), np.array([y_]))[0])
        if WHAT == 'river' and z_ < -1:
            continue
        me = bush[int(rng.integers(len(bush)))]
        put(me, (x_, y_, z_ - .05), rng.random() * 6.28, rng.uniform(.8, 2.0) * 1.1 / me['size'][2])
    print('TREES', placed)


def village(mid, count, spread, seed):
    q = np.random.default_rng(seed)
    walls = [surface('w%d' % i, 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 3.0, c, .6) for i, c in enumerate([(1.0, .95, .85), (.95, .75, .62), (.75, .85, .95), (1, .9, .65)])]
    roofs = [surface('tin', 'metal', 'worn_corrugated_iron', 2.2, (1.1, 1.1, 1.15), .8, .5), surface('clay', 'ambientcg-materials-roofing-tiles', 'RoofingTiles013A', 2.4, (1.1, .8, .65), 1)]
    dark = surface('win', tint=(.02, .025, .03), rough=.15)
    for i in range(count):
        x, y = mid[0] + q.normal() * spread, mid[1] + q.normal() * spread * .6
        z = float(height(np.array([x]), np.array([y]))[0])
        w, d, h = q.uniform(6, 11), q.uniform(5, 8), 3.0 * q.integers(1, 3)
        t = q.uniform(-.5, .5) + math.atan2(-x, y) * 0 + (1.57 if q.random() < .4 else 0)
        box((-w / 2, -d / 2, -2), (w / 2, d / 2, h), walls[int(q.integers(4))], t, (x, y, z), .03)
        for s in (-1, 1):
            for k in range(int(h // 3)):
                for wx in np.arange(-w / 2 + 1.4, w / 2 - .6, 2.1):
                    box((wx - .45, s * d / 2 - .06, 3 * k + 1.0), (wx + .45, s * d / 2 + .06, 3 * k + 2.2), dark, t, (x, y, z), 0)
        r = .55 * d / 2
        e = .5
        P = [(-w / 2 - e, -d / 2 - e, h), (w / 2 + e, -d / 2 - e, h), (w / 2 + e, 0, h + r), (-w / 2 - e, 0, h + r), (-w / 2 - e, d / 2 + e, h), (w / 2 + e, d / 2 + e, h), (-w / 2, -d / 2, h), (-w / 2, d / 2, h), (w / 2, -d / 2, h), (w / 2, d / 2, h), (-w / 2, 0, h + r), (w / 2, 0, h + r)]
        o = mesh('roof', P, [(0, 1, 2, 3), (3, 2, 5, 4), (6, 10, 7), (8, 9, 11)], roofs[int(q.integers(2))])
        o.location, o.rotation_euler = (x, y, z), (0, 0, t)


def water():
    m = bpy.data.materials.new('water')
    m.use_nodes = True
    b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (.035, .06, .06, 1)
    b.inputs['Roughness'].default_value = .06
    t = m.node_tree
    n = t.nodes.new('ShaderNodeTexNoise')
    n.inputs['Scale'].default_value = .9
    n.inputs['Detail'].default_value = 5
    g = t.nodes.new('ShaderNodeNewGeometry')
    t.links.new(g.outputs['Position'], n.inputs['Vector'])
    p = t.nodes.new('ShaderNodeBump')
    p.inputs['Strength'].default_value = .25
    p.inputs['Distance'].default_value = .12
    t.links.new(n.outputs[0], p.inputs['Height'])
    t.links.new(p.outputs[0], b.inputs['Normal'])
    mesh('water', [(40, -4000, -1.35), (900, -4000, -1.35), (900, 4000, -1.35), (40, 4000, -1.35)], [(0, 1, 2, 3)], m)


if __name__ == '__main__':
    fresh()
    daylight()
    land()
    forest()
    if WHAT == 'school':
        village((-90, 420), 16, 60, 1)
        village((330, 330), 13, 70, 2)
        village((-420, 60), 14, 70, 3)
        village((160, -420), 12, 60, 4)
    if WHAT == 'hill':
        village((260, 260), 10, 50, 5)
    if WHAT == 'river':
        water()
        village((-260, 210), 14, 60, 6)
        village((330, 420), 12, 60, 7)
    around(WORK / f'far_{WHAT}.exr', WIDE, -6, 20, N, eye=(0, 0, 1.8))
    print('RENDERED')
