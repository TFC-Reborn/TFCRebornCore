package com.tfcreborn.common.registry;

import static com.tfcreborn.TFCRebornCore.MOD_ID;

import com.tfcreborn.common.block.machine.MinerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TFCRebornBlockEntities
{

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);

    public static final RegistryObject<BlockEntityType<MinerBlockEntity>> MINER = BLOCK_ENTITIES.register("miner",
            () -> BlockEntityType.Builder.of(MinerBlockEntity::new, TFCRebornBlocks.STEAM_ORE_MINER.get(), TFCRebornBlocks.ELECTRIC_ORE_MINER.get(),
                    TFCRebornBlocks.ADVANCED_ELECTRIC_ORE_MINER.get(), TFCRebornBlocks.ELITE_ELECTRIC_ORE_MINER.get()).build(null));
}
