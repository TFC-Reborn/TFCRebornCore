package com.tfcreborn.client.sound;

import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerBlockEntity;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class MinerSoundHandler
{
    private static final Map<BlockPos, MinerRunningSound> SOUNDS = new HashMap<>();

    private static ClientLevel lastLevel;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END)
        {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;

        if (level != lastLevel)
        {
            for (MinerRunningSound sound : SOUNDS.values())
            {
                minecraft.getSoundManager().stop(sound);
            }

            SOUNDS.clear();
            lastLevel = level;
        }

        if (level == null || minecraft.player == null)
        {
            return;
        }

        // Remove sounds belonging to inactive, unloaded, or muted miners.
        Iterator<Map.Entry<BlockPos, MinerRunningSound>> iterator = SOUNDS.entrySet().iterator();

        while (iterator.hasNext())
        {
            Map.Entry<BlockPos, MinerRunningSound> entry = iterator.next();

            BlockPos pos = entry.getKey();

            if (!level.hasChunkAt(pos))
            {
                minecraft.getSoundManager().stop(entry.getValue());
                iterator.remove();
                continue;
            }

            BlockState state = level.getBlockState(pos);

            if (!(state.getBlock() instanceof MinerBlock) || !state.getValue(MinerBlock.LIT) || !(level.getBlockEntity(pos) instanceof MinerBlockEntity miner)
                    || !miner.isSoundEnabled())
            {
                minecraft.getSoundManager().stop(entry.getValue());
                iterator.remove();
            }
        }

        // Check nearby miners for active sounds.
        BlockPos playerPos = minecraft.player.blockPosition();

        for (BlockPos pos : BlockPos.betweenClosed(playerPos.offset(-16, -16, -16), playerPos.offset(16, 16, 16)))
        {
            if (!level.hasChunkAt(pos))
            {
                continue;
            }

            BlockState state = level.getBlockState(pos);

            if (!(state.getBlock() instanceof MinerBlock) || !state.getValue(MinerBlock.LIT))
            {
                continue;
            }

            // Do not start sounds for muted miners.
            if (!(level.getBlockEntity(pos) instanceof MinerBlockEntity miner) || !miner.isSoundEnabled())
            {
                continue;
            }

            BlockPos immutablePos = pos.immutable();

            if (!SOUNDS.containsKey(immutablePos))
            {
                MinerRunningSound sound = new MinerRunningSound(level, immutablePos);

                SOUNDS.put(immutablePos, sound);
                minecraft.getSoundManager().play(sound);
            }
        }
    }
}
