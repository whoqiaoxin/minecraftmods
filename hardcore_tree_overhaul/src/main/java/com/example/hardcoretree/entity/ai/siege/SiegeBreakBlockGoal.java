package com.example.hardcoretree.entity.ai.siege;

import net.minecraft.block.Block;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Hand;
import java.util.EnumSet;

public class SiegeBreakBlockGoal extends Goal {
    private final MobEntity mob;
    private SiegeUtils.Obstruction obstruction;
    private int breakProgress;

    public SiegeBreakBlockGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (!SiegeUtils.isSiegeVariant(mob)) return false;
        
        if (mob.horizontalCollision || (mob.getNavigation().isIdle() && mob.getTarget() != null)) {
            obstruction = SiegeUtils.findObstruction(mob);
            return obstruction != null && !obstruction.isThick;
        }
        return false;
    }

    @Override
    public void start() {
        breakProgress = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void stop() {
        obstruction = null;
    }

    @Override
    public void tick() {
        if (obstruction == null) return;
        
        mob.getLookControl().lookAt(obstruction.pos.getX() + 0.5, obstruction.pos.getY() + 0.5, obstruction.pos.getZ() + 0.5, 90.0F, 90.0F);
        mob.setBodyYaw(mob.getHeadYaw());
        
        breakProgress++;
        if (breakProgress % 2 == 0) { 
             mob.getWorld().syncWorldEvent(2001, obstruction.pos, Block.getRawIdFromState(mob.getWorld().getBlockState(obstruction.pos)));
             mob.swingHand(Hand.MAIN_HAND);
        }

        // Elite: Instant (1 tick). Normal: 6 ticks.
        int limit = SiegeUtils.isElite(mob) ? 1 : 6;
        if (breakProgress >= limit) { 
            mob.getWorld().breakBlock(obstruction.pos, true, mob);
            obstruction = null; 
        }
    }
    
    @Override
    public boolean shouldContinue() {
        return obstruction != null && SiegeUtils.isSolid(mob.getWorld(), obstruction.pos);
    }
}
