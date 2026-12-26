package com.yellowfire.faradayears.mixin;
import com.yellowfire.faradayears.physics.server.TailPartHitResult;
import com.yellowfire.faradayears.physics.server.TailArrowStore;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractArrow.class)
public abstract class TailArrowMixin {
 @Unique private TailPartHitResult tail$hit;
 @Inject(method={"m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V","onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V"},at=@At("HEAD"),remap=false)
 private void tail$remember(EntityHitResult hit,CallbackInfo ci){tail$hit=hit instanceof TailPartHitResult?(TailPartHitResult)hit:null;}
 @Unique private void tail$count(LivingEntity target,int count) {
  if(tail$hit!=null && tail$hit.selection.tail>=0 && target==tail$hit.selection.owner) {
    TailArrowStore.hit((AbstractArrow)(Object)this,tail$hit.selection);
  } else target.setArrowCount(count);
 }
 @Group(name="tail_arrow_count",min=1,max=1)
 @Redirect(method="onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V"),require=0,remap=false)
 private void tail$dev(LivingEntity e,int count){tail$count(e,count);}
 @Group(name="tail_arrow_count",min=1,max=1)
 @Redirect(method="m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;m_21317_(I)V"),require=0,remap=false)
 private void tail$prod(LivingEntity e,int count){tail$count(e,count);}
}
