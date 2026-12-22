"""Original instrument tones, foley and rain made from sine partials and noise."""
import numpy as np, wave
r=np.random.default_rng(7)
rate=22050
def clock(d):return np.arange(round(d*rate))/rate
def write(name,data):
 with wave.open('sound/'+name+'.wav','w') as f:
  f.setnchannels(1);f.setsampwidth(2);f.setframerate(rate)
  f.writeframes((np.clip(data,-1,1)*26000).astype('<i2').tobytes())
def ping(f,d):
 t=clock(d)
 return sum(np.sin(t*6.283185*f*p)*np.exp(-t*(a/d))*.24 for p,a in [(1,5),(2.01,9),(3.996,15)])*np.minimum(t*800,1)
for name,hz in [('tap',404),('ting',1350),('tock',225),('shut',126),('pick',587),('clink',1740)]:write(name,ping(hz,.19 if hz<500 else .48))
for name,notes in [('open',[293,440,587]),('camera',[587,733,880,1174]),('win',[440,587,660,880,1174,1318,1174]),('sell',[880,1174,880])]:
 t=clock(1+len(notes)*.15);out=t*0
 for i,hz in enumerate(notes):
  p=ping(hz,.88);j=int(i*.15*rate);out[j:j+len(p)]+=p
 write(name,out)
for name,d,k in [('rain',6,4),('pour',2,12),('paper',.26,1)]:
 t=clock(d);noise=r.normal(0,.18,len(t));out=np.convolve(noise,np.ones(k)/k,mode='same')
 if name=='rain':
  for i in range(190):
   p=ping(r.uniform(320,1700),.14);j=r.integers(len(t)-len(p));out[j:j+len(p)]+=p*r.uniform(.01,.098)
 elif name=='pour':out+=np.sin(t*2000+np.cumsum(noise*3))*.069
 else:out*=np.sin(t*47)*np.exp(-t*7)
 write(name,out)
