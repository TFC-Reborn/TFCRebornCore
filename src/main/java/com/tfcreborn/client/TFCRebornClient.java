package com.tfcreborn.client;

import com.tfcreborn.TFCRebornCore;
import com.tfcreborn.client.render.blockentity.MinerBlockEntityRenderer;
import com.tfcreborn.common.registry.TFCRebornBlockEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = TFCRebornCore.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public class TFCRebornClient
{

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(TFCRebornBlockEntities.MINER.get(), MinerBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event)
    {
        event.register(new ResourceLocation(TFCRebornCore.MOD_ID, "block/steam_mining_pipe"));
        event.register(new ResourceLocation(TFCRebornCore.MOD_ID, "block/electric_mining_pipe"));
        event.register(new ResourceLocation(TFCRebornCore.MOD_ID, "block/advanced_mining_pipe"));
        event.register(new ResourceLocation(TFCRebornCore.MOD_ID, "block/elite_mining_pipe"));
    }
}
