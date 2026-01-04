package com.example.hardcoretree.mixin.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.LoomScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.LoomScreenHandler;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoomScreen.class)
public abstract class LoomScreenMixin {

    @Accessor("TEXTURE")
    public static Identifier getTexture() {
        throw new UnsupportedOperationException();
    }

    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void onDrawBackground(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        LoomScreen screen = (LoomScreen) (Object) this;
        LoomScreenHandler handler = screen.getScreenHandler();
        ItemStack bannerStack = handler.getBannerSlot().getStack();

        if (bannerStack.isOf(Items.LEATHER)) {
            // Use Accessor to get protected fields from HandledScreen
            HandledScreenAccessor accessor = (HandledScreenAccessor) screen;
            int x = accessor.getX();
            int y = accessor.getY();
            int width = accessor.getBackgroundWidth();
            int height = accessor.getBackgroundHeight();

            // Draw the GUI background manually
            context.drawTexture(getTexture(), x, y, 0, 0, width, height);
            
            // Cancel vanilla execution to SKIP the casting and banner rendering logic
            ci.cancel();
        }
    }
}
