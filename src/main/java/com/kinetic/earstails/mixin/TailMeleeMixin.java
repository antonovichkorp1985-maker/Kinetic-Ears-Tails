package com.kinetic.earstails.mixin;
import com.kinetic.earstails.physics.server.TailHitDetection;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
@Mixin(MeleeAttackGoal.class)
public abstract class TailMeleeMixin {
 @Redirect(method="canPerformAttack",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/PathfinderMob;isWithinMeleeAttackRange(Lnet/minecraft/world/entity/LivingEntity;)Z"),remap=false)
 private boolean tail$within(PathfinderMob mob,LivingEntity target){return mob.isWithinMeleeAttackRange(target)||TailHitDetection.mobWithin(mob,target);}
}
