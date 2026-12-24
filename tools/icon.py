"""The icon on the phone, from the same night as the title. python3 tools/icon.py out/po_icon_0.png  (first: tools/pic.sh what=poster line=icon hour=day)"""
import cv2, numpy as np, sys, pathlib
R = pathlib.Path(__file__).resolve().parents[1]; N = 1024; yy, xx = np.mgrid[0:N, 0:N].astype(np.float32); rng = np.random.default_rng(5)
lin = lambda a: np.power(a, 2.2)
# the ground at night, far out of focus
d = lin(cv2.imread(str(R / 'look/story/dream.jpg')).astype(np.float32) / 255); d = d[470:1010, 90:630]; bg = cv2.resize(d, (N, N), interpolation=cv2.INTER_CUBIC); k = np.zeros((61, 61), np.float32); cv2.circle(k, (30, 30), 26, 1, -1, cv2.LINE_AA); bg = cv2.filter2D(np.clip(bg * (1 + 5 * np.clip(bg - .55, 0, 1)), 0, 8), -1, k / k.sum(), borderType=cv2.BORDER_REFLECT)
for i in range(46):
    x, y, r = rng.uniform(0, N), rng.uniform(300, 760), rng.uniform(14, 40); t = np.zeros((N, N), np.float32); cv2.circle(t, (int(x), int(y)), int(r), 1, -1, cv2.LINE_AA); bg += (cv2.GaussianBlur(t, (0, 0), 1.5) * rng.uniform(.03, .16))[..., None] * np.array([(1, .75, .35), (.35, .75, 1), (.9, .9, 1)][i % 3])
bg = bg * np.array([.30, .24, .20]) + np.exp(-(((xx - N * .55) / 360) ** 2 + ((yy - N * .36) / 330) ** 2))[..., None] * np.array([.62, .24, .05])
h = cv2.imread(sys.argv[1]).astype(np.float32) / 255; al = 1 - np.clip((np.minimum(h[..., 0], h[..., 2]) - h[..., 1] - .22) / .35, 0, 1); al = cv2.GaussianBlur(cv2.erode(al, np.ones((3, 3))), (0, 0), .8); h = lin(h)
rim = np.clip(al - cv2.GaussianBlur(cv2.erode(al, np.ones((3, 3))), (0, 0), 6), 0, 1); side = np.clip((xx - 380) / 420, 0, 1)[..., None]; h = h * (np.array([.58, .52, .50]) * (1 - side) + np.array([.44, .34, .30]) * side) + (rim ** 1.3)[..., None] * (np.array([1.0, .80, .45]) * side + np.array([.35, .65, 1.0]) * (1 - side)) * .55
def move(a, s, x, y): return cv2.warpAffine(a.astype(np.float32), np.float32([[s, 0, x], [0, s, y]]), (N, N), flags=cv2.INTER_AREA if s < 1 else cv2.INTER_CUBIC)
def tone(a): a = np.clip(a, 0, None) * 1.25; a = a * (2.51 * a + .03) / (a * (2.43 * a + .59) + .14); a = np.power(np.clip(a, 0, 1), 1 / 2.2); l = a.mean(2, keepdims=True); return np.clip(l + (a - l) * 1.14, 0, 1)
def move(a, s, x, y): return cv2.warpAffine(a, np.float32([[s, 0, x], [0, s, y]]), (N, N), flags=cv2.INTER_AREA if s < 1 else cv2.INTER_CUBIC)
al0 = al; z = 1.22; al = move(al0, z, -N * .17, -N * .08); h = move(h * al0[..., None], z, -N * .17, -N * .08) / np.maximum(al[..., None], .02)
full = bg * (1 - .55 * cv2.GaussianBlur(al, (0, 0), 28))[..., None] * (1 - al[..., None]) + h * al[..., None]; a = tone(full) * (1 - .32 * np.clip(((xx - N / 2) / 620) ** 2 + ((yy - N / 2) / 620) ** 2, 0, 1))[..., None]
out = (a * 255).astype(np.uint8); cv2.imwrite(str(R / 'store/en-US/icon.png'), cv2.resize(out, (512, 512), interpolation=cv2.INTER_AREA)); cv2.imwrite(str(R / 'android/icon_192.png'), cv2.resize(out, (192, 192), interpolation=cv2.INTER_AREA))
# two layers for phones that cut their own shape: everything that matters lies in the middle two thirds
cv2.imwrite(str(R / 'android/icon_back.png'), cv2.resize((tone(bg * .55) * 255).astype(np.uint8), (432, 432), interpolation=cv2.INTER_AREA))
s = .66; A = move(al, s, N * .175, N * (1 - s) - 20); H = move(h * al[..., None], s, N * .175, N * (1 - s) - 20); q = tone(H / np.maximum(A[..., None], .02)); f = np.dstack([q, A]); cv2.imwrite(str(R / 'android/icon_front.png'), (cv2.resize(f.astype(np.float32), (432, 432), interpolation=cv2.INTER_AREA) * 255).astype(np.uint8))
