package com.example.hardcoretree.mixin;

import net.minecraft.block.Blocks;
import net.minecraft.world.gen.feature.OreFeature;
import net.minecraft.world.gen.feature.OreFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OreFeature.class)
public class OreFeatureMixin {

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void onGenerate(FeatureContext<OreFeatureConfig> context, CallbackInfoReturnable<Boolean> cir) {
        OreFeatureConfig config = context.getConfig();
        
        boolean isDiamond = false;
        for (OreFeatureConfig.Target target : config.targets) {
            if (target.state.isOf(Blocks.DIAMOND_ORE) || target.state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) {
                isDiamond = true;
                break;
            }
        }

        if (isDiamond) {
            // 60% chance to fail (simulate "turning into stone" by not generating)
            // context.getRandom() is available in FeatureContext? 
            // FeatureContext has getRandom() usually via origin? 
            // context.getOrigin() is pos.
            // context.getWorld() is StructureWorldAccess.
            // StructureWorldAccess.getRandom() is available.
            
            if (context.getWorld().getRandom().nextFloat() < 0.6f) {
                cir.setReturnValue(true); // Return true to pretend success but do nothing (skip generation)
            }
        }
    }
}
