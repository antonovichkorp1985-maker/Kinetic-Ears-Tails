package com.yellowfire.faradayears.client.render;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.List;

/** Approximate downward collision for cosmetic hairs, cached per rendered layer. */
final class FurGroundCollider {
    private final Level level;
    private final HashMap<Long,List<AABB>> cache=new HashMap<>();
    FurGroundCollider(Level level) {this.level=level;}
    Vec3 lift(Vec3 root,Vec3 p) {
        if(level==null || p.y>=root.y-0.002D || root.y-p.y>2.0D) return p;
        int x=(int)Math.floor(p.x),z=(int)Math.floor(p.z);
        int low=(int)Math.floor(p.y),high=(int)Math.floor(root.y+0.04D);
        double best=Double.NEGATIVE_INFINITY;
        for(int y=low;y<=high;y++) {
            final int yy=y;long key=BlockPos.asLong(x,y,z);
            List<AABB> boxes=cache.computeIfAbsent(key,k->{BlockPos pos=new BlockPos(x,yy,z);return level.getBlockState(pos).getCollisionShape(level,pos).toAabbs();});
            double lx=p.x-x,lz=p.z-z;
            for(AABB box:boxes) {
                double top=y+box.maxY;
                if(lx>=box.minX-1.0E-6D && lx<=box.maxX+1.0E-6D && lz>=box.minZ-1.0E-6D && lz<=box.maxZ+1.0E-6D && top<=root.y+0.04D && p.y<top && top>best) best=top;
            }
        }
        return Double.isFinite(best) ? new Vec3(p.x,best+0.005D,p.z) : p;
    }
}
