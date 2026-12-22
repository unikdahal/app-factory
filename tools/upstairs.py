from paint import *
start(360,282)
box(19,94,322,188,'512437',ink,3)
box(29,96,302,169,ramp(0,100,0,265,'8b3328','ffb941','d85f2c'))
for x in range(48,320,67):
 box(x,131,59,76,'a73523',ink,2,4)
 box(x+4,135,51,68,ramp(0,134,0,202,'1e2c58','307399'),gold,1.35)
 for i in range(9):dot(U(x+6,x+50),U(137,194),.96,paper)
 poly('152341',[x+4,189,x+21,168,x+33,176,x+42,159,x+55,175,x+55,202,x+4,202])
 for i in range(3):line(ink,3,x+12+17*i,135,x+12+17*i,203)
 box(x+3,153,52,4,ink);box(x-4,199,66,7,'992c21',ink,1.6,2)
for x in (17,325):
 box(x,85,18,183,'883126',ink,2,2)
 for y in [116,240]:box(x-2,y,22,6,gold,ink)
 for v in range(130,240,19):star(x+9,v,7,gold)
for x in [29,109,189,269]:
 for j in range(21):
  u=x+j*3.55;v=105+sin(j*.157)*22
  dot(u,v,3.6,red);dot(u,v-1,2.45,gold)
  if j%5==2:bloom(u,v+3,4,'ffdf53',red)
box(28,232,304,31,'d97838')
for x in (50,197):
 box(x,208,112,47,'8e351f',ink,1.8,3);box(x+4,213,105,33,'ffe493',ink,1.4,2)
 el(x+28,214,22,8,paper,wine)
 box(x+46,213,63,33,teal,ink,1.25,2)
 pat(x+53,229,54,9,teal,light)
 for j in range(3):star(x+62+j*17,221,6,gold)
 for i in [x+4,x+100]:box(i,251,6,11,'7e3024',ink)
lantern(180,207)
box(13,261,334,18,wine,ink,2,1)
pat(16,265,329,10,red,gold)
put(0,-204);roof();end()
save('upstairs')
