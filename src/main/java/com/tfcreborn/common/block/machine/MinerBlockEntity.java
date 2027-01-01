package com.tfcreborn.common.block.machine;

import com.tfcreborn.common.TFCRebornTags;
import com.tfcreborn.common.registry.TFCRebornBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

public class MinerBlockEntity extends BlockEntity
{

    private final MinerLogic minerLogic;

    private int lastSyncedDepth = -1;

    private final FluidTank steamTank = new FluidTank(8_000, stack -> stack.getFluid().builtInRegistryHolder().is(TFCRebornTags.Fluids.STEAM))
    {
        @Override
        protected void onContentsChanged()
        {
            MinerBlockEntity.this.setChanged();
        }
    };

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

    private LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> steamTank);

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

        // Retraction continues regardless of redstone or available power.
        if (blockEntity.minerLogic.isRetracting())
        {
            blockEntity.minerLogic.tickRetraction();
            blockEntity.setChanged();

            serverLevel.sendBlockUpdated(pos, state, state, 3);
            return;
        }

        if (!serverLevel.hasNeighborSignal(pos))
        {
            if (blockEntity.minerLogic.isPipeBlocked())
            {
                blockEntity.minerLogic.resetPipeBlocked();
                blockEntity.setChanged();
            }

            return;
        }

        if (blockEntity.minerLogic.isFinished() || blockEntity.minerLogic.isPipeBlocked())
        {
            return;
        }

        MinerBlock block = (MinerBlock) state.getBlock();

        boolean hasPower;

        if (block.getPowerType() == MinerPowerType.STEAM)
        {
            hasPower = blockEntity.consumeSteam(block.getPowerConsumption());
        } else
        {
            hasPower = blockEntity.consumeEnergy(block.getPowerConsumption());
        }

        if (!hasPower)
        {
            return;
        }

        blockEntity.minerLogic.tick(serverLevel, pos);
        blockEntity.setChanged();

        int currentDepth = blockEntity.getMiningDepth();

        if (currentDepth != blockEntity.lastSyncedDepth)
        {
            blockEntity.lastSyncedDepth = currentDepth;

            serverLevel.sendBlockUpdated(pos, state, state, 3);
        }
    }

    private boolean consumeSteam(int amount)
    {
        if (amount <= 0)
        {
            return true;
        }

        if (steamTank.getFluidAmount() <= amount)
        {
            return false;
        }

        steamTank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        setChanged();

        return true;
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
        MinerBlock block = (MinerBlock) getBlockState().getBlock();

        if (block.getPowerType() == MinerPowerType.STEAM)
        {
            if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.UP)
            {
                return fluidCapability.cast();
            }
        } else if (block.getPowerType() == MinerPowerType.FE)
        {
            if (cap == ForgeCapabilities.ENERGY && side != Direction.UP)
            {
                return energyCapability.cast();
            }
        }

        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps()
    {
        super.invalidateCaps();

        energyCapability.invalidate();
        fluidCapability.invalidate();
    }

    @Override
    public void reviveCaps()
    {
        super.reviveCaps();

        energyCapability = LazyOptional.of(() -> energyStorage);
        fluidCapability = LazyOptional.of(() -> steamTank);
    }

    @Override
    public AABB getRenderBoundingBox()
    {
        BlockPos pos = getBlockPos();

        int depth = getMiningDepth();

        return new AABB(pos.getX(), pos.getY() - depth, pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }

    public int getMiningDepth()
    {
        if (minerLogic.isFinished())
        {
            return 0;
        }

        if (minerLogic.isRetracting())
        {
            return minerLogic.getRetractionDepth();
        }

        int lastClearedY = minerLogic.getLastClearedY();

        if (lastClearedY == Integer.MAX_VALUE)
        {
            return 0;
        }

        return Math.max(0, getBlockPos().getY() - lastClearedY);
    }

    public boolean isRetracting()
    {
        return minerLogic.isRetracting();
    }

    public int getRetractionDepth()
    {
        return minerLogic.getRetractionDepth();
    }

    @Override
    protected void saveAdditional(CompoundTag tag)
    {
        super.saveAdditional(tag);

        tag.put("MinerLogic", minerLogic.save());
        tag.put("Energy", energyStorage.serializeNBT());
        tag.put("Steam", steamTank.writeToNBT(new CompoundTag()));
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
        if (tag.contains("Steam"))
        {
            steamTank.readFromNBT(tag.getCompound("Steam"));
        }
    }

    @Override
    public CompoundTag getUpdateTag()
    {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt)
    {
        if (pkt.getTag() != null)
        {
            load(pkt.getTag());
        }
    }
}
