package com.example.hardcoretree.mixin;

import com.example.hardcoretree.entity.ai.HordeTargetGoal;
import com.example.hardcoretree.entity.ai.siege.SiegeBreakBlockGoal;
import com.example.hardcoretree.entity.ai.siege.SiegeBuildGoal;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
public abstract class SiegeMobMixin extends LivingEntity {

    @Shadow protected GoalSelector goalSelector;
    @Shadow protected GoalSelector targetSelector;

    protected SiegeMobMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initialize", at = @At("TAIL"))
    private void onInitialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, EntityData entityData, CallbackInfoReturnable<EntityData> cir) {
        if ((Object)this instanceof ZombieEntity || (Object)this instanceof AbstractSkeletonEntity) {
             boolean hasSiegeTag = this.getCommandTags().contains("siege_variant");
             boolean hasEliteTag = this.getCommandTags().contains("elite_variant");
             boolean hasHordeTag = this.getCommandTags().contains("horde_zombie");

             if (hasHordeTag) {
                 this.targetSelector.add(0, new HordeTargetGoal((MobEntity)(Object)this));
             }

             boolean isSiege = hasSiegeTag || hasEliteTag;

             if (!isSiege && this.getRandom().nextFloat() < 0.01f) {
                 isSiege = true;
                 this.addCommandTag("siege_variant");
             }

             if (isSiege) {
                 // Ensure tag is present (if implied by elite)
                 if (!hasSiegeTag) this.addCommandTag("siege_variant");
                 
                 // Siege Stats
                 var healthAttr = this.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                 if (healthAttr != null) {
                     healthAttr.setBaseValue(50.0);
                     this.setHealth(50.0f);
                 }
                 var followAttr = this.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
                 if (followAttr != null) {
                     followAttr.setBaseValue(120.0);
                 }
                 
                 this.goalSelector.add(0, new SiegeBuildGoal((MobEntity)(Object)this));
                 this.goalSelector.add(1, new SiegeBreakBlockGoal((MobEntity)(Object)this));
                 
                 this.targetSelector.add(0, new ActiveTargetGoal<>((MobEntity)(Object)this, PlayerEntity.class, false));
                 
                 boolean isElite = hasEliteTag;
                 if (!isElite && this.getRandom().nextFloat() < 0.01f) {
                     isElite = true;
                     this.addCommandTag("elite_variant");
                 }
                 
                 if (isElite) {
                     // Elite Stats
                     if (healthAttr != null) {
                         healthAttr.setBaseValue(120.0);
                         this.setHealth(120.0f);
                     }
                     
                     // Elite Equipment
                     this.equipStack(EquipmentSlot.HEAD, createEliteArmor(world, Items.DIAMOND_HELMET));
                     this.equipStack(EquipmentSlot.CHEST, createEliteArmor(world, Items.DIAMOND_CHESTPLATE));
                     this.equipStack(EquipmentSlot.LEGS, createEliteArmor(world, Items.DIAMOND_LEGGINGS));
                     this.equipStack(EquipmentSlot.FEET, createEliteArmor(world, Items.DIAMOND_BOOTS));
                     this.equipStack(EquipmentSlot.MAINHAND, createEliteWeapon(world, Items.DIAMOND_SWORD));
                     
                 } else {
                     // Standard Siege Equipment (50% chance)
                     if (this.getRandom().nextFloat() < 0.5f) {
                         this.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                         this.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                     }
                 }
             }
        }
    }

    private ItemStack createEliteArmor(ServerWorldAccess world, Item item) {
        ItemStack stack = new ItemStack(item);
        var registry = world.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        stack.addEnchantment(registry.getOrThrow(Enchantments.PROTECTION), 4);
        stack.addEnchantment(registry.getOrThrow(Enchantments.VANISHING_CURSE), 1);
        stack.addEnchantment(registry.getOrThrow(Enchantments.THORNS), 2);
        stack.addEnchantment(registry.getOrThrow(Enchantments.UNBREAKING), 3);
        return stack;
    }

    private ItemStack createEliteWeapon(ServerWorldAccess world, Item item) {
        ItemStack stack = new ItemStack(item);
        var registry = world.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        stack.addEnchantment(registry.getOrThrow(Enchantments.SHARPNESS), 5);
        stack.addEnchantment(registry.getOrThrow(Enchantments.VANISHING_CURSE), 1);
        stack.addEnchantment(registry.getOrThrow(Enchantments.KNOCKBACK), 2);
        return stack;
    }
}
