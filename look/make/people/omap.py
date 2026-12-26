import person, numpy as np, sys
from cast import P_
_o=person.Person.paint_skin
def grab(s,o):
    me=o.data; me.calc_loop_triangles(); T=np.array([t.loops[:] for t in me.loop_triangles]); VI=np.array([t.vertices[:] for t in me.loop_triangles])
    uv=np.zeros(len(me.loops)*2,np.float32); me.uv_layers['UV'].data.foreach_get('uv',uv); uv=uv.reshape(-1,2)
    ou=np.zeros(len(me.loops)*2,np.float32); me.uv_layers['old'].data.foreach_get('uv',ou); ou=ou.reshape(-1,2)
    keep=~((ou[T].mean(1)[:,0]>.75)&(ou[T].mean(1)[:,1]<.15)); T=T[keep]; VI=VI[keep]; P=person.cos(o); M,m=person.raster(uv[T],np.concatenate([ou[T],P[VI]],2),2048,2048); np.savez_compressed('omap_%s.npz'%sys.argv[1],O=M[...,:2].astype(np.float32),m=m,P=M[...,2:].astype(np.float32),j=np.array([s.j[k] for k in('l-eye','neck','l-shoulder','l-elbow','l-hand')]),hc=np.array([s.H,s.chin]))
person.Person.paint_skin=grab
s=person.Person(dict(P_[sys.argv[1]][0],tex=2048)); s.skin()
