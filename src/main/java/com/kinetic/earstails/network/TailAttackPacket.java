package com.kinetic.earstails.network;
import com.kinetic.earstails.physics.server.TailHitDetection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
public final class TailAttackPacket implements CustomPacketPayload {
 public static final Type<TailAttackPacket> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("faradayears","tail_attack"));
 public static final StreamCodec<FriendlyByteBuf,TailAttackPacket> CODEC=StreamCodec.of((b,p)->b.writeVarInt(p.id),b->new TailAttackPacket(b.readVarInt()));
 private static final Map<UUID,Long> LAST=new HashMap<>();
 private final int id;
 public TailAttackPacket(int id){this.id=id;}
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 public static void clear(UUID id){LAST.remove(id);}
 public static void handle(TailAttackPacket packet,IPayloadContext context){context.enqueueWork(()->{
  if(!(context.player() instanceof ServerPlayer sender))return;
  long tick=sender.level().getGameTime();Long last=LAST.put(sender.getUUID(),tick);if(last!=null&&last==tick)return;
  TailHitDetection.attack(sender,packet.id);
 });}
}
