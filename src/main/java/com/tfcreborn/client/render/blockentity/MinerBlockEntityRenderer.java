package com.tfcreborn.client.render.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tfcreborn.TFCRebornCore;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import com.tfcreborn.common.registry.TFCRebornBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.data.ModelData;

public class MinerBlockEntityRenderer implements BlockEntityRenderer<MinerBlockEntity>
{
    private static final ResourceLocation STEAM_PIPE_MODEL = new ResourceLocation(TFCRebornCore.MOD_ID, "block/steam_mining_pipe");
    private static final ResourceLocation ELECTRIC_PIPE_MODEL = new ResourceLocation(TFCRebornCore.MOD_ID, "block/electric_mining_pipe");
    private static final ResourceLocation ADVANCED_PIPE_MODEL = new ResourceLocation(TFCRebornCore.MOD_ID, "block/advanced_mining_pipe");
    private static final ResourceLocation ELITE_PIPE_MODEL = new ResourceLocation(TFCRebornCore.MOD_ID, "block/elite_mining_pipe");

    public MinerBlockEntityRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    @Override
    public void render(MinerBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay)
    {
        if (blockEntity.getLevel() == null)
        {
            return;
        }

        Block block = blockEntity.getBlockState().getBlock();

        ResourceLocation pipeModel;

        if (block == TFCRebornBlocks.STEAM_ORE_MINER.get())
        {
            pipeModel = STEAM_PIPE_MODEL;
        } else if (block == TFCRebornBlocks.ELECTRIC_ORE_MINER.get())
        {
            pipeModel = ELECTRIC_PIPE_MODEL;
        } else if (block == TFCRebornBlocks.ADVANCED_ELECTRIC_ORE_MINER.get())
        {
            pipeModel = ADVANCED_PIPE_MODEL;
        } else if (block == TFCRebornBlocks.ELITE_ELECTRIC_ORE_MINER.get())
        {
            pipeModel = ELITE_PIPE_MODEL;
        } else
        {
            return;
        }

        BakedModel model = Minecraft.getInstance().getModelManager().getModel(pipeModel);

        int pipeLength = blockEntity.getMiningDepth();

        pipeLength = Math.min(pipeLength, blockEntity.getBlockPos().getY() - blockEntity.getLevel().getMinBuildHeight());

        poseStack.pushPose();

        for (int i = 1; i <= pipeLength; i++)
        {
            poseStack.pushPose();

            poseStack.translate(0, -i, 0);

            BlockPos pipePos = blockEntity.getBlockPos().below(i);

            int pipeLight = LevelRenderer.getLightColor(blockEntity.getLevel(), pipePos);

            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poseStack.last(), bufferSource.getBuffer(RenderType.solid()), null, model,
                    1.0F, 1.0F, 1.0F, pipeLight, packedOverlay, ModelData.EMPTY, RenderType.solid());

            poseStack.popPose();
        }

        poseStack.popPose();
    }
}
