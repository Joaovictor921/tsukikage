package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.FallingBladeEntity;
import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.entity.TempleMinion;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class KLEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KatanasLendarias.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FallingBladeEntity>> FALLING_BLADE = ENTITIES.register("falling_blade",
        () -> EntityType.Builder.<FallingBladeEntity>of(FallingBladeEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(12)
            .updateInterval(1)
            .noSave()
            .fireImmune()
            .build("falling_blade"));

    /** the lords of the old temples and the guardians of their courtyards */
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> SHOGUN_BOSS = boss(BossKind.KAGEMARU, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> YUKIHIME = boss(BossKind.YUKIHIME, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> SHUTEN = boss(BossKind.SHUTEN, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> AKAONI = boss(BossKind.AKAONI, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> KUZUNOHA = boss(BossKind.KUZUNOHA, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> HANZO = boss(BossKind.HANZO, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> RYUO = boss(BossKind.RYUO, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> SUZAKU = boss(BossKind.SUZAKU, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> AOONI = boss(BossKind.AOONI, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> KARASU = boss(BossKind.KARASU, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleBoss>> KASHA = boss(BossKind.KASHA, 0.6F, 1.95F);
    /** their servants */
    public static final DeferredHolder<EntityType<?>, EntityType<TempleMinion>> ASHIGARU = minion("ashigaru", TempleMinion.Kind.ASHIGARU);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleMinion>> SHINOBI = minion("shinobi", TempleMinion.Kind.SHINOBI);
    public static final DeferredHolder<EntityType<?>, EntityType<TempleMinion>> YUMI = minion("yumi", TempleMinion.Kind.YUMI);

    /** the smith of the Japanese villages */
    public static final DeferredHolder<EntityType<?>, EntityType<com.katanaslendarias.entity.SmithEntity>> SMITH = ENTITIES.register("smith",
        () -> EntityType.Builder.<com.katanaslendarias.entity.SmithEntity>of(com.katanaslendarias.entity.SmithEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.95F).clientTrackingRange(10).build("smith"));
    /** the villagers of the six lands wear kimono */
    public static final DeferredRegister<net.minecraft.world.entity.npc.VillagerType> VILLAGER_TYPES = DeferredRegister.create(Registries.VILLAGER_TYPE, KatanasLendarias.MODID);
    public static final DeferredHolder<net.minecraft.world.entity.npc.VillagerType, net.minecraft.world.entity.npc.VillagerType> JAPANESE = VILLAGER_TYPES.register("japanese",
        () -> new net.minecraft.world.entity.npc.VillagerType("japanese"));

    private static DeferredHolder<EntityType<?>, EntityType<TempleBoss>> boss(BossKind k, float w, float h) {
        return ENTITIES.register(k.id, () -> EntityType.Builder.<TempleBoss>of((t, l) -> new TempleBoss(t, l, k), MobCategory.MONSTER)
            .sized(w, h).clientTrackingRange(16).fireImmune().build(k.id));
    }

    private static DeferredHolder<EntityType<?>, EntityType<TempleMinion>> minion(String id, TempleMinion.Kind k) {
        return ENTITIES.register(id, () -> EntityType.Builder.<TempleMinion>of((t, l) -> new TempleMinion(t, l, k), MobCategory.MONSTER)
            .sized(0.6F, 1.95F).clientTrackingRange(10).build(id));
    }

    public static EntityType<TempleBoss> boss(BossKind k) {
        return switch (k) {
            case KAGEMARU -> SHOGUN_BOSS.get();
            case YUKIHIME -> YUKIHIME.get();
            case SHUTEN -> SHUTEN.get();
            case AKAONI -> AKAONI.get();
            case KUZUNOHA -> KUZUNOHA.get();
            case HANZO -> HANZO.get();
            case RYUO -> RYUO.get();
            case SUZAKU -> SUZAKU.get();
            case AOONI -> AOONI.get();
            case KARASU -> KARASU.get();
            case KASHA -> KASHA.get();
        };
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = KatanasLendarias.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
    public static final class Attributes {
        private Attributes() {
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void placements(net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) {
            for (EntityType<TempleMinion> t : java.util.List.of(ASHIGARU.get(), SHINOBI.get(), YUMI.get())) {
                event.register(t, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void create(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) {
            for (BossKind k : BossKind.values()) {
                event.put(boss(k), TempleBoss.attributes(k).build());
            }
            event.put(ASHIGARU.get(), TempleMinion.attributes(TempleMinion.Kind.ASHIGARU).build());
            event.put(SHINOBI.get(), TempleMinion.attributes(TempleMinion.Kind.SHINOBI).build());
            event.put(YUMI.get(), TempleMinion.attributes(TempleMinion.Kind.YUMI).build());
            event.put(SMITH.get(), com.katanaslendarias.entity.SmithEntity.attributes().build());
        }
    }

    private KLEntities() {
    }
}
