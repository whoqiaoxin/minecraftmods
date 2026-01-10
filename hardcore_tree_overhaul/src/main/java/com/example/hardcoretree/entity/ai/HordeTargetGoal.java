package com.example.hardcoretree.entity.ai;

import com.example.hardcoretree.HardcoreTreeMod;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.EnumSet;

public class HordeTargetGoal extends Goal {
    private final MobEntity mob;

    public HordeTargetGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.TARGET));
    }

    @Override
    public boolean canStart() {
        // If it's a horde zombie and doesn't have a target
        return mob.getCommandTags().contains("horde_zombie") && (mob.getTarget() == null || !mob.getTarget().isAlive());
    }

    @Override
    public boolean shouldContinue() {
        return canStart();
    }

    @Override
    public void tick() {
        if (mob.getTarget() == null || !mob.getTarget().isAlive()) {
            findAndSetTarget();
        }
    }

    private void findAndSetTarget() {
        if (mob.getWorld() instanceof ServerWorld world) {
            // Find nearest player with Horde effect
            ServerPlayerEntity nearestPlayer = null;
            double minDist = Double.MAX_VALUE;

            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.hasStatusEffect(HardcoreTreeMod.HORDE_ENTRY)) {
                    double dist = mob.squaredDistanceTo(player);
                    if (dist < minDist) {
                        minDist = dist;
                        nearestPlayer = player;
                    }
                }
            }

            if (nearestPlayer != null) {
                mob.setTarget(nearestPlayer);
            }
        }
    }
}
