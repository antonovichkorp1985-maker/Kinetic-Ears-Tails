package com.yellowfire.faradayears.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yellowfire.faradayears.capability.PlayerEarsTailData;
import com.yellowfire.faradayears.physics.TailPhysicsEngine;
import net.minecraft.world.phys.Vec3;

/** Experimental low-poly curved ears, with grouped visual fur; not a UV editor. */
public final class NaturalEarRenderer {
    private NaturalEarRenderer() {}

    public static void render(PoseStack pose, VertexConsumer out, int light,
                              PlayerEarsTailData data, TailPhysicsEngine.PlayerPhysicsData physics, int furDetail, boolean furOnly) {
        int shape = Math.max(0, Math.min(4, data.getEarShape()));
        for (int side = 0; side < 2; side++) {
            boolean left = side == 0;
            float pitch = data.getEarRotX() + (left ? physics.smoothLeftEarPitch : physics.smoothRightEarPitch);
            float roll = data.getEarRotZ() + (left ? physics.smoothLeftEarRoll : physics.smoothRightEarRoll);
            float yaw = data.getEarRotY() + (left ? physics.smoothEarSoundYaw : -physics.smoothEarSoundYaw);
            pose.pushPose();
            pose.translate((left ? 1.7 : -1.7) / 16.0, -8.0 / 16.0, -0.2 / 16.0);
            pose.mulPose(com.mojang.math.Vector3f.XP.rotationDegrees(4.6f + pitch));
            pose.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees((left ? -5.7f : 5.7f) + (left ? yaw : -yaw)));
            float baseRoll = (shape == 3 ? (left ? -5 : 5) : (left ? 3 : -3));
            pose.mulPose(com.mojang.math.Vector3f.ZP.rotationDegrees(baseRoll + (left ? -roll : roll)));
            pose.scale(data.getEarScaleX(), data.getEarScaleY(), data.getEarScaleZ());
            drawEar(pose, out, light, shape, data.getEarColorPrimary(), data.getEarColorSecondary(), left, pitch, furDetail, furOnly);
            pose.popPose();
        }
    }

    private static void drawEar(PoseStack pose, VertexConsumer out, int light, int shape,
                                int outer, int inner, boolean left, float pitch, int furDetail, boolean furOnly) {
        // Broad, triangular cat/fox cup. Dimensions are measured in world blocks.
        double height = shape == 3 ? 0.62 : shape == 4 ? 0.27 : shape == 2 ? 0.38 : 0.34;
        double width = 1.04 * (shape == 3 ? 0.101 : shape == 4 ? 0.115 : shape == 2 ? 0.127 : 0.140);
        int rows = 7, cols = 6;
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
                face(pose,out,front[j][i],front[j+1][i],front[j+1][i+1],front[j][i+1],outer,light);
                face(pose,out,back[j][i+1],back[j+1][i+1],back[j+1][i],back[j][i],outer,light);
            }
            face(pose,out,front[j][0],back[j][0],back[j+1][0],front[j+1][0],outer,light);
            face(pose,out,back[j][cols],front[j][cols],front[j+1][cols],back[j+1][cols],outer,light);
        }
        for (int i=0; i<cols; i++)
            face(pose,out,front[0][i+1],back[0][i+1],back[0][i],front[0][i],outer,light);

        // A softly lightened inset bowl, still driven by the configured inner colour.
        int innerRows = 5, innerCols = 4;
        int innerBase = blendTowardWhite(inner, 0.43);
        for (int j=0;j<innerRows;j++) for (int i=0;i<innerCols;i++) {
            double t0=0.12+0.73*j/innerRows, t1=0.12+0.73*(j+1)/innerRows;
            double u0=-0.68+1.36*i/innerCols, u1=-0.68+1.36*(i+1)/innerCols;
            face(pose,out,innerSurface(t0,u0,height,width,shape),innerSurface(t1,u0,height,width,shape),
                 innerSurface(t1,u1,height,width,shape),innerSurface(t0,u1,height,width,shape),innerBase,light);
        }
        }
        if (!furOnly || furDetail <= 0) return;
        // All hairs have roots on the cup/outer surface and two short curved ribbon sections.
        // Deterministic root samples, with the same local density slider and distance LOD as tail fur.
        for (int index=0; index<furDetail; index++) {
            double r0=hairRandom(index,0x1f123bb5), r1=hairRandom(index,0x05491333), r2=hairRandom(index,0x06af251d);
            int region=index%10;
            double t,u; Vec3 a,mid,tip,axis,normal; int rootColor,tipColor;
            if (region<6) { // dense light down growing out from the inner bowl
                t=0.15+0.66*r0;u=-0.68+1.36*r1;
                a=innerSurface(t,u,height,width,shape).add(0,0,-0.002);
                mid=innerSurface(Math.min(0.90,t+0.035),u*0.94,height,width,shape).add(0,0,-0.010-0.005*r2);
                tip=innerSurface(Math.min(0.93,t+0.075+0.035*r2),u*0.84,height,width,shape).add(0,0,-0.025-0.018*r2);
                axis=new Vec3(0.0013+0.0005*r2,0,0);normal=new Vec3(0,0,-1);
                rootColor=blendTowardWhite(inner,0.43);tipColor=blendTowardWhite(inner,0.68);
            } else if (region<8) { // short rear coat follows the ear rather than standing straight up
                t=0.08+0.82*r0;u=-0.92+1.84*r1;
                a=surface(t,u,height,width,shape,true).add(0,0,0.001);
                mid=surface(Math.min(.96,t+.025),u,height,width,shape,true).add(0,0,.008);
                tip=surface(Math.min(.98,t+.055+.025*r2),u*.95,height,width,shape,true).add(0,0,.016+.009*r2);
                axis=new Vec3(.0012+.0004*r2,0,0);normal=new Vec3(0,0,1);
                rootColor=outer;tipColor=blendTowardWhite(outer,.07);
            } else { // fringe hugs both side edges; no tall tufts on top
                t=0.08+0.82*r0;double sign=region==8 ? -1 : 1;u=sign*(.93+.07*r1);
                a=surface(t,u,height,width,shape,false).add(0,0,-0.002);
                mid=a.add(sign*(.007+.003*r2),-.006,-.004);
                tip=a.add(sign*(.014+.007*r2),-.016-.006*r2,-.007);
                axis=new Vec3(0,.0013+.0004*r2,0);normal=new Vec3(0,0,-1);
                rootColor=outer;tipColor=blendTowardWhite(outer,.12);
            }
            Vec3 w0=axis,w1=axis.scale(.68),w2=axis.scale(.08);
            ProceduralTailRenderer.quadUVGradient(pose,out,a.add(w0),mid.add(w1),mid.subtract(w1),a.subtract(w0),rootColor,tipColor,light,normal);
            ProceduralTailRenderer.quadUVGradient(pose,out,mid.add(w1),tip.add(w2),tip.subtract(w2),mid.subtract(w1),tipColor,tipColor,light,normal);
        }
    }

    private static Vec3 surface(double t, double u, double h, double w, int shape, boolean back) {
        double profile = shape == 4 ? Math.sqrt(Math.max(0.002,1.0-t*t)) : Math.max(0.015,0.91*Math.pow(1.0-t,0.78)+0.09*Math.sin(Math.PI*t));
        double x = u*w*profile;
        double y = -h*t;
        double bowl = Math.sin(Math.PI*t)*(1.0-u*u);
        double frontZ = -0.032 + 0.043*bowl + 0.015*t*t;
        double thickness = 0.055*(1.0-0.45*t);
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
    private static int blendTowardWhite(int rgb,double f) {
        int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
        return ((int)(r+(255-r)*f)<<16)|((int)(g+(255-g)*f)<<8)|(int)(b+(255-b)*f);
    }

}
