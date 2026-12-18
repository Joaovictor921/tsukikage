package com.katanaslendarias.combat;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.TempleMinion;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.FxPayload;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.net.LessonPayload;
import com.katanaslendarias.net.PowerPayloads;
import com.katanaslendarias.registry.KLEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class Training {
    private static final String SEEN = "tsukikage_training_1";
    private static final Map<UUID, Training> ACTIVE = new HashMap<>();
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final List<Partner> partners = new ArrayList<>(2);
    private int step, age, last, retry;
    private Vec3 origin;

    private static final class Partner extends TempleMinion {
        private final UUID owner;

        Partner(ServerPlayer player, boolean second) {
            super(second ? KLEntities.SHINOBI.get() : KLEntities.ASHIGARU.get(),
                player.serverLevel(), second ? Kind.SHINOBI : Kind.ASHIGARU);
            owner = player.getUUID();
            setNoAi(true);
            setSilent(true);
            setNoGravity(true);
            setPersistenceRequired();
            setCustomName(Component.translatable("training.katanaslendarias." + (second ? "shinobi" : "ashigaru")));
            setCustomNameVisible(true);
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
            xpReward = 0;
        }

        @Override public boolean shouldBeSaved() { return false; }
        @Override protected boolean shouldDespawnInPeaceful() { return false; }
        @Override public boolean isPreventingPlayerRest(Player p) { return false; }
        @Override public boolean isPushable() { return false; }
        @Override public boolean hurt(DamageSource source, float amount) {
            if (source.getEntity() instanceof ServerPlayer p) {
                hit(p, this);
            }
            return false;
        }

        @Override public void tick() {
            Training lesson = ACTIVE.get(owner);
            if (lesson == null || !lesson.partners.contains(this) || tickCount > 2500) {
                discard();
                return;
            }
            super.tick();
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private static void hit(ServerPlayer p, Partner target) {
        Training lesson = ACTIVE.get(p.getUUID());
        if (lesson != null && lesson.step == 1 && lesson.partners.contains(target) && p.distanceToSqr(target) <= 36) {
            lesson.advance(p, 1);
        }
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (event.getTarget() instanceof Partner partner && event.getEntity() instanceof ServerPlayer p) {
            hit(p, partner);
            event.setCanceled(true);
        }
    }

    static boolean partner(net.minecraft.world.entity.LivingEntity entity) { return entity instanceof Partner; }

    private void show(ServerPlayer p, int stage) {
        step = stage;
        last = age;
        PacketDistributor.sendToPlayer(p, new LessonPayload(stage));
    }

    private void clear() {
        for (Partner partner : partners) {
            partner.discard();
        }
        partners.clear();
    }

    private static void stop(Player player, boolean notify) {
        Training lesson = ACTIVE.remove(player.getUUID());
        if (lesson != null) {
            lesson.clear();
            if (notify && player instanceof ServerPlayer sp) {
                lesson.show(sp, 0);
            }
        }
    }

    private static void mark(ServerPlayer p) {
        var data = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        data.putBoolean(SEEN, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
    }

    @SubscribeEvent
    public static void join(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            stop(p, false);
            if (!p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(SEEN)) {
                ACTIVE.put(p.getUUID(), new Training());
            }
        }
    }

    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e) { stop(e.getEntity(), false); }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) { stop(e.getEntity(), true); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { stop(e.getEntity(), true); }

    public static void input(ServerPlayer p, int code) {
        if (!p.isAlive() || p.isSpectator()) {
            return;
        }
        Training lesson = ACTIVE.get(p.getUUID());
        if (code == 11) {
            long now = p.level().getGameTime();
            if (lesson != null) {
                mark(p);
                stop(p, true);
                p.getPersistentData().putLong("tsukikage_retry", now + 40);
            } else if (now >= p.getPersistentData().getLong("tsukikage_retry")) {
                lesson = new Training();
                lesson.age = 54;
                ACTIVE.put(p.getUUID(), lesson);
            }
        } else if (lesson != null && code >= 12 && code <= 18 && lesson.step == code - 10) {
            lesson.advance(p, lesson.step);
        }
    }

    private boolean place(ServerPlayer p, boolean second) {
        Partner mob = new Partner(p, second);
        Vec3 front = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 side = new Vec3(-front.z, 0, front.x).scale(second ? -1 : 1);
        for (double dist : new double[]{2.6, 3.7, 2.1, 4.6}) {
            for (double width : new double[]{1.1, 1.9, 0.35}) {
                Vec3 at = p.position().add(front.scale(dist)).add(side.scale(width));
                for (int dy : new int[]{0, 1, -1}) {
                    BlockPos base = BlockPos.containing(at.x, p.getY() + dy, at.z);
                    var world = p.serverLevel();
                    if (!world.isLoaded(base) || !world.getWorldBorder().isWithinBounds(base)
                        || !world.getBlockState(base.below()).isFaceSturdy(world, base.below(), net.minecraft.core.Direction.UP)
                        || !world.getFluidState(base).isEmpty() || !world.getFluidState(base.above()).isEmpty()) {
                        continue;
                    }
                    float yaw = p.getYRot() + 180;
                    mob.moveTo(at.x, base.getY(), at.z, yaw, 0);
                    mob.setYHeadRot(yaw);
                    mob.yBodyRot = yaw;
                    if (world.noCollision(mob, mob.getBoundingBox()) && p.hasLineOfSight(mob)
                        && world.getEntities(mob, mob.getBoundingBox().inflate(0.4)).isEmpty()
                        && world.addFreshEntity(mob)) {
                        partners.add(mob);
                        KLNetwork.fx(world, FxPayload.RING, mob.position().add(0, .1, 0), UP, 1.5F, 0, Theme.AURUM, 12);
                        return true;
                    }
                }
            }
        }
        mob.discard();
        return false;
    }

    private void advance(ServerPlayer p, int expected) {
        if (step != expected || partners.isEmpty() || age == last) {
            return;
        }
        Vec3 from = p.position().add(0, 1, 0);
        for (Partner target : partners) {
            Vec3 to = target.position().add(0, 1, 0);
            Vec3 dir = to.subtract(from).normalize();
            var world = p.serverLevel();
            switch (step) {
                case 1 -> KLNetwork.fx(world, FxPayload.CUT_X, to, dir, 1.25F, 0, Theme.AURUM, 10);
                case 2 -> {
                    target.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    KLNetwork.fx(world, FxPayload.SPARKS, from.add(dir), dir, 18, .45F, Theme.AURUM, 10);
                }
                case 3 -> KLNetwork.fx(world, FxPayload.STREAK, from, to, .21F, 0, Theme.WIND, 10);
                case 4 -> KLNetwork.fx(world, FxPayload.LIGHTNING, to.add(0, 6, 0), to, 0, 0, Theme.STORM, 9);
                case 5 -> KLNetwork.fx(world, FxPayload.SLASH, to, dir, 32, 2.2F, Theme.CRIMSON, 11);
                case 6 -> KLNetwork.fx(world, FxPayload.DOME, p.position(), UP, 2.1F, 0, Theme.CRYSTAL, 18);
                case 7 -> KLNetwork.fx(world, FxPayload.PILLAR, target.position(), UP, 8, 1.15F, Theme.AURUM, 18);
                case 8 -> KLNetwork.fx(world, FxPayload.GHOST, from, dir.scale(-1), p.getId(), -1, Theme.SILENT, 14);
            }
        }
        if (step == 8) {
            clear();
        }
        show(p, step + 1);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        if (p.tickCount % 20 == 1) {
            long remain = p.getPersistentData().getLong(Juggle.ESCAPE) - p.level().getGameTime();
            if (remain > 0 && remain <= 300) {
                PacketDistributor.sendToPlayer(p, new PowerPayloads.Cooldown(10, (int) remain, 300));
            }
        }
        Training lesson = ACTIVE.get(p.getUUID());
        if (lesson == null) {
            return;
        }
        if (!p.isAlive() || p.isSpectator() || p.hurtTime > 0 || ++lesson.age > 2400
            || (lesson.origin != null && lesson.origin.distanceToSqr(p.position()) > 144)
            || lesson.step == 9 && lesson.age - lesson.last >= 115) {
            stop(p, true);
            return;
        }
        if (lesson.age < 60) {
            return;
        }
        if (lesson.step == 0) {
            lesson.show(p, -1);
            mark(p);
        } else if (lesson.step < 0 && lesson.age >= 125 && lesson.age >= lesson.retry) {
            lesson.retry = lesson.age + 40;
            if (p.onGround() && lesson.place(p, false)) {
                lesson.place(p, true);
                lesson.origin = p.position();
                lesson.show(p, 1);
            } else if (lesson.step != -2) {
                lesson.show(p, -2);
            }
        } else if (lesson.step > 0 && lesson.step < 9 && lesson.partners.stream().noneMatch(Partner::isAlive)) {
            stop(p, true);
        }
    }
}
