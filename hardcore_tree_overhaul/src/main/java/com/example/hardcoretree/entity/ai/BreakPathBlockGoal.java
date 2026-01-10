package com.example.hardcoretree.entity.ai;

import com.example.hardcoretree.entity.ReinforcedZombieEntity;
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
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;

import java.util.EnumSet;

public class BreakPathBlockGoal extends Goal {
    private final MobEntity mob;
    private BlockPos targetBlock;
    private int breakProgress;
    private int attackCooldown;

    public BreakPathBlockGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
    }

    private Vec3d getTargetPos() {
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            return target.getPos();
        }
        if (this.mob instanceof ReinforcedZombieEntity) {
            BlockPos pos = ((ReinforcedZombieEntity)this.mob).getBreakTargetPos();
            if (pos != null) {
                return pos.toCenterPos();
            }
        }
        return null;
    }

    private Vec3d getTargetEyePos() {
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            return target.getEyePos();
        }
        if (this.mob instanceof ReinforcedZombieEntity) {
            BlockPos pos = ((ReinforcedZombieEntity)this.mob).getBreakTargetPos();
            if (pos != null) {
                return pos.toCenterPos();
            }
        }
        return null;
    }

    @Override
    public boolean canStart() {
        if (!this.mob.getWorld().getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) {
            return false;
        }
        
        Vec3d targetPos = getTargetPos();
        if (targetPos == null) {
            return false;
        }

        // 1. If we are stuck on a wall, try to find what to break
        if (this.mob.horizontalCollision) {
            if (findObstruction()) return true;
        }

        // 2. If we have no path (Navigation Idle) but have a target, implies blocked by walls.
        // Start goal to "Blind Walk" towards target until we hit the wall.
        if (this.mob.getNavigation().isIdle() && this.mob.squaredDistanceTo(targetPos) > 1.0) {
            return true;
        }

        return false;
    }

    private boolean findObstruction() {
        Vec3d targetEyePos = getTargetEyePos();
        Vec3d targetPos = getTargetPos();
        
        if (targetEyePos == null || targetPos == null) return false;

        // 1. Raycast (Best for line of sight)
        if (raycastObstruction(this.mob.getEyePos(), targetEyePos)) return true;
        if (raycastObstruction(this.mob.getPos().add(0, 0.5, 0), targetPos.add(0, 0.5, 0))) return true;

        // 2. Fallback: Check immediate block in direction of target
        Vec3d dir = targetPos.subtract(this.mob.getPos()).normalize();
        
        for (double d : new double[]{0.5, 1.0, 1.5}) {
             Vec3d p = this.mob.getPos().add(dir.multiply(d));
             if (checkAndSetTarget(p)) return true;
        }

        return false;
    }

    private boolean checkAndSetTarget(Vec3d p) {
        BlockPos headPos = BlockPos.ofFloored(p.x, this.mob.getEyeY(), p.z);
        if (isBreakable(headPos)) {
            this.targetBlock = headPos;
            return true;
        }
        
        BlockPos bodyPos = BlockPos.ofFloored(p.x, this.mob.getY() + 0.5, p.z);
        if (isBreakable(bodyPos)) {
            this.targetBlock = bodyPos;
            return true;
        }
        return false;
    }

    private boolean raycastObstruction(Vec3d start, Vec3d end) {
        Vec3d direction = end.subtract(start);
        double distance = direction.length();
        
        if (distance > 2.5) { 
            end = start.add(direction.normalize().multiply(2.5));
        }

        BlockHitResult result = this.mob.getWorld().raycast(new RaycastContext(
            start, end,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            this.mob
        ));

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
        // Ignore climbable blocks (prefer climbing)
        if (block == Blocks.VINE || block == Blocks.LADDER || block == Blocks.GLOW_LICHEN || block == Blocks.WEEPING_VINES || block == Blocks.TWISTING_VINES) {
            return false;
        }

        if (block == Blocks.OBSIDIAN || 
            block == Blocks.REINFORCED_DEEPSLATE || 
            block == Blocks.BEDROCK || 
            block == Blocks.BARRIER ||
            block == Blocks.END_PORTAL_FRAME) {
            return false;
        }
        return true;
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
        Vec3d targetPos = getTargetPos();
        if (targetPos == null) return false;

        if (this.targetBlock != null) {
            return isBreakable(this.targetBlock) && this.mob.squaredDistanceTo(this.targetBlock.toCenterPos()) < 4.5;
        }

        return this.mob.squaredDistanceTo(targetPos) > 1.0; 
    }

    @Override
    public void tick() {
        Vec3d targetPos = getTargetPos();
        if (targetPos == null) return;

        // --- Attack Logic Integration ---
        // Since this goal overrides ZombieAttackGoal, we must manually trigger attacks if close enough.
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }
        
        LivingEntity actualTarget = this.mob.getTarget();
        if (actualTarget != null && this.mob.squaredDistanceTo(actualTarget) < 3.5) { // Attack range check
            if (this.attackCooldown <= 0) {
                this.attackCooldown = 20; // 1 second cooldown
                this.mob.swingHand(Hand.MAIN_HAND);
                this.mob.tryAttack(actualTarget);
            }
        }

        if (this.targetBlock == null) {
            if (findObstruction()) {
                this.mob.getNavigation().stop();
                this.mob.getLookControl().lookAt(this.targetBlock.getX() + 0.5, this.targetBlock.getY() + 0.5, this.targetBlock.getZ() + 0.5);
            } else {
                this.mob.getMoveControl().moveTo(targetPos.x, targetPos.y, targetPos.z, 1.0);
                this.mob.getLookControl().lookAt(targetPos.x, targetPos.y, targetPos.z, 90.0F, 90.0F);
                this.mob.setBodyYaw(this.mob.getHeadYaw());
            }
            return;
        }

        // --- Breaking Logic ---
        this.mob.getLookControl().lookAt(targetPos.x, targetPos.y, targetPos.z, 90.0F, 90.0F);
        this.mob.setBodyYaw(this.mob.getHeadYaw());

        this.breakProgress++;
        
        if (this.breakProgress % 5 == 0) {
            this.mob.getWorld().syncWorldEvent(2001, this.targetBlock, Block.getRawIdFromState(this.mob.getWorld().getBlockState(this.targetBlock)));
            this.mob.swingHand(Hand.MAIN_HAND);
        }

        if (this.breakProgress >= 20) { 
            this.mob.getWorld().breakBlock(this.targetBlock, true, this.mob);
            this.targetBlock = null; 
            this.breakProgress = 0;
        }
    }
}
