"""Where do the teeth have to stand so that a smile shows teeth and not a dark gap? Tries places, keeps the best. Writes teeth.json: how far each one's teeth move."""
import numpy as np, trimesh, json, sys, os
from trimesh.ray.ray_pyembree import RayMeshIntersector as R
from newhair import read
res={}
for w in [f[:-4] for f in sorted(os.listdir('bak4')) if f.endswith('.man')]:
    head,parts=read(f'bak4/{w}.man'); q=[p for p in parts if p['name']=='skin'][0]; P,U,I=q['P'],q['U'],q['I'][:, ::-1]; sh={k:v.reshape(-1,3) for k,v in q['sh'].items()}
    t=(U[:,0]>.64)&(U[:,0]<.86)&(U[:,1]>.93); mouth=(U[:,0]>.41)&(U[:,0]<.605)&(U[:,1]>.858)
    if t.sum()<10: print(w,'no teeth'); continue
    T=P[t]; face=t[I].all(1); inner=mouth[I].any(1)&~face
    def see(shape,dy,dz):
        Q=P+(sh[shape] if shape else 0); hi=T[:,1].max(); Q[t,1]-=(hi-T[:,1])/(hi-T[:,1].min())*dy; Q[t,2]+=dz
        r=R(trimesh.Trimesh(Q,I,process=False)); c=T.mean(0); X,Y=np.meshgrid(np.linspace(-.021,.021,43),np.linspace(c[1]-.022,c[1]+.022,45)); o=np.stack([X.ravel(),Y.ravel(),np.full(X.size,.4)],1); h=r.intersects_first(o,np.tile([0,0,-1.],(len(o),1)))
        ok=h>=0; return (face[h]&ok).sum(),(inner[h]&ok).sum()
    base=[see(s,0,0) for s in('smile','open',None,'press')]; best=None
    for dy in np.arange(0,.0101,.001):
        for dz in np.arange(-.002,.0051,.001):
            a=see('smile',dy,dz); n=see(None,dy,dz)[0]+see('press',dy,dz)[0]
            whole=sum(base[0]); v=a[0]-1.5*a[1]-8*n-3*max(0,a[0]+a[1]-whole-12)-2000*abs(dy)-2000*abs(dz)
            if best is None or v>best[0]: best=(v,dy,dz,a,n)
    v,dy,dz,a,n=best; o_=see('open',dy,dz); print(w,'high',round(float(np.ptp(T[:,1]))*1000,1),'before smile',base[0],'open',base[1],'closed',base[2][0],'-> move',round(dy*1000,1),round(dz*1000,1),'mm smile',a,'open',o_,'closed',n); res[w]=[float(dy),float(dz)]
json.dump(res,open('teeth.json','w'))
