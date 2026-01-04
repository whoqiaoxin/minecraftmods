package com.example.hardcoretree.entity.siege;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.EnumSet;

public class SiegeBreakGoal extends Goal {
    private final MobEntity mob;
    private BlockPos targetBlock;
    private int breakProgress;
    private int attackCooldown;

    public SiegeBreakGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
    }

    private boolean isThickObstacle(Vec3d start, Vec3d direction) {
        // Check 1, 2, 3, 4 blocks ahead
        for (int i = 1; i <= 4; i++) {
            Vec3d p = start.add(direction.multiply(i));
            BlockPos pos = BlockPos.ofFloored(p);
            // If we find Air/Passable within 4 blocks, it's THIN.
            if (!this.mob.getWorld().getBlockState(pos).isSolidBlock(this.mob.getWorld(), pos)) {
                return false; 
            }
        }
        return true; // All 4 blocks are solid -> THICK
    }

    @Override
    public boolean canStart() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) return false;

        // 1. Collision
        if (this.mob.horizontalCollision) {
            if (findObstruction()) {
                // If obstruction is THICK, we do NOT start (let BuildGoal handle it)
                if (checkThickness()) return false;
                return true;
            }
        }

        // 2. Blind Walk (No Path)
        if (this.mob.getNavigation().isIdle() && this.mob.squaredDistanceTo(target) > 1.0) {
            return true;
        }

        return false;
    }

    private boolean checkThickness() {
        if (targetBlock == null) return false;
        Vec3d start = this.mob.getEyePos();
        Vec3d targetCenter = this.mob.getTarget().getPos().add(0, this.mob.getTarget().getHeight() * 0.5, 0);
        Vec3d dir = targetCenter.subtract(start).normalize();
        
        // Use exact block center for alignment
        Vec3d blockCenter = targetBlock.toCenterPos();
        Vec3d blockDir = blockCenter.subtract(start).normalize(); // Or just use target dir?
        // Using target dir is better for "Thickness in direction of travel"
        
        return isThickObstacle(start, dir);
    }

    private boolean findObstruction() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) return false;

        if (raycastObstruction(this.mob.getEyePos(), target.getEyePos())) return true;
        if (raycastObstruction(this.mob.getPos().add(0, 0.5, 0), target.getPos().add(0, 0.5, 0))) return true;

        Vec3d dir = target.getPos().subtract(this.mob.getPos()).normalize();
        for (double d : new double[]{0.5, 1.0, 1.5}) {
             Vec3d p = this.mob.getPos().add(dir.multiply(d));
             if (checkAndSetTarget(p)) return true;
        }
        return false;
    }

    private boolean checkAndSetTarget(Vec3d p) {
        BlockPos headPos = BlockPos.ofFloored(p.x, this.mob.getEyeY(), p.z);
        if (isBreakable(headPos)) { this.targetBlock = headPos; return true; }
        
        BlockPos bodyPos = BlockPos.ofFloored(p.x, this.mob.getY() + 0.5, p.z);
        if (isBreakable(bodyPos)) { this.targetBlock = bodyPos; return true; }
        return false;
    }

    private boolean raycastObstruction(Vec3d start, Vec3d end) {
        Vec3d direction = end.subtract(start);
        if (direction.length() > 2.5) end = start.add(direction.normalize().multiply(2.5));

        BlockHitResult result = this.mob.getWorld().raycast(new RaycastContext(
            start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this.mob));

        if (result.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = result.getBlockPos();
            if (isBreakable(pos)) {
                this.targetBlock = pos;
                return true;
            }
        }
        return false;
    }

    private boolean isBreakable(BlockPos pos) {
        BlockState state = this.mob.getWorld().getBlockState(pos);
        if (state.isAir() || state.getHardness(this.mob.getWorld(), pos) < 0) return false;
        Block block = state.getBlock();
        return block != Blocks.OBSIDIAN && block != Blocks.REINFORCED_DEEPSLATE && 
               block != Blocks.BEDROCK && block != Blocks.BARRIER && block != Blocks.END_PORTAL_FRAME;
    }

    @Override
    public void start() {
        this.breakProgress = 0;
        this.attackCooldown = 0;
        this.mob.getNavigation().stop(); 
    }

    @Override
    public void stop() {
        this.breakProgress = 0;
        this.targetBlock = null;
    }

    @Override
    public boolean shouldContinue() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) return false;

        if (this.targetBlock != null) {
            // Re-check thickness in case we moved?
            // Or if we hit a thick wall, stop immediately
            if (checkThickness()) return false;
            return isBreakable(this.targetBlock) && this.mob.squaredDistanceTo(this.targetBlock.toCenterPos()) < 4.5;
        }
        return this.mob.squaredDistanceTo(target) > 1.0; 
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) return;

        // Attack Logic
        if (this.attackCooldown > 0) this.attackCooldown--;
        if (this.mob.squaredDistanceTo(target) < 3.5) {
            if (this.attackCooldown <= 0) {
                this.attackCooldown = 20;
                this.mob.swingHand(Hand.MAIN_HAND);
                this.mob.tryAttack(target);
            }
        }

        if (this.targetBlock == null) {
            if (findObstruction()) {
                // Found wall. Check if Thick.
                if (checkThickness()) {
                    // Thick wall! Stop goal so BuildGoal can take over.
                    this.targetBlock = null; // Clear so next tick fails?
                    // actually setting targetBlock=null keeps us in this branch.
                    // We need to exit the goal.
                    // But tick() returns void.
                    // We can't cancel self easily.
                    // But next shouldContinue() will check checkThickness() and return false.
                    // So we just return here.
                    return; 
                }
                this.mob.getNavigation().stop();
                this.mob.getLookControl().lookAt(this.targetBlock.getX() + 0.5, this.targetBlock.getY() + 0.5, this.targetBlock.getZ() + 0.5);
            } else {
                // Blind Walk
                this.mob.getMoveControl().moveTo(target.getX(), target.getY(), target.getZ(), 1.0);
                this.mob.getLookControl().lookAt(target, 90.0F, 90.0F);
                this.mob.setBodyYaw(this.mob.getHeadYaw());
                
                // If jumpable?
                // If collision, jump?
                if (this.mob.horizontalCollision) this.mob.getJumpControl().setActive();
            }
            return;
        }

        // Break Logic
        this.mob.getLookControl().lookAt(target, 90.0F, 90.0F);
        this.mob.setBodyYaw(this.mob.getHeadYaw());

        this.breakProgress++;
        if (this.breakProgress % 5 == 0) {
            this.mob.getWorld().syncWorldEvent(2001, this.targetBlock, Block.getRawIdFromState(this.mob.getWorld().getBlockState(this.targetBlock)));
            this.mob.swingHand(Hand.MAIN_HAND);
        }

        // 5x Player Hand Speed
        BlockState state = this.mob.getWorld().getBlockState(this.targetBlock);
        float hardness = state.getHardness(this.mob.getWorld(), this.targetBlock);
        int breakTime = (int)((hardness * 30) / 5); // 30 = 1.5s (player hand for hardness 1). /5 = 5x speed.
        if (breakTime < 5) breakTime = 5; // Min 5 ticks

        if (this.breakProgress >= breakTime) { 
            this.mob.getWorld().breakBlock(this.targetBlock, true, this.mob);
            this.targetBlock = null; 
            this.breakProgress = 0;
        }
        
        // Jump if possible while breaking
        if (this.mob.horizontalCollision) this.mob.getJumpControl().setActive();
    }
}

