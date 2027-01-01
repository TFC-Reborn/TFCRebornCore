package com.tfcreborn.common.registry;

import static com.tfcreborn.TFCRebornCore.MOD_ID;

import com.tfcreborn.common.block.machine.MinerBlock;
import net.dries007.tfc.common.items.TFCItems;
import net.dries007.tfc.util.Metal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TFCRebornBlocks
{

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Block> MINER = BLOCKS.register("miner",
            () -> new MinerBlock(BlockBehaviour.Properties.of().strength(3.5F).requiresCorrectToolForDrops(), 8, 20,
                    () -> TFCItems.METAL_ITEMS.get(Metal.Default.COPPER).get(Metal.ItemType.PICKAXE).get().getDefaultInstance()));

    public static final RegistryObject<Item> MINER_ITEM = ITEMS.register("miner", () -> new BlockItem(MINER.get(), new Item.Properties()));
}
