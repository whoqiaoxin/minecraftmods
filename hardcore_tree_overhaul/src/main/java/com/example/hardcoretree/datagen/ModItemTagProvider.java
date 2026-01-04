package com.example.hardcoretree.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends FabricTagProvider.ItemTagProvider {
    public ModItemTagProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> completableFuture) {
        super(output, completableFuture);
    }

    public static final TagKey<Item> SLIME_BALLS_OR_STRING = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "slime_balls_or_string"));
    public static final TagKey<Item> SMOOTH_STONE_VARIANTS = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "smooth_stone_variants"));
    public static final TagKey<Item> STRIPPED_LOGS = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "stripped_logs"));
    public static final TagKey<Item> FLUXES = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "fluxes"));

    @Override
    protected void configure(RegistryWrapper.WrapperLookup arg) {
        getOrCreateTagBuilder(SLIME_BALLS_OR_STRING)
                .add(Items.SLIME_BALL)
                .add(Items.STRING);
                
        getOrCreateTagBuilder(SMOOTH_STONE_VARIANTS)
                .add(Items.SMOOTH_STONE)
                .add(Items.POLISHED_GRANITE)
                .add(Items.POLISHED_DIORITE)
                .add(Items.POLISHED_ANDESITE)
                .add(Items.POLISHED_DEEPSLATE)
                .add(Items.POLISHED_BLACKSTONE)
                .add(Items.POLISHED_TUFF) 
                .add(Items.POLISHED_BASALT) 
                .add(Items.PRISMARINE) 
                .add(Items.DARK_PRISMARINE);

        getOrCreateTagBuilder(STRIPPED_LOGS)
                .add(Items.STRIPPED_OAK_LOG)
                .add(Items.STRIPPED_SPRUCE_LOG)
                .add(Items.STRIPPED_BIRCH_LOG)
                .add(Items.STRIPPED_JUNGLE_LOG)
                .add(Items.STRIPPED_ACACIA_LOG)
                .add(Items.STRIPPED_DARK_OAK_LOG)
                .add(Items.STRIPPED_MANGROVE_LOG)
                .add(Items.STRIPPED_CHERRY_LOG)
                .add(Items.STRIPPED_CRIMSON_HYPHAE)
                .add(Items.STRIPPED_WARPED_HYPHAE)
                .add(Items.STRIPPED_BAMBOO_BLOCK); 
                
        getOrCreateTagBuilder(FLUXES)
                .add(Items.SUGAR)
                .add(Items.GUNPOWDER)
                .add(Items.REDSTONE)
                .add(Items.QUARTZ)
                .add(Items.TUFF);
    }
}
