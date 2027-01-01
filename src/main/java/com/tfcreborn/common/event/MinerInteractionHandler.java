package com.tfcreborn.common.event;

import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class MinerInteractionHandler
{
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event)
    {
        if (!event.getEntity().isShiftKeyDown() || !event.getItemStack().is(Items.STICK))
        {
            return;
        }

        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof MinerBlock))
        {
            return;
        }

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
    }
}
