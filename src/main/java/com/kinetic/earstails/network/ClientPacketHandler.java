package com.kinetic.earstails.network;

import com.kinetic.earstails.ModAttachments;
import com.kinetic.earstails.capability.PlayerEarsTailData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Клиентская часть обработки сети (грузится только на физическом клиенте).
 */
public final class ClientPacketHandler {

    private ClientPacketHandler() {
    }

    public static void handleSync(SyncEarsTailPacket packet) {
        if(packet.getDataTag().getBoolean("KETTailArrowUpdate")){com.kinetic.earstails.client.TailArrowVisual.receive(packet.getPlayerId(),packet.getDataTag());return;}
        com.kinetic.earstails.client.PlayerAppearanceSync.receive(packet.getPlayerId(),packet.getDataTag());
    }
}
