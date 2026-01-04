package com.example.hardcoretree.mixin;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.screen.EnchantmentScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Mixin(EnchantmentScreenHandler.class)
public abstract class EnchantmentScreenHandlerMixin extends ScreenHandler {

    @Shadow @Final private Inventory inventory;
    @Shadow @Final private ScreenHandlerContext context;
    @Shadow @Final public int[] enchantmentPower;

    protected EnchantmentScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    // Fix visibility: onContentChanged is public in ScreenHandler
    @Shadow public abstract void onContentChanged(Inventory inventory);

    @Inject(method = "onButtonClick", at = @At("HEAD"), cancellable = true)
    private void onButtonClick(PlayerEntity player, int id, CallbackInfoReturnable<Boolean> cir) {
        ItemStack itemStack = this.inventory.getStack(0);
        ItemStack lapisStack = this.inventory.getStack(1);
        
        int baseCost = id + 1;

        if (itemStack.isEmpty() || !itemStack.isEnchantable()) {
             return;
        }

        if (!player.getAbilities().creativeMode) {
            if (lapisStack.getCount() < 1) return;
            if (player.experienceLevel < baseCost && baseCost > 1) { 
                if (player.experienceLevel < 1) return;
            }
        }

        cir.setReturnValue(true);

        this.context.run((world, pos) -> {
            ItemStack enchantingItem = itemStack;
            var random = world.getRandom();
            
            int power = this.enchantmentPower[id];
            if (power < 1) power = 1;

            var registryManager = world.getRegistryManager();
            
            // Fix Stream Cast
            @SuppressWarnings("unchecked")
            Stream<RegistryEntry<Enchantment>> enchantmentStream = (Stream<RegistryEntry<Enchantment>>) (Stream<?>) registryManager.get(RegistryKeys.ENCHANTMENT).streamEntries();
            
            List<net.minecraft.enchantment.EnchantmentLevelEntry> baseList = 
                EnchantmentHelper.generateEnchantments(random, enchantingItem, power, enchantmentStream);

            int availableLapis = lapisStack.getCount();
            int extraLapis = availableLapis - 1; 
            int consumedLapis = 1;
            
            // Allow Creative to test mechanics (will skip consumption later)
            if (extraLapis > 0) {
                var enchantmentRegistry = registryManager.get(RegistryKeys.ENCHANTMENT);
                List<RegistryEntry<Enchantment>> compatibleEnchantments = new ArrayList<>();
                
                for (var entry : enchantmentRegistry.iterateEntries(EnchantmentTags.IN_ENCHANTING_TABLE)) {
                    if (entry.value().isAcceptableItem(enchantingItem)) {
                         boolean alreadyHas = false;
                         for (var base : baseList) {
                             if (base.enchantment.matchesId(entry.getKey().get().getValue())) {
                                 alreadyHas = true; 
                                 break;
                             }
                             // Fix canBeCombined usage: Static method taking two entries
                             if (!Enchantment.canBeCombined(base.enchantment, entry)) {
                                 alreadyHas = true; 
                                 break;
                             }
                         }
                         if (!alreadyHas) {
                             compatibleEnchantments.add(entry);
                         }
                    }
                }
                
                int maxExtras = compatibleEnchantments.size();
                int addedCount = 0;
                
                for (int i = 0; i < extraLapis; i++) {
                    if (addedCount >= maxExtras) break;
                    
                    consumedLapis++;
                    if (random.nextFloat() < 0.10f) {
                        if (!compatibleEnchantments.isEmpty()) {
                            int index = random.nextInt(compatibleEnchantments.size());
                            RegistryEntry<Enchantment> toAdd = compatibleEnchantments.remove(index);
                            
                            int maxLevel = toAdd.value().getMaxLevel();
                            int level = 1 + random.nextInt(maxLevel);
                            
                            baseList.add(new net.minecraft.enchantment.EnchantmentLevelEntry(toAdd, level));
                            addedCount++;
                            
                            final RegistryEntry<Enchantment> newlyAdded = toAdd;
                            // Fix canBeCombined usage in lambda
                            compatibleEnchantments.removeIf(e -> !Enchantment.canBeCombined(e, newlyAdded));
                        }
                    }
                }
            }
            
            var enchantmentRegistry = registryManager.get(RegistryKeys.ENCHANTMENT);
            var vanishing = enchantmentRegistry.getEntry(Enchantments.VANISHING_CURSE);
            var binding = enchantmentRegistry.getEntry(Enchantments.BINDING_CURSE);
            
            if (vanishing.isPresent() && vanishing.get().value().isAcceptableItem(enchantingItem)) {
                if (random.nextFloat() < 0.25f) {
                     boolean has = baseList.stream().anyMatch(e -> e.enchantment == vanishing.get());
                     if (!has) baseList.add(new net.minecraft.enchantment.EnchantmentLevelEntry(vanishing.get(), 1));
                }
            }
            if (binding.isPresent() && binding.get().value().isAcceptableItem(enchantingItem)) {
                if (random.nextFloat() < 0.25f) {
                     boolean has = baseList.stream().anyMatch(e -> e.enchantment == binding.get());
                     if (!has) baseList.add(new net.minecraft.enchantment.EnchantmentLevelEntry(binding.get(), 1));
                }
            }
            
            if (!baseList.isEmpty()) {
                for (var entry : baseList) {
                    enchantingItem.addEnchantment(entry.enchantment, entry.level);
                }
                
                if (!player.getAbilities().creativeMode) {
                    lapisStack.decrement(consumedLapis);
                    // Consume 1 Level Total (as per "surely consume 1 extra level" -> interpreted as simplified 1 level fixed cost override or +1 to vanilla logic?)
                    // "Each time... consumes at least 1 lapis... brings 1 enchantment... surely consume 1 more level".
                    // This phrasing is tricky. "1 more level" than what? Than 0? Than vanilla?
                    // Vanilla consumes 1/2/3 levels.
                    // If we override vanilla, we define the cost.
                    // Let's set it to: Button ID + 2 (Vanilla + 1).
                    // Example: Tier 1 (ID 0) -> Vanilla 1 -> New 2.
                    player.applyEnchantmentCosts(enchantingItem, id + 2);
                } else {
                    player.applyEnchantmentCosts(enchantingItem, 0);
                }
                
                world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0F, world.random.nextFloat() * 0.1F + 0.9F);
                
                this.inventory.markDirty();
                this.onContentChanged(this.inventory);
            }
        });
    }
}
