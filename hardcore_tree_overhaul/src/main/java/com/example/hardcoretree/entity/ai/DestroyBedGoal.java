package com.example.hardcoretree.entity.ai;

import com.example.hardcoretree.entity.ReinforcedZombieEntity;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.goal.MoveToTargetPosGoal;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

public class DestroyBedGoal extends MoveToTargetPosGoal {
    private final PathAwareEntity mob;

    public DestroyBedGoal(PathAwareEntity mob, double speed, int maxYDifference) {
        super(mob, speed, 24, maxYDifference);
        this.mob = mob;
    }

    @Override
    public boolean canStart() {
        if (!this.mob.getWorld().getGameRules().getBoolean(net.minecraft.world.GameRules.DO_MOB_GRIEFING)) {
            return false;
        }
        return super.canStart();
    }

    @Override
    public void start() {
        super.start();
        if (this.mob instanceof ReinforcedZombieEntity) {
            ((ReinforcedZombieEntity)this.mob).setBreakTargetPos(this.targetPos);
        }
    }

    @Override
    public void stop() {
        super.stop();
        if (this.mob instanceof ReinforcedZombieEntity) {
            ((ReinforcedZombieEntity)this.mob).setBreakTargetPos(null);
        }
    }

    @Override
    protected boolean isTargetPos(WorldView world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BedBlock;
    }

    @Override
    public void tick() {
        super.tick();
        World world = this.mob.getWorld();
        
        if (this.hasReached() && this.targetPos != null) {
            if (world.getBlockState(this.targetPos).getBlock() instanceof BedBlock) {
                world.breakBlock(this.targetPos, true, this.mob);
            }
        }
    }
}
