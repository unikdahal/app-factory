"""One picture with a bunch of leaves for the trees. python3 look/make/leaves.py
Red: how light a leaf is. Green: how far a place is inside or outside of the bunch, so that its edge stays sharp from near and far.
Blue: to which side a leaf leans. Output: look/baked/leaves.png"""
import math, pathlib
import cairocffi as cairo
import cv2
import numpy as np

N = 1024
r = np.random.default_rng(7)
sheets = []
for _ in range(3):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, N, N); sheets.append((s, cairo.Context(s)))
light, solid, lean = [c for _, c in sheets]


def leaf(x, y, a, ln, w, lum, side):
    for c, tone in ((light, None), (solid, 1.0), (lean, side)):
        c.save(); c.translate(x, y); c.rotate(a)
        c.move_to(0, 0); c.curve_to(ln * .22, -w, ln * .66, -w * .85, ln, 0); c.curve_to(ln * .66, w * .85, ln * .22, w, 0, 0)
        if tone is None:                                    # dark at the stalk, a light rib in the middle, one half lighter
            g = cairo.LinearGradient(0, 0, ln, 0); g.add_color_stop_rgb(0, *[lum * .55] * 3); g.add_color_stop_rgb(.45, *[lum] * 3); g.add_color_stop_rgb(1, *[min(1, lum * 1.12)] * 3)
            c.set_source(g); c.fill_preserve(); c.clip(); c.rectangle(0, 0, ln, w); c.set_source_rgba(0, 0, 0, .16); c.fill()
            c.move_to(ln * .04, 0); c.line_to(ln * .94, 0); c.set_line_width(w * .10); c.set_source_rgba(1, 1, 1, .30); c.stroke()
        else:
            c.set_source_rgb(tone, tone, tone); c.fill()
        c.restore()


# Twigs from the middle to all sides; each carries leaves left and right. The lower ones are drawn first and darker.
for ring, (reach, count, lum) in enumerate([(.49, 21, .42), (.42, 17, .60), (.31, 13, .80), (.17, 8, .98)]):
    for i in range(count):
        a = 2 * math.pi * (i + r.uniform(-.35, .35)) / count + ring * .7; far = N * reach * r.uniform(.72, 1.0); n = int(far / 44) + 2
        for k in range(n):
            t = (k + 1) / n; x, y = N / 2 + math.cos(a) * far * t * .82, N / 2 + math.sin(a) * far * t * .82
            for sg in (-1, 1) if k < n - 1 else (0,):
                leaf(x, y, a + sg * r.uniform(.55, 1.05) + r.normal(0, .12), r.uniform(84, 120), r.uniform(21, 29), lum * r.uniform(.80, 1.08), r.uniform(.15, .85))

read = lambda s: np.frombuffer(s.get_data(), np.uint8).reshape(N, N, 4)[..., 0].copy()
L, S, B = [read(s) for s, _ in sheets]
inside = cv2.distanceTransform((S > 127).astype(np.uint8), cv2.DIST_L2, 5); outside = cv2.distanceTransform((S <= 127).astype(np.uint8), cv2.DIST_L2, 5)
sdf = np.clip(.5 + (inside - outside) / 48, 0, 1)
near = cv2.distanceTransformWithLabels((S <= 127).astype(np.uint8), cv2.DIST_L2, 5, labelType=cv2.DIST_LABEL_PIXEL)[1]      # colour goes on outside the leaves
ys, xs = np.nonzero(S > 127); lut = np.zeros((near.max() + 1, 2), int); lut[near[ys, xs]] = np.stack([ys, xs], 1); at = lut[near]
L, B = L[at[..., 0], at[..., 1]], B[at[..., 0], at[..., 1]]
im = np.stack([L.astype(np.float32), sdf * 255, B.astype(np.float32)], -1); im = cv2.resize(im, (512, 512), interpolation=cv2.INTER_AREA)
cv2.imwrite(str(pathlib.Path(__file__).resolve().parent.parent / "baked" / "leaves.png"), im[..., ::-1].round().astype(np.uint8))
print("leaves", round(float((S > 127).mean()), 2), "covered")
