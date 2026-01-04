package com.example.hardcoretree.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonFight;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderDragonEntity.class)
public abstract class EnderDragonEntityMixin extends MobEntity {

    @Shadow @Nullable public abstract EnderDragonFight getFight();

    protected EnderDragonEntityMixin(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "createEnderDragonAttributes", at = @At("RETURN"), cancellable = true)
    private static void onCreateAttributes(CallbackInfoReturnable<DefaultAttributeContainer.Builder> cir) {
        // Set max health to 1200
        cir.setReturnValue(cir.getReturnValue().add(EntityAttributes.GENERIC_MAX_HEALTH, 1200.0));
    }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void onDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        // Immune to explosion damage
        if (source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            cir.setReturnValue(false);
        }
    }

    private int regenTimer = 0;

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void onTickMovement(CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        EnderDragonEntity dragon = (EnderDragonEntity)(Object)this;
        
        // Check if Sitting/Perching (Phase is SITTING_*)
        if (dragon.getPhaseManager().getCurrent().getType() == PhaseType.SITTING_FLAMING ||
            dragon.getPhaseManager().getCurrent().getType() == PhaseType.SITTING_SCANNING ||
            dragon.getPhaseManager().getCurrent().getType() == PhaseType.SITTING_ATTACKING) {
            
            if (regenTimer++ >= 20) { // Every second (20 ticks)
                regenTimer = 0;
                
                int healAmount = 10;
                EnderDragonFight fight = this.getFight();
                if (fight != null) {
                    // Check crystal count
                    if (fight.getAliveEndCrystals() == 0) {
                        healAmount = 5;
                    }
                }
                
                if (this.getHealth() < this.getMaxHealth()) {
                    this.heal(healAmount);
                }
            }
        } else {
            regenTimer = 0;
        }
    }
}

