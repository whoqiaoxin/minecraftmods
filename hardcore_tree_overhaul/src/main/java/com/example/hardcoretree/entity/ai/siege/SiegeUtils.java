package com.example.hardcoretree.entity.ai.siege;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class SiegeUtils {

    public static class Obstruction {
        public BlockPos pos;
        public boolean isThick; // >= 4 blocks deep
        
        public Obstruction(BlockPos pos, boolean isThick) {
            this.pos = pos;
            this.isThick = isThick;
        }
    }

    public static boolean isSiegeVariant(MobEntity mob) {
        return mob.getCommandTags().contains("siege_variant");
    }

    public static boolean isElite(MobEntity mob) {
        return mob.getCommandTags().contains("elite_variant");
    }

    public static Obstruction findObstruction(MobEntity mob) {
        LivingEntity target = mob.getTarget();
        if (target == null) return null;

        Vec3d dir = target.getPos().subtract(mob.getPos()).normalize();
        
        Vec3d checkPos = mob.getEyePos().add(dir);
        BlockPos pos = BlockPos.ofFloored(checkPos);
        
        if (isSolid(mob.getWorld(), pos)) {
            return new Obstruction(pos, checkThickness(mob.getWorld(), pos, dir));
        }
        
        checkPos = mob.getPos().add(dir); 
        pos = BlockPos.ofFloored(checkPos.x, mob.getY() + 0.5, checkPos.z);
        
        if (isSolid(mob.getWorld(), pos)) {
            return new Obstruction(pos, checkThickness(mob.getWorld(), pos, dir));
        }

        return null;
    }

    private static boolean checkThickness(World world, BlockPos start, Vec3d dir) {
        for (int i = 1; i < 4; i++) {
            BlockPos p = BlockPos.ofFloored(start.getX() + dir.x * i, start.getY(), start.getZ() + dir.z * i);
            if (!isSolid(world, p)) return false; 
        }
        return true; 
    }

    public static boolean isSolid(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.getHardness(world, pos) < 0) return false;
        
        // Ignore climbables (prefer climbing)
        if (state.isOf(net.minecraft.block.Blocks.VINE) || 
            state.isOf(net.minecraft.block.Blocks.LADDER) || 
            state.isOf(net.minecraft.block.Blocks.GLOW_LICHEN)) {
            return false;
        }
        
        return true; 
    }
}
