package com.yellowfire.faradayears.physics.server;
import com.yellowfire.faradayears.physics.TailArrowFrame;
import com.yellowfire.faradayears.network.ModPacketHandler;
import com.yellowfire.faradayears.network.SyncEarsTailPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import java.util.*;
/** Transient server-authoritative embedded tail arrow visuals, never affects damage. */
public final class TailArrowStore {
 private static final Map<UUID,List<CompoundTag>> ARROWS=new HashMap<>();
 private TailArrowStore() {}
 public static void hit(AbstractArrow arrow,TailHitDetection.Selection hit) {
  if(hit==null||hit.tail<0||!(hit.owner instanceof ServerPlayer p))return;
  ServerTailPhysics.PlayerPhysicsData s=TailDamageEvents.physics.get(p.getUUID());
  if(s==null||hit.tail>=s.activeTails||hit.segment>=s.activeSegments)return;
  ServerTailPhysics.TailChainInstance t=s.tails[hit.tail]; int i=hit.segment;
  Vec3 center=new Vec3(t.worldX[i],t.worldY[i],t.worldZ[i]);
  int j=i+1<s.activeSegments?i+1:Math.max(0,i-1);
  Vec3 near=new Vec3(t.worldX[j],t.worldY[j],t.worldZ[j]);
  TailArrowFrame frame=new TailArrowFrame(center,i+1<s.activeSegments?near.subtract(center):center.subtract(near));
  Vec3 delta=hit.point.subtract(center);
  double radius=Math.max(.03,Math.min(1.0,t.worldRadius[i]));
  if(delta.lengthSqr()>radius*radius)delta=delta.normalize().scale(radius);
  Vec3 offset=frame.project(delta);
  Vec3 dir=frame.project(arrow.getDeltaMovement().normalize());
  CompoundTag n=new CompoundTag();n.putInt("tail",hit.tail);n.putInt("segment",i);
  n.putDouble("ox",offset.x);n.putDouble("oy",offset.y);n.putDouble("oz",offset.z);
  n.putDouble("dx",dir.x);n.putDouble("dy",dir.y);n.putDouble("dz",dir.z);
  n.putLong("expires",p.level().getGameTime()+600);
  List<CompoundTag> list=ARROWS.computeIfAbsent(p.getUUID(),k->new ArrayList<>());
  if(list.size()>=32)list.remove(0);list.add(n);sync(p);
 }
 public static CompoundTag packet(ServerPlayer p) {
  CompoundTag tag=new CompoundTag();tag.putBoolean("KETTailArrowUpdate",true);ListTag all=new ListTag();
  long now=p.level().getGameTime();
  for(CompoundTag item:ARROWS.getOrDefault(p.getUUID(),Collections.emptyList())) {
   long remaining=item.getLong("expires")-now;if(remaining<=0)continue;
   CompoundTag copy=item.copy();copy.putInt("ttl",(int)Math.min(600,remaining));all.add(copy);
  }
  tag.put("arrows",all);return tag;
 }
 public static void sync(ServerPlayer p){ModPacketHandler.sendToAllTracking(new SyncEarsTailPacket(p.getUUID(),packet(p)),p);}
 public static void tick(ServerPlayer p) {
  List<CompoundTag> list=ARROWS.get(p.getUUID());if(list==null)return;
  if(list.removeIf(n->n.getLong("expires")<=p.level().getGameTime()))sync(p);
  if(list.isEmpty())ARROWS.remove(p.getUUID());
 }
 public static void clear(ServerPlayer p){if(ARROWS.remove(p.getUUID())!=null)sync(p);}
}
