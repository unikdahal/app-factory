"""Faces, the grain of the dust, the app icon parts. python3 look/make/small.py"""
import pathlib
import cairocffi as cairo
import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
S = 256


def faces():
    """calm, happy, sad, wide, shout, effort. Eyes, brows and mouth only."""
    sf = cairo.ImageSurface(cairo.FORMAT_ARGB32, S * 6, S)
    c = cairo.Context(sf)
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    ink = (.16, .10, .15)
    eye = [(1, 1, 0), (.75, 1, 0), (.8, 1, 0), (1.35, 1.2, 0), (1.0, 1, 0), (.42, 1, 0)]
    brow = [(0, 0), (-8, -4), (-2, 14), (-16, 0), (-9, -10), (8, -16)]
    for i in range(6):
        c.save()
        c.translate(S * i + S / 2, 0)
        for s in (-1, 1):
            x, y = s * 43, 128
            h = 19 * eye[i][0]
            if i == 1:                                        # happy eyes are two bows
                c.set_source_rgb(*ink); c.set_line_width(9)
                c.arc(x, y + 7, 14, np.pi * 1.12, np.pi * 1.88); c.stroke()
            else:
                c.save(); c.translate(x, y); c.scale(17, h); c.arc(0, 0, 1, 0, 7); c.restore()
                c.set_source_rgb(.98, .96, .92); c.fill()
                c.save(); c.translate(x - 1 * s, y + (3 if i == 2 else 0)); c.scale(10.5, min(h * .82, 14)); c.arc(0, 0, 1, 0, 7); c.restore()
                c.set_source_rgb(*ink); c.fill()
                c.arc(x + 3, y - 4 * eye[i][0], 3.1, 0, 7); c.set_source_rgb(1, 1, 1); c.fill()
                c.set_source_rgb(*ink); c.set_line_width(6)       # upper lid
                c.save(); c.translate(x, y); c.scale(17, h); c.arc(0, 0, 1, np.pi * 1.08, np.pi * 1.92); c.restore(); c.stroke()
            dy, tilt = brow[i]
            c.set_line_width(10); c.set_source_rgb(*ink)
            c.move_to(x - s * 17, 97 + dy - tilt * .5 * 1); c.line_to(x + s * 17, 97 + dy + tilt * .5); c.stroke()
        c.set_source_rgb(.45, .16, .17); c.set_line_width(7)
        if i == 0:
            c.arc(0, 176, 22, np.pi * .25, np.pi * .75); c.stroke()
        elif i == 1:
            c.arc(0, 180, 27, 0, np.pi); c.close_path(); c.set_source_rgb(.40, .10, .14); c.fill()
            c.rectangle(-22, 180, 44, 7); c.set_source_rgb(1, .97, .92); c.fill()
        elif i == 2:
            c.arc(0, 212, 20, np.pi * 1.22, np.pi * 1.78); c.stroke()
        elif i == 3:
            c.save(); c.translate(0, 196); c.scale(11, 14); c.arc(0, 0, 1, 0, 7); c.restore(); c.set_source_rgb(.40, .10, .14); c.fill()
        elif i == 4:
            c.save(); c.translate(0, 194); c.scale(26, 25); c.arc(0, 0, 1, 0, 7); c.restore(); c.set_source_rgb(.40, .10, .14); c.fill()
            c.rectangle(-17, 173, 34, 7); c.set_source_rgb(1, .97, .92); c.fill()
        else:
            c.set_source_rgb(1, .97, .92); c.rectangle(-20, 186, 40, 14); c.fill()
            c.set_source_rgb(.40, .10, .14); c.set_line_width(5); c.rectangle(-20, 186, 40, 14); c.stroke()
            c.set_line_width(3); c.move_to(-20, 193); c.line_to(20, 193); c.stroke()
        c.restore()
    a = np.ndarray((S, S * 6, 4), np.uint8, bytes(sf.get_data())).astype(np.float32).copy()
    al = a[..., 3:] / 255
    a[..., :3] = np.where(al > 0, a[..., :3] / np.maximum(al, 1e-3), np.array([38, 25, 41]))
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
grain()
