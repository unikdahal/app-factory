"""The title picture and the dream: the great ground at night, with and without you.
python3 tools/poster.py stadium.png hero.png   (stadium: look/make/stadium.py, hero: tools/pic.sh what=poster)"""
import cv2, numpy as np, sys, pathlib
OUT = pathlib.Path(__file__).resolve().parents[1] / 'look/story'
W, H = 900, 1950; rng = np.random.default_rng(3)
s = cv2.imread(sys.argv[1]).astype(np.float32) / 255
yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
hor = 1300                                                              # where the grass begins
# grass: deep and green, brightest where the lights meet
g = s[hor:].copy(); l = g.mean(2, keepdims=True); d = (yy[hor:] - hor)[..., None] / (H - hor)
tint = np.array([.150, .345, .155], np.float32); g = (l * 1.35) ** 2.0 * tint * 2.25 * (1.25 - .85 * d)
g *= (1 + .55 * np.exp(-((xx[hor:, :, None] - W / 2) / 330) ** 2)); s[hor:] = g
s[1322:1362, 372:528] = s[1322:1362, 372:528] * .55 + np.array([.36, .52, .66]) * .45
# stands: more depth and colour
st = s[840:hor]; m = st.mean(2, keepdims=True); s[840:hor] = np.clip(m + (st - m) * 1.5, 0, 1) ** 1.25 * 1.25
# sky: night with a glow from the ground
sky = np.array([.115, .040, .012], np.float32) * (.55 + 1.0 * (yy[..., None] / 880) ** 2) + np.array([.34, .20, .08]) * np.exp(-((yy[..., None] - 900) / 210) ** 2) * .75
top = np.clip((870 - 22 * np.cos((xx - W / 2) / W * 3.1) * 1.0 - yy + 24) / 6, 0, 1)[..., None]
dark = (s[:900].mean(2) < .115)
mask = np.zeros((H, W), np.float32); mask[:900] = dark; mask[:845] = 1
mask = cv2.GaussianBlur(mask, (0, 0), 1.2)[..., None] * (yy[..., None] < 895); s = s * (1 - mask) + sky * mask
for i in range(130):
    y, x = int(rng.uniform(0, 640)), int(rng.uniform(0, W)); s[y, x] += rng.uniform(.10, .55)
# the towers: steel, thirty lamps each, light through the damp air
big = np.zeros((H * 2, W * 2, 3), np.uint8); lamp = np.zeros((H * 2, W * 2), np.uint8)
def P(x, y): return (int(x * 2), int(y * 2))
for cx, cy, k, a in ((128, 560, 1.0, .10), (772, 560, 1.0, -.10), (-8, 690, .62, .16), (908, 690, .62, -.16)):
    cv2.line(big, P(cx - 12 * k, cy + 40 * k), P(cx - 20 * k, 905), (46, 38, 34), int(9 * k)); cv2.line(big, P(cx + 12 * k, cy + 40 * k), P(cx + 20 * k, 905), (46, 38, 34), int(9 * k))
    for q in range(9): y0 = cy + 40 * k + q * (860 - cy - 40 * k) / 9; y1 = y0 + (860 - cy - 40 * k) / 9; cv2.line(big, P(cx - 14 * k, y0), P(cx + 14 * k, y1), (40, 33, 30), int(4 * k)); cv2.line(big, P(cx + 14 * k, y0), P(cx - 14 * k, y1), (40, 33, 30), int(4 * k))
    c, sn = np.cos(a), np.sin(a)
    for i in range(6):
        for j in range(5):
            u, v = (i - 2.5) * 21 * k, (j - 2) * 19 * k; cv2.circle(lamp, P(cx + u * c - v * sn, cy + u * sn + v * c), int(15 * k), 255, -1, cv2.LINE_AA)
big = cv2.resize(big, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255; lamp = cv2.resize(lamp, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255
b = (big.max(2) > .02)[..., None] * (yy[..., None] < 905); s = np.where(b, big, s)
glow = lamp * 1.0
halo = sum(cv2.GaussianBlur(glow, (0, 0), r_) * w for r_, w in ((5, .9), (16, 1.0), (48, 1.5), (130, 2.6)))
warm = np.array([1.0, .95, .86], np.float32); s = s + lamp[..., None] * 1.6 + halo[..., None] * warm * .80
# beams
ray = np.zeros((H, W), np.float32)
for cx, cy, dirn in ((128, 560, 1), (772, 560, -1)):
    for q in range(7):
        a = dirn * (.10 + q * .16) + rng.normal(0, .02); wd = .035; L = 1500; p = np.array([[cx, cy], [cx + np.sin(a - wd) * L, cy + np.cos(a - wd) * L], [cx + np.sin(a + wd) * L, cy + np.cos(a + wd) * L]], np.int32); t = np.zeros((H, W), np.float32); cv2.fillPoly(t, [p], 1.0, cv2.LINE_AA); ray += t * .5
r_ = cv2.GaussianBlur(ray, (0, 0), 14) * np.exp(-((yy - 560) / 620)) * (yy > 540); s += r_[..., None] * warm * .085
# mist over the grass, small sparks of cameras
s += (np.exp(-((yy - hor) / 46) ** 2) * .11)[..., None] * warm
for i in range(70):
    x, y = rng.uniform(0, W), rng.choice([rng.uniform(1010, 1105), rng.uniform(1160, 1280)]); s += 0 if i % 4 else (np.exp(-(((xx - x) ** 2 + (yy - y) ** 2) / 9)) * 1.2)[..., None]
def finish(a):
    a = np.clip(a, 0, None); a = a / (1 + a * .18) * 1.1; a = np.clip(a, 0, 1); a = a * (1 - .30 * np.clip(((xx - W / 2) / 620) ** 2 + ((yy - H * .55) / 1250) ** 2, 0, 1))[..., None]; return (np.clip(a + rng.normal(0, .006, (H, W, 1)), 0, 1) * 255).astype(np.uint8)
dream = finish(s); cv2.imwrite(str(OUT / 'dream.jpg'), cv2.resize(dream, (720, 1560), interpolation=cv2.INTER_AREA), [cv2.IMWRITE_JPEG_QUALITY, 88])
# you, seen from behind, lit by the lights in front
h = cv2.imread(sys.argv[2]).astype(np.float32) / 255; al = 1 - np.clip((np.minimum(h[..., 0], h[..., 2]) - h[..., 1] - .22) / .35, 0, 1); al = cv2.erode(al, np.ones((3, 3))); al = cv2.GaussianBlur(al, (0, 0), .8)
ys, xs = np.nonzero(al > .5); h = h[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; al = al[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
size = 1010; k = size / h.shape[0]; h = cv2.resize(h, None, fx=k, fy=k, interpolation=cv2.INTER_AREA); al = cv2.resize(al, None, fx=k, fy=k, interpolation=cv2.INTER_AREA)
hh, hw = al.shape; x0, y0 = int(W / 2 - hw * .47), 1868 - hh
m = h.mean(2, keepdims=True); h = (m + (h - m) * .92) * np.array([1.02, .86, .72]) * .80                                                      # night: less warm, less light
pad = cv2.copyMakeBorder(al, 40, 40, 40, 40, cv2.BORDER_CONSTANT); inner = cv2.GaussianBlur(cv2.erode(pad, np.ones((5, 5))), (0, 0), 7)[40:-40, 40:-40]; rim = np.clip(al - inner, 0, 1); up = np.linspace(1, .35, hh)[:, None]
h = h + (rim * up)[..., None] * np.array([1.0, .96, .88]) * .95
full = s.copy(); f = al[..., None]
# his shadow comes toward us, twice, because two towers shine
sh = np.zeros((H, W), np.float32); base = 1845
for dx in (-.42, .42):
    a2 = cv2.resize(al[::-1], (hw, int(hh * .42))); M = np.float32([[1, dx, x0], [0, 1, base]]); sh = np.maximum(sh, cv2.warpAffine(a2, M, (W, H)))
full *= (1 - .55 * cv2.GaussianBlur(sh, (0, 0), 7))[..., None]
spot = np.exp(-(((xx - W / 2) / 230) ** 2 + ((yy - 1858) / 26) ** 2)); full *= (1 - .6 * spot)[..., None]
full[y0:y0 + hh, x0:x0 + hw] = full[y0:y0 + hh, x0:x0 + hw] * (1 - f) + h * f
title = finish(full); cv2.imwrite(str(OUT / 'title.jpg'), title, [cv2.IMWRITE_JPEG_QUALITY, 90]); cv2.imwrite('/tmp/title.png', title)
# the name of the game, and the same picture for the moment in which the phone opens the app
from PIL import Image, ImageDraw, ImageFont, ImageFilter
F = str(OUT.parent / 'font/baloo2-latin-800.ttf'); im = Image.fromarray(title[..., ::-1]).convert('RGBA')
def line(t, y, px, fill, wide=0, glow=None):
    f = ImageFont.truetype(F, px); lay = Image.new('RGBA', im.size, (0, 0, 0, 0)); d = ImageDraw.Draw(lay); w = sum(d.textlength(c, font=f) + wide for c in t) - wide; x = (W - w) / 2
    for c in t: d.text((x, y), c, font=f, fill=fill); x += d.textlength(c, font=f) + wide
    if glow: g_ = lay.filter(ImageFilter.GaussianBlur(26)); g2 = Image.new('RGBA', im.size, glow + (0,)); g2.putalpha(g_.getchannel('A').point(lambda v: min(255, int(v * 1.5)))); im.alpha_composite(g2)
    sh_ = Image.new('RGBA', im.size, (0, 0, 0, 0)); sh_.putalpha(lay.getchannel('A').filter(ImageFilter.GaussianBlur(5)).point(lambda v: int(v * .75))); im.alpha_composite(sh_, (0, 6)); im.alpha_composite(lay)
line('MY CRICKET', 118, 92, (244, 247, 255, 255), 5); line('CAREER', 186, 196, (255, 201, 54, 255), 6, (255, 150, 20))
line('From the street to the world final', 408, 40, (214, 226, 250, 255), 0)
im = im.convert('RGB'); im.save(OUT / 'title.jpg', quality=90); im.resize((720, 1560), Image.LANCZOS).save(OUT / 'boot.png', compress_level=9)
