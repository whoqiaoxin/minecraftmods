package com.example.hardcoretree.event;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

import java.util.HashMap;
import java.util.Map;

public class BlockInteractionHandler {
    private static final Map<Block, Block> STRIPPED_BLOCKS = new HashMap<>();

    static {
        STRIPPED_BLOCKS.put(Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG);
        STRIPPED_BLOCKS.put(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG);
        STRIPPED_BLOCKS.put(Blocks.BIRCH_LOG, Blocks.STRIPPED_BIRCH_LOG);
        STRIPPED_BLOCKS.put(Blocks.JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_LOG);
        STRIPPED_BLOCKS.put(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG);
        STRIPPED_BLOCKS.put(Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG);
        STRIPPED_BLOCKS.put(Blocks.MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_LOG);
        STRIPPED_BLOCKS.put(Blocks.CHERRY_LOG, Blocks.STRIPPED_CHERRY_LOG);
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND) return ActionResult.PASS;

            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.FLINT)) return ActionResult.PASS;

            BlockState state = world.getBlockState(hitResult.getBlockPos());
            
            Block strippedBlock = STRIPPED_BLOCKS.get(state.getBlock());
            if (strippedBlock != null) {
                world.setBlockState(hitResult.getBlockPos(), strippedBlock.getDefaultState());
                
                // Consumes 1 Flint directly (decrement count)
                // Flint is not a damageable tool by default, so stack.damage() might not work as intended if maxDamage is 0.
                // Just decrementing stack size is the correct way to "consume" a non-damageable item.
                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                    // Play Item Break sound when consumed
                    world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
                
                world.playSound(null, hitResult.getBlockPos(), SoundEvents.ITEM_AXE_STRIP, SoundCategory.BLOCKS, 1.0f, 1.0f);
                return ActionResult.SUCCESS;
            }
            
            return ActionResult.PASS;
        });
    }
}
