package com.yellowfire.faradayears.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded client-only strand snapshots. World-space positions are stored relative to the socket. */
final class FurStrandCache {
    private static final int STRIDE=16, LIMIT=15;
    private static final LinkedHashMap<Key,FurStrandCache> ENTRIES=new LinkedHashMap<>(16,.75f,true);
    private static final class Key {
        final Object instance; final int slot;
        Key(Object i,int s){instance=i;slot=s;}
        @Override public int hashCode(){return System.identityHashCode(instance)*31+slot;}
        @Override public boolean equals(Object o){return o instanceof Key && ((Key)o).instance==instance && ((Key)o).slot==slot;}
    }
    static FurStrandCache get(Object instance,int slot) {
        Key k=new Key(instance,slot);FurStrandCache c=ENTRIES.get(k);
        if(c==null){c=new FurStrandCache();ENTRIES.put(k,c);if(ENTRIES.size()>LIMIT){java.util.Iterator<Map.Entry<Key,FurStrandCache>> it=ENTRIES.entrySet().iterator();it.next();it.remove();}}
        return c;
    }
    private static final class Frame {
        float[] data=new float[STRIDE*256];int[] colors=new int[3*256];byte[] flags=new byte[256];int size;
        void reset(){size=0;}
        void ensure(){if(size<flags.length)return;int n=flags.length*2;data=java.util.Arrays.copyOf(data,n*STRIDE);colors=java.util.Arrays.copyOf(colors,n*3);flags=java.util.Arrays.copyOf(flags,n);}
        void add(Vec3 root,Vec3 p0,Vec3 p1,Vec3 p2,Vec3 p3,Vec3 normal,double width,int a,int b,int c,boolean third){
            ensure();int q=size*STRIDE;put(q,p0,root);put(q+3,p1,root);put(q+6,p2,root);put(q+9,p3,root);
            data[q+12]=(float)normal.x;data[q+13]=(float)normal.y;data[q+14]=(float)normal.z;data[q+15]=(float)width;
            int z=size*3;colors[z]=a;colors[z+1]=b;colors[z+2]=c;flags[size]=(byte)(third?1:0);size++;
        }
        private void put(int i,Vec3 p,Vec3 root){data[i]=(float)(p.x-root.x);data[i+1]=(float)(p.y-root.y);data[i+2]=(float)(p.z-root.z);}
    }
    private Frame prev=new Frame(),cur=new Frame();
    private long lastTick=Long.MIN_VALUE, sleepTick=Long.MIN_VALUE;
    private int key,quiet;private boolean valid,interpolate,sleeping;
    private double[] anchor;private double lastWet;
    /** Begin once per rendered tick.  Reset on topology/settings, gaps, or teleports. */
    boolean begin(long tick,int newKey,Vec3[] centers,Vec3[][] mesh,double wet,boolean springsSettled){
        // The body mesh already represents this frame's partial tick. Reuse only
        // a settled snapshot whose entire emitter still matches, even within one tick.
        if(valid && tick==lastTick && key==newKey && samePose(centers,mesh)
                && Math.abs(wet-lastWet)<1e-5 && springsSettled) return false;
        boolean continuous=valid && key==newKey && (tick==lastTick || tick==lastTick+1) && centerDistanceSq(centers[0])<4.0;
        boolean unchanged=continuous && samePose(centers,mesh) && Math.abs(wet-lastWet)<1e-5 && springsSettled;
        quiet=unchanged ? quiet+1 : 0;
        if(quiet>=8 && sleepTick!=Long.MIN_VALUE && tick-sleepTick<20){lastTick=tick;sleeping=true;return false;}
        sleeping=false;
        if(!unchanged || quiet>=8) sleepTick=tick;
        Frame temp=prev;prev=cur;cur=temp;cur.reset();interpolate=false; // snapshots are already interpolated to the same frame as the core
        lastTick=tick;key=newKey;lastWet=wet;remember(centers,mesh);valid=true;return true;
    }
    private double centerDistanceSq(Vec3 p){if(anchor==null)return Double.POSITIVE_INFINITY;double x=p.x-anchor[0],y=p.y-anchor[1],z=p.z-anchor[2];return x*x+y*y+z*z;}
    private boolean samePose(Vec3[] c,Vec3[][] m){
        if(anchor==null||anchor.length!=c.length*6)return false;
        for(int i=0;i<c.length;i++){Vec3 p=c[i],q=m[i][0];int k=i*6;
            if(Math.abs(p.x-anchor[k])>1e-5||Math.abs(p.y-anchor[k+1])>1e-5||Math.abs(p.z-anchor[k+2])>1e-5||
               Math.abs(q.x-anchor[k+3])>1e-5||Math.abs(q.y-anchor[k+4])>1e-5||Math.abs(q.z-anchor[k+5])>1e-5)return false;}
        return true;
    }
    private void remember(Vec3[] c,Vec3[][] m){anchor=new double[c.length*6];for(int i=0;i<c.length;i++){int k=i*6;Vec3 a=c[i],b=m[i][0];anchor[k]=a.x;anchor[k+1]=a.y;anchor[k+2]=a.z;anchor[k+3]=b.x;anchor[k+4]=b.y;anchor[k+5]=b.z;}}
    boolean sleeping(){return sleeping;}
    void add(Vec3 root,Vec3 p0,Vec3 p1,Vec3 p2,Vec3 p3,Vec3 normal,double width,int color0,int color1,int color2,boolean three){cur.add(root,p0,p1,p2,p3,normal,width,color0,color1,color2,three);}
    void finish(){if(prev.size!=cur.size)interpolate=false;}
    void draw(PoseStack pose,VertexConsumer out,int light,Vec3 root,Vec3 camera,double fraction){
        double t=interpolate && Double.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):1;
        double[] xyz=new double[12];
        for(int h=0;h<cur.size;h++){
            int k=h*STRIDE;float[] c=cur.data,p=prev.data;
            for(int i=0;i<12;i++)xyz[i]=(interpolate?p[k+i]+(c[k+i]-p[k+i])*t:c[k+i])+(i%3==0?root.x:i%3==1?root.y:root.z);
            double nx=c[k+12],ny=c[k+13],nz=c[k+14],width=c[k+15];
            if(interpolate){nx=p[k+12]+(nx-p[k+12])*t;ny=p[k+13]+(ny-p[k+13])*t;nz=p[k+14]+(nz-p[k+14])*t;width=p[k+15]+(width-p[k+15])*t;}
            double dx=xyz[9]-xyz[0],dy=xyz[10]-xyz[1],dz=xyz[11]-xyz[2];
            double vx=camera.x-xyz[6],vy=camera.y-xyz[7],vz=camera.z-xyz[8];
            double ax=dy*vz-dz*vy,ay=dz*vx-dx*vz,az=dx*vy-dy*vx,n=Math.sqrt(ax*ax+ay*ay+az*az);
            if(n<1e-9){ax=1;ay=0;az=0;n=1;} ax/=n;ay/=n;az/=n;
            int ci=h*3,col0=cur.colors[ci],col1=cur.colors[ci+1],col2=cur.colors[ci+2];
            quad(pose,out,light,xyz,0,3,ax,ay,az,width,width*.75,col0,col1,nx,ny,nz);
            if(cur.flags[h]!=0){int cm=mix(col1,col2);quad(pose,out,light,xyz,3,6,ax,ay,az,width*.75,width*.40,col1,cm,nx,ny,nz);quad(pose,out,light,xyz,6,9,ax,ay,az,width*.40,width*.05,cm,col2,nx,ny,nz);}
            else quad(pose,out,light,xyz,3,9,ax,ay,az,width*.75,width*.05,col1,col2,nx,ny,nz);
        }
    }
    private static int mix(int a,int b){int r=(((a>>16)&255)+((b>>16)&255)+1)/2,g=(((a>>8)&255)+((b>>8)&255)+1)/2,bl=((a&255)+(b&255)+1)/2;return (r<<16)|(g<<8)|bl;}
    private static void quad(PoseStack p,VertexConsumer c,int light,double[] x,int a,int b,double ax,double ay,double az,double w0,double w1,int ca,int cb,double nx,double ny,double nz){
        vertex(p,c,light,x[a]+ax*w0,x[a+1]+ay*w0,x[a+2]+az*w0,ca,nx,ny,nz);
        vertex(p,c,light,x[b]+ax*w1,x[b+1]+ay*w1,x[b+2]+az*w1,cb,nx,ny,nz);
        vertex(p,c,light,x[b]-ax*w1,x[b+1]-ay*w1,x[b+2]-az*w1,cb,nx,ny,nz);
        vertex(p,c,light,x[a]-ax*w0,x[a+1]-ay*w0,x[a+2]-az*w0,ca,nx,ny,nz);
    }
    private static void vertex(PoseStack pose,VertexConsumer c,int light,double x,double y,double z,int rgb,double nx,double ny,double nz){
        c.vertex(pose.last().pose(),(float)x,(float)y,(float)z).color((rgb>>16)&255,(rgb>>8)&255,rgb&255,255)
                .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal((float)nx,(float)ny,(float)nz).endVertex();
    }
}
