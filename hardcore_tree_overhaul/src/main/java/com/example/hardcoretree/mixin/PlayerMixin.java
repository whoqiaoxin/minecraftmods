package com.example.hardcoretree.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerMixin extends LivingEntity {

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    private static final Identifier UNARMED_PENALTY_ID = Identifier.of("hardcore_tree_overhaul", "unarmed_penalty");

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        if (this.getWorld().isClient) return;

        boolean emptyMain = this.getMainHandStack().isEmpty();
        boolean emptyOff = this.getOffHandStack().isEmpty();

        EntityAttributeInstance attribute = this.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attribute == null) return;

        boolean hasModifier = attribute.hasModifier(UNARMED_PENALTY_ID);

        if (emptyMain && emptyOff) {
            if (!hasModifier) {
                attribute.addTemporaryModifier(new EntityAttributeModifier(UNARMED_PENALTY_ID, -0.9, EntityAttributeModifier.Operation.ADD_VALUE));
            }
        } else {
            if (hasModifier) {
                attribute.removeModifier(UNARMED_PENALTY_ID);
            }
        }
    }
}

