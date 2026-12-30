package com.kinetic.earstails.physics.server;
import com.kinetic.earstails.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class TailDamageEvents {
    public static final ServerTailPhysics physics=new ServerTailPhysics();
    @SubscribeEvent public void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        TailHeatDamage.tick(p, physics.tick(p,ModAttachments.get(p))); physics.resolveTailContacts(p); TailArrowStore.tick(p);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event) { if(event.getEntity() instanceof ServerPlayer p) TailArrowStore.clear(p); physics.remove(event.getEntity().getUUID()); com.kinetic.earstails.network.TailAttackPacket.clear(event.getEntity().getUUID()); }
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { if(event.getEntity() instanceof ServerPlayer p) TailArrowStore.clear(p); physics.remove(event.getEntity().getUUID()); }
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent event) { if(event.getEntity() instanceof ServerPlayer p) TailArrowStore.clear(p); physics.remove(event.getEntity().getUUID()); }
}
