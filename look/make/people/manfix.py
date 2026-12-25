"""Finished people: the inside of the mouth gets a place of its own in the skin picture (it lay on the neck), and the teeth come down far enough to be seen."""
import json,struct,sys,numpy as np
S=dict(P=3,N=3,T=4,U=2,col=4,ix=4,w=4)
SPOT=np.array([.4185,.8630]); FROM=np.array([.8000,.5550])
for path in sys.argv[1:]:
    b=bytearray(open(path,'rb').read()); n=struct.unpack_from('<I',b)[0]; h=json.loads(b[4:4+n]); at=4+n; said=[]
    if h.get('mouth_moved'): print(path,'done before'); continue
    for p in h['parts']:
        c,t=p['points'],p['tris']; o={}; q=at
        for k,w in S.items(): o[k]=q; q+=c*4*w
        if p['name']=='skin':
            P=np.frombuffer(b,'<f4',c*3,o['P']).reshape(-1,3).copy(); U=np.frombuffer(b,'<f4',c*2,o['U']).reshape(-1,2).copy(); T=np.frombuffer(b,'<i4',t*3,q).reshape(-1,3)
            par=np.arange(c)
            def f(i):
                while par[i]!=i: par[i]=par[par[i]]; i=par[i]
                return i
            for a in T:
                r=f(a[0]); par[f(a[1])]=r; par[f(a[2])]=f(r)
            # pieces of the picture: triangles that hang together
            I=np.array([f(i) for i in range(c)]); top=P[:,1].max(); m=np.zeros(c,bool)
            for i in np.unique(I[T[:,0]]):
                k=I==i; lo,hi=U[k].min(0),U[k].max(0); m3=P[k].mean(0)
                if lo[0]>.79 and hi[0]<.985 and lo[1]>.54 and hi[1]<.70 and m3[1]>top-.235 and m3[2]>.02: m|=k
            U[m]=SPOT+(U[m]-FROM)
            teeth=(U[:,0]>.64)&(U[:,0]<.86)&(U[:,1]>.93); y=P[teeth,1]; hi=y.max(); far=.0055
            P[teeth,1]=hi-(hi-y)*(1+far/max(hi-y.min(),1e-4)); P[teeth,2]-=.0008
            b[o['P']:o['P']+c*12]=P.astype('<f4').tobytes(); b[o['U']:o['U']+c*8]=U.astype('<f4').tobytes(); said=[int(m.sum()),int(teeth.sum()),U[m].min(0).round(3),U[m].max(0).round(3)] if m.any() else ['no mouth']
        at=q+t*12+len(p['shapes'])*c*12
    h['mouth_moved']=1; j=json.dumps(h).encode(); open(path,'wb').write(struct.pack('<I',len(j))+j+bytes(b[4+n:])); print(path,said,[p['name'] for p in h['parts']])
