"""All people of the street chapter. python3 cast.py name [name ...]"""
from export import *
import sys, time, traceback
def body(g, age, m, w, h, p=.6, a=.12, c=.70, f=.18): return dict(gender=g, age=age, muscle=m, weight=w, height=h, proportions=p, race=dict(asian=a, caucasian=c, african=f))
CROP = dict(count=1250, length=[.007, .010, .018, .036, .042], lift=[.10, .20, .38], width=.0125, quiff=.30, mess=.13, comb=(-.6, -.62, .1), fall=.24, hug=.85)
SHORT = dict(CROP, length=[.006, .008, .012, .020, .024], lift=[.10, .18, .30], quiff=.05, mess=.10, width=.011, count=1350)
SIDE = dict(CROP, length=[.008, .012, .026, .050, .058], comb=(-.95, -.30, .05), quiff=.38, mess=.07)
MESSY = dict(CROP, length=[.012, .018, .034, .050, .055], lift=[.15, .35, .62], quiff=.2, mess=.34, width=.013)
LONG = dict(count=1500, length=[.018, .026, .036, .046, .050], lift=[.02, .03, .05], width=.0145, quiff=0, mess=.035, comb=(.06, 1.0, .05), fall=.05, hug=1.4, crown=(0, -.10, 1.02), tail=dict(at=.60, count=170, length=.25, wide=.020))
BUN = dict(LONG, tail=None, tied=True, count=430, knot=.46, bun=.034, loose=5, loose_long=.075)
PONY = dict(LONG, tail=None, tied=True, count=430, knot=.62, pony=.27, wide=.030, loose=8, loose_long=.10)
BRAIDS = dict(LONG, tail=None, tied=True, count=430, knot=.26, braids=.27, wide=.022, loose=6, loose_long=.085)
# A head is one seventh of a teenager, on a short neck. The plain figure has a small head on a long neck, like a shop-window doll.
HEAD = {'head-scale-horiz-incr': .55, 'head-scale-vert-incr': .62, 'head-scale-depth-incr': .60, 'measure-neck-height-decr': .05, 'neck-scale-vert-decr': .15}
def fit(k, neck=.3):
    """The build of somebody who plays every day: strong forearms and legs, a short strong neck. Not a weight lifter. k = how much."""
    return {**HEAD, 'torso-vshape-incr': .14 * k, 'measure-shoulder-dist-incr': .06 * k, 'torso-muscle-dorsi-incr': .20 * k, 'torso-muscle-pectoral-incr': .16 * k, '*upperarm-muscle-incr': .50 * k, '*upperarm-shoulder-muscle-incr': .30 * k,
            '*lowerarm-muscle-incr': .75 * k, '*lowerarm-scale-horiz-incr': .20 * k, '*hand-scale-incr': .08 * k, '*hand-fingers-diameter-incr': .25 * k, 'neck-scale-horiz-incr': .20 * k, 'neck-scale-vert-decr': .06 + .2 * neck, 'measure-waist-circ-decr': .10 * k,
            '*upperleg-muscle-incr': .45 * k, '*lowerleg-muscle-incr': .45 * k, 'buttocks-volume-incr': .15 * k}
# A cricket shirt: it lies on the shoulders and falls from there, wide at the waist, with wide sleeves down to the elbow. The trousers are straight and rest on the shoe.
SPORT = dict(shirt=dict(loose=.0185, sleeve=.72, hem=.045, skirt=.092, cut=[1.9, 1.75, 1.45, 1.10, .45, .10], extra=.060, straight=.055), trousers=dict(loose=.020, cut=[1.25, 1.15, 1.10, .95, .60, .10], extra=.045, up=.028))
# Who plays every day wears it a little closer: it follows the waist, so the trunk gets narrower from the shoulders down.
FIT = dict(SPORT['shirt'], cut=[1.25, 1.20, 1.45, 1.10, .45, .10], straight=.085, legs=SPORT['trousers'])
# The build of the hero: a V from wide shoulders to a narrow waist, a flat belly, strong forearms on narrow wrists. Lean, not heavy.
LEAN = {**fit(1.0), 'neck-scale-horiz-incr': .10, 'neck-scale-vert-decr': .02, 'measure-neck-height-decr': 0, 'neck-scale-depth-incr': .10, 'torso-vshape-incr': .62, 'measure-shoulder-dist-incr': .30, 'measure-waist-circ-decr': .62, 'stomach-tone-incr': .5, 'hip-scale-horiz-decr': .22, 'torso-muscle-dorsi-incr': .55, 'torso-muscle-pectoral-incr': .38,
        '*upperarm-shoulder-muscle-incr': .62, '*upperarm-muscle-incr': .72, '*lowerarm-muscle-incr': 1.0, '*lowerarm-scale-horiz-incr': .30, '*lowerleg-muscle-incr': .62}
# His shirt follows him: close on the shoulders and the chest, a hand of air at the waist, and it falls straight to the hip.
CLOSE = dict(SPORT['shirt'], loose=.0165, cut=[1.0, 1.05, 1.15, 1.0, .45, .10], straight=.11, skirt=.045, extra=.045, legs=dict(SPORT['trousers'], loose=.017))
P_ = {
 'you': (dict(seed=3, skin=(.56, .395, .285), body=body(1, .42, .70, .43, .56, .76), brow=1.5, details={**LEAN, 'nose-scale-horiz-incr':.15,'nose-scale-depth-incr':.25,'nose-hump-incr':.15,'*eye-scale-incr':.2,'eyebrows-trans-forward':.45,'head-square':.20,'head-invertedtriangular':.25,'chin-width-incr':.15,'chin-prominent-incr':.25,'chin-jaw-drop-incr':.2,'chin-height-incr':.2,'mouth-lowerlip-volume-incr':.15}), CROP,
   dict(shirt=(.04, .44, .47), second=(.94, .93, .88), panel=(.075, .15, .27), pattern='sport', number='14', trousers=(.17, .21, .33), pipe=(.90, .90, .87), twice=True, shoes=(.92, .92, .90), shoe2=(.05, .42, .45), sleeve=.72, dirt=.05, worn=.5, fine=2.4, tex=2048, skin_ratio=1.0, hands=1.0), CLOSE),
 'bablu': (dict(seed=8, body=body(1, .44, .55, .66, .50, .5, .10, .60, .30), brow=1.7, skin=(.52, .355, .25), lips=(.44, .265, .225), beard=.28, details={**fit(0.45, .15), 'head-round':.6,'nose-scale-horiz-incr':.45,'nose-volume-incr':.35,'*cheek-volume-incr':.35,'mouth-scale-horiz-incr':.25,'eyebrows-trans-forward':.3,'mouth-lowerlip-volume-incr':.3, 'head-invertedtriangular': .35, 'torso-vshape-incr': .30, 'measure-waist-circ-decr': .35}), MESSY,
   dict(shirt=(.86, .83, .75), second=(.66, .20, .15), pattern='stripes', trousers=(.27, .25, .24), shoes=(.55, .50, .45), shoe2=(.30, .26, .24)), dict(SPORT['shirt'], legs=SPORT['trousers'])),
 'rafi': (dict(seed=11, body=body(1, .40, .62, .34, .60, .65, .10, .55, .35), brow=1.3, skin=(.42, .28, .195), lips=(.38, .22, .19), details={**fit(0.90), 'head-oval':.6,'nose-scale-horiz-incr':.3,'chin-height-incr':.3,'*cheek-bones-incr':.4,'mouth-upperlip-volume-incr':.3, 'head-invertedtriangular': .40, 'head-fat-decr': .25, 'measure-waist-circ-decr': .40, 'torso-vshape-incr': .40}), SHORT,
   dict(shirt=(.80, .55, .14), second=(.93, .92, .88), panel=(.13, .13, .16), pattern='sport', trousers=(.20, .21, .24), pipe=(.80, .55, .14), shoes=(.18, .19, .22), shoe2=(.85, .85, .82)), FIT),
 'sunny': (dict(seed=14, body=body(1, .43, .50, .55, .48, .5, .22, .68, .10), brow=1.2, skin=(.60, .425, .312), beard=.12, details={**fit(0.50), 'head-rectangular':.4,'nose-scale-vert-incr':.3,'nose-hump-incr':.4,'chin-width-incr':.2,'*eye-scale-incr':.1, 'head-invertedtriangular': .40, 'head-fat-decr': .25, 'measure-waist-circ-decr': .40, 'torso-vshape-incr': .30}), SIDE,
   dict(shirt=(.55, .16, .14), second=(.90, .86, .76), front='11', front_size=.13, trousers=(.42, .37, .29), shoe2=(.16, .26, .40)), dict(SPORT['shirt'], legs=SPORT['trousers'])),
 'neel': (dict(seed=17, body=body(1, .42, .66, .46, .62, .75, .10, .84, .06), brow=1.3, skin=(.71, .52, .395), lips=(.60, .35, .31), details={**fit(0.90), 'head-square':.3,'chin-prominent-incr':.4,'chin-width-incr':.2,'nose-scale-depth-incr':.2,'*cheek-bones-incr':.3,'*eye-scale-incr':.2, 'measure-waist-circ-decr': .45, 'torso-vshape-incr': .42}), dict(SIDE, comb=(.95, -.3, .05)),
   dict(shirt=(.90, .90, .88), second=(.80, .82, .86), panel=(.16, .22, .42), pattern='sport', number='3', ink=(.16, .22, .42), trousers=(.90, .90, .88), pipe=(.16, .22, .42), shoes=(.95, .95, .94), shoe2=(.16, .22, .42), dirt=0, worn=0, clean=True), FIT),
 'boy': (dict(seed=21, body=body(1, .38, .48, .38, .40, .5, .18, .62, .20), brow=1.1, skin=(.56, .39, .28), details={**fit(0.60), 'head-round':.3,'*eye-scale-incr':.4,'nose-scale-horiz-incr':.2, 'head-invertedtriangular': .40, 'head-fat-decr': .25}), MESSY,
   dict(shirt=(.33, .42, .56), second=(.88, .84, .74), pattern='plain', trousers=(.46, .40, .31), shoe2=(.6, .5, .2)), dict(SPORT['shirt'], legs=SPORT['trousers'])),
 'small': (dict(seed=24, body=body(1, .36, .45, .36, .30, .45, .14, .60, .26), brow=1.0, skin=(.50, .34, .24), details={**fit(0.35), 'head-round':.5,'*eye-scale-incr':.5,'nose-volume-incr':.2, 'head-invertedtriangular': .40}), SHORT,
   dict(shirt=(.66, .27, .19), second=(.86, .72, .32), pattern='stripes', trousers=(.24, .27, .36), shoe2=(.8, .3, .2)), dict(SPORT['shirt'], legs=SPORT['trousers'])),
 'girl': (dict(seed=27, hairlow=.055, body=body(0, .42, .55, .40, .52, .65, .16, .70, .14), brow=.95, skin=(.63, .445, .33), lips=(.60, .33, .30), details={'*lowerarm-muscle-incr':.25, '*upperarm-shoulder-muscle-incr':.2, 'neck-scale-vert-decr':.25, '*upperleg-muscle-incr':.2, '*eye-scale-incr':.2,'head-diamond':.5,'*cheek-bones-incr':.5,'nose-scale-horiz-decr':.15,'chin-prominent-incr':.25,'mouth-scale-horiz-incr':.25}), PONY,
   dict(shirt=(.44, .52, .66), second=(.92, .90, .84), pattern='raglan', trousers=(.22, .23, .27), shoe2=(.75, .35, .45)), dict(SPORT['shirt'], loose=.014, legs=SPORT['trousers'])),
 'sister': (dict(seed=31, chest_hair=True, hairlow=.055, body=body(0, .33, .45, .45, .36, .5, .14, .72, .14), brow=.8, skin=(.61, .43, .32), lips=(.60, .33, .30), details={'*eye-scale-incr':.55,'head-round':.5,'*cheek-volume-incr':.35,'chin-width-decr':.2,'nose-scale-vert-decr':.3, 'head-invertedtriangular': .35}), BRAIDS,
   dict(shirt=(.78, .43, .24), second=(.93, .78, .42), pattern='check', trousers=(.88, .80, .66), shoes=(.45, .30, .22), shoe2=(.45, .30, .22)), dict(skirt=.15, loose=.020)),
 'mother': (dict(seed=34, hairlow=.085, hair=(.10, .085, .078), body=body(0, .68, .42, .62, .42, .5, .12, .72, .16), brow=.95, skin=(.60, .42, .31), lips=(.55, .28, .26), details={'head-oval':.35,'*eye-scale-incr':.35,'nose-scale-horiz-incr':.3,'nose-hump-incr':.2,'mouth-scale-horiz-incr':.2,'chin-width-incr':.2, 'head-invertedtriangular': .40, 'head-fat-decr': .25, 'measure-shoulder-dist-incr': .75}), BUN,
   dict(shirt=(.46, .15, .26), second=(.85, .64, .30), pattern='check', trousers=(.83, .69, .47), shoes=(.35, .22, .17), shoe2=(.35, .22, .17), sleeve=1.35), dict(skirt=.21, loose=.022, sleeve=1.35)),
 'father': (dict(seed=37, body=body(1, .66, .52, .60, .52, .5, .10, .68, .22), brow=1.5, skin=(.50, .34, .245), beard=.42, hair=(.16, .15, .145), details={'head-rectangular':.3,'nose-scale-horiz-incr':.35,'nose-hump-incr':.3,'chin-height-incr':.15, 'head-invertedtriangular': .40, 'head-fat-decr': .25, 'measure-shoulder-dist-incr': .55, 'neck-scale-horiz-decr': .35}), dict(SIDE, length=[.007, .010, .018, .034, .040]),
   dict(shirt=(.72, .72, .66), second=(.40, .46, .52), pattern='check', trousers=(.33, .29, .25), shoes=(.20, .14, .11), shoe2=(.20, .14, .11), sole=(.12, .10, .09), sleeve=1.55), dict(sleeve=1.55, loose=.018)),
 'coach': (dict(seed=41, body=body(1, .70, .60, .58, .58, .55, .08, .70, .22), brow=1.6, skin=(.47, .315, .225), lips=(.41, .245, .21), beard=.62, hair=(.42, .41, .40), details={**fit(0.50), 'head-square':.5,'nose-scale-depth-incr':.4,'nose-scale-horiz-incr':.3,'chin-width-incr':.4,'eyebrows-trans-forward':.6, 'head-invertedtriangular': .40, 'head-fat-decr': .25, 'measure-shoulder-dist-incr': .45, 'measure-waist-circ-decr': .75, 'torso-vshape-incr': .5, 'stomach-tone-incr': .5}), dict(SHORT, length=[.005, .007, .010, .014, .016]),
   dict(shirt=(.88, .89, .87), second=(.15, .24, .40), pattern='plain', trousers=(.17, .20, .30), pipe=(.85, .85, .83), shoe2=(.15, .24, .40), front='COACH', front_size=.045, dirt=.03), dict(SPORT['shirt'], legs=SPORT['trousers'])),
 'uncle': (dict(seed=44, body=body(1, .62, .48, .74, .48, .45, .10, .66, .24), brow=1.4, skin=(.54, .37, .265), lips=(.46, .28, .24), beard=.4, hair=(.07, .06, .055), details={'mouth-scale-horiz-decr':.25,'head-round':.5,'nose-volume-incr':.4,'*cheek-volume-incr':.3, 'head-invertedtriangular': .35, 'measure-shoulder-dist-incr': .45, 'neck-scale-horiz-decr': .35, 'measure-waist-circ-decr': .25}), SHORT,
   dict(shirt=(.62, .70, .74), second=(.30, .38, .46), pattern='check', trousers=(.38, .35, .31), shoes=(.25, .17, .13), shoe2=(.25, .17, .13), sole=(.14, .11, .09)), {}),
 # Two more friends for the full street, and six people who only look on. They are only seen from far away.
 'gopi': (dict(seed=51, body=body(1, .41, .55, .40, .50, .55, .12, .62, .26), brow=1.2, skin=(.47, .32, .225), details={**fit(0.55), 'head-oval':.4,'nose-scale-horiz-incr':.2}), CROP,
   dict(shirt=(.18, .42, .26), second=(.90, .88, .78), pattern='sport', panel=(.90, .88, .78), number='7', trousers=(.30, .29, .30), shoe2=(.7, .7, .2)), FIT),
 'mina': (dict(seed=54, hairlow=.055, body=body(0, .40, .52, .42, .46, .6, .16, .66, .18), brow=.95, skin=(.58, .40, .29), lips=(.58, .32, .29), details={'head-diamond':.3,'*eye-scale-incr':.2}), BRAIDS,
   dict(shirt=(.88, .62, .30), second=(.55, .24, .30), pattern='raglan', trousers=(.24, .30, .40), shoe2=(.4, .6, .75)), dict(SPORT['shirt'], loose=.014, legs=SPORT['trousers'])),
 'grandpa': (dict(seed=57, body=body(1, .92, .40, .44, .44, .45, .10, .68, .22), brow=1.6, skin=(.48, .33, .24), beard=.5, hair=(.74, .73, .71), details={'head-rectangular':.3,'nose-scale-vert-incr':.3}), dict(SHORT, count=700),
   dict(shirt=(.88, .86, .80), second=(.70, .68, .62), pattern='plain', trousers=(.80, .78, .72), shoes=(.30, .20, .14), shoe2=(.30, .20, .14), sleeve=1.55), dict(sleeve=1.55, loose=.022)),
 'aunt': (dict(seed=60, hairlow=.045, hair=(.06, .05, .045), body=body(0, .60, .40, .72, .40, .5, .12, .70, .18), brow=.95, skin=(.55, .385, .285), lips=(.55, .28, .26), details={'head-round':.4}), BUN,
   dict(shirt=(.20, .46, .42), second=(.90, .76, .36), pattern='check', trousers=(.90, .82, .62), shoes=(.35, .22, .17), shoe2=(.35, .22, .17), sleeve=1.35), dict(skirt=.21, loose=.022, sleeve=1.35)),
 'driver': (dict(seed=63, body=body(1, .58, .50, .52, .52, .5, .08, .62, .30), brow=1.6, skin=(.44, .295, .21), beard=.55, details={**fit(.4), 'chin-width-incr':.2}), SIDE,
   dict(shirt=(.62, .52, .34), second=(.40, .34, .24), pattern='plain', trousers=(.35, .30, .26), shoes=(.18, .13, .10), shoe2=(.18, .13, .10)), {}),
 'lady': (dict(seed=66, hairlow=.05, body=body(0, .50, .45, .48, .50, .55, .16, .74, .10), brow=.9, skin=(.62, .44, .33), lips=(.60, .30, .28), details={'head-oval':.4,'*eye-scale-incr':.2}), PONY,
   dict(shirt=(.66, .24, .40), second=(.95, .84, .60), pattern='check', trousers=(.92, .88, .80), shoes=(.45, .30, .22), shoe2=(.45, .30, .22), sleeve=1.35), dict(skirt=.19, loose=.021, sleeve=1.35)),
 'student': (dict(seed=69, body=body(1, .50, .48, .38, .56, .55, .20, .70, .10), brow=1.2, skin=(.62, .44, .325), details={**fit(.3), 'head-oval':.4}), MESSY,
   dict(shirt=(.26, .30, .46), second=(.80, .82, .86), pattern='check', trousers=(.20, .21, .25), shoe2=(.8, .8, .8)), {}),
 'tailor': (dict(seed=72, body=body(1, .72, .40, .56, .44, .45, .12, .70, .18), brow=1.3, skin=(.53, .365, .265), beard=.3, hair=(.24, .23, .22), details={'head-round':.3,'nose-scale-horiz-incr':.3}), dict(SHORT, count=900),
   dict(shirt=(.70, .74, .80), second=(.45, .50, .58), pattern='check', trousers=(.44, .40, .34), shoes=(.24, .16, .12), shoe2=(.24, .16, .12), sleeve=1.55), dict(sleeve=1.55, loose=.02)),
}
def make(who):
    spec, hair, wear, shirt = P_[who]; spec = dict(spec, details={**HEAD, **spec['details']}); t = time.time(); p = Person(dict(spec, tex=2048)); p.skin(); p.eyes(); p.lashes(); p.hair(hair); p.bodyblock(); p.shoes()
    p.shoes_o.modifiers.new('c', 'COLLISION'); p.shoes_o.collision.thickness_outer = .002; p.trousers(shirt.get('legs', {})); p.trousers_o.modifiers.new('c', 'COLLISION'); p.trousers_o.collision.thickness_outer = .002; p.shirt(shirt)
    [o.modifiers.clear() for o in (p.trousers_o, p.shoes_o)]; Game(p, 'out/' + who, wear, wear.get('tex', 1024)).build(); print('DONE', who, round(time.time() - t))
if __name__ == '__main__': make(sys.argv[1])
