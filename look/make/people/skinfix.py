"""Finished skin pictures: the red of the mouth only on the mouth, and hair also grows over the ears."""
import sys,struct,json,numpy as np,cv2
S=dict(P=3,N=3,T=4,U=2,col=4,ix=4,w=4)
def load(f):
    b=open(f,'rb').read(); n=struct.unpack_from('<I',b)[0]; h=json.loads(b[4:4+n]); at=4+n
    for p in h['parts']:
        c,t=p['points'],p['tris']; o=at; A={}
        for k,w in S.items(): A[k]=np.frombuffer(b,'<f4' if k!='ix' else '<f4',c*w,o).reshape(-1,w); o+=c*4*w
        T=np.frombuffer(b,'<i4',t*3,o).reshape(-1,3); at=o+t*12+len(p['shapes'])*c*12
        if p['name']=='skin': return A['P'],A['U'],T
def part(f,name):
    b=open(f,'rb').read(); n=struct.unpack_from('<I',b)[0]; h=json.loads(b[4:4+n]); at=4+n
    for p in h['parts']:
        c,t=p['points'],p['tris']; o=at; A={}
        for k,w in S.items(): A[k]=np.frombuffer(b,'<f4',c*w,o).reshape(-1,w); o+=c*4*w
        A['tri']=np.frombuffer(b,'<i4',t*3,o).reshape(-1,3); at=o+t*12+len(p['shapes'])*c*12
        if p['name']==name: return A
def lids(w,a,man):
    """A soft dark line where the lashes grow out of the upper lid. The little cards of hair that stood there broke into black flakes."""
    from scipy.spatial import cKDTree
    L=part(man,'lashes')['P']; K=part(man,'skin'); P,U,T=K['P'],K['U'],K['tri']; H=a.shape[0]
    mid=L.mean(0); near=np.linalg.norm(P[T].mean(1)-[0,mid[1],mid[2]],axis=1)<.085; T=T[near]
    g=[(i/8,j/8,1-i/8-j/8) for i in range(9) for j in range(9-i)]; W=np.array(g); X=np.einsum('gk,tkd->tgd',W,P[T]).reshape(-1,3); Y=np.einsum('gk,tkd->tgd',W,U[T]).reshape(-1,2); tree=cKDTree(X)
    line=np.zeros((H*2,H*2),np.uint8); women=w in('kanta','girl','sister','mother','lady','aunt','mina')
    for s in(-1,1):
        q=L[(np.sign(L[:,0])==s)]; cx=(q[:,0].min()+q[:,0].max())/2; up=q[q[:,1]>np.median(q[:,1])-.0005]; d,i=tree.query(up); up=up[d<.0016]
        if len(up)<5: continue
        up=up[np.argsort(up[:,0])]
        # one point for each millimetre, the lowest: there the lash begins
        b=np.round(up[:,0]*700); roots=np.array([up[b==k][up[b==k][:,1].argmin()] for k in np.unique(b)])
        # they lie on one bow; whatever stands beside it is the tip of a lash
        for _ in range(3):
            f=np.polyfit(roots[:,0]-cx,roots[:,1],2); e=np.abs(np.polyval(f,roots[:,0]-cx)-roots[:,1])
            if e.max()<.0006 or len(roots)<6: break
            roots=np.delete(roots,e.argmax(),0)
        uv=Y[tree.query(roots)[1]]
        for k in range(len(uv)-1):
            if np.linalg.norm(uv[k+1]-uv[k])<.03:
                t=abs((roots[k,0]-cx)/max(q[:,0].max()-cx,1e-4)); cv2.line(line,tuple((uv[k]*H*2*16).astype(int)),tuple((uv[k+1]*H*2*16).astype(int)),255,int(round((5 if women else 4)*H/1024*2*(1-.35*t))),cv2.LINE_AA,4)
    m=cv2.GaussianBlur(cv2.resize(line,(H,H),interpolation=cv2.INTER_AREA),(0,0),.8).astype(np.float32)/255*(.92 if women else .80); a=a.copy(); a[...,:3]=(a[...,:3]*(1-m[...,None])+np.array([12,14,20])*m[...,None]).astype(np.uint8); print('   lid line',int((m>.3).sum())); return a
PRINT=False
def fix(w,png,man):
    a=cv2.imread(png,cv2.IMREAD_UNCHANGED); H=a.shape[0]; P,U,T=load(man)
    # The mouth has moved to a place of its own (manfix.py): its paint goes along.
    y0,x0,y1,x1,h_,w_=int(H*.5550),int(H*.8000),int(H*.8630),int(H*.4185),int(H*.132),int(H*.178); a=a.copy(); a[y1:y1+h_,x1:x1+w_]=a[y0:y0+h_,x0:x0+w_]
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
        if m:
            c3=P[I==i].mean(0)
            if PRINT: print('   island',np.round(lo,3),np.round(hi,3),'at',np.round(c3,3),'top',round(float(P[:,1].max()),3))
            m=c3[1]>P[:,1].max()-.235 and c3[2]>.02      # the neck lies lower and farther back
        if m: n+=1
        for q in tri: cv2.fillConvexPoly(g if m else other,q,255,cv2.LINE_8,4)
    bgr=a[...,:3].astype(np.float32); red=np.zeros((H,H),bool); red[int(H*.535):int(H*.705),int(H*.785):int(H*.99)]=True
    red&=(bgr[...,2]>bgr[...,1]*2.1)&(bgr[...,1]<90)
    # The box of the mouth also lay on the picture of the neck, in its colour and in its shade: a patch with straight edges.
    box=np.zeros((H,H),bool); box[int(H*.535):int(H*.705),int(H*.785):int(H*.99)]=True
    bad=box&(cv2.dilate(g,np.ones((5,5),np.uint8))==0); al=a[...,3].copy()
    if bad.any():
        q=cv2.dilate(bad.astype(np.uint8),np.ones((3,3),np.uint8)); q[g>0]=0; q[~box]=0
        ys,xs=np.nonzero(bad); yy,xx=np.nonzero((other>0)&~box&(np.mgrid[0:H,0:H][0]>H*.6)&(np.mgrid[0:H,0:H][1]>H*.62)&(al>120))
        from scipy.spatial import cKDTree
        d,i=cKDTree(np.c_[yy,xx]).query(np.c_[ys,xs],k=24); w_=1/(d+4.); w_/=w_.sum(1,keepdims=True)
        no=cv2.resize(np.random.default_rng(3).normal(0,1,(H//10,H//10)).astype(np.float32),(H,H),interpolation=2)
        bgr[ys,xs]=(bgr[yy[i],xx[i]]*w_[...,None]).sum(1)*(1+.025*no[ys,xs])[:,None]; al[ys,xs]=np.clip((al[yy[i],xx[i]]*w_).sum(1),0,255)
        ed=(q>0)&~bad; bgr[ed]=np.median(bgr[ys,xs],0)
    # hair over the ears
    if H>256:
        y,x=np.mgrid[0:H,0:H].astype(np.float32)/H; hair=np.median(bgr[int(H*.12):int(H*.16),int(H*.30):int(H*.40)].reshape(-1,3),0)
        amount={}.get(w,1.)
        lum=lambda c:c@np.array([.11,.59,.30],np.float32)
        if w not in('mother','girl','sister'):
            for x0 in (x,.9735-x):
                edge=np.interp(x0,[.13,.17,.24,.262,.300,.322,.372],[.40,.383,.303,.272,.272,.292,.20])
                nn=cv2.resize(np.random.default_rng(5).normal(0,1,(H//3,H//3)).astype(np.float32),(H,H),interpolation=1)
                m=np.clip((edge-y)/.020+.5+.22*nn,0,1)*(x0>.15)*(x0<.37)*(y>.10)
                m*=np.clip((x0-.15)/.02,0,1)*np.clip((.37-x0)/.015,0,1)*amount
                m=m*(lum(bgr)>lum(hair)+3 if lum(hair)<70 else 1)
                bgr=bgr*(1-m[...,None])+hair*m[...,None]
    # Grey hair is painted as light as skin: under the hair it has to be as dark as the hair.
    dark={'coach':.40,'father':.62,'grandpa':.45,'tailor':.6}.get(w,1.); warm=np.array([.80,.92,1.06],np.float32)      # the light from the sky makes the grey ground blue
    if dark<1.:
        hc=np.median(bgr[int(H*.12):int(H*.16),int(H*.30):int(H*.40)].reshape(-1,3),0); k_=np.clip(1.35-np.abs(bgr-hc).max(2)/55,0,1)*(np.mgrid[0:H,0:H][0]<H*.46); bgr=bgr*(1-k_[...,None]*(1-dark*warm))
    a=a.copy(); a[...,3]=al; a[...,:3]=np.clip(bgr,0,255).astype(np.uint8); a=lids(w,a,man); cv2.imwrite(png,a); print(w,H,'mouth islands',n,'red on other skin',int(bad.sum()))
def beard(png):
    """The shade of a beard: grey and even, on lip, chin and jaw. It was a cloud of brown dots up to the eyes, like a rash."""
    import cv2, numpy as np
    a = cv2.imread(png, -1).astype(np.float32); k = a.shape[0] / 640
    y0, y1, x0, x1 = [int(v * k) for v in (200, 346, 160, 475)]
    r = a[y0:y1, x0:x1, :3].copy(); soft = cv2.GaussianBlur(r, (0, 0), 6 * k)
    skin = np.median(a[int(150 * k):int(168 * k), int(296 * k):int(332 * k), :3].reshape(-1, 3), 0)
    yy, xx = np.mgrid[y0:y1, x0:x1] / k
    ss = lambda e0, e1, v: (lambda t: t * t * (3 - 2 * t))(np.clip((v - e0) / (e1 - e0), 0, 1))
    dark = np.clip(1 - soft.mean(-1) / skin.mean(), 0, .5)
    far = np.hypot((xx - 314) / 44, (yy - 243) / 16)
    jaw = np.maximum(ss(232, 274, yy + np.abs(xx - 314) * .10), .8 * ss(1.35, .55, far))                              # lip and chin, and low on the cheeks
    t = dark * jaw * .85
    grey = lambda c: c.mean(-1, keepdims=True) * np.array([1.0, .99, .99])
    base = skin * .30 + soft * .70 * (skin.mean() / np.maximum(soft.mean(-1, keepdims=True), 1))
    new = base * (1 - t[..., None]); g = np.clip(t * 1.3, 0, .45)[..., None]
    new = new * (1 - g) + grey(new) * g + (r - soft) * .16
    oval = lambda cx, cy, rx, ry: ss(1.25, .95, np.hypot((xx - cx) / rx, (yy - cy) / ry))
    keep = np.maximum(oval(314, 261, 19, 16), .75 * oval(314, 221, 20, 13))                                           # lips and nose
    edge = ss(0, 24, xx - 162) * ss(0, 24, 473 - xx) * ss(200, 232, yy) * ss(346, 338, yy)
    noisy = cv2.GaussianBlur(np.abs(r - soft).mean(-1), (0, 0), 7 * k); m = edge * (1 - keep) * ss(1.6, 3.4, noisy)
    a[y0:y1, x0:x1, :3] = r * (1 - m[..., None]) + new * m[..., None]
    cv2.imwrite(png, np.clip(a, 0, 255).astype(np.uint8))


import os; G=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','people')+'/'
for w in sys.argv[1:]:
    fix(w,G+w+'_skin_c.png',f'out/{w}.man')
    if w in ('father','baker','gray','uncle','driver','tailor'): beard(G+w+'_skin_c.png')
