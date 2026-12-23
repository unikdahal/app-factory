"""The afternoon sky as one wide picture: the way around is x, the height is y. python3 look/make/sky.py"""
import pathlib
import cv2
import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "baked"
W, H = 2048, 768
az, up = np.meshgrid((np.arange(W) + .5) / W * 2 * np.pi - np.pi, 1 - (np.arange(H) + .5) / H)
flat = np.sqrt(1 - up ** 2)
D = np.stack([np.sin(az) * flat, up, -np.cos(az) * flat], -1)
SUN = np.array([-.7747, .4067, -.4842])
r = np.random.default_rng(5)


def lump(p, seed):
    """Smooth noise in space, so the sky has no seam."""
    g = np.random.default_rng(seed).random((32, 32, 32)).astype(np.float32)
    i = np.floor(p).astype(int); f = p - i; f = f * f * (3 - 2 * f)
    out = 0
    for x in (0, 1):
        for y in (0, 1):
            for z in (0, 1):
                w = (f[..., 0] if x else 1 - f[..., 0]) * (f[..., 1] if y else 1 - f[..., 1]) * (f[..., 2] if z else 1 - f[..., 2])
                out = out + w * g[(i[..., 0] + x) % 32, (i[..., 1] + y) % 32, (i[..., 2] + z) % 32]
    return out


def fbm(p, seed, n=6):
    return sum(lump(p * 2.03 ** k + 7.1 * k, seed + k) * .5 ** (k + 1) for k in range(n)) / (1 - .5 ** n)


def ramp(x, stops):
    return np.stack([np.interp(x, [s[0] for s in stops], [s[1][i] for s in stops]) for i in range(3)], -1)


base = ramp(up, [(0, (.86, .82, .76)), (.07, (.80, .82, .82)), (.20, (.60, .72, .83)), (.42, (.39, .57, .77)), (.70, (.25, .43, .67)), (1, (.18, .34, .58))])
s = np.clip(D @ SUN, 0, 1)
base += (s ** 6)[..., None] * [.20, .13, .02] + (s ** 60)[..., None] * [.35, .30, .20]
# Clouds lie on a flat layer above, so they get smaller towards the horizon.
q = D / (up[..., None] + .16)
P = np.stack([q[..., 0] * 1.25, q[..., 2] * 1.7, up * 0], -1) + 40
way = fbm(P * .9, 60, 4)[..., None]
d0 = fbm(P + way * 1.1, 1)
toward = np.array([SUN[0], SUN[2], 0]) * .16
d1 = fbm(P + way * 1.1 + toward, 1)
cover = np.clip((d0 - .50) / .17, 0, 1) * np.clip(up / .05, 0, 1)
cover = cover * cover * (3 - 2 * cover)
light = np.clip(.52 + (d0 - d1) * 5.2, 0, 1)
body = ramp(up, [(0, (.74, .70, .68)), (.3, (.60, .62, .68)), (1, (.48, .53, .62))])
lit = ramp(up, [(0, (1.0, .93, .80)), (.3, (1.0, .96, .88)), (1, (.97, .95, .92))])
cloud = body * (1 - light[..., None]) + lit * light[..., None] + (s ** 5)[..., None] * .18
thin = np.clip((fbm(np.stack([q[..., 0] * .6 + q[..., 2] * .3, q[..., 2] * 3.4, up * 0], -1) + 11, 30) - .50) / .3, 0, 1) * .42
img = base * (1 - thin[..., None]) + (base * .55 + np.array([.55, .56, .56]) * .80) * thin[..., None]
a = (cover * .86)[..., None]
img = img * (1 - a) + cloud * a
disc = np.clip((D @ SUN - .99935) / .0002, 0, 1)[..., None]
img = img * (1 - disc) + np.array([1, .97, .86]) * disc
img = np.clip(img + r.normal(0, .003, img.shape), 0, 1)
cv2.imwrite(str(OUT / "sky.png"), (img[..., ::-1] * 255).astype(np.uint8))
cv2.imwrite("/tmp/sky.jpg", cv2.resize((img[..., ::-1] * 255).astype(np.uint8), (1400, 525)))
