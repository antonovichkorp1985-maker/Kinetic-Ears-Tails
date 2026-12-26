package com.yellowfire.faradayears.physics.server;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

/** Limited alpha test: fire and lava only, evaluated from the server solver. */
public final class TailHeatDamage {
    private TailHeatDamage() {}
    public static void tick(Player player, ServerTailPhysics.PlayerPhysicsData state) {
        if (state == null || player.isSpectator() || player.isCreative() || player.fireImmune() || player.hasEffect(MobEffects.FIRE_RESISTANCE)) return;
        Level world = player.level;
        boolean fire=false, soulFire=false, lava=false, bodyFire=false, bodyLava=player.isInLava();
        // Finite bounded count: nine tails, up to eighteen physical particles each.
        for (int t=0; t<state.activeTails; t++) for (int i=0; i<state.activeSegments; i++) {
            ServerTailPhysics.TailChainInstance tail=state.tails[t];
            double x=tail.worldX[i], y=tail.worldY[i], z=tail.worldZ[i], r=tail.worldRadius[i];
            if (!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Double.isFinite(r)||r<=0||r>1
                    || Math.abs(x-player.getX())>16 || Math.abs(y-player.getY())>16 || Math.abs(z-player.getZ())>16
                    || Math.abs(x)>30001000 || Math.abs(z)>30001000 || Math.abs(y)>4096) continue;
            AABB part=new AABB(x-r,y-r,z-r,x+r,y+r,z+r);
            int minX=(int)Math.floor(part.minX), maxX=(int)Math.floor(part.maxX);
            int minY=(int)Math.floor(part.minY), maxY=(int)Math.floor(part.maxY);
            int minZ=(int)Math.floor(part.minZ), maxZ=(int)Math.floor(part.maxZ);
            for(int bx=minX;bx<=maxX;bx++) for(int by=minY;by<=maxY;by++) for(int bz=minZ;bz<=maxZ;bz++) {
                BlockPos pos=new BlockPos(bx,by,bz);
                if(!world.hasChunkAt(pos)) continue;
                BlockState block=world.getBlockState(pos);
                FluidState fluid=world.getFluidState(pos);
                boolean isFire=block.is(Blocks.FIRE)||block.is(Blocks.SOUL_FIRE);
                boolean isLava=fluid.is(FluidTags.LAVA);
                if(!isFire && !isLava) continue;
                AABB volume=new AABB(bx,by,bz,bx+1,by+(isLava ? Math.max(0,Math.min(1,fluid.getHeight(world,pos))) : 1),bz+1);
                if(!volume.intersects(part)) continue;
                if(isFire) {fire=true; if(block.is(Blocks.SOUL_FIRE))soulFire=true; if(volume.intersects(player.getBoundingBox()))bodyFire=true;}
                if(isLava) {lava=true; if(volume.intersects(player.getBoundingBox()))bodyLava=true;}
            }
        }
        // Vanilla body contact is handled by Minecraft; do not add another hit for it.
        if(fire && !bodyFire) bodyFire = bodyTouchesFire(world, player.getBoundingBox());
        if(lava && !bodyLava) {
            player.setSecondsOnFire(15);
            player.hurt(net.minecraft.world.damagesource.DamageSource.LAVA,4.0F);
        } else if(fire && !bodyFire && !bodyLava) {
            player.setSecondsOnFire(8);
            player.hurt(net.minecraft.world.damagesource.DamageSource.IN_FIRE,soulFire ? 2.0F : 1.0F);
        }
    }

    private static boolean bodyTouchesFire(Level world, AABB box) {
        int ax=(int)Math.floor(box.minX+1e-7), bx=(int)Math.floor(box.maxX-1e-7);
        int ay=(int)Math.floor(box.minY+1e-7), by=(int)Math.floor(box.maxY-1e-7);
        int az=(int)Math.floor(box.minZ+1e-7), bz=(int)Math.floor(box.maxZ-1e-7);
        // Fail closed on unexpectedly enormous modded entity boxes.
        if (bx-ax>8 || by-ay>8 || bz-az>8) return true;
        for(int x=ax;x<=bx;x++) for(int y=ay;y<=by;y++) for(int z=az;z<=bz;z++) {
            BlockPos pos=new BlockPos(x,y,z);
            if (!world.hasChunkAt(pos)) continue;
            BlockState b=world.getBlockState(pos);
            if(b.is(Blocks.FIRE)||b.is(Blocks.SOUL_FIRE))return true;
        }
        return false;
    }
}
