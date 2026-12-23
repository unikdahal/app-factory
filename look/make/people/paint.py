"""Texture painting helpers: maps in texture space, noise, single hairs."""
import ctypes, numpy as np, cv2, os
L = ctypes.CDLL(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'raster.so'))
F = lambda a: a.ctypes.data_as(ctypes.POINTER(ctypes.c_float))

def raster(uv, val, w, h):
    uv = np.ascontiguousarray(uv, np.float32); val = np.ascontiguousarray(val, np.float32)
    out = np.zeros((h, w, val.shape[2]), np.float32); m = np.zeros((h, w), np.uint8)
    L.raster(len(uv), val.shape[2], F(uv), F(val), w, h, F(out), m.ctypes.data_as(ctypes.POINTER(ctypes.c_ubyte)))
    return out, m
def noise(P, s, o=4):
    p = np.ascontiguousarray(P.reshape(-1, 3), np.float32); r = np.zeros(len(p), np.float32)
    L.noise(len(p), F(p), ctypes.c_float(s), o, F(r)); return r.reshape(P.shape[:-1])
def cells(P, s):
    p = np.ascontiguousarray(P.reshape(-1, 3), np.float32); r = np.zeros(len(p), np.float32)
    L.cells(len(p), F(p), ctypes.c_float(s), F(r)); return r.reshape(P.shape[:-1])
def ss(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def ball(P, c, r, soft=1.0):
    """1 at the middle of a soft ball at c, 0 at its edge."""
    d = np.linalg.norm((P - np.array(c, np.float32)) / np.array(r, np.float32), axis=-1)
    return np.clip(1 - d, 0, 1) ** soft
def mix(a, b, t):
    return a + (b - a) * t[..., None]
def bleed(img, mask, n=12):
    """Spreads colours past the edge of each piece, so no seams show in small versions."""
    img = img.copy(); m = (mask > 0).astype(np.float32)
    for _ in range(n):
        b = cv2.blur(img * (m[..., None] if img.ndim == 3 else m), (3, 3)); w = cv2.blur(m, (3, 3))
        new = (w > 0) & (m == 0)
        img[new] = b[new] / (w[new][:, None] if img.ndim == 3 else w[new]); m[new] = 1
    return img
def normal_map(height, strength):
    gx = cv2.Sobel(height, cv2.CV_32F, 1, 0, ksize=3) / 8 * strength; gy = cv2.Sobel(height, cv2.CV_32F, 0, 1, ksize=3) / 8 * strength
    n = np.dstack([-gx, gy, np.ones_like(gx)]); return n / np.linalg.norm(n, axis=2, keepdims=True)
