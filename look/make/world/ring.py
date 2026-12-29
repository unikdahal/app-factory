"""What stands around a ground: trees, pavilion, school, fences, a garden at night, the yard behind the bakery.
python3 ring.py school|hill|river|garden|yard [wide] [samples]     ring_<name>.exr all around, and shade_<name>.exr from above"""
from kit import *

WHAT = sys.argv[1] if len(sys.argv) > 1 else 'school'
WIDE = int(sys.argv[2]) if len(sys.argv) > 2 else 2048
N = int(sys.argv[3]) if len(sys.argv) > 3 else 16
rng = np.random.default_rng({'school': 21, 'hill': 22, 'river': 23, 'garden': 24, 'yard': 25}[WHAT])


def on(deg, r):
    a = math.radians(deg)
    return r * math.sin(a), r * math.cos(a)


def face(deg):
    """The turn of a thing that looks to the middle (its front is -y)."""
    return -math.radians(deg)


class At:
    """Builds in a small frame of its own: x along the front, -y out of the front, toward the pitch."""

    def __init__(self, deg, r, turn=0.0):
        self.x, self.y = on(deg, r)
        self.t = face(deg) + turn

    def w(self, p):
        c, s = math.cos(self.t), math.sin(self.t)
        return (self.x + p[0] * c - p[1] * s, self.y + p[0] * s + p[1] * c, p[2])

    def box(self, lo, hi, mat, soft=.012):
        return box(lo, hi, mat, self.t, (self.x, self.y, 0), soft)

    def tube(self, a, b, r, mat, n=10):
        return tube(self.w(a), self.w(b), r, mat, n)

    def put(self, me, p, turn=0.0, big=1.0):
        return put(me, self.w(p), self.t + turn, big)

    def flat(self, pts, mat):
        return mesh('flat', [self.w(p) for p in pts], [tuple(range(len(pts)))], mat)


def paint(name, c, rough=.6, bump=.5, size=1.6):
    return surface(name, 'ambientcg-materials-painted-wood', 'PaintedWood009C', size, tuple(x * 1.25 for x in c), bump, rough)


def words(text, at, big, mat, depth=.01, font=None, align='CENTER'):
    """Letters on a wall. `at` is an At frame with a place."""
    q, p = at
    cu = bpy.data.curves.new('t', 'FONT')
    cu.body, cu.size, cu.extrude, cu.align_x, cu.align_y = text, big, depth, align, 'CENTER'
    f = OUT.parent / 'font'
    ttf = sorted(f.glob('*.ttf'))
    if ttf:
        cu.font = bpy.data.fonts.load(str(font or ttf[0]), check_existing=True)
    cu.materials.append(mat)
    o = link(bpy.data.objects.new('t', cu))
    o.location = q.w(p)
    o.rotation_euler = (math.pi / 2, 0, q.t)
    return o


def trees():
    return ([leaves(model('nature-2', 'island_tree_01', .6), 2.6, 1.12, (.80, 1.10, .75)), leaves(model('nature-2', 'island_tree_02', .8), 2.4, 1.08, (.88, 1.06, .8)),
             leaves(model('nature-5', 'tree_small_02', .6), 2.3, 1.05, (.9, 1.04, .8))],
            [leaves(m, 1.8, 1.0, (.85, 1.05, .9)) for m in models('nature', 'fir_sapling') if m['size'][2] > .6],
            [leaves(m, 1.9) for i in (1, 2, 4) for m in models('nature-5', 'shrub_0%d' % i) if m['size'][2] > .15])


def plant(me, deg, r, tall, wide=1.0):
    k = tall / me['size'][2]
    x, y = on(deg, r)
    return put(me, (x, y, -.05), rng.random() * 6.28, (k * wide, k * wide, k))


def fence(r, a0, a1, white, high=1.05, step_=.17):
    """White pickets, each a little different."""
    n = int((a1 - a0) / 360 * 2 * math.pi * r / step_)
    vs, fs = [], []
    for i in range(n):
        a = math.radians(a0 + (a1 - a0) * i / n)
        c, s = math.cos(a), math.sin(a)
        h = high * (1 + .02 * rng.normal())
        lean = .02 * rng.normal()
        for dx, dz in ((-.04, 0), (.04, 0), (.04, h - .05), (0, h), (-.04, h - .05)):
            t = dx + lean * dz
            for dr in (0, .02):
                vs.append(((r + dr) * s + t * c, (r + dr) * c - t * s, dz + .03))
        k = i * 10
        fs += [tuple(k + 2 * j for j in range(5))[::-1], tuple(k + 2 * j + 1 for j in range(5))]
        fs += [(k + 2 * j, k + 2 * ((j + 1) % 5), k + 2 * ((j + 1) % 5) + 1, k + 2 * j + 1) for j in range(5)]
    mesh('pickets', vs, fs, white)
    m = int((a1 - a0) / 360 * 2 * math.pi * r / 2.4)
    for i in range(m):
        p, q = on(a0 + (a1 - a0) * i / m, r + .05), on(a0 + (a1 - a0) * (i + 1) / m, r + .05)
        for z in (.30, .78):
            tube((*p, z), (*q, z), .028, white, 6)
        box((-.05, -.05, 0), (.05, .05, high + .06), white, 0, (*p, 0))


def screen(deg, r, white, iron):
    q = At(deg, r)
    for i in range(12):
        q.box((-4.6, -.05, .75 + i * .32), (4.6, .02, .75 + i * .32 + .30), white, .02)
    for x in (-4.3, -1.5, 1.5, 4.3):
        q.box((x - .06, .02, .1), (x + .06, .12, 4.6), iron)
        q.tube((x, .1, 3.4), (x, 1.7, .15), .04, iron)
        for y in (.05, 1.7):
            q.tube((x - .05, y, .17), (x + .05, y, .17), .17, iron, 16)


def window(q, x, y, z, w, h, frame, dark, out=-1, bars=2, light=None):
    q.box((x - w / 2 - .09, y, z - .09), (x + w / 2 + .09, y + out * .07, z + h + .09), frame, .01)
    q.box((x - w / 2, y + out * .02, z), (x + w / 2, y + out * .075, z + h), light or dark, 0)
    for i in range(1, bars):
        q.box((x - w / 2 + w * i / bars - .02, y, z), (x - w / 2 + w * i / bars + .02, y + out * .095, z + h), frame, 0)
    q.box((x - w / 2, y, z + h * .55), (x + w / 2, y + out * .095, z + h * .55 + .035), frame, 0)
    q.box((x - w / 2 - .14, y, z - .16), (x + w / 2 + .14, y + out * .16, z - .09), frame, .01)


def gable(q, x0, x1, y0, y1, z, up, roof, over=.5, wall=None, hip=0.0):
    ym = (y0 + y1) / 2
    P = [(x0 - over, y0 - over, z - .12), (x1 + over, y0 - over, z - .12), (x1 + over - hip, ym, z + up), (x0 - over + hip, ym, z + up), (x0 - over, y1 + over, z - .12), (x1 + over, y1 + over, z - .12)]
    o = mesh('roof', [q.w(p) for p in P], [(0, 1, 2, 3), (3, 2, 5, 4)] + ([(1, 5, 2), (4, 0, 3)] if hip else []), roof)
    s = o.modifiers.new('s', 'SOLIDIFY')
    s.thickness = .14
    if wall and not hip:
        for x in (x0, x1):
            mesh('g', [q.w(p) for p in ((x, y0, z - .1), (x, y1, z - .1), (x, ym, z + up * .93))], [(0, 1, 2)], wall)


def pavilion(q):
    """The changing room of the school: white wood, a veranda with steps, a clock in the gable."""
    white, green = paint('pw', (.80, .79, .74)), paint('pg', (.10, .20, .15))
    tiles = surface('tiles', 'ambientcg-materials-roofing-tiles', 'RoofingTiles012B', 2.6, (.95, .80, .72), 1)
    floor = surface('deck', 'wood', 'weathered_planks' if False else 'brown_planks_03', 2.2, (.9, .85, .8), .8)
    stone, dark = surface('base', 'brick-and-block', 'brick_wall_006', 2.2, (.75, .72, .72), 1), surface('pane', tint=(.02, .026, .03), rough=.08)
    q.box((-8.5, -2.6, 0), (8.5, 6, .75), stone, .02)
    q.box((-8.7, -2.9, .75), (8.7, 6, .85), floor, .02)
    for i in range(16):                                              # boards of the wall
        q.box((-8.2, .0, .85 + i * .19), (8.2, 5.8, .85 + (i + 1) * .19 - .008), white, .008)
    for i in range(4):
        q.box((-1.8, -2.9 - .32 * (i + 1), 0), (1.8, -2.9 - .32 * i, .85 - .20 * (i + 1) + .01), floor, .02)
    for x in np.linspace(-8.3, 8.3, 9):
        q.box((x - .07, -2.75, .85), (x + .07, -2.61, 3.75), white, .015)
        if abs(x) > 1.9:
            for s in (-1, 1):
                q.tube((x, -2.68, 3.35), (x + s * .45, -2.68, 3.72), .03, white, 6)
    for a, b in ((-8.3, -2.07), (2.07, 8.3)):
        q.box((a, -2.72, 1.72), (b, -2.64, 1.80), white, .01)
        for x in np.arange(a + .1, b, .16):
            q.box((x - .018, -2.70, .95), (x + .018, -2.66, 1.72), white, 0)
    for x in (-6.4, -4.0, 4.0, 6.4):
        window(q, x, 0, 1.75, 1.15, 1.25, green, dark)
    q.box((-1.0, -.06, .85), (1.0, .02, 3.15), green, .02)
    for x in (-.5, .5):
        q.box((x - .42, -.10, .95), (x + .42, -.05, 2.95), paint('door', (.12, .26, .20)), .02)
    gable(q, -8.5, 8.5, -2.9, 6, 3.9, 2.9, tiles, .55, white)
    g = At(0, 0)
    g.x, g.y, g.t = q.w((0, 0, 0))[0], q.w((0, 0, 0))[1], q.t
    # A small gable with a clock over the steps.
    ym = -3.2
    P = [(-2.2, ym, 3.8), (2.2, ym, 3.8), (0, ym, 5.7)]
    mesh('front', [q.w(p) for p in P], [(0, 1, 2)], white)
    for s in (-1, 1):
        o = mesh('r2', [q.w(p) for p in ((s * 2.6, ym - .35, 3.62), (0, ym - .35, 5.95), (0, 1.6, 5.95), (s * 2.6, 1.6, 3.62))], [(0, 1, 2, 3) if s > 0 else (3, 2, 1, 0)], tiles)
        o.modifiers.new('s', 'SOLIDIFY').thickness = .12
    q.tube((0, ym - .02, 4.55), (0, ym - .08, 4.55), .52, green, 32)
    q.tube((0, ym - .06, 4.55), (0, ym - .10, 4.55), .45, surface('face', tint=(.85, .84, .78), rough=.4), 32)
    ink = surface('ink', tint=(.02, .02, .025))
    q.box((-.012, ym - .12, 4.55), (.012, ym - .11, 4.90), ink, 0)
    q.box((-.02, ym - .12, 4.53), (.24, ym - .11, 4.57), ink, 0)
    for i in range(12):
        a = i * math.pi / 6
        q.box((.38 * math.sin(a) - .012, ym - .12, 4.55 + .38 * math.cos(a) - .03), (.38 * math.sin(a) + .012, ym - .11, 4.55 + .38 * math.cos(a) + .03), ink, 0)
    be = model('furniture', 'painted_wooden_bench')
    for x in (-6.2, -3.6, 3.6, 6.2):
        q.put(be, (x, -.9, .85), 0, 1.0)


def school(q):
    """Three floors of old plaster, open corridors with arches, a red roof, a bell."""
    wall = surface('sw', 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 3.2, (1.05, .92, .72), .6)
    trim, tiles = surface('st', 'concrete-2', 'grey_plaster_02', 2.4, (1.7, 1.66, 1.55), .4), surface('tiles2', 'ambientcg-materials-roofing-tiles', 'RoofingTiles012A', 2.8, (.85, .66, .56), 1)
    dark, green = surface('pane', tint=(.02, .026, .03), rough=.08), paint('pg', (.10, .20, .15))
    W, D = 27, 11
    q.box((-W, 0, 0), (W, D, 11.4), wall, .04)
    for f in range(3):
        z = 3.8 * f
        q.box((-W - .2, -2.6, z + 3.55), (W + .2, .1, z + 3.80), trim, .03)
        for i, x in enumerate(np.arange(-W + .9, W, 3.1)):
            q.box((x - .20, -2.5, z), (x + .20, -2.1, z + 3.55), wall, .03)
            q.box((x - .28, -2.58, z + 2.62), (x + .28, -2.02, z + 2.74), trim, .02)
            if x + 3.1 < W:                                        # the arch between two pillars
                n, P = 9, []
                for k in range(n + 1):
                    a = math.pi * k / n
                    P.append((x + 1.55 - 1.34 * math.cos(a), 2.72 + .62 * math.sin(a)))
                for (xa, za), (xb, zb) in zip(P, P[1:]):
                    mesh('arch', [q.w(p) for p in ((xa, -2.45, z + za), (xb, -2.45, z + zb), (xb, -2.45, z + 3.56), (xa, -2.45, z + 3.56))], [(0, 1, 2, 3)], wall)
                if f:
                    q.box((x + .2, -2.42, z + .92), (x + 2.9, -2.34, z + 1.0), trim, .01)
                    for k in range(9):
                        q.box((x + .42 + k * .29 - .03, -2.40, z), (x + .42 + k * .29 + .03, -2.36, z + .92), trim, 0)
                if i % 2:
                    q.box((x + 1.0, -.04, z + .02), (x + 2.1, .02, z + 2.3), green, .02)
                else:
                    window(q, x + 1.55, 0, z + 1.0, 1.3, 1.3, green, dark, bars=3)
    gable(q, -W, W, -2.6, D, 11.6, 4.0, tiles, .8, None, 5.5)
    # The tower with the bell.
    q.box((-2.6, -3.2, 0), (2.6, 2.0, 15.0), wall, .04)
    q.box((-2.9, -3.5, 14.8), (2.9, 2.3, 15.2), trim, .04)
    for x in (-2.3, 2.3):
        for y in (-2.9, 1.7):
            q.box((x - .25, y - .25, 15.2), (x + .25, y + .25, 17.4), wall, .03)
    q.box((-2.9, -3.5, 17.4), (2.9, 2.3, 17.7), trim, .04)
    P = [(-3.1, -3.7, 17.7), (3.1, -3.7, 17.7), (3.1, 2.5, 17.7), (-3.1, 2.5, 17.7), (0, -.6, 20.6)]
    mesh('hat', [q.w(p) for p in P], [(0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4)], tiles)
    ball(q.w((0, -.6, 16.5)), .45, surface('bell', tint=(.42, .30, .12), rough=.3))
    for f in range(3):
        window(q, 0, -3.2, 3.8 * f + (1.2 if f else 3.0), 1.2, 1.6, green, dark, bars=2)
    q.box((-.9, -3.28, 0), (.9, -3.18, 2.5), green, .03)


def board(q):
    """The score board: black wood on posts, white numbers that somebody hangs up by hand."""
    black, white, post = paint('bb', (.035, .045, .04), .7), surface('chalk', tint=(.82, .81, .76), rough=.9), paint('pw', (.80, .79, .74))
    q.box((-3.0, 0, 1.2), (3.0, .14, 4.6), black, .02)
    for a, b in (((-3.1, -.03, 4.6), (3.1, .2, 4.75)), ((-3.1, -.03, 1.08), (3.1, .2, 1.22)), ((-3.12, -.03, 1.1), (-2.98, .2, 4.7)), ((2.98, -.03, 1.1), (3.12, .2, 4.7))):
        q.box(a, b, post, .01)
    for x in (-2.6, 0, 2.6):
        q.box((x - .08, .14, 0), (x + .08, .30, 4.6), post)
    words('SCHOOL GROUND', (q, (0, -.02, 4.22)), .34, white)
    for i, (t, z) in enumerate((('HOME', 3.35), ('VISITORS', 2.55), ('OVERS', 1.75))):
        words(t, (q, (-2.7, -.02, z)), .36, white, align='LEFT')
        for k in range(3):
            q.box((.7 + k * .72, -.03, z - .30), (1.3 + k * .72, -.005, z + .30), surface('plate', tint=(.02, .025, .022)), .01)


def nets(q):
    """Three practice lanes with netting."""
    iron, net = paint('ni', (.16, .22, .17)), bpy.data.materials.new('net')
    net.use_nodes = True
    t = net.node_tree
    b = t.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (.05, .06, .05, 1)
    w = t.nodes.new('ShaderNodeTexCoord')
    sep = t.nodes.new('ShaderNodeSeparateXYZ')
    t.links.new(w.outputs['Object'], sep.inputs[0])
    mx = None
    for k in range(3):
        m = t.nodes.new('ShaderNodeMath')
        m.operation = 'PINGPONG'
        m.inputs[1].default_value = .05
        t.links.new(sep.outputs[k], m.inputs[0])
        c = t.nodes.new('ShaderNodeMath')
        c.operation = 'LESS_THAN'
        c.inputs[1].default_value = .004
        t.links.new(m.outputs[0], c.inputs[0])
        if mx is None:
            mx = c
        else:
            q2 = t.nodes.new('ShaderNodeMath')
            q2.operation = 'MAXIMUM'
            t.links.new(mx.outputs[0], q2.inputs[0])
            t.links.new(c.outputs[0], q2.inputs[1])
            mx = q2
    t.links.new(mx.outputs[0], b.inputs['Alpha'])
    for i in range(4):
        x = -5.4 + 3.6 * i
        for y in (0, 4, 8, 12):
            q.tube((x, y, 0), (x, y, 3.1), .035, iron)
        q.tube((x, 0, 3.1), (x, 12, 3.1), .025, iron)
        q.flat([(x, 0, 0), (x, 12, 0), (x, 12, 3.1), (x, 0, 3.1)], net)
    for y in (0, 12):
        q.tube((-5.4, y, 3.1), (5.4, y, 3.1), .025, iron)
    q.flat([(-5.4, 12, 0), (5.4, 12, 0), (5.4, 12, 3.1), (-5.4, 12, 3.1)], net)


def roller(q):
    stone, iron = surface('roller', 'concrete-2', 'grey_plaster_02', 1.2, (1.0, .98, .95), 1.2), paint('ri', (.16, .07, .05))
    q.tube((-.65, 0, .55), (.65, 0, .55), .55, stone, 40)
    for s in (-1, 1):
        q.tube((s * .72, 0, .55), (s * .72, -1.7, 1.05), .03, iron)
    q.tube((-.72, -1.7, 1.05), (.72, -1.7, 1.05), .035, iron)


def bus(q, c=(.75, .47, .10)):
    body, dark, tyre, white = surface('bus', tint=c, rough=.25), surface('pane', tint=(.02, .026, .03), rough=.08), surface('tyre', tint=(.03, .03, .03)), surface('bw', tint=(.8, .78, .72), rough=.3)
    q.box((-4.6, -1.2, .55), (4.6, 1.2, 1.55), body, .10)
    q.box((-4.55, -1.17, 1.5), (4.2, 1.17, 2.95), white, .16)
    q.box((-4.62, -1.215, 1.30), (4.62, 1.215, 1.40), white, 0)
    for x in np.arange(-4.1, 3.6, 1.05):
        for s in (-1, 1):
            q.box((x, s * 1.15, 1.72), (x + .92, s * 1.19, 2.55), dark, .04)
    q.box((4.12, -1.0, 1.72), (4.24, 1.0, 2.65), dark, .04)
    for x in (-3.0, 3.0):
        for s in (-1, 1):
            q.tube((x, s * .95, .48), (x, s * 1.24, .48), .48, tyre, 24)
            q.tube((x, s * 1.2, .48), (x, s * 1.26, .48), .22, white, 16)


def bunting(a, b, sag, seed):
    q = np.random.default_rng(seed)
    a, b = np.array(a, float), np.array(b, float)
    n = int(np.linalg.norm(b - a) / .55)
    cols = [surface('f%d' % i, tint=c, rough=.9) for i, c in enumerate([(.62, .10, .09), (.75, .55, .10), (.10, .22, .42), (.80, .78, .70), (.10, .32, .18)])]
    p = [a + (b - a) * i / n - np.array([0, 0, sag * 4 * (i / n) * (1 - i / n)]) for i in range(n + 1)]
    for i in range(n):
        tube(p[i], p[i + 1], .008, cols[3], 4)
        d = (p[i + 1] - p[i]) * .42
        mesh('flag', [p[i] + d * .3, p[i] + d * 1.7, p[i] + d - np.array([.05 * q.normal(), .05 * q.normal(), .36])], [(0, 1, 2)], cols[i % 5])


def crooked(q):
    """The one tree of the Hill School. The wind has bent it for a hundred years."""
    bark = surface('bark', 'wood', 'bark_willow_02', 1.0, (1.1, 1.0, .9), 1.5)
    p = [np.array([0, 0, -.2]), np.array([.1, 0, 1.2]), np.array([.5, 0, 2.3]), np.array([1.4, .1, 3.1]), np.array([2.5, .1, 3.6]), np.array([3.6, 0, 4.3])]
    for i in range(5):
        r = .34 - .05 * i
        o = tube(q.w(p[i]), q.w(p[i + 1]), r, bark, 12)
        ball(q.w(p[i + 1]), r * .98, bark, 12)
    crown = leaves(model('nature-2', 'island_tree_02', .8), 2.4, 1.08, (.88, 1.06, .8))
    for (x, y, z), t, big in (((2.6, .2, 2.6), .3, .75), ((3.8, -.3, 3.2), 1.7, .8), ((4.7, .4, 3.4), 3.0, .62), ((1.6, .3, 2.6), 4.2, .5)):
        o = put(crown, q.w((x, y, z)), t, (big, big, big * .62), (0, .35))


def truck(q):
    blue, wood, dark, tyre = surface('truck', tint=(.10, .22, .36), rough=.35), surface('bed', 'wood', 'brown_planks_03', 1.6, (.9, .8, .7)), surface('pane', tint=(.02, .026, .03), rough=.08), surface('tyre', tint=(.03, .03, .03))
    q.box((2.0, -1.1, .7), (4.0, 1.1, 1.9), blue, .12)
    q.box((2.1, -1.05, 1.8), (3.5, 1.05, 2.75), blue, .14)
    q.box((3.42, -.9, 1.95), (3.56, .9, 2.6), dark, .03)
    for s in (-1, 1):
        q.box((2.4, s * 1.0, 1.95), (3.3, s * 1.07, 2.6), dark, .03)
    q.box((-3.6, -1.15, .95), (1.9, 1.15, 1.08), wood, .01)
    for i in range(3):
        for s in (-1, 1):
            q.box((-3.6, s * 1.12, 1.15 + i * .30), (1.9, s * 1.18, 1.38 + i * .30), wood, .01)
        q.box((-3.66, -1.15, 1.15 + i * .30), (-3.6, 1.15, 1.38 + i * .30), wood, .01)
    for x in (-2.4, 2.9):
        for s in (-1, 1):
            q.tube((x, s * .8, .48), (x, s * 1.15, .48), .48, tyre, 24)


def ground_school():
    white, iron = paint('pw', (.80, .79, .74)), paint('ni', (.16, .22, .17))
    screen(0, 49, white, iron)
    screen(180, 49, white, iron)
    for a, b in ((13, 44), (64, 82), (96, 168), (192, 262), (284, 316), (330, 347)):
        fence(48, a, b, white)
    pavilion(At(54, 53))
    school(At(-88, 80, .12))
    board(At(-38, 50.5))
    nets(At(128, 54))
    roller(At(77, 47.2, .7))
    bus(At(88, 61, .3))
    broad, firs, bush = trees()
    spots = [(-14, 60, 7.5, 0), (-20, 57, 9, 1), (-27, 62, 10, 0), (-47, 58, 9.5, 2), (-54, 55, 8, 0), (-60, 60, 10.5, 1), (15, 61, 7.5, 2), (21, 58, 9.5, 0), (28, 63, 11, 1), (35, 59, 9, 2), (71, 60, 10, 0), (80, 70, 12, 1),
             (98, 62, 10, 2), (106, 57, 9, 0), (114, 64, 11, 1), (142, 60, 10, 0), (151, 56, 9.5, 2), (160, 62, 11, 1), (169, 58, 8.5, 0), (191, 58, 9, 2), (200, 62, 11, 0), (209, 56, 9.5, 1), (218, 63, 11, 2), (227, 58, 10, 0), (236, 62, 11, 1), (245, 57, 9, 2),
             (-118, 60, 9.5, 1), (-111, 66, 11, 0), (-66, 66, 10, 2), (45, 74, 13, 0), (62, 74, 13, 1)]
    for d, r, h, k in spots:
        plant(broad[k], d, r, h * 1.02)
    for d in (-31, -24, 25, 40, 104, 147, 205, 232, 118, -57):
        plant(firs[int(rng.integers(len(firs)))], d + rng.normal(), 68 + 5 * rng.random(), rng.uniform(12, 17), .8)
    for i in range(110):
        d = rng.uniform(-180, 180)
        if abs((d - 54 + 180) % 360 - 180) < 11 or abs((d + 88 + 180) % 360 - 180) < 22 or abs(d) < 9 or abs(abs(d) - 180) < 8:
            continue
        plant(bush[int(rng.integers(len(bush)))], d, rng.uniform(49.5, 54), rng.uniform(.8, 1.7), 1.1)
    a, b, c = on(35, 50), on(44.5, 49.5), on(63.5, 49.5)
    for p in (a, b, c):
        tube((*p, 0), (*p, 4.6), .05, white)
    bunting((*a, 4.5), (*b, 4.5), .7, 1)
    bunting((*c, 4.5), (*on(74, 50), 4.5), .7, 2)
    tube((*on(74, 50), 0), (*on(74, 50), 4.6), .05, white)
    x, y = on(-24, 49.6)
    tube((x, y, 0), (x, y, 9.5), .06, white, 10)
    mesh('flag', [(x, y, 9.4), (x + 1.7, y + .25, 9.25), (x + 1.65, y + .2, 8.3), (x, y, 8.4)], [(0, 1, 2, 3)], surface('teal', tint=(.13, .19, .36), rough=.9))


def ground_hill():
    white, iron = paint('pw', (.80, .79, .74)), paint('ni', (.16, .22, .17))
    stone = surface('dry', 'stone', 'broken_wall', 2.0, (1.1, 1.05, 1.0), 1.4) if (SRC / 'polyhaven-textures-stone/broken_wall/1k').exists() else surface('dry', 'brick-and-block', 'brick_wall_006', 2.0, (.6, .62, .66), 1.4)
    screen(0, 47, white, iron)
    screen(180, 47, white, iron)
    # A low wall of stones where the shelf ends, and nothing behind it but air.
    for i, d in enumerate(np.arange(-172, -14, 1.35)):
        h = .85 + .12 * math.sin(d * 3) + .05 * rng.normal()
        q = At(d, 46.6)
        q.box((-.60, -.22, 0), (.60, .22, h), stone, .07)
    crooked(At(-22, 43.8, .2))
    # The school: two long houses of dark stone with slate roofs, one above the other.
    wall, slate = surface('hw', 'brick-and-block', 'brick_wall_006', 2.4, (.80, .82, .86), 1.2), surface('slate', 'ambientcg-materials-roofing-tiles', 'RoofingTiles003', 2.4, (.8, .85, .9), 1)
    green, dark, trim = paint('hg', (.07, .16, .10)), surface('pane', tint=(.02, .026, .03), rough=.08), paint('pw', (.80, .79, .74))
    for deg, r, lift, w in ((62, 60, 2.0, 13), (92, 72, 8.0, 16)):
        q = At(deg, r, .05)
        q.box((-w, 0, -3), (w, 8, lift + 5.6), wall, .04)
        for f in range(2):
            for x in np.arange(-w + 1.6, w - 1, 2.7):
                window(q, x, 0, lift + .9 + 2.8 * f, 1.0, 1.3, trim, dark)
        gable(q, -w, w, 0, 8, lift + 5.6, 3.8, slate, .5, wall)
        for x in (-w * .6, w * .5):
            q.box((x - .45, 3.4, lift + 6), (x + .45, 4.4, lift + 10.6), wall, .03)
    q = At(38, 48.5)
    q.box((-2.6, 0, 0), (2.6, 2.4, 2.5), paint('hut', (.16, .30, .22)), .02)
    gable(q, -2.6, 2.6, 0, 2.4, 2.5, .9, slate, .3, paint('hut', (.16, .30, .22)))
    broad, firs, bush = trees()
    for d in np.arange(12, 175, 3.4):
        if abs(d - 62) < 13 or abs(d - 92) < 9 or abs(d - 38) < 5:
            r = 78 + 8 * rng.random()
        else:
            r = rng.uniform(52, 60)
        for k in range(2):
            plant(firs[int(rng.integers(len(firs)))], d + rng.normal() * 1.2, r + 9 * k + 3 * rng.random(), rng.uniform(9, 17), .78)
    for d in (-60, -96, -128, -150, 186):
        plant(firs[int(rng.integers(len(firs)))], d, 50 + 3 * rng.random(), rng.uniform(6, 10), .8)
    for i in range(80):
        plant(bush[int(rng.integers(len(bush)))], rng.uniform(-175, 175), rng.uniform(47.6, 51), rng.uniform(.5, 1.1), 1.1)
    for d in (30, 46):
        x, y = on(d, 46.5)
        tube((x, y, 0), (x, y, 7), .05, white, 8)
        mesh('flag', [(x, y, 6.9), (x + 1.5, y + .3, 6.95), (x + 1.45, y + .25, 6.1), (x, y, 6.0)], [(0, 1, 2, 3)], surface('hf', tint=(.07, .22, .13), rough=.9))


def ground_river():
    white, iron = paint('pw', (.72, .68, .58)), paint('ni', (.25, .16, .10))
    screen(0, 48, white, iron)
    broad, firs, bush = trees()
    truck(At(46, 48.5, 1.2))
    # Reeds along the water, a few thin trees, a shed with a tin roof, a boat pulled up on the bank.
    weed = [leaves(m, 1.9, .8, (1.2, 1.05, .6)) for m in models('nature-5', 'weed_plant_02')]
    for i in range(420):
        d = rng.uniform(28, 152)
        r = rng.uniform(49, 58) if rng.random() < .7 else rng.uniform(47.5, 60)
        plant(weed[int(rng.integers(len(weed)))], d, r, rng.uniform(.8, 1.9), .8)
    for d, r, h, k in ((-15, 58, 8, 2), (-23, 54, 7, 0), (-31, 60, 9, 1), (-68, 57, 9, 0), (-76, 61, 8, 2), (-108, 58, 10, 1), (-131, 55, 8, 0), (-150, 60, 9, 2), (170, 57, 8, 1), (13, 59, 8, 2), (20, 62, 9, 0), (118, 56, 7, 2), (160, 61, 9, 0)):
        plant(broad[k], d, r, h)
    tin, plank = surface('tin', 'metal', 'worn_corrugated_iron', 2.0, (1.1, 1.0, .95), .9, .5), surface('shed', 'wood-3', 'weathered_planks', 1.8, (1.0, .92, .82), 1)
    q = At(-46, 51)
    q.box((-4.2, 0, 0), (4.2, 4, 2.7), plank, .02)
    q.box((-.8, -.05, 0), (.8, .02, 2.1), paint('rd', (.36, .07, .09)), .02)
    q.flat([(-4.8, -1.3, 2.55), (4.8, -1.3, 2.55), (4.8, 4.5, 3.5), (-4.8, 4.5, 3.5)], tin).modifiers.new('s', 'SOLIDIFY').thickness = .05
    for x in (-4.4, 0, 4.4):
        q.box((x - .05, -1.15, 0), (x + .05, -1.05, 2.6), plank)
    words('RIVER SCHOOL', (q, (0, -.04, 2.36)), .34, surface('chalk', tint=(.82, .81, .76), rough=.9))
    be = model('furniture', 'painted_wooden_bench')
    for x in (-3.0, 2.6):
        q.put(be, (x, -.5, 0), 0, 1.0)
    q = At(98, 49.5, .5)
    P, F = [], []
    for i in range(11):
        k = i / 10 * 2 - 1
        w = .75 * (1 - abs(k) ** 2.6)
        for x, z in ((-w, .75 + .22 * k * k), (-w * .7, .22 + .2 * k * k), (0, .08 + .25 * k * k), (w * .7, .22 + .2 * k * k), (w, .75 + .22 * k * k)):
            P.append(q.w((k * 2.6, x, z)))
        if i:
            F += [(5 * i - 5 + j, 5 * i - 4 + j, 5 * i + 1 + j, 5 * i + j) for j in range(4)]
    mesh('boat', P, F, paint('boat', (.14, .30, .36))).modifiers.new('s', 'SOLIDIFY').thickness = .04
    for i in range(60):
        plant(bush[int(rng.integers(len(bush)))], rng.uniform(-170, 25), rng.uniform(48, 56), rng.uniform(.5, 1.2), 1.1)
    st = [m for m in models('nature-5', 'rock_07')]
    for i in range(40):
        x, y = on(rng.uniform(30, 150), rng.uniform(47.5, 57))
        put(st[0], (x, y, -.08), rng.random() * 6, rng.uniform(.3, 1.0) / max(st[0]['size']) * 1.2)


def night(lights):
    """Moonlight, and the lamps that burn."""
    s = bpy.context.scene
    l = bpy.data.objects.new('moon', bpy.data.lights.new('moon', 'SUN'))
    l.data.energy, l.data.color, l.data.angle = .75, (.55, .72, 1.0), .02
    l.rotation_euler = V(SUN).to_track_quat('Z', 'Y').to_euler()
    s.collection.objects.link(l)
    w = bpy.data.worlds.new('n')
    s.world = w
    w.use_nodes = True
    w.node_tree.nodes['Background'].inputs[0].default_value = (.032, .048, .092, 1)
    w.node_tree.nodes['Background'].inputs[1].default_value = 1.6
    for at, power, c, r in lights:
        q = bpy.data.objects.new('lamp', bpy.data.lights.new('lamp', 'POINT'))
        q.data.energy, q.data.color, q.data.shadow_soft_size = power, c, r
        q.location = at
        s.collection.objects.link(q)


def ground_garden():
    """Neel's garden: a white house with eleven rooms, light in one of them, clipped hedges, a greenhouse."""
    wall = surface('vw', 'concrete-2', 'grey_plaster_02', 3.0, (2.0, 1.95, 1.85), .3)
    dark, trim = surface('pane', tint=(.02, .026, .03), rough=.05), paint('pw', (.85, .84, .80))
    warm = glow('warm', (1.0, .62, .28), 5.0)
    tiles = surface('slate', 'ambientcg-materials-roofing-tiles', 'RoofingTiles003', 2.4, (.6, .62, .68), 1)
    q = At(-14, 27.5, -.04)
    q.box((-13, 0, 0), (13, 9, 7.4), wall, .05)
    q.box((-13.3, -.3, 7.3), (13.3, 9.3, 7.7), trim, .04)
    gable(q, -13, 13, 0, 9, 7.7, 3.0, tiles, .5, None, 4.0)
    for f in range(2):
        for i, x in enumerate(np.linspace(-11.3, 11.3, 7)):
            if f == 0 and i == 3:
                continue
            window(q, x, 0, .9 + 3.7 * f, 1.35, 1.9, trim, dark, bars=3, light=warm if (f, i) == (1, 4) else None)
    q.box((-1.3, -1.8, 0), (1.3, .1, .45), trim, .03)
    for x in (-1.15, 1.15):
        q.tube((x, -1.55, .45), (x, -1.55, 3.4), .15, trim, 20)
    q.box((-1.7, -1.9, 3.4), (1.7, .1, 3.8), trim, .04)
    q.box((-.75, -.06, .45), (.75, .02, 2.9), paint('nd', (.10, .13, .22)), .03)
    # The greenhouse. There is another one.
    g = At(38, 23.5, .15)
    iron = paint('gi', (.70, .72, .70))
    pane = glass((.65, .80, .78), .22)
    for x in np.linspace(-4, 4, 9):
        for y in (0, 3.4):
            g.tube((x, y, 0), (x, y, 2.2), .03, iron, 6)
        g.tube((x, 0, 2.2), (x, 1.7, 3.2), .025, iron, 6)
        g.tube((x, 3.4, 2.2), (x, 1.7, 3.2), .025, iron, 6)
    for z in (.7, 1.45, 2.2):
        g.tube((-4, 0, z), (4, 0, z), .025, iron, 6)
    g.tube((-4, 1.7, 3.2), (4, 1.7, 3.2), .03, iron, 6)
    g.flat([(-4, 0, 0), (4, 0, 0), (4, 0, 2.2), (-4, 0, 2.2)], pane)
    g.flat([(-4, 0, 2.2), (4, 0, 2.2), (4, 1.7, 3.2), (-4, 1.7, 3.2)], pane)
    broad, firs, bush = trees()
    for x in np.linspace(-3.5, 3.5, 8):
        g.put(bush[int(rng.integers(len(bush)))], (x, 1.7, .5), rng.random() * 6, .7)
    # Hedges cut like walls: many small bushes in a box.
    hedge = [m for m in bush if m['size'][2] > .9] or bush
    for d in list(np.arange(56, 150, 1.55)) + list(np.arange(204, 306, 1.55)):
        for z in (0, .7):
            x, y = on(d + rng.normal() * .3, 23.5 + rng.normal() * .2)
            me = hedge[int(rng.integers(len(hedge)))]
            k = 1.25 / me['size'][2]
            put(me, (x, y, z - .1), rng.random() * 6, (k * .8, k * .8, k))
    for d, r, h, k in ((14, 33, 11, 0), (24, 31, 10, 1), (60, 30, 10, 2), (85, 31, 12, 0), (112, 30, 10, 1), (140, 32, 12, 2), (168, 27, 9, 0), (195, 29, 11, 1), (225, 31, 12, 0), (255, 30, 10, 2), (285, 31, 12, 1), (308, 34, 13, 0)):
        plant(broad[k], d, r, h)
    x, y = on(52, 19.5)
    tube((x, y, 0), (x, y, 3.3), .05, paint('ni', (.05, .06, .05)), 12)
    ball((x, y, 3.5), .20, glow('bulb', (1.0, .74, .42), 26))
    night([((x, y, 3.4), 900, (1.0, .70, .38), .2), (q.w((3.8, -1.2, 5.4)), 60, (1.0, .62, .28), .5)])


def ground_yard():
    """The yard behind the bakery: brick on three sides, the oven's chimney, flour sacks, crates, a rope with aprons."""
    brick = surface('yb', 'brick-and-block', 'brick_wall_006', 2.2, (1.15, .95, .85), 1.2)
    old = surface('yp', 'ambientcg-materials-painted-plaster', 'PaintedPlaster013', 2.6, (1.1, 1.0, .88), .8)
    tin, plank = surface('tin', 'metal', 'worn_corrugated_iron', 2.0, (1.1, 1.0, .95), .9, .5), surface('shed', 'wood-3', 'weathered_planks', 1.8, (1.0, .92, .82), 1)
    dark, trim, blue = surface('pane', tint=(.02, .026, .03), rough=.08), paint('pw', (.80, .79, .74)), paint('yd', (.12, .30, .42))
    tiles = surface('tiles2', 'ambientcg-materials-roofing-tiles', 'RoofingTiles012B', 2.8, (.85, .70, .60), 1)
    q = At(0, 21)                                                    # the bakery itself, behind the bowler
    q.box((-9, 0, 0), (9, 8, 5.6), brick, .03)
    gable(q, -9, 9, 0, 8, 5.6, 2.6, tiles, .5, brick)
    q.box((3.4, -.05, 0), (5.2, .02, 2.5), blue, .03)
    window(q, -5.6, 0, 1.0, 1.7, 1.5, trim, glow('oven', (1.0, .42, .12), 1.6), bars=3)
    window(q, .0, 0, 1.0, 1.7, 1.5, trim, dark, bars=3)
    for x in (-6, -2, 2, 6):
        window(q, x, 0, 3.6, 1.0, 1.2, trim, dark)
    q.box((-8.2, -1.1, 0), (-6.8, .2, 9.6), brick, .03)
    q.box((-8.35, -1.25, 9.4), (-6.65, .35, 9.8), brick, .03)
    q.flat([(-3.2, -2.3, 2.75), (6.2, -2.3, 2.75), (6.2, 0, 3.35), (-3.2, 0, 3.35)], tin).modifiers.new('s', 'SOLIDIFY').thickness = .05
    for x in (-3.0, 1.5, 6.0):
        q.box((x - .05, -2.2, 0), (x + .05, -2.1, 2.75), plank)
    words('BREAD', (q, (-1.6, -.03, 5.05)), .62, paint('pw', (.80, .79, .74)), .03)
    for deg, w, h, m, r in ((62, 11, 4.4, old, 21), (-62, 11, 6.4, brick, 21), (118, 12, 3.2, brick, 22), (-118, 12, 3.4, old, 22), (180, 11, 3.0, brick, 22)):
        a = At(deg, r)
        a.box((-w, 0, 0), (w, 5 if h > 4 else .35, h), m, .03)
        a.box((-w - .1, -.08, h), (w + .1, 5.1 if h > 4 else .45, h + .14), surface('cap', 'concrete-2', 'grey_plaster_02', 2, (1.3, 1.25, 1.2)), .03)
        if h > 4:
            for x in np.arange(-w + 2, w - 1, 3.4):
                window(a, x, 0, 1.2, 1.2, 1.5, trim, dark)
                if h > 6:
                    window(a, x, 0, 3.9, 1.2, 1.4, trim, dark)
    # What stands about: sacks, crates, a cart, chairs in which somebody sleeps in the afternoon.
    sack = surface('sack', 'textiles-and-leather-2', 'rough_linen', .6, (1.3, 1.2, 1.0), 1)
    a = At(24, 19.2)
    for i in range(9):
        o = ball(a.w((-1.6 + (i % 4) * .8 + .3 * (i > 3), -.2 + .3 * (i > 3), .26 + .42 * (i > 3) + (.36 if i == 8 else 0))), .44, sack, 20, .60)
        o.scale.y = .72
    cr = model('containers-and-storage', 'wooden_crate_01') if (SRC / 'polyhaven-models-containers-and-storage/wooden_crate_01/1k').exists() else None
    a = At(-30, 19.4)
    if cr:
        for x, z, t in ((-1, 0, .1), (.0, 0, -.2), (-.5, 1, .3), (1.1, 0, .5), (2.2, 0, 0), (1.7, 1, .1)):
            a.put(cr, (x, 0, z * cr['size'][2]), t)
    ch = model('furniture', 'plastic_monobloc_chair_01')
    for d in (-44, -48.5, 41, 46):
        At(d, 18.6).put(ch, (0, 0, 0), rng.normal() * .4)
    x0, x1 = on(74, 20.4), on(110, 20.6)
    tube((*x0, 2.6), (*x1, 2.6), .012, plank, 6)
    for i in range(7):
        k = .12 + i * .12
        p = np.array(x0) + (np.array(x1) - np.array(x0)) * k
        d = (np.array(x1) - np.array(x0)) / np.linalg.norm(np.array(x1) - np.array(x0)) * .42
        h = rng.uniform(.8, 1.1)
        mesh('apron', [(p[0] - d[0], p[1] - d[1], 2.6), (p[0] + d[0], p[1] + d[1], 2.6), (p[0] + d[0] * .9, p[1] + d[1] * .9 + .06, 2.6 - h), (p[0] - d[0] * .9, p[1] - d[1] * .9 - .05, 2.6 - h)], [(0, 1, 2, 3)], surface('linen%d' % (i % 2), tint=(.82, .80, .74) if i % 2 else (.55, .62, .70), rough=.95))
    broad, firs, bush = trees()
    plant(broad[0], 150, 25.5, 10)
    plant(broad[1], -96, 27, 9)
    for i in range(16):
        plant(bush[int(rng.integers(len(bush)))], rng.choice([100, 140, 165, 200, 230, -100]) + rng.normal() * 8, 20.6, rng.uniform(.3, .7), 1.1)


def from_above():
    """How much sun reaches the ground: everything throws its shadow, nothing is seen itself."""
    s = bpy.context.scene
    for o in list(s.collection.objects):
        if o.type in ('MESH', 'FONT', 'CURVE'):
            o.visible_camera = False
        if o.type == 'LIGHT' and o.data.type == 'POINT':
            o.hide_render = True
    m = surface('paper', tint=(.8, .8, .8), rough=1)
    mesh('floor', [(-90, -90, -.02), (90, -90, -.02), (90, 90, -.02), (-90, 90, -.02)], [(0, 1, 2, 3)], m)
    s.world.node_tree.nodes['Background'].inputs[1].default_value = 0
    c = bpy.data.objects.new('top', bpy.data.cameras.new('top'))
    s.collection.objects.link(c)
    c.data.type, c.data.ortho_scale = 'ORTHO', 128
    c.data.clip_end = 300
    c.location = (0, 0, 100)
    s.camera = c
    s.render.resolution_x = s.render.resolution_y = 1024 if WIDE < 4000 else 2048
    s.cycles.samples = 12
    s.cycles.max_bounces = 1
    s.cycles.use_denoising = True
    i = s.render.image_settings
    i.media_type, i.file_format, i.color_depth = 'MULTI_LAYER_IMAGE', 'OPEN_EXR_MULTILAYER', '16'
    s.render.filepath = str(WORK / f'shade_{WHAT}.exr')
    bpy.ops.render.render(write_still=True)


if __name__ == '__main__':
    fresh()
    if WHAT != 'garden':
        daylight()
    globals()['ground_' + WHAT]()
    # A lawn that nobody sees: it only throws its green light up at the walls.
    g = mesh('lawn', [(-120, -120, -.03), (120, -120, -.03), (120, 120, -.03), (-120, 120, -.03)], [(0, 1, 2, 3)], surface('lawnlight', tint=(.07, .12, .03) if WHAT not in ('yard', 'river') else (.26, .20, .13), rough=1))
    g.visible_camera = False
    around(WORK / f'ring_{WHAT}.exr', WIDE, -6, 26, N, eye=(0, 0, 1.8))
    print('RING')
    bpy.data.objects.remove(g)
    from_above()
    print('SHADE')
