package com.example.hardcoretree.mixin;

import com.example.hardcoretree.entity.ai.siege.EliteSiegeLogic;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public class EliteSiegeMobMixin {
    @Inject(method = "setTarget", at = @At("HEAD"))
    private void onSetTarget(LivingEntity target, CallbackInfo ci) {
        EliteSiegeLogic.onTargetSet((MobEntity)(Object)this, target);
    }
}
