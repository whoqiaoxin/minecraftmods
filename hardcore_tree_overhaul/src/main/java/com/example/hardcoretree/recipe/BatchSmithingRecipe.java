package com.example.hardcoretree.recipe;

import com.example.hardcoretree.HardcoreTreeMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SmithingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;

public class BatchSmithingRecipe implements SmithingRecipe {
    final Ingredient template;
    final Ingredient base;
    final Ingredient addition;
    final ItemStack result;
    final int baseCount;
    final int additionCount;

    public BatchSmithingRecipe(Ingredient template, Ingredient base, Ingredient addition, ItemStack result, int baseCount, int additionCount) {
        this.template = template;
        this.base = base;
        this.addition = addition;
        this.result = result;
        this.baseCount = baseCount;
        this.additionCount = additionCount;
    }

    public int getBaseCount() {
        return baseCount;
    }

    public int getAdditionCount() {
        return additionCount;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, World world) {
        // Debug logging
        // HardcoreTreeMod.LOGGER.info("Checking BatchSmithingRecipe for {}", result.getItem().getName().getString());
        // HardcoreTreeMod.LOGGER.info("Input: Template={}, Base={}, Addition={}", input.template(), input.base(), input.addition());

        // Template Check (Slot 0)
        if (!this.template.isEmpty()) {
            if (!this.template.test(input.template())) {
                // HardcoreTreeMod.LOGGER.info("Template mismatch");
                return false;
            }
        }
        
        // Base Check (Slot 1)
        ItemStack baseStack = input.base();
        if (!this.base.test(baseStack)) {
            // HardcoreTreeMod.LOGGER.info("Base mismatch");
            return false;
        }
        if (baseStack.getCount() < this.baseCount) {
            // HardcoreTreeMod.LOGGER.info("Base count insufficient: {} < {}", baseStack.getCount(), this.baseCount);
            return false;
        }

        // Addition Check (Slot 2)
        ItemStack additionStack = input.addition();
        if (!this.addition.isEmpty()) {
            if (!this.addition.test(additionStack)) {
                // HardcoreTreeMod.LOGGER.info("Addition mismatch");
                return false;
            }
            if (additionStack.getCount() < this.additionCount) {
                // HardcoreTreeMod.LOGGER.info("Addition count insufficient: {} < {}", additionStack.getCount(), this.additionCount);
                return false;
            }
        } else {
             if (!additionStack.isEmpty()) {
                 // HardcoreTreeMod.LOGGER.info("Addition not empty but required empty");
                 return false;
             }
        }

        // HardcoreTreeMod.LOGGER.info("MATCH!");
        return true;
    }
    
    @Override
    public RecipeType<?> getType() {
        return RecipeType.SMITHING;
    }

    @Override
    public ItemStack craft(SmithingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return this.result.copy();
    }

    @Override
    public ItemStack getResult(RegistryWrapper.WrapperLookup lookup) {
        return this.result;
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true; 
    }

    @Override
    public boolean testTemplate(ItemStack stack) {
        return this.template.test(stack);
    }

    @Override
    public boolean testBase(ItemStack stack) {
        return this.base.test(stack);
    }

    @Override
    public boolean testAddition(ItemStack stack) {
        return this.addition.test(stack);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    public static class Serializer implements RecipeSerializer<BatchSmithingRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final MapCodec<BatchSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.DISALLOW_EMPTY_CODEC.optionalFieldOf("template", Ingredient.empty()).forGetter(recipe -> recipe.template),
                Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
                Ingredient.DISALLOW_EMPTY_CODEC.optionalFieldOf("addition", Ingredient.empty()).forGetter(recipe -> recipe.addition),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                Codec.INT.optionalFieldOf("base_count", 16).forGetter(recipe -> recipe.baseCount),
                Codec.INT.optionalFieldOf("addition_count", 1).forGetter(recipe -> recipe.additionCount)
        ).apply(instance, BatchSmithingRecipe::new));

        public static final PacketCodec<RegistryByteBuf, BatchSmithingRecipe> PACKET_CODEC = PacketCodec.ofStatic(
                Serializer::write,
                Serializer::read
        );

        @Override
        public MapCodec<BatchSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, BatchSmithingRecipe> packetCodec() {
            return PACKET_CODEC;
        }

        private static BatchSmithingRecipe read(RegistryByteBuf buf) {
            Ingredient template = Ingredient.PACKET_CODEC.decode(buf);
            Ingredient base = Ingredient.PACKET_CODEC.decode(buf);
            Ingredient addition = Ingredient.PACKET_CODEC.decode(buf);
            ItemStack result = ItemStack.PACKET_CODEC.decode(buf);
            int baseCount = PacketCodecs.VAR_INT.decode(buf);
            int additionCount = PacketCodecs.VAR_INT.decode(buf);
            return new BatchSmithingRecipe(template, base, addition, result, baseCount, additionCount);
        }

        private static void write(RegistryByteBuf buf, BatchSmithingRecipe recipe) {
            Ingredient.PACKET_CODEC.encode(buf, recipe.template);
            Ingredient.PACKET_CODEC.encode(buf, recipe.base);
            Ingredient.PACKET_CODEC.encode(buf, recipe.addition);
            ItemStack.PACKET_CODEC.encode(buf, recipe.result);
            PacketCodecs.VAR_INT.encode(buf, recipe.baseCount);
            PacketCodecs.VAR_INT.encode(buf, recipe.additionCount);
        }
    }
}
