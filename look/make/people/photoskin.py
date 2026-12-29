"""Real skin. The colour, the pores and the small marks come from photographs (MakeHuman system skins, CC0), laid on the same places of the face.
What belongs to the person stays his: the tone of the skin, the hair line, the brows, the beard. python3 photoskin.py name [name ...]"""
import math, os, sys
import numpy as np, cv2
from scipy.spatial import cKDTree
from paint import *
SRC = os.environ.get('SKIN_SRC', '/home/claude/src/mhsys/skins') + '/'
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.environ.get('PEOPLE_OUT', '/home/claude/app-factory/look/people') + '/'
W = 2048
lin = lambda c: np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
scr = lambda c: np.where(np.clip(c, 0, 1) <= .0031308, np.clip(c, 0, 1) * 12.92, 1.055 * np.clip(c, 0, 1) ** (1 / 2.4) - .055)
MASKS = '/home/claude/engine/mpfb2/src/mpfb/data/textures/'
PHOTO = dict(omi='young_caucasian_male2', tej='young_caucasian_male', kanta='middleage_caucasian_female', p1='young_caucasian_male2', p2='young_caucasian_male', p3='young_asian_male', p4='young_caucasian_male2', p5='young_caucasian_male', baker='middleage_caucasian_male', gray='middleage_caucasian_male',
             you='young_asian_male', bablu='young_caucasian_male2', rafi='young_caucasian_male', sunny='young_caucasian_male2', neel='young_asian_male', boy='young_caucasian_male', small='young_asian_male', gopi='young_caucasian_male',
             student='young_caucasian_male2', girl='young_asian_female', sister='young_asian_female', mina='young_caucasian_female', lady='young_caucasian_female', mother='middleage_caucasian_female', aunt='middleage_asian_female',
             father='middleage_caucasian_male', uncle='middleage_asian_male', driver='middleage_caucasian_male', coach='middleage_asian_male', tailor='old_asian_male', grandpa='old_caucasian_male')
WOMEN = ('kanta', 'girl', 'sister', 'mina', 'lady', 'mother', 'aunt')


def hairline(s, P, rough=1, below=0.):
    H, c, e = s.H, s.chin, s.eye; X = np.abs(P[..., 0]); z = (P[..., 2] - c) / H; y = P[..., 1]
    hx = .073; yf, yb = e[1], s.neck[1] + .07
    t = np.clip((y - yf) / (yb - yf), 0, 1)
    line = np.interp(t, [0, .10, .22, .30, .36, .44, .62, .80, 1], [.850, .835, .74, .50, .34, .45, .30, .13, .08])
    low = s.spec.get('hairlow', 0)
    if low: arc = np.interp(X, [0, .022, .040, .052, .061, .070], [.855, .843, .805, .755, .68, .56]) - low; line = arc + (line - arc) * ss(.24, .40, t)
    line = line - .035 * (1 - min(1, low * 18)) * ss(.028, 0, X) * (t < .2) + .02 * (low == 0) * ss(.03, .055, X) * (t < .2)
    w = ss(line - .02 - below, line + .035 - below * .4, z + (noise(P, 260, 2) - .5) * .045 * rough)
    return w * ss(hx * 1.17, hx * 1.06, X)


def brows(s, P, mask, women):
    """Six hundred fine hairs for each brow. They grow up and outward near the nose and lie down toward the temple, thin at both ends."""
    e = s.eye; k = s.spec.get('brow', 1.0); r = np.random.default_rng(s.spec.get('seed', 1) + 9)
    ys, xs = np.nonzero((mask > 0) & (P[..., 1] < e[1] + .035) & (np.abs(P[..., 2] - e[2] - .02) < .035)); pts = P[ys, xs]; tree = cKDTree(pts)
    y0, x0 = ys.min(), xs.min(); G = 4; lay = np.zeros(((ys.max() - y0 + 1) * G, (xs.max() - x0 + 1) * G), np.float32)
    def at(p):
        d, ix = tree.query(p, k=6); w = 1 / (d + 1e-5); w /= w.sum(); return np.array([(xs[ix] * w).sum() - x0, (ys[ix] * w).sum() - y0]) * G + G / 2
    one = np.zeros(lay.shape, np.uint8)
    wide = (.0030 if women else .0040) * (.55 + .32 * k)
    for side in (1, -1):
        lift = r.normal(0, .0004)
        for i in range(int((330 if women else 430) * (.6 + .4 * k))):
            t = r.beta(1.15, 1.25); body = np.interp(t, [0, .10, .30, .62, 1], [.55, .95, 1.0, .72, .18]); th = wide * body
            x = e[0] - .0165 + .046 * t; zc = e[2] + .0172 + lift + .0056 * math.sin(min(t, .66) / .66 * math.pi * .5) - .0070 * max(0, t - .60) / .40
            off = np.clip(r.normal(0, .55), -1.15, 1.15) * th
            ang = np.interp(t, [0, .12, .35, .62, 1], [1.35, .95, .42, .02, -.38]) + r.normal(0, .15) - off / max(th, 1e-4) * .38
            L0 = (.0062 if women else .0074) * (.65 + .5 * r.random()) * np.interp(t, [0, .3, 1], [.8, 1, .62]); pl = []
            for q in np.linspace(0, 1, 5):
                a = ang - .35 * q; X, Z = side * (x + math.cos(a) * L0 * (q - .3)), zc + off + math.sin(a) * L0 * (q - .3); y = e[1] - .02
                for _ in range(2): d, ix = tree.query((X, y, Z)); y = pts[ix][1]
                pl.append(at((X, y, Z)))
            pl = np.array(pl)
            if np.abs(np.diff(pl, axis=0)).max() > 60: continue
            one[:] = 0 if i % 12 == 0 else one
            cv2.polylines(one, [(pl * 16).astype(np.int32)], False, int(105 + 120 * r.random()), 2, cv2.LINE_AA, 4)
            if i % 12 == 11: lay = 1 - (1 - lay) * (1 - one / 255. * .75)
        lay = 1 - (1 - lay) * (1 - one / 255. * .75); one[:] = 0
    a = cv2.resize(lay, (lay.shape[1] // G, lay.shape[0] // G), interpolation=cv2.INTER_AREA); full = np.zeros(mask.shape, np.float32); full[y0:y0 + a.shape[0], x0:x0 + a.shape[1]] = a
    return np.clip(full * 1.02 + cv2.GaussianBlur(full, (0, 0), 5) * .30, 0, .86)


class S: pass


def person(w, spec):
    d = np.load(os.path.join(HERE, 'omap_%s.npz' % w)); O, mask, P = d['O'], d['m'], d['P']; s = S(); s.spec = spec; s.eye, s.neck, s.sh, s.el, s.hand = d['j']; s.H, s.chin = d['hc']; women = w in WOMEN
    old = cv2.imread(OUT + w + '_skin_c.png', -1) if not os.path.exists(HERE + '/old/' + w + '_skin_c.png') else cv2.imread(HERE + '/old/' + w + '_skin_c.png', -1)
    os.makedirs(HERE + '/old', exist_ok=True); cv2.imwrite(HERE + '/old/' + w + '_skin_c.png', old)
    big = cv2.resize(old, (W, W), interpolation=cv2.INTER_CUBIC).astype(np.float32) / 255; obgr, alpha = big[..., 2::-1], big[..., 3]
    pic = lin(cv2.imread(SRC + PHOTO[w] + '.png')[..., ::-1].astype(np.float32) / 255); n = pic.shape[0]
    take = lambda im, k=n, f=cv2.INTER_CUBIC: cv2.remap(im.astype(np.float32), O[..., 0] * k - .5, (1 - O[..., 1]) * k - .5, f)
    ph = np.maximum(take(pic), 1e-4); mk = lambda f: take(cv2.imread(MASKS + f, 0).astype(np.float32) / 255, cv2.imread(MASKS + f, 0).shape[0], cv2.INTER_LINEAR)
    top = ss(.655, .735, (P[..., 2] - s.chin) / s.H) * (P[..., 1] < s.eye[1] + .05) + 0.; fh = (mask > 0) & (np.abs(P[..., 0]) < .03) & (P[..., 1] < s.eye[1] + .03) & ((P[..., 2] - s.chin) / s.H > .57) & ((P[..., 2] - s.chin) / s.H < .66) & (np.arange(W)[:, None] < W * .5)
    ph = ph * (1 - top[..., None]) + np.median(ph[fh], 0) * (ph.mean(-1, keepdims=True) / np.maximum(cv2.GaussianBlur(ph.mean(-1), (0, 0), 14), 1e-4)[..., None]) * top[..., None]
    lips, ears, nails = mk('mpfb_lips.jpg'), mk('mpfb_ears.jpg'), mk('mpfb_fingernails.jpg')
    X = np.abs(P[..., 0]); z = P[..., 2]; rel = (z - s.chin) / s.H; e = s.eye; face = (mask > 0) & (X < .055) & (P[..., 1] < e[1] + .03) & (rel > .12) & (rel < .74) & (lips < .05)
    limb = (mask > 0) & (X > s.sh[0] * .8) & (z < s.chin)
    tone = lin(np.array(spec.get('skin', (.60, .425, .315)))); want = tone * np.array([1.02, 1.0, .97])
    out = np.zeros_like(ph)
    yy = np.arange(W)[:, None] < W * .5; face = face & yy; fore = face & (rel > .60) & (X < .032) | face & (rel > .30) & (rel < .46) & (X > .028) & (X < .048)      # forehead and cheeks say what the tone is
    for sel, area in ((fore, ~limb), (limb, limb)):
        ref = np.median(ph[sel], 0); q = ph / ref; g = np.exp(np.log(q).mean(-1, keepdims=True))
        # a dark skin shows less of the red under it, and its shades are deeper
        k = q / g; out = np.where(area[..., None], want * g ** (1.28 if area is not limb else 1.05) * k ** .80, out)
    # lips in the colour of the person, with the folds of the photograph
    lt = lin(np.array(spec.get('lips', (.50, .30, .26)))); lm = lips > .5; lg = ph.mean(-1); lg = lg / np.maximum(lg[lm].mean(), 1e-4); a = np.clip(lips * 1.1, 0, 1)[..., None] * .80
    out = out * (1 - a) + (lt * .70 * lg[..., None] ** 1.1) * a
    n1 = noise(P, 26, 4); out *= (1 + (n1 - .5) * .14)[..., None]                       # nobody is one colour all over
    red = ball(np.dstack([X, P[..., 1], z]), (.038, e[1], e[2] - .036), (.036, .05, .032)); out *= 1 + (np.array([1.06, .97, .95]) - 1) * red[..., None]
    eye = ball(np.dstack([X, P[..., 1], z]), (e[0], e[1] - .012, e[2] - .006), (.030, .035, .020)); out *= 1 + (np.array([.80, .76, .76]) - 1) * np.clip(eye * 1.2, 0, 1)[..., None] * .75
    c = scr(out)
    front = ss(-.02, -.09, P[..., 1]); hair = np.array(spec.get('hair', (.035, .028, .025)), np.float32)
    beard = spec.get('beard', 0) + (0 if women else .06)
    if beard and not women:
        ntip = np.array([0, P[(X < .012) & (rel > .3) & (z < e[2]) & (mask > 0)][:, 1].min(), s.chin + .345 * s.H])
        jaw = ss(.52, .30, rel) * front * ss(.115, .06, np.abs(P[..., 1] - (e[1] + .02))) * (1 - lips) * (1 - ball(P, ntip, .024)) * ss(s.chin - .055, s.chin - .01, z); jaw = np.clip(jaw, 0, 1) * ss(.50, .42, rel + .10 * ss(.045, 0, X) * (rel < .36))
        jaw *= 1 - .4 * ss(.008, .002, X) * (rel > .22)
        own = hair * .7 + np.array([.05, .05, .05]); dot = ss(.50, .85, noise(P, 3200, 1)); stub = jaw * beard * ss(.44, .24, rel + (noise(P, 60, 3) - .5) * .10)
        c = mix(c, c * np.array([.80, .82, .86]), np.clip(stub * 1.3, 0, .8))                        # blue grey under the skin
        c = mix(c, own, np.clip(stub * (.25 + .75 * dot) * .75, 0, .7))
    # brows, scalp and the fine hairs at its edge
    if women: hair = np.maximum(hair, scr(np.array([.0262, .0212, .0190], np.float32)))      # as light as the photographed hair above it
    amount = spec.get('hair_amount', 1); streak = ss(.40, .62, noise(P * [1, 1, .14], 1000, 2)) * .7 + .3 * ss(.3, .7, noise(P, 500, 2)); hw = hairline(s, P)
    c = mix(c, hair * .85 + c * .15, np.clip(hairline(s, P, 1, .060) * (.12 + .88 * streak) * .72, 0, 1) * amount); c = mix(c, hair, np.clip(hw * 1.25 - .25 * noise(P, 800, 2), 0, 1) * amount)
    a = brows(s, P, mask, women); bc = np.minimum(hair * .75 + np.array([.012, .008, .006]), .075); c = mix(c, bc, a * (1 if spec.get('hair', (0,))[0] < .3 else .85))
    arm = np.median(scr(out)[limb], 0) if limb.any() else scr(want); c = np.where(mask[..., None] > 0, np.clip(c, 0, 1), arm).astype(np.float32); done = mask.copy(); c = bleed(c, done, 14); free = cv2.dilate(mask, np.ones((29, 29), np.uint8)) == 0; c[free] = arm
    y_, x_ = int(.5 * W), int(.25 * W); c[y_ - 5:y_ + 6, x_ - 5:x_ + 6] = arm; alpha[y_ - 5:y_ + 6, x_ - 5:x_ + 6] = np.maximum(alpha[y_ - 5:y_ + 6, x_ - 5:x_ + 6], .82)          # a part of one arm has only this one place in the picture
    # what stood in the old picture and is not skin: hair on the ears, the line of the lids, teeth and the inside of the mouth
    lum = lambda v: v @ np.array([.30, .59, .11], np.float32); y, x = np.mgrid[0:W, 0:W].astype(np.float32) / W; keep = np.zeros((W, W), np.float32)
    tl = float(np.array(spec.get('skin', (.60, .425, .315))) @ [.30, .59, .11]); ol = lum(obgr)
    lid = (y > .285) & (y < .335) & (np.abs(x - .487) > .02) & (np.abs(x - .487) < .125); keep = np.maximum(keep, lid * ss(.55, .30, ol / tl) * .92)
    ear = (x > .15) & (x < .82) & (y > .10) & (y < .40) & ((x < .372) | (x > .60)); keep = np.maximum(keep, ear * ss(.60, .32, ol / tl) * (1 - np.clip(hw * 12, 0, 1) * women) * (1 - women * (P[..., 1] < e[1] + .082)))
    for y0, y1, x0, x1 in ((.940, 1., .63, .87), (.858, 1., .41, .605)): keep[int(y0 * W):int(y1 * W), int(x0 * W):int(x1 * W)] = 1
    keep[int(.535 * W):int(.705 * W), int(.49 * W):int(.99 * W)] = 1                    # the lower neck: another piece of the picture lay on it once
    c = mix(c, obgr, keep)
    # that lower neck gets the tone of the skin beside it, and no shade of a mouth that once lay there
    ys, xs = slice(int(.535 * W), int(.715 * W)), slice(int(.49 * W), int(.99 * W)); neck = (mask > 0) & (rel > -.30) & (rel < .02) & (X < .06) & (P[..., 1] < s.neck[1] - .01) & (np.arange(W)[:, None] < W * .53)
    if neck.sum() > 200:
        tn = np.median(c[neck], 0) * 1.05; piece = obgr[ys, xs]; soft = cv2.GaussianBlur(piece, (0, 0), 25); ok = lum(piece) > .30 * tl
        c[ys, xs] = np.where(ok[..., None], np.clip(tn * (piece / np.maximum(soft, .05)) ** .6, 0, 1), piece); alpha[ys, xs] = np.where(ok, np.maximum(alpha[ys, xs], np.median(alpha[neck])), alpha[ys, xs])
    # teeth: ivory, a fine line between two, and only a narrow edge of gum, or a smile shows a red bar
    y0, y1, x0, x1 = int(W * .945), int(W * .997), int(W * .645), int(W * .855); u_ = (np.arange(x0, x1) / W - .66) / .18 * 10; gap = np.abs(u_ - np.round(u_)); line_ = ss(.0, .10, gap)[None, :, None] * .22 + .78
    gum = ss(W * .946, W * .951, np.arange(y0, y1))[:, None, None]; low = 1 - .10 * ss(W * .985, W * .997, np.arange(y0, y1))[:, None, None]
    c[y0:y1, x0:x1] = np.array([.86, .82, .74]) * line_ * low * gum + np.array([.55, .27, .25]) * (1 - gum); alpha[y0:y1, x0:x1] = .80
    size = 2048 if w == 'you' else 1024
    im = np.dstack([c[..., ::-1], np.clip(alpha, 0, 1)]); im = cv2.resize(im, (size, size), interpolation=cv2.INTER_AREA) if size != W else im
    cv2.imwrite(OUT + w + '_skin_c.png', (np.clip(im, 0, 1) * 255 + .5).astype(np.uint8))
    # fine height for the light: pores and lines from the photograph, one picture for all
    print(w, PHOTO[w], 'tone', np.round(scr(np.median(out[face], 0)), 3)); return ph, mask, P, lips


if __name__ == '__main__':
    os.environ['X'] = '1'
    import re
    src = open(os.path.join(HERE, 'cast.py')).read(); i, j = src.index('def body('), src.index('def make(who)'); ns = dict(dict=dict); exec(src[i:j], ns)
    for w in sys.argv[1:]: person(w, ns['P_'][w][0])
