package com.example.hardcoretree.mixin;

import com.example.hardcoretree.recipe.BatchSmithingRecipe;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingScreenHandler.class)
public abstract class SmithingScreenHandlerMixin extends ScreenHandler {
    @Shadow @Nullable private RecipeEntry<?> currentRecipe;

    protected SmithingScreenHandlerMixin(@Nullable ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Shadow protected abstract void decrementStack(int slot);

    @Inject(method = "<init>(ILnet/minecraft/entity/player/PlayerInventory;Lnet/minecraft/screen/ScreenHandlerContext;)V", at = @At("TAIL"))
    private void onInit(int syncId, PlayerInventory playerInventory, ScreenHandlerContext context, CallbackInfo ci) {
        // Replace Smithing Slots (0, 1, 2) with permissive slots to allow non-standard items
        
        for (int i = 0; i < 3; i++) {
            if (this.slots.size() > i) {
                Slot original = this.slots.get(i);
                // Ensure we are only replacing the input slots (not player inventory which comes later)
                // Smithing slots are usually indexes 0, 1, 2 in the global list.
                if (original.inventory != playerInventory) {
                    Slot newSlot = new Slot(original.inventory, original.getIndex(), original.x, original.y) {
                        @Override
                        public boolean canInsert(ItemStack stack) {
                            return true; // Allow ANY item to be placed
                        }
                    };
                    newSlot.id = original.id;
                    this.slots.set(i, newSlot);
                }
            }
        }
    }

    @Inject(method = "onTakeOutput", at = @At("HEAD"))
    private void onTakeOutput(PlayerEntity player, ItemStack stack, CallbackInfo ci) {
        if (this.currentRecipe != null && this.currentRecipe.value() instanceof BatchSmithingRecipe) {
            BatchSmithingRecipe recipe = (BatchSmithingRecipe) this.currentRecipe.value();
            int baseCount = recipe.getBaseCount();
            int additionCount = recipe.getAdditionCount();

            // Vanilla decrements 1 from slot 1 (Base) and slot 2 (Addition) and slot 0 (Template).
            // We need to decrement additional items.
            
            // Slot 1: Base
            if (baseCount > 1) {
                for (int i = 0; i < baseCount - 1; i++) {
                    this.decrementStack(1);
                }
            }
            
            // Slot 2: Addition
            if (additionCount > 1) {
                for (int i = 0; i < additionCount - 1; i++) {
                    this.decrementStack(2);
                }
            }
        }
    }
}
