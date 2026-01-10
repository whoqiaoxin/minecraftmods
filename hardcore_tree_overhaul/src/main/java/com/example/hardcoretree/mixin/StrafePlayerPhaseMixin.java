package com.example.hardcoretree.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.StrafePlayerPhase;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.util.math.random.Random;
// ... (imports)
@Mixin(StrafePlayerPhase.class)
public abstract class StrafePlayerPhaseMixin {

    @Shadow @Nullable private LivingEntity target;

    @Redirect(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/random/Random;nextInt(I)I"))
    private int onRandomNextInt(Random random, int range) {
        // Reduced random range to speed up frequency
        return 0;
    }

    @Redirect(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;spawnEntity(Lnet/minecraft/entity/Entity;)Z"))
    private boolean onSpawnEntity(World world, Entity entity) {
        if (entity instanceof DragonFireballEntity fireball) {
            // Spawn original
            boolean result = world.spawnEntity(fireball);
            
            // Spawn 4 extra
            if (this.target != null && fireball.getOwner() instanceof EnderDragonEntity dragon) {
                // Calculate base vector from dragon to target
                // We use dragon's head pos ideally, but body pos is close enough for spread calculation
                double dx = this.target.getX() - dragon.getX();
                double dy = this.target.getBodyY(0.5) - dragon.getBodyY(0.5);
                double dz = this.target.getZ() - dragon.getZ();
                
                for (int i = 0; i < 4; i++) {
                    double spread = 2.0; 
                    double offX = (world.random.nextDouble() - 0.5) * spread;
                    double offY = (world.random.nextDouble() - 0.5) * spread;
                    double offZ = (world.random.nextDouble() - 0.5) * spread;
                    
                    DragonFireballEntity extra = new DragonFireballEntity(world, dragon, new Vec3d(dx + offX, dy + offY, dz + offZ));
                    extra.setPosition(fireball.getX(), fireball.getY(), fireball.getZ());
                    world.spawnEntity(extra);
                }
            }
            return result;
        }
        return world.spawnEntity(entity);
    }
}
