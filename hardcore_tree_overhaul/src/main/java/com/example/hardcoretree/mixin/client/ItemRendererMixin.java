package com.example.hardcoretree.mixin.client;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.component.SpecialItemData;
import com.example.hardcoretree.util.ColorUtil;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.render.VertexConsumerProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

    @Unique
    private static final ThreadLocal<SpecialItemData> CURRENT_DATA = new ThreadLocal<>();

    @Inject(method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V", 
            at = @At("HEAD"))
    private void onRenderItemHead(ItemStack stack, ModelTransformationMode renderMode, boolean leftHanded, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (!stack.isEmpty()) {
            CURRENT_DATA.set(stack.get(HardcoreTreeMod.SPECIAL_DATA));
        }
    }

    @Inject(method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V", 
            at = @At("RETURN"))
    private void onRenderItemReturn(ItemStack stack, ModelTransformationMode renderMode, boolean leftHanded, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        CURRENT_DATA.remove();
    }

    // Redirect the vertex consumer's color method to apply our hue shift
    // Note: In 1.21, color usually takes 4 arguments (RGBA)
    @Redirect(method = "renderBakedQuads", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/VertexConsumer;color(FFFF)Lnet/minecraft/client/render/VertexConsumer;"))
    private VertexConsumer onVertexColor(VertexConsumer consumer, float red, float green, float blue, float alpha) {
        SpecialItemData data = CURRENT_DATA.get();
        if (data != null && (data.volatilityHueMod() != 0 || data.hueShift() != 0)) {
            float totalShift = (data.volatilityHueMod()) + (data.hueShift() / 360f);
            
            int color = ((int)(red * 255) << 16) | ((int)(green * 255) << 8) | (int)(blue * 255);
            int shifted = ColorUtil.shiftHue(color, totalShift);
            
            float nr = ((shifted >> 16) & 0xFF) / 255f;
            float ng = ((shifted >> 8) & 0xFF) / 255f;
            float nb = (shifted & 0xFF) / 255f;
            
            return consumer.color(nr, ng, nb, alpha);
        }
        return consumer.color(red, green, blue, alpha);
    }
}
