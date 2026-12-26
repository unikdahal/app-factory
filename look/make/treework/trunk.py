import bpy, numpy as np
d=np.load('j.npz'); V,F,UV,mi,fl=[d[k] for k in('V','F','UV','mi','fl')]
def dec(faces,target,name):
    used,inv=np.unique(F[faces],return_inverse=True); f=inv.reshape(-1,3)
    # weld
    v=V[used]; q,w=np.unique(np.round(v,4),axis=0,return_inverse=True); f=w.ravel()[f]; f=f[(f[:,0]!=f[:,1])&(f[:,1]!=f[:,2])&(f[:,0]!=f[:,2])]
    import meshoptimizer as mo
    v3=np.ascontiguousarray(q,np.float32); idx=np.ascontiguousarray(f.ravel(),np.uint32); out=np.zeros_like(idx)
    n=mo.simplify(out,idx,v3,target_index_count=target*3,target_error=.08) if name=='trunk' else mo.simplify_sloppy(out,idx,v3,target_index_count=target*3,target_error=.2)
    ff=out[:n].reshape(-1,3).astype(int); nn=np.zeros_like(v3); 
    g=np.cross(v3[f[:,1]]-v3[f[:,0]],v3[f[:,2]]-v3[f[:,0]])
    for i in range(3): np.add.at(nn,f[:,i],g)
    nn/=np.linalg.norm(nn,axis=1)[:,None]+1e-12
    u,ii=np.unique(ff,return_inverse=True); print(name,len(f),'->',len(ff)); return v3[u],nn[u],ii.reshape(-1,3)
bpy.ops.wm.read_factory_settings(use_empty=True)
mb=np.where(mi==0)[0]; q,inv,cnt=np.unique(fl[mb],return_inverse=True,return_counts=True)
lo=np.full((len(q),3),1e9);hi=-lo; c=V[F[mb]]
for i in range(3): np.minimum.at(lo,inv,c[:,i]); np.maximum.at(hi,inv,c[:,i])
size=np.linalg.norm(hi-lo,axis=1); big=np.argsort(-size)[:130]; print('branch sizes',size[big][[0,20,60,129]])
t=dec(np.where(mi==1)[0],2600,'trunk'); b=dec(mb[np.isin(inv,big)],3600,'limbs')
k=np.load('clus.npz'); np.savez('tree.npz',tv=t[0],tn=t[1],tf=t[2],bv=b[0],bn=b[1],bf=b[2],**k)
