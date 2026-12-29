"""The rooms of the school: dormitory, corridor with the telephone, the door with the sheet, the coach's kitchen, the inside of the bus.
python3 rooms.py dorm|corridor|door|kitchen|bus [size] [samples]
Everything in a room is one mesh with one picture. The picture holds colour and light together: light from real rays, followed for many
bounces, once for each hour. room_<name>.bin is the mesh, room_<name>_<hour>.webp the picture. Then room.gd makes the game files."""
from kit import *
import cv2, struct
sys.argv, _argv = [sys.argv[0], 'school'], sys.argv
from ring import At, paint, words, window, leaves
sys.argv = _argv

WHAT = sys.argv[1] if len(sys.argv) > 1 else ''
SIZE = int(sys.argv[2]) if len(sys.argv) > 2 else 2048
N = int(sys.argv[3]) if len(sys.argv) > 3 else 64
rng = np.random.default_rng(31)
Q = At(0, 0)                                                      # x right, y away from the eye, z up


def lamp(at, power, c=(1.0, .72, .42), r=.10):
    l = bpy.data.objects.new('l', bpy.data.lights.new('l', 'POINT'))
    l.data.energy, l.data.color, l.data.shadow_soft_size = power, c, r
    l.location = at
    return link(l)


def pane(at, wide, high, way, power, c):
    """Light of the sky that comes in through a window."""
    l = bpy.data.objects.new('p', bpy.data.lights.new('p', 'AREA'))
    l.data.shape, l.data.size, l.data.size_y = 'RECTANGLE', wide, high
    l.data.energy, l.data.color = power, c
    l.location = at
    l.rotation_euler = V(way).to_track_quat('-Z', 'Y').to_euler()
    return link(l)


def beam(way, power, c, soft=.02):
    l = bpy.data.objects.new('s', bpy.data.lights.new('s', 'SUN'))
    l.data.energy, l.data.color, l.data.angle = power, c, soft
    l.rotation_euler = V(way).to_track_quat('-Z', 'Y').to_euler()
    return link(l)


def air(c, k=1.0):
    s = bpy.context.scene
    w = s.world or bpy.data.worlds.new('w')
    s.world = w
    w.use_nodes = True
    w.node_tree.nodes['Background'].inputs[0].default_value = (*c, 1)
    w.node_tree.nodes['Background'].inputs[1].default_value = k


def cloth(name, c, size=.8, bump=.8):
    return surface(name, 'textiles-and-leather-2', 'rough_linen', size, tuple(x * 2.1 for x in c), bump, .95, .3)


def soft_box(lo, hi, mat, bulge=.03, n=10, wrinkle=.012, seed=0):
    """Something stuffed: a mattress, a blanket, a pillow."""
    lo, hi = np.array(lo, float), np.array(hi, float)
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1)
    bmesh.ops.subdivide_edges(bm, edges=bm.edges[:], cuts=n, use_grid_fill=True)
    for v in bm.verts:
        p = np.array(v.co) * 2
        q = np.sign(p) * np.abs(p) ** .86
        r = p * np.sqrt(np.maximum(1 - (np.roll(p, 1) ** 8) / 5 - (np.roll(p, 2) ** 8) / 5, .1))
        r = p * .35 + r * .65
        x = lo + (r + 1) / 2 * (hi - lo)
        x[2] += (bulge * (1 - p[0] ** 4) * (1 - p[1] ** 4) + wrinkle * (fbm(np.array([x[0] * 7 + seed]), np.array([x[1] * 5]), 4, seed)[0] - .5) * 2) * (p[2] > .2)
        v.co = x
    me = bpy.data.meshes.new('soft')
    bm.to_mesh(me)
    bm.free()
    me.materials.append(mat)
    me.shade_smooth()
    return link(bpy.data.objects.new('soft', me))


def drape(lo, hi, z, fall, mat, seed):
    """A blanket over a bed: it lies on top and hangs down at the sides."""
    nx, ny = 22, 26
    P, F = [], []
    for j in range(ny):
        for i in range(nx):
            u, v = i / (nx - 1) * 2 - 1, j / (ny - 1)
            w = (hi[0] - lo[0]) / 2
            a = u * (w + fall)
            over = max(0, abs(a) - w)
            x = (lo[0] + hi[0]) / 2 + np.sign(a) * min(abs(a), w) + np.sign(a) * .02 * (over > 0)
            y = lo[1] + v * (hi[1] - lo[1])
            h = z - over + .018 * (fbm(np.array([x * 6.]), np.array([y * 5. + seed]), 4, seed)[0] - .4) * (over == 0)
            x += .016 * math.sin(y * 13 + seed) * (over > 0)
            P.append((x, y, h))
    for j in range(ny - 1):
        for i in range(nx - 1):
            k = j * nx + i
            F.append((k, k + 1, k + nx + 1, k + nx))
    o = mesh('blanket', P, F, mat, True)
    s = o.modifiers.new('s', 'SOLIDIFY')
    s.thickness = .012
    return o


def bed(x, y, side, n):
    """An iron bed, its head at the wall. side: -1 left wall, 1 right wall."""
    iron = paint('bediron', (.56, .57, .54), .4)
    W, Lg = .86, 1.95
    x0 = x if side < 0 else x - Lg                                    # it lies across: head at the wall
    head, foot = (x0, x0 + Lg) if side < 0 else (x0 + Lg, x0)
    for ex, h in ((head, 1.06), (foot, .74)):
        for s in (-1, 1):
            tube((ex, y + s * W / 2, 0), (ex, y + s * W / 2, h - .10), .018, iron, 8)
        for i in range(9):                                        # the round bow on top
            a0, a1 = math.pi * i / 9, math.pi * (i + 1) / 9
            tube((ex, y - W / 2 * math.cos(a0), h - .10 + .10 * math.sin(a0)), (ex, y - W / 2 * math.cos(a1), h - .10 + .10 * math.sin(a1)), .018, iron, 6)
        tube((ex, y - W / 2, .42), (ex, y + W / 2, .42), .014, iron, 6)
        for k in range(1, 6):
            yy = y - W / 2 + W * k / 6
            tube((ex, yy, .42), (ex, yy, h - .10 + .10 * math.sqrt(max(0, 1 - ((yy - y) / (W / 2)) ** 2))), .008, iron, 6)
    for s in (-1, 1):
        box((x0, y + s * W / 2 - .015, .34), (x0 + Lg, y + s * W / 2 + .015, .39), iron, soft=.004)
    soft_box((x0 + .03, y - W / 2 + .02, .38), (x0 + Lg - .03, y + W / 2 - .02, .54), cloth('sheet', (.66, .65, .60)), .015, 8, .006, n)
    pil = head + (.24 if side < 0 else -.24)
    soft_box((pil - .19, y - .29, .53), (pil + .19, y + .29, .64), cloth('sheet', (.66, .65, .60)), .03, 8, .012, n + 7)
    c = [(.10, .17, .28), (.28, .10, .09), (.12, .22, .16), (.33, .26, .14)][n % 4]
    a, b = sorted((head + (.55 if side < 0 else -.55), foot + (-.02 if side < 0 else .02)))
    o = drape((y - W / 2, a), (y + W / 2, b), .575, .20, cloth('wool%d' % (n % 4), c, .5, 1.2), n)
    # it was made lengthwise along y: turn it across
    for v in o.data.vertices:
        v.co = (v.co[1], v.co[0], v.co[2])
    o.data.flip_normals()
    band = cloth('stripe', (.62, .58, .48))
    for q in (.10, .16):
        yy = foot + (-q if side < 0 else q)
        box((yy - .015, y - W / 2 - .012, .580), (yy + .015, y + W / 2 + .012, .592), band, soft=0)


def dorm():
    wall, dado = surface('dw', 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 3.0, (1.12, 1.04, .88), .5), surface('dd', 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 2.6, (.42, .56, .46), .5)
    floor = surface('df', 'wood', 'brown_planks_03', 2.4, (.85, .72, .60), .9, .5)
    wood, trim = paint('dwood', (.30, .19, .11), .5), paint('pw', (.80, .79, .74))
    X, Y0, Y1, H = 3.9, -3.2, 14.6, 3.5
    box((-X, Y0, -.1), (X, Y1, 0), floor, soft=0)
    for s in (-1, 1):
        box((s * X, Y0, 0), (s * (X + .25), Y1, 1.15), dado, soft=0)
        box((s * (X - .02), Y0, 1.13), (s * X, Y1, 1.19), wood, soft=.008)
        # The wall above, with a window over every second bed.
        ys = [1.6 + 3.7 * k for k in range(4)]
        edge = [Y0] + [v for y in ys for v in (y - .62, y + .62)] + [Y1]
        for a, b in zip(edge[::2], edge[1::2]):
            box((s * X, a, 1.15), (s * (X + .25), b, H), wall, soft=0)
        for y in ys:
            box((s * X, y - .62, 1.15), (s * (X + .25), y + .62, 1.45), wall, soft=0)
            box((s * X, y - .62, 2.85), (s * (X + .25), y + .62, H), wall, soft=0)
            for q in (y - .62, y - .02, y + .58):
                box((s * (X + .06), q, 1.45), (s * (X + .12), q + .04, 2.85), trim, soft=.004)
            for z in (1.45, 2.05, 2.81):
                box((s * (X + .06), y - .62, z), (s * (X + .12), y + .62, z + .04), trim, soft=.004)
            box((s * (X - .06), y - .72, 1.40), (s * (X + .1), y + .72, 1.45), trim, soft=.008)
            cur = cloth('curtain', (.50, .42, .28), .6)
            for e in (-1, 1):                                       # curtains, drawn back
                P, F = [], []
                for i in range(13):
                    k = i / 12
                    for z in (3.0, 2.2, 1.35):
                        P.append((s * (X - .10 - .035 * math.sin(k * 25 + z)), y + e * (.62 + .22 * (1 - k)), z))
                for i in range(12):
                    for j in range(2):
                        F.append((3 * i + j, 3 * i + j + 1, 3 * i + j + 4, 3 * i + j + 3))
                mesh('curtain', P, F, cur, True)
    box((-X - .25, Y1, 0), (X + .25, Y1 + .2, H), wall, soft=0)
    box((-X - .25, Y0 - .2, 0), (X + .25, Y0, H), wall, soft=0)
    box((-X - .25, Y0, H), (X + .25, Y1, H + .1), surface('ceil', 'concrete-2', 'grey_plaster_02', 3, (1.7, 1.62, 1.45), .3), soft=0)
    for y in np.arange(-2, 14.5, 2.4):
        box((-X, y, H - .22), (X, y + .16, H), wood, soft=.012)
    box((-.6, Y1 - .05, 0), (.6, Y1 + .01, 2.3), paint('pg', (.10, .20, .15)), soft=.02)
    box((-.72, Y1 - .07, 0), (.72, Y1 - .02, 2.42), trim, soft=.01)
    for k in range(8):
        y = .2 + 1.85 * k
        bed(-X + .06, y, -1, 2 * k)
        bed(X - .06, y, 1, 2 * k + 1)
        for s in (-1, 1):                                           # a small locker between two beds
            if k < 7:
                x = s * (X - .24)
                box((x - .22, y + .70, 0), (x + .22, y + 1.14, .66), wood, soft=.012)
                box((x - s * .235 - .006, y + .73, .06), (x - s * .235 + .006, y + 1.11, .60), paint('dwood2', (.38, .25, .15), .5), soft=.004)
                if (k + (s > 0)) % 2:
                    tube((x, y + .9, .66), (x, y + .9, .82), .035, surface('cup%d' % (k % 3), tint=[(.55, .12, .10), (.12, .25, .42), (.65, .62, .55)][k % 3], rough=.3), 14)
                else:
                    for j in range(3):
                        box((x - .10, y + .82, .66 + .028 * j), (x + .08, y + .98, .685 + .028 * j), surface('bk%d' % (j + k), tint=[(.42, .10, .08), (.10, .22, .32), (.50, .40, .16), (.14, .28, .16)][(j + k) % 4], rough=.7), .1 * (j - 1), soft=.003)
            # shoes under the bed, a towel over its end
            for e in (0, .11):
                xx = s * (X - 1.55)
                soft_box((xx - .13, y - .30 + e, 0), (xx + .13, y - .21 + e, .085), surface('shoe%d' % (k % 2), tint=(.72, .70, .64) if k % 2 else (.13, .10, .09), rough=.6), .01, 4, .004, k)
            if k % 3 != 1:
                xx = s * (X - .06 - 1.95 - .02)
                box((xx - .012, y - .30, .40), (xx + .012, y + .08, .78), cloth('towel%d' % (k % 3), [(.60, .30, .22), (.7, .7, .66), (.30, .42, .48)][k % 3], .5), soft=.004)
    shade = paint('enamel', (.10, .22, .18), .3)
    for y in (3.0, 8.2, 13.0):
        tube((0, y, H), (0, y, 2.75), .008, wood, 6)
        o = tube((0, y, 2.60), (0, y, 2.76), .19, shade, 28)
        for v in o.data.vertices:
            if v.co.z > 0:
                v.co.x *= .28
                v.co.y *= .28
        ball((0, y, 2.60), .045, surface('bulb', tint=(.85, .82, .72), rough=.2), 12)

    def night():
        air((.020, .032, .070), 1.0)
        for y in (1.6, 5.3, 9.0, 12.7):
            pane((X + .3, y, 2.15), 1.2, 1.4, (-1, -.05, -.45), 26, (.42, .60, 1.0))
            pane((-X - .3, y, 2.15), 1.2, 1.4, (1, .05, -.45), 9, (.42, .60, 1.0))
        beam((-.72, .10, -.62), 2.6, (.45, .62, 1.0), .015)
        lamp((-1.5, 4.6, 1.35), 13, (1.0, .66, .34), .08)                 # somebody has a torch under his blanket
        lamp((.2, 13.9, 2.35), 26, (1.0, .70, .40), .10)                  # the light over the door burns all night

    def dusk():
        air((.20, .15, .15), 1.0)
        for y in (1.6, 5.3, 9.0, 12.7):
            pane((X + .3, y, 2.15), 1.2, 1.4, (-1, -.05, -.35), 60, (1.0, .56, .32))
            pane((-X - .3, y, 2.15), 1.2, 1.4, (1, .05, -.45), 34, (.62, .66, .95))
        beam((-.86, .12, -.42), 7.0, (1.0, .52, .24), .02)
        for y in (3.0, 8.2, 13.0):
            lamp((0, y, 2.52), 55, (1.0, .74, .46), .06)
    return dict(night=night, dusk=dusk)


def corridor():
    wall, dado = surface('dw', 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 3.0, (1.10, .98, .76), .5), surface('dd', 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 2.6, (.36, .44, .55), .5)
    wood, trim = paint('dwood', (.30, .19, .11), .5), paint('pw', (.80, .79, .74))
    X0, X1, Y0, Y1, H = -1.75, 1.75, -4.0, 15, 3.3
    red, cream = surface('t1', 'concrete-2', 'grey_plaster_02', 1.3, (.85, .30, .22), .3, .35), surface('t2', 'concrete-2', 'grey_plaster_02', 1.3, (1.7, 1.58, 1.3), .3, .35)
    for i in range(7):
        for j in range(38):
            box((X0 + i * .5, Y0 + j * .5, -.05), (X0 + (i + 1) * .5 - .006, Y0 + (j + 1) * .5 - .006, 0), red if (i + j) % 2 else cream, soft=.002)
    box((X0, Y0, -.08), (X1, Y1, -.02), surface('grout', tint=(.2, .19, .17)), soft=0)
    box((X1, Y0, 0), (X1 + .2, Y1, 1.25), dado, soft=0)
    box((X1, Y0, 1.25), (X1 + .2, Y1, H), wall, soft=0)
    box((X1 - .015, Y0, 1.23), (X1 + .01, Y1, 1.29), wood, soft=.006)
    # Left: arches, open to the night.
    for k in range(6):
        y = -2.8 + 3.1 * k
        box((X0 - .4, y - .32, 0), (X0, y + .32, H), wall, soft=.02)
        box((X0 - .46, y - .38, 0), (X0 + .05, y + .38, .16), trim, soft=.02)
        P = []
        for a in np.linspace(0, math.pi, 13):
            P.append((y + 1.55 - 1.23 * math.cos(a), 2.05 + .75 * math.sin(a)))
        for (ya, za), (yb, zb) in zip(P, P[1:]):
            box((X0 - .4, ya, min(za, zb)), (X0, yb, H), wall, soft=0)
        box((X0 - .34, y + .32, .84), (X0 - .10, y + 2.78, .95), trim, soft=.02)
        for q in np.arange(y + .5, y + 2.7, .26):
            tube((X0 - .22, q, 0), (X0 - .22, q, .86), .045, trim, 10)
    box((X0 - .4, Y0, H), (X1 + .2, Y1, H + .1), surface('ceil', 'concrete-2', 'grey_plaster_02', 3, (1.7, 1.62, 1.45), .3), soft=0)
    for y in np.arange(-3, 15, 1.55):
        box((X0 - .3, y, H - .16), (X1, y + .12, H), wood, soft=.01)
    box((X0 - .4, Y1, 0), (X1 + .2, Y1 + .2, H), wall, soft=0)
    box((-.6, Y1 - .06, 0), (.6, Y1, 2.3), paint('pg', (.10, .20, .15)), soft=.02)
    # The telephone, with the shelf for the egg timer.
    ph = model('electronics-and-appliances', 'korean_public_payphone_01', .5)
    s = ph['size']
    k = .62 / s[2]
    o = put(ph, (X1 - s[1] * k / 2 - .01, 2.1, 1.16), -math.pi / 2, k)
    box((X1 - .34, 1.62, 1.04), (X1, 2.58, 1.08), wood, soft=.008)
    for y in (1.75, 2.45):
        box((X1 - .26, y - .02, .86), (X1, y + .02, 1.04), wood, soft=.006)
    glass_, sand = surface('gl', tint=(.72, .78, .76), rough=.1), surface('sand', tint=(.70, .52, .28), rough=.9)
    for z, r in ((1.10, .030), (1.16, .030)):
        ball((X1 - .22, 1.74, z + .012), .026, sand if z < 1.12 else glass_, 14)
    for z in (1.080, 1.196):
        tube((X1 - .22, 1.74, z), (X1 - .22, 1.74, z + .010), .036, wood, 18)
    for a in range(3):
        c = a * 2.1
        tube((X1 - .22 + .030 * math.cos(c), 1.74 + .030 * math.sin(c), 1.085), (X1 - .22 + .030 * math.cos(c), 1.74 + .030 * math.sin(c), 1.2), .003, wood, 5)
    cork = surface('cork', 'concrete-2', 'grey_plaster_02', .5, (1.15, .72, .38), .8)
    box((X1 - .03, 3.4, 1.45), (X1, 5.4, 2.55), cork, soft=.005)
    for a, b in (((X1 - .05, 3.34, 1.39), (X1, 5.46, 1.45)), ((X1 - .05, 3.34, 2.55), (X1, 5.46, 2.61)), ((X1 - .05, 3.34, 1.39), (X1, 3.4, 2.61)), ((X1 - .05, 5.4, 1.39), (X1, 5.46, 2.61))):
        box(a, b, wood, soft=.006)
    for i in range(9):
        y, z = 3.6 + .62 * (i % 3) + .06 * rng.normal(), 1.62 + .30 * (i // 3)
        w, h = rng.uniform(.13, .24), rng.uniform(.17, .25)
        box((X1 - .036, y - w / 2 + .1, z), (X1 - .030, y + w / 2 + .1, z + h), surface('note%d' % (i % 4), tint=[(.80, .78, .70), (.74, .68, .48), (.60, .70, .72), (.80, .62, .55)][i % 4], rough=.9), soft=0)
    b = model('furniture', 'painted_wooden_bench', .5)
    put(b, (X1 - .26, 7.4, 0), -math.pi / 2)
    put(b, (X1 - .26, 10.2, 0), -math.pi / 2)
    shade = paint('enamel', (.10, .22, .18), .3)
    for y in (2.1, 8.5, 13.5):
        box((X1 - .05, y - .04, 2.42), (X1, y + .04, 2.52), shade, soft=.004)
        tube((X1 - .02, y, 2.47), (X1 - .34, y, 2.62), .012, shade, 8)
        o = tube((X1 - .34, y, 2.50), (X1 - .34, y, 2.62), .15, shade, 24)
        for v in o.data.vertices:
            if v.co.z > 0:
                v.co.x *= .3
                v.co.y *= .3
        ball((X1 - .34, y, 2.50), .04, surface('bulb', tint=(.85, .82, .72), rough=.2), 12)

    def night():
        air((.030, .045, .090), 1.0)
        beam((.80, .18, -.52), 1.7, (.48, .64, 1.0), .015)
        for y in (2.1, 8.5, 13.5):
            lamp((X1 - .34, y, 2.43), 62 if y < 3 else 40, (1.0, .70, .40), .05)

    def dusk():
        air((.42, .33, .34), 1.0)
        beam((.88, .15, -.40), 8.5, (1.0, .54, .26), .02)
        lamp((X1 - .34, 2.1, 2.43), 30, (1.0, .70, .40), .05)
    return dict(night=night, dusk=dusk)


def kitchen():
    wall, tile = surface('dw', 'ambientcg-materials-painted-plaster', 'PaintedPlaster015', 3.0, (1.12, .92, .62), .6), surface('kt', 'concrete-2', 'grey_plaster_02', .9, (1.6, 1.62, 1.5), .3, .3)
    wood, trim, blue = paint('dwood', (.30, .19, .11), .5), paint('pw', (.80, .79, .74)), paint('kb', (.20, .36, .40), .45)
    floor = surface('df', 'wood', 'brown_planks_03', 2.0, (.95, .80, .66), .9, .5)
    X, Y, H = 1.55, 1.9, 2.6
    box((-X, -2.6, -.1), (X, Y, 0), floor, soft=0)
    box((-X, Y, 0), (-.05, Y + .2, H), wall, soft=0)
    box((.75, Y, 0), (X, Y + .2, H), wall, soft=0)
    box((-.05, Y, 0), (.75, Y + .2, 1.25), wall, soft=0)
    box((-.05, Y, 2.15), (.75, Y + .2, H), wall, soft=0)
    for q in (-.05, .33, .71):
        box((q, Y + .06, 1.25), (q + .04, Y + .11, 2.15), trim, soft=.004)
    for z in (1.25, 1.68, 2.11):
        box((-.05, Y + .06, z), (.75, Y + .11, z + .04), trim, soft=.004)
    box((-.12, Y - .10, 1.20), (.82, Y + .08, 1.25), trim, soft=.008)
    for s in (-1, 1):
        box((s * X, -2.6, 0), (s * (X + .2), Y, H), wall, soft=0)
    box((-X - .2, -2.6, H), (X + .2, Y + .2, H + .1), surface('ceil', 'concrete-2', 'grey_plaster_02', 3, (1.6, 1.45, 1.2), .3), soft=0)
    for j in range(6):
        for i in range(10):
            box((-X + .012, Y - .02, .90 + j * .0) if False else (-X + i * .15, Y - .012, .90 + (j % 3) * .15), (-X + i * .15 + .146, Y, .90 + (j % 3) * .15 + .146), tile, soft=.003)
    # Along the wall: a cupboard, the stove with the soup, a sink that drips.
    c = model('furniture', 'painted_wooden_cabinet', .5)
    put(c, (-X + .50, Y - .30, 0), 0, .92)
    enamel, black = surface('en', tint=(.76, .75, .70), rough=.25), surface('blk', tint=(.03, .03, .032), rough=.4)
    box((.02, Y - .62, 0), (.68, Y - .02, .88), enamel, soft=.02)
    box((.07, Y - .635, .22), (.63, Y - .615, .66), black, soft=.01)
    tube((.10, Y - .66, .72), (.60, Y - .66, .72), .010, surface('chrome', tint=(.6, .6, .6), rough=.2), 8)
    for i in range(4):
        tube((.14 + i * .14, Y - .635, .80), (.14 + i * .14, Y - .655, .80), .020, black, 14)
    for x in (.20, .50):
        for y in (-.44, -.18):
            tube((x, Y + y, .88), (x, Y + y, .895), .09, black, 24)
    pot = surface('potmetal', tint=(.42, .43, .44), rough=.3)
    tube((.20, Y - .44, .895), (.20, Y - .44, 1.06), .115, pot, 32)
    tube((.20, Y - .44, 1.05), (.20, Y - .44, 1.062), .105, surface('soup', tint=(.30, .29, .26), rough=.3), 32)
    tube((.24, Y - .40, 1.0), (.36, Y - .50, 1.30), .008, wood, 8)
    try:
        ke = model('electronics-and-appliances', 'vintage_electric_kettle', .3)
        put(ke, (.50, Y - .20, .895), .6, .24 / ke['size'][2])
    except StopIteration:
        pass
    box((.74, Y - .58, 0), (1.50, Y - .02, .84), blue, soft=.012)
    box((.72, Y - .60, .84), (1.52, Y, .89), surface('sink', tint=(.70, .69, .64), rough=.25), soft=.012)
    box((.86, Y - .50, .80), (1.38, Y - .12, .892), black, soft=.03)
    tube((1.12, Y - .06, .89), (1.12, Y - .06, 1.10), .012, pot, 10)
    tube((1.12, Y - .06, 1.10), (1.12, Y - .24, 1.08), .012, pot, 10)
    # A shelf with what he owns: pans, jars, two plates.
    for z in (1.62, 1.98):
        box((-X + .02, Y - .26, z), (-.22, Y, z + .025), wood, soft=.005)
    for i in range(6):
        r = .045 + .012 * (i % 3)
        cc = [(.62, .30, .10), (.58, .52, .30), (.35, .14, .08), (.66, .62, .52), (.22, .30, .14), (.50, .36, .12)][i]
        tube((-X + .13 + i * .20, Y - .13, 1.645), (-X + .13 + i * .20, Y - .13, 1.645 + .13 + .03 * (i % 2)), r, surface('jar%d' % i, tint=cc, rough=.25), 20)
        tube((-X + .13 + i * .20, Y - .13, 1.775 + .03 * (i % 2)), (-X + .13 + i * .20, Y - .13, 1.80 + .03 * (i % 2)), r * .92, wood, 20)
    for i in range(3):
        tube((-X + .22 + i * .34, Y - .14, 2.005), (-X + .22 + i * .34, Y - .14, 2.005 + [.12, .08, .16][i]), [.11, .13, .09][i], pot, 28)
    for i, r in enumerate((.12, .10, .085)):
        x = -X + .015
        tube((x, .35 - i * .34, 1.75), (x + .03, .35 - i * .34, 1.75), r, pot, 28)
        box((x + .008, .35 - i * .34 - .012, 1.75 + r), (x + .020, .35 - i * .34 + .012, 1.75 + r + .16), black, soft=.003)
    # The table, and the two chairs he has now.
    t = model('furniture', 'painted_wooden_table', .5)
    k = .74 / t['size'][2]
    put(t, (-.10, .52, 0), 0, (1.12 / t['size'][0], .68 / t['size'][1], k))
    ch = model('furniture', 'painted_wooden_chair_02', .5)
    put(ch, (-.98, .62, 0), math.pi / 2 + .15, .95)
    put(ch, (.80, .60, 0), -math.pi / 2 - .1, .95)
    st = model('furniture', 'painted_wooden_stool', .5)
    put(st, (1.22, -.9, 0), .4, .8)
    plate = surface('plate', tint=(.78, .77, .72), rough=.25)
    for x in (-.40, .24):
        tube((x, .46, .742), (x, .46, .752), .115, plate, 32)
        tube((x, .46, .752), (x, .46, .780), .085, plate, 32)
        tube((x, .46, .776), (x, .46, .782), .076, surface('soup', tint=(.30, .29, .26), rough=.3), 32)
        box((x + .14, .36, .742), (x + .155, .54, .748), pot, soft=.002)
    br = model('food-and-kitchen', 'croissant', .3) if (SRC / 'polyhaven-models-food-and-kitchen/croissant/1k').exists() else None
    tube((-.08, .70, .742), (-.08, .70, .756), .10, wood, 24)
    soft_box((-.17, .64, .752), (.01, .76, .83), surface('bread', 'concrete-2', 'grey_plaster_02', .3, (1.0, .55, .24), .8), .02, 8, .012, 3)
    # An old photograph and a calendar on the wall.
    box((X - .02, .10, 1.50), (X, .62, 2.05), surface('cal', tint=(.78, .76, .68)), soft=.003)
    box((X - .024, .12, 1.78), (X - .019, .60, 2.03), surface('calp', tint=(.30, .42, .36)), soft=0)
    box((-X, -.95, 1.52), (-X + .02, -.55, 1.82), wood, soft=.004)
    box((-X + .019, -.92, 1.55), (-X + .024, -.58, 1.79), surface('foto', tint=(.42, .36, .28)), soft=0)
    shade = paint('enamel2', (.52, .12, .08), .3)
    tube((-.10, .55, H), (-.10, .55, 1.92), .006, black, 6)
    o = tube((-.10, .55, 1.78), (-.10, .55, 1.94), .20, shade, 32)
    for v in o.data.vertices:
        if v.co.z > 0:
            v.co.x *= .22
            v.co.y *= .22
    ball((-.10, .55, 1.80), .042, surface('bulb', tint=(.85, .82, .72), rough=.2), 12)

    def night():
        air((.022, .034, .075), 1.0)
        lamp((-.10, .55, 1.74), 48, (1.0, .70, .40), .045)
        lamp((.35, Y - .72, .45), 2.2, (1.0, .42, .12), .08)
        pane((0, -2.3, 2.1), 1.6, 1.0, (0, 1, -.35), 7, (1.0, .80, .58))
    return dict(night=night)


def bus():
    skin, seat, rail = paint('busin', (.66, .68, .60), .45), surface('vinyl', 'textiles-and-leather-2', 'rough_linen', .5, (.62, .22, .16), .5, .45), surface('chrome', tint=(.6, .6, .6), rough=.25)
    low, floor = paint('buslow', (.24, .36, .34), .45), surface('busf', 'concrete-2', 'grey_plaster_02', 1.2, (.46, .46, .46), .5, .7)
    X, Y0, Y1, H = 1.12, -2.2, 6.6, 2.16
    box((-X, Y0, -.05), (X, Y1, 0), floor, soft=0)
    for i in range(24):
        box((-.24, Y0 + i * .36, 0), (.24, Y0 + i * .36 + .02, .006), surface('rib', tint=(.12, .12, .12)), soft=0)
    for s in (-1, 1):
        box((s * X, Y0, 0), (s * (X + .06), Y1, .78), low, soft=0)
        box((s * (X - .01), Y0, .76), (s * (X + .06), Y1, .82), rail, soft=.006)
        box((s * X, Y0, 1.56), (s * (X + .06), Y1, H - .15), skin, soft=0)
        for y in np.arange(Y0, Y1 + .1, 1.02):
            box((s * X, y - .045, .80), (s * (X + .06), y + .045, 1.58), skin, soft=.01)
        for y in np.arange(Y0 + .045, Y1 - .5, 1.02):
            box((s * (X + .015), y, 1.18), (s * (X + .035), y + .93, 1.20), rail, soft=.002)
        tube((s * .62, Y0, 1.80), (s * .62, Y1, 1.80), .014, rail, 10)
        # the roof comes round at its edge
        for k in range(6):
            a0, a1 = math.pi / 2 * k / 6, math.pi / 2 * (k + 1) / 6
            p = [(s * (X - .22 + .24 * math.cos(a)), H - .17 + .17 * math.sin(a)) for a in (a0, a1)]
            mesh('r', [(p[0][0], Y0, p[0][1]), (p[1][0], Y0, p[1][1]), (p[1][0], Y1, p[1][1]), (p[0][0], Y1, p[0][1])], [(0, 1, 2, 3)], skin)
    box((-X + .2, Y0, H), (X - .2, Y1, H + .03), skin, soft=0)
    for y in np.arange(Y0 + .5, Y1, 1.02):
        for s in (-1, 1):
            x0, x1 = sorted((s * .30, s * 1.06))
            soft_box((x0, y - .24, .36), (x1, y + .22, .50), seat, .012, 7, .004, int(y * 7))
            o = soft_box((x0, y + .17, .46), (x1, y + .28, .98), seat, .0, 7, .0, int(y * 9))
            box((x0 + .02, y - .20, .28), (x1 - .02, y + .24, .37), rail, soft=.006)
            for x in (x0 + .08, x1 - .08):
                tube((x, y - .12, 0), (x, y - .12, .3), .014, rail, 8)
                tube((x, y + .18, 0), (x, y + .18, .3), .014, rail, 8)
            tube((x0 + .02, y + .225, 1.00), (x1 - .02, y + .225, 1.00), .016, rail, 10)
            for x in (x0 + .02, x1 - .02):
                tube((x, y + .225, .5), (x, y + .225, 1.00), .014, rail, 8)
    # Behind them the wide window at the back: they look forward, and we look at them from where the driver sits.
    box((-X, Y1, 0), (X, Y1 + .06, .92), low, soft=0)
    box((-X, Y1, 1.72), (X, Y1 + .06, H), skin, soft=0)
    box((-.03, Y1, .9), (.03, Y1 + .06, 1.74), skin, soft=.01)
    for s in (-1, 1):
        box((s * (X - .10), Y1, .9), (s * X, Y1 + .06, 1.74), skin, soft=.01)
    box((-X, Y0 - .06, 0), (X, Y0, H), skin, soft=0)
    # The last row goes from wall to wall, and somebody has forgotten a bag on it.
    soft_box((-1.06, Y1 - .62, .36), (1.06, Y1 - .16, .50), seat, .012, 9, .004, 91)
    soft_box((-1.06, Y1 - .20, .46), (1.06, Y1 - .08, 1.0), seat, .0, 9, .0, 92)
    soft_box((-.75, Y1 - .52, .49), (-.30, Y1 - .22, .80), cloth('bag1', (.20, .24, .34), .5), .0, 9, .0, 3)
    # The two numbers in chalk, on the backs of the seats before them.
    chalk = surface('chalk', tint=(.85, .84, .80), rough=1)

    def day():
        air((.62, .70, .82), 1.15)
        beam((.62, .35, -.62), 9.0, (1.0, .90, .74), .01)

    def dusk():
        air((.34, .29, .36), 1.0)
        beam((.80, .45, -.30), 6.0, (1.0, .50, .24), .015)
    return dict(morning=day, dusk=dusk)


def door():
    """A piece of the pavilion, seen from its veranda: the door on which the sheet hangs every Thursday."""
    white, green, dk = paint('pw', (.80, .79, .74)), paint('pg', (.10, .20, .15)), paint('door', (.13, .27, .21))
    floor, wood = surface('deck', 'wood', 'brown_planks_03', 2.2, (.95, .88, .80), .9), paint('dwood', (.30, .19, .11), .5)
    tin = surface('ceilb', 'ambientcg-materials-painted-wood', 'PaintedWood009C', 1.6, (.85, .88, .86), .6)
    brass = surface('brass', tint=(.62, .44, .16), rough=.3)
    box((-4.4, -2.7, -.12), (4.4, 0, 0), floor, soft=.01)
    for i in range(16):
        z = i * .19
        for a, b in ((-4.4, -.62), (.62, 4.4)):
            box((a, 0, z), (b, .10, z + .183), white, soft=.007)
        if z > 2.25:
            box((-.62, 0, z), (.62, .10, z + .183), white, soft=.007)
    for a, b in (((-.72, -.035, 0), (-.58, .10, 2.36)), ((.58, -.035, 0), (.72, .10, 2.36)), ((-.80, -.05, 2.28), (.80, .10, 2.42))):
        box(a, b, green, soft=.01)
    box((-.58, .02, .02), (.58, .07, 2.28), dk, soft=.004)
    for x0, x1 in ((-.50, -.05), (.05, .50)):
        for z0, z1 in ((.16, .88), (1.02, 2.16)):
            box((x0, .000, z0), (x1, .035, z1), dk, soft=.014)
            box((x0 + .05, -.008, z0 + .05), (x1 - .05, .02, z1 - .05), dk, soft=.012)
    ball((.47, -.035, 1.02), .030, brass, 18)
    box((.445, -.006, .93), (.495, .01, 1.12), brass, soft=.004)
    box((-.13, -.012, 2.47), (.13, 0, 2.60), brass, soft=.004)
    # Windows at both sides, a bench, hooks with bags, bats in a corner.
    for x in (-2.55, 2.55):
        window(Q, x, 0, 1.05, 1.25, 1.10, green, surface('pane', tint=(.05, .065, .075), rough=.06), bars=3)
    be = model('furniture', 'painted_wooden_bench', .6)
    put(be, (-2.3, -.38, 0), 0, 1.0)
    box((1.05, -.02, 1.72), (1.86, .0, 1.80), wood, soft=.005)
    for i in range(4):
        x = 1.14 + i * .21
        tube((x, -.01, 1.76), (x, -.08, 1.75), .008, brass, 8)
        tube((x, -.08, 1.75), (x, -.085, 1.79), .008, brass, 8)
    soft_box((1.06, -.26, 1.02), (1.42, -.02, 1.62), cloth('bag1', (.20, .24, .34), .5), .0, 9, .0, 3)
    tube((1.14, -.09, 1.76), (1.12, -.12, 1.60), .010, cloth('strap', (.4, .33, .2)), 6)
    tube((1.35, -.09, 1.76), (1.36, -.12, 1.60), .010, cloth('strap', (.4, .33, .2)), 6)
    capm = cloth('cap1', (.10, .14, .24), .4)
    ball((1.76, -.11, 1.70), .095, capm, 20, .62)
    bat = surface('willow', 'wood-3', 'red_oak_veneer', .8, (1.5, 1.12, .72), .4)
    for i, x in enumerate((3.35, 3.52, 3.70)):
        lean = .10 + .02 * i
        box((x - .052, -.022, 0), (x + .052, .022, .56), bat, soft=.012).rotation_euler = (-lean, .03 * (i - 1), 0)
        o = bpy.context.scene.collection.objects[-1]
        o.location = (0, -.22, .0)
        tube((x + .005, -.17 + .0, .55), (x + .01, -.12, .86), .017, surface('grip%d' % i, tint=[(.30, .06, .05), (.05, .08, .20), (.10, .10, .10)][i]), 10)
    cr = model('containers-and-storage', 'plastic_crate_02', .5) if (SRC / 'polyhaven-models-containers-and-storage/plastic_crate_02/1k').exists() else None
    if cr:
        put(cr, (-3.75, -.5, 0), .2, .42 / max(cr['size'][:2]))
        for i in range(6):
            x, y = -3.86 + (i % 3) * .11, -.56 + (i // 3) * .12
            tube((x, y, .04), (x, y, .27), .036, surface('bot%d' % (i % 3), tint=[(.18, .40, .55), (.60, .60, .56), (.55, .20, .14)][i % 3], rough=.2), 14)
            tube((x, y, .27), (x, y, .31), .016, white, 10)
    # The roof of the veranda and its posts.
    for i in range(14):
        box((-4.4, -2.9 + i * .215, 2.98 - .02 * (13 - i)), (4.4, -2.9 + (i + 1) * .215 - .006, 3.02 - .02 * (13 - i)), tin, soft=.003)
    for x in np.arange(-4.2, 4.3, 1.2):
        box((x - .04, -2.9, 2.82), (x + .04, 0, 2.94), white, soft=.006)
    for x in (-4.2, -2.1, 2.1, 4.2):
        box((x - .06, -2.66, 0), (x + .06, -2.54, 2.86), white, soft=.012)
    box((-4.4, -2.70, 2.68), (4.4, -2.52, 2.84), white, soft=.012)

    def day():
        daylight()
        # The lawn before the steps throws green light under the roof.
        g = mesh('lawn', [(-40, -60, -.6), (40, -60, -.6), (40, -2.75, -.6), (-40, -2.75, -.6)], [(0, 1, 2, 3)], surface('lawnlight', tint=(.085, .115, .055), rough=1))
        g['out'] = 1
    return dict(day=day)


# ---- one mesh, one picture

# What the eye does by itself: a wall that everybody knows is white looks white, also under a roof beside a lawn.
EYE = {'door': (1.02, .98, 1.16), 'bus': (1.0, .98, 1.04)}


def develop(name, hour):
    """Like a photograph from its negative: the light as it was, brought into the range a picture can hold. How much is written down,
    and the game takes it back."""
    import json
    out = np.load(WORK / f'room_{name}_{hour}.npy').astype(np.float32) * np.array(EYE.get(name, (1, 1, 1)), np.float32)
    # A few rays bring back far too much light and leave a bright dot with a dark ring. There the light of all around it counts.
    for size, more in ((5, 1.5), (9, 1.6), (9, 1.6)):
        l = out.max(-1)
        k = 255 / max(float(np.percentile(l, 99.95)), 1e-4)
        around = cv2.medianBlur(np.clip(np.sqrt(l * k / 255) * 255, 0, 255).astype(np.uint8), size).astype(np.float32) / 255
        around = around * around * 255 / k
        dot = (l > around * more + 2e-3).astype(np.uint8)
        near = cv2.dilate(dot, np.ones((7, 7), np.uint8)) > 0
        now = np.where(near, np.clip(l, around * .88, around * 1.12), l)
        out = out * (now / np.maximum(l, 1e-5))[..., None]
        hole = near & (l < around * .72)                     # nothing is left there to make brighter: the colour comes from around it
        if hole.any():
            for c in range(3):
                e = cv2.medianBlur(np.clip(np.sqrt(np.maximum(out[..., c], 0) * k / 255) * 255, 0, 255).astype(np.uint8), 9).astype(np.float32) / 255
                out[..., c] = np.where(hole, e * e * 255 / k, out[..., c])
        print('   dots', name, hour, size, round(float(dot.mean()) * 100, 3), '%', flush=True)
    l = out.max(-1)
    gain = float(np.clip(2.3 / max(np.percentile(l[l > 1e-4], 99.6), 1e-3), 1.0, 9.0)) if name in ('door', 'dorm', 'corridor', 'kitchen', 'bus') else 1.0
    enc = np.clip(out * gain / 2.6, 0, 1) ** (1 / 2.2)
    path = OUT / f'room_{name}_{hour}.webp'
    cv2.imwrite(str(path), (enc[..., ::-1] * 255 + .5).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 93])
    book = OUT / 'rooms.json'
    all_ = json.loads(book.read_text()) if book.exists() else {}
    if gain != 1.0:
        all_[f'{name}_{hour}'] = round(gain, 4)
        book.write_text(json.dumps(all_, indent=1, sort_keys=True) + '\n')
    print('BAKED', name, hour, round(gain, 2), path.stat().st_size // 1024, 'KB', flush=True)

def bake(name, states):
    s = bpy.context.scene
    objs = [o for o in s.collection.objects if o.type in ('MESH', 'FONT') and not o.get('out')]
    bpy.ops.object.select_all(action='DESELECT')
    for o in objs:
        o.select_set(True)
    bpy.context.view_layer.objects.active = objs[0]
    bpy.ops.object.convert(target='MESH')
    bpy.ops.object.make_single_user(object=True, obdata=True)
    anchor = mesh('all', [(0, 0, -50), (.001, 0, -50), (0, .001, -50)], [(0, 1, 2)], objs[0].data.materials[0])
    bpy.ops.object.select_all(action='DESELECT')
    for o in s.collection.objects:
        if o.type == 'MESH' and not o.get('out'):
            # Pictures that follow their own net keep it; the net for the light is a new one.
            if not o.data.uv_layers:
                o.data.uv_layers.new(name='UVMap')
            o.data.uv_layers[0].name = 'UVMap'
            o.select_set(True)
    bpy.context.view_layer.objects.active = anchor
    bpy.ops.object.join()
    o = bpy.context.view_layer.objects.active
    me = o.data
    print('MESH', name, len(me.polygons), 'faces', len(me.materials), 'materials', flush=True)
    lay = me.uv_layers.new(name='light')
    me.uv_layers.active = lay
    me.uv_layers['UVMap'].active_render = True
    bpy.ops.object.mode_set(mode='EDIT')
    bpy.ops.mesh.select_all(action='SELECT')
    bpy.ops.uv.smart_project(angle_limit=math.radians(60), island_margin=.0012, area_weight=.0, correct_aspect=True, scale_to_bounds=False)
    bpy.ops.object.mode_set(mode='OBJECT')
    s.render.bake.margin = 6
    s.render.bake.use_clear = True

    def shoot(kind, size, samples, **k):
        im = bpy.data.images.new('b', size, size, float_buffer=True)
        im.colorspace_settings.name = 'Non-Color'
        nodes = []
        for m in me.materials:
            t = m.node_tree
            n = t.nodes.new('ShaderNodeTexImage')
            n.image = im
            t.nodes.active = n
            nodes.append((t, n))
        s.cycles.samples = samples
        bpy.ops.object.select_all(action='DESELECT')
        o.select_set(True)
        bpy.context.view_layer.objects.active = o
        bpy.ops.object.bake(type=kind, **k)
        a = np.zeros(size * size * 4, np.float32)
        im.pixels.foreach_get(a)
        for t, n in nodes:
            t.nodes.remove(n)
        bpy.data.images.remove(im)
        return a.reshape(size, size, 4)[::-1, :, :3]
    colour = shoot('DIFFUSE', SIZE, 4, pass_filter={'COLOR'})
    print('COLOUR', flush=True)
    for hour, light in states.items():
        for l in [q for q in s.collection.objects if q.type == 'LIGHT']:
            bpy.data.objects.remove(l)
        light()
        s.cycles.max_bounces = 8
        s.cycles.diffuse_bounces = 6
        half = SIZE * 3 // 8
        a = shoot('DIFFUSE', half, N, pass_filter={'DIRECT', 'INDIRECT'})
        # What is left of the grain goes; edges of the light stay.
        q = np.log1p(np.maximum(a, 0) * 8).astype(np.float32)
        q = cv2.bilateralFilter(q, 7, .16, 2.2)
        q = cv2.bilateralFilter(q, 5, .10, 1.6)
        a = np.expm1(q) / 8
        a = cv2.resize(a, (SIZE, SIZE), interpolation=cv2.INTER_CUBIC)
        np.save(WORK / f'room_{name}_{hour}.npy', np.maximum(colour * a, 0).astype(np.float16))
        develop(name, hour)
    # The mesh: place, normal, place in the picture. Every corner by itself, equal ones once.
    me.calc_loop_triangles()
    T = np.zeros(len(me.loop_triangles) * 3, np.int32)
    me.loop_triangles.foreach_get('loops', T)
    LV = np.zeros(len(me.loops), np.int32)
    me.loops.foreach_get('vertex_index', LV)
    P = np.zeros(len(me.vertices) * 3, np.float32)
    me.vertices.foreach_get('co', P)
    P = P.reshape(-1, 3)
    M = np.zeros(len(me.loops) * 3, np.float32)
    me.corner_normals.foreach_get('vector', M)
    U = np.zeros(len(me.loops) * 2, np.float32)
    me.uv_layers['light'].data.foreach_get('uv', U)
    U, M = U.reshape(-1, 2), M.reshape(-1, 3)
    key = np.concatenate([LV[T, None], np.round(U[T] * 16384), np.round(M[T] * 40)], 1).astype(np.int64)
    _, first, inv = np.unique(key, axis=0, return_index=True, return_inverse=True)
    l = T[first]
    p, n, u = P[LV[l]], M[l], U[l]
    keep = p[inv.reshape(-1, 3)][:, 0, 2] > -40
    I = inv.reshape(-1, 3)[keep][:, ::-1]
    used, I = np.unique(I, return_inverse=True)
    I = I.reshape(-1, 3)
    p, n, u = p[used], n[used], u[used]
    g = lambda a: np.stack([a[:, 0], a[:, 2], -a[:, 1]], 1).astype('<f4')
    with open(WORK / f'room_{name}.bin', 'wb') as f:
        f.write(struct.pack('<II', len(p), len(I)))
        f.write(g(p).tobytes())
        f.write(g(n).tobytes())
        f.write(np.stack([u[:, 0], 1 - u[:, 1]], 1).astype('<f4').tobytes())
        f.write(I.astype('<i4').tobytes())
    print('ROOM', name, len(p), 'points', len(I), 'triangles', flush=True)


if __name__ == '__main__':
    fresh()
    st = globals()[WHAT]()
    bake(WHAT, st)
