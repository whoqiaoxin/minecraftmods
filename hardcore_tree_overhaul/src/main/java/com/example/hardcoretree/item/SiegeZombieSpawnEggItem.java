package com.example.hardcoretree.item;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class SiegeZombieSpawnEggItem extends Item {
    public SiegeZombieSpawnEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (!(world instanceof ServerWorld)) {
            return ActionResult.SUCCESS;
        }

        BlockPos pos = context.getBlockPos();
        Direction side = context.getSide();
        BlockPos spawnPos = pos.offset(side);

        ZombieEntity zombie = EntityType.ZOMBIE.create((ServerWorld) world);
        if (zombie != null) {
            zombie.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0.0F, 0.0F);
            
            // Add the tag BEFORE initialization so the Mixin picks it up
            zombie.addCommandTag("siege_variant");
            
            // Initialize to apply attributes and gear via SiegeMobMixin
            zombie.initialize((ServerWorld) world, world.getLocalDifficulty(spawnPos), SpawnReason.SPAWN_EGG, null);
            
            world.spawnEntity(zombie);
            context.getStack().decrement(1);
        }

        return ActionResult.CONSUME;
    }
}
