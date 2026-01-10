package com.example.hardcoretree.mixin;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.component.SpecialItemData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {

    @Redirect(method = "generateEnchantments", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/Item;getEnchantability()I"))
    private static int onGetEnchantability(Item item, net.minecraft.util.math.random.Random random, ItemStack stack, int level) {
        int base = item.getEnchantability();
        SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
        if (data != null && data.enchantabilityMod() != 1.0f) {
            return (int) (base * data.enchantabilityMod());
        }
        return base;
    }
}
