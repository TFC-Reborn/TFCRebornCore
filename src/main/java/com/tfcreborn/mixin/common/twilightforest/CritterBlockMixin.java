package com.tfcreborn.mixin.common.twilightforest;

import net.dries007.tfc.common.TFCTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import twilightforest.block.CritterBlock;

@Mixin(
    CritterBlock.class
)
public abstract class CritterBlockMixin
{
    @Redirect(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"
            )
    )
    private Item tfcreborn$checkJarTag(ItemStack stack)
    {
        if (stack.is(TFCTags.Items.EMPTY_JAR_WITH_LID))
        {
            return Items.GLASS_BOTTLE;
        }

        return Items.AIR;
    }
}
