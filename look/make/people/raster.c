#include <math.h>
#include <string.h>
/* Fills maps in texture space from triangles: uv(n,3,2) val(n,3,k) -> out(h,w,k), mask */
void raster(int n,int k,const float*uv,const float*val,int w,int h,float*out,unsigned char*mask){
 for(int t=0;t<n;t++){const float*u=uv+t*6;
  float x0=u[0]*w,y0=(1-u[1])*h,x1=u[2]*w,y1=(1-u[3])*h,x2=u[4]*w,y2=(1-u[5])*h;
  float d=(x1-x0)*(y2-y0)-(x2-x0)*(y1-y0); if(fabsf(d)<1e-9f)continue;
  int ax=(int)floorf(fminf(x0,fminf(x1,x2))-1),bx=(int)ceilf(fmaxf(x0,fmaxf(x1,x2))+1);
  int ay=(int)floorf(fminf(y0,fminf(y1,y2))-1),by=(int)ceilf(fmaxf(y0,fmaxf(y1,y2))+1);
  if(ax<0)ax=0; if(ay<0)ay=0; if(bx>w)bx=w; if(by>h)by=h;
  for(int y=ay;y<by;y++)for(int x=ax;x<bx;x++){float px=x+.5f,py=y+.5f;
   float b=((px-x0)*(y2-y0)-(x2-x0)*(py-y0))/d,c=((x1-x0)*(py-y0)-(px-x0)*(y1-y0))/d,a=1-b-c;
   float e=-.0005f; int in=(a>=e&&b>=e&&c>=e); int i=y*w+x;
   if(!in){ if(mask[i]) continue; float g=-1.2f/ (sqrtf(fabsf(d))+1e-3f)-.02f; if(a<g||b<g||c<g) continue; }
   else mask[i]=1;
   for(int q=0;q<k;q++) out[i*k+q]=a*val[t*3*k+q]+b*val[t*3*k+k+q]+c*val[t*3*k+2*k+q]; }}}
/* Value noise in 3D, summed over octaves */
static float hsh(int x,int y,int z){unsigned h=(unsigned)x*374761393u+(unsigned)y*668265263u+(unsigned)z*2147483647u;h=(h^(h>>13))*1274126177u;return ((h^(h>>16))&0xffffff)/16777215.f;}
static float vn(float x,float y,float z){int i=(int)floorf(x),j=(int)floorf(y),k=(int)floorf(z);float a=x-i,b=y-j,c=z-k;a=a*a*(3-2*a);b=b*b*(3-2*b);c=c*c*(3-2*c);float r=0;
 for(int q=0;q<8;q++){int u=q&1,v=(q>>1)&1,w=q>>2;r+=hsh(i+u,j+v,k+w)*(u?a:1-a)*(v?b:1-b)*(w?c:1-c);}return r;}
void noise(int n,const float*p,float s,int oct,float*out){for(int i=0;i<n;i++){float f=s,a=.5f,r=0,t=0;for(int o=0;o<oct;o++){r+=a*vn(p[i*3]*f+o*17.3f,p[i*3+1]*f+o*5.1f,p[i*3+2]*f+o*9.7f);t+=a;a*=.55f;f*=2.03f;}out[i]=r/t;}}
/* Distance to the nearest point of a jittered grid: pores */
void cells(int n,const float*p,float s,float*out){for(int i=0;i<n;i++){float x=p[i*3]*s,y=p[i*3+1]*s,z=p[i*3+2]*s;int a=(int)floorf(x),b=(int)floorf(y),c=(int)floorf(z);float m=9;
 for(int u=-1;u<2;u++)for(int v=-1;v<2;v++)for(int w=-1;w<2;w++){int I=a+u,J=b+v,K=c+w;float dx=I+hsh(I,J,K)-x,dy=J+hsh(J,K,I)-y,dz=K+hsh(K,I,J)-z,d=dx*dx+dy*dy+dz*dz;if(d<m)m=d;}out[i]=sqrtf(m);}}
