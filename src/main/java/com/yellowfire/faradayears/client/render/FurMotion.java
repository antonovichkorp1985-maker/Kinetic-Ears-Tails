package com.yellowfire.faradayears.client.render;

import java.util.WeakHashMap;
import net.minecraft.world.phys.Vec3;

/** A few damped cosmetic groups per existing tail, not per-hair physics. */
final class FurMotion {
    private static final WeakHashMap<Object, FurMotion[]> STATES = new WeakHashMap<>();
    private final Vec3[] displacement = new Vec3[96];
    private final Vec3[] springVelocity = new Vec3[96];
    private final Vec3[] lastAnchor = new Vec3[96];
    private final long[] last = new long[96];
    private FurMotion() { for (int i=0;i<96;i++) { displacement[i]=Vec3.ZERO; springVelocity[i]=Vec3.ZERO; } }
    static Vec3 sample(Object chain, int slot, int group, Vec3 anchor) {
        FurMotion[] slots=STATES.computeIfAbsent(chain, ignored -> new FurMotion[5]);
        int index=Math.max(0,Math.min(4,slot));
        if(slots[index]==null) slots[index]=new FurMotion();
        return slots[index].advance(group,anchor,System.nanoTime());
    }
    static boolean settled(Object chain,int slot) {
        FurMotion[] slots=STATES.get(chain);int index=Math.max(0,Math.min(4,slot));
        if(slots==null || slots[index]==null)return false;
        FurMotion m=slots[index];
        for(int group=0;group<96;group++){
            if(m.last[group]==0 || m.springVelocity[group].lengthSqr()>1.0E-8D)return false;
            boolean tip=(group&1)!=0;double variety=((group/2)%8)/7.0D;
            double stiffness=(tip?58.0D:150.0D)*(0.84D+0.28D*variety);
            double damping=(tip?10.0D:20.0D)*(0.90D+0.20D*variety);
            Vec3 acceleration=m.displacement[group].scale(-stiffness).subtract(m.springVelocity[group].scale(damping)).add(new Vec3(0,-0.45D,0));
            if(acceleration.lengthSqr()>0.0001D)return false;
        }
        return true;
    }
    static void keepAlive(Object chain,int slot) {
        FurMotion[] slots=STATES.get(chain);int i=Math.max(0,Math.min(4,slot));
        if(slots==null || slots[i]==null)return;
        long now=System.nanoTime();FurMotion m=slots[i];
        for(int g=0;g<96;g++) if(m.last[g]!=0) m.last[g]=now;
    }
    private Vec3 advance(int group, Vec3 anchor, long now) {
        boolean tip=(group & 1)!=0;
        double maxDisplacement=tip ? 0.20D : 0.10D;
        long previous=last[group];
        Vec3 oldAnchor=lastAnchor[group];
        last[group]=now; lastAnchor[group]=anchor;
        if(previous==0 || oldAnchor==null || now<previous || now-previous>500_000_000L) {
            displacement[group]=Vec3.ZERO; springVelocity[group]=Vec3.ZERO;
            return Vec3.ZERO;
        }
        double dt=Math.min(0.06D,(now-previous)*1.0E-9D);
        int steps=Math.max(1,(int)Math.ceil(dt*120.0D));
        double h=dt/steps;
        // A world-space spring tip resists movement of its moving surface anchor.
        Vec3 pos=limit(displacement[group].subtract(anchor.subtract(oldAnchor)),maxDisplacement);
        Vec3 speed=springVelocity[group];
        double variety=((group/2)%8)/7.0D;
        double stiffness=(tip ? 58.0D : 150.0D)*(0.84D+0.28D*variety);
        double damping=(tip ? 10.0D : 20.0D)*(0.90D+0.20D*variety);
        for(int i=0;i<steps;i++) {
            Vec3 accel=pos.scale(-stiffness).subtract(speed.scale(damping)).add(new Vec3(0,-0.45D,0));
            speed=limit(speed.add(accel.scale(h)),1.2D);
            pos=limit(pos.add(speed.scale(h)),maxDisplacement);
        }
        displacement[group]=pos; springVelocity[group]=speed;
        return pos;
    }
    private static Vec3 limit(Vec3 value,double maximum) {
        double squared=value.lengthSqr();
        if(!Double.isFinite(squared)) return Vec3.ZERO;
        return squared>maximum*maximum ? value.scale(maximum/Math.sqrt(squared)) : value;
    }
}
