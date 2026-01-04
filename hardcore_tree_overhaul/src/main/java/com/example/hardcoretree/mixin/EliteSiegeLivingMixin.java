package com.example.hardcoretree.mixin;

import com.example.hardcoretree.entity.ai.siege.EliteSiegeLogic;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class EliteSiegeLivingMixin {
    @Inject(method = "damage", at = @At("RETURN"))
    private void onDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) { 
            if ((Object)this instanceof MobEntity) {
                EliteSiegeLogic.onDamaged((MobEntity)(Object)this);
            }
        }
    }

    @Inject(method = "onDeath", at = @At("HEAD"))
    private void onDeath(DamageSource source, CallbackInfo ci) {
        if ((Object)this instanceof MobEntity) {
            EliteSiegeLogic.onDeath((MobEntity)(Object)this, source);
        }
    }
}
