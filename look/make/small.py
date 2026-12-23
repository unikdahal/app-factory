"""Faces, the grain of the dust, the app icon parts. python3 look/make/small.py"""
import pathlib
import cairocffi as cairo
import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
S = 256


def faces():
    """calm, happy, sad, wide, shout, effort: eyes, brows and lips, painted on the front of the head."""
    W, H = 384, 512
    sf = cairo.ImageSurface(cairo.FORMAT_ARGB32, W * 6, H)
    c = cairo.Context(sf)
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    r = np.random.default_rng(2)
    X = lambda m: m / .170 * W                       # metres on the face to dots
    Y = lambda m: H / 2 - m / .250 * H
    dark = (.085, .050, .045)

    def lens(x0, x1, y, up, low, slant):
        """The opening between the lids."""
        c.move_to(x0, y + slant)
        c.curve_to(x0 + (x1 - x0) * .25, y - up, x0 + (x1 - x0) * .70, y - up * 1.05, x1, y)
        c.curve_to(x0 + (x1 - x0) * .75, y + low, x0 + (x1 - x0) * .25, y + low, x0, y + slant)
        c.close_path()

    opening = [(12.5, 7.5), (8.0, 4.0), (9.5, 7.5), (17, 10.5), (13.5, 8), (6.0, 4.5)]
    brow = [(0, 0), (-3, 1), (-1, -9), (-11, 1), (-7, 3), (6, 9)]         # up or down, and how the inner end moves
    for i in range(6):
        c.save()
        c.translate(W * i + W / 2, 0)
        for s in (-1, 1):
            c.save()
            c.scale(s, 1)                               # from here on, x grows away from the nose
            x0, x1, y = X(.0195), X(.0440), Y(.0035)
            up, low = opening[i]
            g = cairo.RadialGradient(X(.031), y, 4, X(.031), y, 44)       # shade in the socket
            g.add_color_stop_rgba(0, .20, .08, .05, .38); g.add_color_stop_rgba(1, .20, .08, .05, 0)
            c.set_source(g); c.arc(X(.031), y, 44, 0, 7); c.fill()
            c.save()
            lens(x0, x1, y, up, low, 2.5); c.clip()
            c.set_source_rgb(.86, .82, .78); c.paint()
            ix, iy, ir = X(.0315) + (-2 if i == 2 else 0) * s, y - 1.5, 13.0
            c.arc(ix, iy, ir, 0, 7); c.set_source_rgb(.055, .030, .022); c.fill()
            g = cairo.RadialGradient(ix, iy + 3, 1, ix, iy, ir)
            g.add_color_stop_rgb(0, .36, .19, .09); g.add_color_stop_rgb(.75, .21, .105, .055); g.add_color_stop_rgb(1, .06, .03, .02)
            c.set_source(g); c.arc(ix, iy, ir - 1.2, 0, 7); c.fill()
            c.set_source_rgb(.02, .012, .012); c.arc(ix, iy, 5.6, 0, 7); c.fill()
            g = cairo.LinearGradient(0, y - up - 2, 0, y + 2)                 # the lid throws a shadow
            g.add_color_stop_rgba(0, .05, .02, .03, .75); g.add_color_stop_rgba(1, .05, .02, .03, 0)
            c.set_source(g); c.paint()
            c.arc(ix + 4.5 * s, iy - 5, 2.7, 0, 7); c.set_source_rgba(1, .97, .90, .95); c.fill()
            c.restore()
            c.set_source_rgb(*dark); c.set_line_width(4.4)                     # upper lid with lashes
            c.move_to(x0, y + 2.5); c.curve_to(x0 + (x1 - x0) * .25, y - up, x0 + (x1 - x0) * .70, y - up * 1.05, x1 + 2, y - 1); c.stroke()
            c.set_source_rgba(.20, .08, .06, .55); c.set_line_width(1.8)
            c.move_to(x0, y + 2.5); c.curve_to(x0 + (x1 - x0) * .25, y + low, x0 + (x1 - x0) * .75, y + low, x1, y); c.stroke()
            c.set_source_rgba(.16, .06, .05, .45); c.set_line_width(2.2)         # fold above the eye
            c.move_to(x0 + 2, y - up - 3); c.curve_to(x0 + 16, y - up - 11, x1 - 14, y - up - 11, x1 + 3, y - 7); c.stroke()
            dy, inner = brow[i]
            for k in range(150):                                                     # brows from single hairs
                u = r.random()
                bx = X(.0105) + u * X(.0400)
                arch = -10 * np.sin(min(u / .72, 1.3) * np.pi * .5) + (9 * max(0, u - .72) / .28)
                th = 7.5 * (1 - .75 * u ** 1.6) * (.6 + .4 * min(1, u / .08))
                by = Y(.0265) + dy + arch + inner * (1 - u) + r.uniform(-th, th)
                an = -.95 + .95 * u + r.uniform(-.2, .2)
                c.set_line_width(r.uniform(1.0, 1.9)); c.set_source_rgba(.06, .035, .035, r.uniform(.55, .95))
                c.move_to(bx, by); c.line_to(bx + 9 * np.cos(an), by + 9 * np.sin(an)); c.stroke()
            c.restore()
        # Lips.
        y = Y(-.0658)
        wide = {0: 41, 1: 53, 2: 38, 3: 31, 4: 43, 5: 48}[i]
        lift = {0: -1.5, 1: -11, 2: 8, 3: 0, 4: -2, 5: 2}[i]
        gap = {0: 0, 1: 11, 2: 0, 3: 9, 4: 25, 5: 8}[i]
        lip = lambda a: c.set_source_rgba(.47, .17, .145, a)
        if gap:
            c.move_to(-wide, y + lift); c.curve_to(-wide * .5, y - 4, wide * .5, y - 4, wide, y + lift)
            c.curve_to(wide * .6, y + gap * 1.5, -wide * .6, y + gap * 1.5, -wide, y + lift); c.close_path()
            c.save(); c.clip(); c.set_source_rgb(.10, .025, .03); c.paint()
            if i in (1, 4, 5):
                c.set_source_rgb(.90, .87, .81)
                c.move_to(-wide * .85, y - 9); c.line_to(wide * .85, y - 9); c.line_to(wide * .7, y + (7.5 if i != 5 else 12)); c.line_to(-wide * .7, y + (7.5 if i != 5 else 12)); c.fill()
                c.set_source_rgba(.45, .36, .33, .5); c.set_line_width(1)
                for q in range(-4, 5):
                    c.move_to(q * 9, y - 8); c.line_to(q * 9, y + 11); c.stroke()
            c.restore()
        lip(.62); c.set_line_width(1)
        c.move_to(-wide, y + lift); c.curve_to(-wide * .55, y - 13, -10, y - 16, 0, y - 11.5); c.curve_to(10, y - 16, wide * .55, y - 13, wide, y + lift)
        c.curve_to(wide * .5, y - 3, -wide * .5, y - 3, -wide, y + lift); c.fill()
        yl = y + gap * 1.05
        c.set_source_rgba(.55, .22, .18, .58)
        c.move_to(-wide, y + lift); c.curve_to(-wide * .5, yl + 1, wide * .5, yl + 1, wide, y + lift); c.curve_to(wide * .55, yl + 17, -wide * .55, yl + 17, -wide, y + lift); c.fill()
        if not gap:
            c.set_source_rgba(.17, .05, .05, .85); c.set_line_width(2.6)
            c.move_to(-wide, y + lift); c.curve_to(-wide * .5, y + 1, wide * .5, y + 1, wide, y + lift); c.stroke()
        for s in (-1, 1):                                                            # nostrils
            c.save(); c.translate(s * X(.0078), Y(-.0400)); c.rotate(s * .35); c.scale(7, 3.4); c.arc(0, 0, 1, 0, 7); c.restore()
            c.set_source_rgba(.10, .03, .03, .75); c.fill()
        c.restore()
    a = np.ndarray((H, W * 6, 4), np.uint8, bytes(sf.get_data())).astype(np.float32).copy()
    al = a[..., 3:] / 255
    a[..., :3] = np.where(al > 0, a[..., :3] / np.maximum(al, 1e-3), np.array([20, 20, 60]))
    cv2.imwrite(str(OUT / "faces.png"), a.clip(0, 255).astype(np.uint8))


def grain():
    r = np.random.default_rng(3)
    n = 256
    f = np.fft.fftfreq(n)[:, None] ** 2 + np.fft.fftfreq(n)[None] ** 2
    a = np.zeros((n, n))
    for lo, w in [(.02, .5), (.06, .6), (.16, .7)]:
        q = np.fft.ifft2(np.fft.fft2(r.normal(size=(n, n))) * np.exp(-((np.sqrt(f) - lo) / (lo * .5)) ** 2)).real
        a += w * q / q.std()
    a = (a / a.std() * .19 + .5).clip(0, 1)
    cv2.imwrite(str(OUT / "grain.png"), (a * 255).astype(np.uint8))


faces()
