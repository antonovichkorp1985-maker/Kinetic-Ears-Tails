package com.yellowfire.faradayears.network;
import com.yellowfire.faradayears.physics.server.TailHitDetection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
/** Client requests only a target id. Position, aim, line of sight and reach are server verified. */
public final class TailAttackPacket {
 private static final Map<UUID,Long> LAST=new HashMap<>();
 private final int id;
 public TailAttackPacket(int id){this.id=id;}
 public TailAttackPacket(FriendlyByteBuf b){id=b.readVarInt();}
 public void toBytes(FriendlyByteBuf b){b.writeVarInt(id);}
 public static void clear(UUID id){LAST.remove(id);}
 public static void handle(TailAttackPacket packet,Supplier<NetworkEvent.Context> supplier){
  NetworkEvent.Context context=supplier.get();
  if(context.getDirection().getReceptionSide().isServer())context.enqueueWork(()->{
   ServerPlayer sender=context.getSender();if(sender==null)return;
   long tick=sender.level().getGameTime();Long last=LAST.put(sender.getUUID(),tick);if(last!=null&&last==tick)return;
   TailHitDetection.attack(sender,packet.id);
  });
  context.setPacketHandled(true);
 }
}
