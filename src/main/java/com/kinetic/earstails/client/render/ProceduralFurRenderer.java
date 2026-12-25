package com.kinetic.earstails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.kinetic.earstails.physics.TailPhysicsEngine;
import com.kinetic.earstails.client.FurClientOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Surface-rooted procedural strands; no textured fur shells or independent hair collisions. */
final class ProceduralFurRenderer {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("faradayears", "textures/entity/natural_ears_white.png");
    private ProceduralFurRenderer() {}
    static void render(PoseStack pose, MultiBufferSource source, boolean near, int light,
                       TailPhysicsEngine.TailChainInstance inst, Vec3[] centers, Vec3[][] mesh, int[] colors,
                       int sides, int subdivisions, int activeSegments, int tailCount,
                       boolean firstPerson, Vec3 root, Vec3 spineDir, Vec3 camera, int furSlot,
                       float widthScale, float lengthScale, double coreScale) {
        int m=centers.length;
        if(m<2 || sides<3 || activeSegments<1 || !FurClientOptions.drawFur()) return;
        // Volumetric mode renders five visually distinct layers. Give EACH layer
        // the same fur budget as a single tail; ordinary multi-tail mode retains
        // its previous shared budget. The distance LOD remains unchanged.
        int layers=tailCount==10 ? 1 : Math.max(1,Math.min(TailPhysicsEngine.MAX_TAILS,tailCount));
        // Stable count: depends on configured size, not on moving mesh area each frame.
        double configuredSize=Math.sqrt(Math.max(0.25D,widthScale)*Math.max(0.25D,lengthScale));
        if(!Double.isFinite(configuredSize)) return;
        double densityScale=Math.min(1.0D,Math.max(0.5D,configuredSize));
        int quadBudget=(int)((near?18000:4500)*densityScale*(FurClientOptions.density()/100.0D));
        // Three out of four are economical two-section undercoat strands;
        // every fourth is a three-section guard hair. Hard budget includes both.
        int perGroup=quadBudget/(layers*48);
        int children=perGroup*4/9;
        while(children>0 && 2*children+(children+3)/4>perGroup) children--;
        if(children<1) return;
        double radiusSum=0.0D;
        for(int j=0;j<m;j++) radiusSum+=mesh[j][0].subtract(centers[j]).length();
        double averageRadius=radiusSum/m;
        // Arc length is built once per layer per frame, not once per strand.
        // Root seeds stay deterministic; on deformation their mesh parameter can
        // move smoothly in order to retain even distance-based coverage.
        double[] arc=new double[m];
        for(int j=1;j<m;j++) arc[j]=arc[j-1]+centers[j].subtract(centers[j-1]).length();
        if(!Double.isFinite(arc[m-1]) || arc[m-1]<1.0E-8D) return;
        // The visible end uses exactly the (V0, Vi, Vi+1) triangle fan.
        // Weight sampling by triangle area, not triangle number.
        double[] capArea=new double[sides-2];
        for(int i=1;i<sides-1;i++) {
            double area=mesh[m-1][i].subtract(mesh[m-1][0]).cross(mesh[m-1][i+1].subtract(mesh[m-1][0])).length();
            capArea[i-1]=area+(i>1 ? capArea[i-2] : 0.0D);
        }
        // Preserve the original configured plume scale even though the visible emitter is thinner.
        // Use the same curved strands, enlarged rather than replacing them with shells.
        double referenceRadius=averageRadius/Math.max(0.5D,coreScale);
        double furLength=3.0D*Math.min(0.36D,Math.max(0.10D,referenceRadius*0.85D));
        Vec3[][] midGuide=new Vec3[6][8], tipGuide=new Vec3[6][8];
        for(int g=0;g<6;g++) {
            int row=Math.min(m-1,(int)Math.round(rowAtDistance(arc,0.075D+0.88D*g/5.0D)));
            for(int sector=0;sector<8;sector++) {
                int side=Math.min(sides-1,(int)Math.round(sector*sides/8.0D));
                Vec3 radial=mesh[row][side].subtract(centers[row]).normalize();
                int group=(g*8+sector)*2;
                midGuide[g][sector]=FurMotion.sample(inst,furSlot,group,mesh[row][side].add(radial.scale(furLength*0.50D)));
                tipGuide[g][sector]=FurMotion.sample(inst,furSlot,group+1,mesh[row][side].add(radial.scale(furLength)));
            }
        }
        FurGroundCollider ground = new FurGroundCollider(ProceduralTailRenderer.IS_IN_GUI_PREVIEW ? null : Minecraft.getInstance().level);
        VertexConsumer out=source.getBuffer(FurRenderTypes.get());
        for(int g=0;g<6;g++) for(int sector=0;sector<8;sector++) {
            int cell=g*8+sector;
            double guideAngle=(random01(cell,0x2468ace1)-0.5D)*0.28D;
            double guideBend=(random01(cell,0x1234a67d)-0.5D)*0.28D;
            Vec3 midLag=midGuide[g][sector], tipLag=tipGuide[g][sector];
            for(int h=0;h<children;h++) {
                int seed=cell*10007+h*131+furSlot*0x19d8a3b5;
                boolean onCap=random01(seed,0x2be73057)<0.035D && capArea[sides-3]>1.0E-12D;
                double along=0.005D+0.99D*(g+random01(seed,0x12345671))/6.0D;
                double around=(sector+random01(seed,0x39456acd))*sides/8.0D;
                double row=onCap ? m-1.0D : rowAtDistance(arc,along);
                int j=Math.min(m-2,(int)row), side=Math.min(sides-1,(int)around), next=(side+1)%sides;
                double t=row-j, f=around-side;
                Vec3 center=mix(centers[j],centers[j+1],t);
                Vec3 tangent=centers[j+1].subtract(centers[j]).normalize();
                Vec3 across=mesh[j][next].subtract(mesh[j][side]).normalize();
                Vec3 surface;
                if(onCap) {
                    double pick=random01(seed,0x12bf4571)*capArea[sides-3];
                    int tri=0;while(tri<capArea.length-1 && pick>capArea[tri]) tri++;
                    double u=Math.sqrt(random01(seed,0x3d8e4671)), v=random01(seed,0x5f6c1023);
                    surface=mesh[m-1][0].scale(1.0D-u).add(mesh[m-1][tri+1].scale(u*(1.0D-v))).add(mesh[m-1][tri+2].scale(u*v));
                    along=1.0D;
                } else {
                    // A quad consists of (a,b,c) and (a,c,d): both branches
                    // place roots on the actual rendered triangles.
                    Vec3 a=mesh[j][side], b=mesh[j+1][side], c=mesh[j+1][next], d=mesh[j][next];
                    surface = f<=t ? a.scale(1.0D-t).add(b.scale(t-f)).add(c.scale(f))
                            : a.scale(1.0D-f).add(c.scale(t)).add(d.scale(f-t));
                }
                Vec3 radial=surface.subtract(center).normalize();
                if(radial.lengthSqr()<1.0E-8D) radial=mesh[j][side].subtract(centers[j]).normalize();
                Vec3 normal=onCap ? tangent.scale(0.70D).add(radial.scale(0.30D)).normalize() : radial;
                double angle=guideAngle+(random01(seed,0x1851cc91)-0.5D)*0.14D;
                Vec3 direction=onCap ? tangent : tangent.scale(Math.cos(angle)).add(across.scale(Math.sin(angle))).normalize();
                boolean guard=(h % 4)==0;
                double variation=random01(seed,0x62a56b39);
                // Preserve a smoothly introduced minimum near the tip, rather
                // than letting the thinning core make all tip hairs vanish.
                double x=Math.max(0.0D,Math.min(1.0D,(along-0.55D)/0.30D));
                double tipFloor=averageRadius*0.70D*x*x*(3.0D-2.0D*x);
                double localRadius=Math.max(surface.subtract(center).length(),tipFloor)*(0.50D/Math.max(0.50D,coreScale));
                double reach=Math.min(0.30D, localRadius*(guard ? 1.35D+0.60D*variation : 0.65D+0.55D*variation));
                double lagWeight=Math.min(0.65D,Math.max(0.12D,reach/0.40D));
                double bend=guideBend+(random01(seed,0x15c4fa91)-0.5D)*0.10D;
                // Rising from the skin, then bending in the base-to-tip direction.
                Vec3 hairMidLag=onCap ? midGuide[5][sector] : midLag;
                Vec3 hairTipLag=onCap ? tipGuide[5][sector] : tipLag;
                Vec3 p0=surface;
                Vec3 p1=p0.add(normal.scale(reach*0.15D)).add(direction.scale(reach*0.40D)).add(hairMidLag.scale(0.20D*lagWeight));
                Vec3 p2=p0.add(normal.scale(reach*0.44D)).add(direction.scale(reach*0.90D)).add(across.scale(reach*bend*0.18D)).add(hairMidLag.scale(0.65D*lagWeight));
                // In the plume's last third, fan the actual strands radially instead of forming a needle.
                double softTip=tailCount==10 ? Math.max(0.0D,Math.min(1.0D,(along-0.64D)/0.36D)) : 0.0D;
                softTip=softTip*softTip*(3.0D-2.0D*softTip);
                Vec3 p3=p0.add(normal.scale(reach*(0.58D+0.62D*softTip)))
                        .add(direction.scale(reach*(1.45D-0.46D*softTip)))
                        .add(across.scale(reach*(bend*0.35D+(random01(seed,0x3aac7623)-0.5D)*0.30D*softTip)))
                        .add(hairTipLag.scale(0.90D*lagWeight));
                // Only lift a crossing of a solid block top; roots remain attached.
                p1=ground.lift(p0,p1);if(guard) p2=ground.lift(p0,p2);p3=ground.lift(p0,p3);
                Vec3 view=camera.subtract(p2).normalize(), axis=p3.subtract(p0).cross(view).normalize();
                if(axis.lengthSqr()<1.0E-8D) axis=across;
                double width=0.00115D+0.00045D*random01(seed,0x4526b927);
                Vec3 w0=axis.scale(width),w1=axis.scale(width*0.75D),w2=axis.scale(width*0.40D),w3=axis.scale(width*0.05D);
                Vec3 a0=p0.add(w0),b0=p0.subtract(w0),a1=p1.add(w1),b1=p1.subtract(w1);
                Vec3 a2=p2.add(w2),b2=p2.subtract(w2),a3=p3.add(w3),b3=p3.subtract(w3);
                // Mix nearby coat colours with a small stable root-wise offset.
                double colourRow=Math.max(0.0D,Math.min(m-1.0D,row+(random01(seed,0x719f4161)-0.5D)*3.0D));
                int ca=Math.min(m-2,(int)colourRow);
                int hairColor=mixColor(colors[ca],colors[ca+1],colourRow-ca);
                int rgbR=(hairColor>>16)&255,rgbG=(hairColor>>8)&255,rgbB=hairColor&255;
                double lum=0.2126D*rgbR+0.7152D*rgbG+0.0722D*rgbB;
                double dark=Math.max(0.0D,Math.min(1.0D,(90.0D-lum)/90.0D));
                double tint=dark*(0.045D+0.025D*random01(seed,0x2ac43a85));
                int hairMid=mixColor(hairColor,0xb6aaa0,tint*0.45D);
                int hairTip=mixColor(hairColor,0xb6aaa0,tint);
                if(!firstPerson || visibleFromFirstPerson(a0,a1,b1,b0,root,spineDir,camera))
                    ProceduralTailRenderer.quadUVGradient(pose,out,a0,a1,b1,b0,hairColor,hairMid,light,normal);
                if(guard) {
                    if(!firstPerson || visibleFromFirstPerson(a1,a2,b2,b1,root,spineDir,camera))
                        ProceduralTailRenderer.quadUVGradient(pose,out,a1,a2,b2,b1,hairMid,mixColor(hairMid,hairTip,0.5D),light,normal);
                    if(!firstPerson || visibleFromFirstPerson(a2,a3,b3,b2,root,spineDir,camera))
                        ProceduralTailRenderer.quadUVGradient(pose,out,a2,a3,b3,b2,mixColor(hairMid,hairTip,0.5D),hairTip,light,normal);
                } else if(!firstPerson || visibleFromFirstPerson(a1,a3,b3,b1,root,spineDir,camera)) {
                    ProceduralTailRenderer.quadUVGradient(pose,out,a1,a3,b3,b1,hairMid,hairTip,light,normal);
                }
            }
        }
    }
    // Map a distance fraction to a stable interpolated row in the existing mesh.
    private static double rowAtDistance(double[] arc,double fraction) {
        double target=Math.max(0.0D,Math.min(1.0D,fraction))*arc[arc.length-1];
        int lo=0,hi=arc.length-1;
        while(lo+1<hi) { int mid=(lo+hi)>>>1; if(arc[mid]<=target) lo=mid; else hi=mid; }
        double span=arc[hi]-arc[lo];
        return lo+(span>1.0E-12D ? (target-arc[lo])/span : 0.0D);
    }
    private static int mixColor(int a,int b,double t) {
        int r=(int)Math.round(((a>>16)&255)*(1.0D-t)+((b>>16)&255)*t);
        int g=(int)Math.round(((a>>8)&255)*(1.0D-t)+((b>>8)&255)*t);
        int blue=(int)Math.round((a&255)*(1.0D-t)+(b&255)*t);
        return (r<<16)|(g<<8)|blue;
    }
    private static Vec3 mix(Vec3 a,Vec3 b,double t) {return a.scale(1.0D-t).add(b.scale(t));}
    private static double random01(int i,int salt) {
        int x=i+salt;x^=x>>>16;x*=0x7feb352d;x^=x>>>15;x*=0x846ca68b;x^=x>>>16;
        return (x & 0x00ffffff)/16777215.0D;
    }
    // Clip whole faces against the established root plane and a conservative camera AABB.
    static boolean visibleFromFirstPerson(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 root, Vec3 spineDir, Vec3 camera) {
        if(a.subtract(root).dot(spineDir)<0.12D || b.subtract(root).dot(spineDir)<0.12D ||
           c.subtract(root).dot(spineDir)<0.12D || d.subtract(root).dot(spineDir)<0.12D) return false;
        double minX=Math.min(Math.min(a.x,b.x),Math.min(c.x,d.x)), maxX=Math.max(Math.max(a.x,b.x),Math.max(c.x,d.x));
        double minY=Math.min(Math.min(a.y,b.y),Math.min(c.y,d.y)), maxY=Math.max(Math.max(a.y,b.y),Math.max(c.y,d.y));
        double minZ=Math.min(Math.min(a.z,b.z),Math.min(c.z,d.z)), maxZ=Math.max(Math.max(a.z,b.z),Math.max(c.z,d.z));
        double dx=Math.max(0.0D,Math.max(minX-camera.x,camera.x-maxX));
        double dy=Math.max(0.0D,Math.max(minY-camera.y,camera.y-maxY));
        double dz=Math.max(0.0D,Math.max(minZ-camera.z,camera.z-maxZ));
        return dx*dx+dy*dy+dz*dz >= 0.36D*0.36D;
    }
}
