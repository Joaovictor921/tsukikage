package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.FallingBladeEntity;
import com.katanaslendarias.entity.ShogunBoss;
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

    /** Kagemaru, the fallen shogun (boss) */
    public static final DeferredHolder<EntityType<?>, EntityType<ShogunBoss>> SHOGUN_BOSS = ENTITIES.register("shogun_boss",
        () -> EntityType.Builder.<ShogunBoss>of(ShogunBoss::new, MobCategory.MONSTER)
            .sized(0.6F, 1.95F)
            .clientTrackingRange(16)
            .fireImmune()
            .build("shogun_boss"));

    @net.neoforged.fml.common.EventBusSubscriber(modid = KatanasLendarias.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
    public static final class Attributes {
        private Attributes() {
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void create(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) {
            event.put(SHOGUN_BOSS.get(), ShogunBoss.attributes().build());
        }
    }

    private KLEntities() {
    }
}
