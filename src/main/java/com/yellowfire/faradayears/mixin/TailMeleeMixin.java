package com.yellowfire.faradayears.mixin;
import com.yellowfire.faradayears.physics.server.TailHitDetection;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import java.lang.reflect.Field;
@Mixin(MeleeAttackGoal.class)
public abstract class TailMeleeMixin {
 @Unique private static final Field tail$mobField=tail$findMob();
 @Unique private static Field tail$findMob(){try{return ObfuscationReflectionHelper.findField(MeleeAttackGoal.class,"f_25540_");}catch(RuntimeException e){return null;}}
 @ModifyVariable(method={"m_6739_(Lnet/minecraft/world/entity/LivingEntity;D)V","checkAndPerformAttack(Lnet/minecraft/world/entity/LivingEntity;D)V"}, at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
 private double tail$distance(double original, net.minecraft.world.entity.LivingEntity target, double unused){
  if(tail$mobField==null)return original;
  try {PathfinderMob mob=(PathfinderMob)tail$mobField.get(this);return TailHitDetection.mobDistance(mob,target,original);}
  catch(IllegalAccessException|RuntimeException ex){return original;}
 }
}
