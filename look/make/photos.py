"""Real surfaces from photographs: earth, walls, brick, wood, tin. PHOTO_SRC=<folder> python3 look/make/photos.py
All sources are CC0 1.0: Poly Haven (polyhaven.com) and ambientCG (ambientcg.com). Which files: look/make/PHOTOS.md.
photos.webp:  16 pictures, 4 x 4. Colour, and in alpha how much of the paint of the house goes on it.
relief.webp:  red and green the slope of the surface, blue how high it stands."""
import os
import pathlib

import cv2
import numpy as np

SRC = pathlib.Path(os.environ.get("PHOTO_SRC", "/home/claude/src"))
OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
N = 1024
ph = lambda pack, name: [SRC / f"polyhaven-textures-{pack}/{name}/1k/{name}_{k}_1k.jpg" for k in ("diff", "nor_gl", "disp")]
ac = lambda pack, name: [SRC / f"{pack}/{name}/1K-JPG/{name}_1K-JPG_{k}.jpg" for k in ("Color", "NormalGL", "Displacement")]


def linear(c):
    return np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)


def screen(c):
    c = np.clip(c, 0, 1)
    return np.where(c <= .0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - .055)


def load(files):
    d, n, h = [cv2.imread(str(f)) for f in files]
    d, n, h = [cv2.resize(a, (N, N), interpolation=cv2.INTER_AREA) for a in (d, n, h)]
    return linear(d[..., ::-1] / 255.), n[..., ::-1] / 255., h[..., 0] / 255.


step = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))


def even(c, big=150):
    """Takes out what is lighter or darker over a wide area, so that a repeated picture does not show its tiles."""
    p = 2 * big
    q = cv2.GaussianBlur(cv2.copyMakeBorder(c.astype(np.float32), p, p, p, p, cv2.BORDER_WRAP), (0, 0), big / 2)[p:-p, p:-p]
    return c * (.35 + .65 * c.mean((0, 1)) / np.maximum(q, 1e-3))


def paint(c, mask, keep=.55):
    """The painted part becomes a neutral light that takes any colour; its dirt and wear stay."""
    m = (c * mask[..., None]).sum((0, 1)) / mask.sum()
    k = c / m
    grey = k.mean(-1, keepdims=True)
    k = grey + (k - grey) * keep
    return c * (1 - mask[..., None]) + .40 * k * mask[..., None]


full = np.ones((N, N))
made = {}


def put(i, c, n, h, a, slope=1.0):
    r = np.stack([.5 + (n[..., 0] - n[..., 0].mean()) * slope, .5 + (n[..., 1] - n[..., 1].mean()) * slope, h], -1)
    made[i] = (np.concatenate([screen(c), np.clip(a, 0, 1)[..., None]], -1), np.clip(r, 0, 1))


c, n, h = load(ac("ambientcg-materials-painted-plaster", "PaintedPlaster015"))                    # a painted wall with a few chips
lum, sat = c.mean(-1), (c.max(-1) - c.min(-1)) / (c.max(-1) + 1e-4)
m = step(.13, .22, lum) * (1 - step(.16, .28, sat)); q = paint(c, m)
bad = cv2.dilate((m < .9).astype(np.uint8), np.ones((9, 9), np.uint8))                               # the chips repeat like shot holes: here they are painted over, picture 5 has the real damage
im8 = (screen(q) * 255).astype(np.uint8); fill = linear(cv2.inpaint(im8, bad, 7, cv2.INPAINT_TELEA) / 255.); soft = cv2.GaussianBlur(bad.astype(np.float32), (0, 0), 2)[..., None]
q = q * (1 - soft) + fill * (.93 + .07 * h[..., None]) * soft; put(0, q, .5 + (n - .5) * (1 - .8 * soft), h, full)
c, n, h = load(ph("brick-and-block", "brick_wall_006")); put(1, even(c) * [.86, .90, .95], n, h, full * 0)
c, n, h = load(ph("wood-3", "weathered_planks")); put(2, paint(c, full, .5), n, h, full)
c, n, h = load(ph("metal", "worn_corrugated_iron"))
r_, g_, b_ = np.moveaxis(c, -1, 0); rust = step(1.12, 1.7, r_ / (b_ + 1e-3))
put(3, paint(c, 1 - rust, .6), n, h, 1 - rust, .9)
c, n, h = load(ph("textiles-and-leather-2", "rough_linen")); put(4, paint(c, full, 0), n, h, full)
c, n, h = load(ac("ambientcg-materials-painted-plaster", "PaintedPlaster013"))                    # the plaster has come off, brick shows
r_, g_, b_ = np.moveaxis(c, -1, 0); m = step(3.2, 5.5, r_ / (b_ + 2e-3)) * step(.12, .22, r_); put(5, paint(c, m, .25), n, h, m)
c, n, h = load(ph("ground-and-terrain-5", "withered_grass")); put(6, even(c), n, h, full * 0)
c, n, h = load(ph("concrete-2", "grey_plaster_02")); put(7, paint(c, full, .8), n, h, full)
c, n, h = load(ph("ground-and-terrain", "coast_sand_01")); put(8, even(c), n, h, full * 0)
c, n, h = load(ph("ground-and-terrain", "dense_sand")); put(9, even(c), n, h, full * 0)
c, n, h = load(ph("concrete-4", "worn_mossy_plasterwall")); put(10, paint(c, full, .9), n, h, full)
c, n, h = load(ph("wood", "bark_willow_02")); put(11, c, n, h, full * 0)
c, n, h = load(ph("ground-and-terrain-2", "grass_path_2")); put(12, even(c, 90), n, h, full * 0)
o = [cv2.resize(cv2.imread(str(SRC / f"{p}/Leaking00{i}/1K-JPG/Leaking00{i}_1K-JPG_Opacity.jpg"), 0), (N, N)) / 255. for i, p in ((1, "ambientcg-decals"), (3, "ambientcg-decals"), (4, "ambientcg-decals"))]
put(13, np.stack(o, -1) ** 2.2, np.full((N, N, 3), .5), full * .5, full)
c, n, h = load(ph("metal", "green_metal_rust")); g_ = c.mean(-1); m = 1 - step(1.0, 1.6, c[..., 0] / (c[..., 1] + 1e-3)); put(14, paint(c, m, .5), n, h, m)      # painted iron with scratches
c, n, h = load(ph("wood-3", "red_oak_veneer")); put(15, paint(np.rot90(c), full, .7), np.rot90(np.stack([n[..., 1], 1 - n[..., 0], n[..., 2]], -1)), np.rot90(h), full)

if __name__ == "__main__":
    grid = lambda k: np.vstack([np.hstack([made[j * 4 + i][k] for i in range(4)]) for j in range(4)])
    p, r = [(grid(k) * 255).round().astype(np.uint8) for k in (0, 1)]
    p[..., 3] = np.maximum(p[..., 3], 1)
    cv2.imwrite(str(OUT / "photos.webp"), p[..., [2, 1, 0, 3]], [cv2.IMWRITE_WEBP_QUALITY, 88])
    cv2.imwrite(str(OUT / "relief.webp"), r[..., ::-1], [cv2.IMWRITE_WEBP_QUALITY, 86])
    show = np.where(p[..., 3:] > 0, p[..., :3], 0)
    cv2.imwrite("/tmp/ph.jpg", cv2.resize(np.hstack([show[..., ::-1], np.repeat(p[..., 3:], 3, -1)]), (2000, 1000), interpolation=cv2.INTER_AREA))
