package com.yellowfire.faradayears.physics;
import net.minecraft.world.phys.Vec3;
/** Orthonormal segment frame; values in this frame follow a bending chain. */
public final class TailArrowFrame {
 public final Vec3 center,a,b,c;
 public TailArrowFrame(Vec3 center,Vec3 tangent) {
  this.center=center; Vec3 axis=tangent.lengthSqr()<1e-9?new Vec3(0,0,1):tangent.normalize();
  Vec3 ref=Math.abs(axis.y)>.92?new Vec3(1,0,0):new Vec3(0,1,0);
  a=axis; b=axis.cross(ref).normalize(); c=axis.cross(b).normalize();
 }
 public Vec3 project(Vec3 v){return new Vec3(v.dot(a),v.dot(b),v.dot(c));}
 public Vec3 unproject(Vec3 v){return a.scale(v.x).add(b.scale(v.y)).add(c.scale(v.z));}
}
