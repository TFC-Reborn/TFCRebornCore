package com.tfcreborn.common;

import com.tfcreborn.TFCRebornCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.material.Fluid;

public class TFCRebornTags
{

    public static final class Fluids
    {
        public static final TagKey<Fluid> STEAM = TagKey.create(Registries.FLUID, new ResourceLocation("forge", "steam"));
    }

    public static final class Entities
    {
        public static final TagKey<EntityType<?>> SURFACE_MONSTERS = tag("surface_monsters");

        private static TagKey<EntityType<?>> tag(String name)
        {
            return TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(TFCRebornCore.MOD_ID, name));
        }
    }

}
