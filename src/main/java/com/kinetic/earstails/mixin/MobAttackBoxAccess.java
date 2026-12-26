package com.kinetic.earstails.mixin;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(Mob.class)
public interface MobAttackBoxAccess {
 @Invoker(value="getAttackBoundingBox",remap=false) AABB tail$getAttackBox();
}
