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
        if (Minecraft.getInstance().player != null
                && packet.getPlayerId().equals(Minecraft.getInstance().player.getUUID())
                && com.kinetic.earstails.client.gui.EarsTailCustomizationScreen.hasUnsavedChanges()) {
            return;
        }
        if (Minecraft.getInstance().level != null && packet.getPlayerId() != null) {
            Player player = Minecraft.getInstance().level.getPlayerByUUID(packet.getPlayerId());
            if (player != null) {
                PlayerEarsTailData data = ModAttachments.get(player);
                data.loadNBTData(packet.getDataTag());
            }
        }
    }
}
