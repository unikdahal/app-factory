"""Draws the Hillbrush alphabet: every letter is a skeleton swept by a broad nib, like a sign painter's flat brush.

Usage: python3 alphabet.py ../app/src/main/res/font/hillbrush.ttf   (needs shapely and fonttools)
"""
import re, math, sys
from shapely.geometry import MultiPoint, Polygon
from shapely.ops import unary_union
from shapely import affinity
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
O="M%g 652 C%g 652 %g 48 %g 48 C%g 48 %g 652 %g 652"
def ov(c,r): k=r*1.333; return O%(c,c-k,c-k,c,c+k,c+k,c)
G={
'A':(430,["M0 50 L215 650 L430 50","M80 225 Q215 175 350 225"]),
'B':(330,["M0 50 L0 650 C330 690 330 350 50 360 C400 380 400 10 0 50"]),
'C':(380,["M380 545 C290 700 0 700 0 350 C0 0 290 0 385 150"]),
'D':(385,["M0 50 L0 650 C510 680 510 20 0 50"]),
'E':(310,["M310 650 L0 650 L0 50 L320 50","M0 360 L255 360"]),
'F':(300,["M310 650 L0 650 L0 50","M0 345 L250 345"]),
'G':(405,["M385 555 C290 700 0 700 0 350 C0 0 320 0 400 130 L400 320 L255 320"]),
'H':(380,["M0 50 L0 650","M380 50 L380 650","M0 350 L380 350"]),
'I':(0,["M0 50 L0 650"]),
'J':(230,["M230 650 L230 230 C230 -10 20 10 0 165"]),
'K':(360,["M0 50 L0 650","M345 650 L25 320","M125 415 L370 50"]),
'L':(290,["M0 650 L0 50 L300 50"]),
'M':(500,["M0 50 L45 650 L250 190 L455 650 L500 50"]),
'N':(380,["M0 50 L0 650 L380 50 L380 650"]),
'O':(440,[ov(220,220)]),
'P':(320,["M0 50 L0 650 C410 690 410 260 0 290"]),
'Q':(440,[ov(220,220),"M250 210 L450 0"]),
'R':(350,["M0 50 L0 650 C400 690 400 270 0 300","M130 300 L365 50"]),
'S':(340,["M325 560 C250 700 5 690 5 515 C5 335 345 385 345 190 C345 0 70 10 0 145"]),
'T':(400,["M0 650 L400 650","M200 650 L200 50"]),
'U':(380,["M0 650 L0 265 C0 -25 380 -25 380 265 L380 650"]),
'V':(410,["M0 650 L205 50 L410 650"]),
'W':(590,["M0 650 L140 50 L295 500 L450 50 L590 650"]),
'X':(380,["M0 650 L380 50","M380 650 L0 50"]),
'Y':(390,["M0 650 L195 330 L390 650","M195 330 L195 50"]),
'Z':(370,["M10 650 L360 650 L0 50 L375 50"]),
}
D={
'0':[ov(170,170)],'1':["M45 535 L180 650 L180 50"],
'2':["M10 520 C50 705 335 690 325 490 C315 340 70 200 5 50 L340 50"],
'3':["M25 650 L315 650 L155 400 C380 410 380 20 145 45 C70 52 25 90 0 140"],
'4':["M255 50 L255 650 L0 215 L345 215"],
'5':["M305 650 L45 650 L30 375 C330 470 390 30 130 45 C70 50 25 80 0 130"],
'6':["M275 645 C110 570 0 380 5 215 C15 -10 335 -10 335 205 C335 410 60 410 12 235"],
'7':["M0 650 L335 650 L110 50"],
'8':["M170 370 C-5 390 15 655 170 655 C325 655 345 390 170 370 C-60 345 -45 45 170 45 C385 45 400 345 170 370"],
'9':["M65 55 C230 130 340 320 335 485 C325 710 5 710 5 495 C5 290 280 290 328 465"],
}
for k,v in D.items(): G[k]=(340,v)
P={
'.':(0,["M0 55 L0 56"]),',':(20,["M25 60 L-5 -30"]),'!':(0,["M0 650 L0 260","M0 55 L0 56"]),
'?':(300,["M0 530 C40 700 310 690 300 500 C295 380 145 370 145 230","M145 55 L145 56"]),
"'":(10,["M15 650 L0 520"]),'-':(190,["M0 330 L190 330"]),'–':(280,["M0 330 L280 330"]),'—':(460,["M0 330 L460 330"]),
':':(0,["M0 90 L0 91","M0 420 L0 421"]),';':(20,["M10 420 L10 421","M25 90 L-5 -10"]),
'&':(430,["M420 50 C300 220 80 420 90 530 C100 690 300 680 290 540 C280 400 0 380 0 200 C0 0 330 0 415 330"]),
'/':(260,["M0 0 L260 700"]),'(':(130,["M140 740 C-40 560 -40 140 140 -40"]),')':(130,["M0 740 C180 560 180 140 0 -40"]),
'+':(300,["M0 340 L300 340","M150 190 L150 490"]),'×':(230,["M0 460 L230 230","M230 460 L0 230"]),
'·':(0,["M0 340 L0 341"]),'"':(150,["M15 650 L0 520","M155 650 L140 520"]),
'%':(480,["M400 650 L80 50","M80 640 C-20 640 -20 420 80 420 C180 420 180 640 80 640","M400 280 C300 280 300 60 400 60 C500 60 500 280 400 280"]),
}
P['’']=P["'"];P['‘']=P["'"];P['“']=P['"'];P['”']=P['"']
def sample(d):
    t=re.findall(r'[MLQC]|-?[\d.]+',d);i=0;pts=[];cur=None
    def n():
        nonlocal i; v=float(t[i]); i+=1; return v
    while i<len(t):
        if t[i].isalpha(): c=t[i]; i+=1
        if c in'ML': cur=(n(),n()); pts.append(cur)
        else:
            k=2 if c=='Q' else 3; q=[cur]+[(n(),n()) for _ in range(k)]
            for s in range(1,29):
                u=s/28; r=q
                while len(r)>1: r=[(a[0]+(b[0]-a[0])*u,a[1]+(b[1]-a[1])*u) for a,b in zip(r,r[1:])]
                pts.append(r[0])
            cur=q[-1]
    return pts
def nib(w,t,ang):
    e=[]
    for k in range(20):
        a=2*math.pi*k/20; x=math.copysign(abs(math.cos(a))**.55,math.cos(a))*w/2; y=math.copysign(abs(math.sin(a))**.55,math.sin(a))*t/2
        r=math.radians(ang); e.append((x*math.cos(r)-y*math.sin(r),x*math.sin(r)+y*math.cos(r)))
    return e
def draw(strokes,sc=1.0,w=142,t=74,ang=24):
    parts=[]
    for d in strokes:
        p=[(x*sc,y*sc) for x,y in sample(d)]
        dot=len(p)==2 and abs(p[0][1]-p[1][1])<3 and p[0][0]==p[1][0]
        N=nib(128,112,ang) if dot else nib(w,t,ang)
        if len(p)==1: p=p*2
        for a,b in zip(p,p[1:]): parts.append(MultiPoint([(a[0]+x,a[1]+y) for x,y in N]+[(b[0]+x,b[1]+y) for x,y in N]).convex_hull)
    g=unary_union(parts).buffer(-7).buffer(14).buffer(-7)
    return g.simplify(1.1)
def glyph(shape,dx):
    pen=TTGlyphPen(None)
    if shape is not None:
        for poly in getattr(shape,'geoms',[shape]):
            for ring,cw in [(poly.exterior,True)]+[(r,False) for r in poly.interiors]:
                c=list(ring.coords)[:-1]
                area=sum(a[0]*b[1]-b[0]*a[1] for a,b in zip(c,c[1:]+c[:1]))
                if (area<0)!=cw: c=c[::-1]
                pen.moveTo((round(c[0][0]+dx),round(c[0][1])))
                for q in c[1:]: pen.lineTo((round(q[0]+dx),round(q[1])))
                pen.closePath()
    return pen.glyph()
names=['.notdef','space'];cmap={32:'space',0xA0:'space'};gl={'.notdef':glyph(None,0),'space':glyph(None,0)};adv={'.notdef':(400,0),'space':(235,0)}
ROUND=set('CGOQ');OPEN=set('ATVWXYJ7')
def add(ch,strokes,sc,w,t,name):
    s=draw(strokes,sc,w,t); x0,_,x1,_=s.bounds
    l=26 if ch.upper() in ROUND else 12 if ch.upper() in OPEN else 40
    if ch in D:
        total=490; l=(total-(x1-x0))/2; a=total
    else: a=(x1-x0)+l+(12 if ch.upper() in OPEN|set('LEFKRZ') else 26 if ch.upper() in ROUND|set('DPB') else 40)
    names.append(name); gl[name]=glyph(s,l-x0); adv[name]=(round(a),round(l)); cmap[ord(ch)]=name
for ch,(w_,st) in G.items():
    add(ch,st,1,142,74,'u%04X'%ord(ch))
    if ch.isalpha(): add(ch.lower(),st,.80,128,68,'u%04X'%ord(ch.lower()))
for ch,(w_,st) in P.items(): add(ch,st,1,142,74,'u%04X'%ord(ch))
fb=FontBuilder(1000,isTTF=True); fb.setupGlyphOrder(names); fb.setupCharacterMap(cmap); fb.setupGlyf(gl)
fb.setupHorizontalMetrics(adv); fb.setupHorizontalHeader(ascent=860,descent=-200)
fb.setupNameTable({'familyName':'Hillbrush','styleName':'Regular','uniqueFontIdentifier':'Hillbrush 1','fullName':'Hillbrush','psName':'Hillbrush-Regular','version':'Version 1.0'})
fb.setupOS2(sTypoAscender=860,sTypoDescender=-200,usWinAscent=900,usWinDescent=220,sxHeight=560,sCapHeight=700); fb.setupPost()
# pairs that look too open
KP={('T','a'):-60,('L','T'):-70,('A','V'):-70,('V','A'):-70,('A','T'):-55,('T','A'):-55,('L','Y'):-70,('A','Y'):-60,('Y','A'):-60,('P','A'):-50,('F','A'):-45,('L','V'):-60,('A','W'):-40,('W','A'):-40,('R','T'):-20,('O','V'):-15}
def nm(c): return 'u%04X'%ord(c)
lines=[]
for (a,b),v in KP.items():
    for x in {a,a.lower()}:
        for y in {b,b.lower()}:
            if x.islower() and y.isupper(): continue
            lines.append(f"pos {nm(x)} {nm(y)} {v if x.isupper() and y.isupper() else int(v*.85)};")
from fontTools.feaLib.builder import addOpenTypeFeaturesFromString
addOpenTypeFeaturesFromString(fb.font,"feature kern {\n"+"\n".join(sorted(set(lines)))+"\n} kern;")
fb.save(sys.argv[1])
