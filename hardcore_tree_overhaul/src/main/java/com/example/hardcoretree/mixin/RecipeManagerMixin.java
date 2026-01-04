package com.example.hardcoretree.mixin;

import com.google.gson.JsonElement;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;

@Mixin(RecipeManager.class)
public class RecipeManagerMixin {

    private static final Set<String> REMOVED_RECIPE_RESULTS = Set.of(
            "minecraft:iron_ingot",
            "minecraft:gold_ingot",
            "minecraft:copper_ingot",
            
            "minecraft:iron_helmet",
            "minecraft:iron_chestplate",
            "minecraft:iron_leggings",
            "minecraft:iron_boots",
            "minecraft:iron_sword",
            "minecraft:iron_pickaxe",
            "minecraft:iron_axe",
            "minecraft:iron_shovel",
            "minecraft:iron_hoe",
            
            "minecraft:golden_helmet",
            "minecraft:golden_chestplate",
            "minecraft:golden_leggings",
            "minecraft:golden_boots",
            "minecraft:golden_sword",
            "minecraft:golden_pickaxe",
            "minecraft:golden_axe",
            "minecraft:golden_shovel",
            "minecraft:golden_hoe",

            "minecraft:leather_helmet",
            "minecraft:leather_chestplate",
            "minecraft:leather_leggings",
            "minecraft:leather_boots",
            
            "minecraft:diamond_helmet",
            "minecraft:diamond_chestplate",
            "minecraft:diamond_leggings",
            "minecraft:diamond_boots",
            "minecraft:diamond_sword",
            "minecraft:diamond_pickaxe",
            "minecraft:diamond_axe",
            "minecraft:diamond_shovel",
            "minecraft:diamond_hoe",

            "minecraft:iron_nugget",
            "minecraft:gold_nugget",
            "hardcore_tree_overhaul:copper_nugget",
            
            "minecraft:iron_block",
            "minecraft:gold_block",
            "minecraft:copper_block",
            
            "minecraft:ender_eye",
            "minecraft:magma_block"
    );

    @Inject(method = "apply", at = @At("HEAD"))
    private void onApply(Map<Identifier, JsonElement> map, ResourceManager resourceManager, Profiler profiler, CallbackInfo ci) {
        Iterator<Map.Entry<Identifier, JsonElement>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Identifier, JsonElement> entry = iterator.next();
            Identifier id = entry.getKey();
            JsonElement json = entry.getValue();

            if (json.isJsonObject()) {
                var obj = json.getAsJsonObject();
                if (obj.has("type")) {
                    String type = obj.get("type").getAsString();
                    String resultItem = null;

                    if (obj.has("result")) {
                        var resultElement = obj.get("result");
                        if (resultElement.isJsonObject()) {
                            if (resultElement.getAsJsonObject().has("id")) {
                                resultItem = resultElement.getAsJsonObject().get("id").getAsString();
                            }
                        } else if (resultElement.isJsonPrimitive()) {
                            resultItem = resultElement.getAsString();
                        }
                    }
                    
                    if (resultItem != null && REMOVED_RECIPE_RESULTS.contains(resultItem)) {
                        boolean isSmeltingOrBlasting = type.equals("minecraft:smelting") || type.equals("minecraft:blasting");
                        boolean isCrafting = type.equals("minecraft:crafting_shaped") || type.equals("minecraft:crafting_shapeless");

                        if (resultItem.endsWith("nugget")) {
                            if (isCrafting) {
                                iterator.remove();
                            }
                        } else {
                            // Whitelist check
                            boolean isWhitelisted = false;
                            String path = id.getPath();
                            
                            // Whitelist Bulk (Ingot -> Block)
                            if (path.equals("iron_block_from_ingots_smelting") || path.equals("iron_block_from_ingots_blasting") ||
                                path.equals("gold_block_from_ingots_smelting") || path.equals("gold_block_from_ingots_blasting") ||
                                path.equals("copper_block_from_ingots_smelting") || path.equals("copper_block_from_ingots_blasting")) {
                                isWhitelisted = true;
                            }
                            
                            // Whitelist Reverse Bulk (Block -> 9 Ingots)
                            if (path.equals("iron_ingots_from_block_smelting") || path.equals("iron_ingots_from_block_blasting") ||
                                path.equals("gold_ingots_from_block_smelting") || path.equals("gold_ingots_from_block_blasting") ||
                                path.equals("copper_ingots_from_block_smelting") || path.equals("copper_ingots_from_block_blasting")) {
                                isWhitelisted = true;
                            }
                            
                            // Whitelist Custom Ender Eye
                            if (path.equals("ender_eye_custom")) {
                                isWhitelisted = true;
                            }
                            
                            // Whitelist Magma Cream from Magma Block
                            if (path.equals("magma_cream_from_magma_block_smelting") || path.equals("magma_cream_from_magma_block_blasting")) {
                                isWhitelisted = true;
                            }

                            if (isWhitelisted) {
                                // Keep
                            } else {
                                if (isSmeltingOrBlasting || isCrafting) {
                                    iterator.remove();
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
