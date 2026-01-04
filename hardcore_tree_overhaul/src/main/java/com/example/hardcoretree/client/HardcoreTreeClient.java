package com.example.hardcoretree.client;

import com.example.hardcoretree.HardcoreTreeMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.ZombieEntityRenderer;

public class HardcoreTreeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(HardcoreTreeMod.REINFORCED_ZOMBIE, ZombieEntityRenderer::new);
    }
}

