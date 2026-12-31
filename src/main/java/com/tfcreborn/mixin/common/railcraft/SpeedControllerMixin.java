/**
 * Backports selected behavioural fixes from Railcraft Reborn 1.21.1
 * to Minecraft 1.20.1 using independently written Mixins.
 * <p>
 * These implementations are inspired by upstream fixes and do not
 * contain copied Railcraft source code.
 */
package com.tfcreborn.mixin.common.railcraft;

import mods.railcraft.api.carts.RollingStock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
        targets = "mods.railcraft.world.level.block.track.behaivor.SpeedController$2",
        remap = false
)
public abstract class SpeedControllerMixin
{

    @Inject(
            method = "minecartPass",
            at = @At(
                "HEAD"
            ),
            cancellable = true,
            remap = false
    )
    private void tfcreborn$preventMissingRollingStockCrash(Level level, AbstractMinecart cart, BlockPos pos, CallbackInfo ci)
    {
        if (!cart.getCapability(RollingStock.CAPABILITY).isPresent())
        {
            ci.cancel();
        }
    }
}
