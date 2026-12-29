"""What one sees under the lifted shirt after the ball at the river. python3 bruise.py out.jpg"""
import sys
import numpy as np, cv2
W, H = 1080, 2000
rng = np.random.default_rng(4)


def noise(scale, seed, octaves=4):
    out, a, s = np.zeros((H, W), np.float32), 1.0, 0
    for o in range(octaves):
        g = np.random.default_rng(seed * 31 + o).normal(size=(int(H / scale) + 3, int(W / scale) + 3)).astype(np.float32)
        out += a * cv2.resize(g, (W, H), interpolation=cv2.INTER_CUBIC)
        s += a
        a *= .5
        scale = max(scale / 2, 1.2)
    return out / s


y, x = np.mgrid[0:H, 0:W].astype(np.float32)
u, v = (x - W / 2) / W, (y - H / 2) / W
# The body: round from left to right, four ribs that run down to the side, light from the left.
height = -1.05 * (u + .05) ** 2
for k in range(4):
    c = -.52 + .27 * k + .34 * (u + .15) ** 1 * .9
    height += .020 * np.exp(-((v - c) / .070) ** 2) * np.clip(1.2 - abs(u - .05) * 1.8, 0, 1)
height += .006 * noise(260, 1) + .0004 * noise(26, 2) + .00022 * noise(6, 3, 3)
gy, gx = np.gradient(height * W)
n = np.dstack([-gx, -gy, np.ones_like(gx)])
n /= np.linalg.norm(n, axis=2, keepdims=True)
light = np.array([-.55, -.45, .70]); light /= np.linalg.norm(light)
d = np.clip((n * light).sum(2) * .80 + .20, 0, 1)
warm, cool = np.array([1.0, .76, .50]), np.array([.07, .085, .12])
skin = np.array([.40, .215, .125]) * (1 + .05 * noise(150, 5)[..., None] * [1, .9, .8] + .035 * noise(9, 6, 3)[..., None])
# The bruise: dark in the middle, blue and red round it, green, and yellow where it is oldest.
r = np.hypot((u - .045) / .245, (v + .03) / .215) * (1 + .16 * noise(170, 7) + .05 * noise(40, 8))
def ring(a, b, soft):
    return np.clip(1 - np.maximum(np.maximum(a - r, r - b), 0) / soft, 0, 1) ** 1.5
veil = np.exp(-(r / 1.05) ** 4)
col = skin.copy()
for a, b, s, c, k in ((0, .95, .28, (.33, .26, .07), .62), (0, .80, .24, (.13, .17, .10), .70), (.0, .62, .22, (.075, .060, .135), .84), (.12, .42, .16, (.150, .040, .075), .60), (0, .10, .16, (.20, .10, .10), .45)):
    m = (ring(a, b, s) * k * (1 + .22 * noise(60, int(a * 90 + b * 50)) ))[..., None].clip(0, 1)
    col = col * (1 - m) + np.array(c) * (skin / skin.mean((0, 1))) * m
# The seam of the ball has left its stitches.
for i in range(13):
    a = -.75 + i * .125
    px, py = .045 + .085 * np.sin(a) * 1.4, -.03 + .115 * a
    m = np.exp(-(((u - px) * np.cos(.5) + (v - py) * np.sin(.5)) / .012) ** 2 - ((-(u - px) * np.sin(.5) + (v - py) * np.cos(.5)) / .0028) ** 2)
    col *= (1 - .38 * m)[..., None]
img = col * (d[..., None] * warm * 1.75 + cool)
spec = np.clip((n * (light + [0, 0, 1]) / np.linalg.norm(light + [0, 0, 1])).sum(2), 0, 1) ** 38
img += spec[..., None] * .055 * warm
# The shirt he holds up: white cloth in folds, and its shade on the skin.
edge = -.60 + .05 * np.sin(u * 5.2 + .6) + .022 * np.sin(u * 17) + .010 * noise(120, 11)
shade = np.exp(-np.clip(v - edge, 0, 9) / .045)
img *= (1 - .55 * shade)[..., None]
fold = .030 * np.sin(u * 23 + 5 * v + 2.4 * noise(300, 12)) + .016 * np.sin(u * 51 - 7 * v + 3 * noise(200, 13)) - .10 * (u + .1) ** 2
fold += .035 * np.exp(-((v - edge + .035) / .020) ** 2)
fy, fx = np.gradient(fold * W)
nn = np.dstack([-fx, -fy, np.ones_like(fx)]); nn /= np.linalg.norm(nn, axis=2, keepdims=True)
thread = 1 + .035 * np.sin(x * 1.9) * np.sin(y * 1.9) + .03 * noise(5, 15, 2)
cl = np.array([.80, .78, .73]) * (np.clip((nn * light).sum(2), 0, 1)[..., None] * warm * 1.35 + cool * 1.6) * thread[..., None]
hem = np.exp(-((v - edge + .060) / .0022) ** 2) * (np.sin(x * .55) > -.2)
cl *= (1 - .35 * hem)[..., None]
m = np.clip((edge - v) * W / 2.5, 0, 1)[..., None]
img = img * (1 - m) + cl * m
img *= (1 - .42 * np.clip(np.hypot(u * 1.25, v * .62) - .30, 0, 1) ** 1.2)[..., None]
img = np.clip(img * .80, 0, None)
img = (img * (2.51 * img + .03)) / (img * (2.43 * img + .59) + .14)
img = np.clip(img, 0, 1) ** (1 / 2.2) * 255 + rng.normal(0, 1.6, (H, W, 1))
cv2.imwrite(sys.argv[1], np.clip(img, 0, 255)[..., ::-1].astype(np.uint8), [cv2.IMWRITE_JPEG_QUALITY, 90])
