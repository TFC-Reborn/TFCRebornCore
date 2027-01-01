package com.tfcreborn.client.sound;

import blusunrize.immersiveengineering.common.util.IESounds;
import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class MinerRunningSound extends AbstractTickableSoundInstance
{
    private final BlockPos pos;
    private final Level level;

    public MinerRunningSound(Level level, BlockPos pos)
    {
        super(IESounds.oreConveyor.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());

        this.level = level;
        this.pos = pos;

        this.looping = true;
        this.delay = 0;
        this.volume = 0.2F;
        this.pitch = 1.0F;

        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
    }

    @Override
    public void tick()
    {
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof MinerBlock) || !state.getValue(MinerBlock.LIT) || !(level.getBlockEntity(pos) instanceof MinerBlockEntity miner)
                || !miner.isSoundEnabled())
        {
            stop();
            return;
        }
    }
}
