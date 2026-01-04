package com.example.hardcoretree.event;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v1.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;

public class BlockBreakHandler {
    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            ItemStack stack = player.getMainHandStack();
            
            // Flint Consumption Logic
            if (stack.isOf(Items.FLINT) && !player.getAbilities().creativeMode) {
                stack.decrement(1);
                world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }

            boolean hasSilk = false;
            var registry = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
            var entry = registry.getEntry(Enchantments.SILK_TOUCH);
            if (entry.isPresent()) {
                hasSilk = EnchantmentHelper.getLevel(entry.get(), stack) > 0;
            }

            // Logic 1: Ores
            if (state.isIn(ConventionalBlockTags.ORES)) {
                if (hasSilk) {
                    // Standard Vanilla behavior (Drop Self + Break Block)
                    return true;
                }

                double r = world.random.nextDouble();
                if (r < 0.3) {
                    // 30%: Turn into Stone Variant (NO drop)
                    Block replacement = Blocks.STONE;
                    String name = state.getBlock().getTranslationKey();
                    if (name.contains("deepslate")) replacement = Blocks.DEEPSLATE;
                    else if (name.contains("nether")) replacement = Blocks.NETHERRACK;
                    else if (name.contains("blackstone")) replacement = Blocks.BLACKSTONE;

                    world.setBlockState(pos, replacement.getDefaultState());
                    return false; // Cancel original break
                } else if (r < 0.8) {
                    // 50%: Remain Unchanged + Drop Drops
                    // Simulate drop
                    Block.dropStacks(state, world, pos, blockEntity, player, stack);
                    // Cancel break so block stays
                    return false; 
                } else {
                    // 20%: Break + Drop Drops
                    // Return true allows vanilla processing (which includes breaking and dropping)
                    return true;
                }
            }
            
            // Logic 2: Logs (Fixing Loot Table limitations)
            if (state.isIn(BlockTags.LOGS)) {
                if (hasSilk) {
                    // Manual Silk Touch Drop for Logs (to override Datagen "no axe" logic if necessary)
                    world.setBlockState(pos, Blocks.AIR.getDefaultState());
                    Block.dropStack(world, pos, new ItemStack(state.getBlock()));
                    return false; 
                }
                return true;
            }

            // Logic 3: Silverfish in Structures (30% chance)
            // Check if block is "Stone-like"
            if (isStoneLike(state)) {
                if (world instanceof ServerWorld serverWorld) {
                    // Check probability first to save performance
                    if (serverWorld.random.nextFloat() < 0.30f) {
                        Chunk chunk = serverWorld.getChunk(pos);
                        boolean insideStructure = false;
                        
                        // Check if position is inside any structure bounding box
                        for (StructureStart start : chunk.getStructureStarts().values()) {
                             if (start != StructureStart.DEFAULT && start.getBoundingBox().contains(pos)) {
                                 insideStructure = true;
                                 break;
                             }
                        }

                        if (insideStructure) {
                            SilverfishEntity silverfish = EntityType.SILVERFISH.create(serverWorld);
                            if (silverfish != null) {
                                silverfish.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
                                serverWorld.spawnEntity(silverfish);
                                silverfish.playSpawnEffects();
                            }
                        }
                    }
                }
            }

            return true;
        });
    }
    
    private static boolean isStoneLike(BlockState state) {
        if (state.isIn(BlockTags.BASE_STONE_OVERWORLD)) return true; // Stone, Deepslate, Granite, Diorite, Andesite, Tuff
        if (state.isIn(BlockTags.STONE_BRICKS)) return true; // Stone Bricks, Mossy, Cracked, Chiseled
        if (state.isOf(Blocks.COBBLESTONE)) return true;
        if (state.isOf(Blocks.MOSSY_COBBLESTONE)) return true;
        if (state.isOf(Blocks.COBBLED_DEEPSLATE)) return true;
        if (state.isOf(Blocks.POLISHED_DEEPSLATE)) return true;
        if (state.isOf(Blocks.DEEPSLATE_BRICKS)) return true;
        if (state.isOf(Blocks.CRACKED_DEEPSLATE_BRICKS)) return true;
        if (state.isOf(Blocks.DEEPSLATE_TILES)) return true;
        if (state.isOf(Blocks.CRACKED_DEEPSLATE_TILES)) return true;
        if (state.isOf(Blocks.POLISHED_BLACKSTONE)) return true;
        if (state.isOf(Blocks.POLISHED_BLACKSTONE_BRICKS)) return true;
        if (state.isOf(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)) return true;
        if (state.isOf(Blocks.CHISELED_POLISHED_BLACKSTONE)) return true;
        return false;
    }
}
