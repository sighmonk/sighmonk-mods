package dev.sighmonk.bosses;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, SighmonkBosses.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SighmonkBosses.MOD_ID);

    /**
     * Spawn eggs are admin tools that the pack never drops, so they stay COMMON in
     * {@code docs/item-tiers.md}; the explicit rarity keeps them in the audit.
     */
    private static final Rarity SPAWN_EGG_RARITY = Rarity.COMMON;

    public static final DeferredHolder<EntityType<?>, EntityType<GreenBoss>> GREEN_BOSS =
            register("green_boss", GreenBoss::new, 1.4F, 3.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<BlueBoss>> BLUE_BOSS =
            register("blue_boss", BlueBoss::new, 1.1F, 2.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<RedBoss>> RED_BOSS =
            register("red_boss", RedBoss::new, 1.3F, 2.9F);
    public static final DeferredHolder<EntityType<?>, EntityType<PurpleBoss>> PURPLE_BOSS =
            register("purple_boss", PurpleBoss::new, 1.3F, 3.0F);

    public static final DeferredItem<DeferredSpawnEggItem> GREEN_BOSS_SPAWN_EGG =
            spawnEgg("green_boss_spawn_egg", GREEN_BOSS, 0x5C7A3D, 0x9AA0A6);
    public static final DeferredItem<DeferredSpawnEggItem> BLUE_BOSS_SPAWN_EGG =
            spawnEgg("blue_boss_spawn_egg", BLUE_BOSS, 0x3F5F96, 0x8FD8FF);
    public static final DeferredItem<DeferredSpawnEggItem> RED_BOSS_SPAWN_EGG =
            spawnEgg("red_boss_spawn_egg", RED_BOSS, 0x8E2B2B, 0xFF6B2B);
    public static final DeferredItem<DeferredSpawnEggItem> PURPLE_BOSS_SPAWN_EGG =
            spawnEgg("purple_boss_spawn_egg", PURPLE_BOSS, 0x5B3B8C, 0xD9A6FF);

    private static <T extends ApocalypseBoss> DeferredHolder<EntityType<?>, EntityType<T>> register(
            String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MONSTER)
                .sized(width, height)
                .eyeHeight(height * 0.85F)
                .clientTrackingRange(10)
                .build(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> spawnEgg(String name,
            DeferredHolder<EntityType<?>, ? extends EntityType<? extends Monster>> type,
            int background, int highlight) {
        return ITEMS.register(name, () -> new DeferredSpawnEggItem(type, background, highlight,
                new Item.Properties().rarity(SPAWN_EGG_RARITY)));
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GREEN_BOSS.get(), GreenBoss.createAttributes().build());
        event.put(BLUE_BOSS.get(), BlueBoss.createAttributes().build());
        event.put(RED_BOSS.get(), RedBoss.createAttributes().build());
        event.put(PURPLE_BOSS.get(), PurpleBoss.createAttributes().build());
    }

    private ModEntities() {
    }
}
