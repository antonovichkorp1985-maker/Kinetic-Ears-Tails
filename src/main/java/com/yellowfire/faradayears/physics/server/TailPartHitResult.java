package com.yellowfire.faradayears.physics.server;
import net.minecraft.world.phys.EntityHitResult;
/** Carries the authoritative ray selection through vanilla projectile processing. */
public final class TailPartHitResult extends EntityHitResult {
 public final TailHitDetection.Selection selection;
 public TailPartHitResult(TailHitDetection.Selection s){super(s.owner,s.point);this.selection=s;}
}
