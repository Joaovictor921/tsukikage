package com.katanaslendarias.net;

import com.katanaslendarias.combat.Juggle;
import com.katanaslendarias.item.Theme;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class KLNetwork {
    private KLNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(LessonPayload.TYPE, LessonPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.LessonHud.receive(payload.step())));
        registrar.playToClient(FxPayload.TYPE, FxPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.fx.FxClient.spawn(payload)));
        registrar.playToClient(UltPayloads.Sync.TYPE, UltPayloads.Sync.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.KLHud.sync(payload.charge(), payload.aim())));
        registrar.playToClient(UltPayloads.FugaCue.TYPE, UltPayloads.FugaCue.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.FugaVoice.cue(payload.stage(), payload.entity())));
        registrar.playToClient(PowerPayloads.Cooldown.TYPE, PowerPayloads.Cooldown.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.KLHud.cooldown(payload.slot(), payload.left(), payload.total())));
        registrar.playToClient(SamuraiPayload.TYPE, SamuraiPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.SamuraiClient.receive(payload)));
        registrar.playToClient(SkillPayloads.Sync.TYPE, SkillPayloads.Sync.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.SkillClient.receive(payload.data())));
        registrar.playToServer(SkillPayloads.Learn.TYPE, SkillPayloads.Learn.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof net.minecraft.server.level.ServerPlayer sp) {
                    com.katanaslendarias.skill.SamuraiSkills.learn(sp, payload.node());
                }
            }));
        registrar.playToServer(PowerPayloads.Request.TYPE, PowerPayloads.Request.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof net.minecraft.server.level.ServerPlayer sp) {
                    if (payload.slot() >= 11 && payload.slot() <= 18) {
                        com.katanaslendarias.combat.Training.input(sp, payload.slot());
                        return;
                    }
                    // every power key: the skill tree may shorten the cooldown it starts
                    com.katanaslendarias.skill.SamuraiSkills.around(sp, () -> request(sp, payload.slot()));
                    if (payload.slot() == 0 || payload.slot() == Juggle.BREAKAWAY_SLOT) {
                        long left = sp.getPersistentData().getLong("katanaslendarias_escape_cd") - sp.level().getGameTime();
                        if (left > 0 && left <= 300) {
                            PacketDistributor.sendToPlayer(sp, new PowerPayloads.Cooldown(10, (int) left, 300));
                        }
                    }
                }
            }));
        registrar.playToClient(JugglePayload.TYPE, JugglePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.client.JuggleClient.receive(payload)));
        registrar.playToServer(AirPayload.TYPE, AirPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof net.minecraft.server.level.ServerPlayer sp) {
                    com.katanaslendarias.combat.ComboArts.airClick(sp);
                }
            }));
        registrar.playToServer(ParryPayload.TYPE, ParryPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof net.minecraft.server.level.ServerPlayer sp) {
                    com.katanaslendarias.combat.Parry.press(sp);
                }
            }));
        registrar.playToServer(StancePayload.TYPE, StancePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> com.katanaslendarias.combat.Stance.set(context.player(), payload.back())));
        registrar.playToServer(UltPayloads.Request.TYPE, UltPayloads.Request.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof net.minecraft.server.level.ServerPlayer sp) {
                    if (com.katanaslendarias.combat.Juggle.trapped(sp)) {
                        return;
                    }
                    if (payload.target() == -1 && com.katanaslendarias.combat.WandererArts.holding(sp)) {
                        com.katanaslendarias.skill.SamuraiSkills.around(sp, () -> com.katanaslendarias.combat.WandererArts.use(sp, com.katanaslendarias.combat.WandererArts.KEY_V));
                    } else {
                        com.katanaslendarias.combat.KLUltimates.tryUltimate(sp, payload.target());
                    }
                }
            }));
    }

    /** a power key from the client: dash, katana powers, armour powers */
    private static void request(net.minecraft.server.level.ServerPlayer sp, int slot) {
        if (slot == Juggle.BREAKAWAY_SLOT) {
            Juggle.breakaway(sp);
            return;
        }
        if (slot != 0 && Juggle.trapped(sp)) {
            // While caught, allow only the dedicated escape or the katana escape.
            return;
        }
        if (com.katanaslendarias.combat.WandererArts.holding(sp) && (slot == 1 || slot == 2 || slot == 7)) {
            // the Wanderer's Katana: its four slots of techniques
            com.katanaslendarias.combat.WandererArts.use(sp, slot);
        } else if (slot == com.katanaslendarias.combat.TenmaArts.KEY && com.katanaslendarias.combat.TenmaArts.holding(sp)) {
            // the third power of the four-star katanas
            com.katanaslendarias.combat.TenmaArts.use(sp);
        } else if (slot >= 3 && slot < 7) {
            com.katanaslendarias.combat.ArmorPowers.use(sp, slot - 3);
        } else if (slot == 9) {
            // the fifth power of the four-star armour
            com.katanaslendarias.combat.ArmorPowers.use(sp, 4);
        } else {
            if (slot == 0) {
                com.katanaslendarias.combat.ComboArts.dash(sp, () -> com.katanaslendarias.combat.KLPowers.use(sp, 0));
            } else {
                com.katanaslendarias.combat.KLPowers.use(sp, slot);
            }
        }
    }

    public static void fx(ServerLevel level, int kind, Vec3 pos, Vec3 vec, float a, float b, Theme theme, int life) {
        fx(level, kind, pos, vec, a, b, theme.palette(), life);
    }

    /** palette: 0-3 katana themes, 4 white, 5 black, 6 fire, 7 night sky */
    public static void fx(ServerLevel level, int kind, Vec3 pos, Vec3 vec, float a, float b, int palette, int life) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 256.0, new FxPayload(kind, pos, vec, a, b, palette, life));
    }

    public static void cine(net.minecraft.server.level.ServerPlayer p, int stage, Vec3 pos, float a, Theme theme, int life) {
        PacketDistributor.sendToPlayer(p, new FxPayload(FxPayload.CINE, pos, Vec3.ZERO, a, stage, theme.ordinal(), life));
    }
}
