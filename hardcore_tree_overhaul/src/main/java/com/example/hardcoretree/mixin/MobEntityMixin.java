package com.example.hardcoretree.mixin;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin extends LivingEntity {

    protected MobEntityMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initialize", at = @At("TAIL"))
    private void onInitialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, net.minecraft.entity.EntityData entityData, CallbackInfoReturnable<net.minecraft.entity.EntityData> cir) {
        // Existing Logic: Neutral/Hostile Mobs Effects
        if (this instanceof Monster || this instanceof Angerable) {
            if (this.random.nextFloat() < 0.03f) {
                int amplifier = this.random.nextInt(3);
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, StatusEffectInstance.INFINITE, amplifier));
            }
            if (this.random.nextFloat() < 0.03f) {
                int amplifier = this.random.nextInt(3);
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, amplifier));
            }
            if (this.random.nextFloat() < 0.03f) {
                int amplifier = this.random.nextInt(3);
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, amplifier));
            }
        }
        
        // Blaze Equipment Logic
        if ((Object)this instanceof BlazeEntity blaze) {
            // 25% Chance to wear a Helmet (Total)
            if (this.random.nextFloat() < 0.25f) {
                ItemStack helmet;
                // 50% Gold, 50% Diamond
                if (this.random.nextBoolean()) {
                    helmet = new ItemStack(Items.GOLDEN_HELMET);
                } else {
                    helmet = new ItemStack(Items.DIAMOND_HELMET);
                }
                
                var enchantmentRegistry = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
                
                // Add Curse of Vanishing (Always)
                var vanishingCurse = enchantmentRegistry.getEntry(Enchantments.VANISHING_CURSE);
                if (vanishingCurse.isPresent()) {
                    helmet.addEnchantment(vanishingCurse.get(), 1);
                }

                // Add Protection (Level 0-6)
                // Note: Level 0 means no protection enchantment? Or just level 1-6?
                // User said "0 to 6". Level 0 usually implies no enchantment or level 1.
                // Assuming Random 0-6: 0=None, 1=Prot I, ..., 6=Prot VI (if possible, vanilla max is IV)
                // We can force higher levels.
                int protLevel = this.random.nextInt(7); // 0 to 6
                if (protLevel > 0) {
                     var protection = enchantmentRegistry.getEntry(Enchantments.PROTECTION);
                     if (protection.isPresent()) {
                         helmet.addEnchantment(protection.get(), protLevel);
                     }
                }
                
                blaze.equipStack(EquipmentSlot.HEAD, helmet);
                blaze.setEquipmentDropChance(EquipmentSlot.HEAD, 0.0f);
            }
        }
    }
}
