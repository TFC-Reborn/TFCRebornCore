package com.tfcreborn.mixin.common.necromancy;

import com.voidlessmedia.necromancy.item.ItemScythe;
import net.dries007.tfc.common.TFCTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
    ItemScythe.class
)
public abstract class ItemScytheMixin
{
    @Redirect(
            method = "hurtEnemy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/voidlessmedia/necromancy/util/PlayerUtil;consumeItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;)Z"
            )
    )
    private boolean tfcreborn$consumeBottle(Player player, Item item)
    {
        for (ItemStack stack : player.getInventory().items)
        {
            if (stack.is(TFCTags.Items.EMPTY_JAR_WITH_LID))
            {
                stack.shrink(1);
                return true;
            }
        }

        return false;
    }
}
