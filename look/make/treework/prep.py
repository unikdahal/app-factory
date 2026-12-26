import bpy, numpy as np, scipy.sparse as sp, scipy.sparse.csgraph as cg, time
bpy.ops.wm.open_mainfile(filepath='/home/claude/src/jacaranda_tree.blend')
o=[o for o in bpy.data.objects if o.type=='MESH'][0]; me=o.data
nv,nf,nl=len(me.vertices),len(me.polygons),len(me.loops)
def g(c,a,n,k,t): x=np.empty(n*k,t); c.foreach_get(a,x); return x.reshape(n,k) if k>1 else x
V=g(me.vertices,'co',nv,3,np.float32); L=g(me.loops,'vertex_index',nl,1,np.int32); ls=g(me.polygons,'loop_start',nf,1,np.int32); lt=g(me.polygons,'loop_total',nf,1,np.int32); mi=g(me.polygons,'material_index',nf,1,np.int32)
uv=g(me.uv_layers[0].data,'uv',nl,2,np.float32)
assert (lt==3).all()
F=L.reshape(-1,3)[:]; UV=uv.reshape(-1,3,2)
i=F[:,0];A=sp.coo_matrix((np.ones(nf*2,bool),(np.r_[F[:,0],F[:,1]],np.r_[F[:,1],F[:,2]])),(nv,nv)); n,lab=cg.connected_components(A,directed=False)
fl=lab[F[:,0]]
np.savez('/home/claude/tree/j.npz',V=V,F=F,UV=UV,mi=mi,fl=fl,n=n)
print(nv,nf,n,np.bincount(mi))
for k in range(3): 
    q=np.unique(fl[mi==k]); print(k,len(q))
