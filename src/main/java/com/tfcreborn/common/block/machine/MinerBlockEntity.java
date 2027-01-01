package com.tfcreborn.common.block.machine;

import com.tfcreborn.common.registry.TFCRebornBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MinerBlockEntity extends BlockEntity
{

    private final MinerLogic minerLogic;

    public MinerBlockEntity(BlockPos pos, BlockState state)
    {
        super(TFCRebornBlockEntities.MINER.get(), pos, state);

        MinerBlock block = (MinerBlock) state.getBlock();

        this.minerLogic = new MinerLogic(block.getRadius(), block.getSpeed(), block.getMiningTool());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MinerBlockEntity blockEntity)
    {
        if (!(level instanceof ServerLevel serverLevel))
        {
            return;
        }

        if (!serverLevel.hasNeighborSignal(pos))
        {
            return;
        }

        blockEntity.minerLogic.tick(serverLevel, pos);

        if (serverLevel.getGameTime() % 20 == 0)
        {
            if (blockEntity.minerLogic.isFinished())
            {
                System.out.println("Miner finished at " + pos);
            } else if (blockEntity.minerLogic.isOutputBlocked())
            {
                System.out.println("Miner output blocked at " + pos);
            } else
            {
                System.out.println("Miner is running at " + pos);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag)
    {
        super.saveAdditional(tag);

        tag.put("MinerLogic", minerLogic.save());
    }

    @Override
    public void load(CompoundTag tag)
    {
        super.load(tag);

        if (tag.contains("MinerLogic"))
        {
            minerLogic.load(tag.getCompound("MinerLogic"));
        }
    }
}
