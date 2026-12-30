package com.yellowfire.faradayears.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.concurrent.atomic.AtomicReference;

/** Local cosmetic cue only; no sound data is networked or retained. */
public final class EarSoundAttention {
    private static final class Cue {
        final double x,y,z; final SoundSource source; final long when;
        Cue(SoundInstance s) {x=s.getX(); y=s.getY(); z=s.getZ(); source=s.getSource(); when=System.nanoTime();}
    }
    private static final AtomicReference<Cue> pending = new AtomicReference<>();
    private EarSoundAttention() {}
    /** Sound reactions are cosmetic: unresolved or faulty sounds must never break playback. */
    public static void capture(SoundInstance sound) {
        try {
            if (sound == null || sound.isRelative() || sound.isLooping()) return;
            SoundSource category = sound.getSource();
            if (category != SoundSource.HOSTILE && category != SoundSource.NEUTRAL) return;
            // AbstractSoundInstance.getVolume() may dereference the resolved sound.
            // Unresolved instances have no selected Sound yet and must be ignored.
            if (sound.getSound() == null || sound.getVolume() < 0.15f) return;
            if (!Double.isFinite(sound.getX()) || !Double.isFinite(sound.getY()) || !Double.isFinite(sound.getZ())) return;
            pending.set(new Cue(sound));
        } catch (RuntimeException ignored) {
            // A broken sound adapter must not interfere with the sound engine or networking.
        }
    }
    /** Return NaN for no eligible cue. Client thread only. */
    public static float takeYaw(AbstractClientPlayer player) {
        try {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != player || mc.level == null) return Float.NaN;
        Cue cue = pending.getAndSet(null);
        if (cue == null || System.nanoTime() - cue.when > 500_000_000L) return Float.NaN;
        if (mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0.01f ||
            mc.options.getSoundSourceVolume(cue.source) <= 0.01f) return Float.NaN;
        Vec3 source = new Vec3(cue.x,cue.y,cue.z), eye = player.getEyePosition();
        double dx=source.x-eye.x, dz=source.z-eye.z, d2=source.distanceToSqr(eye);
        if (d2 < 2.25 || d2 > 144.0 || dx*dx+dz*dz < 0.01) return Float.NaN;
        if (mc.level.clip(new ClipContext(eye, source, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) return Float.NaN;
        float sourceYaw=(float)(Math.toDegrees(Math.atan2(-dx,dz)));
        return Mth.clamp(Mth.wrapDegrees(sourceYaw-player.yHeadRot), -35.0f, 35.0f);
        } catch (RuntimeException ignored) {
            return Float.NaN;
        }
    }
}
