"""The large things of the school: the stone roller, Neel's machine, the coach's scooter, the crate of bottles, balls in the grass.
python3 props.py roller|machine|machine_cover|scooter|crate|balls [size]
One mesh, one picture each: its colours with the shade of its own corners. The light comes from the game."""
import sys
_argv = sys.argv
sys.argv = [_argv[0], _argv[1], _argv[2] if len(_argv) > 2 else '1024', '48']
import rooms
from rooms import *

iron = lambda: paint('proll', (.13, .20, .16), .5)
steel = lambda: surface('chrome', tint=(.52, .53, .54), rough=.25)
black = lambda: surface('rubber', tint=(.035, .035, .037), rough=.8)


def ring(at, r, t, mat, way='x', n=36):
    """A tyre."""
    bpy.ops.mesh.primitive_torus_add(location=at, major_radius=r, minor_radius=t, major_segments=n, minor_segments=12, rotation=(0, math.pi / 2, 0) if way == 'x' else (math.pi / 2, 0, 0))
    o = bpy.context.object
    o.data.materials.append(mat)
    o.data.shade_smooth()
    return o


def roller():
    """Four hundred kilos: a drum of stone in an iron frame, with a long handle."""
    stone = surface('rollstone', 'concrete-2', 'grey_plaster_02', .8, (.92, .90, .84), 1.2, .9)
    r, w = .36, .92
    o = tube((-w / 2, 0, r), (w / 2, 0, r), r, stone, 64)
    for s in (-1, 1):
        tube((s * w / 2, 0, r), (s * (w / 2 + .012), 0, r), r * .93, stone, 64)
        tube((s * (w / 2 + .01), 0, r), (s * (w / 2 + .05), 0, r), .065, iron(), 20)
        for k in range(6):
            a = k * math.pi / 3
            tube((s * (w / 2 + .02), .045 * math.cos(a), r + .045 * math.sin(a)), (s * (w / 2 + .032), .045 * math.cos(a), r + .045 * math.sin(a)), .009, steel(), 8)
        box((s * (w / 2 + .045), -.030, r - .035), (s * (w / 2 + .062), .62, r + .035), iron(), soft=.004)
        tube((s * (w / 2 + .053), .60, r), (s * .16, 1.32, .92), .020, iron(), 12)
    box((-w / 2 - .06, .56, r - .02), (w / 2 + .06, .62, r + .02), iron(), soft=.004)
    tube((-.44, 1.34, .93), (.44, 1.34, .93), .019, iron(), 14)
    wood = paint('dwood', (.34, .22, .13), .5)
    for s in (-1, 1):
        tube((s * .20, 1.34, .93), (s * .42, 1.34, .93), .026, wood, 14)
    # Old grass on the drum.
    for i in range(60):
        a, x = rng.uniform(0, 6.28), rng.uniform(-.44, .44)
        ball((x, (r + .001) * math.cos(a), r + (r + .001) * math.sin(a)), .010 * rng.uniform(.5, 1.3), surface('gr', tint=(.16, .25, .07), rough=1), 6, .4)


def machine():
    """It stands on three legs: two rubber wheels between which the ball is shot out, a bowl for the balls, a lamp and a small plate."""
    red, cream = paint('mred', (.46, .07, .05), .35), paint('mcream', (.72, .68, .56), .4)
    for a in (math.pi / 2, math.pi / 2 + 2.1, math.pi / 2 - 2.1):
        tube((0, 0, .98), (.52 * math.cos(a), .52 * math.sin(a), .02), .020, steel(), 12)
        ball((.52 * math.cos(a), .52 * math.sin(a), .022), .030, black(), 12)
    tube((0, 0, .60), (0, 0, 1.05), .034, steel(), 16)
    box((-.21, -.17, 1.04), (.21, .30, 1.34), red, soft=.035)
    box((-.215, -.08, 1.12), (.215, .20, 1.15), cream, soft=.004)
    for z in (1.40, 1.70):                                          # the wheels, one over the other
        ring((0, -.12, z), .105, .040, black(), 'x')
        tube((-.035, -.12, z), (.035, -.12, z), .085, cream, 28)
        tube((-.07, -.12, z), (.07, -.12, z), .018, steel(), 14)
    for s in (-1, 1):
        box((s * .062 - .010, -.18, 1.30), (s * .062 + .010, -.04, 1.86), red, soft=.006)
    tube((0, -.42, 1.55), (0, .05, 1.55), .050, steel(), 24)          # the mouth
    tube((0, -.422, 1.55), (0, -.41, 1.55), .042, black(), 24)
    tube((0, .05, 1.55), (0, .30, 1.80), .050, steel(), 24)
    for k in range(5):                                              # the bowl with the balls
        z0, z1 = 1.80 + .03 * k, 1.83 + .03 * k
        bpy.ops.mesh.primitive_cone_add(vertices=36, radius1=.07 + .035 * k, radius2=.105 + .035 * k, depth=.03, location=(0, .30, (z0 + z1) / 2), end_fill_type='NOTHING')
        bpy.context.object.data.materials.append(cream)
        bpy.context.object.data.shade_smooth()
    leather = surface('leather', tint=(.30, .025, .025), rough=.35)
    for i in range(9):
        a = i * 2.4
        ball((.045 * math.sqrt(i) * math.cos(a), .30 + .045 * math.sqrt(i) * math.sin(a), 1.90 + .010 * (i % 3)), .036, leather, 14)
    ball((.13, -.175, 1.27), .020, surface('lampg', tint=(.20, .85, .30), rough=.2), 12)
    for i in range(3):
        tube((-.13 + .06 * i, -.172, 1.24), (-.13 + .06 * i, -.200, 1.24), .017, black(), 14)
    box((-.09, -.176, 1.06), (.09, -.170, 1.10), surface('brass', tint=(.62, .44, .16), rough=.3), soft=.001)
    tube((.21, .15, 1.10), (.30, .30, .80), .010, black(), 8)
    tube((.30, .30, .80), (.42, .55, .02), .010, black(), 8)


def machine_cover():
    """Under a sheet, with a hole in front like a mouth."""
    c = cloth('dust', (.60, .58, .52), .7, 1.0)
    n, m = 40, 26
    P, F = [], []
    for j in range(m):
        v = j / (m - 1)
        z = 2.06 * (1 - v) ** .9 + .03
        base = .10 + .20 * min(1, v * 5) + .16 * v ** 1.3
        for i in range(n):
            a = 2 * math.pi * i / n
            fold = 1 + (.05 + .13 * v) * math.sin(a * 7 + 1.2 * math.sin(a * 2)) * min(1, v * 2) + .04 * math.sin(a * 13 + v * 3)
            x, y = base * fold * math.cos(a), base * fold * math.sin(a) * 1.15 + .07
            P.append((x, y, z + (.02 * math.sin(a * 5) if j == m - 1 else 0)))
    for j in range(m - 1):
        for i in range(n):
            k, q = j * n + i, j * n + (i + 1) % n
            F.append((k, k + n, q + n, q))
    P.append((0, .07, 2.10))
    for i in range(n):
        F.append((len(P) - 1, i, (i + 1) % n))
    mesh('cover', P, F, c, True)
    tube((0, -.45, 1.55), (0, -.10, 1.55), .050, steel(), 24)
    tube((0, -.452, 1.55), (0, -.44, 1.55), .042, black(), 24)


def scooter():
    """The coach's scooter. It has seen better days, and it has seen him."""
    body, seat = paint('scoot', (.30, .42, .40), .35), surface('vinyl', 'textiles-and-leather-2', 'rough_linen', .5, (.20, .12, .08), .5, .45)
    for y in (-.60, .62):
        ring((0, y, .23), .175, .052, black(), 'x')
        tube((-.03, y, .23), (.03, y, .23), .12, steel(), 28)
    # The shield in front, the floor, the round back.
    n = 14
    P, F = [], []
    for j in range(n):
        v = j / (n - 1)
        z, y = .30 + .62 * v, -.36 - .13 * math.sin(v * 1.6)
        w = .22 + .05 * math.sin(v * math.pi)
        for i in range(9):
            u = i / 8 * 2 - 1
            P.append((u * w, y + .10 * u * u, z - .05 * u * u * (v > .8)))
    for j in range(n - 1):
        for i in range(8):
            k = j * 9 + i
            F.append((k, k + 1, k + 10, k + 9))
    o = mesh('shield', P, F, body, True)
    o.modifiers.new('s', 'SOLIDIFY').thickness = .022
    box((-.16, -.40, .25), (.16, .16, .31), body, soft=.02)
    for i in range(4):
        box((-.12 + .07 * i, -.34, .31), (-.095 + .07 * i, .12, .317), black(), soft=.002)
    ball((0, .46, .45), .30, body, 32, .78).scale = (.78, 1.35, 1)
    for s in (-1, 1):
        ball((s * .19, .55, .40), .17, body, 24, .95).scale = (.62, 1.5, 1)
        box((s * .295, .44, .36), (s * .300, .64, .40), steel(), soft=.002)
    soft_box((-.14, .10, .68), (.14, .78, .80), seat, .02, 9, .006, 2)
    ball((0, -.56, .40), .175, body, 24, .8).scale = (.62, 1.45, 1)
    tube((0, -.60, .25), (0, -.42, 1.00), .026, steel(), 14)
    tube((0, -.44, .92), (0, -.40, 1.05), .055, body, 20)
    ball((0, -.47, 1.02), .078, body, 24)
    tube((0, -.545, 1.02), (0, -.52, 1.02), .062, surface('lampw', tint=(.80, .80, .72), rough=.1), 28)
    for s in (-1, 1):
        tube((0, -.41, 1.04), (s * .30, -.32, 1.06), .013, steel(), 12)
        tube((s * .22, -.345, 1.055), (s * .34, -.31, 1.062), .019, black(), 14)
        tube((s * .25, -.34, 1.06), (s * .30, -.36, 1.26), .005, steel(), 8)
        ball((s * .30, -.36, 1.28), .050, steel(), 18, .8)
    box((-.09, .86, .50), (.09, .875, .60), surface('plate', tint=(.72, .70, .60), rough=.5), soft=.003)
    ball((0, .84, .66), .035, surface('lampr', tint=(.45, .03, .02), rough=.2), 14)
    tube((.12, .05, .26), (.22, .14, .01), .012, steel(), 8)           # the stand


def crate():
    """The crate the twelfth man carries: bottles, a towel, bananas."""
    c = model('containers-and-storage', 'plastic_crate_02', .6)
    put(c, (0, 0, 0), 0, .46 / max(c['size'][:2]))
    cols = [(.16, .38, .55), (.62, .61, .56), (.55, .18, .12), (.18, .40, .22), (.62, .48, .14)]
    white = surface('capw', tint=(.80, .79, .74), rough=.4)
    for i in range(8):
        x, y = -.15 + .10 * (i % 4), -.07 + .13 * (i // 4)
        tube((x, y, .02), (x, y, .24), .036, surface('bot%d' % (i % 5), tint=cols[i % 5], rough=.2), 18)
        tube((x, y, .24), (x, y, .262), .024, white, 14)
        tube((x, y, .262), (x, y, .285), .011, white, 10)
        box((x - .025, y - .0375, .10), (x + .025, y - .0355, .15), white, soft=0)
    soft_box((-.20, .04, .24), (.02, .16, .32), cloth('towelr', (.52, .16, .11), .4), .02, 9, .02, 4)


def balls():
    """Balls in wet grass, like eggs."""
    leather = surface('leather', tint=(.30, .025, .025), rough=.35)
    seam = surface('seam', tint=(.72, .66, .52), rough=.8)
    for i in range(16):
        a, d = i * 2.4, .25 + .42 * math.sqrt(i)
        x, y = d * math.cos(a), d * math.sin(a)
        ball((x, y, .034), .036, leather, 20)
        o = ring((x, y, .034), .0362, .0012, seam, 'x', 28)
        o.rotation_euler = (rng.uniform(0, 3), rng.uniform(0, 3), 0)


def white_sky():
    air((1, 1, 1), 1.0)


if __name__ == '__main__':
    fresh()
    name = _argv[1]
    globals()[name]()
    bake(name, dict(own=white_sky))
