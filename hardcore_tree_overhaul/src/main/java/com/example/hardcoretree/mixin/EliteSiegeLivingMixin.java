package com.example.hardcoretree.mixin;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.entity.ai.siege.EliteSiegeLogic;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;
import java.util.Map;

@Mixin(LivingEntity.class)
public abstract class EliteSiegeLivingMixin {
    @Shadow public abstract boolean hasStatusEffect(net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect);
    @Shadow public abstract Map<net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect>, StatusEffectInstance> getActiveStatusEffects();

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

    @Inject(method = "clearStatusEffects", at = @At("HEAD"), cancellable = true)
    private void onClearStatusEffects(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity)(Object)this;
        if (entity.getWorld().isClient) return;

        // Check if Horde is present
        var hordeEntry = HardcoreTreeMod.HORDE_ENTRY;
        if (hordeEntry != null && entity.hasStatusEffect(hordeEntry)) {
            // Manually clear all but Horde
            Iterator<Map.Entry<net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect>, StatusEffectInstance>> iterator = entity.getActiveStatusEffects().entrySet().iterator();
            boolean changed = false;
            while (iterator.hasNext()) {
                Map.Entry<net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect>, StatusEffectInstance> entry = iterator.next();
                if (entry.getKey() != hordeEntry) {
                    iterator.remove();
                    changed = true;
                }
            }
            cir.setReturnValue(changed);
        }
    }
}
