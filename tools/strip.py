"""Puts pictures side by side: strip.py out.jpg a.png b.png ... [w=540]"""
import sys, cv2, numpy as np
w = next((int(a[2:]) for a in sys.argv if a.startswith('w=')), 540)
p = [cv2.imread(a) for a in sys.argv[2:] if not a.startswith('w=')]
p = [cv2.resize(a, (w, round(a.shape[0] * w / a.shape[1])), interpolation=cv2.INTER_AREA) for a in p if a is not None]
h = max(a.shape[0] for a in p)
cv2.imwrite(sys.argv[1], np.hstack([np.vstack([a, np.zeros((h - a.shape[0], w, 3), np.uint8)]) for a in p]), [cv2.IMWRITE_JPEG_QUALITY, 88])
