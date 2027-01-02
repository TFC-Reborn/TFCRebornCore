package com.tfcreborn.common.block.machine;

import com.tfcreborn.common.registry.TFCRebornBlockEntities;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class MinerBlock extends BaseEntityBlock
{
    private final MinerPowerType powerType;
    private final int powerConsumption;

    private final int radius;
    private final int speed;
    private final Supplier<ItemStack> miningTool;

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public MinerBlock(BlockBehaviour.Properties properties, int radius, int speed, Supplier<ItemStack> tool, MinerPowerType powerType, int powerConsumption)
    {
        super(properties);

        this.radius = radius;
        this.speed = speed;
        this.miningTool = tool;
        this.powerType = powerType;
        this.powerConsumption = powerConsumption;

        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder)
    {
        builder.add(LIT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new MinerBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
    {
        if (!player.getItemInHand(hand).is(Items.STICK))
        {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide)
        {
            if (level.getBlockEntity(pos) instanceof MinerBlockEntity miner)
            {
                miner.toggleAutoOutput();

                player.displayClientMessage(
                        Component.translatable(miner.isAutoOutput() ? "message.tfcreborn.auto_output_enabled" : "message.tfcreborn.auto_output_disabled"),
                        false);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving)
    {
        if (!state.is(newState.getBlock()))
        {
            if (!level.isClientSide)
            {
                if (level.getBlockEntity(pos) instanceof MinerBlockEntity miner)
                {
                    ItemStackHandler buffer = miner.getItemBuffer();

                    for (int slot = 0; slot < buffer.getSlots(); slot++)
                    {
                        ItemStack stack = buffer.getStackInSlot(slot);

                        if (!stack.isEmpty())
                        {
                            Block.popResource(level, pos, stack.copy());
                            buffer.setStackInSlot(slot, ItemStack.EMPTY);
                        }
                    }
                }
            }
        }

        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        return level.isClientSide ? null : createTickerHelper(type, TFCRebornBlockEntities.MINER.get(), MinerBlockEntity::serverTick);
    }

    public int getRadius()
    {
        return radius;
    }

    public int getSpeed()
    {
        return speed;
    }

    public ItemStack getMiningTool()
    {
        return miningTool.get().copy();
    }

    public MinerPowerType getPowerType()
    {
        return powerType;
    }

    public int getPowerConsumption()
    {
        return powerConsumption;
    }
}
