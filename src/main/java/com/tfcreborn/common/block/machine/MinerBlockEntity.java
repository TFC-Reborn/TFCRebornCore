package com.tfcreborn.common.block.machine;

import com.tfcreborn.common.registry.TFCRebornBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

public class MinerBlockEntity extends BlockEntity
{

    private final MinerLogic minerLogic;

    private final FluidTank steamTank = new FluidTank(8_000);

    private final EnergyStorage energyStorage = new EnergyStorage(100_000, 1_000, 1_000)
    {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate)
        {
            int received = super.receiveEnergy(maxReceive, simulate);

            if (received > 0 && !simulate)
            {
                MinerBlockEntity.this.setChanged();
            }

            return received;
        }
    };

    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyStorage);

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

        if (serverLevel.getGameTime() % 20 == 0)
        {
            System.out.println(
                    "Miner: " + pos +
                            " | Block: " + state.getBlock() +
                            " | Redstone: " + serverLevel.hasNeighborSignal(pos) +
                            " | Energy: " + blockEntity.energyStorage.getEnergyStored() +
                            " | Finished: " + blockEntity.minerLogic.isFinished() +
                            " | Output blocked: " + blockEntity.minerLogic.isOutputBlocked() +
                            " | Scan position: " + blockEntity.minerLogic.getCurrentPos()
            );
        }

        if (!serverLevel.hasNeighborSignal(pos))
        {
            return;
        }

        if (blockEntity.minerLogic.isFinished())
        {
            return;
        }

        MinerBlock block = (MinerBlock) state.getBlock();

        if (!blockEntity.consumeEnergy(block.getPowerConsumption()))
        {
            return;
        }

        blockEntity.minerLogic.tick(serverLevel, pos);
        blockEntity.setChanged();
    }

    private boolean consumeEnergy(int amount)
    {
        if (amount <= 0)
        {
            return true;
        }

        if (energyStorage.getEnergyStored() < amount)
        {
            return false;
        }

        if (energyStorage.extractEnergy(amount, true) < amount)
        {
            return false;
        }

        energyStorage.extractEnergy(amount, false);
        setChanged();

        return true;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side)
    {
        if (cap == ForgeCapabilities.ENERGY && side != Direction.UP)
        {
            return energyCapability.cast();
        }

        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps()
    {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    public void reviveCaps()
    {
        super.reviveCaps();
        energyCapability = LazyOptional.of(() -> energyStorage);
    }

    @Override
    protected void saveAdditional(CompoundTag tag)
    {
        super.saveAdditional(tag);

        tag.put("MinerLogic", minerLogic.save());
        tag.put("Energy", energyStorage.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag)
    {
        super.load(tag);

        if (tag.contains("MinerLogic"))
        {
            minerLogic.load(tag.getCompound("MinerLogic"));
        }
        if (tag.contains("Energy"))
        {
            energyStorage.deserializeNBT(tag.get("Energy"));
        }
    }
}
