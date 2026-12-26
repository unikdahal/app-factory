#include <math.h>
// p: n*3*3 (x,y in pixels, z toward eye), uv n*3*2, nr n*3, kind n -> tex index
void rast(int n,const float*p,const float*uv,const float*nr,const unsigned char*ki,const unsigned char**tex,int tw,int W,int H,float*z,unsigned char*rgb,float*no){
 for(int i=0;i<n;i++){const float*a=p+i*9;float x0=fminf(a[0],fminf(a[3],a[6])),x1=fmaxf(a[0],fmaxf(a[3],a[6])),y0=fminf(a[1],fminf(a[4],a[7])),y1=fmaxf(a[1],fmaxf(a[4],a[7]));
 int X0=x0<0?0:x0,X1=x1>W-1?W-1:x1,Y0=y0<0?0:y0,Y1=y1>H-1?H-1:y1;float d=(a[3]-a[0])*(a[7]-a[1])-(a[6]-a[0])*(a[4]-a[1]);if(fabsf(d)<1e-6)continue;
 for(int y=Y0;y<=Y1;y++)for(int x=X0;x<=X1;x++){float px=x+.5f,py=y+.5f;float b=((px-a[0])*(a[7]-a[1])-(a[6]-a[0])*(py-a[1]))/d,c=((a[3]-a[0])*(py-a[1])-(px-a[0])*(a[4]-a[1]))/d,e=1-b-c;if(b<0||c<0||e<0)continue;
 float Z=e*a[2]+b*a[5]+c*a[8];int k=y*W+x;if(Z<=z[k])continue;const float*u=uv+i*6;float U=e*u[0]+b*u[2]+c*u[4],V=e*u[1]+b*u[3]+c*u[5];U-=floorf(U);V-=floorf(V);int tx=U*tw,ty=(1-V)*tw;if(tx>=tw)tx=tw-1;if(ty>=tw)ty=tw-1;if(ty<0)ty=0;
 const unsigned char*t=tex[ki[i]]+3*(ty*tw+tx);if(ki[i]==1&&t[0]+t[1]+t[2]<60)continue;z[k]=Z;for(int q=0;q<3;q++){rgb[k*3+q]=t[q];no[k*3+q]=nr[i*3+q];}}}}
