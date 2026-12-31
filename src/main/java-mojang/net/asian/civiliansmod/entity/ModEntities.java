package net.asian.civiliansmod.entity;

import net.asian.civiliansmod.CiviliansMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    public static final EntityType<NPCEntity> NPC_ENTITY = register("npc", NPCEntity::new, MobCategory.CREATURE, 0.6f, 1.8f);

    public static <T extends Entity> EntityType<T> register(String name, EntityType.EntityFactory<T> factory, MobCategory spawngroup, float width, float height) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<T>of(factory, spawngroup).sized(width, height).build(key));
    }
}
