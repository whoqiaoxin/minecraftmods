package com.example.hardcoretree.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileEntity.class)
public class ProjectileEntityMixin {
    
    @Inject(method = "canHit(Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void onCanHit(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        // Prevent Dragon Fireballs from colliding with each other (to allow volley fire)
        if ((Object)this instanceof DragonFireballEntity && entity instanceof DragonFireballEntity) {
            cir.setReturnValue(false);
        }
    }
}

