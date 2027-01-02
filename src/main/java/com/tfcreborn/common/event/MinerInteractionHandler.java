package com.tfcreborn.common.event;

import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemStackHandler;

@Mod.EventBusSubscriber(
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class MinerInteractionHandler
{
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event)
    {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().isShiftKeyDown())
        {
            return;
        }

        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof MinerBlock))
        {
            return;
        }

        ItemStack heldItem = event.getItemStack();

        // Shift + stick toggles sound.
        if (heldItem.is(Items.STICK))
        {
            if (!event.getLevel().isClientSide)
            {
                if (event.getLevel().getBlockEntity(event.getPos()) instanceof MinerBlockEntity miner)
                {
                    miner.toggleSound();

                    event.getEntity().displayClientMessage(
                            Component.translatable(miner.isSoundEnabled() ? "message.tfcreborn.sound_enabled" : "message.tfcreborn.sound_disabled"), false);
                }
            }

            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
            return;
        }

        // Shift + empty hand removes the installed drill.
        if (heldItem.isEmpty())
        {
            if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof MinerBlockEntity miner))
            {
                return;
            }

            ItemStackHandler drillInventory = miner.getDrillInventory();

            ItemStack installedDrill = drillInventory.getStackInSlot(0);

            if (installedDrill.isEmpty())
            {
                return;
            }

            if (!event.getLevel().isClientSide)
            {
                ItemStack removedDrill = installedDrill.copy();

                drillInventory.setStackInSlot(0, ItemStack.EMPTY);

                if (!event.getEntity().getInventory().add(removedDrill))
                {
                    event.getEntity().drop(removedDrill, false);
                }
            }

            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }
}
