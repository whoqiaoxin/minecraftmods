package com.example.hardcoretree.mixin;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.component.SpecialItemData;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.screen.EnchantmentScreenHandler;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Mixin(EnchantmentScreenHandler.class)
public abstract class EnchantmentScreenHandlerMixin extends ScreenHandler {

    @Shadow @Final private Inventory inventory;
    @Shadow @Final private ScreenHandlerContext context;
    @Shadow @Final public int[] enchantmentPower;
    @Shadow @Final public int[] enchantmentId;
    @Shadow @Final public int[] enchantmentLevel;
    @Shadow @Final private Property seed;

    protected EnchantmentScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Shadow public abstract void onContentChanged(Inventory inventory);

    // 1. Fix the End Crystal slot insertion issue using ModifyArg on the Slot constructor
    @ModifyArg(method = "<init>(ILnet/minecraft/entity/player/PlayerInventory;Lnet/minecraft/screen/ScreenHandlerContext;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/screen/EnchantmentScreenHandler;addSlot(Lnet/minecraft/screen/slot/Slot;)Lnet/minecraft/screen/slot/Slot;", ordinal = 1),
            index = 0)
    private Slot onAddReagentSlot(Slot slot) {
        return new Slot(slot.inventory, slot.getIndex(), slot.x, slot.y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                // Allow End Crystal in the reagent slot (replaces Lapis check)
                return stack.isOf(Items.LAPIS_LAZULI) || stack.isOf(Items.END_CRYSTAL);
            }
        };
    }

    // 2. Override onContentChanged logic to enable buttons when End Crystal is present
    @Inject(method = "onContentChanged", at = @At("TAIL"))
    private void onContentChangedTail(Inventory inventory, CallbackInfo ci) {
        if (inventory == this.inventory) {
            ItemStack itemStack = inventory.getStack(0);
            ItemStack reagentStack = inventory.getStack(1);

            // If we have an End Crystal and the item has "Extra Enchantment" counts left
            if (!itemStack.isEmpty() && reagentStack.isOf(Items.END_CRYSTAL)) {
                SpecialItemData data = itemStack.get(HardcoreTreeMod.SPECIAL_DATA);
                if (data != null && data.enchantCount() > 0) {
                    // Force buttons to be enabled for Extra Enchantment mode
                    for (int i = 0; i < 3; i++) {
                        this.enchantmentPower[i] = 30; // Level 30 requirement
                        this.enchantmentId[i] = 1; // Dummy ID to enable button
                        this.enchantmentLevel[i] = 10; // Dummy Level
                    }
                }
            }
        }
    }

    private void applyExtraEnchantment(PlayerEntity player, ItemStack stack, ItemStack reagent) {
        this.context.run((world, pos) -> {
            int bookshelves = 0;
            for (BlockPos blockPos : EnchantingTableBlock.POWER_PROVIDER_OFFSETS) {
                if (EnchantingTableBlock.canAccessPowerProvider(world, pos, blockPos)) {
                    bookshelves++;
                }
            }
            // Bookshelf / 3 = levels added (breaking caps)
            int increase = Math.max(1, bookshelves / 3);

            ItemEnchantmentsComponent enchants = stack.get(DataComponentTypes.ENCHANTMENTS);
            if (enchants == null || enchants.isEmpty()) return;

            ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(enchants);
            for (Map.Entry<RegistryEntry<Enchantment>, Integer> entry : enchants.getEnchantmentEntries()) {
                builder.set(entry.getKey(), entry.getValue() + increase);
            }
            stack.set(DataComponentTypes.ENCHANTMENTS, builder.build());

            // Consume End Crystals (at least 1, up to the increase amount)
            int consumedCrystals = Math.min(reagent.getCount(), Math.max(1, increase));
            if (!player.getAbilities().creativeMode) {
                player.addExperienceLevels(-30);
                reagent.decrement(consumedCrystals);
            }

            // Update Special Data (consume 1 count, shift visuals)
            SpecialItemData data = stack.get(HardcoreTreeMod.SPECIAL_DATA);
            if (data != null) {
                float hue = data.hueShift() + (10 + world.getRandom().nextFloat() * 20);
                float opacity = data.opacityShift() + 0.05f;
                float brightness = data.brightnessShift() + 0.05f;
                stack.set(HardcoreTreeMod.SPECIAL_DATA, data.withEnchantCount(data.enchantCount() - 1).withVisuals(hue, opacity, brightness));
            }

            this.seed.set(player.getEnchantmentTableSeed());
            this.onContentChanged(this.inventory);
            world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0F, world.random.nextFloat() * 0.1F + 0.9F);
        });
    }

    // 3. Handle the button click for Extra Enchantment
    @Inject(method = "onButtonClick", at = @At("HEAD"), cancellable = true)
    private void onButtonClick(PlayerEntity player, int id, CallbackInfoReturnable<Boolean> cir) {
        ItemStack itemStack = this.inventory.getStack(0);
        ItemStack reagentStack = this.inventory.getStack(1);

        SpecialItemData data = itemStack.get(HardcoreTreeMod.SPECIAL_DATA);
        if (data != null && data.enchantCount() > 0 && reagentStack.isOf(Items.END_CRYSTAL)) {
            if (player.experienceLevel >= 30 || player.getAbilities().creativeMode) {
                applyExtraEnchantment(player, itemStack, reagentStack);
                cir.setReturnValue(true);
                return;
            }
        }
        
        // If it's a normal click but with End Crystal, we might need to block it 
        // if no extra enchantments are available.
        if (reagentStack.isOf(Items.END_CRYSTAL)) {
            if (data == null || data.enchantCount() <= 0) {
                cir.setReturnValue(false);
            }
        }
    }
}
