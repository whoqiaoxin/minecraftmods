package com.example.hardcoretree.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

@Mixin(ServerPlayerEntity.class)
public abstract class PortalDestructionMixin {

    // Target teleportTo to catch dimension changes
    @Inject(method = "teleportTo", at = @At("TAIL"))
    private void onTeleportTo(net.minecraft.world.TeleportTarget teleportTarget, CallbackInfoReturnable<Entity> cir) {
        Entity entity = cir.getReturnValue();
        if (entity instanceof ServerPlayerEntity player) {
            ServerWorld world = player.getServerWorld();
            
            // Check if we are in Overworld
            if (world.getRegistryKey() == World.OVERWORLD) {
                // We assume we came from Nether if we just teleported via portal logic (hard to verify origin here easily without context, but usually teleportTo is called).
                // Actually, teleportTo is generic.
                // But we can check if the player is standing in a Nether Portal block.
                // Teleportation places the player IN the portal frame (or next to it).
                // But standard teleportation breaks the portal block at the destination? No.
                
                BlockPos pos = player.getBlockPos();
                // Check around the player for Nether Portal blocks
                // The player might be standing inside it.
                
                // We'll run a quick search.
                BlockPos portalPos = null;
                if (world.getBlockState(pos).isOf(Blocks.NETHER_PORTAL)) portalPos = pos;
                else if (world.getBlockState(pos.up()).isOf(Blocks.NETHER_PORTAL)) portalPos = pos.up();
                
                if (portalPos != null) {
                    destroyPortal(world, portalPos);
                }
            }
        }
    }

    private void destroyPortal(ServerWorld world, BlockPos startPos) {
        Set<BlockPos> portalBlocks = new HashSet<>();
        Set<BlockPos> frameBlocks = new HashSet<>();
        Queue<BlockPos> queue = new LinkedList<>();
        
        queue.add(startPos);
        portalBlocks.add(startPos);
        
        // BFS to find all connected portal blocks
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            
            // Check 6 neighbors
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.offset(dir);
                BlockState state = world.getBlockState(neighbor);
                
                if (state.isOf(Blocks.NETHER_PORTAL)) {
                    if (!portalBlocks.contains(neighbor)) {
                        portalBlocks.add(neighbor);
                        queue.add(neighbor);
                    }
                } else if (state.isOf(Blocks.OBSIDIAN)) {
                    frameBlocks.add(neighbor);
                }
            }
        }
        
        // Destroy Portal Blocks
        for (BlockPos p : portalBlocks) {
            world.setBlockState(p, Blocks.AIR.getDefaultState());
        }
        
        // Process Frame Blocks
        for (BlockPos p : frameBlocks) {
            double r = world.getRandom().nextDouble();
            if (r < 0.3) {
                // 30% Destroy
                world.setBlockState(p, Blocks.AIR.getDefaultState());
            } else if (r < 0.7) {
                // 40% Crying Obsidian (0.3 to 0.7 is 0.4 range)
                world.setBlockState(p, Blocks.CRYING_OBSIDIAN.getDefaultState());
            }
            // 30% Unchanged
        }
    }
}
