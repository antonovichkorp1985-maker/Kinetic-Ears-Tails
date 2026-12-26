package com.yellowfire.faradayears.client;
import com.yellowfire.faradayears.physics.TailArrowFrame;
import com.yellowfire.faradayears.physics.TailPhysicsEngine;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import java.util.*;
/** Client-only view of server-authorized tail arrows. */
public final class TailArrowVisual {
 private static final Map<UUID,List<CompoundTag>> DATA=new HashMap<>();
 private static Object levelIdentity;
 private static Arrow model;
 private TailArrowVisual(){}
 private static void resetWorld(){
  Object now=Minecraft.getInstance().level;
  if(now!=levelIdentity){levelIdentity=now;DATA.clear();model=null;}
 }
 public static void receive(UUID id,CompoundTag payload){
  resetWorld(); if(Minecraft.getInstance().level==null||id==null)return;
  ListTag input=payload.getList("arrows",Tag.TAG_COMPOUND);List<CompoundTag> list=new ArrayList<>();
  long now=Minecraft.getInstance().level.getGameTime();
  for(int k=0;k<Math.min(32,input.size());k++){
   CompoundTag n=input.getCompound(k).copy();int ttl=n.getInt("ttl");
   if(ttl<=0||ttl>600)continue;n.putLong("localExpiry",now+ttl);list.add(n);
  }
  if(list.isEmpty())DATA.remove(id);else DATA.put(id,list);
 }
 public static void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,TailPhysicsEngine.PlayerPhysicsData physics,float partial){
  resetWorld();List<CompoundTag> list=DATA.get(p.getUUID());if(list==null)return;
  long now=p.level().getGameTime();list.removeIf(n->n.getLong("localExpiry")<=now);
  if(list.isEmpty()){DATA.remove(p.getUUID());return;}
  if(model==null)model=new Arrow(EntityType.ARROW,p.level());
  for(CompoundTag n:list){
   int t=n.getInt("tail"),i=n.getInt("segment");
   if(t<0||t>=physics.activeTails||i<0||i>=physics.activeSegments)continue;
   TailPhysicsEngine.TailChainInstance chain=physics.tails[t];Vec3 center=chain.smoothPoints[i];
   int j=i+1<physics.activeSegments?i+1:Math.max(0,i-1);Vec3 near=chain.smoothPoints[j];
   if(center==null||near==null)continue;
   TailArrowFrame frame=new TailArrowFrame(center,i+1<physics.activeSegments?near.subtract(center):center.subtract(near));
   Vec3 off=new Vec3(n.getDouble("ox"),n.getDouble("oy"),n.getDouble("oz"));
   Vec3 vec=new Vec3(n.getDouble("dx"),n.getDouble("dy"),n.getDouble("dz"));
   if(!Double.isFinite(off.lengthSqr())||off.lengthSqr()>16||!Double.isFinite(vec.lengthSqr())||vec.lengthSqr()<.01)continue;
   Vec3 hit=center.add(frame.unproject(off));Vec3 direction=frame.unproject(vec).normalize();
   // Place the arrow tip slightly inside the surface; the feathered end points backwards.
   Vec3 pos=hit.subtract(direction.scale(.15));
   float yaw=(float)(Math.atan2(direction.x,direction.z)*180/Math.PI);
   float pitch=(float)(Math.atan2(direction.y,Math.sqrt(direction.x*direction.x+direction.z*direction.z))*180/Math.PI);
   model.setYRot(yaw);model.yRotO=yaw;model.setXRot(pitch);model.xRotO=pitch;
   pose.pushPose();pose.translate(pos.x,pos.y,pos.z);
   Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(model).render(model,yaw,partial,pose,buffers,light);
   pose.popPose();
  }
 }
}
