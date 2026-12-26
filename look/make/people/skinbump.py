"""One fine relief for all skins: pores and lines read out of the photograph. Output look/people/skin_n.png"""
import numpy as np, cv2
from paint import *
W=2048; d=np.load('omap_you.npz'); O,m,P=d['O'],d['m'],d['P']
p=cv2.imread('/home/claude/src/mhsys/skins/middleage_caucasian_male.png').astype(np.float32).mean(-1)/255
t=cv2.remap(p,O[...,0]*2048-.5,(1-O[...,1])*2048-.5,cv2.INTER_CUBIC); t=bleed(np.log(np.maximum(t,.02)),m,14)
h=t-cv2.GaussianBlur(t,(0,0),7); h=np.clip(h,-.10,.10)*9; h+=ss(0,.55,cells(P,520))*.22+noise(P*[1,1,3],420,2)*.15
# under the hair it does not matter, and there the photograph is stubble
z=(P[...,2]-d['hc'][1])/d['hc'][0]; k=1-ss(.72,.80,z); h=h*k
n=normal_map(bleed(h.astype(np.float32),m,14),3.0); n=cv2.resize(n,(1024,1024),interpolation=cv2.INTER_AREA); n/=np.linalg.norm(n,axis=2,keepdims=True)
cv2.imwrite('/home/claude/app-factory/look/people/skin_n.png',((n*.5+.5)[...,::-1]*255+.5).astype(np.uint8)); print(np.percentile(np.abs(n[...,:2]),[50,95,99]))
