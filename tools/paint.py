"""The print shop. All lengths are in points at a 360 point trim."""
import math, random, re, os, sys
from math import sin,cos,pi
from random import uniform as U,choice as pick,randrange as R
import cairocffi as cairo
import numpy as np
random.seed(73)
rng=np.random.default_rng(701)
S=3
ink='241835'
deep='101831'
wine='682436'
red='b63b2e'
pink='ff8652'
gold='ffa638'
light='ffe59a'
paper='fff0c2'
teal='147b78'
jade='71c4a8'
def start(w=360,h=800,s=3):
 global c,surf,S
 S=s
 surf=cairo.ImageSurface(cairo.FORMAT_ARGB32,int(w*s),int(h*s))
 c=cairo.Context(surf);c.scale(s,s);c.set_line_join(1);c.set_line_cap(1)
def save(name,n=5):
 surf.flush()
 a=np.frombuffer(surf.get_data(),np.uint8).reshape(surf.get_height(),-1,4)
 if n:
  b=rng.normal(0,n,(a.shape[0],a.shape[1],1))
  a[:,:,:3]=np.minimum(a[:,:,3:],np.maximum(0,a[:,:,:3]+b))
 surf.mark_dirty();surf.write_to_png('art/'+name+'.png')
def rgb(q):
 if isinstance(q,tuple):return rgb(q[0])[:3]+(q[1],)
 return tuple(int(q[i:i+2],16)/255 for i in (0,2,4))+(1,)
def paint(q):
 if isinstance(q,str) or isinstance(q,tuple):c.set_source_rgba(*rgb(q))
 else:c.set_source(q)
def ramp(x,y,u,v,*colors):
 g=cairo.LinearGradient(x,y,u,v)
 for i,q in enumerate(colors):g.add_color_stop_rgba(i/(len(colors)-1),*rgb(q))
 return g
def sun(x,y,r,*colors):
 g=cairo.RadialGradient(x,y,0,x,y,r)
 for i,q in enumerate(colors):g.add_color_stop_rgba(i/(len(colors)-1),*rgb(q))
 return g
def finish(f,o=None,w=1.25):
 if f:paint(f);c.fill_preserve()
 if o:paint(o);c.set_line_width(w);c.stroke()
 c.new_path()
def line(q,w,*p):
 c.move_to(*p[:2])
 for i in range(2,len(p),2):c.line_to(*p[i:i+2])
 finish(None,q,w)
def poly(f,p,o=None,w=1.25):
 c.move_to(*p[:2])
 for i in range(2,len(p),2):c.line_to(*p[i:i+2])
 c.close_path();finish(f,o,w)
def path(f,p,o=None,w=1.25):
 seq=iter(re.findall('[MLCQZ]|-?[0-9.]+',p))
 for a in seq:
  if a=='Z':c.close_path();continue
  b=[float(next(seq)) for j in range(dict(M=2,L=2,C=6,Q=4)[a])]
  if a=='Q':
   x,y=c.get_current_point();u,v,r,t=b;c.curve_to((x+u*2)/3,(y+v*2)/3,(r+u*2)/3,(t+v*2)/3,r,t)
  else:dict(M=c.move_to,L=c.line_to,C=c.curve_to)[a](*b)
 finish(f,o,w)
def box(x,y,w,h,f,o=None,b=1.25,r=0):
 r=min(w/2,h/2,r)
 if r:
  for i,(u,v) in enumerate([(x+w-r,y+r),(x+w-r,y+h-r),(x+r,y+h-r),(x+r,y+r)]):c.arc(u,v,r,(i-1)*pi/2,i*pi/2)
  c.close_path()
 else:c.rectangle(x,y,w,h)
 finish(f,o,b)
def el(x,y,r,t,f,o=None,b=1.25):
 c.save();c.translate(x,y);c.scale(r,t);c.arc(0,0,1,0,2*pi);c.restore();finish(f,o,b)
def dot(x,y,r,q):el(x,y,r,r,q)
def glow(x,y,r,q,a=.6):
 dot(x,y,r,sun(x,y,r,(q,a),(q,a*.35),(q,0)))
def put(x,y,k=1,rot=0,h=None):
 c.save();c.translate(x,y);c.rotate(rot);c.scale(k,k if h is None else h)
def end():c.restore()
def star(x,y,s,q):
 poly(q,[x,y-s,x+s*.22,y-s*.24,x+.75*s,y,x+.22*s,y+.24*s,x,y+s,x-.22*s,y+.24*s,x-.75*s,y,x-.22*s,y-s*.24])
def leaf(x,y,s,a,f,hi=None):
 put(x,y,s,a)
 path(f,'M0 0 Q-5 -6 0 -14 Q5 -6 0 0')
 if hi:line(hi,.4,0,0,0,-10)
 end()
def bloom(x,y,s,q=gold,r=wine):
 for j in range(7):dot(x+cos(j*.9)*s*.55,y+sin(j*.9)*s*.55,s*.45,q)
 dot(x,y,s*.43,r)
def pat(x,y,w,h,f,o):
 box(x,y,w,h,f)
 for i in range(int(w/h)):
  u=x+(i+.5)*h;v=y+h/2
  poly(o,[u-h*.48,v,u,y+.4,u+h*.48,v,u,y+h-.4])
  dot(u,v,h*.18,f)
def bushes(x,y,k,f,hi):
 for i in range(18):
  a=U(-1.45,1.45);s=U(.55,1.5)*k
  leaf(x+U(-5,5)*k,y+U(-2,2),s,a,pick([f,hi]),(jade,.22))
def cloud(x,y,s,q):
 put(x,y,s)
 path(q,'M-64 0 Q-62 -2 -48 -2 Q-47 -8 -36 -6 C-30 -18 -17 -15 -15 -13 C-10 -33 18 -34 23 -13 Q40 -18 44 -6 Q61 -5 61 -1 Z')
 line(q,1.6,-33,4,41,4);line(q,1,45,4,63,4);line(q,1.7,-15,8,13,8)
 end()
def tree(x,y,k,day):
 put(x,y,k)
 a,b,d=('152437','214957','2e6868') if not day else ('30243a','275050','388078')
 path(a,'M-20 0 Q10 -160 -42 -255 L-31 -247 Q-6 -215 3 -176 L6 -292 L13 -212 Q28 -237 74 -242 L47 -234 Q-8 -207 20 -48 L42 0Z')
 for j in range(120):
  ang=U(-pi,pi);r=U(0,80);xx=r*cos(ang);yy=r*sin(ang)*.73-275
  dot(xx,yy,U(6,24),pick([a,b,b,d]) if j<80 else a)
 for i in range(200):
  x=U(-78,78);y=U(-313,-212)
  leaf(x,y,U(.32,.83),U(-3.14,3.14),pick([b,d,a]))
 end()
def landscape(day):
 start(360,960);c.translate(0,80)
 if day:
  sky=['135887','52b3c7','f6dc9c','ffbc6a','be5744'];moon=light;cl=paper
  m=['719399','366980','204d59','183946'];pools=['e18a54','c56845','792f39','30203a']
 else:
  sky=['0b1131','162854','22577d','60a5b4','efa36b'];moon='fff1b8';cl='507ba1'
  m=['33668b','214667','142c51','111f3b'];pools=['316380','153258','101e3e','090f28']
 box(0,-80,360,620,ramp(0,-80,0,368,*sky))
 for i in range(200):
  x=U(0,360);y=U(-80,220)
  if not day:
   if i%13:dot(x,y,U(.28,.95),(paper,U(.24,.85)))
   else:star(x,y,U(1.4,3.1),light)
 x=246;y=124
 if not day:
  glow(x,y,96,'92eaff',.24)
  for r in [36,45,52,74]:el(x,y,r,r,None,(paper,.13),.45)
  path(moon,'M257 96 C211 99 209 154 247 155 Q268 156 277 135 C248 151 228 113 257 96')
  star(262,113,6,moon);star(272,120,2,moon)
 else:
  glow(x,y,88,'ffe08b');dot(x,y,35,moon)
 for x,y,k in [(-11,88,1.37),(90,165,.7),(320,159,1.5),(204,187,.65),(61,120,.53),(183,78,.36)]:
  cloud(x,y,k,(cl,.62 if day else .38))
 for i in range(3):
  h=164+i*68;pts=[-5,530]
  for u in range(-5,390,38):
   v=h+U(8,65)
   pts+=[u,v]
  poly(m[i],pts+[380,530])
  for j in range(2,len(pts)-2,2):
   x,y=pts[j:j+2]
   if i==0 and y<210:
    poly(('ffeabd' if day else '97c5dc',.85),[x-17,y+17,x,y-5,x+18,y+14,x+2,y+5,x+6,y+14,x-4,y+7])
   if i:
    for z in range(9):
     a=x+z*4.2;b=y+(pts[j+3]-y)*z/9;v=U(6,26)
     poly(m[i],[a-5,b+3,a,b-v,a+6,b+4])
 for i in range(140):
  x=U(0,360);y=U(243,455)
  box(x,y,9,9,m[2])
  poly(m[3],[x-2,y,x+4,y-4,x+12,y])
  if not day and i%3:dot(x+4,y+4,1,light)
 for i in range(55):dot(U(0,360),U(415,485),U(10,28),m[3])
 box(0,480,360,400,ramp(0,480,0,820,*pools))
 for i in range(370):
  x=U(-10,360); y=U(480,880)
  el(x,y,U(3,36),U(.4,5),pick([(ink,.28),(m[2],.22),(deep,.34),('e9b267' if day else '5286a5',.23)]))
 for i in range(165):
  y=U(545,821); x=U(125,237)+U(-18,18)
  el(x,y,U(1,21),U(.25,1.4),(pick([gold,pink,light]),.46*max(0,(823-y)/270)))
 for i in range(44):
  x=U(0,360);y=U(558,860)
  el(x,y,U(4,15),U(.9,2.6),None,(paper,.34),.56)
 for i in range(2):
  put(360*i,0,1-i*2,0,1)
  tree(-36,512,1.2,day)
  for j in range(20):
   x=U(-7,15);y=U(422,541);bushes(x,y,1.45,'173a41','276264')
  for j in range(47):
   x=U(-18,95);y=U(637+1.6*x,905);bushes(x,y,U(.8,2.6),'0a192b','103042')
  for j in range(32):leaf(U(0,38),U(733,874),U(2,4),U(0,1.35),'080f24')
  end()
 if day:
  for i in range(4):
   put(87+17*i,103+U(-6,9),U(.5,1))
   path(None,'M-7 -3 Q-1 -3 0 1 Q3 -4 7 -3',deep,1.5);end()
 save('day' if day else 'night')
if __name__=='__main__':
 landscape(False);landscape(True)
def jar(x,y,s=1):
 put(x,y,s)
 path(ramp(-9,0,10,0,wine,'b95135','f99845','9a3628','582431'),'M-5 -17 C-2 -12 -12 -12 -10 -5 Q-9 1 0 0 Q10 1 10 -7 Q10 -10 5 -13 L5 -17 Z',ink)
 el(0,-17,6,1.7,wine,ink,.9);line(gold,1,-5,-16,4,-16)
 path(None,'M-9 -10 Q0 -6 9 -10',gold,.8);el(-6,-6,1.2,2,light)
 end()
def potplant(x,y,s=1):
 put(x,y,s)
 for j in range(11):
  a=U(-1.1,1.1);dx=sin(a)*U(8,18);dy=-23-cos(a)*U(5,23)
  line('274237',1,0,-15,dx,dy);leaf(dx,dy,U(.6,1.1),a,pick(['275543','87a24f','347554']))
  if j%3==1:bloom(dx,dy-8,U(2,4),pick([pink,gold]))
 poly('a23c29',[-12,-20,12,-20,8,0,-8,0],ink,1.5)
 box(-14,-22,28,5,'e06c38',ink,1.3,1.6);pat(-10,-15,20,5,gold,red)
 end()
def shingle(y,x1,x2,k=1):
 n=round((x2-x1)/(14*k));w=(x2-x1)/n
 for j in range(n):
  x=x1+w*j
  put(x,y+U(-.7,.7),w/14,0,k)
  path(ramp(0,0,0,17,pick(['672538','812734','4f2539']),pick(['9c3533','b04433','813039']),'532234'),'M1 -3 L13 -3 L15 11 Q9 19 -1 11Z',ink,1.3)
  path(None,'M0 10 Q7 16 13 11',pick(['da6b47','b95234','f88a4d']),1.3)
  path('ec7540','M3 0 L5 0 L4 10 L2 8Z')
  if j%3==1:line('ec8a51',.6,10,7,10,1)
  end()
def roof():
 poly('482337',[3,297,45,220,313,220,358,299],ink,3)
 for i in range(6):
  shingle(227+i*12,46-7*i,314+7*i)
 path(ink,'M33 209 Q46 220 75 216 L285 216 Q315 218 327 209 L316 228 L44 228Z')
 for j in range(22):
  x=45+j*12.4
  box(x,215,13,9,red,ink,1.1,2);line(pink,1.2,x+1,216,x+11,216)
  line('754043',1,x+2,218,x+2,223)
 for x in [41,319]:
  dot(x,215,5,ink);dot(x,214,3,gold);star(x,207,5,gold)
 box(4,300,352,13,'5c2430',ink,2,2)
 pat(7,301,346,7,'92352c',gold)
 line(ink,3,9,311,352,311)
 for x in [16,344]:
  el(x,305,9,9,wine,ink,2);bloom(x,305,7,gold,red)
def lantern(x,y):
 glow(x,y,115,'ffa20b',.56)
 box(x-17,y+21,34,6,'612434',ink,1.5,1);box(x-12,y+17,24,6,'a3361e',ink)
 el(x,y-4,14,23,None,'762817',2.8)
 path('ffe48a','M%d %d'%(x,y)+' L%d %d'%(x,y-22))
 put(x,y)
 path(ramp(-12,0,12,0,'fa7925',light,'fffed0',light,'f5841a'),'M-6 -16 Q-6 -6 -10 0 Q-13 11 -6 14 L6 14 Q14 11 10 0 Q6 -7 6 -16Z','a0401b',1)
 path('ffffff','M-1 11 Q-6 7 1 -5 Q7 8 1 11')
 for v in [-18,14]:
  box(-10,v,20,4,'914020',wine,1,2);line(gold,1.3,-7,v,6,v)
 end()
 glow(x,y,45,'ffcf31',.46);glow(x,y,23,'fffc9d',.54)
def house():
 start(360,390);c.translate(0,-190)
 el(180,551,176,13,(deep,.76))
 box(19,294,322,244,'512437',ink,3)
 box(29,303,302,189,sun(184,423,166,'ffca58','f59539','c95a2b','803027'))
 for j in range(440):
  x=U(28,328);y=U(314,484)
  line(pick([(light,.12),(wine,.16)]),U(.2,1),x,y,x+U(1,9),y+U(-1,1))
 for j in range(32):
  x=U(29,330);y=U(319,475)
  box(x,y,U(6,13),U(2,6),('8d3326',.22),None,0,1)
 box(27,468,306,18,'a93c28');pat(27,465,306,9,'a93c28','e4833e')
 box(21,485,318,42,ramp(0,485,0,528,'a24a2a','ef9045','be572d'),ink,1.4)
 for i in range(20):line((wine,.4),.8,35+i*15,485,5+i*18,529)
 for i in range(60):
  x=U(22,320);y=U(488,524);line(('ffe087',.4),U(.3,1.3),x,y,x+U(3,12),y)
 for x in range(11,340,32):
  box(x,528,33,17,pick(['54313b','703839','61313d']),ink,1.7,3)
  line('ae6145',1,x+4,530,x+25,530)
 box(7,523,346,8,'a54c28',ink,2,2)
 line(gold,1.25,11,524,349,524)
 for i in range(3):
  x=113-8*i;y=532+i*10
  box(x,y,360-x*2,12,'482338',ink,1.5,2)
  box(x,y,360-x*2,5,'9a5447',ink,1,1);line('df8450',.9,x+3,y,357-x,y)
 for x in [18,325]:
  box(x,287,17,239,'67252c',ink,2)
  line('b74026',4,x+4,306,x+4,520)
  line('d47333',1,x+11,306,x+11,520)
  for y in [322,338,481,510]:
   box(x-2,y-3,21,6,'b15026',ink,1,1);line(gold,.9,x,y-2,x+17,y-2)
  for y in range(355,476,26):
   star(x+8,y,7,'d76b2c');dot(x+8,y,1.6,gold)
 # Door, window, pale wall markings
 box(235,338,74,148,wine,ink,2.1,3)
 box(239,344,66,141,'593025',gold,1.3)
 box(244,349,56,136,'42202a',ink)
 for x in [250,261,272,283,294]:
  box(x-5,350,11,134,'85402c' if x%2 else '71342b',ink,.65)
 for y in [361,464]:box(243,y,58,7,'492330',ink,1)
 for x in [250,293]:
  for y in [365,467]:dot(x,y,1.5,gold)
 el(288,419,3.6,4,None,light,1.4)
 box(232,482,80,5,'9b4730',ink,1)
 box(67,329,79,67,'793223',ink,2,2)
 box(72,334,69,55,ramp(0,331,0,386,'14254d','42758e'),'e88132',1.4)
 poly('162343',[72,378,87,357,99,370,119,351,141,369,141,389,72,389])
 for j in range(11):dot(U(75,138),U(337,358),.6,paper)
 for j in range(4):dot(80+j*16,377+sin(j*3)*3,1.1,gold)
 for x in [86,105,124]:box(x,334,3,55,'422238')
 box(72,357,69,3,'361c31')
 box(62,389,89,6,'933927',ink,1.3,1)
 for x in [48,147]:
  box(x,331,18,58,'23615a',ink,1.4)
  for y in range(334,387,7):box(x+2,y,14,4,'164449',ink,.65);line('55a481',.75,x+3,y,x+14,y)
 # Brass shelf and oil lamp
 box(169,363,56,5,'823a25',ink,1.4,1)
 for x in [174,212]:poly('67222a',[x,368,x+8,368,x,377],ink,1)
 for x,s in [(178,.76),(194,1.1),(213,.87)]:jar(x,363,s)
 for x in (49,289):
  for i in range(4):path(None,'M%d 314 q'.replace(' q','')%x+' Q%d 336 %d 316'%(x+12,x+29),wine,1)
 box(35,310,289,16,ramp(0,310,0,326,('3a1626',.73),('702220',0)))
 roof()
 for i in range(5):
  for j in range(19):
   u=j/18;y=313+12*sin(u*pi);x=33+i*58+u*58
   if j%4==2:leaf(x,y,.78,pi+.45,'336649')
   dot(x,y,2.8,'822429');dot(x,y-1,2.45,pick([gold,'fa8718','ffcb36']))
   if j%6==3:bloom(x,y+2,4,'ef581d',gold)
 # Woven rug, low stove, pot and lamp
 poly('8f2829',[64,492,229,492,246,521,47,521],ink,.8)
 for i in range(2):pat(63-i*8,494+i*19,165+16*i,5,'164448','e58832')
 for x in range(74,226,15):
  star(x,506,7,'eb8b32');star(x,506,3,wine)
 for d in [-1,1]:
  for i in range(10):
   u=147+d*(84+i*1.4);v=493+i*3;line(gold,1,u,v,u+d*6,v)
 box(173,433,45,55,'773023',ink,1.8,1)
 box(179,438,33,41,'9c4226',ink,1)
 star(196,458,15,gold);star(196,458,9,red)
 box(170,431,51,6,'9c3d21',ink,1.4,1)
 lantern(195,409)
 for i in range(2):
  jar(308-i*15,491+i*3,1.66-1*i)
 potplant(22,533,1.22);potplant(333,539,.96);jar(41,542,.93)
 for side in [7,354]:bushes(side,563,1.3,'133642','215349')
 save('house')
if __name__=='__main__':house()
# Six expressions for the family and the neighbourhood. All share the same neck and wrist anchors.
skin=['d77342','e08b50','ad5435','cc6735','d5733a','a8492e','d87e53','bf5334','a44c32']
cheek=['ffac68','ffbb73','f08850','f69756','f19b57','ee8957','ffb279','f69552','e5844c']
hair=['261729','211529','ece2b8','2b182b','251729','211931','eee0b7','442036','351c2d']
cloth=['b63133','157979','8e2d34','20537b','b94529','b57419','277268','843956','40528c']
def face(who,mood=0):
 a=skin[who];b=cheek[who];d=hair[who];mom=who==0;old=who==2
 if mom or who in (4,6):
  el(-5,1,21,24,ink,deep)
  dot(-18,7,10,ink)
  for i in range(4):bloom(-20,-3+i*3,2.8,gold)
 if old:el(0,3,21,19,d,ink)
 else:el(0,-5,20,19,d,ink)
 for x in [-17,17]:
  el(x,3,4,5.8,a,ink,1.35);el(x,4,1.8,2.6,'973e31')
  if mom or who in (4,6):el(x,10,2.6,3.4,gold,ink,.95);dot(x,9,1,light)
 path(ramp(-15,0,16,0,a,b,b,a),'M-17 -6 Q-16 -20 0 -20 Q17 -18 17 -6 L16 6 C16 13 6 21 0 21 C-6 21 -16 14 -16 6Z',ink,1.6)
 if old:
  path(d,'M-19 0 Q-23 -20 -6 -22 Q-4 -8 -15 -6 L-17 3Z M19 0 Q22 -21 4 -21 Q5 -8 15 -6 L16 4Z',ink,1.25)
  path('7e2931','M-21 -14 L-23 -24 L-6 -29 L18 -26 L21 -13Z',ink,1.4)
  pat(-21,-23,42,8,wine,'f59946')
  for y in [-10,-7]:line(a,.7,-6,y,7,y)
 elif mom or who in (4,6):
  path(d,'M-18 3 C-25 -22 -6 -27 2 -22 Q25 -22 17 4 Q16 -8 2 -15 Q-3 -8 -14 -7Z',ink,1)
  path(None,'M-17 -7 Q-8 -11 -4 -17 M7 -18 Q15 -14 16 -10','663443',1.5)
 else:
  path(d,'M-18 3 Q-24 -7 -18 -14 Q-24 -17 -15 -18 Q-12 -26 -3 -22 Q1 -27 9 -22 Q20 -22 20 -12 L24 -10 L18 -6 L16 4 Q13 -8 11 -11 Q6 -6 -6 -6 L-3 -10 Q-12 -6 -14 -8Z',ink,1)
  path(None,'M-14 -14 Q-8 -14 -6 -19 M-5 -13 Q3 -13 7 -18 M10 -18 Q14 -17 15 -14','563143',1.6)
 if who==5:
  path(teal,'M-20 -9 L-17 -23 Q-3 -33 17 -24 L22 -11 Q-4 -16 -20 -9Z',ink,1.5)
  path('d58824','M-26 -9 Q-15 -16 19 -14 L21 -11 Q-5 -10 -26 -6Z',ink,1.4)
  star(-3,-20,5,light)
 if who==6:
  el(21,-15,8,9,d,ink,1.2)
  path('277268','M-23 -5 Q-21 -29 1 -26 Q17 -27 20 -10 Q3 -22 -23 -5Z',ink,1.5)
  path(None,'M-22 -9 Q-2 -24 18 -13',gold,1.6)
  dot(0,-7,2,red)
 if who==7:
  for i in range(8):
   x=-18+i*5
   el(x,-13-7*sin(i*.45),6,7,d,ink,.85)
   el(x+1,-14-7*sin(i*.45),2,3,'683142')
 if who==8:
  path(b,'M-16 -5 Q-20 -21 -3 -22 Q13 -24 16 -6 Q1 -4 -16 -5',None)
  path('321928','M-12 12 Q0 4 12 12 L7 13 L0 11 L-7 14Z',ink,.9)
  path(None,'M-7 -14 Q-1 -16 7 -14','c16441',1.1)
 for j in [-1,1]:
  put(7*j,2,j,0,1)
  el(3,5,4,2.3,('c3402a',.5))
  if mood in (1,5):
   k=4 if mood==5 else -4
   path(None,'M-3 0 Q0 %s 4 0'%k,ink,1.8)
  else:
   el(0,0,2.15,3.05,ink);dot(-.55,-1,.86,paper)
   if mom:line(ink,1.1,-1,-2,2,-2,3,-3)
  lift=[0,0,3,-2,1,0][mood]
  path(None,'M-4 %s Q0 -6 4 -4'%(-4+lift),ink,1.7)
  if old:el(0,0,6.6,6.2,None,ink,1.1)
  end()
 if old:line(ink,1,-1,2,1,2)
 path(None,'M0 4 L-1 7 L1 7','993d29',1)
 if mood==1:path('872632','M-5 10 Q0 12 5 10 Q1 18 -5 10',wine,.8)
 else:path(None,'M-4 12 Q0 %s 4 12'%([15,15,11,8,9,13][mood]),wine,1.3)
 if old:path(d,'M0 8 C-5 6 -8 15 -13 11 Q-11 17 0 11 Q13 17 13 10 C7 15 4 6 0 8Z',wine,.9)
def body(w):
 a=cloth[w];b=skin[w];m=w in (0,4,6)
 box(-6,-7,12,15,b,ink,1.4)
 # trousers and sandals
 for j in [-1,1]:
  put(0,0,j,0,1)
  path(b,'M5 43 L17 43 L16 67 Q26 74 17 75 L6 75Z',ink,1.5)
  path('293250','M-1 39 L20 39 L18 65 L4 65Z',ink,1.45)
  line('456582',1,13,49,14,60)
  if w!=1:box(5,70,17,6,ink,ink,1,3);line(gold,1.2,6,73,21,73)
  end()
 path(ramp(-22,0,23,0,wine,a,a,a,wine) if m or w==2 else a,'M-7 0 Q-16 1 -19 6 L-16 22 L-20 46 Q0 51 20 46 L16 23 L20 6 Q15 0 7 0 Q1 16 -7 0Z',ink,1.7)
 if m:
  path(a,'M-16 27 Q0 21 17 24 L23 69 Q9 74 -23 70Z',ink,1.5)
  path('ec7338' if w!=6 else '217c74','M-17 28 L-22 65 L20 65 L17 24Z',wine,1)
  for x in [-14,-7,0,7,14]:line('b32c29',1.5,x,34,x*1.32,64)
  pat(-21,60,42,7,'802431',gold)
  path('b22631','M11 1 Q5 19 -17 26 L-16 36 Q1 32 18 9Z',wine,1.3)
  path(None,'M13 3 Q4 21 -15 28',gold,2);path(None,'M15 6 Q4 23 -15 31',light,.86)
  path(None,'M-7 0 Q-1 27 9 1',gold,1.4);dot(0,13,2,gold)
 else:
  for y in [12,20,28,36]:dot(0,y,1.3,gold)
  path('f4bd65','M-7 0 L0 6 L-5 11 L-10 2 Z M7 0 L0 6 L5 11 L10 2Z',wine,.95)
  pat(-18,38,36,6,wine if w==2 else '0a3d49',gold)
def portraits():
 start(384,len(skin)*72,3)
 for w in range(len(skin)):
  for i in range(6):
   put(32+i*64,36+w*72);face(w,i);end()
 save('faces',3)
 start(len(skin)*64,96)
 for w in range(len(skin)):
  put(32+w*64,10);body(w);end()
 save('bodies',3)
def bed(sleep):
 start(160,114);c.translate(-32,-384)
 el(112,486,78,6,(wine,.64))
 for x in [43,171]:
  box(x,421,8,66,'873724',ink,1.55,2);dot(x+4,421,6,ink);dot(x+4,420,4,'bb5225')
  for y in [427,471,479]:box(x-1,y,10,3,gold,wine,.9,1)
 box(47,436,130,25,light,ink,1.6,6);box(45,455,132,11,'7c2e24',ink,2,2)
 pat(49,457,124,7,'a94a2a','e48a36')
 el(73,432,26,10,paper,wine)
 if sleep:
  put(68,420,.85,-.6);face(0,5 if sleep==1 else 1);end()
  put(116,431,.64,-.37);face(1,5);end()
 path('a4292a','M49 445 Q60 431 83 428 Q96 427 104 443 Q120 444 130 429 Q151 422 168 435 Q177 444 173 468 Q134 477 95 467 Q59 466 49 459Z',ink,1.9)
 path('dc4928','M54 446 Q81 426 96 439 Q113 454 134 431 Q160 427 170 441 L171 451 Q133 459 50 452Z')
 for x in range(63,169,19):bloom(x,448+sin(x)*3,4.2,light,wine)
 path(None,'M54 455 Q119 467 170 459',gold,2)
 path(None,'M59 459 Q126 471 170 463',gold,1)
 save('bed'+str(sleep),4)
def props():
 start(72,56)
 el(36,50,26,5,(deep,.5))
 for x in [10,62]:el(x,26,7,7,None,ink,4);el(x,26,7,7,None,gold,1.7)
 path(ramp(9,0,60,0,'42233c','f79832','ffd165','b6551c','592038'),'M12 14 L60 14 L58 38 Q57 52 22 47 Q13 45 13 39Z',ink,2)
 path(None,'M14 33 Q32 42 58 33',wine,2)
 path(None,'M15 35 Q34 44 57 35',gold,1)
 el(36,15,26,8,light,ink,2);el(36,15,22,5,'4a2130');el(36,16,17,3,'873929');star(21,24,6,paper)
 save('pot')
 start(100,76)
 el(50,68,48,6,(deep,.52))
 box(13,9,74,32,'275d59',ink,2,5);box(18,14,64,24,'103445',jade,1,3)
 box(9,32,82,35,'15625e',ink,2,3);box(9,30,82,9,ink,ink,1.6,3)
 for i in range(6):
  el(26+i*9,33,9,2,gold,wine,1)
 box(10,38,80,4,'efa33e',ink)
 for x in [15,78]:box(x,41,7,26,gold,wine,1)
 el(50,52,11,11,red,gold,1.7);star(50,52,9,gold);dot(50,52,2,light)
 save('tin')
if __name__=='__main__':
 portraits();props()
 for i in range(3):bed(i)
