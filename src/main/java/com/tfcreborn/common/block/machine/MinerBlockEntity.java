package com.tfcreborn.common.block.machine;

import static com.tfcreborn.common.TFCRebornTags.Items.ORE_DRILLS;

import com.tfcreborn.common.TFCRebornTags;
import com.tfcreborn.common.registry.TFCRebornBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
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
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

public class MinerBlockEntity extends BlockEntity
{

    private final MinerLogic minerLogic;

    private int lastSyncedDepth = -1;

    private boolean autoOutput;
    private boolean soundEnabled = true;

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

    private final ItemStackHandler itemBuffer = new ItemStackHandler(4)
    {
        @Override
        protected void onContentsChanged(int slot)
        {
            MinerBlockEntity.this.setChanged();
        }
    };

    private final ItemStackHandler drillInventory = new ItemStackHandler(1)
    {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack)
        {
            return stack.is(TFCRebornTags.Items.ORE_DRILLS);
        }

        @Override
        public int getSlotLimit(int slot)
        {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot)
        {
            MinerBlockEntity.this.setChanged();
        }
    };

    private final IItemHandler extractionHandler = new IItemHandler()
    {
        @Override
        public int getSlots()
        {
            return itemBuffer.getSlots();
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot)
        {
            return itemBuffer.getStackInSlot(slot);
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate)
        {
            return stack;
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate)
        {
            return itemBuffer.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot)
        {
            return itemBuffer.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack)
        {
            return false;
        }
    };

    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyStorage);

    private LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> steamTank);

    private LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> itemBuffer);

    public MinerBlockEntity(BlockPos pos, BlockState state)
    {
        super(TFCRebornBlockEntities.MINER.get(), pos, state);

        MinerBlock block = (MinerBlock) state.getBlock();

        this.minerLogic = new MinerLogic(block.getRadius(), block.getSpeed(), block.getMiningTool(), itemBuffer, drillInventory);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MinerBlockEntity blockEntity)
    {
        if (!(level instanceof ServerLevel serverLevel))
        {
            return;
        }

        // Auto-output operates independently of redstone and power.
        if (serverLevel.getGameTime() % 5 == 0)
        {
            blockEntity.pushItems(serverLevel, pos);
        }

        // Retraction continues regardless of redstone or available power.
        if (blockEntity.minerLogic.isRetracting())
        {
            blockEntity.updateLitState(serverLevel, pos, true);

            blockEntity.minerLogic.tickRetraction();
            blockEntity.setChanged();

            int currentDepth = blockEntity.getMiningDepth();

            if (currentDepth != blockEntity.lastSyncedDepth)
            {
                blockEntity.lastSyncedDepth = currentDepth;

                BlockState currentState = serverLevel.getBlockState(pos);
                serverLevel.sendBlockUpdated(pos, currentState, currentState, 3);
            }

            return;
        }

        if (!serverLevel.hasNeighborSignal(pos))
        {
            blockEntity.updateLitState(serverLevel, pos, false);

            if (blockEntity.minerLogic.isPipeBlocked())
            {
                blockEntity.minerLogic.resetPipeBlocked();
                blockEntity.setChanged();
            }

            return;
        }

        if (blockEntity.minerLogic.isFinished() || blockEntity.minerLogic.isPipeBlocked())
        {
            blockEntity.updateLitState(serverLevel, pos, false);
            return;
        }

        if (!blockEntity.hasDrill())
        {
            blockEntity.updateLitState(serverLevel, pos, false);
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
            blockEntity.updateLitState(serverLevel, pos, false);
            return;
        }

        blockEntity.minerLogic.tick(serverLevel, pos);
        blockEntity.setChanged();

        boolean active = !blockEntity.minerLogic.isFinished() && !blockEntity.minerLogic.isPipeBlocked() && !blockEntity.minerLogic.isOutputBlocked();

        // Retraction is also considered active.
        if (blockEntity.minerLogic.isRetracting())
        {
            active = true;
        }

        blockEntity.updateLitState(serverLevel, pos, active);

        int currentDepth = blockEntity.getMiningDepth();

        if (currentDepth != blockEntity.lastSyncedDepth)
        {
            blockEntity.lastSyncedDepth = currentDepth;

            BlockState currentState = serverLevel.getBlockState(pos);
            serverLevel.sendBlockUpdated(pos, currentState, currentState, 3);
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

        if (cap == ForgeCapabilities.ITEM_HANDLER)
        {
            return itemCapability.cast();
        }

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
        itemCapability.invalidate();
    }

    @Override
    public void reviveCaps()
    {
        super.reviveCaps();

        energyCapability = LazyOptional.of(() -> energyStorage);
        fluidCapability = LazyOptional.of(() -> steamTank);
        itemCapability = LazyOptional.of(() -> itemBuffer);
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

    public ItemStackHandler getItemBuffer()
    {
        return itemBuffer;
    }

    public ItemStackHandler getDrillInventory()
    {
        return drillInventory;
    }

    public boolean hasDrill()
    {
        ItemStack drill = drillInventory.getStackInSlot(0);

        return !drill.isEmpty() && drill.is(ORE_DRILLS) && drill.isDamageableItem();
    }

    public void toggleSound()
    {
        soundEnabled = !soundEnabled;
        setChanged();

        if (level != null && !level.isClientSide)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public boolean isSoundEnabled()
    {
        return soundEnabled;
    }

    public void toggleAutoOutput()
    {
        autoOutput = !autoOutput;
        setChanged();

        if (level != null && !level.isClientSide)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public boolean isAutoOutput()
    {
        return autoOutput;
    }

    private void pushItems(ServerLevel level, BlockPos pos)
    {
        if (!autoOutput)
        {
            return;
        }

        BlockEntity outputEntity = level.getBlockEntity(pos.above());

        if (outputEntity == null)
        {
            return;
        }

        IItemHandler outputHandler = outputEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElse(null);

        if (outputHandler == null)
        {
            return;
        }

        for (int slot = 0; slot < itemBuffer.getSlots(); slot++)
        {
            ItemStack stored = itemBuffer.getStackInSlot(slot);

            if (stored.isEmpty())
            {
                continue;
            }

            ItemStack remaining = ItemHandlerHelper.insertItemStacked(outputHandler, stored.copy(), false);

            int transferred = stored.getCount() - remaining.getCount();

            if (transferred > 0)
            {
                itemBuffer.extractItem(slot, transferred, false);
            }
        }
    }

    private void updateLitState(ServerLevel level, BlockPos pos, boolean lit)
    {
        BlockState state = level.getBlockState(pos);

        if (state.hasProperty(MinerBlock.LIT) && state.getValue(MinerBlock.LIT) != lit)
        {
            level.setBlock(pos, state.setValue(MinerBlock.LIT, lit), 3);
        }
    }

    public boolean isMiningFinished()
    {
        return minerLogic.isFinished();
    }

    public boolean isMiningRetracting()
    {
        return minerLogic.isRetracting();
    }

    public boolean isMiningPipeBlocked()
    {
        return minerLogic.isPipeBlocked();
    }

    public boolean isOutputBlocked()
    {
        return minerLogic.isOutputBlocked();
    }

    public int getMiningYLevel()
    {
        BlockPos currentPos = minerLogic.getCurrentPos();

        return currentPos != null ? currentPos.getY() : getBlockPos().getY() - 1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag)
    {
        super.saveAdditional(tag);

        tag.put("MinerLogic", minerLogic.save());
        tag.put("Energy", energyStorage.serializeNBT());
        tag.put("Steam", steamTank.writeToNBT(new CompoundTag()));
        tag.put("Inventory", itemBuffer.serializeNBT());
        tag.put("DrillInventory", drillInventory.serializeNBT());
        tag.putBoolean("AutoOutput", autoOutput);
        tag.putBoolean("SoundEnabled", soundEnabled);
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
        if (tag.contains("Inventory"))
        {
            itemBuffer.deserializeNBT(tag.getCompound("Inventory"));
        }
        if (tag.contains("DrillInventory"))
        {
            drillInventory.deserializeNBT(tag.getCompound("DrillInventory"));
        }
        if (tag.contains("AutoOutput"))
        {
            autoOutput = tag.getBoolean("AutoOutput");
        }
        soundEnabled = !tag.contains("SoundEnabled") || tag.getBoolean("SoundEnabled");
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
