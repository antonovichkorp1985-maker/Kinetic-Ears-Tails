package com.kinetic.earstails;

import com.kinetic.earstails.capability.PlayerEarsTailData;
import com.kinetic.earstails.network.ModPacketHandler;
import com.kinetic.earstails.network.SyncEarsTailPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@Mod(KineticEarsTailsMod.MOD_ID)
public class KineticEarsTailsMod {
    public static final String MOD_ID = "faradayears";

    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger("KineticEarsTails");

    public KineticEarsTailsMod(IEventBus modEventBus) {
        LOGGER.info("Kinetic Ears & Tails: mod constructed (1.21.1)");
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        modEventBus.addListener(ModPacketHandler::register);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new com.kinetic.earstails.physics.server.TailDamageEvents());
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            PlayerEarsTailData data = ModAttachments.get(serverPlayer);
            CompoundTag tag = data.saveNBTData();
            ModPacketHandler.sendToAllTracking(new SyncEarsTailPacket(serverPlayer.getUUID(), tag), serverPlayer);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) { syncSelfAndObservers(event.getEntity()); }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) { syncSelfAndObservers(event.getEntity()); }

    private void syncSelfAndObservers(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            ModPacketHandler.sendToAllTracking(new SyncEarsTailPacket(serverPlayer.getUUID(),ModAttachments.get(serverPlayer).saveNBTData()),serverPlayer);
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player targetPlayer && event.getEntity() instanceof ServerPlayer observer) {
            if(targetPlayer instanceof ServerPlayer target) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(observer, new com.kinetic.earstails.network.SyncEarsTailPacket(target.getUUID(),com.kinetic.earstails.physics.server.TailArrowStore.packet(target)));
            PlayerEarsTailData data = ModAttachments.get(targetPlayer);
            CompoundTag tag = data.saveNBTData();
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(observer, new SyncEarsTailPacket(targetPlayer.getUUID(), tag));
        }
    }
}
