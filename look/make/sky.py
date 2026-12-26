"""The skies: real photographs of the whole sky (Poly Haven, CC0), turned so that their sun stands where ours stands.
The way around is x, the height is y. PHOTO_SRC=<folder> python3 look/make/sky.py"""
import os
import pathlib

import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
SRC = pathlib.Path(os.environ.get("PHOTO_SRC", "/home/claude/src")) / "polyhaven-hdris-pure-skies"
W, H = 2048, 768
SUN = np.array([-.6576, .5979, .4583])
up = 1 - (np.arange(H) + .5) / H


def film(c):
    c = (c * (2.51 * c + .03)) / (c * (2.43 * c + .59) + .14)
    return np.clip(c, 0, 1) ** (1 / 2.2)


def make(name, out, light, full, turn=None, lift=0.0):
    im = cv2.imread(str(SRC / f"{name}/{name}_2k.hdr"), -1)[..., ::-1].astype(np.float32)
    h, w = im.shape[:2]
    lum = im.mean(-1)
    lum[h // 2:] = 0
    y, x = np.unravel_index(np.argmax(cv2.GaussianBlur(lum, (0, 0), 3)), lum.shape)
    at = (x + .5) / w                                                 # where its sun is, 0..1 around
    ours = np.arctan2(SUN[0], -SUN[2]) / (2 * np.pi) + .5
    u = ((np.arange(W) + .5) / W - ours + at + (turn or 0)) % 1.0
    v = .5 - np.arcsin(np.clip(up + lift, 0, 1)) / np.pi
    mx, my = np.meshgrid(u * w - .5, v * h - .5)
    a = cv2.remap(cv2.copyMakeBorder(im, 0, 0, 2, 2, cv2.BORDER_WRAP), (mx + 2).astype(np.float32), my.astype(np.float32), cv2.INTER_LINEAR)
    a = a / np.median(a[H // 4: H // 2].mean(-1)) * light
    g = a.mean(-1, keepdims=True)
    a = np.maximum(g + (a - g) * full, 0)
    p = film(a)
    cv2.imwrite(str(OUT / f"sky_{out}.webp"), (p[..., ::-1] * 255).round().astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 92])
    print(name, "sun at", round(at, 3), "horizon", p[int(H * .97)].mean(0).round(2), "top", p[20].mean(0).round(2))
    return p


if __name__ == "__main__":
    rows = [make("kloofendal_48d_partly_cloudy_puresky", "day", .42, .92), make("belfast_sunset_puresky", "evening", .40, .95),
            make("kloofendal_overcast_puresky", "rain", .50, .6)]
    cv2.imwrite("/tmp/sky.jpg", cv2.resize(np.vstack(rows)[..., ::-1] * 255, (1300, 1950), interpolation=cv2.INTER_AREA))
