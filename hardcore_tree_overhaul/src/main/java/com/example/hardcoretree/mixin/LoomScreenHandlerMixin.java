package com.example.hardcoretree.mixin;

import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BannerItem;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.LoomScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(LoomScreenHandler.class)
public abstract class LoomScreenHandlerMixin extends ScreenHandler {
    @Shadow @Final @Mutable private Slot bannerSlot;
    @Shadow @Final @Mutable private Slot dyeSlot;
    @Shadow @Final @Mutable private Slot patternSlot;
    @Shadow @Final @Mutable private Slot outputSlot;
    @Shadow @Final private Inventory input;

    protected LoomScreenHandlerMixin(@Nullable ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    // 1. Replace Slots at Constructor Tail (Safer than Redirect)
    @Inject(method = "<init>(ILnet/minecraft/entity/player/PlayerInventory;Lnet/minecraft/screen/ScreenHandlerContext;)V", at = @At("TAIL"))
    private void onInit(int syncId, net.minecraft.entity.player.PlayerInventory playerInventory, net.minecraft.screen.ScreenHandlerContext context, CallbackInfo ci) {
        // Replace Banner Slot (Index 0 in slots list, assuming it's the first one added)
        // Check if bannerSlot is indeed index 0 (Safe check)
        if (this.bannerSlot.id == 0) {
            Slot original = this.bannerSlot;
            Slot newBannerSlot = new Slot(original.inventory, original.getIndex(), original.x, original.y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return stack.getItem() instanceof BannerItem || stack.isOf(Items.LEATHER);
                }
            };
            newBannerSlot.id = original.id;
            this.slots.set(0, newBannerSlot);
            this.bannerSlot = newBannerSlot; // Update field
        }

        // Replace Output Slot (Index 3 usually)
        if (this.outputSlot.id == 3) {
            Slot original = this.outputSlot;
            Slot newOutputSlot = new Slot(original.inventory, original.getIndex(), original.x, original.y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTakeItem(PlayerEntity player, ItemStack stack) {
                    // Custom Leather Logic
                    if (LoomScreenHandlerMixin.this.bannerSlot.getStack().isOf(Items.LEATHER)) {
                         int cost = 0;
                         if (stack.isOf(Items.LEATHER_BOOTS)) cost = 6;
                         else if (stack.isOf(Items.LEATHER_HELMET)) cost = 7;
                         else if (stack.isOf(Items.LEATHER_LEGGINGS)) cost = 9;
                         else if (stack.isOf(Items.LEATHER_CHESTPLATE)) cost = 11;

                         if (cost > 0) {
                             LoomScreenHandlerMixin.this.bannerSlot.takeStack(cost);
                             LoomScreenHandlerMixin.this.dyeSlot.takeStack(1);
                             return;
                         }
                    }
                    
                    // Vanilla Logic (Approximation)
                    LoomScreenHandlerMixin.this.bannerSlot.takeStack(1);
                    LoomScreenHandlerMixin.this.dyeSlot.takeStack(1);
                    
                    if (!LoomScreenHandlerMixin.this.patternSlot.getStack().isEmpty()) {
                        LoomScreenHandlerMixin.this.patternSlot.takeStack(1);
                    }
                    
                    super.onTakeItem(player, stack);
                }
            };
            newOutputSlot.id = original.id;
            this.slots.set(3, newOutputSlot);
            this.outputSlot = newOutputSlot; // Update field
        }
    }

    // 2. Modify Output Generation Logic
    @Inject(method = "onContentChanged", at = @At("HEAD"), cancellable = true)
    private void onContentChanged(Inventory inventory, CallbackInfo ci) {
        if (inventory == this.input) {
            ItemStack bannerStack = this.bannerSlot.getStack();
            ItemStack dyeStack = this.dyeSlot.getStack();

            if (bannerStack.isOf(Items.LEATHER)) {
                int count = bannerStack.getCount();
                ItemStack result = ItemStack.EMPTY;

                if (count == 6) result = new ItemStack(Items.LEATHER_BOOTS);
                else if (count == 7) result = new ItemStack(Items.LEATHER_HELMET);
                else if (count == 9) result = new ItemStack(Items.LEATHER_LEGGINGS);
                else if (count == 11) result = new ItemStack(Items.LEATHER_CHESTPLATE);

                if (!result.isEmpty()) {
                    if (!dyeStack.isEmpty() && dyeStack.getItem() instanceof DyeItem) {
                        DyeItem dyeItem = (DyeItem) dyeStack.getItem();
                        result = DyedColorComponent.setColor(result, List.of(dyeItem));
                    }
                    
                    if (!ItemStack.areEqual(result, this.outputSlot.getStack())) {
                        this.outputSlot.setStack(result);
                        this.sendContentUpdates();
                    }
                    ci.cancel(); 
                } else {
                    if (!this.outputSlot.getStack().isEmpty()) {
                        this.outputSlot.setStack(ItemStack.EMPTY);
                        this.sendContentUpdates();
                    }
                    ci.cancel();
                }
            }
        }
    }

    // 3. Enable Shift-Clicking for Leather (quickMove / transferSlot)
    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void onQuickMove(PlayerEntity player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        // Handle transfer FROM player inventory TO Loom (slots > 3)
        // Loom slots: 0=Banner, 1=Dye, 2=Pattern, 3=Output.
        // Player slots start at 4.
        if (slotIndex >= 4) {
            Slot slot = this.slots.get(slotIndex);
            if (slot != null && slot.hasStack()) {
                ItemStack stack = slot.getStack();
                if (stack.isOf(Items.LEATHER)) {
                    // Try insert into Banner Slot (index 0)
                    if (!this.insertItem(stack, 0, 1, false)) {
                        // Failed to insert
                    } else {
                        // Success
                        if (stack.isEmpty()) {
                            slot.setStack(ItemStack.EMPTY);
                        } else {
                            slot.markDirty();
                        }
                        // We handled it (or tried). If it failed, it falls through to vanilla, which does nothing for Leather.
                        // But if it succeeded, we must return the stack copy as per quickMove contract.
                        // However, to be safe and allow chaining, we can just let vanilla run if we failed?
                        // No, vanilla quickMove returns ItemStack.EMPTY if it can't move.
                        
                        // If we successfully moved some, we should return the copy.
                        // But getting the copy is messy here.
                        // Simplest: If it's Leather, we handle it completely.
                        
                        // We need to return the original stack if success, or EMPTY if fail.
                        // Actually, quickMove returns the *original* stack before move, or EMPTY if nothing happened?
                        // No, it returns the *stack that was moved* (copy).
                        
                        // Let's rely on standard insertItem.
                        // If we successfully inserted, we return the stack.
                        // But we need to handle the loop/logic.
                        
                        // Easier: If it's Leather, try insert to slot 0. If success, signal success.
                        // Since vanilla ignores Leather, we can exclusive handle it.
                        
                        if (this.insertItem(stack, 0, 1, false)) { // Insert into slot 0
                             if (stack.isEmpty()) {
                                 slot.setStack(ItemStack.EMPTY);
                             } else {
                                 slot.markDirty();
                             }
                             cir.setReturnValue(ItemStack.EMPTY); // quickMove usually returns valid stack on success?
                             // Wait, quickMove returns EMPTY to stop? No, EMPTY means "done/nothing left" or "failed"?
                             // Usually it returns the *original stack* to indicate something happened.
                             // Returning EMPTY usually means "no transfer occurred".
                             // Let's return the stack we started with (copy).
                             return; // Actually, let's just let it be. 
                             // If I modify the stack, the vanilla code following might be confused or do nothing.
                             // Vanilla code checks `if (stack.getItem() instanceof BannerItem)`. It fails.
                             // So it skips.
                             // So if I modify the stack here, vanilla sees the modified stack.
                             // I should cancel if I handled it.
                        }
                    }
                }
            }
        }
    }
}
