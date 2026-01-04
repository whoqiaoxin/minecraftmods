package com.example.hardcoretree.mixin.client;

import com.example.hardcoretree.client.BlazeArmorFeatureRenderer;
import net.minecraft.client.render.entity.BlazeEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.BlazeEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.entity.mob.BlazeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlazeEntityRenderer.class)
public abstract class BlazeEntityRendererMixin extends MobEntityRenderer<BlazeEntity, BlazeEntityModel<BlazeEntity>> {

    public BlazeEntityRendererMixin(EntityRendererFactory.Context context, BlazeEntityModel<BlazeEntity> entityModel, float f) {
        super(context, entityModel, f);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void onInit(EntityRendererFactory.Context context, CallbackInfo ci) {
        // Create the armor model for the feature
        BipedEntityModel<BlazeEntity> armorModel = new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR));
        this.addFeature(new BlazeArmorFeatureRenderer(this, armorModel));
    }
}

