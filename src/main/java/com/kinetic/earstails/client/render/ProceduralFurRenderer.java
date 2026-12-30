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
                       float widthScale, float lengthScale, double coreScale, int species) {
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
        boolean realistic=FurClientOptions.realisticStyle();
        int quadBudget=(int)((near?18000:4500)*densityScale*(FurClientOptions.density()/100.0D));
        if(ProceduralTailRenderer.IS_IN_CATALOG_PREVIEW) quadBudget=Math.min(quadBudget, 4500);
        // Fluffy retains the alpha2 two-/three-section budget. Realistic uses
        // three sections for every hair for a smoother bend, within the same cap.
        int perGroup=quadBudget/(layers*48);
        int children=realistic ? perGroup/3 : perGroup*4/9;
        while(!realistic && children>0 && 2*children+(children+3)/4>perGroup) children--;
        if(children<1) return;
        // First-person clipping and GUI preview remain on the established per-frame path.
        boolean cacheable=!firstPerson && !ProceduralTailRenderer.IS_IN_GUI_PREVIEW;
        FurStrandCache cache=cacheable ? FurStrandCache.get(inst,furSlot) : null;
        if(cache!=null) {
            int key=java.util.Objects.hash(sides,subdivisions,activeSegments,tailCount,children,near,realistic,species,
                    Float.floatToIntBits(widthScale),Float.floatToIntBits(lengthScale),
                    (int)Math.round(coreScale*512.0D),java.util.Arrays.hashCode(colors));
            if(!cache.begin(inst.renderTick,key,centers,mesh,inst.renderWetness,FurMotion.settled(inst,furSlot))) {
                if(cache.sleeping()) FurMotion.keepAlive(inst,furSlot);
                cache.draw(pose,source.getBuffer(FurRenderTypes.get()),light,centers[0],camera,inst.renderPartial);
                return;
            }
        }
        double radiusSum=0.0D;
        for(int j=0;j<m;j++) radiusSum+=mesh[j][0].subtract(centers[j]).length();
        double averageRadius=radiusSum/m;
        // Arc length is built once per layer per frame, not once per strand.
        // Root seeds stay deterministic; on deformation their mesh parameter can
        // move smoothly in order to retain even distance-based coverage.
        double[] arc=new double[m];
        for(int j=1;j<m;j++) arc[j]=arc[j-1]+centers[j].subtract(centers[j-1]).length();
        if(!Double.isFinite(arc[m-1]) || arc[m-1]<1.0E-8D) return;
        // Estimate bending once per row. This only adjusts visual hair on the
        // concave side of a bend; it never moves the underlying physics chain.
        // The centerline already follows Catmull-Rom in the tail renderer.
        // Smooth/interpolate its vertex tangents instead of selecting one segment direction.
        Vec3[] tangentRows=new Vec3[m];
        for(int j=0;j<m;j++) {
            Vec3 tangent=centers[Math.min(m-1,j+1)].subtract(centers[Math.max(0,j-1)]);
            tangentRows[j]=tangent.lengthSqr()>1.0E-12D ? tangent.normalize() : (j>0 ? tangentRows[j-1] : new Vec3(0,0,1));
            // The wider window includes centers[0], the socket, and fades out
            // over the first two segments. It changes hair direction only.
            int window=Math.max(1,subdivisions);
            Vec3 wider=centers[Math.min(m-1,j+window)].subtract(centers[Math.max(0,j-window)]);
            if(wider.lengthSqr()>1.0E-12D) {
                double q=Math.min(1.0D,j/(2.0D*window));
                double weight=1.0D-q*q*(3.0D-2.0D*q);
                Vec3 blended=mix(tangentRows[j],wider.normalize(),weight);
                if(blended.lengthSqr()>1.0E-12D) tangentRows[j]=blended.normalize();
            }
        }
        Vec3[] bendRows=new Vec3[m];
        bendRows[0]=Vec3.ZERO; bendRows[m-1]=Vec3.ZERO;
        for(int j=1;j<m-1;j++) {
            Vec3 before=centers[j].subtract(centers[j-1]).normalize();
            Vec3 after=centers[j+1].subtract(centers[j]).normalize();
            bendRows[j]=after.subtract(before);
        }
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
            for(int h=0;h<children;h++) {
                int seed=cell*10007+h*131+furSlot*0x19d8a3b5;
                boolean onCap=random01(seed,0x2be73057)<0.035D && capArea[sides-3]>1.0E-12D;
                double along=0.005D+0.99D*(g+random01(seed,0x12345671))/6.0D;
                double around=(sector+random01(seed,0x39456acd))*sides/8.0D;
                double row=onCap ? m-1.0D : rowAtDistance(arc,along);
                int j=Math.min(m-2,(int)row), side=Math.min(sides-1,(int)around), next=(side+1)%sides;
                double t=row-j, f=around-side;
                Vec3 center=mix(centers[j],centers[j+1],t);
                Vec3 tangent=mix(tangentRows[j],tangentRows[j+1],t).normalize();
                if(tangent.lengthSqr()<1.0E-12D) tangent=tangentRows[j];
                Vec3 across=mix(mesh[j][next].subtract(mesh[j][side]),mesh[j+1][next].subtract(mesh[j+1][side]),t).normalize();
                if(across.lengthSqr()<1.0E-12D) across=mesh[j][next].subtract(mesh[j][side]).normalize();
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
                // Blend neighbouring guide angles and lag continuously across cell boundaries.
                double guideAngle=(guideNoise(along,around/sides,0x2468ace1)-0.5D)*0.28D;
                double guideBend=(guideNoise(along,around/sides,0x1234a67d)-0.5D)*0.28D;
                Vec3 midLag=guideVector(midGuide,along,around/sides);
                Vec3 tipLag=guideVector(tipGuide,along,around/sides);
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
                // New species alter guard hair length without modifying the legacy coat.
                double coat=species==1 ? 1.22D : species==2 ? 0.95D : species==3 ? 0.38D : species==4 ? 0.32D : species==5 ? 0.55D : 1.0D;
                if (species>=6) {
                    switch(species) {
                        case 6: coat=.20D; break; // short deer coat
                        case 7: coat=1.15D; break; // horse tail hair
                        case 8: coat=.45D; break;
                        case 9: coat=.90D; break;
                        case 10: coat=1.35D; break;
                        case 11: coat=.70D; break;
                        case 12: coat=.16D + .94D*Math.max(0D,Math.min(1D,(along-.72D)/.25D)); break;
                        case 13: coat=.30D; break;
                        case 14: coat=1.00D; break;
                        case 15: coat=.05D; break;
                        case 16: coat=.12D + 1.10D*Math.max(0D,Math.min(1D,(along-.68D)/.28D)); break;
                        case 17: coat=.60D; break;
                        case 18: coat=.20D; break;
                        case 19: coat=.04D; break;
                        case 20: coat=.04D; break;
                        case 21: coat=.14D; break;
                        case 22: coat=.32D; break;
                        default: break;
                    }
                }
                reach*=coat;
                Vec3 localBend=mix(bendRows[j],bendRows[j+1],t);
                // A bounded response, tapering to zero for a straight or convex side.
                double concavity=onCap ? 0.0D : Math.max(0.0D,Math.min(1.0D,localBend.dot(radial)*6.0D));
                double lagWeight=Math.min(0.65D,Math.max(0.12D,reach/0.40D));
                double bend=guideBend+(random01(seed,0x15c4fa91)-0.5D)*0.10D;
                // Rising from the skin, then bending in the base-to-tip direction.
                Vec3 hairMidLag=midLag;
                Vec3 hairTipLag=tipLag;
                Vec3 p0=surface;
                if (species==5) direction=direction.scale(0.55D).add(normal.scale(0.45D)).normalize();
                else if (species==3 || species==4 || species==22) direction=direction.scale(0.93D).add(normal.scale(0.07D)).normalize();
                Vec3 p1=p0.add(normal.scale(reach*0.15D)).add(direction.scale(reach*0.40D)).add(hairMidLag.scale(0.20D*lagWeight));
                Vec3 p2=p0.add(normal.scale(reach*(0.44D+0.20D*concavity))).add(direction.scale(reach*0.90D)).add(across.scale(reach*bend*0.18D)).add(hairMidLag.scale(0.65D*lagWeight));
                // In the plume's last third, fan the actual strands radially instead of forming a needle.
                double softTip=tailCount==10 ? Math.max(0.0D,Math.min(1.0D,(along-0.64D)/0.36D)) : 0.0D;
                softTip=softTip*softTip*(3.0D-2.0D*softTip);
                Vec3 p3=p0.add(normal.scale(reach*(0.58D+0.62D*softTip+0.42D*concavity)))
                        .add(direction.scale(reach*(1.45D-0.46D*softTip)))
                        .add(across.scale(reach*(bend*0.35D+(random01(seed,0x3aac7623)-0.5D)*0.30D*softTip)))
                        .add(hairTipLag.scale(0.90D*lagWeight));
                if(realistic) {
                    // Softer coat with subtle sag; world -Y is gravity in tail world coordinates.
                    // Quantized, deterministic nearby root cells form loose clumps, not one huge bundle.
                    double longitudinal=((Math.floor(along*36.0D)+0.5D)/36.0D-along)*arc[m-1];
                    double aroundUnit=around/sides;
                    double circumferential=((Math.floor(aroundUnit*64.0D)+0.5D)/64.0D-aroundUnit)
                            *2.0D*Math.PI*localRadius;
                    double limit=reach*0.22D;
                    longitudinal=Math.max(-limit,Math.min(limit,longitudinal));
                    circumferential=Math.max(-limit,Math.min(limit,circumferential));
                    Vec3 clump=tangent.scale(longitudinal).add(across.scale(circumferential));
                    p1=p1.add(normal.scale(-reach*.035D)).add(clump.scale(.12D)).add(new Vec3(0,-reach*.025D,0));
                    p2=p2.add(normal.scale(-reach*.12D)).add(clump.scale(.40D)).add(new Vec3(0,-reach*.10D,0));
                    p3=p3.add(normal.scale(-reach*.20D)).add(clump.scale(.75D)).add(new Vec3(0,-reach*.22D,0));
                }
                // Wet strands draw closer to the skin, gather into small clumps and sag.
                double wet=Math.max(0.0D,Math.min(1.0D,inst.renderWetness));
                if(wet>0.0D) {
                    double aroundUnit=around/sides;
                    double alongPull=((Math.floor(along*36.0D)+0.5D)/36.0D-along)*arc[m-1];
                    double sidePull=((Math.floor(aroundUnit*64.0D)+0.5D)/64.0D-aroundUnit)*2.0D*Math.PI*localRadius;
                    double lim=reach*0.25D;
                    Vec3 clump=tangent.scale(Math.max(-lim,Math.min(lim,alongPull)))
                        .add(across.scale(Math.max(-lim,Math.min(lim,sidePull))));
                    p1=wetPoint(p0,p1,normal,clump,wet,.30D,reach);
                    p2=wetPoint(p0,p2,normal,clump,wet,.65D,reach);
                    p3=wetPoint(p0,p3,normal,clump,wet,1.0D,reach);
                }
                // Only lift a crossing of a solid block top; roots remain attached.
                p1=ground.lift(p0,p1);if(guard || realistic) p2=ground.lift(p0,p2);p3=ground.lift(p0,p3);
                Vec3 view=camera.subtract(p2).normalize(), axis=p3.subtract(p0).cross(view).normalize();
                if(axis.lengthSqr()<1.0E-8D) axis=across;
                double width=0.00115D+0.00045D*random01(seed,0x4526b927);
                Vec3 w0=axis.scale(width),w1=axis.scale(width*0.75D),w2=axis.scale(width*0.40D),w3=axis.scale(width*0.05D);
                Vec3 a0=p0.add(w0),b0=p0.subtract(w0),a1=p1.add(w1),b1=p1.subtract(w1);
                Vec3 a2=p2.add(w2),b2=p2.subtract(w2),a3=p3.add(w3),b3=p3.subtract(w3);
                // Mix nearby coat colours with a small stable root-wise offset.
                double colourRow=Math.max(0.0D,Math.min(m-1.0D,row+(random01(seed,0x719f4161)-0.5D)*((species==4 || species==22) ? .30D : 3.0D)));
                int ca=Math.min(m-2,(int)colourRow);
                int hairColor=mixColor(colors[ca],colors[ca+1],colourRow-ca);
                int rgbR=(hairColor>>16)&255,rgbG=(hairColor>>8)&255,rgbB=hairColor&255;
                double lum=0.2126D*rgbR+0.7152D*rgbG+0.0722D*rgbB;
                double dark=Math.max(0.0D,Math.min(1.0D,(90.0D-lum)/90.0D));
                double tint=dark*(0.045D+0.025D*random01(seed,0x2ac43a85));
                int hairRoot=hairColor;
                int hairMid=mixColor(hairColor,0xb6aaa0,tint*0.45D);
                int hairTip=mixColor(hairColor,0xb6aaa0,tint);
                if(realistic) {
                    double otherRow=Math.max(0.0D,Math.min(m-1.0D,colourRow+(random01(seed,0x3712a345)-0.5D)*((species==4 || species==22) ? .80D : 8.0D)));
                    int otherIndex=Math.min(m-2,(int)otherRow);
                    int neighbor=mixColor(colors[otherIndex],colors[otherIndex+1],otherRow-otherIndex);
                    hairRoot=mixColor(hairColor,0x000000,0.10D);
                    hairTip=mixColor(hairTip,neighbor,(species==4 || species==22) ? 0.12D : 0.38D);
                    hairMid=mixColor(hairRoot,hairTip,0.52D);
                }
                if(cache!=null) {
                    cache.add(centers[0],p0,p1,p2,p3,normal,width,hairRoot,hairMid,hairTip,guard||realistic);
                    continue;
                }
                if(!firstPerson || visibleFromFirstPerson(a0,a1,b1,b0,root,spineDir,camera))
                    ProceduralTailRenderer.quadUVGradient(pose,out,a0,a1,b1,b0,hairRoot,hairMid,light,normal);
                if(guard || realistic) {
                    if(!firstPerson || visibleFromFirstPerson(a1,a2,b2,b1,root,spineDir,camera))
                        ProceduralTailRenderer.quadUVGradient(pose,out,a1,a2,b2,b1,hairMid,mixColor(hairMid,hairTip,0.5D),light,normal);
                    if(!firstPerson || visibleFromFirstPerson(a2,a3,b3,b2,root,spineDir,camera))
                        ProceduralTailRenderer.quadUVGradient(pose,out,a2,a3,b3,b2,mixColor(hairMid,hairTip,0.5D),hairTip,light,normal);
                } else if(!firstPerson || visibleFromFirstPerson(a1,a3,b3,b1,root,spineDir,camera)) {
                    ProceduralTailRenderer.quadUVGradient(pose,out,a1,a3,b3,b1,hairMid,hairTip,light,normal);
                }
            }
        }
        if(cache!=null) {
            cache.finish();
            cache.draw(pose,out,light,centers[0],camera,inst.renderPartial);
        }
    }
    // Sample the 6x8 group grid with smooth weights, including the wrapped seam.
    private static Vec3 wetPoint(Vec3 root,Vec3 point,Vec3 normal,Vec3 clump,double wet,double weight,double reach) {
        double lift=Math.max(0.0D,point.subtract(root).dot(normal));
        return point.add(normal.scale(-lift*0.42D*wet)).add(clump.scale(weight*0.65D*wet))
                .add(new Vec3(0,-reach*0.15D*wet*weight,0));
    }
    private static double guideAxis(double x) {return x*x*(3.0D-2.0D*x);}
    private static double guideNoise(double along,double around,int salt) {
        double a=Math.max(0.0D,Math.min(5.0D,along*6.0D-0.5D));
        double b=around*8.0D-0.5D; b-=Math.floor(b/8.0D)*8.0D;
        int g=(int)a, h=(int)b, nextG=Math.min(5,g+1), nextH=(h+1)%8;
        double x=guideAxis(a-g),y=guideAxis(b-h);
        double n00=random01(g*8+h,salt),n01=random01(g*8+nextH,salt);
        double n10=random01(nextG*8+h,salt),n11=random01(nextG*8+nextH,salt);
        return (n00*(1.0D-y)+n01*y)*(1.0D-x)+(n10*(1.0D-y)+n11*y)*x;
    }
    private static Vec3 guideVector(Vec3[][] guides,double along,double around) {
        double a=Math.max(0.0D,Math.min(5.0D,along*6.0D-0.5D));
        double b=around*8.0D-0.5D; b-=Math.floor(b/8.0D)*8.0D;
        int g=(int)a,h=(int)b,nextG=Math.min(5,g+1),nextH=(h+1)%8;
        double x=guideAxis(a-g),y=guideAxis(b-h);
        double w00=(1.0D-x)*(1.0D-y),w01=(1.0D-x)*y,w10=x*(1.0D-y),w11=x*y;
        Vec3 v00=guides[g][h],v01=guides[g][nextH],v10=guides[nextG][h],v11=guides[nextG][nextH];
        return new Vec3(v00.x*w00+v01.x*w01+v10.x*w10+v11.x*w11,
                        v00.y*w00+v01.y*w01+v10.y*w10+v11.y*w11,
                        v00.z*w00+v01.z*w01+v10.z*w10+v11.z*w11);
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
