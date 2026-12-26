package com.kinetic.earstails.physics.server;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;
import java.util.function.Predicate;

/** Experimental authoritative hit selection. Must never trust client segment coordinates. */
public final class TailHitDetection {
    private TailHitDetection() {}
    public static final class Selection {
        public final Player owner; public final Vec3 point; public final double distanceSq; public final int tail,segment;
        Selection(Player owner, Vec3 point, double distanceSq) { this(owner,point,distanceSq,-1,-1); }
        Selection(Player owner, Vec3 point, double distanceSq,int tail,int segment) { this.owner=owner;this.point=point;this.distanceSq=distanceSq;this.tail=tail;this.segment=segment; }
    }
    private static AABB box(ServerTailPhysics.TailChainInstance t,int i,double margin) {
        double x=t.worldX[i],y=t.worldY[i],z=t.worldZ[i],r=t.worldRadius[i]+margin;
        if (!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Double.isFinite(r)||r<=0||r>1.5) return null;
        return new AABB(x-r,y-r,z-r,x+r,y+r,z+r);
    }
    private static Vec3 intersect(AABB box, Vec3 start, Vec3 end) {
        if (box.contains(start)) return start;
        return box.clip(start,end).orElse(null);
    }
    private static boolean sensiblePoint(Player p,Vec3 v) {
        return v!=null && Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.z)
            && Math.abs(v.x-p.getX())<16 && Math.abs(v.y-p.getY())<16 && Math.abs(v.z-p.getZ())<16;
    }
    public static Selection closest(Level level, Entity source, Vec3 start, Vec3 end, double margin,
                                    double limitSq, Predicate<Entity> filter) {
        Selection best=null;
        for (Player p:level.players()) {
            if (p==source || !p.isAlive() || p.isSpectator() || !filter.test(p)) continue;
            if (!p.getBoundingBox().inflate(16).intersects(new AABB(start,end).inflate(margin))) continue;
            for(AABB b:com.kinetic.earstails.physics.EarDamageGeometry.boxes(p,com.kinetic.earstails.ModAttachments.get(p),margin)) {
                Vec3 hit=intersect(b,start,end); if(!sensiblePoint(p,hit))continue;
                double d=start.distanceToSqr(hit); if(d<limitSq-1e-8){limitSq=d;best=new Selection(p,hit,d);}
            }
            ServerTailPhysics.PlayerPhysicsData s=TailDamageEvents.physics.get(p.getUUID());
            if (s==null||!s.initialized)continue;
            for(int t=0;t<s.activeTails;t++) for(int i=0;i<s.activeSegments;i++) {
                ServerTailPhysics.TailChainInstance part=s.tails[t]; AABB b=box(part,i,margin);
                if(b==null)continue; Vec3 hit=intersect(b,start,end);
                if(!sensiblePoint(p,hit))continue;
                double d=start.distanceToSqr(hit);
                if(d<limitSq-1e-8){limitSq=d;best=new Selection(p,hit,d,t,i);}
            }
        }
        return best;
    }
    /** Runs in the actual ProjectileUtil collision path before the projectile processes the hit. */
    public static EntityHitResult projectile(Level level, Entity projectile, Vec3 start, Vec3 end,
                                              Predicate<Entity> filter, float inflation, EntityHitResult vanilla) {
        if(level.isClientSide || !(projectile instanceof Projectile) || inflation<0 || inflation>1 || !Float.isFinite(inflation))return vanilla;
        double best=start.distanceToSqr(end);
        if(vanilla!=null) {
            Vec3 h=intersect(vanilla.getEntity().getBoundingBox().inflate(inflation),start,end);
            if(h==null)return vanilla; // Never displace a vanilla hit we cannot order.
            best=Math.min(best,start.distanceToSqr(h));
        }
        BlockHitResult wall=level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,projectile));
        if(wall.getType()!=HitResult.Type.MISS) best=Math.min(best,start.distanceToSqr(wall.getLocation()));
        Selection hit=closest(level,projectile,start,end,inflation,best,filter);
        return hit==null?vanilla:new TailPartHitResult(hit);
    }
    /** Vanilla melee goal retains its existing attack timer, source, modifiers and target. */
    public static double mobDistance(LivingEntity mob, LivingEntity target, double originalDistance) {
        if (!(target instanceof Player) || mob.level().isClientSide || originalDistance<=0)return originalDistance;
        Player player=(Player)target;
        double best=originalDistance;
        Vec3 origin=mob.getEyePosition();
        for(AABB b:com.kinetic.earstails.physics.EarDamageGeometry.boxes(player,com.kinetic.earstails.ModAttachments.get(player),0)) {
            Vec3 center=b.getCenter(); double d=mob.position().distanceToSqr(center);
            if(d>=best || d>25)continue;
            BlockHitResult wall=mob.level().clip(new ClipContext(origin,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
            if(wall.getType()==HitResult.Type.MISS || wall.getLocation().distanceToSqr(origin)>=origin.distanceToSqr(center)-1e-8)best=d;
        }
        ServerTailPhysics.PlayerPhysicsData s=TailDamageEvents.physics.get(player.getUUID());
        if(s==null||!s.initialized)return best;
        for(int t=0;t<s.activeTails;t++)for(int i=0;i<s.activeSegments;i++) {
            ServerTailPhysics.TailChainInstance part=s.tails[t]; AABB b=box(part,i,0);
            if(b==null)continue;
            Vec3 center=b.getCenter();if(!sensiblePoint(player,center))continue;
            double d=mob.position().distanceToSqr(center);
            if(d>=best || d>25)continue;
            BlockHitResult wall=mob.level().clip(new ClipContext(origin,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
            if(wall.getType()==HitResult.Type.MISS || wall.getLocation().distanceToSqr(origin)>=origin.distanceToSqr(center)-1e-8)best=d;
        }
        return best;
    }
    public static boolean mobWithin(net.minecraft.world.entity.Mob mob, LivingEntity target) {
        if (!(target instanceof Player) || mob.level().isClientSide) return false;
        Player player=(Player)target;
        AABB attackBox=((com.kinetic.earstails.mixin.MobAttackBoxAccess)(Object)mob).tail$getAttackBox();
        Vec3 origin=mob.getEyePosition();
        for(AABB b:com.kinetic.earstails.physics.EarDamageGeometry.boxes(player,com.kinetic.earstails.ModAttachments.get(player),0)) {
            if(!attackBox.intersects(b))continue; Vec3 point=b.getCenter();
            BlockHitResult wall=mob.level().clip(new ClipContext(origin,point,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
            if(wall.getType()==HitResult.Type.MISS || wall.getLocation().distanceToSqr(origin)>=origin.distanceToSqr(point)-1e-8)return true;
        }
        ServerTailPhysics.PlayerPhysicsData s=TailDamageEvents.physics.get(player.getUUID());
        if(s==null||!s.initialized)return false;
        for(int t=0;t<s.activeTails;t++)for(int i=0;i<s.activeSegments;i++) {
            AABB b=box(s.tails[t],i,0);if(b==null||!attackBox.intersects(b))continue;
            Vec3 point=b.getCenter();if(!sensiblePoint(player,point))continue;
            BlockHitResult wall=mob.level().clip(new ClipContext(origin,point,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
            if(wall.getType()==HitResult.Type.MISS || wall.getLocation().distanceToSqr(origin)>=origin.distanceToSqr(point)-1e-8)return true;
        }
        return false;
    }
    /** Recomputes ray, block/entity ordering, reach and player target on the server. */
    public static void attack(net.minecraft.server.level.ServerPlayer attacker,int requestedId) {
        Level level=attacker.level();
        if(attacker.isSpectator()||!attacker.isAlive())return;
        Entity target=level.getEntity(requestedId);
        if(!(target instanceof Player) || target==attacker || !target.isAlive() || target.isSpectator())return;
        Player victim=(Player)target;
        if(!attacker.canHarmPlayer(victim)||!victim.canHarmPlayer(attacker))return;
        if(!attacker.getMainHandItem().isItemEnabled(level.enabledFeatures()))return;
        double reach=Math.max(0,Math.min(6,attacker.entityInteractionRange()));
        Vec3 start=attacker.getEyePosition(), dir=attacker.getViewVector(1.0F).scale(reach), end=start.add(dir);
        BlockHitResult wall=level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,attacker));
        double limit=start.distanceToSqr(end)+1e-7;
        if(wall.getType()!=HitResult.Type.MISS)limit=Math.min(limit,start.distanceToSqr(wall.getLocation()));
        EntityHitResult vanilla=ProjectileUtil.getEntityHitResult(attacker,start,end,attacker.getBoundingBox().expandTowards(dir).inflate(1.0),
            e -> e.isPickable()&&!e.isSpectator(),limit);
        if(vanilla!=null)limit=Math.min(limit,start.distanceToSqr(vanilla.getLocation()));
        Selection selected=closest(level,attacker,start,end,0,limit,e->true);
        if(selected!=null && selected.owner==victim)attacker.attack(victim);
    }
}
