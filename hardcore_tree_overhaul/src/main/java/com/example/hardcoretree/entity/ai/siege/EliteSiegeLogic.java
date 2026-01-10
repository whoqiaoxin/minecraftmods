package com.example.hardcoretree.entity.ai.siege;

import com.example.hardcoretree.HardcoreTreeMod;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ExperienceBottleEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.List;
import java.util.Optional;

public class EliteSiegeLogic {

    public static void onTargetSet(MobEntity mob, LivingEntity newTarget) {
        if (newTarget != null && mob.getTarget() == null) {
            if (!SiegeUtils.isElite(mob)) return;
            
            float roll = mob.getRandom().nextFloat();
            if (roll < 0.5f) {
                throwPotion(mob, Potions.STRONG_SWIFTNESS, false); 
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 6000, 2)); 
            } else if (roll < 0.8f) { 
                throwPotion(mob, Potions.STRONG_STRENGTH, false); 
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 6000, 2)); 
            } else if (roll < 0.9f) { 
                throwPotion(mob, Potions.INVISIBILITY, false); 
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 6000, 1)); 
            }
        }
    }
    
    public static void onDamaged(MobEntity mob) {
        if (!SiegeUtils.isElite(mob)) return;
        
        float roll = mob.getRandom().nextFloat();
        if (roll < 0.2f) {
            // Poison II
            throwPotion(mob, Potions.STRONG_POISON, true); 
        } else if (roll < 0.3f) { 
            throwPotion(mob, Potions.HARMING, false); 
        } else if (roll < 0.4f) { 
            throwPotion(mob, Potions.INVISIBILITY, false);
        }
    }
    
    public static void onDeath(MobEntity mob, DamageSource source) {
        if (!SiegeUtils.isElite(mob)) {
            HardcoreTreeMod.LOGGER.info("Mob died but it was not Elite");
            return;
        }
        HardcoreTreeMod.LOGGER.info("Elite mob died! Attacker: " + source.getAttacker());
        
        mob.dropStack(new ItemStack(Items.DIAMOND, mob.getRandom().nextInt(4))); 
        mob.dropStack(new ItemStack(Items.MOSSY_COBBLESTONE, 5 + mob.getRandom().nextInt(66))); 
        mob.dropStack(new ItemStack(Items.GOLDEN_APPLE, mob.getRandom().nextInt(4))); 
        
        int potionCount = 2 + mob.getRandom().nextInt(7);
        for(int i=0; i<potionCount; i++) {
             Registries.POTION.getRandom(mob.getRandom()).ifPresent(entry -> {
                 ItemStack stack = new ItemStack(Items.POTION);
                 stack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(entry));
                 mob.dropStack(stack);
             });
        }
        
        mob.dropStack(new ItemStack(Items.STICK, 4 + mob.getRandom().nextInt(3))); 
        mob.dropStack(new ItemStack(Items.IRON_INGOT, 3 + mob.getRandom().nextInt(3))); 
        mob.dropStack(new ItemStack(Items.CRYING_OBSIDIAN, 8 + mob.getRandom().nextInt(16))); 
        
        for(int i=0; i<12; i++) {
             ExperienceBottleEntity xp = new ExperienceBottleEntity(mob.getWorld(), mob.getX(), mob.getY() + 0.5, mob.getZ());
             xp.setVelocity((mob.getRandom().nextDouble()-0.5)*0.2, 0.2, (mob.getRandom().nextDouble()-0.5)*0.2);
             mob.getWorld().spawnEntity(xp);
        }
        
        if (source.getAttacker() instanceof PlayerEntity player) {
             int level = 1 + mob.getRandom().nextInt(3); 
             int duration = (30 + mob.getRandom().nextInt(51)) * 60 * 20; 
             // Apply Horde Effect
             player.addStatusEffect(new StatusEffectInstance(HardcoreTreeMod.HORDE_ENTRY, duration, level - 1));
        }
    }
    
    private static void throwPotion(MobEntity mob, RegistryEntry<Potion> potion, boolean lingering) {
        ItemStack stack = new ItemStack(lingering ? Items.LINGERING_POTION : Items.SPLASH_POTION);
        stack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(potion));
        
        PotionEntity entity = new PotionEntity(mob.getWorld(), mob);
        entity.setItem(stack);
        entity.setPitch(90.0F); 
        entity.setVelocity(0, -0.5, 0); 
        entity.setPos(mob.getX(), mob.getY() + 0.5, mob.getZ());
        mob.getWorld().spawnEntity(entity);
    }
}
