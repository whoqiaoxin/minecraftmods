package com.example.hardcoretree.entity.ai;

import com.example.hardcoretree.entity.SiegeMob;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.mob.MobEntity;

public class SiegeTargetGoal<T extends LivingEntity> extends ActiveTargetGoal<T> {
    public SiegeTargetGoal(MobEntity mob, Class<T> targetClass) {
        super(mob, targetClass, false); // checkVisibility = false (Track through walls)
    }

    @Override
    public boolean canStart() {
        return this.mob instanceof SiegeMob && ((SiegeMob)this.mob).isSiegeVariant() && super.canStart();
    }
}

