package com.tfcreborn.common.block.machine;

import java.util.List;
import net.dries007.tfc.common.capabilities.forge.ForgingBonus;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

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
    private int pipeProgress;
    private int retractionDepth;
    private int retractionProgress;
    private int lastClearedY = Integer.MAX_VALUE;
    private final ItemStackHandler itemBuffer;
    private final ItemStackHandler drillInventory;

    public MinerLogic(int radius, int speed, ItemStack miningTool, ItemStackHandler itemBuffer, ItemStackHandler drillInventory)
    {
        this.radius = radius;
        this.speed = speed;
        this.miningTool = miningTool.copy();
        this.itemBuffer = itemBuffer;
        this.drillInventory = drillInventory;
    }

    public void tick(ServerLevel level, BlockPos machinePos)
    {
        if (finished || pipeBlocked || retracting)
        {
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

        if (state.isAir() || !state.getFluidState().isEmpty())
        {
            pipeProgress = 0;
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

        if (pipeProgress < speed)
        {
            pipeProgress++;
        }

        if (pipeProgress < speed)
        {
            return false;
        }

        if (!mineBlock(level, machinePos, pipePos, state))
        {
            outputBlocked = true;
            return false;
        }

        pipeProgress = 0;

        outputBlocked = false;

        return true;
    }

    private void damageDrill(ServerLevel level)
    {
        ItemStack drill = drillInventory.getStackInSlot(0);

        if (drill.isEmpty() || !drill.isDamageableItem())
        {
            return;
        }

        ItemStack damagedDrill = drill.copy();

        // Apply TFC's forging bonus durability protection.
        if (ForgingBonus.applyLikeUnbreaking(damagedDrill, level.random))
        {
            return;
        }

        // Apply normal durability damage, including Unbreaking.
        if (damagedDrill.hurt(1, level.random, null))
        {
            drillInventory.setStackInSlot(0, ItemStack.EMPTY);
        } else
        {
            drillInventory.setStackInSlot(0, damagedDrill);
        }
    }

    private boolean mineBlock(ServerLevel level, BlockPos machinePos, BlockPos pos, BlockState state)
    {
        LootParams.Builder builder = new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).withParameter(LootContextParams.TOOL, miningTool.copy())
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos));

        List<ItemStack> drops = state.getDrops(builder);

        // Simulate the complete set of drops in a temporary inventory.
        ItemStackHandler simulatedBuffer = new ItemStackHandler(itemBuffer.getSlots());
        simulatedBuffer.deserializeNBT(itemBuffer.serializeNBT());

        for (ItemStack drop : drops)
        {
            ItemStack remaining = ItemHandlerHelper.insertItemStacked(simulatedBuffer, drop.copy(), false);

            if (!remaining.isEmpty())
            {
                return false;
            }
        }

        if (!level.destroyBlock(pos, false))
        {
            return false;
        }

        // The simulated insertion succeeded, so commit the resulting inventory.
        itemBuffer.deserializeNBT(simulatedBuffer.serializeNBT());

        // Consume one durability point after successfully mining a block.
        damageDrill(level);

        return true;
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
        tag.putInt("PipeProgress", pipeProgress);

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
        pipeProgress = tag.getInt("PipeProgress");
    }
}
