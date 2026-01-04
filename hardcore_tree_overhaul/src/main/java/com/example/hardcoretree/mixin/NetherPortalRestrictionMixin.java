package com.example.hardcoretree.mixin;

import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.dimension.NetherPortal;
import net.minecraft.world.gen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(NetherPortal.class)
public class NetherPortalRestrictionMixin {

    @Inject(method = "getNewPortal", at = @At("HEAD"), cancellable = true)
    private static void onGetNewPortal(WorldAccess world, BlockPos pos, Direction.Axis axis, CallbackInfoReturnable<Optional<NetherPortal>> cir) {
        if (world instanceof ServerWorld serverWorld) {
            // Only restrict in Overworld
            if (serverWorld.getRegistryKey() == World.OVERWORLD) {
                Chunk chunk = serverWorld.getChunk(pos);
                boolean hasRuinedPortal = false;
                
                Registry<Structure> registry = serverWorld.getRegistryManager().get(RegistryKeys.STRUCTURE);
                
                for (StructureStart start : chunk.getStructureStarts().values()) {
                    if (start.hasChildren()) {
                        // Check if the structure is tagged as Ruined Portal
                        // In 1.21, StructureTags.RUINED_PORTAL exists.
                        // We need to look up the structure in the registry to check tags.
                        // StructureStart holds the Structure instance.
                        
                        Structure structure = start.getStructure();
                        // Check tag
                        // We need the registry entry to check tag.
                        // Or reverse lookup? 
                        // Actually, structure.getDefaultState() is not a thing.
                        // We can iterate the registry or use registry.getEntry(structure)? No.
                        // registry.getKey(structure) -> getEntry -> isIn(Tag)
                        
                        var key = registry.getKey(structure);
                        if (key.isPresent()) {
                            var entry = registry.getEntry(key.get());
                            if (entry.isPresent() && entry.get().isIn(StructureTags.RUINED_PORTAL)) {
                                hasRuinedPortal = true;
                                break;
                            }
                        }
                    }
                }
                
                if (!hasRuinedPortal) {
                    cir.setReturnValue(Optional.empty());
                }
            }
        }
    }
}

