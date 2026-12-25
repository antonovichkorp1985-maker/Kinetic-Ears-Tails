package com.yellowfire.faradayears.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import java.util.ArrayList;
import java.util.function.BiConsumer;

/** Frame-local draw commands. Never capture player objects after the frame. */
public final class LateFurQueue {
    private static final ArrayList<Runnable> PENDING=new ArrayList<>();
    private static boolean collecting;
    private LateFurQueue() {}
    public static void beginFrame() { PENDING.clear(); collecting=true; }
    public static boolean submit(PoseStack original, BiConsumer<PoseStack,MultiBufferSource> draw) {
        if (!collecting || !com.yellowfire.faradayears.client.FurClientOptions.lateRendering() || ProceduralTailRenderer.IS_IN_GUI_PREVIEW || PENDING.size()>=2048) return false;
        PoseStack copy=new PoseStack();
        copy.last().pose().load(original.last().pose()); copy.last().normal().load(original.last().normal());
        PENDING.add(() -> draw.accept(copy,Minecraft.getInstance().renderBuffers().bufferSource()));
        return true;
    }
    public static void flush() {
        collecting=false;
        try {
            for (Runnable task:PENDING) task.run();
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch(FurRenderTypes.get());
        } finally { PENDING.clear(); }
    }
}
