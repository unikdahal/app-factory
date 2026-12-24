"""The title picture, the empty ground, and the dream before the last ball. A big ground at night as a fast lens sees it: only he is sharp,
sixty thousand people are light. python3 tools/poster.py stadium.png stand.png bat.png
(stadium: look/make/stadium.py, the others: tools/pic.sh what=poster line=stand|bat)"""
import cv2, numpy as np, sys, pathlib
OUT = pathlib.Path(__file__).resolve().parents[1] / 'look/story'
W, H = 900, 1950; rng = np.random.default_rng(3)
yy, xx = np.mgrid[0:H, 0:W].astype(np.float32); hor = 1303
lin = lambda a: np.power(np.clip(a, 0, 1), 2.2)
def disc(r):
    n = int(r * 2 + 3); g = np.mgrid[0:n, 0:n].astype(np.float32) - n / 2 + .5; d = np.hypot(*g); k = np.clip(r + .5 - d, 0, 1) * (1 + .35 * np.clip((d - r * .72) / (r * .28), 0, 1)); return k / k.sum()
s = lin(cv2.imread(sys.argv[1]).astype(np.float32) / 255); L = s.mean(2)
# the picture taken apart: sky, stands, grass
sky = np.array([.060, .018, .006], np.float32) * (.35 + 1.5 * (yy[..., None] / 800) ** 2) + np.array([.17, .085, .030]) * np.exp(-((yy[..., None] - 830) / 170) ** 2)
edge = np.array([np.nonzero(L[600:1000, x] > .10)[0][:1].sum() + 600 for x in range(W)], np.float32); edge = cv2.GaussianBlur(edge[None], (0, 0), 6)[0]
above = np.clip((edge[None] - yy) / 2 + .5, 0, 1)[..., None]
st = s.copy(); m = st.mean(2, keepdims=True); st = np.clip(m + (st - m) * 1.7, 0, 1) * np.array([1.05, .95, .95])
roof = np.clip((985 - yy) / 40, 0, 1)[..., None]; st = st * (1 - .72 * roof)                    # under the roof it is dark
people = (yy > 985) & (yy < 1290); hot = np.clip((L - .42) / .3, 0, 1) * people; st += (hot[..., None] * np.array([2.2, 2.6, 3.0]) * 2.4)
for i in range(260):                                                                               # phones in the dark
    x, y = int(rng.uniform(0, W)), int(rng.choice([rng.uniform(1000, 1105), rng.uniform(1160, 1280)])); c = [(2.6, 3, 3.4), (1.2, 2.4, 3.6), (3.4, 3.0, 1.8)][rng.integers(0, 3)]; st[y, x] += np.array(c) * rng.uniform(4, 26)
far = st * (1 - above) + sky * above
# lamps along the whole edge of the roof
lamp = np.zeros((H, W, 3), np.float32)
for i in range(31):
    if i % 5 == 4: continue
    x = (i + .5) / 31 * W; y = edge[int(x)] + 14
    for q in (0, 1): cv2.circle(lamp, (int(x * 16), int((y + q * 9) * 16)), int(3.0 * 16), (52, 57, 60), -1, cv2.LINE_AA, 4)
grass = s.copy(); g = grass.mean(2); g = (g / np.percentile(g[hor:], 90)) ** 1.5; d = np.clip((yy - hor) / (H - hor), 0, 1)
turf = (cv2.GaussianBlur(rng.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 1.1) * 2.2 * d + cv2.GaussianBlur(rng.normal(0, 1, (H, W)).astype(np.float32), (0, 0), 3.0) * 3.5 * d)
grass = g[..., None] * np.array([.030, .105, .030]) * (1.0 + .16 * turf[..., None]) * (1.45 - 1.12 * d[..., None]) * (1 + .9 * np.exp(-((xx - W / 2) / 300) ** 2))[..., None]
ground = (yy > hor)[..., None]; pic = np.where(ground, grass, far)
def lens(a, r): return cv2.filter2D(a.astype(np.float32), -1, disc(r).astype(np.float32), borderType=cv2.BORDER_REFLECT)
def world(r, sharp=0.0):
    b = lens(pic, r); near = lens(pic, max(.6, r * .25)); k = np.clip((yy - hor - 60) / 420, 0, 1)[..., None]; a = b * (1 - k) + near * k
    a = np.clip(a, 0, 40) + lens(lamp, r * 1.25) * 1.0
    halo = sum(cv2.GaussianBlur(lamp, (0, 0), q) * w for q, w in ((14, .60), (42, .50), (140, .60))); a = a + halo * np.array([1.0, .93, .80]) * .34
    streak = cv2.blur(cv2.GaussianBlur(lamp, (0, 0), 1.5), (301, 1)); a += streak * np.array([1.4, 1.0, .5]) * .35                        # a fine blue line, as wide lenses draw it
    ray = np.zeros((H // 2, W // 2), np.float32)
    for i in range(0, 31, 2):
        x = (i + .5) / 31 * W; y = edge[int(x)] + 14; dx = (W / 2 - x) * .55 + rng.normal(0, 30); q = np.array([[x, y], [x + dx - 85, y + 1150], [x + dx + 85, y + 1150]]) / 2; t = np.zeros_like(ray); cv2.fillPoly(t, [q.astype(np.int32)], float(rng.uniform(.4, 1.0)), cv2.LINE_AA); ray += t
    ray = cv2.resize(cv2.GaussianBlur(ray, (0, 0), 12), (W, H)) * np.exp(-np.clip(yy - 820, 0, None) / 520) * (yy > 780); a += ray[..., None] * np.array([.80, .62, .44]) * .016
    a += (np.exp(-((yy - hor) / 60) ** 2) * .055)[..., None] * np.array([1.0, .95, .75])
    return a
def sparks(n, y0, y1, big, seed, near=None):
    """Gold paper in the air, some of it close to the lens."""
    r = np.random.default_rng(seed); a = np.zeros((H, W, 3), np.float32)
    for i in range(n):
        t = np.zeros((H // 2, W // 2), np.float32) if False else None; x, y = r.uniform(0, W), r.uniform(y0, y1); q = r.uniform(.25, 1) ** 2 * big; c = np.array([(.10, .55, 1.0), (.30, .75, 1.0), (.75, .70, .10), (.9, .95, 1.0)][r.integers(0, 4)]); an = r.uniform(0, 180); box = cv2.boxPoints(((x, y), (q * 2.6, q * r.uniform(.7, 1.6)), an)); b = int(q * 4 + 12); x0, y0_ = int(x - b), int(y - b); w = np.zeros((2 * b, 2 * b), np.float32); cv2.fillPoly(w, [((box - [x0, y0_]) * 16).astype(np.int32)], 1.0, cv2.LINE_AA, 4); w = cv2.GaussianBlur(w, (0, 0), .4 + q * r.uniform(.04, .45))
        X0, X1, Y0, Y1 = max(0, x0), min(W, x0 + 2 * b), max(0, y0_), min(H, y0_ + 2 * b)
        if X1 > X0 and Y1 > Y0: a[Y0:Y1, X0:X1] += w[Y0 - y0_:Y1 - y0_, X0 - x0:X1 - x0, None] * c * r.uniform(.25, 1.1)
    return a
def finish(a, vig=.42):
    a = np.clip(a, 0, None) * 1.18; a = (a * (2.51 * a + .03)) / (a * (2.43 * a + .59) + .14); a = np.power(np.clip(a, 0, 1), 1 / 2.2); l = a.mean(2, keepdims=True); a = l + (a - l) * 1.16
    a = a * (1 - vig * np.clip(((xx - W / 2) / 640) ** 2 + ((yy - H * .56) / 1200) ** 2, 0, 1))[..., None]; return (np.clip(a + rng.normal(0, .007, (H, W, 1)), 0, 1) * 255).astype(np.uint8)
def cut(path):
    h = cv2.imread(path).astype(np.float32) / 255; al = 1 - np.clip((np.minimum(h[..., 0], h[..., 2]) - h[..., 1] - .22) / .35, 0, 1); al = cv2.GaussianBlur(cv2.erode(al, np.ones((3, 3))), (0, 0), .8); ys, xs = np.nonzero(al > .5); return lin(h[ys.min():ys.max() + 1, xs.min():xs.max() + 1]), al[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
def put(a, path, size, cx, foot, light=1.0):
    """Him, sharp, with the light of the roof behind him: bright edges, quiet front, two long shadows toward us."""
    h, al = cut(path); k = size / h.shape[0]; h = cv2.resize(h, None, fx=k, fy=k, interpolation=cv2.INTER_AREA); al = cv2.resize(al, None, fx=k, fy=k, interpolation=cv2.INTER_AREA); hh, hw = al.shape; x0, y0 = int(cx - hw / 2), foot - hh
    m = h.mean(2, keepdims=True); h = (m + (h - m) * .95) * np.array([1.22, .86, .60]) * .80 * light
    pad = cv2.copyMakeBorder(al, 60, 60, 60, 60, cv2.BORDER_CONSTANT); thin = np.clip(pad - cv2.GaussianBlur(cv2.erode(pad, np.ones((3, 3))), (0, 0), 3.2), 0, 1); wide = np.clip(pad - cv2.GaussianBlur(pad, (0, 0), 15), 0, 1); f = lambda q: q[60:-60, 60:-60]
    ny = cv2.Sobel(cv2.GaussianBlur(pad, (0, 0), 6), cv2.CV_32F, 0, 1); up = np.clip(f(ny) * 14 + .55, .25, 1.4); fall = np.linspace(1.15, .5, hh)[:, None]
    h = h + ((f(thin) ** 1.25 * 1.5 + f(wide) * .20) * up * fall)[..., None] * np.array([1.0, .93, .82]) * .95
    sh = np.zeros((H, W), np.float32)
    for dx in (-.55, .10, .62): a2 = cv2.resize(al[::-1], (hw, int(hh * .34))); sh += cv2.warpAffine(a2, np.float32([[1, dx, x0], [0, 1, foot - 14]]), (W, H)) * .40
    a = a * (1 - np.clip(cv2.GaussianBlur(sh, (0, 0), 6), 0, .75))[..., None]; a = a * (1 - .7 * np.exp(-(((xx - cx) / (hw * .36)) ** 2 + ((yy - foot + 8) / 20) ** 2)))[..., None]
    A = np.zeros((H, W), np.float32); P = np.zeros((H, W, 3), np.float32); X0, X1, Y1 = max(0, x0), min(W, x0 + hw), min(H, y0 + hh); A[y0:Y1, X0:X1] = al[:Y1 - y0, X0 - x0:X1 - x0]; P[y0:Y1, X0:X1] = h[:Y1 - y0, X0 - x0:X1 - x0]
    glow = cv2.GaussianBlur(A, (0, 0), 40) * (1 - A); a = a + glow[..., None] * np.array([.10, .08, .05]); return a * (1 - A[..., None]) + P * A[..., None]
save = lambda n, a, q=90: cv2.imwrite(str(OUT / n), cv2.resize(a, (720, 1560), interpolation=cv2.INTER_AREA), [cv2.IMWRITE_JPEG_QUALITY, q])
save('dream.jpg', finish(world(3.0)))
save('dream_bat.jpg', finish(put(world(6.5), sys.argv[3], 900, W * .47, 1700) + sparks(26, 200, 1500, 7, 5) * .5))
title = finish(put(world(8.5) + sparks(60, 620, 1500, 5, 8) * .6, sys.argv[2], 1150, W * .5, 1888) + sparks(40, 640, 1950, 13, 9) * .95)
from PIL import Image, ImageDraw, ImageFont, ImageFilter
F = str(OUT.parent / 'font/khand-latin-700.ttf'); im = Image.fromarray(title[..., ::-1]).convert('RGBA')
def word(t, y, px, cols, wide=0, glow=None, slant=0.0, out=0):
    f = ImageFont.truetype(F, px * 2); d = ImageDraw.Draw(Image.new('L', (4, 4))); w = sum(d.textlength(c, font=f) + wide * 2 for c in t) - wide * 2; a = Image.new('L', (W * 2, px * 4), 0); d = ImageDraw.Draw(a); x = (W * 2 - w) / 2
    for c in t: d.text((x, px * .3), c, font=f, fill=255); x += d.textlength(c, font=f) + wide * 2
    a = np.array(a, np.float32) / 255
    if slant: q = a.shape[0] * .55; a = cv2.warpAffine(a, np.float32([[1, -slant, slant * q], [0, 1, 0]]), a.shape[::-1])
    ys = np.nonzero(a.max(1) > .5)[0]; t_ = np.clip((np.arange(a.shape[0]) - ys[0]) / (ys[-1] - ys[0]), 0, 1)[:, None, None]; c = np.array(cols[0]) * (1 - t_) + np.array(cols[1]) * t_
    if len(cols) > 2: c = np.where(t_ < .52, np.array(cols[0]) * (1 - t_ / .52) + np.array(cols[1]) * t_ / .52, np.array(cols[2]) * (1 - (t_ - .52) / .48) + np.array(cols[3]) * (t_ - .52) / .48)
    c = np.broadcast_to(c, (*a.shape, 3)).copy(); up = np.clip(a - np.roll(a, 4, 0), 0, 1); low = np.clip(a - np.roll(a, -5, 0), 0, 1); c = c + up[..., None] * 90 - low[..., None] * 70; c = np.clip(c, 0, 255)
    def lay(mask, col): r = np.zeros((*mask.shape, 4), np.uint8); r[..., :3] = col; r[..., 3] = np.clip(mask, 0, 1) * 255; return Image.fromarray(cv2.resize(r, (W, px * 2), interpolation=cv2.INTER_AREA))
    at = (0, y - int(px * .15))
    if glow: im.alpha_composite(lay(np.clip(cv2.GaussianBlur(a, (0, 0), 46) * .95, 0, 1), glow), at)
    im.alpha_composite(lay(cv2.GaussianBlur(cv2.dilate(a, np.ones((9, 9))), (0, 0), 9) * .85, (2, 6, 18)), (0, at[1] + 6))
    if out: im.alpha_composite(lay(cv2.GaussianBlur(cv2.dilate(a, cv2.getStructuringElement(2, (out, out))), (0, 0), 1), (6, 16, 40)), at)
    im.alpha_composite(lay(a, c.astype(np.uint8)), at)
word('MY CRICKET', 122, 112, [(255, 255, 255), (188, 206, 238)], 9, None, .10, 13)
word('CAREER', 188, 262, [(255, 244, 190), (255, 204, 74), (246, 158, 22), (255, 214, 96)], 7, (255, 140, 20), .10, 17)
word('FROM THE STREET TO THE WORLD FINAL', 506, 41, [(236, 242, 255), (206, 220, 248)], 4)
im = im.convert('RGB'); im.save(OUT / 'title.jpg', quality=91); im.resize((720, 1560), Image.LANCZOS).save(OUT / 'boot.png', compress_level=9)
