package com.example.hardcoretree.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Uuids;

import java.util.UUID;

public record SpecialItemData(
    int abnormality, 
    int volatility, 
    int enchantCount, 
    float hueShift, 
    float opacityShift, 
    float brightnessShift,
    float damageMod,
    float durabilityMod,
    float armorMod,
    float enchantabilityMod,
    float miningSpeedMod,
    float attackSpeedMod,
    float volatilityHueMod,
    UUID instanceId
) {
    public static final SpecialItemData DEFAULT = new SpecialItemData(0, 0, 0, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 0.0f, new UUID(0, 0));

    public static final Codec<SpecialItemData> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            Codec.INT.fieldOf("abnormality").forGetter(SpecialItemData::abnormality),
            Codec.INT.fieldOf("volatility").forGetter(SpecialItemData::volatility),
            Codec.INT.fieldOf("enchantCount").forGetter(SpecialItemData::enchantCount),
            Codec.FLOAT.fieldOf("hueShift").forGetter(SpecialItemData::hueShift),
            Codec.FLOAT.fieldOf("opacityShift").forGetter(SpecialItemData::opacityShift),
            Codec.FLOAT.fieldOf("brightnessShift").forGetter(SpecialItemData::brightnessShift),
            Codec.FLOAT.fieldOf("damageMod").forGetter(SpecialItemData::damageMod),
            Codec.FLOAT.fieldOf("durabilityMod").forGetter(SpecialItemData::durabilityMod),
            Codec.FLOAT.fieldOf("armorMod").forGetter(SpecialItemData::armorMod),
            Codec.FLOAT.fieldOf("enchantabilityMod").forGetter(SpecialItemData::enchantabilityMod),
            Codec.FLOAT.fieldOf("miningSpeedMod").forGetter(SpecialItemData::miningSpeedMod),
            Codec.FLOAT.fieldOf("attackSpeedMod").forGetter(SpecialItemData::attackSpeedMod),
            Codec.FLOAT.fieldOf("volatilityHueMod").forGetter(SpecialItemData::volatilityHueMod),
            Uuids.INT_STREAM_CODEC.fieldOf("instanceId").forGetter(SpecialItemData::instanceId)
        ).apply(instance, SpecialItemData::new)
    );

    public static final PacketCodec<RegistryByteBuf, SpecialItemData> PACKET_CODEC = PacketCodec.of(
        (value, buf) -> {
            buf.writeVarInt(value.abnormality);
            buf.writeVarInt(value.volatility);
            buf.writeVarInt(value.enchantCount);
            buf.writeFloat(value.hueShift);
            buf.writeFloat(value.opacityShift);
            buf.writeFloat(value.brightnessShift);
            buf.writeFloat(value.damageMod);
            buf.writeFloat(value.durabilityMod);
            buf.writeFloat(value.armorMod);
            buf.writeFloat(value.enchantabilityMod);
            buf.writeFloat(value.miningSpeedMod);
            buf.writeFloat(value.attackSpeedMod);
            buf.writeFloat(value.volatilityHueMod);
            buf.writeUuid(value.instanceId);
        },
        buf -> new SpecialItemData(
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readFloat(), buf.readFloat(), buf.readFloat(),
            buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
            buf.readUuid()
        )
    );

    public SpecialItemData withEnchantCount(int count) {
        return new SpecialItemData(abnormality, volatility, count, hueShift, opacityShift, brightnessShift, damageMod, durabilityMod, armorMod, enchantabilityMod, miningSpeedMod, attackSpeedMod, volatilityHueMod, instanceId);
    }

    public SpecialItemData withVisuals(float hue, float opacity, float brightness) {
        return new SpecialItemData(abnormality, volatility, enchantCount, hue, opacity, brightness, damageMod, durabilityMod, armorMod, enchantabilityMod, miningSpeedMod, attackSpeedMod, volatilityHueMod, instanceId);
    }
    
    public SpecialItemData withInstanceId(UUID id) {
        return new SpecialItemData(abnormality, volatility, enchantCount, hueShift, opacityShift, brightnessShift, damageMod, durabilityMod, armorMod, enchantabilityMod, miningSpeedMod, attackSpeedMod, volatilityHueMod, id);
    }
}
