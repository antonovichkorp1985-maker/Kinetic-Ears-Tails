package com.yellowfire.faradayears.mixin;
import com.yellowfire.faradayears.physics.server.TailHitDetection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.function.Predicate;
@Mixin(ProjectileUtil.class)
public abstract class TailProjectileMixin {
 @Inject(method={"m_150175_(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;", "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;"}, at=@At("RETURN"), cancellable=true, remap=false)
 private static void tail$projectile(Level level,Entity projectile,Vec3 start,Vec3 end,AABB area,Predicate<Entity> filter,float inflation,CallbackInfoReturnable<EntityHitResult> cir){
  cir.setReturnValue(TailHitDetection.projectile(level,projectile,start,end,filter,inflation,cir.getReturnValue()));
 }
}
