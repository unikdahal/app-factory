"""Puts the cut-out pictures of all shots on one sheet: lift, hit and finish of each, nine in a row.
python3 tools/book.py out/book  (after tools/pic.sh what=book)"""
import pathlib
import re
import sys

import cv2
import numpy as np

R = pathlib.Path(__file__).resolve().parents[1]
names = re.findall(r'"(\w+)"', re.search(r'const ALL[^=]*=\s*\[(.*?)\]', (R / 'rules/shots.gd').read_text(), re.S).group(1))
N = 224
sheet = np.zeros((N * 9, N * 9, 4), np.uint8)


def cut(path):
    """The magenta behind him goes, and so does its shine on his edge."""
    a = cv2.imread(path).astype(np.float32) / 255
    al = 1 - np.clip((np.minimum(a[..., 0], a[..., 2]) - a[..., 1] - .22) / .35, 0, 1)
    al = cv2.erode(al, np.ones((2, 2)))
    a = np.minimum(a, np.dstack([np.maximum(a[..., 1] * 1.6 + .25, a[..., 0] * (al > .98)), np.ones_like(al), np.maximum(a[..., 1] * 1.9 + .30, a[..., 2] * (al > .98))]))
    a = np.clip(a * 1.10, 0, 1)
    return np.dstack([a * al[..., None], al])


for i, n in enumerate(names):
    three = [cut(f'{sys.argv[1]}_{n}_{k}.png') for k in range(3)]
    # One frame for all three, so that he neither jumps nor grows.
    al = np.max([q[..., 3] for q in three], 0)
    ys, xs = np.nonzero(al > .3)
    x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
    k = min((N - 8) / (x1 - x0), (N - 8) / (y1 - y0))
    for j, q in enumerate(three):
        q = cv2.resize(q[y0:y1, x0:x1], None, fx=k, fy=k, interpolation=cv2.INTER_AREA)
        h, w = q.shape[:2]
        big = np.zeros((N, N, 4), np.float32)
        big[N - 4 - h:N - 4, (N - w) // 2:(N - w) // 2 + w] = q
        big[..., :3] /= np.maximum(big[..., 3:], .01)
        y, x = divmod(i * 3 + j, 9)
        sheet[y * N:y * N + N, x * N:x * N + N] = np.clip(big, 0, 1) * 255
cv2.imwrite(str(R / 'look/story/shots.png'), sheet)
print(len(names), sheet.shape)
