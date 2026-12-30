package com.yellowfire.faradayears.physics.server;
import com.yellowfire.faradayears.capability.PlayerEarsTailProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

public final class TailDamageEvents {
    public static final ServerTailPhysics physics=new ServerTailPhysics();
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        p.getCapability(PlayerEarsTailProvider.EARS_TAIL_DATA).ifPresent(data -> TailHeatDamage.tick(p, physics.tick(p,data))); physics.resolveTailContacts(p); TailArrowStore.tick(p);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event) { if(event.getEntity() instanceof ServerPlayer p) TailArrowStore.clear(p); physics.remove(event.getEntity().getUUID()); com.yellowfire.faradayears.network.TailAttackPacket.clear(event.getEntity().getUUID()); }
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { if(event.getEntity() instanceof ServerPlayer p) TailArrowStore.clear(p); physics.remove(event.getEntity().getUUID()); }
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent event) { if(event.getEntity() instanceof ServerPlayer p) TailArrowStore.clear(p); physics.remove(event.getEntity().getUUID()); }
}
