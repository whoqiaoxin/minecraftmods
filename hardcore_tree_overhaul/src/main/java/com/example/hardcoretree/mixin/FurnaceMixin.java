package com.example.hardcoretree.mixin;

import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.collection.DefaultedList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public class FurnaceMixin {

    // Helper: Bulk (Ingot -> Block)
    private static boolean isBulkRecipe(ItemStack input, ItemStack output) {
        if (input.isEmpty()) return false;
        if (input.isOf(Items.IRON_INGOT) && output.isOf(Items.IRON_BLOCK)) return true;
        if (input.isOf(Items.GOLD_INGOT) && output.isOf(Items.GOLD_BLOCK)) return true;
        if (input.isOf(Items.COPPER_INGOT) && output.isOf(Items.COPPER_BLOCK)) return true;
        return false;
    }
    
    private static boolean isBulkRecipeOutput(ItemStack output) {
        return output.isOf(Items.IRON_BLOCK) || output.isOf(Items.GOLD_BLOCK) || output.isOf(Items.COPPER_BLOCK);
    }

    // Helper: Reverse Bulk (Block -> 9 Ingots) by Recipe ID
    // We can't trust ItemStack count if it loaded as 1.
    // So we check the Recipe ID.
    private static boolean isReverseBulkRecipe(RecipeEntry<?> recipe) {
        String path = recipe.id().getPath();
        return path.contains("ingots_from_block");
    }

    // Logic 1: Can Accept Output
    @Inject(method = "canAcceptRecipeOutput", at = @At("HEAD"), cancellable = true)
    private static void onCanAcceptRecipeOutput(DynamicRegistryManager registryManager, RecipeEntry<?> recipe, DefaultedList<ItemStack> slots, int count, CallbackInfoReturnable<Boolean> cir) {
        if (slots.isEmpty() || recipe == null) return;
        ItemStack input = slots.get(0);
        ItemStack result = recipe.value().getResult(registryManager);

        // Bulk: 9 Ingots -> 1 Block
        if (isBulkRecipe(input, result)) {
            if (input.getCount() < 9) {
                cir.setReturnValue(false); 
            }
        }
        
        // Reverse Bulk: 1 Block -> 9 Ingots
        // We need to ensure the output slot has space for 9 items, not just 1.
        if (isReverseBulkRecipe(recipe)) {
            ItemStack outputSlot = slots.get(2);
            if (outputSlot.isEmpty()) {
                cir.setReturnValue(true);
            } else if (!outputSlot.isOf(result.getItem())) {
                cir.setReturnValue(false);
            } else if (outputSlot.getCount() + 9 <= 64 && outputSlot.getCount() + 9 <= outputSlot.getMaxCount()) {
                cir.setReturnValue(true);
            } else {
                cir.setReturnValue(false);
            }
        }
    }

    // Logic 2: Craft Recipe (HEAD - Stone Logic & Magma Cream Failure)
    @Inject(method = "craftRecipe", at = @At("HEAD"), cancellable = true)
    private static void onCraftRecipe(DynamicRegistryManager registryManager, RecipeEntry<?> recipe, DefaultedList<ItemStack> slots, int count, CallbackInfoReturnable<Boolean> cir) {
        if (slots.isEmpty()) return;
        ItemStack input = slots.get(0);
        ItemStack result = recipe.value().getResult(registryManager);
        
        if (result.isOf(Items.SMOOTH_STONE) || 
            result.isOf(Items.POLISHED_GRANITE) || 
            result.isOf(Items.POLISHED_DIORITE) || 
            result.isOf(Items.POLISHED_ANDESITE) ||
            result.isOf(Items.POLISHED_DEEPSLATE) ||
            result.isOf(Items.POLISHED_BLACKSTONE)) {
            
            if (result.isOf(Items.SMOOTH_STONE)) {
                cir.setReturnValue(false);
                return;
            }
        }

        // Stone Failure Logic (80%)
        if (input.isIn(ItemTags.STONE_TOOL_MATERIALS) || input.isOf(Items.COBBLESTONE) || input.isOf(Items.COBBLED_DEEPSLATE)) {
             if (Math.random() < 0.8) {
                 input.decrement(1);
                 cir.setReturnValue(true);
                 return;
             }
        }

        // Magma Cream Failure Logic (98.5%)
        // Magma Block -> Magma Cream
        if (input.isOf(Items.MAGMA_BLOCK) && result.isOf(Items.MAGMA_CREAM)) {
            if (Math.random() < 0.985) { // 98.5% chance to fail
                input.decrement(1); // Consume input
                cir.setReturnValue(true); // Return true to indicate "processed" (but effectively produced nothing because we didn't call super logic/return logic)
                // Note: returning true here effectively cancels the vanilla craft logic which would have produced the item.
                // Since we decremented the input manually, the item is consumed. The output slot is untouched.
                return;
            }
        }
    }
    
    // Logic 3: Craft Recipe (TAIL - Bulk & Reverse Bulk)
    @Inject(method = "craftRecipe", at = @At("TAIL"))
    private static void onCraftRecipeTail(DynamicRegistryManager registryManager, RecipeEntry<?> recipe, DefaultedList<ItemStack> slots, int count, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        if (slots.isEmpty()) return;
        
        ItemStack result = recipe.value().getResult(registryManager);
        
        // 3a. Bulk Consumption (9 Ingots -> 1 Block)
        if (isBulkRecipeOutput(result)) {
             ItemStack input = slots.get(0);
             if (!input.isEmpty()) {
                 if (input.getCount() >= 8) {
                     input.decrement(8);
                 } else {
                     input.setCount(0); 
                 }
             }
        }

        // 3b. Reverse Bulk (1 Block -> 8 or 9 Ingots)
        // If the recipe loaded as count=1 (due to vanilla limitations), vanilla added 1.
        // We need to add the rest (to reach 9) and then apply random reduction.
        if (isReverseBulkRecipe(recipe)) {
            ItemStack outputSlot = slots.get(2);
            // Expected Total: 9
            // Randomly reduced to: 8 (50% chance)
            int targetTotal = 9;
            if (Math.random() < 0.5) {
                targetTotal = 8;
            }
            
            // Vanilla added 1.
            // We need to add (targetTotal - 1).
            int toAdd = targetTotal - 1;
            
            if (toAdd > 0) {
                // Ensure we don't overflow (though canAcceptRecipeOutput should have checked)
                // But we modify the stack directly.
                outputSlot.increment(toAdd);
            }
        }
    }
}
