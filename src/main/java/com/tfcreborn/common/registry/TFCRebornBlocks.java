package com.tfcreborn.common.registry;

import static com.tfcreborn.TFCRebornCore.MOD_ID;

import com.tfcreborn.common.block.machine.MinerBlock;
import com.tfcreborn.common.block.machine.MinerPowerType;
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

    public static final RegistryObject<Block> STEAM_ORE_MINER = BLOCKS.register("steam_ore_miner",
            () -> new MinerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).requiresCorrectToolForDrops(), 8, 100,
                    () -> TFCItems.METAL_ITEMS.get(Metal.Default.BRONZE).get(Metal.ItemType.PICKAXE).get().getDefaultInstance(), MinerPowerType.STEAM, 20));

    public static final RegistryObject<Block> ELECTRIC_ORE_MINER = BLOCKS.register("electric_ore_miner",
            () -> new MinerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).requiresCorrectToolForDrops(), 8, 100,
                    () -> TFCItems.METAL_ITEMS.get(Metal.Default.WROUGHT_IRON).get(Metal.ItemType.PICKAXE).get().getDefaultInstance(), MinerPowerType.FE, 20));

    public static final RegistryObject<Block> ADVANCED_ELECTRIC_ORE_MINER = BLOCKS.register("advanced_electric_ore_miner",
            () -> new MinerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).requiresCorrectToolForDrops(), 16, 50,
                    () -> TFCItems.METAL_ITEMS.get(Metal.Default.STEEL).get(Metal.ItemType.PICKAXE).get().getDefaultInstance(), MinerPowerType.FE, 80));

    public static final RegistryObject<Block> ELITE_ELECTRIC_ORE_MINER = BLOCKS.register("elite_electric_ore_miner",
            () -> new MinerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).requiresCorrectToolForDrops(), 24, 25,
                    () -> TFCItems.METAL_ITEMS.get(Metal.Default.BLACK_STEEL).get(Metal.ItemType.PICKAXE).get().getDefaultInstance(), MinerPowerType.FE, 320));

    public static final RegistryObject<Item> STEAM_ORE_MINER_ITEM = ITEMS.register("steam_ore_miner",
            () -> new BlockItem(STEAM_ORE_MINER.get(), new Item.Properties()));

    public static final RegistryObject<Item> ELECTRIC_ORE_MINER_ITEM = ITEMS.register("electric_ore_miner",
            () -> new BlockItem(ELECTRIC_ORE_MINER.get(), new Item.Properties()));

    public static final RegistryObject<Item> ADVANCED_ELECTRIC_ORE_MINER_ITEM = ITEMS.register("advanced_electric_ore_miner",
            () -> new BlockItem(ADVANCED_ELECTRIC_ORE_MINER.get(), new Item.Properties()));

    public static final RegistryObject<Item> ELITE_ELECTRIC_ORE_MINER_ITEM = ITEMS.register("elite_electric_ore_miner",
            () -> new BlockItem(ELITE_ELECTRIC_ORE_MINER.get(), new Item.Properties()));
}
