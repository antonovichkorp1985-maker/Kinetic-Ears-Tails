package com.yellowfire.faradayears.physics.core;

import java.util.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Iterative capsule contact and relative-velocity impulse; free wag solver is unchanged. */
public final class TailContactSolver {
    // One budget across all correction and link passes of a solve (blocks/tick).
    private static final double MAX_MOVE=1.25D, MAX_GROUND_LIFT=.35D, SOFTNESS=.85D;
    // Soft-tissue rebound. Velocity unit: blocks per tick.
    private static final double RESTITUTION=0D, MAX_DELTA_V=.04D, IMPULSE_SCALE=.40D;
    // Soft coat is compressible: the collision envelope is smaller than the nominal body.
    private static final double CONTACT_SCALE=.85D, CONTACT_MARGIN=.005D;
    private static final int MAX_TESTS=32768;
    private TailContactSolver() {}
    public static final class Group {
        public final UUID owner;
        public final List<PhysicsChain> chains;
        public Group(UUID owner,List<PhysicsChain> chains){this.owner=owner;this.chains=chains;}
    }
    /** Returns number of overlapping capsule pairs considered; no global state. */
    public static int resolve(Level level,List<Group> groups) { return resolve(level,groups,null); }
    public static int resolveForOwner(Level level,List<Group> groups,UUID owner) { return resolve(level,groups,owner); }
    private static int resolve(Level level,List<Group> groups,UUID owner) {
        if (groups.size()<2) return 0;
        List<Group> sorted=new ArrayList<>(groups);sorted.sort(Comparator.comparing(g->g.owner));
        int contacts=0;
        IdentityHashMap<PhysicsParticle,Double> moved=new IdentityHashMap<>();
        IdentityHashMap<PhysicsParticle,Double> lifted=new IdentityHashMap<>();
        IdentityHashMap<PhysicsParticle,IdentityHashMap<PhysicsParticle,Vec3>> sweptNormals=new IdentityHashMap<>();
        for(int pass=0;pass<20;pass++) {
        Set<PhysicsChain> contactChains=Collections.newSetFromMap(new IdentityHashMap<>());
        IdentityHashMap<PhysicsParticle,Vec3> shifts=new IdentityHashMap<>();
        IdentityHashMap<PhysicsParticle,Vec3> velocityChanges=new IdentityHashMap<>();
        int tests=0;
        outer: for(int ga=0;ga<sorted.size();ga++) for(int gb=ga+1;gb<sorted.size();gb++) {
            Group a=sorted.get(ga),b=sorted.get(gb);if(a.owner.equals(b.owner))continue;
            if(owner!=null && !owner.equals(a.owner) && !owner.equals(b.owner))continue;
            for(PhysicsChain ca:a.chains) for(PhysicsChain cb:b.chains) {
                int na=ca.particles.size(),nb=cb.particles.size();if(na<2 || nb<2)continue;
                if(ca.particles.get(0).position.distanceToSqr(cb.particles.get(0).position)>100D)continue;
                for(int i=0;i<na-1;i++)for(int j=0;j<nb-1;j++) {
                    if(++tests>MAX_TESTS)break outer;
                    PhysicsParticle a0=ca.particles.get(i),a1=ca.particles.get(i+1),b0=cb.particles.get(j),b1=cb.particles.get(j+1);
                    // Conservative broad phase; narrow phase interpolates tapered radii.
                    double broad=CONTACT_SCALE*(Math.max(a0.contactRadius,a1.contactRadius)+Math.max(b0.contactRadius,b1.contactRadius))+CONTACT_MARGIN;
                    IdentityHashMap<PhysicsParticle,Vec3> contactRow=sweptNormals.get(a0);
                    Vec3 held=contactRow==null ? null : contactRow.get(b0);
                    if(!Double.isFinite(broad)||broad<=0||broad>2D || (held==null && !sweptNear(a0,a1,b0,b1,broad)))continue;
                    Contact hit;
                    if(pass==0) hit=firstContact(a0,a1,b0,b1);
                    else if(held!=null) hit=new Contact(closest(a0.position,a1.position,b0.position,b1.position),true);
                    else {
                        Closest current=closest(a0.position,a1.position,b0.position,b1.position);
                        double localRadius=contactRadius(a0,a1,b0,b1,current);
                        hit=current.a.subtract(current.b).lengthSqr()<localRadius*localRadius ? new Contact(current) : null;
                    }
                    if(hit==null)continue;
                    Closest c=hit.closest;double r=contactRadius(a0,a1,b0,b1,c);Vec3 delta=c.a.subtract(c.b);double dist=Math.sqrt(Math.max(0D,delta.lengthSqr()));
                    // Sequential contact impulses use already-predicted velocities. This
                    // avoids repeatedly resolving the same incoming speed across neighbours.
                    Vec3 va=predictedVelocity(a0,velocityChanges).scale(1D-c.s).add(predictedVelocity(a1,velocityChanges).scale(c.s));
                    Vec3 vb=predictedVelocity(b0,velocityChanges).scale(1D-c.t).add(predictedVelocity(b1,velocityChanges).scale(c.t));
                    Vec3 relative=va.subtract(vb),normal;
                    if(held!=null) normal=held;
                    else if(dist>1e-7)normal=delta.scale(1D/dist);
                    else {
                        Vec3 da=a1.position.subtract(a0.position), db=b1.position.subtract(b0.position);
                        Vec3 crossing=new Vec3(da.y*db.z-da.z*db.y, da.z*db.x-da.x*db.z, da.x*db.y-da.y*db.x);
                        if(crossing.lengthSqr()>1e-12) {
                            normal=crossing.scale(1D/Math.sqrt(crossing.lengthSqr()));
                            if(normal.y<0D)normal=normal.scale(-1D);
                        } else if(relative.lengthSqr()>1e-12)normal=relative.scale(-1D/Math.sqrt(relative.lengthSqr()));
                        else normal=new Vec3(1,0,0);
                    }
                    // Retain the entry-side normal during this solve when a deep
                    // swept crossing has already switched sides. Otherwise later
                    // passes can project the pair apart on the wrong side.
                    if(pass==0 && hit.swept) {
                        Vec3 endDelta=a0.position.scale(1D-c.s).add(a1.position.scale(c.s))
                                .subtract(b0.position.scale(1D-c.t).add(b1.position.scale(c.t)));
                        if(endDelta.dot(normal)<0D) sweptNormals.computeIfAbsent(a0,key->new IdentityHashMap<>()).put(b0,normal);
                    }
                    // Ground supports the lower chain; never force a near-vertical
                    // contact normal sideways at a crossing. That leaves the
                    // crossing in place and stretches links. Allow the upper chain
                    // to stack on the lower one, with a bounded lift per solve.
                    boolean groundA=a0.touchingGround || a1.touchingGround;
                    boolean groundB=b0.touchingGround || b1.touchingGround;
                    boolean stack=groundA && groundB && Math.abs(normal.y)>.65D;
                    if(stack && Math.abs(delta.y)<1e-7D && normal.y<0D) normal=normal.scale(-1D);
                    contacts++;
                    double wa0=weight(a0,i)*(1-c.s),wa1=weight(a1,i+1)*c.s;
                    double wb0=weight(b0,j)*(1-c.t),wb1=weight(b1,j+1)*c.t;
                    if(stack) {
                        if(normal.y>0D) { wb0=0D; wb1=0D; }
                        else { wa0=0D; wa1=0D; }
                    }
                    double denom=wa0*(1-c.s)+wa1*c.s+wb0*(1-c.t)+wb1*c.t;
                    if(denom<1e-9 || !Double.isFinite(denom))continue;
                    // Position correction and velocity impulse are separate: comoving tails
                    // receive no impact even when an overlap must be resolved.
                    Vec3 endA=a0.position.scale(1D-c.s).add(a1.position.scale(c.s));
                    Vec3 endB=b0.position.scale(1D-c.t).add(b1.position.scale(c.t));
                    double penetration=Math.max(0D,r-endA.subtract(endB).dot(normal));
                    if(penetration>0D){contactChains.add(ca);contactChains.add(cb);}
                    // Sequential position projection: neighbouring contacts see the updated
                    // chain instead of cancelling one another in a Jacobi sum.
                    double correction=Math.min(.16D,penetration*SOFTNESS);
                    Vec3 push=normal.scale(correction/denom);
                    moveSafely(level,a0,push.scale(wa0),Vec3.ZERO,moved,lifted);
                    moveSafely(level,a1,push.scale(wa1),Vec3.ZERO,moved,lifted);
                    moveSafely(level,b0,push.scale(-wb0),Vec3.ZERO,moved,lifted);
                    moveSafely(level,b1,push.scale(-wb1),Vec3.ZERO,moved,lifted);
                    double approach=relative.dot(normal);
                    if(pass==0 && Double.isFinite(approach) && approach < -1e-5D) {
                        double jImpulse=-IMPULSE_SCALE*(1D+RESTITUTION)*approach/denom;
                        Vec3 impulse=normal.scale(jImpulse);
                        add(velocityChanges,a0,impulse.scale(wa0));add(velocityChanges,a1,impulse.scale(wa1));
                        add(velocityChanges,b0,impulse.scale(-wb0));add(velocityChanges,b1,impulse.scale(-wb1));
                    }
                }
            }
        }
        // One common scale bounds all impulses while preserving equal/opposite exchange
        // between free particles. Ground, pins and blocks can supply external impulses.
        double velocityScale=1D;
        for(Vec3 dv:velocityChanges.values()) {
            double n=dv.lengthSqr();
            if(!Double.isFinite(n)){velocityScale=0D;break;}
            if(n>MAX_DELTA_V*MAX_DELTA_V)velocityScale=Math.min(velocityScale,MAX_DELTA_V/Math.sqrt(n));
        }
        Set<PhysicsParticle> touched=Collections.newSetFromMap(new IdentityHashMap<>());
        touched.addAll(shifts.keySet());touched.addAll(velocityChanges.keySet());
        for(PhysicsParticle p:touched) {
            if(p.pinned)continue;
            Vec3 move=shifts.getOrDefault(p,Vec3.ZERO);
            Vec3 dv=velocityChanges.getOrDefault(p,Vec3.ZERO).scale(velocityScale);
            moveSafely(level,p,move,dv,moved,lifted);
        }
        if (!contactChains.isEmpty()) for(int k=0;k<2;k++) constrainLinks(level,contactChains,moved,lifted);
        }
        return contacts;
    }
    // Avoid stretching vertebrae when several contact constraints act simultaneously.
    private static void constrainLinks(Level level,Set<PhysicsChain> chains,IdentityHashMap<PhysicsParticle,Double> moved,IdentityHashMap<PhysicsParticle,Double> lifted) {
        for(PhysicsChain chain:chains) {
            for(int i=1;i<chain.particles.size();i++) {
                PhysicsParticle a=chain.particles.get(i-1),b=chain.particles.get(i);
                Vec3 delta=b.position.subtract(a.position);double len=Math.sqrt(delta.lengthSqr());
                double rest=PhysicsChain.getSegmentLength(i,chain.particles.size(),chain.segmentLength);
                if(!Double.isFinite(len)||len<1e-9||rest<=0)continue;
                double target=Math.max(rest*.97D,Math.min(rest*1.03D,len));
                double err=len-target;if(Math.abs(err)<1e-8)continue;
                double wa=(i==1 || a.pinned)?0D:1D/Math.max(.25D,a.mass),wb=b.pinned?0D:1D/Math.max(.25D,b.mass);
                if(wa+wb<1e-9)continue;
                Vec3 corr=delta.scale(Math.max(-.08D,Math.min(.08D,err))/len/(wa+wb));
                moveSafely(level,a,corr.scale(wa),Vec3.ZERO,moved,lifted);moveSafely(level,b,corr.scale(-wb),Vec3.ZERO,moved,lifted);
            }
        }
    }
    // Budget applies to the sum of movement magnitudes, including link corrections,
    // rather than resetting the limit on each of the eight solver iterations.
    private static void moveSafely(Level level,PhysicsParticle p,Vec3 d,Vec3 dv,
                                   IdentityHashMap<PhysicsParticle,Double> moved,
                                   IdentityHashMap<PhysicsParticle,Double> lifted) {
        if(p.pinned || !Double.isFinite(d.lengthSqr()) || !Double.isFinite(dv.lengthSqr()))return;
        if(p.touchingGround) {
            double remainingLift=Math.max(0D,MAX_GROUND_LIFT-lifted.getOrDefault(p,0D));
            d=new Vec3(d.x,Math.max(0D,Math.min(remainingLift,d.y)),d.z);
            if(dv.y<0)dv=new Vec3(dv.x,0,dv.z);
            if(dv.y>MAX_GROUND_LIFT)dv=new Vec3(dv.x,MAX_GROUND_LIFT,dv.z);
        }
        double remaining=Math.max(0D,MAX_MOVE-moved.getOrDefault(p,0D));
        double length=Math.sqrt(d.lengthSqr());
        if(length>remaining && length>1e-12D)d=d.scale(remaining/length);
        Vec3 next=p.position.add(d);
        // The same particle radius is used for floor and tail contact. A tiny
        // tolerance avoids rejecting a sphere just touching the voxel surface.
        double r=Math.max(.025D,Math.min(.42D,p.radius*.98D));
        if(level!=null&&!level.noCollision(new AABB(next.x-r,next.y-r,next.z-r,next.x+r,next.y+r,next.z+r)))return;
        p.position=next;p.previousPosition=p.previousPosition.add(d).subtract(dv);
        moved.put(p,moved.getOrDefault(p,0D)+Math.sqrt(d.lengthSqr()));
        if(p.touchingGround && d.y>0D)lifted.put(p,lifted.getOrDefault(p,0D)+d.y);
    }
    private static double weight(PhysicsParticle p,int index){return p.pinned?0D:1D/Math.max(.25D,p.mass);}
    private static void add(IdentityHashMap<PhysicsParticle,Vec3> m,PhysicsParticle p,Vec3 d){m.put(p,m.getOrDefault(p,Vec3.ZERO).add(d));}
    private static Vec3 velocity(PhysicsParticle p){return p.position.subtract(p.previousPosition);}
    private static Vec3 predictedVelocity(PhysicsParticle p,IdentityHashMap<PhysicsParticle,Vec3> changes){return velocity(p).add(changes.getOrDefault(p,Vec3.ZERO));}
    private static Vec3 at(PhysicsParticle p,double t){return p.contactTickStart.add(p.position.subtract(p.contactTickStart).scale(t));}
    private static boolean sweptNear(PhysicsParticle a0,PhysicsParticle a1,PhysicsParticle b0,PhysicsParticle b1,double r){
        Vec3 a=a0.position,b=a1.position,c=b0.position,d=b1.position;
        Vec3 ap=a0.contactTickStart,bp=a1.contactTickStart,cp=b0.contactTickStart,dp=b1.contactTickStart;
        return max4(a.x,b.x,ap.x,bp.x)+r>=min4(c.x,d.x,cp.x,dp.x) && max4(c.x,d.x,cp.x,dp.x)+r>=min4(a.x,b.x,ap.x,bp.x)
            && max4(a.y,b.y,ap.y,bp.y)+r>=min4(c.y,d.y,cp.y,dp.y) && max4(c.y,d.y,cp.y,dp.y)+r>=min4(a.y,b.y,ap.y,bp.y)
            && max4(a.z,b.z,ap.z,bp.z)+r>=min4(c.z,d.z,cp.z,dp.z) && max4(c.z,d.z,cp.z,dp.z)+r>=min4(a.z,b.z,ap.z,bp.z);
    }
    private static double max4(double a,double b,double c,double d){return Math.max(Math.max(a,b),Math.max(c,d));}
    private static double min4(double a,double b,double c,double d){return Math.min(Math.min(a,b),Math.min(c,d));}
    private static final class Contact {final Closest closest;final boolean swept;Contact(Closest c){this(c,false);}Contact(Closest c,boolean swept){closest=c;this.swept=swept;}}
    private static double contactRadius(PhysicsParticle a0,PhysicsParticle a1,PhysicsParticle b0,PhysicsParticle b1,Closest c) {
        double ra=a0.contactRadius*(1D-c.s)+a1.contactRadius*c.s;
        double rb=b0.contactRadius*(1D-c.t)+b1.contactRadius*c.t;
        return CONTACT_SCALE*(ra+rb)+CONTACT_MARGIN;
    }
    private static Contact firstContact(PhysicsParticle a0,PhysicsParticle a1,PhysicsParticle b0,PhysicsParticle b1){
        Closest start=closest(a0.contactTickStart,a1.contactTickStart,b0.contactTickStart,b1.contactTickStart);
        Closest end=closest(a0.position,a1.position,b0.position,b1.position);
        double sr=contactRadius(a0,a1,b0,b1,start), er=contactRadius(a0,a1,b0,b1,end);
        double sd=start.a.subtract(start.b).lengthSqr(), ed=end.a.subtract(end.b).lengthSqr();
        if(sd<sr*sr) return ed<er*er ? new Contact(end) : null;
        double speed=Math.max(Math.max(a0.position.subtract(a0.contactTickStart).lengthSqr(),a1.position.subtract(a1.contactTickStart).lengthSqr()),Math.max(b0.position.subtract(b0.contactTickStart).lengthSqr(),b1.position.subtract(b1.contactTickStart).lengthSqr()));
        if(!Double.isFinite(speed))return null;
        double broad=CONTACT_SCALE*(Math.max(a0.contactRadius,a1.contactRadius)+Math.max(b0.contactRadius,b1.contactRadius))+CONTACT_MARGIN;
        int steps=Math.max(1,Math.min(12,(int)Math.ceil(2D*Math.sqrt(speed)/Math.max(.04D,broad))));
        Closest first=null; double deepest=1D;
        for(int k=0;k<=steps;k++){
            double t=k/(double)steps;
            Closest c=closest(at(a0,t),at(a1,t),at(b0,t),at(b1,t));
            double d2=c.a.subtract(c.b).lengthSqr(), r=contactRadius(a0,a1,b0,b1,c);
            if(Double.isFinite(d2)&&r>0D&&d2<r*r){if(first==null)first=c;deepest=Math.min(deepest,Math.sqrt(d2)/r);}
        }
        if(first==null)return null;
        // A shallow glancing overlap that has already separated should not pull
        // the tails back toward an old normal. Deep swept crossings remain active.
        if(ed>=er*er && deepest>.65D)return null;
        return new Contact(first,true);
    }
    private static final class Closest {final Vec3 a,b;final double s,t;Closest(Vec3 a,Vec3 b,double s,double t){this.a=a;this.b=b;this.s=s;this.t=t;}}
    private static double clamp(double x){return Math.max(0D,Math.min(1D,x));}
    private static Closest closest(Vec3 p1,Vec3 q1,Vec3 p2,Vec3 q2){
        Vec3 d1=q1.subtract(p1),d2=q2.subtract(p2),r=p1.subtract(p2);
        double a=d1.dot(d1),e=d2.dot(d2),f=d2.dot(r),s,t;
        if(a<=1e-12 && e<=1e-12){s=t=0D;}
        else if(a<=1e-12){s=0D;t=clamp(f/e);}
        else {double c=d1.dot(r);if(e<=1e-12){t=0D;s=clamp(-c/a);}else{
            double b=d1.dot(d2),denom=a*e-b*b;
            s=denom>1e-12?clamp((b*f-c*e)/denom):0D;t=(b*s+f)/e;
            if(t<0D){t=0D;s=clamp(-c/a);}else if(t>1D){t=1D;s=clamp((b-c)/a);}
        }}
        return new Closest(p1.add(d1.scale(s)),p2.add(d2.scale(t)),s,t);
    }
}
