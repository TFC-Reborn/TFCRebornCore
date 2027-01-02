package com.tfcreborn.compat.jade;

import com.tfcreborn.TFCRebornCore;
import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum MinerJadeProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor>
{
    INSTANCE;

    @Override
    public ResourceLocation getUid()
    {
        return new ResourceLocation(TFCRebornCore.MOD_ID, "miner_status");
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor)
    {
        if (accessor.getBlockEntity() instanceof MinerBlockEntity miner)
        {
            data.putBoolean("HasDrill", miner.hasDrill());
            data.putBoolean("Finished", miner.isMiningFinished());
            data.putBoolean("Retracting", miner.isMiningRetracting());
            data.putBoolean("PipeBlocked", miner.isMiningPipeBlocked());
            data.putBoolean("OutputBlocked", miner.isOutputBlocked());
            data.putBoolean("Active", accessor.getBlockState().getValue(MinerBlock.LIT));
            data.putInt("MiningY", miner.getMiningYLevel());
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config)
    {
        CompoundTag data = accessor.getServerData();

        if (!data.contains("HasDrill"))
        {
            return;
        }

        if (data.getBoolean("Finished"))
        {
            tooltip.add(Component.translatable("jade.tfcreborn.mining_finished").withStyle(ChatFormatting.GREEN));
            return;
        }

        if (data.getBoolean("Retracting"))
        {
            tooltip.add(Component.translatable("jade.tfcreborn.retracting").withStyle(ChatFormatting.YELLOW));
            return;
        }

        if (!data.getBoolean("HasDrill"))
        {
            tooltip.add(Component.translatable("jade.tfcreborn.drill_missing").withStyle(ChatFormatting.RED));
            return;
        }

        if (data.getBoolean("PipeBlocked"))
        {
            tooltip.add(Component.translatable("jade.tfcreborn.pipe_blocked").withStyle(ChatFormatting.RED));
            return;
        }

        if (data.getBoolean("OutputBlocked"))
        {
            tooltip.add(Component.translatable("jade.tfcreborn.output_blocked").withStyle(ChatFormatting.RED));
            return;
        }

        boolean active = data.getBoolean("Active");

        // Display installed drill status.
        tooltip.add(Component.translatable("jade.tfcreborn.drill_installed").withStyle(ChatFormatting.GREEN));

        // Display the miner's operating status.
        tooltip.add(Component.translatable(active ? "jade.tfcreborn.drill_active" : "jade.tfcreborn.drill_disabled")
                .withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED));

        // Only display mining depth while operating.
        if (active)
        {
            tooltip.add(Component.translatable("jade.tfcreborn.mining_level", data.getInt("MiningY")).withStyle(ChatFormatting.GRAY));
        }
    }
}
