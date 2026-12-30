package com.yellowfire.faradayears.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yellowfire.faradayears.capability.PlayerEarsTailData;
import com.yellowfire.faradayears.client.FurClientOptions;
import com.yellowfire.faradayears.physics.TailPhysicsEngine;
import net.minecraft.world.phys.Vec3;

/** Experimental low-poly curved ears, with grouped visual fur; not a UV editor. */
public final class NaturalEarRenderer {
    private NaturalEarRenderer() {}

    public static void render(PoseStack pose, VertexConsumer out, int light,
                              PlayerEarsTailData data, TailPhysicsEngine.PlayerPhysicsData physics, int furDetail, boolean furOnly) {
        int shape = com.yellowfire.faradayears.physics.EarShapes.effective(data.getEarShape(),data.getSpeciesProfile());
        for (int side = 0; side < 2; side++) {
            boolean left = side == 0;
            float pitch = data.getEarRotX() + (left ? physics.smoothLeftEarPitch : physics.smoothRightEarPitch);
            float roll = data.getEarRotZ() + (left ? physics.smoothLeftEarRoll : physics.smoothRightEarRoll);
            float yaw = data.getEarRotY() + (left ? physics.smoothEarSoundYaw : -physics.smoothEarSoundYaw);
            pose.pushPose();
            double earAnchor = shape==16 ? 1.9D : 2.0D;
            pose.translate((left ? earAnchor : -earAnchor) / 16.0, -8.0 / 16.0, -0.2 / 16.0);
            pose.mulPose(com.mojang.math.Vector3f.XP.rotationDegrees(4.6f + pitch));
            pose.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees((left ? -5.7f : 5.7f) + (left ? yaw : -yaw)));
            float baseRoll = (left ? 1 : -1) * com.yellowfire.faradayears.physics.EarShapes.baseRoll(shape);
            pose.mulPose(com.mojang.math.Vector3f.ZP.rotationDegrees(baseRoll + (left ? -roll : roll)));
            pose.scale(data.getEarScaleX(), data.getEarScaleY(), data.getEarScaleZ());
            drawEar(pose, out, light, shape, data.getEarColorPrimary(), data.getEarColorSecondary(), left, pitch, furDetail, furOnly,physics.smoothWetness, data.getSpeciesProfile());
            pose.popPose();
        }
    }

    /** Same ear mesh/material and optional procedural fur as the player layer,
     * in a neutral local pose. Species still determines the tiger-specific shell. */
    public static void renderCatalogEar(PoseStack pose,VertexConsumer out,int light,PlayerEarsTailData data,int shape) {
        int effective=com.yellowfire.faradayears.physics.EarShapes.effective(shape,data.getSpeciesProfile());
        drawEar(pose,out,light,effective,data.getEarColorPrimary(),data.getEarColorSecondary(),true,0,0,false,0,data.getSpeciesProfile());
        if(FurClientOptions.drawFur()) {
            int detail=(int)Math.round(180D*FurClientOptions.density()/100D);
            if(detail>0)drawEar(pose,out,light,effective,data.getEarColorPrimary(),data.getEarColorSecondary(),true,0,detail,true,0,data.getSpeciesProfile());
        }
    }

    private static void drawEar(PoseStack pose, VertexConsumer out, int light, int shape,
                                int outer, int inner, boolean left, float pitch, int furDetail, boolean furOnly, float wet, int species) {
        wet=Math.max(0.0f,Math.min(1.0f,wet));
        if(wet>0) { outer=mixColor(outer,0,0.25D*wet);inner=mixColor(inner,0,0.25D*wet); }
        // Broad, triangular cat/fox cup. Dimensions are measured in world blocks.
        double height = com.yellowfire.faradayears.physics.EarShapes.height(shape);
        double width = com.yellowfire.faradayears.physics.EarShapes.width(shape);
        int rows = 14, cols = 10;
        Vec3[][] front = new Vec3[rows + 1][cols + 1];
        Vec3[][] back = new Vec3[rows + 1][cols + 1];
        for (int j = 0; j <= rows; j++) {
            double t = j / (double) rows;
            for (int i = 0; i <= cols; i++) {
                double u = 2.0 * i / cols - 1.0;
                front[j][i] = surface(t, u, height, width, shape, false);
                back[j][i] = surface(t, u, height, width, shape, true);
            }
        }
        if (!furOnly) {
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                if (shape==16) {
                    double t0=j/(double)rows,t1=(j+1)/(double)rows;
                    double u0=2D*i/cols-1D,u1=2D*(i+1)/cols-1D;
                    Vec3 a=front[j][i],b=front[j+1][i],c=front[j+1][i+1],d=front[j][i+1];
                    Vec3 normal=b.subtract(a).cross(d.subtract(a));
                    normal=normal.lengthSqr()<1.0e-12 ? new Vec3(0,0,-1) : normal.normalize();
                    ProceduralTailRenderer.quadUVFour(pose,out,a,b,c,d,
                            TigerEarPattern.frontColor(outer,inner,t0,u0),TigerEarPattern.frontColor(outer,inner,t1,u0),
                            TigerEarPattern.frontColor(outer,inner,t1,u1),TigerEarPattern.frontColor(outer,inner,t0,u1),light,normal);
                } else face(pose,out,front[j][i],front[j+1][i],front[j+1][i+1],front[j][i+1],outer,light);
                int backColor=outer;
                if ((species==4 || species==22) && shape==16) {
                    backColor=tigerBackColor(outer,(j+.5)/rows,2.0*(i+.5)/cols-1.0);
                }
                face(pose,out,back[j][i+1],back[j+1][i+1],back[j+1][i],back[j][i],backColor,light);
            }
            face(pose,out,front[j][0],back[j][0],back[j+1][0],front[j+1][0],outer,light);
            face(pose,out,back[j][cols],front[j][cols],front[j+1][cols],back[j+1][cols],outer,light);
        }
        for (int i=0; i<cols; i++)
            face(pose,out,front[0][i+1],back[0][i+1],back[0][i],front[0][i],outer,light);

        // A softly lightened inset bowl, still driven by the configured inner colour.
        if (shape!=16) {
        int innerRows = 12, innerCols = 10;
        int innerBase = blendTowardWhite(inner, 0.24);
        for (int j=0;j<innerRows;j++) for (int i=0;i<innerCols;i++) {
            double t0=0.12+0.73*j/innerRows, t1=0.12+0.73*(j+1)/innerRows;
            double u0=-0.68+1.36*i/innerCols, u1=-0.68+1.36*(i+1)/innerCols;
            double edge = Math.min((1.0-Math.abs((u0+u1)*0.5)/0.68)*2.6,
                    Math.min(((t0+t1)*0.5-0.12)*14.0,(0.85-(t0+t1)*0.5)*14.0));
            int innerColor = mixColor(outer, innerBase, smoothUnit(edge));
            face(pose,out,innerSurface(t0,u0,height,width,shape),innerSurface(t1,u0,height,width,shape),
                 innerSurface(t1,u1,height,width,shape),innerSurface(t0,u1,height,width,shape),innerColor,light);
        }
        }
        }
        // Shape 0 has actual, local-space tufts, shared by player and catalog.
        // They are decorative hair geometry, not additional physical hitboxes.
        if (!furOnly && shape==0) drawEarTufts(pose,out,light,outer,height,width);
        if (!furOnly || furDetail <= 0) return;
        boolean realistic=FurClientOptions.realisticStyle();
        // All hairs have roots on the cup/outer surface and two short curved ribbon sections.
        // Deterministic root samples, with the same local density slider and distance LOD as tail fur.
        // Keep the approved inner-down budget and seeds. Spend one additional
        // budget on the rear, silhouette and roots, still scaled by LOD/slider.
        for (int index=0; index<furDetail*2; index++) {
            double r0=hairRandom(index,0x1f123bb5), r1=hairRandom(index,0x05491333), r2=hairRandom(index,0x06af251d);
            int extra=(index-furDetail)%10;
            int region=index<furDetail ? index%10 : (extra<7 ? 6 : extra==7 ? 8 : extra==8 ? 9 : 10);
            double t,u; Vec3 a,mid,tip,axis,normal; int rootColor,tipColor;
            if (region<6) { // dense light down growing out from the inner bowl
                t=0.15+0.66*r0;u=-0.68+1.36*r1;
                if (shape==16) {
                    t=.12D+.72D*r0;
                    double y=(t-.47D)/.46D;
                    double half=.72D*Math.sqrt(Math.max(0D,1D-y*y));
                    u=(2D*r1-1D)*half;
                }
                a=innerSurface(t,u,height,width,shape).add(0,0,-0.002);
                // Short, fine down follows the cup rather than long parallel bright strips.
                double sway=(hairRandom(index,0x36c874a1)-0.5)*0.12;
                if (shape==16) {
                    // Fine, short guard hairs fan gently across the inner bowl.
                    double spread=(hairRandom(index,0x732fa451)-.5D)*.25D;
                    mid=innerSurface(Math.min(.94D,t+.035D+.010D*r2),u*.98D+spread*.35D,height,width,shape).add(0,0,-.004D);
                    tip=innerSurface(Math.min(.97D,t+.075D+.030D*r2),u*.94D+spread,height,width,shape).add(0,0,-.009D-.003D*r2);
                } else {
                    mid=innerSurface(Math.min(0.90,t+0.018+0.006*r2),u*0.98+sway*0.2,height,width,shape).add(0,0,-0.006-0.003*r2);
                    tip=innerSurface(Math.min(0.93,t+0.038+0.018*r2),u*0.94+sway,height,width,shape).add(0,0,-0.013-0.009*r2);
                }
                axis=new Vec3(0.00055+0.00025*r2,0,0);normal=new Vec3(0,0,-1);
                double edge=Math.min((1.0-Math.abs(u)/0.68)*2.6,Math.min((t-0.12)*14.0,(0.85-t)*14.0));
                rootColor=shape==16 ? TigerEarPattern.frontColor(outer,inner,t,u)
                        : mixColor(outer,blendTowardWhite(inner,0.24),smoothUnit(edge));
                tipColor=shape==16 ? mixColor(rootColor,0xE5DFD4,.16D+.10D*r2)
                        : blendTowardWhite(rootColor,0.12+0.08*r2);
            } else if (region<8) { // dense rear coat: grows up the ear, not straight out
                t=0.015+0.90*r0;u=-0.97+1.94*r1;
                a=surface(t,u,height,width,shape,true).add(0,0,0.001);
                mid=surface(Math.min(.98,t+.035+.010*r2),u*.99,height,width,shape,true).add(0,0,.004+.002*r2);
                tip=surface(Math.min(.995,t+.090+.035*r2),u*.96,height,width,shape,true)
                        .add(0,-.006*smoothUnit((t-.77)/.20),.010+.006*r2);
                axis=new Vec3(.00062+.00028*r2,0,0);normal=new Vec3(0,0,1);
                rootColor=((species==4 || species==22) && shape==16) ? tigerBackColor(outer,t,u) : outer;
                tipColor=((species==4 || species==22) && shape==16) ? rootColor : outerHairTip(rootColor,r2);
            } else if (region<10) { // edge fringe follows the curving outline toward the tip
                t=0.035+0.88*r0;double sign=region==8 ? -1 : 1;u=sign*(.94+.06*r1);
                a=surface(t,u,height,width,shape,false).add(0,0,-0.001);
                mid=surface(Math.min(.985,t+.035),sign*.985,height,width,shape,false)
                        .add(sign*.0015,-.001,-.002);
                tip=surface(Math.min(.995,t+.095+.020*r2),sign*.97,height,width,shape,false)
                        .add(sign*(.003+.002*r2),-.005-.004*smoothUnit((t-.77)/.20),-.003);
                axis=new Vec3(.00065+.00025*r2,0,0);normal=new Vec3(0,0,-1);
                rootColor=outer;tipColor=outerHairTip(outer,r2);
            } else { // short lower undercoat to soften the seam at the head
                t=0.002+0.075*r0;u=-0.94+1.88*r1;
                a=surface(t,u,height,width,shape,true).add(0,0,.001);
                mid=surface(t+.035,u*.99,height,width,shape,true).add(0,0,.006);
                tip=surface(t+.090+.020*r2,u*.96,height,width,shape,true).add(0,0,.014+.004*r2);
                axis=new Vec3(.00065+.00025*r2,0,0);normal=new Vec3(0,0,1);
                rootColor=((species==4 || species==22) && shape==16) ? tigerBackColor(outer,t,u) : outer;
                tipColor=((species==4 || species==22) && shape==16) ? rootColor : outerHairTip(rootColor,r2);
            }
            double coat=species==1 ? 1.15D : species==2 ? 0.9D : species==3 ? 0.45D : species==4 ? 0.38D : species==5 ? 0.65D : 1.0D;
            if (species>=6) coat=species==22 ? .38D : (species==8 || species==9 || species==10 || species==14 || species==17) ? .65D : .28D;
            if (shape==16 && region<6) coat=.88D;
            mid=a.add(mid.subtract(a).scale(coat)); tip=a.add(tip.subtract(a).scale(coat));
            if(realistic) {
                // Local ear-space approximation: gentle sag and a small pull into neighbouring clumps.
                double center=(Math.floor(a.x/.018)+.5)*.018;
                double pull=Math.max(-.004,Math.min(.004,center-a.x));
                mid=mid.add(pull*.25,.001,0);tip=tip.add(pull*.55,.003,0);
            }
            if(wet>0) {mid=wetEarPoint(a,mid,normal,wet,.5);tip=wetEarPoint(a,tip,normal,wet,1);}
            Vec3 w0=axis,w1=axis.scale(.68),w2=axis.scale(.08);
            ProceduralTailRenderer.quadUVGradient(pose,out,a.add(w0),mid.add(w1),mid.subtract(w1),a.subtract(w0),rootColor,tipColor,light,normal);
            ProceduralTailRenderer.quadUVGradient(pose,out,mid.add(w1),tip.add(w2),tip.subtract(w2),mid.subtract(w1),tipColor,tipColor,light,normal);
        }
        // Extra roots on the actual front-to-back side faces, not on the front edge.
        // Existing approved front/rear hair loop and seed budget above remain intact.
        for (int index=0;index<furDetail;index++) {
            double a0=hairRandom(index,0x45c71923),a1=hairRandom(index,0x13372103),a2=hairRandom(index,0x3a7421b5);
            int col=(index&1)==0 ? 0 : cols; double sign=col==0 ? -1 : 1;
            double t=.012+.94*a0, depth=.04+.92*a1;
            Vec3 root=sidePoint(front,back,rows,col,t,depth);
            Vec3 mid=sidePoint(front,back,rows,col,Math.min(.995,t+.035),depth).add(sign*.0015,-.001,0);
            Vec3 tip=sidePoint(front,back,rows,col,Math.min(1.0,t+.085+.02*a2),depth).add(sign*(.003+.002*a2),-.003,0);
            if(realistic){mid=mid.add(0,.001,0);tip=tip.add(0,.003,0);}
            // A side wall spans Y/Z: width must run through its depth (Z),
            // not along the X face normal, or ribbons disappear side-on.
            Vec3 axis=new Vec3(0,0,.00062+.00028*a2),normal=new Vec3(sign,0,0);
            if(wet>0) {mid=wetEarPoint(root,mid,normal,wet,.5);tip=wetEarPoint(root,tip,normal,wet,1);}
            Vec3 w0=axis,w1=axis.scale(.65),w2=axis.scale(.06);int tipColor=outerHairTip(outer,a2);
            ProceduralTailRenderer.quadUVGradient(pose,out,root.add(w0),mid.add(w1),mid.subtract(w1),root.subtract(w0),outer,tipColor,light,normal);
            ProceduralTailRenderer.quadUVGradient(pose,out,mid.add(w1),tip.add(w2),tip.subtract(w2),mid.subtract(w1),tipColor,tipColor,light,normal);
        }
        // Fine fringe on the front-facing outer bevel, outside the approved
        // inner down (|u| <= .68), softens the visible black rim head-on.
        for(int index=0;index<furDetail/3;index++) {
            double a0=hairRandom(index,0x235129d1),a1=hairRandom(index,0x64513377),a2=hairRandom(index,0x7afc1105);
            double sign=(index&1)==0 ? -1.0 : 1.0;
            double t=.025+.89*a0,u=sign*(.75+.23*a1);
            Vec3 root=surface(t,u,height,width,shape,false).add(0,0,-.0015);
            Vec3 mid=surface(Math.min(.985,t+.026),u*.99,height,width,shape,false).add(0,0,-.004);
            Vec3 tip=surface(Math.min(.995,t+.060+.02*a2),u*.97,height,width,shape,false).add(sign*.002,-.002,-.009-.003*a2);
            if(realistic){mid=mid.add(0,.001,0);tip=tip.add(0,.003,0);}
            Vec3 axis=new Vec3(.00060+.00025*a2,0,0),normal=new Vec3(0,0,-1);
            if(wet>0) {mid=wetEarPoint(root,mid,normal,wet,.5);tip=wetEarPoint(root,tip,normal,wet,1);}
            Vec3 w0=axis,w1=axis.scale(.65),w2=axis.scale(.06);int tipColor=outerHairTip(outer,a2);
            ProceduralTailRenderer.quadUVGradient(pose,out,root.add(w0),mid.add(w1),mid.subtract(w1),root.subtract(w0),outer,tipColor,light,normal);
            ProceduralTailRenderer.quadUVGradient(pose,out,mid.add(w1),tip.add(w2),tip.subtract(w2),mid.subtract(w1),tipColor,tipColor,light,normal);
        }
    }

    // Use the same discrete backing-face colours for fur roots and the skin beneath them.
    private static int tigerBackColor(int outer,double t,double u) {
        int row=Math.min(13,Math.max(0,(int)Math.floor(t*14.0D)));
        int col=Math.min(9,Math.max(0,(int)Math.floor((u+1.0D)*5.0D)));
        double tc=(row+.5D)/14.0D, uc=2.0D*(col+.5D)/10.0D-1.0D;
        double spot=1.0D-((tc-.60D)*(tc-.60D)/.040D+uc*uc/.18D);
        return mixColor(mixColor(outer,0x191715,.86D),0xE7E3DA,smoothUnit(spot));
    }

    private static Vec3 wetEarPoint(Vec3 root,Vec3 point,Vec3 normal,double wet,double weight) {
        double lift=Math.max(0.0D,point.subtract(root).dot(normal));
        return point.add(normal.scale(-lift*0.45D*wet)).add(0,0.004D*wet*weight,0);
    }

    private static Vec3 sidePoint(Vec3[][] front,Vec3[][] back,int rows,int col,double t,double depth) {
        double row=Math.max(0,Math.min(rows,t*rows));int j=Math.min(rows-1,(int)row);double f=row-j;
        Vec3 a=front[j][col], b=front[j+1][col], c=back[j+1][col], d=back[j][col];
        return depth<=f ? a.scale(1.0-f).add(b.scale(f-depth)).add(c.scale(depth))
                : a.scale(1.0-depth).add(c.scale(f)).add(d.scale(depth-f));
    }

    private static void drawEarTufts(PoseStack pose,VertexConsumer out,int light,int outer,double height,double width) {
        int base=mixColor(outer,0x1B100A,.48D),tip=mixColor(outer,0x100A08,.70D);
        Vec3 anchor=surface(.94D,0D,height,width,0,false);
        for(int i=0;i<5;i++) {
            double t=i-2D;
            Vec3 root=anchor.add(t*.004D,0D,(i%2)*.003D);
            Vec3 end=new Vec3(t*.010D,-height-.070D+(Math.abs(t)*.010D),root.z-.002D);
            double w=.0045D-Math.abs(t)*.0005D;
            Vec3 x=new Vec3(w,0,0), z=new Vec3(0,0,w);
            ProceduralTailRenderer.quadUVGradient(pose,out,root.subtract(x),root.add(x),end.add(x.scale(.08D)),end.subtract(x.scale(.08D)),base,tip,light,new Vec3(0,0,-1));
            ProceduralTailRenderer.quadUVGradient(pose,out,root.subtract(z),root.add(z),end.add(z.scale(.08D)),end.subtract(z.scale(.08D)),base,tip,light,new Vec3(1,0,0));
        }
    }

    private static Vec3 surface(double t, double u, double h, double w, int shape, boolean back) {
        double profile = com.yellowfire.faradayears.physics.EarShapes.profile(shape,t);
        double x = u*w*profile;
        double y = -h*t - 0.008*Math.sin(Math.PI*t)*(1.0-u*u);
        double bowl = Math.sin(Math.PI*t)*(1.0-u*u);
        double frontZ = -0.032 + 0.052*bowl + 0.015*t*t;
        double thickness = 0.041*(1.0-0.52*t);
        return new Vec3(x,y,back ? frontZ+thickness : frontZ);
    }
    private static Vec3 innerSurface(double t,double u,double h,double w,int shape) {
        return surface(t,u,h,w,shape,false).add(0,0,-0.003);
    }
    private static void face(PoseStack pose,VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,int light) {
        Vec3 normal=b.subtract(a).cross(d.subtract(a));
        if (normal.lengthSqr()<1.0e-12) normal=new Vec3(0,0,-1); else normal=normal.normalize();
        ProceduralTailRenderer.quadUV(pose,out,a,b,c,d,rgb,light,normal,0.5f,0.5f,0.5f,0.5f);
    }
    // Independent deterministic samples: no frame-to-frame flicker or aligned stripes.
    private static double hairRandom(int index, int salt) {
        int x = index + salt;
        x ^= x >>> 16; x *= 0x7feb352d;
        x ^= x >>> 15; x *= 0x846ca68b;
        x ^= x >>> 16;
        return (x & 0x00ffffff) / 16777215.0;
    }
    private static double smoothUnit(double v) {
        double t=Math.max(0.0,Math.min(1.0,v));return t*t*(3.0-2.0*t);
    }
    private static int mixColor(int a,int b,double t) {
        t=Math.max(0.0,Math.min(1.0,t));
        int r=(int)Math.round(((a>>16)&255)*(1.0-t)+((b>>16)&255)*t);
        int g=(int)Math.round(((a>>8)&255)*(1.0-t)+((b>>8)&255)*t);
        int blue=(int)Math.round((a&255)*(1.0-t)+(b&255)*t);
        return (r<<16)|(g<<8)|blue;
    }
    private static int outerHairTip(int rgb,double variation) {
        int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
        double luminance=0.2126*r+0.7152*g+0.0722*b;
        double darkness=Math.max(0.0,Math.min(1.0,(100.0-luminance)/100.0));
        return mixColor(rgb,0xb6aaa0,darkness*(0.09+0.05*variation));
    }
    private static int blendTowardWhite(int rgb,double f) {
        int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
        return ((int)(r+(255-r)*f)<<16)|((int)(g+(255-g)*f)<<8)|(int)(b+(255-b)*f);
    }

}
