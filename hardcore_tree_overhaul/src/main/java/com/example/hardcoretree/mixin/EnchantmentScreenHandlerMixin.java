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
import org.spongepowered.asm.mixin.injection.Redirect;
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
    @Shadow @Final private Property seed;

    protected EnchantmentScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Shadow public abstract void onContentChanged(Inventory inventory);

    // Use ModifyArg to wrap the reagent slot without needing to call addSlot (fixing the @Shadow crash)
    @ModifyArg(method = "<init>(ILnet/minecraft/entity/player/PlayerInventory;Lnet/minecraft/screen/ScreenHandlerContext;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/screen/EnchantmentScreenHandler;addSlot(Lnet/minecraft/screen/slot/Slot;)Lnet/minecraft/screen/slot/Slot;", ordinal = 1),
            index = 0)
    private Slot onAddReagentSlot(Slot slot) {
        return new Slot(slot.inventory, slot.getIndex(), slot.x, slot.y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isOf(Items.LAPIS_LAZULI) || stack.isOf(Items.END_CRYSTAL);
            }
        };
    }

    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"))
    private boolean onIsOf(ItemStack stack, net.minecraft.item.Item item) {
        if (item == Items.LAPIS_LAZULI) {
            return stack.isOf(Items.LAPIS_LAZULI) || stack.isOf(Items.END_CRYSTAL);
        }
        return stack.isOf(item);
    }

    private void applyExtraEnchantment(PlayerEntity player, ItemStack stack, ItemStack reagent) {
        this.context.run((world, pos) -> {
            int bookshelves = 0;
            for (BlockPos blockPos : EnchantingTableBlock.POWER_PROVIDER_OFFSETS) {
                if (EnchantingTableBlock.canAccessPowerProvider(world, pos, blockPos)) {
                    bookshelves++;
                }
            }
            int increase = Math.max(1, bookshelves / 3);

            ItemEnchantmentsComponent enchants = stack.get(DataComponentTypes.ENCHANTMENTS);
            if (enchants == null) return;

            ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(enchants);
            for (Map.Entry<RegistryEntry<Enchantment>, Integer> entry : enchants.getEnchantmentEntries()) {
                builder.set(entry.getKey(), entry.getValue() + increase);
            }
            stack.set(DataComponentTypes.ENCHANTMENTS, builder.build());

            int consumedCrystals = Math.min(reagent.getCount(), Math.max(1, increase));
            if (!player.getAbilities().creativeMode) {
                player.addExperienceLevels(-30);
                reagent.decrement(consumedCrystals);
            }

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
        
        if (itemStack.isEmpty() || !itemStack.isEnchantable()) {
             return;
        }

        if (!player.getAbilities().creativeMode) {
            if (reagentStack.getCount() < 1) return;
            if (player.experienceLevel < (id + 1) && (id + 1) > 1) { 
                if (player.experienceLevel < 1) return;
            }
        }

        cir.setReturnValue(true);

        this.context.run((world, pos) -> {
            var random = world.getRandom();
            int power = this.enchantmentPower[id];
            if (power < 1) power = 1;

            var registryManager = world.getRegistryManager();
            @SuppressWarnings("unchecked")
            Stream<RegistryEntry<Enchantment>> enchantmentStream = (Stream<RegistryEntry<Enchantment>>) (Stream<?>) registryManager.get(RegistryKeys.ENCHANTMENT).streamEntries();
            
            List<net.minecraft.enchantment.EnchantmentLevelEntry> baseList = 
                EnchantmentHelper.generateEnchantments(random, itemStack, power, enchantmentStream);

            int availableReagent = reagentStack.getCount();
            int extraReagent = availableReagent - 1; 
            int consumed = 1;
            
            if (extraReagent > 0 && (reagentStack.isOf(Items.LAPIS_LAZULI) || reagentStack.isOf(Items.END_CRYSTAL))) {
                var enchantmentRegistry = registryManager.get(RegistryKeys.ENCHANTMENT);
                List<RegistryEntry<Enchantment>> compatibleEnchantments = new ArrayList<>();
                for (var entry : enchantmentRegistry.iterateEntries(EnchantmentTags.IN_ENCHANTING_TABLE)) {
                    if (entry.value().isAcceptableItem(itemStack)) {
                         boolean alreadyHas = false;
                         for (var base : baseList) {
                             if (base.enchantment.matchesId(entry.getKey().get().getValue()) || !Enchantment.canBeCombined(base.enchantment, entry)) {
                                 alreadyHas = true; 
                                 break;
                             }
                         }
                         if (!alreadyHas) compatibleEnchantments.add(entry);
                    }
                }
                
                int addedCount = 0;
                for (int i = 0; i < extraReagent; i++) {
                    if (addedCount >= compatibleEnchantments.size()) break;
                    consumed++;
                    if (random.nextFloat() < 0.10f) {
                        if (!compatibleEnchantments.isEmpty()) {
                            int index = random.nextInt(compatibleEnchantments.size());
                            RegistryEntry<Enchantment> toAdd = compatibleEnchantments.remove(index);
                            baseList.add(new net.minecraft.enchantment.EnchantmentLevelEntry(toAdd, 1 + random.nextInt(toAdd.value().getMaxLevel())));
                            addedCount++;
                            final RegistryEntry<Enchantment> newlyAdded = toAdd;
                            compatibleEnchantments.removeIf(e -> !Enchantment.canBeCombined(e, newlyAdded));
                        }
                    }
                }
            }
            
            var enchantmentRegistry = registryManager.get(RegistryKeys.ENCHANTMENT);
            enchantmentRegistry.getEntry(Enchantments.VANISHING_CURSE).ifPresent(e -> {
                if (random.nextFloat() < 0.25f && e.value().isAcceptableItem(itemStack)) baseList.add(new net.minecraft.enchantment.EnchantmentLevelEntry(e, 1));
            });
            enchantmentRegistry.getEntry(Enchantments.BINDING_CURSE).ifPresent(e -> {
                if (random.nextFloat() < 0.25f && e.value().isAcceptableItem(itemStack)) baseList.add(new net.minecraft.enchantment.EnchantmentLevelEntry(e, 1));
            });
            
            if (!baseList.isEmpty()) {
                for (var entry : baseList) itemStack.addEnchantment(entry.enchantment, entry.level);
                if (!player.getAbilities().creativeMode) {
                    reagentStack.decrement(consumed);
                    player.applyEnchantmentCosts(itemStack, id + 2);
                } else {
                    player.applyEnchantmentCosts(itemStack, 0);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0F, world.random.nextFloat() * 0.1F + 0.9F);
                this.inventory.markDirty();
                this.onContentChanged(this.inventory);
            }
        });
    }
}
