package com.example.hardcoretree.entity.siege;

import net.minecraft.block.Blocks;
import net.minecraft.block.VineBlock;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;

public class SiegeBuildGoal extends Goal {
    private final MobEntity mob;

    public SiegeBuildGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
    }

    private boolean isThickObstacle(Vec3d start, Vec3d direction) {
        for (int i = 1; i <= 4; i++) {
            Vec3d p = start.add(direction.multiply(i));
            BlockPos pos = BlockPos.ofFloored(p);
            if (!this.mob.getWorld().getBlockState(pos).isSolidBlock(this.mob.getWorld(), pos)) {
                return false; 
            }
        }
        return true; 
    }

    @Override
    public boolean canStart() {
        if (!this.mob.horizontalCollision) return false;
        
        // Check obstruction thickness
        Vec3d start = this.mob.getEyePos();
        Vec3d dir = this.mob.getRotationVec(1.0F); // Assuming facing wall due to collision
        
        // Only build if obstacle is THICK
        return isThickObstacle(start, dir);
    }

    @Override
    public boolean shouldContinue() {
        // Continue until we clear the obstacle or target lost
        return this.mob.getTarget() != null && !this.mob.getNavigation().isIdle();
    }

    @Override
    public void start() {
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.mob.getTarget() == null) return;

        // Look down to place blocks
        this.mob.getLookControl().lookAt(this.mob.getX(), this.mob.getY() - 1, this.mob.getZ());
        
        // Jump constantly
        this.mob.getJumpControl().setActive();

        // Place block if in air and space below is empty
        BlockPos feetPos = this.mob.getBlockPos();
        BlockPos placePos = feetPos.down();
        World world = this.mob.getWorld();

        // Only place if we are high enough (not stuck in block) and below is air
        // mob.getY() % 1.0 check helps ensure we are at peak of jump?
        // Actually, if we jump, we reach Y+1.2.
        // If placePos is Air, place.
        if (world.getBlockState(placePos).isReplaceable()) {
             world.setBlockState(placePos, Blocks.MOSSY_COBBLESTONE.getDefaultState());
             placeVines(world, placePos);
             this.mob.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        }
    }

    private void placeVines(World world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (dir.getAxis().isHorizontal()) {
                BlockPos side = pos.offset(dir);
                if (world.getBlockState(side).isAir()) {
                    world.setBlockState(side, Blocks.VINE.getDefaultState().with(VineBlock.getFacingProperty(dir.getOpposite()), true));
                }
            }
        }
    }
}

