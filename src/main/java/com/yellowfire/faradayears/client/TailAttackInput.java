package com.yellowfire.faradayears.client;

import com.yellowfire.faradayears.capability.PlayerEarsTailData;
import com.yellowfire.faradayears.capability.PlayerEarsTailProvider;
import com.yellowfire.faradayears.network.ModPacketHandler;
import com.yellowfire.faradayears.network.TailAttackPacket;
import com.yellowfire.faradayears.physics.TailPhysicsEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="faradayears",bus=Mod.EventBusSubscriber.Bus.FORGE,value=Dist.CLIENT)
public final class TailAttackInput {
 @SubscribeEvent public static void onInput(InputEvent.InteractionKeyMappingTriggered e) {
  Minecraft mc=Minecraft.getInstance();
  if(!e.isAttack()||mc.player==null||mc.level==null||mc.screen!=null||mc.player.isSpectator())return;
  double reach=Math.max(0,Math.min(6,mc.player.getEntityReach()));
  Vec3 start=mc.player.getEyePosition(),end=start.add(mc.player.getViewVector(1.0f).scale(reach));
  double best=start.distanceToSqr(end)+1e-7;
  if(mc.hitResult!=null&&mc.hitResult.getType()!=HitResult.Type.MISS)best=Math.min(best,start.distanceToSqr(mc.hitResult.getLocation()));
  AbstractClientPlayer target=null;
  for(AbstractClientPlayer p:mc.level.players()) {
   if(p==mc.player||!p.isAlive()||p.isSpectator()||p.isInvisible())continue;
   PlayerEarsTailData data=p.getCapability(PlayerEarsTailProvider.EARS_TAIL_DATA).orElse(null);
   if(data==null)continue;
   for(AABB ear:com.yellowfire.faradayears.physics.EarDamageGeometry.boxes(p,data,0)) {
    Vec3 pt=ear.contains(start)?start:ear.clip(start,end).orElse(null);
    if(pt!=null){double d=start.distanceToSqr(pt);if(d<best-1e-8){best=d;target=p;}}
   }
   if(!data.isShowTail())continue;
   TailPhysicsEngine.PlayerPhysicsData s=TailPhysicsEngine.INSTANCE.getOrData(p);if(!s.initialized)continue;
   for(int t=0;t<s.activeTails;t++)for(int i=0;i<s.activeSegments;i++){
    TailPhysicsEngine.TailChainInstance c=s.tails[t];double r=c.worldRadius[i];
    if(!Double.isFinite(r)||r<=0||r>1)continue;
    AABB box=TailPhysicsEngine.getSegmentAABB(c.worldX[i],c.worldY[i],c.worldZ[i],r);
    Vec3 pt=box.contains(start)?start:box.clip(start,end).orElse(null);
    if(pt==null)continue;double d=start.distanceToSqr(pt);
    if(d<best-1e-8){best=d;target=p;}
   }
  }
  if(target!=null){
   e.setCanceled(true);e.setSwingHand(true);
   ModPacketHandler.sendToServer(new TailAttackPacket(target.getId()));
   mc.player.resetAttackStrengthTicker();
  }
 }
}
