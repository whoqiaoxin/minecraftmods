package com.example.hardcoretree.mixin;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.component.SpecialItemData;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BiConsumer;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    // 1. Initialize data when a new stack is created
    @Inject(method = "<init>(Lnet/minecraft/item/ItemConvertible;I)V", at = @At("TAIL"))
    private void onInit(net.minecraft.item.ItemConvertible item, int count, CallbackInfo ci) {
        ItemStack stack = (ItemStack) (Object) this;
        if (!stack.isEmpty() && stack.getItem().isEnchantable(stack)) {
            if (!stack.contains(HardcoreTreeMod.SPECIAL_DATA)) {
                initializeSpecialData(stack);
            }
        }
    }

    private void initializeSpecialData(ItemStack stack) {
        Random random = Random.create();
        
        // Abnormality
        int abnormality = 0;
        float roll = random.nextFloat() * 100.0f;
        if (roll < 0.1f) abnormality = 5;
        else if (roll < 0.4f) abnormality = 4;
        else if (roll < 1.0f) abnormality = 3;
        else if (roll < 2.0f) abnormality = 2;
        else if (roll < 5.0f) abnormality = 1;

        // Volatility
        int volatility = random.nextFloat() < 0.003f ? 30 : random.nextInt(30);

        float vMult = volatility * 0.02f;
        float damageMod = 1.0f + (random.nextBoolean() ? vMult : -vMult);
        float durabilityMod = 1.0f + (random.nextBoolean() ? vMult : -vMult);
        float armorMod = 1.0f + (random.nextBoolean() ? vMult : -vMult);
        float enchantabilityMod = 1.0f + (random.nextBoolean() ? vMult : -vMult);
        float miningSpeedMod = 1.0f + (random.nextBoolean() ? vMult : -vMult);
        float attackSpeedMod = 1.0f + (random.nextBoolean() ? vMult : -vMult);
        float hueMod = (random.nextBoolean() ? 1.0f : -1.0f) * (volatility * 0.01f);

        stack.set(HardcoreTreeMod.SPECIAL_DATA, new SpecialItemData(
            abnormality, volatility, abnormality, 0.0f, 0.0f, 0.0f,
            damageMod, durabilityMod, armorMod, enchantabilityMod, miningSpeedMod, attackSpeedMod, hueMod
        ));
    }

    // 2. Modify Durability
    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true)
    private void onGetMaxDamage(CallbackInfoReturnable<Integer> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
        if (data != null && data.durabilityMod() != 1.0f) {
            cir.setReturnValue((int) (cir.getReturnValue() * data.durabilityMod()));
        }
    }

    // 3. Modify Mining Speed
    @Inject(method = "getMiningSpeedMultiplier", at = @At("RETURN"), cancellable = true)
    private void onGetMiningSpeedMultiplier(BlockState state, CallbackInfoReturnable<Float> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
        if (data != null && data.miningSpeedMod() != 1.0f) {
            cir.setReturnValue(cir.getReturnValue() * data.miningSpeedMod());
        }
    }

    // 4. Modify Attributes (Attack, Armor, Speed)
    @Inject(method = "applyAttributeModifiers", at = @At("HEAD"))
    private void onApplyAttributeModifiers(EquipmentSlot slot, BiConsumer<RegistryEntry<EntityAttribute>, EntityAttributeModifier> attributeModifierConsumer, CallbackInfo ci) {
        SpecialItemData data = ((ItemStack) (Object) this).get(HardcoreTreeMod.SPECIAL_DATA);
        if (data == null) return;

        // Apply Volatility
        if (slot == EquipmentSlot.MAINHAND) {
            if (data.damageMod() != 1.0f) {
                attributeModifierConsumer.accept(EntityAttributes.GENERIC_ATTACK_DAMAGE, 
                    new EntityAttributeModifier(Identifier.of(HardcoreTreeMod.MOD_ID, "volatility_damage"), (double)data.damageMod() - 1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            if (data.attackSpeedMod() != 1.0f) {
                attributeModifierConsumer.accept(EntityAttributes.GENERIC_ATTACK_SPEED, 
                    new EntityAttributeModifier(Identifier.of(HardcoreTreeMod.MOD_ID, "volatility_speed"), (double)data.attackSpeedMod() - 1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        
        if (data.armorMod() != 1.0f) {
            attributeModifierConsumer.accept(EntityAttributes.GENERIC_ARMOR, 
                new EntityAttributeModifier(Identifier.of(HardcoreTreeMod.MOD_ID, "volatility_armor"), (double)data.armorMod() - 1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
