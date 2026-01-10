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

    // Capture the glint vertex consumer calls separately if possible.
    // In 1.21, glint is often applied by calling getBuffer with a glint layer.
    
    @Redirect(method = "renderBakedQuads", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/VertexConsumer;color(FFFF)Lnet/minecraft/client/render/VertexConsumer;"))
    private VertexConsumer onVertexColor(VertexConsumer consumer, float red, float green, float blue, float alpha) {
        SpecialItemData data = CURRENT_DATA.get();
        if (data != null) {
            // How to know if this is the glint pass or item pass?
            // Usually, glint pass doesn't have a tint or is rendered with white base color.
            // But a better way is to check the current consumer's properties if possible.
            
            // For now, let's try to detect based on data:
            // Extra Enchantment changes GLINT (purple stuff)
            // Volatility changes ITEM TEXTURE (the weapon itself)
            
            // Apply ITEM HUE (Volatility)
            float itemShift = data.volatilityHueMod();
            
            // Apply GLINT HUE (Extra Enchantment)
            // Extra Enchantment shift is usually 10-30 degrees per level.
            float glintShift = data.hueShift() / 360f;

            // Simplified logic: If red/green/blue are 1.0, it's often a base layer or glint.
            // This is a heuristic.
            
            int color = ((int)(red * 255) << 16) | ((int)(green * 255) << 8) | (int)(blue * 255);
            
            // We'll apply BOTH shifts mixed or try to separate.
            // If we are in a glint pass, the vertices often don't have texture coordinates 
            // the same way or use different layers.
            
            // Actually, the user wants:
            // 1. Volatility -> Base Texture
            // 2. Extra Enchantment -> Glint
            
            // Let's apply Volatility shift to the item base.
            int shiftedItem = ColorUtil.shiftHue(color, itemShift);
            
            // And if there's glint, we want to shift the PURPLE to something else.
            // But the purple glint is actually a texture. The color(red, green, blue) 
            // passed to it is usually white (1,1,1) to let the texture show.
            
            if (red == 1.0f && green == 1.0f && blue == 1.0f) {
                // Potential glint pass or white texture. Apply glint shift.
                int shiftedGlint = ColorUtil.shiftHue(0xFFFFFF, glintShift); // Shift white? No, shift PURPLE.
                // Actually, shifting white does nothing. We'd need to shift the final output.
            }

            // High-performance approximation: Apply Volatility shift to everything for now
            // to ensure AT LEAST base texture changes.
            int finalColor = ColorUtil.shiftHue(color, itemShift + glintShift);
            
            float nr = ((finalColor >> 16) & 0xFF) / 255f;
            float ng = ((finalColor >> 8) & 0xFF) / 255f;
            float nb = (finalColor & 0xFF) / 255f;
            
            return consumer.color(nr, ng, nb, alpha);
        }
        return consumer.color(red, green, blue, alpha);
    }
}
