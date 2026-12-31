/**
 * Backports selected behavioural fixes from Railcraft Reborn 1.21.1
 * to Minecraft 1.20.1 using independently written Mixins.
 * <p>
 * These implementations are inspired by upstream fixes and do not
 * contain copied Railcraft source code.
 */
package com.tfcreborn.mixin.common.railcraft;

import mods.railcraft.world.level.block.RailcraftBlocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(
        value = RailcraftBlocks.class,
        remap = false
)
public abstract class RailcraftBlocksMixin
{

    @ModifyArg(
            method = "lambda$static$221",
            at = @At(
                    value = "INVOKE",
                    target = "Lmods/railcraft/world/level/block/CreosoteLiquidBlock;<init>(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V"
            ),
            index = 0,
            remap = false
    )
    private static BlockBehaviour.Properties tfcreborn$makeCreosoteReplaceable(BlockBehaviour.Properties properties)
    {
        return properties.replaceable();
    }
}
