package com.tfcreborn.client.render.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tfcreborn.TFCRebornCore;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.data.ModelData;

public class MinerBlockEntityRenderer implements BlockEntityRenderer<MinerBlockEntity>
{

    private static final ResourceLocation PIPE_MODEL = new ResourceLocation(TFCRebornCore.MOD_ID, "block/mining_pipe");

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

        BakedModel model = Minecraft.getInstance().getModelManager().getModel(PIPE_MODEL);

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

    @Override
    public boolean shouldRenderOffScreen(MinerBlockEntity blockEntity)
    {
        return true;
    }
}
