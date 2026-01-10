package com.example.hardcoretree.effect;

import com.example.hardcoretree.HardcoreTreeMod;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public class HordeStatusEffect extends StatusEffect {
    public HordeStatusEffect() {
        super(StatusEffectCategory.HARMFUL, 0x4B0082); // Indigo color
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        // Every 20 ticks = 1 second
        return duration % 20 == 0;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayerEntity player && !player.getWorld().isClient) {
            ServerWorld world = (ServerWorld) player.getWorld();
            
            // Check if already triggered (Amplifier >= 10)
            boolean triggered = amplifier >= 10;
            
            if (!triggered) {
                BlockPos spawnPos = player.getSpawnPointPosition();
                if (spawnPos == null) {
                    spawnPos = world.getSpawnPos();
                }

                double distSq = player.getPos().squaredDistanceTo(spawnPos.getX() + 0.5, player.getY(), spawnPos.getZ() + 0.5);
                // Trigger distance: 5 blocks
                if (distSq <= 5.0 * 5.0) {
                    triggered = true;
                    // Re-apply effect with +10 amplifier to mark as "Triggered"
                    StatusEffectInstance current = player.getStatusEffect(HardcoreTreeMod.HORDE_ENTRY);
                    if (current != null) {
                        player.addStatusEffect(new StatusEffectInstance(
                            HardcoreTreeMod.HORDE_ENTRY, 
                            current.getDuration(), 
                            amplifier + 10, 
                            false, false, true
                        ));
                        HardcoreTreeMod.LOGGER.info("Horde Effect TRIGGERED for player: " + player.getName().getString());
                    }
                }
            }

            if (triggered) {
                spawnHorde(player, world);
            }
        }
        return true;
    }

    private void spawnHorde(ServerPlayerEntity player, ServerWorld world) {
        Random random = world.getRandom();
        // 1-2 zombies
        int count = 1 + (random.nextFloat() < 0.5f ? 0 : 1); 

        for (int i = 0; i < count; i++) {
            BlockPos pos = findSpawnPos(player, world, 24, 80);
            if (pos != null) {
                float roll = random.nextFloat();
                ZombieEntity zombie;

                if (roll < 0.30f) {
                    // 30% Normal
                    zombie = EntityType.ZOMBIE.create(world);
                } else if (roll < 0.80f) {
                    // 50% Reinforced
                    zombie = HardcoreTreeMod.REINFORCED_ZOMBIE.create(world);
                } else {
                    // 20% Siege
                    zombie = EntityType.ZOMBIE.create(world);
                    if (zombie != null) {
                        zombie.addCommandTag("siege_variant");
                    }
                }

                if (zombie != null) {
                    zombie.addCommandTag("horde_zombie");
                    zombie.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                    
                    // Basic initialization
                    zombie.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
                    
                    // Equipment: Enchanted Iron Helmet and Sword
                    equipHordeZombie(zombie, world);
                    
                    // Force target player
                    zombie.setTarget(player);

                    // Higher chance of extra potion effects
                    if (random.nextFloat() < 0.6f) {
                        zombie.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 1));
                    }
                    if (random.nextFloat() < 0.4f) {
                        zombie.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, 0));
                    }
                    if (random.nextFloat() < 0.3f) {
                        zombie.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 600, 0));
                    }

                    world.spawnEntity(zombie);
                }
            }
        }
    }

    private BlockPos findSpawnPos(ServerPlayerEntity player, ServerWorld world, int minRange, int maxRange) {
        Random random = world.getRandom();
        for (int i = 0; i < 20; i++) {
            double angle = random.nextDouble() * 2.0 * Math.PI;
            double distance = minRange + random.nextDouble() * (maxRange - minRange);
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            
            // Try to find a surface position
            int y = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            
            if (y > world.getBottomY() && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
                return pos;
            }
        }
        return null;
    }

    private void equipHordeZombie(ZombieEntity zombie, ServerWorld world) {
        var registry = world.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        helmet.addEnchantment(registry.getOrThrow(Enchantments.PROTECTION), 2);
        zombie.equipStack(EquipmentSlot.HEAD, helmet);

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.addEnchantment(registry.getOrThrow(Enchantments.SHARPNESS), 2);
        zombie.equipStack(EquipmentSlot.MAINHAND, sword);
        
        // Prevent dropping
        zombie.setEquipmentDropChance(EquipmentSlot.HEAD, 0.0f);
        zombie.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0f);
    }
}
