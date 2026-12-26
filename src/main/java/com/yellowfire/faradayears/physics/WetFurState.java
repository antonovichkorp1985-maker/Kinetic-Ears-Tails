package com.yellowfire.faradayears.physics;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Local, per-player cosmetic wetness sampled at the client tick rate. */
final class WetFurState {
    private WetFurState() {}
    static float next(float w, boolean submerged, boolean exposedRain, boolean heat) {
        if (!Float.isFinite(w)) w=0;
        w=Math.max(0,Math.min(1,w));
        if(submerged) return Math.min(1,w+0.01f);
        if(exposedRain) return Math.min(1,w+1f/600f);
        return Math.max(0,w-(heat?1f/300f:1f/1200f));
    }
    static void tick(AbstractClientPlayer p,TailPhysicsEngine.PlayerPhysicsData s,boolean visibleFur) {
        Level level=p.level();
        boolean submerged=p.isInWaterOrBubble();
        boolean rain=level.isRainingAt(p.blockPosition().above());
        if(!submerged && !rain && s.wetness>0 && p.tickCount%20==0) s.nearHeat=findHeat(level,p.blockPosition());
        s.wetness=next(s.wetness,submerged,rain,s.nearHeat);
        // A very small local cosmetic particle budget; never spawn while immersed.
        Vec3 velocity=p.getDeltaMovement();
        if(visibleFur && !submerged && s.wetness>0.20f && velocity.lengthSqr()>0.0025D && p.tickCount%7==0
                && p.getRandom().nextFloat()<s.wetness*0.42f) {
            Vec3 v=s.root;
            if(v==null || !s.initialized) v=p.position().add(0,0.8,0);
            level.addParticle(ParticleTypes.DRIPPING_WATER,v.x,v.y,v.z,0,0,0);
        }
    }
    private static boolean findHeat(Level level,BlockPos center) {
        for(int x=-2;x<=2;x++)for(int y=-1;y<=1;y++)for(int z=-2;z<=2;z++) {
            BlockState b=level.getBlockState(center.offset(x,y,z));
            if(b.is(Blocks.LAVA)||b.is(Blocks.FIRE)||b.is(Blocks.SOUL_FIRE)||b.is(Blocks.MAGMA_BLOCK)) return true;
            if((b.is(Blocks.CAMPFIRE)||b.is(Blocks.SOUL_CAMPFIRE)||b.is(Blocks.FURNACE)
                    ||b.is(Blocks.BLAST_FURNACE)||b.is(Blocks.SMOKER))
                    && b.hasProperty(BlockStateProperties.LIT) && b.getValue(BlockStateProperties.LIT)) return true;
        }
        return false;
    }
}
