package com.tfcreborn.common.registry;

import com.tfcreborn.TFCRebornCore;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TFCRebornItems
{
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, TFCRebornCore.MOD_ID);

    public static final RegistryObject<Item> UNFIRED_CERAMIC_INSULATOR = ITEMS.register("ceramic/unfired_ceramic_insulator",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CERAMIC_INSULATOR = ITEMS.register("ceramic/ceramic_insulator", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GLASS_INSULATOR = ITEMS.register("glass_insulator", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> MOLD_BRICK = ITEMS.register("mold_brick", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MOLD_PIPE_FRAME = ITEMS.register("mold_pipe_frame", () -> new Item(new Item.Properties()));
}
