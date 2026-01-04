package com.example.hardcoretree.client;

import com.example.hardcoretree.mixin.client.BlazeEntityModelAccessor;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.BlazeEntityModel;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public class BlazeArmorFeatureRenderer extends FeatureRenderer<BlazeEntity, BlazeEntityModel<BlazeEntity>> {
    private final BipedEntityModel<BlazeEntity> armorModel;

    public BlazeArmorFeatureRenderer(FeatureRendererContext<BlazeEntity, BlazeEntityModel<BlazeEntity>> context, BipedEntityModel<BlazeEntity> armorModel) {
        super(context);
        this.armorModel = armorModel;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BlazeEntity entity, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        ItemStack itemStack = entity.getEquippedStack(EquipmentSlot.HEAD);
        if (itemStack.getItem() instanceof ArmorItem armorItem) {
            if (armorItem.getSlotType() == EquipmentSlot.HEAD) {
                this.getContextModel().copyStateTo(this.armorModel);
                
                // --- FIX: Attach directly to Blaze Head matrix context ---
                matrices.push();
                
                // 1. Get Blaze Root and Head
                // BlazeEntityModel is a SinglePartEntityModel, so getPart() returns root.
                ModelPart blazeRoot = this.getContextModel().getPart();
                ModelPart blazeHead = ((BlazeEntityModelAccessor) this.getContextModel()).getHead();
                
                // 2. Navigate to Head Space
                // Apply Root transform (if any)
                blazeRoot.rotate(matrices);
                // Apply Head transform
                blazeHead.rotate(matrices);
                
                // 3. Prepare Armor Model Head
                // We want to render the armor head at (0,0,0) in the current matrix (which is at Blaze Head position)
                // Reset armor head transforms to identity so it doesn't apply double transformation
                this.armorModel.head.pitch = 0F;
                this.armorModel.head.yaw = 0F;
                this.armorModel.head.roll = 0F;
                this.armorModel.head.pivotX = 0F;
                this.armorModel.head.pivotY = 0F;
                this.armorModel.head.pivotZ = 0F;
                
                this.armorModel.hat.copyTransform(this.armorModel.head);
                
                this.armorModel.setVisible(false);
                this.armorModel.head.visible = true;
                this.armorModel.hat.visible = true;

                // 4. Render
                Identifier texture = getArmorTexture(armorItem, false, null);
                VertexConsumer vertexConsumer = vertexConsumers.getBuffer(RenderLayer.getArmorCutoutNoCull(texture));
                
                // Render just the head parts manually
                this.armorModel.head.render(matrices, vertexConsumer, light, OverlayTexture.DEFAULT_UV);
                this.armorModel.hat.render(matrices, vertexConsumer, light, OverlayTexture.DEFAULT_UV);
                
                matrices.pop();
            }
        }
    }

    private Identifier getArmorTexture(ArmorItem item, boolean legs, String overlay) {
        String materialName = "gold";
        var key = item.getMaterial().getKey();
        if (key.isPresent()) {
             materialName = key.get().getValue().getPath();
        }
        
        String string = "textures/models/armor/" + materialName + "_layer_" + (legs ? 2 : 1) + (overlay == null ? "" : "_" + overlay) + ".png";
        return Identifier.of("minecraft", string);
    }
}
