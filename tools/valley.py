"""Paint a continuous valley, from snow to the bridge below the house."""
from paint import *

def pine(x,y,s,front=False):
 put(x,y,s)
 base='080f26' if front else '0e2138'
 top='14283d' if front else '183550'
 box(-1,0,2,-20,base)
 for i in range(4):
  b=-4-i*5;w=8-i*1.4
  poly(base,[-w,b,0,b-14,w,b,0,b-2])
  poly(top,[-w,b,0,b-14,-1,b-4])
 end()

def house(x,y,k,roof):
 put(x,y,k)
 el(0,0,18,3.7,('06132a',.52))
 box(-12,-20,24,20,'223757','0c1a35',1)
 box(-12,-17,18,17,'10223b')
 for i in (-10,-4,2,8):box(i,-15,3,5,'6b879a' if i!=2 else '405977')
 box(-3,-7,6,7,'07122b')
 poly(roof,[-16,-18,-10,-26,8,-26,16,-18],'0a1834',1)
 poly(('ffecdc',.16),[8,-26,16,-18,6,-18,3,-26])
 line('74849e',.8,-16,-18,16,-18)
 line('617e92',.8,-13,-8,13,-8)
 end()

def river(y):
 # Width and center on each scan line.
 t=max(0,(y-340)/500)
 return 239+sin(3.9-11.5*t)*(40+133*t),3+53*t

def paint_valley():
 start(480,920)
 box(0,0,480,920,ramp(0,42,0,720,'071029','192e57','648ca2','223759','0e1a36','060d21'))
 for _ in range(260):
  x,y=U(0,480),U(0,280)
  dot(x,y,U(.3,1.0),paper)
 for x,y in [(124,189),(154,122),(204,186),(395,133)]:star(x,y,3.2,paper)
 put(60,60)
 moon='fff1b8'
 glow(246,124,96,'92eaff',.24)
 path(moon,'M257 96 C211 99 209 154 247 155 Q268 156 277 135 C248 151 228 113 257 96')
 star(262,113,6,moon);star(272,120,2,moon)
 end()
 for x,y,s in [(80,214,1),(391,232,.72),(156,171,.43),(345,200,.46)]:cloud(x,y,s,('bbd4d9',.26))
 for x,y,s in [(80,248,1.4),(155,230,1),(294,242,1.2),(388,225,1),(222,210,1.35)]:
  put(x,y,s)
  poly('405b83',[-126,94,-29,22,0,0,22,23,38,30,110,98])
  poly('2c4469',[0,0,-4,25,8,36,2,43,32,72,60,89,110,98,38,30,22,23])
  poly('a6c9d1',[-46,35,-29,22,0,0,24,25,38,30,48,40,12,25,1,10,7,27,-9,14,-30,35,-20,21])
  poly('e2ddcc',[0,0,23,24,5,14,1,8,-7,10])
  end()
 for j in range(3):
  pts=[]
  for x in range(0,501,10):
   y=265+j*28+56*sin(x*.009-0.4*j)+U(-6,6)
   pts.extend([x,y])
  poly(['365677','244867','1f3758'][j],pts+[500,430,0,430])
 box(0,347,480,573,ramp(0,347,0,840,'1f3758','152e49','11243e','09122c','09132a'))
 for i in range(32):
  x=pick([0,480]);y=U(361,781)
  el(x,y,U(90,190),U(21,58),pick(['152742','112743','142b45','10213d']))
 for i in range(11):
  y=i*38+380
  path(None,f'M0 {y} Q90 {y-43} 180 {y}',('669399',.15),1.1)
  path(None,f'M480 {y+9} Q420 {y-13} 280 {y+7}',('669399',.15),1.1)
 left=[];right=[]
 for y in range(345,918,2):
  x,r=river(y)
  left.extend([x-r,y]);right[:0]=[x+r,y]
 poly(ramp(0,344,0,886,'6e9bb1','38728a','1e4f73','152f52','0c203c'),left+right)
 for side in [left,right]:line(('a3bcc2',.35),.9,*side)
 for j in range(390):
  y=U(345,886);x,r=river(y)
  el(x+U(-.89,.89)*r,y,U(1,r*.35),U(.22,.8),('a7d4cc',U(.08,.31)))
 y=664
 x,r=river(y)
 put(x,y)
 for a in [-1,1]:
  box(a*45-4,-7,8,21,'122439')
  line('7b8493',1,a*45-4,-8,a*45+4,-8)
 for dy in [-10,0,6]:
  path(None,f'M-73 {dy+4} Q0 {dy-18} 73 {dy+4}','0b182a',1.7 if dy<0 else 6)
  path(None,f'M-73 {dy+2} Q0 {dy-20} 73 {dy+2}','6b7889',1.2)
 for j in range(-7,8):
  v=(j/7)**2*11
  line('102336',2,j*10,-18+v,j*10,-6+v)
 end()
 homes=[]
 for j in range(580):
  y=U(351,799);x=U(21,460);rx,r=river(y)
  if abs(x-rx)<r+20 or abs(x-240)<105 and abs(y-526)<48:continue
  if abs(y-664)<22 and abs(x-rx)<100:continue
  if any(abs(x-u)<20 and abs(y-v)<17 for u,v in homes):continue
  homes.append((x,y))
 for x,y in sorted(homes,key=lambda p:p[1]):
  k=(.26+.0022*(y-351))*U(.66,1.11)
  if R(4)==0:house(x,y,k,pick(['3d425b','443952','34425e']))
  else:pine(x,y,k)
 for x,y,r in [(246,554,89),(174,539,59),(296,519,49)]:
  el(x,y,r,17,'11233c')
  el(x,y-4,r-2,13,'213451')
 path(None,'M117 540 Q169 525 219 551 Q242 565 278 552 Q328 538 341 512','576075',4.5)
 for j in range(30):
  x=U(0,104);y=U(812,910)
  pine(x,y,U(1,4),True);pine(480-x,y+U(-15,20),U(1,4),True)
 save('valley',4)
if __name__=='__main__':paint_valley()
