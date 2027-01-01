package com.tfcreborn.common.block.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class MinerLogic
{

    private static final int SCAN_LIMIT = 64;

    private final int radius;
    private final int speed;
    private final ItemStack miningTool;

    private BlockPos currentPos;
    private int progress;
    private boolean finished;
    private boolean outputBlocked;
    private boolean pipeBlocked;
    private boolean retracting;
    private int retractionDepth;
    private int retractionProgress;
    private int lastClearedY = Integer.MAX_VALUE;

    public MinerLogic(int radius, int speed, ItemStack miningTool)
    {
        this.radius = radius;
        this.speed = speed;
        this.miningTool = miningTool.copy();
    }

    public void tick(ServerLevel level, BlockPos machinePos)
    {
        if (finished || pipeBlocked || retracting)
        {
            return;
        }

        BlockPos outputPos = machinePos.above();

        if (!canOutput(level, outputPos))
        {
            outputBlocked = true;
            return;
        }

        if (currentPos == null)
        {
            currentPos = machinePos.offset(-radius, -1, -radius);
        }

        if (currentPos.getY() < level.getMinBuildHeight())
        {
            startRetraction(machinePos);
            return;
        }

        if (!level.hasChunkAt(currentPos))
        {
            return;
        }

        // Clear one central block when entering a new Y-level.
        if (currentPos.getY() != lastClearedY)
        {
            if (!clearMiningPipe(level, machinePos))
            {
                return;
            }

            lastClearedY = currentPos.getY();
        }

        BlockState currentState = level.getBlockState(currentPos);

        if (currentState.is(Tags.Blocks.ORES) && canMineBlock(currentState))
        {
            if (progress < speed)
            {
                progress++;
            }

            if (progress >= speed)
            {
                if (mineBlock(level, machinePos, currentPos, currentState))
                {
                    progress = 0;
                    outputBlocked = false;
                    advancePosition(machinePos);
                } else
                {
                    outputBlocked = true;
                }
            }

            return;
        }

        progress = 0;
        outputBlocked = false;

        int scanned = 0;

        while (scanned < SCAN_LIMIT && !finished)
        {
            if (currentPos.getY() < level.getMinBuildHeight())
            {
                startRetraction(machinePos);
                return;
            }

            if (!level.hasChunkAt(currentPos))
            {
                return;
            }

            BlockState state = level.getBlockState(currentPos);

            if (state.is(Tags.Blocks.ORES) && canMineBlock(state))
            {
                break;
            }

            int previousY = currentPos.getY();

            advancePosition(machinePos);
            scanned++;

            // Stop scanning when moving to the next layer.
            if (currentPos.getY() != previousY)
            {
                break;
            }
        }
    }

    private boolean canMineBlock(BlockState state)
    {
        return miningTool.isCorrectToolForDrops(state);
    }

    private boolean clearMiningPipe(ServerLevel level, BlockPos machinePos)
    {
        BlockPos pipePos = new BlockPos(machinePos.getX(), currentPos.getY(), machinePos.getZ());

        if (!level.hasChunkAt(pipePos))
        {
            return false;
        }

        BlockState state = level.getBlockState(pipePos);

        if (state.isAir())
        {
            return true;
        }

        // Bedrock triggers permanent completion after retraction.
        if (state.is(Blocks.BEDROCK))
        {
            startRetraction(machinePos);
            return false;
        }

        // Other unmineable blocks stop the miner until reset.
        if (state.getDestroySpeed(level, pipePos) < 0)
        {
            pipeBlocked = true;
            return false;
        }

        if (state.requiresCorrectToolForDrops() && !canMineBlock(state))
        {
            pipeBlocked = true;
            return false;
        }

        if (!mineBlock(level, machinePos, pipePos, state))
        {
            outputBlocked = true;
            return false;
        }

        outputBlocked = false;

        return true;
    }

    private boolean canOutput(ServerLevel level, BlockPos outputPos)
    {
        if (!level.hasChunkAt(outputPos))
        {
            return false;
        }

        if (level.getBlockState(outputPos).isAir() || !level.getFluidState(outputPos).isEmpty())
        {
            return true;
        }

        BlockEntity blockEntity = level.getBlockEntity(outputPos);

        return blockEntity != null && blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).isPresent();
    }

    private boolean mineBlock(ServerLevel level, BlockPos machinePos, BlockPos pos, BlockState state)
    {
        LootParams.Builder builder = new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).withParameter(LootContextParams.TOOL, miningTool.copy())
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos));

        List<ItemStack> drops = state.getDrops(builder);

        BlockPos outputPos = machinePos.above();

        if (!canAcceptDrops(level, outputPos, drops))
        {
            return false;
        }

        if (!level.destroyBlock(pos, false))
        {
            return false;
        }

        outputDrops(level, outputPos, drops);

        return true;
    }

    private boolean canAcceptDrops(ServerLevel level, BlockPos outputPos, List<ItemStack> drops)
    {
        if (level.getBlockState(outputPos).isAir() || !level.getFluidState(outputPos).isEmpty())
        {
            return true;
        }

        BlockEntity blockEntity = level.getBlockEntity(outputPos);

        if (blockEntity == null)
        {
            return false;
        }

        IItemHandler handler = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElse(null);

        if (handler == null)
        {
            return false;
        }

        List<ItemStack> reserved = new ArrayList<>();

        for (int slot = 0; slot < handler.getSlots(); slot++)
        {
            reserved.add(handler.getStackInSlot(slot).copy());
        }

        for (ItemStack drop : drops)
        {
            ItemStack remaining = drop.copy();

            for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++)
            {
                ItemStack existing = reserved.get(slot);

                if (!existing.isEmpty() && !ItemHandlerHelper.canItemStacksStack(existing, remaining))
                {
                    continue;
                }

                ItemStack simulated = handler.insertItem(slot, remaining.copy(), true);

                int allowed = remaining.getCount() - simulated.getCount();

                if (existing.isEmpty())
                {
                    allowed = Math.min(allowed, Math.min(handler.getSlotLimit(slot), remaining.getMaxStackSize()));
                } else
                {
                    allowed = Math.min(allowed, Math.min(handler.getSlotLimit(slot), existing.getMaxStackSize()) - existing.getCount());
                }

                if (allowed <= 0)
                {
                    continue;
                }

                if (existing.isEmpty())
                {
                    ItemStack inserted = remaining.copy();
                    inserted.setCount(allowed);
                    reserved.set(slot, inserted);
                } else
                {
                    existing.grow(allowed);
                }

                remaining.shrink(allowed);
            }

            if (!remaining.isEmpty())
            {
                return false;
            }
        }

        return true;
    }

    private void outputDrops(ServerLevel level, BlockPos outputPos, List<ItemStack> drops)
    {
        if (level.getBlockState(outputPos).isAir() || !level.getFluidState(outputPos).isEmpty())
        {
            for (ItemStack drop : drops)
            {
                ejectItem(level, outputPos, drop);
            }

            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(outputPos);

        if (blockEntity == null)
        {
            return;
        }

        IItemHandler handler = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElse(null);

        if (handler == null)
        {
            return;
        }

        for (ItemStack drop : drops)
        {
            ItemStack remaining = ItemHandlerHelper.insertItemStacked(handler, drop.copy(), false);

            if (!remaining.isEmpty())
            {
                ejectItem(level, outputPos, remaining);
            }
        }
    }

    private void ejectItem(ServerLevel level, BlockPos outputPos, ItemStack stack)
    {
        if (stack.isEmpty())
        {
            return;
        }

        ItemEntity itemEntity = new ItemEntity(level, outputPos.getX() + 0.5, outputPos.getY() + 0.5, outputPos.getZ() + 0.5, stack.copy());

        itemEntity.setDeltaMovement(0, 0.15, 0);

        level.addFreshEntity(itemEntity);
    }

    private void advancePosition(BlockPos machinePos)
    {
        int minX = machinePos.getX() - radius;
        int maxX = machinePos.getX() + radius;

        int minZ = machinePos.getZ() - radius;
        int maxZ = machinePos.getZ() + radius;

        int x = currentPos.getX();
        int y = currentPos.getY();
        int z = currentPos.getZ();

        if (x < maxX)
        {
            x++;
        } else
        {
            x = minX;

            if (z < maxZ)
            {
                z++;
            } else
            {
                z = minZ;
                y--;
            }
        }

        currentPos = new BlockPos(x, y, z);
    }

    private void startRetraction(BlockPos machinePos)
    {
        if (retracting || finished)
        {
            return;
        }

        retracting = true;

        if (lastClearedY == Integer.MAX_VALUE)
        {
            retractionDepth = 0;
        } else
        {
            retractionDepth = Math.max(0, machinePos.getY() - lastClearedY);
        }
    }

    public void tickRetraction()
    {
        if (!retracting)
        {
            return;
        }

        retractionProgress++;

        if (retractionProgress >= 10)
        {
            retractionProgress = 0;

            if (retractionDepth > 0)
            {
                retractionDepth--;
            }

            if (retractionDepth <= 0)
            {
                retractionDepth = 0;
                retracting = false;
                finished = true;
            }
        }
    }

    public boolean isOutputBlocked()
    {
        return outputBlocked;
    }

    public boolean isFinished()
    {
        return finished;
    }

    public BlockPos getCurrentPos()
    {
        return currentPos;
    }

    public int getLastClearedY()
    {
        return lastClearedY;
    }

    public void resetPipeBlocked()
    {
        pipeBlocked = false;
    }

    public boolean isPipeBlocked()
    {
        return pipeBlocked;
    }

    public boolean isRetracting()
    {
        return retracting;
    }

    public int getRetractionDepth()
    {
        return retractionDepth;
    }

    public CompoundTag save()
    {
        CompoundTag tag = new CompoundTag();

        if (currentPos != null)
        {
            tag.putInt("CurrentX", currentPos.getX());
            tag.putInt("CurrentY", currentPos.getY());
            tag.putInt("CurrentZ", currentPos.getZ());
            tag.putBoolean("HasPosition", true);
        }

        tag.putInt("Progress", progress);
        tag.putBoolean("Finished", finished);
        tag.putBoolean("PipeBlocked", pipeBlocked);
        tag.putInt("LastClearedY", lastClearedY);
        tag.putBoolean("Retracting", retracting);
        tag.putInt("RetractionDepth", retractionDepth);

        return tag;
    }

    public void load(CompoundTag tag)
    {
        if (tag.getBoolean("HasPosition"))
        {
            currentPos = new BlockPos(tag.getInt("CurrentX"), tag.getInt("CurrentY"), tag.getInt("CurrentZ"));
        } else
        {
            currentPos = null;
        }

        progress = tag.getInt("Progress");
        finished = tag.getBoolean("Finished");
        pipeBlocked = tag.getBoolean("PipeBlocked");
        lastClearedY = tag.contains("LastClearedY") ? tag.getInt("LastClearedY") : Integer.MAX_VALUE;
        retracting = tag.getBoolean("Retracting");
        retractionDepth = tag.getInt("RetractionDepth");
    }
}
