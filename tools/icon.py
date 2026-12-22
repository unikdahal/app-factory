from paint import *
start(128,128,4)
box(0,0,128,128,ramp(0,0,0,128,'131938','295378','12233e'))
glow(61,65,64,'ff8929',.79)
for x,y in [(14,36),(30,19),(74,14),(113,37)]:star(x,y,3,light)
for x,y,w in [(13,73,102),(23,51,81),(38,34,52)]:
 box(x,y,w,27,'ad4527',ink,2);box(x+4,y,w-8,25,'f88b29')
 for a in [x+10,x+w-11]:
  box(a-4,y+5,9,15,light,wine,1.5,4);line(wine,1,a,y+5,a,y+19)
 poly(red,[x-8,y+2,x+6,y-12,x+w-6,y-12,x+w+8,y+2],ink,2);line(gold,2,x-5,y+1,x+w+4,y+1)
box(30,63,68,46,gold,ink,3,2)
poly('b33121',[21,67,36,48,92,48,107,67],ink,3)
pat(24,63,80,7,red,light)
for x,y,w,k in [(52,88,0,.57),(76,93,1,.46)]:
 put(x,y,k);put(0,20);body(w);end();face(w,1);end()
box(13,108,102,27,'0d1c35');box(18,104,92,7,'833520',ink,2,2);line(gold,2,22,105,106,105)
save('icon',2)
