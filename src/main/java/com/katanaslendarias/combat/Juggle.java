package com.katanaslendarias.combat;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.entity.TempleMinion;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.FxPayload;
import com.katanaslendarias.net.JugglePayload;
import com.katanaslendarias.net.KLNetwork;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.event.EpicFightEventHooks;

/**
 * The mod's own hit-stun, in the spirit of character action games: whoever is caught in a combo
 * reels with a different reaction for each blow, hangs in the air while the blows keep coming,
 * is slammed to the ground and cannot strike back. Players are caught too, by the temple bosses
 * and their servants, and break free with the escape of their katana (the dash key), which works
 * like the katana's own power. The dedicated breakaway key works without a weapon, too.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class Juggle {
    public static final int ESCAPE_COOLDOWN = 2400; // bosses
    public static final int BREAKAWAY_SLOT = 10;
    private static final int PLAYER_ESCAPE = 300;
    private static final String EVADING = "katanaslendarias_evading";
    static final String ESCAPE = "katanaslendarias_escape_cd";
    static final String IMMUNE = "katanaslendarias_juggle_immune";
    static final String IFRAME = "katanaslendarias_iframe";
    private static final ResourceLocation HELD = KatanasLendarias.id("juggle_held");

    /** reactions: 0 thrown back, 1 folded, 2 spun, 3 rolled, 4 tumbling in the air, 5 knocked down */
    public static final int BACK = 0, FOLD = 1, SPIN = 2, ROLL = 3, TUMBLE = 4, DOWN = 5;

    private static final Map<Integer, Trap> TRAPS = new ConcurrentHashMap<>();
    /** recent catches of each player, for the super armour that stops an endless lock */
    private static final Map<UUID, Deque<Long>> CAUGHT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ARMOUR = new ConcurrentHashMap<>();
    /** where each player stood a moment ago, for the time katana's rewind */
    private static final Map<UUID, Deque<Vec3>> TRAIL = new ConcurrentHashMap<>();

    static final class Trap {
        final LivingEntity e;
        LivingEntity by;
        long start, until, maxEnd, lastHit, slamUntil, downUntil;
        int hits;
        boolean noAi, held, sim;
        /** mobs caught have their own physics: their AI is off, and a mob without AI does not move by itself */
        Vec3 vel = Vec3.ZERO;

        Trap(LivingEntity e) {
            this.e = e;
        }
    }

    private Juggle() {
    }

    /** called once at start-up: the caught cannot attack nor use skills */
    public static void init() {
        EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(event -> {
            if (trapped(event.getPlayerPatch().getOriginal())) {
                event.cancel();
            }
        });
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(event -> {
            if (event.getPlayerPatch().getOriginal() instanceof ServerPlayer sp && trapped(sp)) {
                event.cancel();
            }
        });
    }

    public static boolean trapped(LivingEntity e) {
        Trap t = TRAPS.get(e.getId());
        return t != null && t.e == e;
    }

    /** an airborne caught enemy within reach: the air string may go on */
    static boolean airborneNear(LivingEntity p, double r) {
        for (Trap t : TRAPS.values()) {
            if (t.e.level() == p.level() && !t.e.onGround() && t.e.distanceTo(p) < r) {
                return true;
            }
        }
        return false;
    }

    static List<LivingEntity> caughtNear(LivingEntity p, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (Trap t : TRAPS.values()) {
            if (t.e.level() == p.level() && t.e.isAlive() && t.e.distanceTo(p) < r) {
                out.add(t.e);
            }
        }
        return out;
    }

    private static long now(LivingEntity e) {
        return e.level().getGameTime();
    }

    private static int longest(LivingEntity e) {
        if (e instanceof TempleBoss b) {
            return b.kind.boss ? 60 : 80;
        }
        return e instanceof Player ? 50 : 140;
    }

    /** catches an entity for some ticks; returns null when it cannot be caught now */
    static Trap catchIt(LivingEntity e, LivingEntity by, int ticks) {
        long now = now(e);
        if (!e.isAlive() || e.getPersistentData().getLong(IMMUNE) > now) {
            return null;
        }
        if (e instanceof Player pl) {
            if (pl.isCreative() || pl.isSpectator() || ARMOUR.getOrDefault(pl.getUUID(), 0L) > now) {
                return null;
            }
        }
        Trap t = TRAPS.get(e.getId());
        if (t == null || t.e != e) {
            t = new Trap(e);
            t.start = now;
            t.maxEnd = now + (e instanceof Player && temple(by) ? 16 : longest(e));
            if (e instanceof Mob m) {
                t.sim = true;
                t.vel = e.getDeltaMovement();
                t.noAi = !m.isNoAi();
                if (t.noAi) {
                    m.setNoAi(true);
                }
            }
            hold(e, true);
            t.held = true;
            TRAPS.put(e.getId(), t);
            if (!net.neoforged.fml.loading.FMLEnvironment.production) {
                KatanasLendarias.LOGGER.info("KLTEST juggle caught {} by {}", e.getName().getString(), by == null ? "-" : by.getName().getString());
            }
            if (e instanceof ServerPlayer sp) {
                if (temple(by) && escapeLeft(sp) <= 0) {
                    sp.displayClientMessage(Component.translatable("katanaslendarias.msg.breakaway_hint",
                        Component.keybind("key.katanaslendarias.breakaway")).withStyle(net.minecraft.ChatFormatting.AQUA), true);
                }
                Deque<Long> d = CAUGHT.computeIfAbsent(sp.getUUID(), k -> new ArrayDeque<>());
                d.addLast(now);
                while (!d.isEmpty() && now - d.peekFirst() > 100) {
                    d.pollFirst();
                }
                if (d.size() >= 6) {
                    // caught too often: a moment of super armour once this catch ends
                    ARMOUR.put(sp.getUUID(), now + 80);
                    d.clear();
                }
            }
        }
        t.by = by;
        t.until = Math.min(Math.max(t.until, now + ticks), t.maxEnd);
        return t;
    }

    /** movement and jumping are held while caught (players walk from their own input) */
    private static void hold(LivingEntity e, boolean on) {
        for (var attr : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance a = e.getAttribute(attr);
            if (a == null) {
                continue;
            }
            a.removeModifier(HELD);
            if (on) {
                a.addTransientModifier(new AttributeModifier(HELD, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    /** sets the motion of an entity, through the juggle physics when it has them */
    static void push(LivingEntity e, Vec3 v) {
        Trap t = TRAPS.get(e.getId());
        if (t != null && t.e == e && t.sim) {
            t.vel = v;
        } else {
            e.setDeltaMovement(v);
            e.hurtMarked = true;
        }
    }

    static Vec3 motion(LivingEntity e) {
        Trap t = TRAPS.get(e.getId());
        return t != null && t.e == e && t.sim ? t.vel : e.getDeltaMovement();
    }

    private static void react(LivingEntity e, int pose, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, new JugglePayload(e.getId(), pose, ticks));
    }

    /** the launcher: up into the air */
    public static boolean launch(LivingEntity e, LivingEntity by, double up) {
        Trap t = catchIt(e, by, 40);
        if (t == null) {
            e.setDeltaMovement(e.getDeltaMovement().add(0, up * 0.3, 0));
            e.hurtMarked = true;
            return false;
        }
        t.lastHit = now(e);
        push(e, motion(e).multiply(0.2, 0, 0.2).add(0, up, 0));
        react(e, TUMBLE, 14);
        return true;
    }

    /** a blow on a caught entity in the air keeps it up */
    static void bump(LivingEntity e, LivingEntity by) {
        Trap t = TRAPS.get(e.getId());
        if (t == null || t.e != e) {
            return;
        }
        t.until = Math.min(Math.max(t.until, now(e) + 24), t.maxEnd);
        t.lastHit = now(e);
        if (!e.onGround()) {
            Vec3 v = motion(e);
            push(e, new Vec3(v.x * 0.3, Math.max(v.y, 0.32), v.z * 0.3));
        }
    }

    /** the air finisher drives the caught into the ground */
    static void slam(LivingEntity e, LivingEntity by) {
        Trap t = TRAPS.get(e.getId());
        if (t == null || t.e != e) {
            return;
        }
        t.by = by;
        t.slamUntil = now(e) + 14;
        t.until = Math.min(Math.max(t.until, now(e) + 30), t.maxEnd + 20);
        t.maxEnd = Math.max(t.maxEnd, t.until);
        push(e, new Vec3(0, -1.6, 0));
        react(e, ROLL, 10);
    }

    // ------------------------------------------------------------------ blows

    @SubscribeEvent
    public static void hurt(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        LivingEntity by = event.getSource().getEntity() instanceof LivingEntity l ? l : null;
        boolean templeHit = e instanceof Player && (by instanceof TempleBoss || by instanceof TempleMinion) && !e.isBlocking();
        if (e.level().isClientSide || (event.getNewDamage() <= 0 && !templeHit) || !e.isAlive()) {
            return;
        }
        if (e instanceof Player && !net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST juggle player hurt {} by {} src={}", event.getNewDamage(), by == null ? "-" : by.getName().getString(), event.getSource().getMsgId());
        }
        if (by == null || by == e) {
            return;
        }
        long now = now(e);
        boolean katana = by.getMainHandItem().getItem() instanceof KatanaItem;
        boolean temple = by instanceof TempleBoss || by instanceof TempleMinion;
        Trap t = TRAPS.get(e.getId());
        if (t != null && t.e == e) {
            // caught: every blow gives a new reaction and keeps the combo going
            t.hits++;
            t.lastHit = now;
            t.by = by;
            t.until = Math.min(Math.max(t.until, now + 22), t.maxEnd);
            if (e.onGround() && t.slamUntil < now) {
                int pose = new int[] {BACK, FOLD, SPIN, ROLL}[t.hits % 4];
                react(e, pose, 9);
                Vec3 away = e.position().subtract(by.position()).multiply(1, 0, 1).normalize().scale(0.22);
                push(e, motion(e).add(away));
            } else if (!e.onGround()) {
                react(e, t.hits % 2 == 0 ? TUMBLE : SPIN, 10);
                Vec3 v = motion(e);
                push(e, new Vec3(v.x * 0.3, Math.max(v.y, 0.26), v.z * 0.3));
            }
            if (e instanceof TempleBoss b && t.hits >= (b.kind.boss ? 7 : 9)) {
                escape(e, b.kind.theme, by);
            }
            return;
        }
        if (e instanceof TempleMinion && katana && by instanceof Player) {
            // servants reel under katana blows
            Trap n = catchIt(e, by, 10);
            if (n != null) {
                n.lastHit = now;
                react(e, new int[] {BACK, FOLD, SPIN}[e.getRandom().nextInt(3)], 9);
            }
            return;
        }
        if (e instanceof ServerPlayer && temple) {
            // the bosses' blows stagger players
            Trap n = catchIt(e, by, by instanceof TempleBoss ? 10 : 7);
            if (n != null) {
                n.lastHit = now;
                n.hits++;
                react(e, new int[] {BACK, FOLD, SPIN, ROLL}[n.hits % 4], 10);
                Vec3 away = e.position().subtract(by.position()).multiply(1, 0, 1).normalize().scale(0.35);
                e.setDeltaMovement(e.getDeltaMovement().add(away.x, 0.12, away.z));
                e.hurtMarked = true;
            }
        }
    }

    @SubscribeEvent
    public static void noSwing(AttackEntityEvent event) {
        if (trapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void noUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && trapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ time

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        long gt = event.getServer().overworld().getGameTime();
        if (gt % 2 == 0) {
            for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
                Deque<Vec3> d = TRAIL.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
                d.addLast(p.position());
                while (d.size() > 20) {
                    d.pollFirst();
                }
            }
        }
        if (TRAPS.isEmpty()) {
            return;
        }
        for (Trap t : List.copyOf(TRAPS.values())) {
            LivingEntity e = t.e;
            long now = now(e);
            if (!e.isAlive() || e.isRemoved()) {
                release(t, false);
                continue;
            }
            if (t.sim) {
                // the caught mob's own fall: gravity, air drag, and it hangs while the blows keep coming
                Vec3 v = t.vel;
                if (t.slamUntil > now) {
                    v = new Vec3(0, Math.min(v.y, -1.4), 0);
                } else {
                    v = new Vec3(v.x * 0.7, (v.y - 0.08) * 0.98, v.z * 0.7);
                    if (now - t.lastHit < 16 && v.y < -0.05) {
                        v = new Vec3(v.x, -0.05, v.z);
                    }
                }
                e.move(net.minecraft.world.entity.MoverType.SELF, v);
                if (e.onGround() && v.y < 0) {
                    v = new Vec3(v.x * 0.5, 0, v.z * 0.5);
                }
                t.vel = v;
            }
            if (t.slamUntil > now) {
                if (e.onGround()) {
                    // driven into the ground: a crater ring, and the caught lies there a moment
                    t.slamUntil = 0;
                    t.downUntil = now + 22;
                    t.until = Math.max(t.until, now + 22);
                    t.maxEnd = Math.max(t.maxEnd, t.until);
                    react(e, DOWN, 22);
                    if (e.level() instanceof ServerLevel l) {
                        Theme th = t.by != null && t.by.getMainHandItem().getItem() instanceof KatanaItem k ? k.theme() : Theme.LUNAR;
                        KLNetwork.fx(l, FxPayload.RING, e.position().add(0, 0.1, 0), new Vec3(0, 1, 0), 4.0F, 0, th, 12);
                        KLNetwork.fx(l, FxPayload.SHAKE, e.position(), Vec3.ZERO, 0.5F, 0, th, 8);
                        l.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
                        if (t.by != null) {
                            KLEffects.hurt(t.by, e, KLEffects.baseDamage(t.by) * 0.8F);
                        }
                    }
                } else if (!t.sim) {
                    e.setDeltaMovement(0, Math.min(e.getDeltaMovement().y, -1.4), 0);
                    e.hurtMarked = true;
                }
                continue;
            }
            if (!t.sim && !e.onGround() && now - t.lastHit < 16) {
                // hangs in the air while the blows keep coming
                Vec3 v = e.getDeltaMovement();
                if (v.y < -0.05) {
                    e.setDeltaMovement(v.x * 0.6, -0.05, v.z * 0.6);
                    e.hurtMarked = true;
                }
            }
            boolean done = (e instanceof Player && temple(t.by) && now >= t.until && now >= t.downUntil)
                || now >= t.maxEnd || (now >= t.until && (e.onGround() || now - t.lastHit > 30) && now >= t.downUntil);
            if (done) {
                release(t, e instanceof TempleBoss && now >= t.maxEnd);
            }
        }
    }

    static void release(Trap t, boolean worn) {
        TRAPS.remove(t.e.getId(), t);
        LivingEntity e = t.e;
        if (t.noAi && e instanceof Mob m) {
            m.setNoAi(false);
        }
        if (t.held) {
            hold(e, false);
        }
        if (e instanceof ServerPlayer && temple(t.by) && e.isAlive()) {
            protect(e, IMMUNE, now(e) + 28);
        }
        if (worn) {
            // a boss juggled to the end shakes it off for a while
            e.getPersistentData().putLong(IMMUNE, now(e) + 160);
        }
        if (e.isAlive()) {
            react(e, -1, 0);
        }
    }

    // ------------------------------------------------------------------ escape

    /** the dash key while caught: the katana's escape, or how long until it is back */
    public static boolean tryEscape(ServerPlayer p) {
        if (!trapped(p)) {
            return false;
        }
        if (waiting(p)) {
            return true;
        }
        elementalEscape(p);
        return true;
    }

    private static boolean temple(LivingEntity e) {
        return e instanceof TempleBoss || e instanceof TempleMinion;
    }

    public static boolean evading(LivingEntity e) {
        return e instanceof Player && e.getPersistentData().getLong(EVADING) > now(e);
    }

    private static void protect(LivingEntity e, String key, long until) {
        e.getPersistentData().putLong(key, Math.max(until, e.getPersistentData().getLong(key)));
    }

    private static long escapeLeft(ServerPlayer p) {
        // Cap any remaining two-minute timer from a previous version once on migration.
        long time = now(p);
        long left = p.getPersistentData().getLong(ESCAPE) - time;
        if (left > PLAYER_ESCAPE) {
            left = PLAYER_ESCAPE;
            p.getPersistentData().putLong(ESCAPE, time + left);
        }
        return left;
    }

    private static boolean waiting(ServerPlayer p) {
        long left = escapeLeft(p);
        if (left > 0) {
            p.displayClientMessage(Component.translatableWithFallback("katanaslendarias.msg.escape_wait", "Fuga em %s s", (left + 19) / 20)
                .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return true;
        }
        return false;
    }

    private static void elementalEscape(ServerPlayer p) {
        Theme t = p.getMainHandItem().getItem() instanceof KatanaItem k ? k.theme() : Theme.HAGANE;
        Trap trap = TRAPS.get(p.getId());
        escape(p, t, trap == null ? null : trap.by);
        p.displayClientMessage(Component.translatableWithFallback("katanaslendarias.msg.escape", "Fuga!").withStyle(net.minecraft.ChatFormatting.GOLD), true);
    }

    private static void playerProtection(ServerPlayer p, long time) {
        p.getPersistentData().putLong(ESCAPE, time + PLAYER_ESCAPE);
        protect(p, IFRAME, time + 20);
        protect(p, EVADING, time + 20);
        protect(p, IMMUNE, time + 60);
        p.fallDistance = 0;
    }

    /** An unarmed escape. Also usable before the first cut if a temple enemy is close. */
    public static void breakaway(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping() || waiting(p)) {
            return;
        }
        Trap trap = TRAPS.get(p.getId());
        if (trap != null && trap.e != p) {
            trap = null;
        }
        LivingEntity foe = trap == null ? null : trap.by;
        if (foe == null || !foe.isAlive() || foe.level() != p.level()) {
            foe = null;
            for (LivingEntity other : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10),
                    e -> temple(e) && !Training.partner(e) && e.isAlive() && p.distanceToSqr(e) <= 100 && p.hasLineOfSight(e))) {
                if (foe == null || p.distanceToSqr(other) < p.distanceToSqr(foe)) {
                    foe = other;
                }
            }
        }
        if (foe == null && trap == null) {
            p.displayClientMessage(Component.translatable("katanaslendarias.msg.breakaway_range"), true);
            return;
        }
        if (trap != null) {
            release(trap, false);
        }
        playerProtection(p, now(p));
        Vec3 start = p.position();
        Vec3 dir = foe == null ? Vec3.ZERO : start.subtract(foe.position()).multiply(1, 0, 1).normalize();
        if (dir.lengthSqr() < 0.01) {
            dir = Vec3.directionFromRotation(0, p.getYRot()).scale(-1);
        }
        // Slide against walls using ordinary collision. Never teleport through a block.
        if (!p.level().noCollision(p, p.getBoundingBox().expandTowards(dir.scale(1.5)))) {
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            if (!p.level().noCollision(p, p.getBoundingBox().expandTowards(side.scale(1.5)))) {
                side = side.scale(-1);
            }
            dir = side;
        }
        Vec3 destination = start.add(dir.scale(3));
        push(p, dir.scale(1.22).add(0, 0.36, 0));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
        Theme hue = p.getMainHandItem().getItem() instanceof KatanaItem katana ? katana.theme() : Theme.HAGANE;
        ServerLevel level = p.serverLevel();
        KLNetwork.fx(level, FxPayload.GHOST, start.add(0, 1, 0), dir, p.getId(), -1, hue, 12);
        KLNetwork.fx(level, FxPayload.RING, start.add(0, 0.12, 0), new Vec3(0, 1, 0), 3, 0, hue, 9);
        KLNetwork.fx(level, FxPayload.STREAK, start.add(0, 1, 0), destination.add(0, 1.2, 0), 0.15F, 0, hue, 8);
        level.playSound(null, start.x, start.y, start.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.75F, 1.6F);
        p.displayClientMessage(Component.translatable("katanaslendarias.msg.breakaway").withStyle(net.minecraft.ChatFormatting.GOLD), true);
    }

    private enum Kind { BLINK, BURST, BIND, LEAP }

    private static Kind kind(Theme t) {
        return switch (t) {
            case STORM, SHADOW, VOID, LUNAR, HOSHI, SILENT, CHRONO -> Kind.BLINK;
            case INFERNO, ATOMIC, PURPLE, AURUM, BELL, AKATSUKI, TENMA, DRAGON, PHOENIX, GRAVITY -> Kind.BURST;
            case FROST, YUKI, NATURE, ITO, VENOM, SUMI -> Kind.BIND;
            default -> Kind.LEAP;
        };
    }

    /** breaks free with the power of the katana (or of the boss's element) */
    public static void escape(LivingEntity e, Theme t, LivingEntity from) {
        if (!(e.level() instanceof ServerLevel l)) {
            return;
        }
        long now = now(e);
        if (e instanceof TempleBoss && e.getPersistentData().getLong(ESCAPE) > now) {
            return;
        }
        if (e instanceof ServerPlayer sp) {
            playerProtection(sp, now);
        } else {
            e.getPersistentData().putLong(ESCAPE, now + ESCAPE_COOLDOWN);
        }
        Trap trap = TRAPS.get(e.getId());
        if (trap != null && trap.e == e) {
            release(trap, false);
        }
        boolean boss = e instanceof TempleBoss b && b.kind.boss;
        protect(e, IFRAME, now + (boss ? 24 : 18));
        protect(e, IMMUNE, now + 40);
        Vec3 from0 = e.position();
        Vec3 away = from == null ? e.getLookAngle().multiply(-1, 0, -1) : e.position().subtract(from.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : away.normalize();
        KLNetwork.fx(l, FxPayload.GHOST, from0.add(0, 1, 0), away, e.getId(), -1, t, 14);
        KLNetwork.fx(l, FxPayload.FLASH, from0, Vec3.ZERO, 0.25F, 0, t, 6);
        l.playSound(null, from0.x, from0.y, from0.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.5F);
        double reach = boss ? 6.0 : 4.5;
        switch (kind(t)) {
            case BLINK -> {
                Vec3 to = t == Theme.CHRONO && e instanceof ServerPlayer sp && TRAIL.containsKey(sp.getUUID()) ? TRAIL.get(sp.getUUID()).peekFirst() : safeSpot(e, from0.add(away.scale(7)));
                if (to == null) {
                    to = safeSpot(e, from0.add(away.scale(7)));
                }
                e.teleportTo(to.x, to.y, to.z);
                e.setDeltaMovement(Vec3.ZERO);
                KLNetwork.fx(l, FxPayload.STREAK, from0.add(0, 1, 0), to.add(0, 1, 0), 0.12F, 0, t, 12);
                KLNetwork.fx(l, FxPayload.GHOST, to.add(0, 1, 0), away, e.getId(), -1, t, 14);
                if (t == Theme.STORM) {
                    KLNetwork.fx(l, FxPayload.LIGHTNING, from0.add(0, 18, 0), from0, 1, 0, t, 10);
                    for (LivingEntity x : KLEffects.enemiesAround(e, from0, reach)) {
                        KLEffects.hurt(e, x, KLEffects.baseDamage(e) * 0.8F);
                    }
                }
                if (t == Theme.SILENT || t == Theme.SHADOW) {
                    e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
                }
                if (t == Theme.CHRONO) {
                    e.heal(e.getMaxHealth() * 0.08F);
                }
            }
            case BURST -> {
                KLNetwork.fx(l, FxPayload.RING, from0.add(0, 0.2, 0), new Vec3(0, 1, 0), (float) reach + 1.5F, 0, t, 12);
                KLNetwork.fx(l, FxPayload.BLAST, from0.add(0, 1, 0), Vec3.ZERO, (float) reach * 0.7F, 1, t, 14);
                l.playSound(null, from0.x, from0.y, from0.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.2F);
                for (LivingEntity x : KLEffects.enemiesAround(e, from0, reach)) {
                    Vec3 push = x.position().subtract(from0).multiply(1, 0, 1).normalize().scale(boss ? 1.5 : 1.2);
                    push(x, new Vec3(push.x, 0.5, push.z));
                    KLEffects.hurt(e, x, KLEffects.baseDamage(e) * (t == Theme.TENMA || t == Theme.ATOMIC ? 1.2F : 0.7F));
                    switch (t) {
                        case INFERNO, PHOENIX, DRAGON -> x.igniteForSeconds(5);
                        case AURUM -> x.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                        case BELL -> catchIt(x, e, 26);
                        case TENMA -> x.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                        case AKATSUKI -> x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                        default -> {
                        }
                    }
                }
                if (t == Theme.PHOENIX) {
                    e.heal(e.getMaxHealth() * 0.15F);
                }
                e.setDeltaMovement(away.x * 0.6, 0.45, away.z * 0.6);
                e.hurtMarked = true;
            }
            case BIND -> {
                KLNetwork.fx(l, FxPayload.RING, from0.add(0, 0.1, 0), new Vec3(0, 1, 0), (float) reach + 1, 0, t, 16);
                for (LivingEntity x : KLEffects.enemiesAround(e, from0, reach)) {
                    Trap held = catchIt(x, e, boss ? 36 : 30);
                    if (held != null) {
                        react(x, FOLD, 12);
                    }
                    switch (t) {
                        case FROST, YUKI -> {
                            x.setTicksFrozen(Math.max(x.getTicksFrozen(), 200));
                            x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                        }
                        case NATURE, ITO -> x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                        case VENOM -> x.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                        case SUMI -> x.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                        default -> {
                        }
                    }
                    KLNetwork.fx(l, FxPayload.CUT_X, x.position().add(0, x.getBbHeight() * 0.5, 0), away, 1.0F, 0, t, 10);
                }
                e.setDeltaMovement(away.x * 0.9, 0.35, away.z * 0.9);
                e.hurtMarked = true;
            }
            case LEAP -> {
                if (t == Theme.TIDE) {
                    KLNetwork.fx(l, FxPayload.WAVE, from0.subtract(away.scale(2)), from0.add(away.scale(6)), 2.5F, 1.6F, t, 16);
                } else {
                    KLNetwork.fx(l, FxPayload.TORNADO, from0, Vec3.ZERO, 5.0F, 2.0F, t, 16);
                }
                for (LivingEntity x : KLEffects.enemiesAround(e, from0, reach - 1)) {
                    Vec3 push = x.position().subtract(from0).multiply(1, 0, 1).normalize().scale(0.9);
                    push(x, new Vec3(push.x, 0.3, push.z));
                }
                e.setDeltaMovement(away.x * 1.3, 0.95, away.z * 1.3);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
                if (t == Theme.CRYSTAL || t == Theme.DOMINION) {
                    e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, false, false));
                }
            }
        }
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST juggle escape {} {} {}", e.getName().getString(), t, kind(t));
        }
    }

    /** a free spot near the wanted place, on the ground */
    private static Vec3 safeSpot(LivingEntity e, Vec3 want) {
        ServerLevel l = (ServerLevel) e.level();
        for (int dy = 2; dy >= -4; dy--) {
            Vec3 at = new Vec3(want.x, Math.floor(e.getY()) + dy, want.z);
            AABB box = e.getBoundingBox().move(at.subtract(e.position()));
            if (l.noCollision(e, box) && !l.noCollision(e, box.move(0, -0.5, 0))) {
                return at;
            }
        }
        return e.position();
    }
}
