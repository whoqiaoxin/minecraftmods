package com.example.hardcoretree;

import com.example.hardcoretree.entity.ReinforcedZombieEntity;
import com.example.hardcoretree.event.BlockBreakHandler;
import com.example.hardcoretree.event.BlockInteractionHandler;
import com.example.hardcoretree.item.EliteSpawnEggItem;
import com.example.hardcoretree.recipe.BatchSmithingRecipe;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HardcoreTreeMod implements ModInitializer {
    public static final String MOD_ID = "hardcore_tree_overhaul";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Item COPPER_NUGGET = new Item(new Item.Settings());

    // Define EntityType (Registered in onInitialize)
    public static final EntityType<ReinforcedZombieEntity> REINFORCED_ZOMBIE = EntityType.Builder.create(ReinforcedZombieEntity::new, SpawnGroup.MONSTER)
            .dimensions(0.6f, 1.95f)
            .build(); 

    // Define Spawn Egg
    public static final Item REINFORCED_ZOMBIE_SPAWN_EGG = new SpawnEggItem(REINFORCED_ZOMBIE, 0x445522, 0x99AA77, new Item.Settings());
    
    // Elite Spawn Egg (Custom Item)
    public static final Item ELITE_ZOMBIE_SPAWN_EGG = new EliteSpawnEggItem(new Item.Settings());

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Hardcore Tree Overhaul");
        
        // Register EntityType FIRST
        Registry.register(Registries.ENTITY_TYPE, Identifier.of(MOD_ID, "reinforced_zombie"), REINFORCED_ZOMBIE);

        // Register Items
        Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "copper_nugget"), COPPER_NUGGET);
        Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "reinforced_zombie_spawn_egg"), REINFORCED_ZOMBIE_SPAWN_EGG);
        Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "elite_zombie_spawn_egg"), ELITE_ZOMBIE_SPAWN_EGG);

        // Add to Ingredients Tab
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(content -> {
            content.add(COPPER_NUGGET);
        });
        
        // Add Spawn Egg to Spawn Eggs Tab
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(content -> {
            content.add(REINFORCED_ZOMBIE_SPAWN_EGG);
            content.add(ELITE_ZOMBIE_SPAWN_EGG);
        });

        // Register Recipe Serializers
        Registry.register(Registries.RECIPE_SERIALIZER, Identifier.of(MOD_ID, "batch_smithing"), BatchSmithingRecipe.Serializer.INSTANCE);

        // Register Entity Attributes
        FabricDefaultAttributeRegistry.register(REINFORCED_ZOMBIE, ReinforcedZombieEntity.createReinforcedZombieAttributes());

        BlockBreakHandler.register();
        BlockInteractionHandler.register();
    }
}
