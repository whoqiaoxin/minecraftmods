package com.example.hardcoretree.mixin;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.component.SpecialItemData;
import net.minecraft.block.BlockState;
import net.minecraft.component.ComponentChanges;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Unique
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    // 1. Initialize data when a new stack is created
    @Inject(method = "<init>(Lnet/minecraft/item/ItemConvertible;I)V", at = @At("TAIL"))
    private void onInit1(net.minecraft.item.ItemConvertible item, int count, CallbackInfo ci) {
        checkAndInit();
    }

    @Inject(method = "<init>(Lnet/minecraft/registry/entry/RegistryEntry;I)V", at = @At("TAIL"))
    private void onInit2(RegistryEntry<Item> entry, int count, CallbackInfo ci) {
        checkAndInit();
    }

    @Inject(method = "<init>(Lnet/minecraft/registry/entry/RegistryEntry;ILnet/minecraft/component/ComponentChanges;)V", at = @At("TAIL"))
    private void onInit3(RegistryEntry<Item> entry, int count, ComponentChanges changes, CallbackInfo ci) {
        checkAndInit();
    }

    @Unique
    private void checkAndInit() {
        ItemStack stack = (ItemStack) (Object) this;
        if (!stack.isEmpty() && isEnchantableItem(stack)) {
            SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
            // If missing OR if it's a clone from a template (instanceId is 0,0)
            if (data == null || (data.instanceId().getMostSignificantBits() == 0 && data.instanceId().getLeastSignificantBits() == 0)) {
                initializeSpecialData(stack);
            }
        }
    }

    @Unique
    private boolean isEnchantableItem(ItemStack stack) {
        Item item = stack.getItem();
        return item.isEnchantable(stack) || stack.getMaxCount() == 1 || item.getEnchantability() > 0;
    }

    @Unique
    private void initializeSpecialData(ItemStack stack) {
        // Use high-entropy random
        long seed = SECURE_RANDOM.nextLong() ^ System.nanoTime() ^ System.identityHashCode(stack);
        java.util.Random random = new java.util.Random(seed);

        // Abnormality
        int abnormality = 0;
        float roll = random.nextFloat() * 100.0f;
        if (roll < 0.1f) abnormality = 5;
        else if (roll < 0.4f) abnormality = 4;
        else if (roll < 1.0f) abnormality = 3;
        else if (roll < 2.0f) abnormality = 2;
        else if (roll < 5.0f) abnormality = 1;

        // Volatility
        int volatility = random.nextFloat() < 0.003f ? 30 : random.nextInt(31);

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
            damageMod, durabilityMod, armorMod, enchantabilityMod, miningSpeedMod, attackSpeedMod, hueMod,
            UUID.randomUUID()
        ));
    }

    // 2. Modify Durability
    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true)
    private void onGetMaxDamage(CallbackInfoReturnable<Integer> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
        if (data != null && data.durabilityMod() != 1.0f) {
            int original = cir.getReturnValue();
            if (original > 0) {
                cir.setReturnValue(Math.max(1, (int) (original * data.durabilityMod())));
            }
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
        
        if (slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
            if (data.armorMod() != 1.0f) {
                attributeModifierConsumer.accept(EntityAttributes.GENERIC_ARMOR, 
                    new EntityAttributeModifier(Identifier.of(HardcoreTreeMod.MOD_ID, "volatility_armor"), (double)data.armorMod() - 1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    // 5. Tooltip for Special Values
    @Inject(method = "getTooltip", at = @At("RETURN"))
    private void onGetTooltip(Item.TooltipContext context, PlayerEntity player, TooltipType type, CallbackInfoReturnable<List<Text>> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
        if (data != null) {
            List<Text> tooltip = cir.getReturnValue();
            tooltip.add(Text.empty());
            tooltip.add(Text.literal("--- 物品特殊属性 ---").formatted(Formatting.GOLD));
            tooltip.add(Text.literal("异常率 (Abnormality): ").formatted(Formatting.GRAY).append(Text.literal(String.valueOf(data.abnormality())).formatted(Formatting.YELLOW)));
            tooltip.add(Text.literal("波动值 (Volatility): ").formatted(Formatting.GRAY).append(Text.literal(String.valueOf(data.volatility())).formatted(Formatting.YELLOW)));
            tooltip.add(Text.literal("可额外附魔次数: ").formatted(Formatting.GRAY).append(Text.literal(String.valueOf(data.enchantCount())).formatted(Formatting.YELLOW)));
            
            if (data.volatility() > 0) {
                tooltip.add(Text.literal("波动修正:").formatted(Formatting.DARK_PURPLE));
                addModTooltip(tooltip, "攻击力", data.damageMod());
                addModTooltip(tooltip, "攻击速度", data.attackSpeedMod());
                addModTooltip(tooltip, "护甲值", data.armorMod());
                addModTooltip(tooltip, "耐久度", data.durabilityMod());
                addModTooltip(tooltip, "挖掘速度", data.miningSpeedMod());
                addModTooltip(tooltip, "附魔亲和", data.enchantabilityMod());
            }
            
            // Add instance ID debug
            tooltip.add(Text.literal("内部ID: ").formatted(Formatting.DARK_GRAY).append(Text.literal(data.instanceId().toString().substring(0, 8)).formatted(Formatting.DARK_GRAY)));
        }
    }

    @Unique
    private void addModTooltip(List<Text> tooltip, String name, float mod) {
        if (mod == 1.0f) return;
        float percent = (mod - 1.0f) * 100.0f;
        String sign = percent > 0 ? "+" : "";
        Formatting color = percent > 0 ? Formatting.GREEN : Formatting.RED;
        tooltip.add(Text.literal("  " + name + ": ").formatted(Formatting.GRAY)
            .append(Text.literal(sign + String.format("%.1f%%", percent)).formatted(color)));
    }
}
