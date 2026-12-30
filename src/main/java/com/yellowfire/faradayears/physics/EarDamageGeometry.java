package com.yellowfire.faradayears.physics;

import com.yellowfire.faradayears.capability.PlayerEarsTailData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Server-computable physical approximation of the ear shells, excluding individual hairs. */
public final class EarDamageGeometry {
 private EarDamageGeometry() {}
 private static boolean sane(float f, float bound) {return Float.isFinite(f) && Math.abs(f)<=bound;}
 public static List<AABB> boxes(Player p, PlayerEarsTailData d, double margin) {
  List<AABB> out=new ArrayList<>();
  if(d==null || !d.isShowEars() || !sane(d.getEarScaleX(),8) || !sane(d.getEarScaleY(),8) || !sane(d.getEarScaleZ(),8)
      || !sane(d.getEarOffsetX(),64) || !sane(d.getEarOffsetY(),64) || !sane(d.getEarOffsetZ(),64)
      || !sane(d.getEarRotX(),360) || !sane(d.getEarRotY(),360) || !sane(d.getEarRotZ(),360)) return out;
  double sx=Math.max(.05,Math.abs(d.getEarScaleX())),sy=Math.max(.05,Math.abs(d.getEarScaleY())),sz=Math.max(.05,Math.abs(d.getEarScaleZ()));
  int shape=EarShapes.effective(d.getEarShape(),d.getSpeciesProfile());
  double height=shape>=5?EarShapes.height(shape):(shape==3?.62:shape==4?.27:shape==2?.38:.34);
  double width=shape>=5?EarShapes.width(shape):(shape==3?.105:shape==4?.12:shape==2?.132:.146);
  // Position and head pose are computed independently of tail physics.
  Vec3 base=new Vec3(d.getEarOffsetX()/16.0,0,d.getEarOffsetZ()/16.0)
      .add(0,d.getEarOffsetY()/16.0,0);
  double headY=p.getY()+(p.isCrouching()?1.48:1.80);
  double headYaw=Math.toRadians(-p.getYHeadRot());
  double headPitch=Math.toRadians(p.getXRot());
  for(int side=0;side<2;side++) for(int i=0;i<5;i++) {
   double sign=side==0?1:-1, t=(i+.5)/5.0;
   Vec3 v=new Vec3(0,height*sy*t,0);
   v=v.zRot((float)Math.toRadians(sign*EarShapes.baseRoll(shape)-sign*d.getEarRotZ()));
   v=v.yRot((float)Math.toRadians(sign*(-5.7+d.getEarRotY())));
   v=v.xRot((float)Math.toRadians(4.6+d.getEarRotX()));
   v=v.add(sign*(shape==16?.11875:.125),0,-.0125).add(base);
   v=v.xRot((float)-headPitch).yRot((float)headYaw).add(p.getX(),headY,p.getZ());
   double radius=Math.max(.035,width*sx*(shape>=5?EarShapes.profile(shape,t):(1.0-.65*t)));
   double ry=Math.max(.035,height*sy/8.0), rz=Math.max(.035,.075*sz);
   double r=Math.min(1.25,Math.max(radius,Math.max(ry,rz))+margin);
   out.add(new AABB(v.x-r,v.y-r,v.z-r,v.x+r,v.y+r,v.z+r));
  }
  return out;
 }
}
