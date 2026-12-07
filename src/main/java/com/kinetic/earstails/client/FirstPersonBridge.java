package com.kinetic.earstails.client;

import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Optional integration: true only during FirstPerson's own player render pass. */
public final class FirstPersonBridge {
    private static boolean resolved;
    private static MethodHandle isRenderingPlayer;

    private FirstPersonBridge() {}

    public static boolean isRenderingPlayer() {
        if (!resolved) resolve();
        if (isRenderingPlayer == null) return false;
        try {
            return (boolean) isRenderingPlayer.invokeExact();
        } catch (Throwable ignored) {
            isRenderingPlayer = null;
            return false;
        }
    }

    private static void resolve() {
        resolved = true;
        try {
            if (!ModList.get().isLoaded("firstperson")) return;
            Class<?> api = Class.forName("dev.tr7zw.firstperson.api.FirstPersonAPI");
            isRenderingPlayer = MethodHandles.publicLookup().findStatic(api, "isRenderingPlayer",
                    MethodType.methodType(boolean.class));
        } catch (Throwable ignored) {
            isRenderingPlayer = null;
        }
    }
}
