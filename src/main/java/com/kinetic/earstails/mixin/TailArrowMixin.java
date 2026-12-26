package com.kinetic.earstails.mixin;
import com.kinetic.earstails.physics.server.TailPartHitResult;
import com.kinetic.earstails.physics.server.TailArrowStore;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractArrow.class)
public abstract class TailArrowMixin {
 @Unique private TailPartHitResult tail$hit;
 @Inject(method="onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V",at=@At("HEAD"),remap=false)
 private void tail$remember(EntityHitResult hit,CallbackInfo ci){tail$hit=hit instanceof TailPartHitResult?(TailPartHitResult)hit:null;}
 @Unique private void tail$count(LivingEntity target,int count) {
  if(tail$hit!=null && tail$hit.selection.tail>=0 && target==tail$hit.selection.owner) {
    TailArrowStore.hit((AbstractArrow)(Object)this,tail$hit.selection);
  } else target.setArrowCount(count);
 }
 @Redirect(method="onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V"),remap=false)
 private void tail$redirect(LivingEntity entity,int count){tail$count(entity,count);}
}
