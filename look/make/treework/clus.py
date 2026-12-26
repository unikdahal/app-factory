import numpy as np, cv2, ctypes as C
from scipy.cluster.vq import kmeans2
d=np.load('j.npz'); V,F,UV,mi,fl=[d[k] for k in('V','F','UV','mi','fl')]
T='/home/claude/src/polyhaven-models-nature-3/jacaranda_tree/1k/textures/jacaranda_tree_%s_diff_1k.jpg'
tex=[cv2.imread(T%k) for k in('branches','leaves')]; tw=tex[0].shape[0]
fc=V[F].mean(1)
def isl(m):
    q,inv,cnt=np.unique(fl[m],return_inverse=True,return_counts=True); return inv,np.stack([np.bincount(inv,fc[m][:,i])/cnt for i in range(3)],1)
ml=np.where(mi==2)[0]; mb=np.where(mi==0)[0]
il,cl=isl(ml); 
np.random.seed(3); K=150
cen,lab=kmeans2(cl[::4],K,minit='++',seed=3,iter=20)
from scipy.spatial import cKDTree
lab=cKDTree(cen).query(cl)[1]; cnt=np.bincount(lab,minlength=K)
rad=np.array([np.percentile(np.linalg.norm(cl[lab==k]-cen[k],axis=1),92) if cnt[k] else 0 for k in range(K)])
print('count',np.percentile(cnt,[0,10,50,90,100]),'rad',np.percentile(rad,[0,10,50,90,100]))
np.savez('clus.npz',cen=cen,rad=rad,cnt=cnt)
core=np.array([0,0,9.]); out=np.linalg.norm((cen-core)*[1,1,1.2],axis=1)
order=[k for k in np.argsort(-cnt) if out[k]>5 ][:40]
lib=C.CDLL('./r.so')
S=1024; cells=[]
for k in order[4:4+16*2:4][:8]:
    fr=cen[k]-core; fr[2]*=.4; fr/=np.linalg.norm(fr)
    r=np.cross([0,0,1],fr); r/=np.linalg.norm(r); u=np.cross(fr,r)
    rr=rad[k]*1.02; a=ml[(np.linalg.norm(cl-cen[k],axis=1)<rr)[il]]; b=mb[np.linalg.norm(fc[mb]-cen[k],axis=1)<rad[k]*.75]
    f=np.r_[a,b]; P=V[F[f]]-cen[k]; R=max(abs(P@r).max(),abs(P@u).max())*1.02; print('R/rad',R/rad[k])
    q=np.stack([(P@r)/R*S/2+S/2,S/2-(P@u)/R*S/2,P@fr],-1).astype(np.float32)
    n=np.cross(P[:,1]-P[:,0],P[:,2]-P[:,0]); n/=np.linalg.norm(n,axis=1)[:,None]+1e-9; n*=np.sign((n@fr))[:,None]+1e-9
    N=np.stack([n@r,n@u,n@fr],-1).astype(np.float32); ki=np.r_[np.ones(len(a),np.uint8),np.zeros(len(b),np.uint8)]
    z=np.full((S,S),-1e9,np.float32); rgb=np.zeros((S,S,3),np.uint8); no=np.zeros((S,S,3),np.float32)
    uv=UV[f].astype(np.float32).copy(); tp=(C.c_void_p*2)(*[t.ctypes.data for t in tex])
    p=lambda x:x.ctypes.data_as(C.c_void_p)
    lib.rast(len(f),p(q),p(uv),p(N),p(ki),tp,tw,S,S,p(z),p(rgb),p(no))
    cells.append((rgb,no,z,R)); print(k,len(a),len(b),R,(z>-1e8).mean())
import pickle; pickle.dump(cells,open('cells.pkl','wb'))
cv2.imwrite('/tmp/cl.jpg',np.vstack([np.hstack([cv2.resize(np.where(c[2][...,None]>-1e8,c[0],200),(480,480),interpolation=cv2.INTER_AREA) for c in cells[i:i+4]]) for i in(0,4)]))
