package com.tfcreborn.client.tooltip;

import com.tfcreborn.TFCRebornCore;
import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerPowerType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = TFCRebornCore.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT
)
public class MinerTooltipHandler
{
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event)
    {
        if (!(event.getItemStack().getItem() instanceof BlockItem blockItem))
        {
            return;
        }

        if (!(blockItem.getBlock() instanceof MinerBlock miner))
        {
            return;
        }

        int speed = miner.getSpeed();
        int diameter = miner.getRadius() * 2 + 1;
        int consumption = miner.getPowerConsumption();

        // Steam or electrical consumption.
        if (miner.getPowerType() == MinerPowerType.STEAM)
        {
            event.getToolTip().add(Component
                    .translatable("tooltip.tfcreborn.miner_steam_consumption", Component.literal(String.valueOf(consumption)).withStyle(ChatFormatting.YELLOW))
                    .withStyle(ChatFormatting.GRAY));
        } else if (miner.getPowerType() == MinerPowerType.FE)
        {
            event.getToolTip().add(Component
                    .translatable("tooltip.tfcreborn.miner_energy_consumption", Component.literal(String.valueOf(consumption)).withStyle(ChatFormatting.YELLOW))
                    .withStyle(ChatFormatting.GRAY));
        }

        event.getToolTip()
                .add(Component.translatable("tooltip.tfcreborn.miner_speed", Component.literal(String.valueOf(speed / 20)).withStyle(ChatFormatting.YELLOW))
                        .withStyle(ChatFormatting.GRAY));

        event.getToolTip()
                .add(Component.translatable("tooltip.tfcreborn.miner_range", Component.literal(String.valueOf(diameter)).withStyle(ChatFormatting.YELLOW),
                        Component.literal(String.valueOf(diameter)).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
    }
}
