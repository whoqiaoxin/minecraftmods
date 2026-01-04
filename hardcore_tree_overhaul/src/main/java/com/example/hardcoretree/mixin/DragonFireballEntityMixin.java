package com.example.hardcoretree.mixin;

import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DragonFireballEntity.class)
public class DragonFireballEntityMixin {
    
    @Inject(method = "onCollision", at = @At("HEAD"))
    private void onCollision(HitResult hitResult, CallbackInfo ci) {
        DragonFireballEntity fireball = (DragonFireballEntity)(Object)this;
        World world = fireball.getWorld();
        if (!world.isClient) {
            // Level 5 explosion
            world.createExplosion(fireball, fireball.getX(), fireball.getY(), fireball.getZ(), 5.0f, World.ExplosionSourceType.MOB);
        }
    }
}

