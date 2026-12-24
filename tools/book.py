"""Puts the cut-out pictures of all shots on one sheet, five in a row. python3 tools/book.py out/book  (after tools/pic.sh what=book)"""
import cv2, numpy as np, sys, re, pathlib
R = pathlib.Path(__file__).resolve().parents[1]; names = re.findall(r'"(\w+)"', re.search(r'const ALL[^=]*=\s*\[(.*?)\]', (R / 'rules/shots.gd' if (R / 'rules/shots.gd').exists() else next(R.glob('**/shots.gd'))).read_text(), re.S).group(1))
N = 256; sheet = np.zeros((N * 5, N * 5, 4), np.uint8)
for i, n in enumerate(names):
    a = cv2.imread(f'{sys.argv[1]}_{n}.png').astype(np.float32) / 255; al = 1 - np.clip((np.minimum(a[..., 0], a[..., 2]) - a[..., 1] - .22) / .35, 0, 1); al = cv2.erode(al, np.ones((2, 2)))
    a = np.minimum(a, np.dstack([np.maximum(a[..., 1] * 1.6 + .25, a[..., 0] * (al > .98)), np.ones_like(al), np.maximum(a[..., 1] * 1.9 + .30, a[..., 2] * (al > .98))]))
    a = np.clip(a * 1.10, 0, 1); q = np.dstack([a * al[..., None], al]); ys, xs = np.nonzero(al > .3); x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1; k = min((N - 10) / (x1 - x0), (N - 10) / (y1 - y0), .46); q = cv2.resize(q[y0:y1, x0:x1], None, fx=k, fy=k, interpolation=cv2.INTER_AREA)
    big = np.zeros((N, N, 4), np.float32); h, w = q.shape[:2]; big[N - 5 - h:N - 5, (N - w) // 2:(N - w) // 2 + w] = q; q = big; q[..., :3] /= np.maximum(q[..., 3:], .01); y, x = divmod(i, 5); sheet[y * N:y * N + N, x * N:x * N + N] = np.clip(q, 0, 1) * 255
cv2.imwrite(str(R / 'look/story/shots.png'), sheet); print(len(names), sheet.shape)
