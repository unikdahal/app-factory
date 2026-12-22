from paint import *
from paint import __dict__ as ctx
def kettle():
 start(164,132)
 path('ba5931','M100 51 Q123 48 139 28 L155 36 Q152 74 112 94Z',ink,3)
 path(gold,'M106 62 Q135 52 141 33 L146 36 Q139 60 109 68Z')
 el(147,33,13,5,ink,gold,2)
 path(None,'M39 49 C2 35 2 111 42 107',ink,14)
 path(None,'M39 49 C2 35 2 111 42 107','8c3c2d',7)
 path(ramp(20,0,121,0,'703035','eb7028','ffcf61','f09b36','ad4323','7d2623'),'M45 28 C31 47 24 94 33 108 C45 127 108 126 119 106 Q126 79 99 28 Z',ink,2.6)
 path('0f6d63','M30 80 Q62 93 117 79 L121 97 Q84 109 30 99Z',ink,1.7)
 for i in range(8):star(35+i*11.5,90+4*sin(i*.46),5.5,light)
 path(None,'M35 106 Q72 118 114 105',wine,2)
 el(73,28,31,8,'e68a34',ink,2.2)
 path('dd6428','M42 27 Q74 -4 104 27Z',ink,2);line(gold,2,49,24,93,24)
 el(73,11,9,7,ink);el(73,9,4,2,'b64d2c')
 star(53,49,9,paper);star(44,60,4,paper)
 save('kettle',3)
def goat():
 start(152,120)
 # shaggy coat
 path(paper,'M42 61 Q9 62 7 40 Q29 40 42 61',ink,2)
 for x in [35,45,83,94]:
  poly('#'.strip('#') or ('bd8157' if x in [45,94] else 'ffdb8d'),[x-6,72,x+8,72,x+6,111,x-4,111],ink,1.8)
  box(x-5,105,15,9,ink,None,1,2)
 path('fff1bc','M19 67 Q20 44 42 47 L76 49 Q98 40 97 27 L122 34 L107 75 Q100 96 68 88 L46 88 Q23 95 19 67',ink,2)
 path('cc8546','M28 52 Q37 45 48 49 C44 60 58 63 46 69 Q29 75 28 52')
 for x,y,r in [(55,77,4),(35,79,2.5),(68,55,3)]:dot(x,y,r,'cc8546')
 path(None,'M90 46 Q95 56 113 54',ink,8)
 path(None,'M90 46 Q95 56 113 54',red,5)
 for j in range(7):bloom(94+2*j,48+6*sin(j*.42),3.5,gold,red)
 dot(102,63,5,ink);dot(102,62,4,gold);line(wine,1,102,64,102,66)
 for x in [104,119]:
  put(x,24)
  path('ad6539','M-5 1 Q-1 -17 -13 -21 Q5 -20 6 1Z',ink,1.7)
  end()
 path('e6a764','M111 23 Q131 12 148 24 Q145 39 119 38',ink,2)
 path('fee6a6','M98 31 C96 11 123 11 129 29 L139 47 Q144 59 129 59 L119 70 L116 57 Q95 47 98 31',ink,2)
 path('d9984d','M101 25 Q90 16 76 34 Q84 47 103 33Z',ink,2)
 path('99362a','M99 28 Q90 25 81 33 Q89 39 99 28')
 el(113,34,7,8,paper,'9d532e',1);dot(116,34,4,ink);dot(117,32,1.4,paper)
 el(135,46,4,3,ink);line(ink,1.55,122,50,128,53,137,52)
 save('goat',3)
def stall():
 start(336,300)
 for x in [70,266]:
  el(x,258,40,40,ink);el(x,258,34,34,red,gold,2);el(x,258,27,27,ink,gold,1)
  for j in range(12):line('db893f',2,x,y:=258,x+27*cos(pi*j/6),y+27*sin(pi*j/6))
  dot(x,258,7,gold);dot(x,258,4,wine)
 for x in [36,286]:
  box(x,39,14,159,'6d2826',ink,2,1);line(pink,1.6,x+4,44,x+4,182)
  for y in [82,157]:box(x-2,y,18,6,gold,ink)
 box(24,177,288,83,'116b69',ink,2,4)
 box(34,192,268,55,'11494e',gold,1.6,3)
 pat(33,248,270,9,'9e3029',gold)
 for x in [72,264]:
  for j in [-1,1]:
   for i in range(3):leaf(x+j*(9+5*i),218+(i-1)*3,1,j*(1+i*.57),jade)
  bloom(x,219,13,gold,red)
 # Painted cup
 el(168,234,35,3,gold);el(186,216,9,8,None,paper,3)
 path('fcd589','M147 209 L189 209 Q188 233 168 232 Q149 232 147 209',ink,1.4)
 el(168,209,21,4,wine,paper,1.6);star(167,221,8,red)
 for x in [160,168,176]:path(None,'M%d 204 q'.replace(' q','')%x+' Q%d 202 %d 196'%(x-5,x),light,1.2)
 box(10,172,316,15,'bd4c27',ink,2,4);line(gold,2,15,175,318,175)
 jar(64,172,1.6);jar(91,172,1.1)
 for x in [239,258,277]:
  poly('fff0b1',[x-9,151,x+9,151,x+6,172,x-6,172],ink)
  box(x-6,158,12,10,'c75920',None,0,1)
 for j in range(12):
  x=5+j*27;u=30+23*j;f=red if j%2==0 else 'ffce74'
  poly(f,[u,14,u+23,14,x+27,56,x,56],ink,1.7)
  put(x,55)
  path(f,'M0 -1 L27 -1 Q28 18 14 17 Q0 17 0 -1',ink,1.5)
  path(None,'M2 4 Q13 22 25 4',gold if j%2==0 else wine,1.3)
  end()
 box(24,7,287,11,wine,ink,1.6,3);pat(27,8,282,8,'943126',gold)
 save('cart')
def objects():
 start(480,80)
 # Objects, shown in pairs
 for i in [0,1]:
  put(8+23*i,20+14*i,.85)
  path('354766','M6 0 L29 0 Q33 12 48 13 Q63 14 58 31 L5 31Z',ink,2)
  box(4,27,55,7,'edb674',ink,1.6,3)
  path(None,'M9 7 Q17 12 27 6',gold,2)
  for j in range(3):line(paper,2,29+j*4,9+j*2,25+j*4,16+j*2)
  end()
 box(105,14,30,18,'f1a85e',ink,2,2);box(99,23,42,49,'a2362b',ink,2,7)
 box(108,6,24,11,teal,ink,2,2);box(100,34,40,28,paper,ink);leaf(117,58,1.6,.4,teal);leaf(118,58,1.2,-.56,teal)
 box(174,8,52,65,paper,ink,2,3)
 for i in range(5):line(wine,1.8,181,19+i*7,206+i%3*6,19+i*7)
 el(209,58,9,9,red,wine);star(209,58,7,gold)
 for i in range(3):leaf(266+i*6,66,4,-.5+i*.53,['41845c','1f7953','699534'][i],jade)
 poly(red,[360,5,390,28,360,67,330,28],ink,2)
 poly(gold,[360,5,390,28,360,28]);poly(teal,[360,67,330,28,360,28])
 line(ink,1.4,360,5,360,67);path(None,'M330 28 Q359 20 390 28',paper,1.5)
 for i in range(3):shingle(20+i*11,411,469)
 save('objects')
def valley():
 start(480,920)
 box(0,0,480,920,ramp(0,0,0,800,'09112b','192550','3b5077','192f55','0d1936','080f21'))
 for j in range(244):dot(U(0,480),U(0,319),U(.15,1.1),paper)
 glow(324,187,65,light,.25);dot(324,187,23,light)
 for i in range(3):
  pts=[]
  for j in range(13):
   x=j*40;y=U(227,283)+i*49
   pts.extend((x,y))
  poly(['506a8e','27496b','1f3557'][i],pts+[490,480,0,480])
  if i==0:
   for x,y in zip(pts[0::2],pts[1::2]):
    if y<263:poly('a1b9bf',[x-19,y+19,x,y-6,x+24,y+16,x+2,y+6,x+8,y+16,x-8,y+9])
 path(ramp(0,300,0,800,'5382a0','153155','0e213e'),'M216 369 Q466 390 320 437 Q144 493 272 558 Q544 677 204 818 L62 815 Q470 692 204 566 Q105 475 288 434 Q444 399 216 369')
 for j in range(165):
  y=U(370,780);x=U(0,480);el(x,y,U(4,20),U(.3,1.1),('a7d4cc',.16))
 for side in range(2):
  put(side*480,0,1-2*side,0,1)
  for j in range(12):
   x=U(-20,90);y=U(362,721)
   el(x,y,130,39,pick(['112440','142545','172c4d']))
  for j in range(90):
   x=U(0,200);y=U(358,721)
   if abs(x-200)<65 and abs(y-470)<65:continue
   put(x,y,U(.23,.82))
   if j%2:
    poly(deep,[-6,0,0,-30,6,0]);poly('101f3a',[-8,-6,0,-30,7,-6])
   else:
    box(0,0,29,24,'10172f','42607d',.85)
    poly('372441',[-3,0,8,-9,24,-9,32,0],'6b5767',1)
    for i in [4,20]:box(i,6,4,6,'46607b')
   end()
  end()
 el(232,493,118,34,'11203a')
 for x,y,s in [(80,214,1),(424,271,.8),(156,171,.43)]:cloud(x,y,s,('bbd4d9',.26))
 save('valley')
if __name__=='__main__':kettle();goat();stall();objects();valley()
