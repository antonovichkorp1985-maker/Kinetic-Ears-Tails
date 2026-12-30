package com.yellowfire.faradayears.client;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Client-main-thread pending appearance messages, bounded and isolated by connection. */
public final class PlayerAppearanceSync {
    private static final int MAX_PENDING=256, MAX_AGE_TICKS=400;
    private static Object connection;
    private static long tick;
    private static final Map<UUID,Entry> pending=new LinkedHashMap<>();
    private record Entry(CompoundTag tag,long born) {}
    private PlayerAppearanceSync() {}
    private static void refreshConnection() {
        Object now=Minecraft.getInstance().getConnection();
        if (now!=connection) { pending.clear(); connection=now; }
    }
    public static void receive(UUID id,CompoundTag tag) {
        refreshConnection();
        if (id==null || tag==null || connection==null) return;
        if (apply(id,tag)) {pending.remove(id);return;}
        if (!pending.containsKey(id) && pending.size()>=MAX_PENDING) pending.remove(pending.keySet().iterator().next());
        pending.put(id,new Entry(tag.copy(),tick));
    }
    public static void tick() {
        refreshConnection(); tick++;
        if (connection==null) return;
        Iterator<Map.Entry<UUID,Entry>> it=pending.entrySet().iterator();
        while(it.hasNext()) {
            Map.Entry<UUID,Entry> e=it.next();
            if(tick-e.getValue().born()>MAX_AGE_TICKS || apply(e.getKey(),e.getValue().tag())) it.remove();
        }
    }
    private static boolean apply(UUID id,CompoundTag tag) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.level==null) return false;
        Player player=mc.level.getPlayerByUUID(id);
        if (player==null) return false;
        // Delayed echoes for the local player must never overwrite an open draft.
        if (mc.player!=null && id.equals(mc.player.getUUID()) && com.yellowfire.faradayears.client.gui.EarsTailCustomizationScreen.hasUnsavedChanges()) return true;
        if (!player.getCapability(com.yellowfire.faradayears.capability.PlayerEarsTailProvider.EARS_TAIL_DATA).isPresent()) return false;
        player.getCapability(com.yellowfire.faradayears.capability.PlayerEarsTailProvider.EARS_TAIL_DATA).ifPresent(data -> data.loadNBTData(tag));
        return true;
    }
}
