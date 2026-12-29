"""Turns the long pictures (far.py, ring.py) into what the game reads: air laid over the distance, light kept linear, cut into pieces.
python3 pack.py far|ring name [look]"""
import sys
import cv2
from kit import *


def to_screen(c, expo=1.10):
    """The same film as in look/shaders/light.gdshaderinc."""
    c = np.maximum(c, 0) * .56 * expo
    top = c.max(-1, keepdims=True)
    c = c + (top - c) * .30 * step(.7, 2.6, top)
    c = (c * (2.51 * c + .03)) / (c * (2.43 * c + .59) + .14)
    c = np.clip(c, 0, 1) ** .4545
    l = (c * [.299, .587, .114]).sum(-1, keepdims=True)
    c = l + (c - l) * .98
    return np.clip(c + (c * c * (3 - 2 * c) - c) * .26, 0, 1)


AIR = {'school': 1 / 7000, 'hill': 1 / 6500, 'river': 1 / 5200, 'garden': 0}
HAZE = np.array([.62, .76, .98])


def load(kind, name):
    c, z = read_exr(WORK / f'{kind}_{name}.exr')
    rgb, a = c[..., :3], np.clip(c[..., 3], 0, 1)
    rgb = rgb / np.maximum(a, 1e-3)[..., None]                            # colour without the empty sky in it
    if kind == 'far' and z is not None:
        z = np.where(a > .02, np.minimum(z, 16000), 0)
        k = 1 - np.exp(-np.maximum(z - 60, 0) * AIR[name])
        rgb = rgb + (HAZE * .92 - rgb) * (k * .92)[..., None]
    soft = {'yard': .74, 'hill': .84}.get(name, 1.0) if kind == 'ring' else 1.0      # brick in full sun is never as red as its photograph
    if kind == 'far' and name == 'hill':
        rgb = rgb * np.array([.78, .84, 1.0])                             # the slope opposite was a little too young
    if soft < 1:
        l = (rgb * [.30, .59, .11]).sum(-1, keepdims=True)
        rgb = l + (rgb - l) * soft
    return rgb, a


def pack(kind, name):
    rgb, a = load(kind, name)
    # Where nothing stands the colour of the neighbours goes on, so that no dark line shows at an edge.
    m = (a > .5).astype(np.float32)
    f, w = rgb * m[..., None], m
    fill = rgb.copy()
    done = m > .5
    for s in (2, 5, 12, 30, 80):
        g, q = cv2.GaussianBlur(f, (0, 0), s), cv2.GaussianBlur(w, (0, 0), s)
        ok = (~done) & (q > .02)
        fill[ok] = (g / np.maximum(q, 1e-4)[..., None])[ok]
        done |= ok
    k = np.clip(a * 1.6, 0, 1)[..., None]
    rgb = rgb * k + fill * (1 - k)
    h, wd = a.shape
    enc = np.clip(rgb / 2.6, 0, 1) ** (1 / 2.2)
    out = np.concatenate([enc[..., ::-1], a[..., None]], -1)
    out = (out * 255 + .5).astype(np.uint8)
    n = max(1, wd // 2048)                                                # no piece is wider than every phone can hold, see walk.sh
    out = np.vstack(np.split(out, n, axis=1))
    cv2.imwrite(str(OUT / f'{kind}_{name}.webp'), out, [cv2.IMWRITE_WEBP_QUALITY, 90])
    print('PACKED', kind, name, out.shape, (OUT / f'{kind}_{name}.webp').stat().st_size // 1024, 'KB')


def look(kind, name, over=None):
    rgb, a = load(kind, name)
    h, w = a.shape
    sky = cv2.imread(str(OUT / 'sky_day.webp'))[..., ::-1] / 255.
    top = 26 if kind == 'ring' else 20
    lat = np.radians(top - (np.arange(h) + .5) / h * (top + 6))
    row = np.clip(((1 - np.sin(np.maximum(lat, 0))) * sky.shape[0]).astype(int), 0, sky.shape[0] - 1)
    col = (np.arange(w) / w * sky.shape[1]).astype(int)
    bg = sky[row][:, col]
    if kind == 'ring' and name in ('school', 'hill', 'river'):
        bg = bg * 0 + [.55, .68, .85]
    pic = to_screen(rgb, 1.65 if name == 'garden' else 1.10) * a[..., None] + bg * (.1 if name == 'garden' else 1) * (1 - a[..., None])
    cv2.imwrite(f'/tmp/{kind}_{name}.png', (pic[..., ::-1] * 255).astype(np.uint8))
    return pic


if __name__ == '__main__':
    if len(sys.argv) > 3:
        p = look(sys.argv[1], sys.argv[2])
        w = p.shape[1]
        rows = [p[:, i * w // 4:(i + 1) * w // 4] for i in range(4)]
        q = np.vstack(rows)
        k = 1800 / q.shape[1]
        cv2.imwrite('/tmp/look.jpg', cv2.resize((q[..., ::-1] * 255).astype(np.uint8), None, fx=k, fy=k, interpolation=cv2.INTER_CUBIC))
    else:
        pack(sys.argv[1], sys.argv[2])
