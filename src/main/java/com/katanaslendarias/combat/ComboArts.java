package com.katanaslendarias.combat;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.FxPayload;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.net.PowerPayloads;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Action-game touches on the left-click strings:
 * <ul>
 * <li>phantom strike: the finisher of every string is echoed a moment later by a spectral blade</li>
 * <li>rhythm: wait a beat in the middle of a string and click again for an iai draw and a phantom cross</li>
 * <li>launcher: the third blow of the heavy string throws the enemies up and you leap after them for air cuts</li>
 * <li>dash cancel: the dash breaks any strike, and used that way it comes back much sooner</li>
 * </ul>
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class ComboArts {
    /** a pause between these many ticks after a strike ends, mid-string, opens the rhythm finisher */
    static final int RHYTHM_MIN = 12, RHYTHM_MAX = 30;
    /** dash cooldown when it cancels a strike */
    static final int CANCEL_COOLDOWN = 20;

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private static final class State {
        long basicAt = -100;
        long idleSince = -1;
        int chain;
        boolean attacking;
        long rhythmAt = -100;
        long launchAt = -100;
        int airCuts;
        /** which string the last click belonged to: 0 normal, 1 crouch, 2 back */
        int string;
    }

    private ComboArts() {
    }

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    /** called once at start-up */
    public static void init() {
        EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(event -> {
            ServerPlayer p = event.getPlayerPatch().getOriginal();
            if (p.getMainHandItem().getItem() instanceof KatanaItem) {
                state(p).basicAt = p.level().getGameTime();
            }
        });
        EpicFightEventHooks.Animation.START_ACTION.registerEvent(event -> {
            if (event.getEntityPatch() instanceof ServerPlayerPatch patch && patch.getOriginal().getMainHandItem().getItem() instanceof KatanaItem katana) {
                started(patch.getOriginal(), katana.theme(), event.getAnimation());
            }
        });
    }

    private static void started(ServerPlayer p, Theme t, AnimationManager.AnimationAccessor<? extends StaticAnimation> anim) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        State s = state(p);
        StaticAnimation a = anim.get();
        boolean basic = now - s.basicAt <= 1 && a instanceof AttackAnimation;
        if (!basic) {
            return;
        }
        int string = Stance.low(p) ? 1 : Stance.back(p) ? 2 : 0;
        if ((s.idleSince >= 0 && now - s.idleSince > RHYTHM_MAX) || string != s.string) {
            s.chain = 0;
        }
        s.string = string;
        if (!p.onGround() && now - s.launchAt < 40 && a != KLMovesets.airOf(t).get()) {
            // after the launcher every click in the air is an air cut, up to three
            if (s.airCuts++ < 3) {
                log(p, "air", anim);
                KLPowers.later(level, 1, () -> KLPowers.play(p, KLMovesets.airOf(t)));
            }
            return;
        }
        long pause = s.idleSince < 0 ? 0 : now - s.idleSince;
        s.chain++;
        if (s.chain >= 3 && pause >= RHYTHM_MIN && pause <= RHYTHM_MAX && now - s.rhythmAt > 40 && p.onGround()) {
            // a beat of stillness, then the blade returns to the scabbard and comes out as an iai
            s.rhythmAt = now;
            s.chain = 0;
            log(p, "rhythm", anim);
            KLPowers.later(level, 1, () -> KLPowers.play(p, KLAnimations.IAI));
            KLPowers.later(level, 7, () -> phantom(p, t, true));
            return;
        }
        if (a == KLAnimations.CLEAVE.get() || (a == KLAnimations.DASH_CUT.get() && Stance.low(p))) {
            log(p, "phantom", anim);
            s.chain = 0;
            KLPowers.later(level, 6, () -> phantom(p, t, false));
            return;
        }
        if (Stance.back(p) && (a == Animations.GREATSWORD_AUTO2.get() || a == Animations.AXE_AUTO2.get())) {
            log(p, "launch", anim);
            s.launchAt = now;
            s.airCuts = 0;
            KLPowers.later(level, 5, () -> launch(p, t));
        }
    }

    /** the dash key: when it breaks a strike, it comes back much sooner and the string can go on */
    public static void dash(ServerPlayer p, Runnable use) {
        State s = state(p);
        long now = p.level().getGameTime();
        boolean breaking = s.attacking || now - s.basicAt < 12;
        long before = p.getPersistentData().getLong("katanaslendarias_cd_0");
        use.run();
        long after = p.getPersistentData().getLong("katanaslendarias_cd_0");
        if (breaking && after != before && after > now + CANCEL_COOLDOWN) {
            p.getPersistentData().putLong("katanaslendarias_cd_0", now + CANCEL_COOLDOWN);
            PacketDistributor.sendToPlayer(p, new PowerPayloads.Cooldown(0, CANCEL_COOLDOWN, CANCEL_COOLDOWN));
            s.chain = 0;
            if (!net.neoforged.fml.loading.FMLEnvironment.production) {
                KatanasLendarias.LOGGER.info("KLTEST arts cancel by dash");
            }
        }
    }

    /** the spectral echo of the finisher: a crescent of light (two crossing ones after a rhythm iai) and a second cut */
    static void phantom(ServerPlayer p, Theme t, boolean cross) {
        if (!p.isAlive()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        Vec3 f = KLEffects.forward(p);
        Vec3 c = p.position().add(f.scale(2.2)).add(0, 1.0, 0);
        KLNetwork.fx(level, FxPayload.SLASH, c, f, cross ? 35 : -20, 3.4F, t, 10);
        if (cross) {
            KLNetwork.fx(level, FxPayload.SLASH, c, f, -35, 3.4F, t, 10);
        }
        KLNetwork.fx(level, FxPayload.GHOST, p.position().add(0, 1, 0), f, p.getId(), -1, t, 12);
        KLNetwork.fx(level, FxPayload.SPARKS, c, f, 18, 0.5F, t, 10);
        level.playSound(null, c.x, c.y, c.z, com.katanaslendarias.registry.KLSounds.SWING.get(), SoundSource.PLAYERS, 1.0F, 1.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.6F);
        var hit = KLEffects.damageArea(p, c, 3.4, cross ? 1.1F : 0.6F);
        for (LivingEntity e : hit) {
            KLNetwork.fx(level, cross ? FxPayload.CUT_X : FxPayload.HIT, e.position().add(0, e.getBbHeight() * 0.55, 0), f, cross ? 1.4F : 1.0F, 0, t, 10);
        }
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST arts phantom cross={} hit={}", cross, hit.size());
        }
    }

    /** the enemies in front fly up, and the samurai leaps after them */
    static void launch(ServerPlayer p, Theme t) {
        if (!p.isAlive()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        Vec3 f = KLEffects.forward(p);
        Vec3 c = p.position().add(f.scale(2.0)).add(0, 0.8, 0);
        var up = KLEffects.enemiesAround(p, c, 3.2);
        for (LivingEntity e : up) {
            e.setDeltaMovement(e.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, 0.95, 0));
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
        }
        KLNetwork.fx(level, FxPayload.RING, p.position().add(f.scale(1.5)).add(0, 0.1, 0), new Vec3(0, 1, 0), 3.5F, 0, t, 10);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.7F);
        KLPowers.later(level, 3, () -> {
            if (p.isAlive() && p.onGround()) {
                p.setDeltaMovement(p.getDeltaMovement().multiply(0.2, 0, 0.2).add(f.scale(0.15)).add(0, 0.8, 0));
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, false, false));
            }
        });
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST arts launch up={}", up.size());
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        State s = STATES.get(p.getUUID());
        if (s == null) {
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(p, ServerPlayerPatch.class);
        boolean attacking = false;
        if (patch != null) {
            try {
                attacking = patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof AttackAnimation;
            } catch (RuntimeException ignored) {
                attacking = false;
            }
        }
        if (s.attacking && !attacking) {
            s.idleSince = p.level().getGameTime();
        } else if (attacking) {
            s.idleSince = -1;
        }
        s.attacking = attacking;
    }

    private static void log(ServerPlayer p, String what, AnimationManager.AnimationAccessor<? extends StaticAnimation> anim) {
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST arts {} {} chain={}", what, anim.get(), state(p).chain);
        }
    }
}
