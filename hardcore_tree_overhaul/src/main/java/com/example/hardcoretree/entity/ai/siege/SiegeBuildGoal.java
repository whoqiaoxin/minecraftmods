package com.example.hardcoretree.entity.ai.siege;

import net.minecraft.block.Blocks;
import net.minecraft.block.VineBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import java.util.EnumSet;

public class SiegeBuildGoal extends Goal {
    private final MobEntity mob;
    private SiegeUtils.Obstruction obstruction;
    private boolean pillarMode;
    private int timer;

    public SiegeBuildGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (!SiegeUtils.isSiegeVariant(mob)) return false;
        
        LivingEntity target = mob.getTarget();
        
        // 1. Pillar Mode: Target is high and close
        if (target != null) {
            double dy = target.getY() - mob.getY();
            double hDistSq = mob.squaredDistanceTo(target.getX(), mob.getY(), target.getZ());
            
            if (dy > 1.5 && hDistSq < 4.0) { // Target > 1.5 blocks up, < 2 blocks away horizontally
                pillarMode = true;
                obstruction = null;
                return true;
            }
        }

        // 2. Wall Climb Mode: Stuck on any obstruction
        if (mob.horizontalCollision || (mob.getNavigation().isIdle() && target != null)) {
            obstruction = SiegeUtils.findObstruction(mob);
            if (obstruction != null) {
                // Building over thin walls is allowed but maybe with a logic check or 
                // just let it happen since building is higher priority than breaking.
                pillarMode = false;
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        timer = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        // Look up fast
        mob.getLookControl().lookAt(mob.getX(), mob.getY() + 2, mob.getZ(), 90.0F, 90.0F);
        mob.setBodyYaw(mob.getHeadYaw());
        
        // Jump
        mob.getJumpControl().setActive();
        
        timer++;
        
        // If jumped high enough, place block
        if (timer > 5 && !mob.isOnGround()) {
            BlockPos feet = mob.getBlockPos();
            BlockPos below = feet.down();
            
            // If air below (we jumped), place block
            if (mob.getWorld().getBlockState(below).isAir() || !mob.getWorld().getBlockState(below).isSolid()) {
                mob.getWorld().setBlockState(below, Blocks.MOSSY_COBBLESTONE.getDefaultState());
                placeVines(below);
                
                // Reset/Continue logic
                if (pillarMode) {
                    timer = 0; // Reset timer to allow continuous pillaring
                } else {
                    obstruction = null; // Wall climb step done, re-evaluate
                }
            }
        }
        
        if (timer > 20) {
            obstruction = null;
            pillarMode = false;
        }
    }
    
    private void placeVines(BlockPos pos) {
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos side = pos.offset(dir);
            if (mob.getWorld().getBlockState(side).isAir()) {
                mob.getWorld().setBlockState(side, Blocks.VINE.getDefaultState().with(VineBlock.getFacingProperty(dir.getOpposite()), true));
            }
        }
    }
    
    @Override
    public boolean shouldContinue() {
        if (pillarMode) {
             LivingEntity target = mob.getTarget();
             if (target == null) return false;
             double dy = target.getY() - mob.getY();
             double hDistSq = mob.squaredDistanceTo(target.getX(), mob.getY(), target.getZ());
             
             // Stop if reached height OR target moved away
             if (dy <= 1.0 || hDistSq > 5.0) return false;
             return timer < 20;
        }
        return obstruction != null && timer < 20;
    }
}
