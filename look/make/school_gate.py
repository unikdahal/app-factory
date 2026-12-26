"""The gate of the school, still shut: a picture for the road. python3 look/make/school_gate.py, bake.gd, views/school.gd.
The mesh is only needed for the picture and does not go into the app."""
import numpy as np

from street import (BRICK, BRICKS, CLOTH, CONCRETE, CREAM, DARK, DUSTY, LEAF2, METAL, OCHRE, PLASTER, ROSE, STONE, TIN, WHITE, WOOD, Light, Mesh, Place, house, save, tree)

if __name__ == "__main__":
    m = Mesh()
    h = Place(m, 0, 0, 0)
    for i in range(-8, 8):                                                       # the ground before and behind the gate
        for j in range(-10, 5):
            green = j * 3 < -4 and abs(i * 3 + 1.5) > 2.6
            h.quad([(i * 3, 0, j * 3 + 3), (i * 3 + 3, 0, j * 3 + 3), (i * 3 + 3, 0, j * 3), (i * 3, 0, j * 3)], np.array([.17, .24, .09]) if green else np.array([.50, .42, .32]), keep=True, mat=DUSTY)
    house(m, 0, -24, 0, 22, 8, 2, CREAM, BRICK, seed=5, tank=False, door_at=3)
    house(m, -17, -20, .5, 11, 7, 1, ROSE, CREAM, seed=9, tank=False)
    for s in (-1, 1):
        h.box((s * 2.35 - .38, 0, -.38), (s * 2.35 + .38, 3.0, .38), BRICK, mat=BRICKS)
        h.box((s * 2.35 - .48, 3.0, -.48), (s * 2.35 + .48, 3.16, .48), CREAM, mat=CONCRETE)
        h.box((s * 2.35 - .30, 3.16, -.30), (s * 2.35 + .30, 3.34, .30), CREAM * .95, mat=CONCRETE)
        a, b = sorted((s * 2.73, s * 14.0))
        h.box((a, 0, -.14), (b, 1.75, .14), CREAM, mat=PLASTER)
        h.box((a, 1.75, -.20), (b, 1.87, .20), BRICK, mat=CONCRETE)
        h.box((a, 0, -.17), (b, .35, .17), BRICK * .7, mat=CONCRETE)
        for i in range(27):
            q = s * (2.95 + i * .41)
            h.tube((q, 1.87, 0), (q, 2.45, 0), .014, DARK * 1.5, 5, mat=METAL)
            h.tube((q, 2.45, 0), (q, 2.56, 0), (.022, .002), DARK * 1.5, 5, mat=METAL)
        # One wing of the gate: a frame, bars that end in points, a bow on top.
        c = np.array([.045, .085, .10])
        x0, x1 = (s * .03, s * 1.94)
        for x in (x0, x1):
            h.tube((x, .10, 0), (x, 2.30, 0), .032, c, 8, mat=METAL)
        for y in (.14, 1.05, 2.05):
            h.tube((x0, y, 0), (x1, y, 0), .024, c, 7, mat=METAL)
        for i in range(1, 12):
            x = x0 + (x1 - x0) * i / 12
            top = 2.32 + .34 * (1 - i / 12) ** 1.4
            h.tube((x, .14, 0), (x, top, 0), .014, c, 6, mat=METAL)
            h.tube((x, top, 0), (x, top + .13, 0), (.024, .002), OCHRE * .8, 6, mat=METAL)
        for i in range(12):
            t0, t1 = i / 12, (i + 1) / 12
            f = lambda t: (x0 + (x1 - x0) * t, 2.30 + .34 * (1 - t) ** 1.4, 0)
            h.tube(f(t0), f(t1), .020, c, 7, mat=METAL)
        h.quad([(s * 1.0 - .62, 1.12, .03), (s * 1.0 + .62, 1.12, .03), (s * 1.0 + .62, 1.50, .03), (s * 1.0 - .62, 1.50, .03)], c * 1.2, two=True, mat=METAL)
    for i in range(11):                                                          # a chain and a lock
        a = 2 * np.pi * i / 11
        b = 2 * np.pi * (i + 1) / 11
        h.tube((.09 * np.cos(a), 1.08 + .035 * np.sin(a), .05 + .03 * np.sin(a)), (.09 * np.cos(b), 1.08 + .035 * np.sin(b), .05 + .03 * np.sin(b)), .011, TIN, 6, mat=METAL)
    h.box((-.055, .90, .055), (.055, 1.01, .095), OCHRE, mat=METAL)
    for a, b in zip(np.linspace(0, np.pi, 9)[:-1], np.linspace(0, np.pi, 9)[1:]):
        h.tube((.035 * np.cos(a), 1.01 + .05 * np.sin(a), .075), (.035 * np.cos(b), 1.01 + .05 * np.sin(b), .075), .009, TIN, 6, mat=METAL)
    h.tube((5.4, 0, -9), (5.4, 9, -9), .05, WHITE, 8, mat=METAL)
    h.quad([(5.45, 7.7, -9), (7.3, 7.55, -9.2), (7.3, 8.65, -9.2), (5.45, 8.85, -9)], np.array([.06, .45, .44]), two=True, mat=CLOTH)
    tree(m, -7.5, -6.5, .95, 2)
    tree(m, 9.8, -7.0, .85, 5, LEAF2)
    save(m, "school_gate", Light(m))
