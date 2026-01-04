package com.example.hardcoretree.datagen;

import com.example.hardcoretree.HardcoreTreeMod;
import com.example.hardcoretree.recipe.BatchSmithingRecipe;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.data.server.recipe.CookingRecipeJsonBuilder;
import net.minecraft.data.server.recipe.RecipeExporter;
import net.minecraft.data.server.recipe.ShapedRecipeJsonBuilder;
import net.minecraft.data.server.recipe.ShapelessRecipeJsonBuilder;
import net.minecraft.data.server.recipe.RecipeProvider;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import java.util.concurrent.CompletableFuture;

public class ModRecipeGenerator extends FabricRecipeProvider {
    public ModRecipeGenerator(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    public void generate(RecipeExporter exporter) {
        // Campfire Cooking: Clay Ball -> Brick
        CookingRecipeJsonBuilder.createCampfireCooking(Ingredient.ofItems(Items.CLAY_BALL), RecipeCategory.MISC, Items.BRICK, 0.3f, 600)
                .criterion(FabricRecipeProvider.hasItem(Items.CLAY_BALL), FabricRecipeProvider.conditionsFromItem(Items.CLAY_BALL))
                .offerTo(exporter, Identifier.of("minecraft", "campfire_cooking_brick"));

        // Crafting Table Override - Using Tag for ANY Stripped Log
        ShapelessRecipeJsonBuilder.create(RecipeCategory.DECORATIONS, Items.CRAFTING_TABLE)
                .input(ModItemTagProvider.STRIPPED_LOGS)
                .input(Items.LEATHER)
                .input(Items.STICK)
                .input(Items.IRON_NUGGET)
                .criterion("has_stripped_log", conditionsFromTag(ModItemTagProvider.STRIPPED_LOGS))
                .offerTo(exporter, Identifier.of("minecraft", "crafting_table"));

        // Furnace Override
        ShapedRecipeJsonBuilder.create(RecipeCategory.DECORATIONS, Items.FURNACE)
                .pattern("CCC")
                .pattern("C C")
                .pattern("BIB")
                .input('C', Items.COBBLESTONE)
                .input('I', Items.IRON_INGOT)
                .input('B', Items.BRICK)
                .criterion(FabricRecipeProvider.hasItem(Items.COBBLESTONE), FabricRecipeProvider.conditionsFromItem(Items.COBBLESTONE))
                .offerTo(exporter, Identifier.of("minecraft", "furnace"));

        // Stonecutter Recipes
        RecipeProvider.offerStonecuttingRecipe(exporter, RecipeCategory.BUILDING_BLOCKS, Items.SMOOTH_STONE, Items.STONE);
        RecipeProvider.offerStonecuttingRecipe(exporter, RecipeCategory.BUILDING_BLOCKS, Items.POLISHED_GRANITE, Items.GRANITE);
        RecipeProvider.offerStonecuttingRecipe(exporter, RecipeCategory.BUILDING_BLOCKS, Items.POLISHED_DIORITE, Items.DIORITE);
        RecipeProvider.offerStonecuttingRecipe(exporter, RecipeCategory.BUILDING_BLOCKS, Items.POLISHED_ANDESITE, Items.ANDESITE);
        RecipeProvider.offerStonecuttingRecipe(exporter, RecipeCategory.BUILDING_BLOCKS, Items.POLISHED_DEEPSLATE, Items.COBBLED_DEEPSLATE);
        RecipeProvider.offerStonecuttingRecipe(exporter, RecipeCategory.BUILDING_BLOCKS, Items.POLISHED_BLACKSTONE, Items.BLACKSTONE);
        
        // ================= SMELTING OVERRIDES (Ingot -> Nugget) =================
        // Iron (Raw & Ores -> Nugget)
        offerSmeltingOverride(exporter, Items.RAW_IRON, Items.IRON_NUGGET, 0.1f, 200, "iron_ingot_from_smelting_raw_iron");
        offerBlastingOverride(exporter, Items.RAW_IRON, Items.IRON_NUGGET, 0.1f, 100, "iron_ingot_from_blasting_raw_iron");
        offerSmeltingOverride(exporter, Items.IRON_ORE, Items.IRON_NUGGET, 0.1f, 200, "iron_ingot_from_iron_ore");
        offerBlastingOverride(exporter, Items.IRON_ORE, Items.IRON_NUGGET, 0.1f, 100, "iron_ingot_from_blasting_iron_ore");
        offerSmeltingOverride(exporter, Items.DEEPSLATE_IRON_ORE, Items.IRON_NUGGET, 0.1f, 200, "iron_ingot_from_deepslate_iron_ore");
        offerBlastingOverride(exporter, Items.DEEPSLATE_IRON_ORE, Items.IRON_NUGGET, 0.1f, 100, "iron_ingot_from_blasting_deepslate_iron_ore");

        // Gold (Raw & Ores -> Nugget)
        offerSmeltingOverride(exporter, Items.RAW_GOLD, Items.GOLD_NUGGET, 0.1f, 200, "gold_ingot_from_smelting_raw_gold");
        offerBlastingOverride(exporter, Items.RAW_GOLD, Items.GOLD_NUGGET, 0.1f, 100, "gold_ingot_from_blasting_raw_gold");
        offerSmeltingOverride(exporter, Items.GOLD_ORE, Items.GOLD_NUGGET, 0.1f, 200, "gold_ingot_from_gold_ore");
        offerBlastingOverride(exporter, Items.GOLD_ORE, Items.GOLD_NUGGET, 0.1f, 100, "gold_ingot_from_blasting_gold_ore");
        offerSmeltingOverride(exporter, Items.DEEPSLATE_GOLD_ORE, Items.GOLD_NUGGET, 0.1f, 200, "gold_ingot_from_deepslate_gold_ore");
        offerBlastingOverride(exporter, Items.DEEPSLATE_GOLD_ORE, Items.GOLD_NUGGET, 0.1f, 100, "gold_ingot_from_blasting_deepslate_gold_ore");

        // Copper (Raw & Ores -> Mod Copper Nugget)
        offerSmeltingOverride(exporter, Items.RAW_COPPER, HardcoreTreeMod.COPPER_NUGGET, 0.1f, 200, "copper_ingot_from_smelting_raw_copper");
        offerBlastingOverride(exporter, Items.RAW_COPPER, HardcoreTreeMod.COPPER_NUGGET, 0.1f, 100, "copper_ingot_from_blasting_raw_copper");
        offerSmeltingOverride(exporter, Items.COPPER_ORE, HardcoreTreeMod.COPPER_NUGGET, 0.1f, 200, "copper_ingot_from_copper_ore");
        offerBlastingOverride(exporter, Items.COPPER_ORE, HardcoreTreeMod.COPPER_NUGGET, 0.1f, 100, "copper_ingot_from_blasting_copper_ore");
        offerSmeltingOverride(exporter, Items.DEEPSLATE_COPPER_ORE, HardcoreTreeMod.COPPER_NUGGET, 0.1f, 200, "copper_ingot_from_deepslate_copper_ore");
        offerBlastingOverride(exporter, Items.DEEPSLATE_COPPER_ORE, HardcoreTreeMod.COPPER_NUGGET, 0.1f, 100, "copper_ingot_from_blasting_deepslate_copper_ore");

        // ================= BULK SMELTING (9 Ingots -> 1 Block) =================
        // These rely on FurnaceMixin to enforce 9-item consumption
        
        // Iron
        offerSmeltingOverride(exporter, Items.IRON_INGOT, Items.IRON_BLOCK, 1.0f, 300, "iron_block_from_ingots_smelting"); // Slightly longer time
        offerBlastingOverride(exporter, Items.IRON_INGOT, Items.IRON_BLOCK, 1.0f, 150, "iron_block_from_ingots_blasting");

        // Gold
        offerSmeltingOverride(exporter, Items.GOLD_INGOT, Items.GOLD_BLOCK, 1.0f, 300, "gold_block_from_ingots_smelting");
        offerBlastingOverride(exporter, Items.GOLD_INGOT, Items.GOLD_BLOCK, 1.0f, 150, "gold_block_from_ingots_blasting");

        // Copper
        offerSmeltingOverride(exporter, Items.COPPER_INGOT, Items.COPPER_BLOCK, 1.0f, 300, "copper_block_from_ingots_smelting");
        offerBlastingOverride(exporter, Items.COPPER_INGOT, Items.COPPER_BLOCK, 1.0f, 150, "copper_block_from_ingots_blasting");

        // ================= REVERSE BULK SMELTING (1 Block -> 9 Ingots) =================
        // These rely on FurnaceMixin to enforce 8-9 random output
        
        // Iron
        offerSmeltingOverride(exporter, Items.IRON_BLOCK, Items.IRON_INGOT, 1.0f, 300, "iron_ingots_from_block_smelting", 9);
        offerBlastingOverride(exporter, Items.IRON_BLOCK, Items.IRON_INGOT, 1.0f, 150, "iron_ingots_from_block_blasting", 9);

        // Gold
        offerSmeltingOverride(exporter, Items.GOLD_BLOCK, Items.GOLD_INGOT, 1.0f, 300, "gold_ingots_from_block_smelting", 9);
        offerBlastingOverride(exporter, Items.GOLD_BLOCK, Items.GOLD_INGOT, 1.0f, 150, "gold_ingots_from_block_blasting", 9);

        // Copper
        offerSmeltingOverride(exporter, Items.COPPER_BLOCK, Items.COPPER_INGOT, 1.0f, 300, "copper_ingots_from_block_smelting", 9);
        offerBlastingOverride(exporter, Items.COPPER_BLOCK, Items.COPPER_INGOT, 1.0f, 150, "copper_ingots_from_block_blasting", 9);

        // Magma Block -> Magma Cream
        offerSmeltingOverride(exporter, Items.MAGMA_BLOCK, Items.MAGMA_CREAM, 0.5f, 300, "magma_cream_from_magma_block_smelting");
        offerBlastingOverride(exporter, Items.MAGMA_BLOCK, Items.MAGMA_CREAM, 0.5f, 150, "magma_cream_from_magma_block_blasting");

        // ================= SMITHING RECIPES =================
        
        // 1. Ingots from Nuggets (16 Nuggets + 1 Flux)
        offerBatchSmithing(exporter, Ingredient.empty(), Ingredient.ofItems(Items.IRON_NUGGET), Ingredient.fromTag(ModItemTagProvider.FLUXES), Items.IRON_INGOT, 16, 1, "minecraft", "iron_ingot_from_nuggets");
        offerBatchSmithing(exporter, Ingredient.empty(), Ingredient.ofItems(Items.GOLD_NUGGET), Ingredient.fromTag(ModItemTagProvider.FLUXES), Items.GOLD_INGOT, 16, 1, "minecraft", "gold_ingot_from_nuggets");
        offerBatchSmithing(exporter, Ingredient.empty(), Ingredient.ofItems(HardcoreTreeMod.COPPER_NUGGET), Ingredient.fromTag(ModItemTagProvider.FLUXES), Items.COPPER_INGOT, 16, 1, "hardcore_tree_overhaul", "copper_ingot_from_nuggets");
        
        // 2. Armor from Ingots (Leather Armor + X Ingots)
        // Iron Armor
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_HELMET), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.empty(), Items.IRON_HELMET, 7, 0, "minecraft", "iron_helmet_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_CHESTPLATE), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.empty(), Items.IRON_CHESTPLATE, 11, 0, "minecraft", "iron_chestplate_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_LEGGINGS), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.empty(), Items.IRON_LEGGINGS, 9, 0, "minecraft", "iron_leggings_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_BOOTS), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.empty(), Items.IRON_BOOTS, 6, 0, "minecraft", "iron_boots_smithing");

        // Gold Armor (Items.GOLDEN_XXX in vanilla code, not GOLD_XXX)
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_HELMET), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.empty(), Items.GOLDEN_HELMET, 7, 0, "minecraft", "gold_helmet_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_CHESTPLATE), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.empty(), Items.GOLDEN_CHESTPLATE, 11, 0, "minecraft", "gold_chestplate_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_LEGGINGS), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.empty(), Items.GOLDEN_LEGGINGS, 9, 0, "minecraft", "gold_leggings_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.LEATHER_BOOTS), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.empty(), Items.GOLDEN_BOOTS, 6, 0, "minecraft", "gold_boots_smithing");

        // 3. Diamond Armor from Gold Armor (Gold Armor + X Diamonds)
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_HELMET), Ingredient.ofItems(Items.DIAMOND), Ingredient.empty(), Items.DIAMOND_HELMET, 7, 0, "minecraft", "diamond_helmet_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_CHESTPLATE), Ingredient.ofItems(Items.DIAMOND), Ingredient.empty(), Items.DIAMOND_CHESTPLATE, 11, 0, "minecraft", "diamond_chestplate_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_LEGGINGS), Ingredient.ofItems(Items.DIAMOND), Ingredient.empty(), Items.DIAMOND_LEGGINGS, 9, 0, "minecraft", "diamond_leggings_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_BOOTS), Ingredient.ofItems(Items.DIAMOND), Ingredient.empty(), Items.DIAMOND_BOOTS, 6, 0, "minecraft", "diamond_boots_smithing");

        // 4. Tools from Ingots (Wooden Tool + X Ingots + Y Sticks)
        // Iron Tools
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_SWORD), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.ofItems(Items.STICK), Items.IRON_SWORD, 4, 1, "minecraft", "iron_sword_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_PICKAXE), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.ofItems(Items.STICK), Items.IRON_PICKAXE, 5, 3, "minecraft", "iron_pickaxe_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_AXE), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.ofItems(Items.STICK), Items.IRON_AXE, 5, 3, "minecraft", "iron_axe_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_SHOVEL), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.ofItems(Items.STICK), Items.IRON_SHOVEL, 2, 3, "minecraft", "iron_shovel_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_HOE), Ingredient.ofItems(Items.IRON_INGOT), Ingredient.ofItems(Items.STICK), Items.IRON_HOE, 3, 3, "minecraft", "iron_hoe_smithing");

        // Gold Tools (Items.GOLDEN_XXX in vanilla code)
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_SWORD), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.ofItems(Items.STICK), Items.GOLDEN_SWORD, 4, 1, "minecraft", "gold_sword_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_PICKAXE), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.ofItems(Items.STICK), Items.GOLDEN_PICKAXE, 5, 3, "minecraft", "gold_pickaxe_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_AXE), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.ofItems(Items.STICK), Items.GOLDEN_AXE, 5, 3, "minecraft", "gold_axe_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_SHOVEL), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.ofItems(Items.STICK), Items.GOLDEN_SHOVEL, 2, 3, "minecraft", "gold_shovel_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.WOODEN_HOE), Ingredient.ofItems(Items.GOLD_INGOT), Ingredient.ofItems(Items.STICK), Items.GOLDEN_HOE, 3, 3, "minecraft", "gold_hoe_smithing");

        // 5. Diamond Tools from Gold Tools (Gold Tool + X Diamonds + Y Sticks)
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_SWORD), Ingredient.ofItems(Items.DIAMOND), Ingredient.ofItems(Items.STICK), Items.DIAMOND_SWORD, 4, 1, "minecraft", "diamond_sword_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_PICKAXE), Ingredient.ofItems(Items.DIAMOND), Ingredient.ofItems(Items.STICK), Items.DIAMOND_PICKAXE, 5, 3, "minecraft", "diamond_pickaxe_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_AXE), Ingredient.ofItems(Items.DIAMOND), Ingredient.ofItems(Items.STICK), Items.DIAMOND_AXE, 5, 3, "minecraft", "diamond_axe_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_SHOVEL), Ingredient.ofItems(Items.DIAMOND), Ingredient.ofItems(Items.STICK), Items.DIAMOND_SHOVEL, 2, 3, "minecraft", "diamond_shovel_smithing");
        offerBatchSmithing(exporter, Ingredient.ofItems(Items.GOLDEN_HOE), Ingredient.ofItems(Items.DIAMOND), Ingredient.ofItems(Items.STICK), Items.DIAMOND_HOE, 3, 3, "minecraft", "diamond_hoe_smithing");

        // Removed Ingot <-> Nugget decomposition recipes (requested by user)
    }

    private void offerSmeltingOverride(RecipeExporter exporter, Item input, Item output, float experience, int cookingTime, String vanillaId) {
        CookingRecipeJsonBuilder.createSmelting(Ingredient.ofItems(input), RecipeCategory.MISC, output, experience, cookingTime)
                .criterion(FabricRecipeProvider.hasItem(input), FabricRecipeProvider.conditionsFromItem(input))
                .offerTo(exporter, Identifier.of("minecraft", vanillaId));
    }

    private void offerSmeltingOverride(RecipeExporter exporter, Item input, Item output, float experience, int cookingTime, String vanillaId, int count) {
        // Custom smelting builder for count > 1
        // (Handled by manual JSONs)
    }

    private void offerBlastingOverride(RecipeExporter exporter, Item input, Item output, float experience, int cookingTime, String vanillaId) {
        CookingRecipeJsonBuilder.createBlasting(Ingredient.ofItems(input), RecipeCategory.MISC, output, experience, cookingTime)
                .criterion(FabricRecipeProvider.hasItem(input), FabricRecipeProvider.conditionsFromItem(input))
                .offerTo(exporter, Identifier.of("minecraft", vanillaId));
    }
    
    private void offerBlastingOverride(RecipeExporter exporter, Item input, Item output, float experience, int cookingTime, String vanillaId, int count) {
        // Custom blasting builder for count > 1
        // (Handled by manual JSONs)
    }

    private void offerBatchSmithing(RecipeExporter exporter, Ingredient template, Ingredient base, Ingredient addition, Item result, int baseCount, int additionCount, String namespace, String id) {
        Identifier recipeId = Identifier.of(namespace, id);
        exporter.accept(recipeId, new BatchSmithingRecipe(
                template, 
                base, 
                addition, 
                result.getDefaultStack(),
                baseCount,
                additionCount
        ), null);
    }
}
