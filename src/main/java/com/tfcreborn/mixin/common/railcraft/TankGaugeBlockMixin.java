/**
 * Backports selected behavioural fixes from Railcraft Reborn 1.21.1
 * to Minecraft 1.20.1 using independently written Mixins.
 * <p>
 * These implementations are inspired by upstream fixes and do not
 * contain copied Railcraft source code.
 */
package com.tfcreborn.mixin.common.railcraft;

import mods.railcraft.util.LevelUtil;
import mods.railcraft.world.level.block.entity.multiblock.MultiblockBlockEntity;
import mods.railcraft.world.level.block.entity.tank.TankBlockEntity;
import mods.railcraft.world.level.block.tank.TankGaugeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
        value = TankGaugeBlock.class,
        remap = false
)
public abstract class TankGaugeBlockMixin
{

    @Inject(
            method = "use",
            at = @At(
                "HEAD"
            ),
            cancellable = true,
            remap = true
    )
    private void tfcreborn$fixClientInteraction(BlockState blockState, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult rayTraceResult, CallbackInfoReturnable<InteractionResult> cir)
    {
        if (level.isClientSide())
        {
            InteractionResult result = LevelUtil.getBlockEntity(level, pos, TankBlockEntity.class).flatMap(MultiblockBlockEntity::getUnresolvedMembership)
                    .isPresent() ? InteractionResult.SUCCESS : InteractionResult.PASS;

            cir.setReturnValue(result);
        }
    }
}
