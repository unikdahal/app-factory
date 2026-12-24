"""Takes small dark slits out of the shade and the bumps of the cloth: places where the shirt was pinched when it fell. Run before shrink.py."""
import cv2, glob, numpy as np
for f in sorted(glob.glob('out/*_cloth_c.png')):
    c = cv2.imread(f, cv2.IMREAD_UNCHANGED); n = cv2.imread(f.replace('_c.png', '_n.png'), cv2.IMREAD_UNCHANGED); W = c.shape[0]; a = c[..., 3]
    k, lab, st, _ = cv2.connectedComponentsWithStats((a < 150).astype(np.uint8), connectivity=8); m = np.zeros_like(a); r = max(3, W // 340)
    for i in range(1, k):
        x, y, w, h, s = st[i]
        if s < 12 or w > .022 * W or h > .11 * W: continue
        one = (lab[y:y + h, x:x + w] == i).astype(np.uint8); one = cv2.copyMakeBorder(one, r, r, r, r, cv2.BORDER_CONSTANT); ring = cv2.dilate(one, np.ones((2 * r + 1,) * 2, np.uint8)) - one
        y0, x0 = y - r, x - r
        if y0 < 0 or x0 < 0 or y0 + one.shape[0] > W or x0 + one.shape[1] > W: continue
        A = a[y0:y0 + one.shape[0], x0:x0 + one.shape[1]]; P = c[y0:y0 + one.shape[0], x0:x0 + one.shape[1], :3]
        painted = (P.sum(2) > 0)[ring > 0].mean(); same = np.abs(P[ring > 0].mean(0) - P[one > 0].mean(0)).max()
        if A[ring > 0].mean() > 235 and painted > .99 and same < 22: m[y0:y0 + one.shape[0], x0:x0 + one.shape[1]] |= one * 255
    if not m.any(): print(f, 'whole'); continue
    big = cv2.dilate(m, np.ones((2 * r + 1,) * 2, np.uint8)); c[..., 3] = cv2.inpaint(a, big, 5, cv2.INPAINT_TELEA); s = n.shape[0] / W; b = cv2.dilate(cv2.resize(m, n.shape[1::-1], interpolation=cv2.INTER_NEAREST), np.ones((int(9 * s) | 1,) * 2, np.uint8)); n = cv2.inpaint(n[..., :3], b, 5, cv2.INPAINT_TELEA)
    cv2.imwrite(f, c); cv2.imwrite(f.replace('_c.png', '_n.png'), n); print(f, 'mended', int((m > 0).sum()))
