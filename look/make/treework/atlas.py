import pickle,numpy as np,cv2,sys
cells=pickle.load(open('cells.pkl','rb')); out=[]
for rgb,no,z,R in cells:
    m=(z>-1e8); mm=m.astype(np.float32)
    # keep the big connected bunch only
    g=cv2.dilate(m.astype(np.uint8),np.ones((9,9))); n,l,s,_=cv2.connectedComponentsWithStats(g); g=l==1+np.argmax(s[1:,4]); m&=g; mm=m.astype(np.float32)
    S=len(m); c=(np.arange(S)+.5)/S*2-1; edge=np.clip((1-np.maximum(abs(c)[None],abs(c)[:,None]))/.04,0,1); mm*=(edge>.5)
    zz=np.where(m,z,0); w=cv2.GaussianBlur(mm,(0,0),14)+1e-4; mean=cv2.GaussianBlur(zz*mm,(0,0),14)/w
    w2=cv2.GaussianBlur(mm,(0,0),5)+1e-4; m2=cv2.GaussianBlur(zz*mm,(0,0),5)/w2
    ao=np.clip(.70+(zz-mean)/R*1.7+(zz-m2)/R*2.2,.16,1.25)*np.clip(1.15-.35*w,.7,1.1)
    k=ao*(.55+.55*np.clip(no@np.array([-.35,.62,.70]),0,1))
    col=(rgb/255.)**2.2*k[...,None]*1.35
    a=mm[...,None]; A=cv2.resize(mm,(512,512),interpolation=cv2.INTER_AREA); C=cv2.resize(col*a,(512,512),interpolation=cv2.INTER_AREA)/np.maximum(A,1e-3)[...,None]
    # colour goes on outside
    acc=np.where(A[...,None]>.02,C,0); ww=(A>.02).astype(np.float32)
    for s in (2,5,12,30,80):
        bw=cv2.GaussianBlur(ww,(0,0),s); bc=cv2.GaussianBlur(acc,(0,0),s)/np.maximum(bw,1e-5)[...,None]
        n=(ww<.5)&(bw>.01); acc[n]=bc[n]; ww[n]=1
    out.append(np.dstack([np.clip(acc,0,1)**(1/2.2),A]))
im=(np.vstack([np.hstack(out[:4]),np.hstack(out[4:])])*255).round().astype(np.uint8); im[...,3]=np.maximum(im[...,3],1)
cv2.imwrite(sys.argv[1],im,[cv2.IMWRITE_WEBP_QUALITY,90]); a=im[...,3:]/255.; cv2.imwrite('/tmp/at.jpg',(im[...,:3]*a+210*(1-a)).astype(np.uint8)); print(im.shape,a.mean())
