"""Between the pieces of a skin lies one flat colour. A few pieces of a neck reach into it and showed as a pale triangle under the jaw.
So the skin goes on there: every flat point near the neck takes the colour of the skin around it. python3 fillskin.py look/people"""
import cv2, glob, os, sys, numpy as np
for f in sorted(glob.glob(sys.argv[1] + '/*_skin_c.png')):
    im = cv2.imread(f, cv2.IMREAD_UNCHANGED); s = im.shape[0]; c = im[..., :3].astype(np.float32)
    flat = np.median(c[int(.505 * s):int(.525 * s), int(.05 * s):int(.35 * s)].reshape(-1, 3), 0)
    empty = np.abs(c - flat).max(-1) <= 2.5
    empty = cv2.morphologyEx(empty.astype(np.uint8), cv2.MORPH_OPEN, np.ones((5, 5), np.uint8)) > 0
    zone = np.zeros(empty.shape, bool); zone[int(.40 * s):int(.53 * s)] = True; zone[int(.52 * s):, :] = False
    have = ~cv2.dilate(empty.astype(np.uint8), np.ones((5, 5), np.uint8)).astype(bool); have[int(.525 * s):] = False
    dark = c.max(-1) < 24; have &= ~cv2.dilate(dark.astype(np.uint8), np.ones((9, 9), np.uint8)).astype(bool)          # hair is no skin
    out, done = c.copy(), have.copy(); need = zone & ~have & ~dark & cv2.dilate(empty.astype(np.uint8), np.ones((5, 5), np.uint8)).astype(bool)
    for r in (2, 5, 11, 24):
        g = cv2.GaussianBlur(c * have[..., None], (0, 0), r * s / 1024); q = cv2.GaussianBlur(have.astype(np.float32), (0, 0), r * s / 1024)
        ok = need & ~done & (q > .06); out[ok] = (g / np.maximum(q, 1e-4)[..., None])[ok]; done |= ok
    im[..., :3] = np.clip(out + .5, 0, 255).astype(np.uint8); cv2.imwrite(f, im, [cv2.IMWRITE_PNG_COMPRESSION, 9]); print(os.path.basename(f), flat, 'filled', int((need & done).sum()))
