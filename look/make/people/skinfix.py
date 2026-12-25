"""Finished skin pictures: the red of the mouth only on the mouth, and hair also grows over the ears."""
import sys,struct,json,numpy as np,cv2
from meas import S
def load(f):
    b=open(f,'rb').read(); n=struct.unpack_from('<I',b)[0]; h=json.loads(b[4:4+n]); at=4+n
    for p in h['parts']:
        c,t=p['points'],p['tris']; o=at; A={}
        for k,w in S.items(): A[k]=np.frombuffer(b,'<f4' if k!='ix' else '<f4',c*w,o).reshape(-1,w); o+=c*4*w
        T=np.frombuffer(b,'<i4',t*3,o).reshape(-1,3); at=o+t*12+len(p['shapes'])*c*12
        if p['name']=='skin': return A['P'],A['U'],T
def fix(w,png,man):
    a=cv2.imread(png,cv2.IMREAD_UNCHANGED); H=a.shape[0]; P,U,T=load(man)
    # islands of the picture
    par=np.arange(len(U)); key={}
    for i,u in enumerate(np.round(U*8192).astype(int)): 
        k=(u[0],u[1]); par[i]=key.setdefault(k,i)
    def f(i):
        while par[i]!=i: par[i]=par[par[i]]; i=par[i]
        return i
    for t in T:
        r=[f(i) for i in t]; par[r[1]]=r[0]; par[f(r[2])]=f(r[0])
    I=np.array([f(i) for i in range(len(U))]); g=np.zeros((H,H),np.uint8); other=g.copy(); n=0
    for i in np.unique(I[T[:,0]]):
        u=U[I==i]; lo,hi=u.min(0),u.max(0); m=lo[0]>.78 and hi[0]<1. and lo[1]>.53 and hi[1]<.72
        tri=(U[T[I[T[:,0]]==i]]*H*16).astype(np.int32)
        if m: n+=1
        for q in tri: cv2.fillConvexPoly(g if m else other,q,255,cv2.LINE_8,4)
    bgr=a[...,:3].astype(np.float32); red=np.zeros((H,H),bool); red[int(H*.535):int(H*.705),int(H*.785):int(H*.99)]=True
    red&=(bgr[...,2]>bgr[...,1]*2.1)&(bgr[...,1]<90)
    k=np.ones((3,3),np.uint8); bad=red&(cv2.dilate(other,k)>0)&(g==0)
    if bad.any():
        q=cv2.dilate(bad.astype(np.uint8)*255,np.ones((5,5),np.uint8))
        ok=(other>0)&(q==0); src=bgr.copy(); ys,xs=np.nonzero(q); yy,xx=np.nonzero(ok); near=(yy>H*.6)&(xx>H*.55); base=np.median(src[yy[near],xx[near]],0)
        soft=cv2.GaussianBlur((q>0).astype(np.float32),(0,0),1.2)[...,None]; no=cv2.resize(np.random.default_rng(3).normal(0,1,(H//10,H//10)).astype(np.float32),(H,H),interpolation=2)[...,None]
        keep=(g>0)[...,None]; bgr=np.where(keep,bgr,bgr*(1-soft)+(base*(1+.03*no))*soft)
    # hair over the ears
    if H>256:
        y,x=np.mgrid[0:H,0:H].astype(np.float32)/H; hair=np.median(bgr[int(H*.12):int(H*.16),int(H*.30):int(H*.40)].reshape(-1,3),0)
        amount={'rafi':.62}.get(w,1.)
        lum=lambda c:c@np.array([.11,.59,.30],np.float32)
        if w not in('mother','girl','sister'):
            for x0 in (x,.9735-x):
                edge=np.interp(x0,[.13,.17,.24,.262,.300,.322,.372],[.40,.383,.303,.272,.272,.292,.20])
                nn=cv2.resize(np.random.default_rng(5).normal(0,1,(H//3,H//3)).astype(np.float32),(H,H),interpolation=1)
                m=np.clip((edge-y)/.020+.5+.22*nn,0,1)*(x0>.15)*(x0<.37)*(y>.10)
                m*=np.clip((x0-.15)/.02,0,1)*np.clip((.37-x0)/.015,0,1)*amount
                m=m*(lum(bgr)>lum(hair)+3 if lum(hair)<70 else 1)
                bgr=bgr*(1-m[...,None])+hair*m[...,None]
    a=a.copy(); a[...,:3]=np.clip(bgr,0,255).astype(np.uint8); cv2.imwrite(png,a); print(w,H,'mouth islands',n,'red on other skin',int(bad.sum()))
G='look/people/'
for w in sys.argv[1:]: fix(w,G+w+'_skin_c.png',f'out/{w}.man')
