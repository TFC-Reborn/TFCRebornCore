package com.tfcreborn.common.block.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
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

    public MinerLogic(int radius, int speed, ItemStack miningTool)
    {
        this.radius = radius;
        this.speed = speed;
        this.miningTool = miningTool.copy();
    }

    public void tick(ServerLevel level, BlockPos machinePos)
    {
        if (finished)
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
            finished = true;
            return;
        }

        if (!level.hasChunkAt(currentPos))
        {
            return;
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
                finished = true;
                break;
            }

            if (!level.hasChunkAt(currentPos))
            {
                return;
            }

            BlockState state = level.getBlockState(currentPos);

            if (state.is(Tags.Blocks.ORES))
            {
                if (canMineBlock(state))
                {
                    System.out.println("Found ore: " + state.getBlock() + " at " + currentPos);
                    break;
                } else
                {
                    System.out.println("Skipping ore (insufficient mining tier): " + state.getBlock() + " at " + currentPos);
                }
            }

            advancePosition(machinePos);
            scanned++;
        }
    }

    private boolean canMineBlock(BlockState state)
    {
        return miningTool.isCorrectToolForDrops(state);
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

        System.out.println("Mined ore at " + pos);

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

    public boolean isOutputBlocked()
    {
        return outputBlocked;
    }

    public boolean isFinished()
    {
        return finished;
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
    }
}
