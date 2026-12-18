package com.katanaslendarias.skill;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.entity.TempleMinion;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.net.PowerPayloads;
import com.katanaslendarias.net.SkillPayloads;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The samurai's skill tree. Fighting gives experience (more for stronger foes, most for the lords); every level gives a point to
 * spend on one of four paths of five steps each, learned in order: the Sword, Defence, Speed and Spirit. Key U opens the tree.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class SamuraiSkills {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, KatanasLendarias.MODID);
    public static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("samurai_skills",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());
    public static final int MAX_LEVEL = 40;

    /** the steps of the four paths, in order; the last of each costs two points */
    public enum Node {
        SWORD_1(0), SWORD_2(0), SWORD_3(0), SWORD_4(0), SWORD_5(0),
        GUARD_1(1), GUARD_2(1), GUARD_3(1), GUARD_4(1), GUARD_5(1),
        SPEED_1(2), SPEED_2(2), SPEED_3(2), SPEED_4(2), SPEED_5(2),
        SPIRIT_1(3), SPIRIT_2(3), SPIRIT_3(3), SPIRIT_4(3), SPIRIT_5(3);

        public final int path;

        Node(int path) {
            this.path = path;
        }

        public int step() {
            return this.ordinal() % 5;
        }

        public int cost() {
            return step() == 4 ? 2 : 1;
        }

        public String id() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final ResourceLocation DAMAGE = KatanasLendarias.id("skill_damage"), ARMOR = KatanasLendarias.id("skill_armor"),
        HEALTH = KatanasLendarias.id("skill_health"), MOVE = KatanasLendarias.id("skill_move"), ATTACK_SPEED = KatanasLendarias.id("skill_attack_speed");
    private static final String SAVED = "katanaslendarias_last_breath", PHANTOM = "katanaslendarias_phantom_step";

    private SamuraiSkills() {
    }

    // ------------------------------------------------------------------ data

    public static CompoundTag data(Player p) {
        return p.getData(DATA);
    }

    public static boolean has(Player p, Node n) {
        return data(p).getBoolean(n.id());
    }

    public static int level(CompoundTag d) {
        return d.getInt("level");
    }

    /** experience needed to go from this level to the next */
    public static int need(int level) {
        return 80 + level * 45;
    }

    public static int spent(CompoundTag d) {
        int s = 0;
        for (Node n : Node.values()) {
            s += d.getBoolean(n.id()) ? n.cost() : 0;
        }
        return s;
    }

    public static int points(CompoundTag d) {
        return level(d) - spent(d);
    }

    /** can this step be learned now: not yet known, the one before it known, and enough points */
    public static boolean canLearn(CompoundTag d, Node n) {
        if (d.getBoolean(n.id()) || points(d) < n.cost()) {
            return false;
        }
        return n.step() == 0 || d.getBoolean(Node.values()[n.ordinal() - 1].id());
    }

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new SkillPayloads.Sync(data(p).copy()));
    }

    /** a step chosen on the screen (sent by the client) */
    public static void learn(ServerPlayer p, int node) {
        if (node < 0 || node >= Node.values().length) {
            return;
        }
        Node n = Node.values()[node];
        CompoundTag d = data(p);
        if (!canLearn(d, n)) {
            return;
        }
        d.putBoolean(n.id(), true);
        p.setData(DATA, d);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        apply(p);
        sync(p);
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST skills learned {} (points left {})", n.id(), points(d));
        }
    }

    /** experience from a fight */
    public static void gain(ServerPlayer p, int xp) {
        CompoundTag d = data(p);
        int level = level(d);
        if (level >= MAX_LEVEL || xp <= 0) {
            return;
        }
        int have = d.getInt("xp") + xp;
        boolean up = false;
        while (level < MAX_LEVEL && have >= need(level)) {
            have -= need(level);
            level++;
            up = true;
        }
        d.putInt("xp", have);
        d.putInt("level", level);
        p.setData(DATA, d);
        if (up) {
            p.displayClientMessage(Component.translatable("katanaslendarias.msg.skill_level", level, points(d)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.8F);
            KLNetwork.fx(p.serverLevel(), com.katanaslendarias.net.FxPayload.RING, p.position().add(0, 0.1, 0), new Vec3(0, 1, 0), 3.0F, 0,
                com.katanaslendarias.item.Theme.AURUM, 14);
        }
        sync(p);
    }

    /** a debug and test helper: grant levels at once */
    public static void grantLevels(ServerPlayer p, int levels) {
        CompoundTag d = data(p);
        d.putInt("level", Math.min(MAX_LEVEL, level(d) + levels));
        p.setData(DATA, d);
        sync(p);
    }

    // ------------------------------------------------------------------ the effects that are attributes

    private static void modifier(Player p, net.minecraft.core.Holder<Attribute> attr, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance a = p.getAttribute(attr);
        if (a == null) {
            return;
        }
        if (amount == 0) {
            a.removeModifier(id);
        } else {
            a.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    public static void apply(Player p) {
        modifier(p, Attributes.ATTACK_DAMAGE, DAMAGE, (has(p, Node.SWORD_1) ? 0.08 : 0) + (has(p, Node.SWORD_3) ? 0.12 : 0), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(p, Attributes.ARMOR, ARMOR, has(p, Node.GUARD_1) ? 3 : 0, AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.MAX_HEALTH, HEALTH, has(p, Node.GUARD_2) ? 6 : 0, AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.MOVEMENT_SPEED, MOVE, (has(p, Node.SPEED_1) ? 0.06 : 0) + (has(p, Node.SPEED_5) ? 0.08 : 0), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(p, Attributes.ATTACK_SPEED, ATTACK_SPEED, (has(p, Node.SPEED_2) ? 0.08 : 0) + (has(p, Node.SPEED_5) ? 0.08 : 0), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            apply(p);
            sync(p);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            apply(p);
            sync(p);
        }
    }

    // ------------------------------------------------------------------ experience

    @SubscribeEvent
    public static void kill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getEntity() == p) {
            return;
        }
        LivingEntity dead = event.getEntity();
        int xp;
        if (dead instanceof TempleBoss b) {
            xp = b.kind.boss ? 400 : 140;
        } else if (dead instanceof TempleMinion) {
            xp = 18;
        } else if (dead instanceof Enemy) {
            xp = Math.max(3, (int) (dead.getMaxHealth() / 2.5F));
        } else if (dead instanceof Player) {
            xp = 40;
        } else {
            xp = 0;
        }
        gain(p, xp);
        if (has(p, Node.SPIRIT_3)) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        }
        if (has(p, Node.SPIRIT_5)) {
            com.katanaslendarias.combat.KLUltimates.setCharge(p, com.katanaslendarias.combat.KLUltimates.charge(p) + 6);
        }
    }

    // ------------------------------------------------------------------ the effects in a fight

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void blows(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer p && target != p) {
            float amount = event.getAmount();
            if (has(p, Node.SWORD_2) && p.getRandom().nextFloat() < 0.15F) {
                // a critical cut
                amount *= 1.5F;
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
            }
            if (has(p, Node.SWORD_5)) {
                if (target instanceof TempleBoss) {
                    amount *= target.getHealth() < target.getMaxHealth() * 0.2F ? 1.25F : 1.0F;
                } else if (!(target instanceof Player) && target.getHealth() < target.getMaxHealth() * 0.2F) {
                    // the final cut: the weak fall at once
                    amount = Math.max(amount, target.getHealth() + 1);
                }
            }
            event.setAmount(amount);
        }
        if (target instanceof ServerPlayer p && has(p, Node.GUARD_4)) {
            event.setAmount(event.getAmount() * 0.9F);
        }
    }

    @SubscribeEvent
    public static void dealt(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() != p) {
            float dealt = event.getNewDamage();
            if (has(p, Node.SWORD_4)) {
                // the thirst of the blade
                p.heal(dealt * 0.05F);
            }
            float bonus = (has(p, Node.SPIRIT_1) ? 0.2F : 0) + (has(p, Node.SPIRIT_5) ? 0.4F : 0);
            if (bonus > 0 && p.getMainHandItem().getItem() instanceof com.katanaslendarias.item.KatanaItem) {
                com.katanaslendarias.combat.KLUltimates.setCharge(p, com.katanaslendarias.combat.KLUltimates.charge(p) + dealt * bonus);
            }
        }
    }

    /** the last breath: once every five minutes, a blow that would kill leaves one heart */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void lastBreath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !has(p, Node.GUARD_5) || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        long now = p.level().getGameTime();
        if (p.getPersistentData().getLong(SAVED) > now) {
            return;
        }
        event.setCanceled(true);
        p.setHealth(2.0F);
        p.getPersistentData().putLong(SAVED, now + 6000);
        p.getPersistentData().putLong("katanaslendarias_iframe", now + 40);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2));
        p.displayClientMessage(Component.translatable("katanaslendarias.msg.last_breath").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    /** the parry window, longer with a keen eye */
    public static int parryWindow(Player p) {
        return has(p, Node.GUARD_3) ? 9 : 6;
    }

    // ------------------------------------------------------------------ shorter cooldowns

    private static final String CD = "katanaslendarias_cd_", ESCAPE = "katanaslendarias_escape_cd";

    /**
     * Runs a power key and then shortens the cooldowns it started: Spirit for the powers of katanas and armours, Speed for the dash
     * and for the escape.
     */
    public static void around(ServerPlayer p, Runnable use) {
        CompoundTag pd = p.getPersistentData();
        Map<String, Long> before = new HashMap<>();
        for (String k : pd.getAllKeys()) {
            if (k.startsWith(CD) || k.equals(ESCAPE)) {
                before.put(k, pd.getLong(k));
            }
        }
        use.run();
        long now = p.level().getGameTime();
        float powers = (has(p, Node.SPIRIT_2) ? 0.1F : 0) + (has(p, Node.SPIRIT_4) ? 0.1F : 0);
        for (String k : java.util.List.copyOf(pd.getAllKeys())) {
            if (!(k.startsWith(CD) || k.equals(ESCAPE))) {
                continue;
            }
            long end = pd.getLong(k);
            if (end <= now || end == before.getOrDefault(k, 0L)) {
                continue;
            }
            float cut = k.equals(ESCAPE) ? (has(p, Node.SPEED_4) ? 0.4F : 0) : k.equals(CD + "0") ? (has(p, Node.SPEED_3) ? 0.3F : 0) : powers;
            if (cut <= 0) {
                continue;
            }
            int left = (int) ((end - now) * (1 - cut));
            pd.putLong(k, now + left);
            int slot = slot(k);
            if (slot >= 0) {
                PacketDistributor.sendToPlayer(p, new PowerPayloads.Cooldown(slot, left, left));
            }
        }
        if (has(p, Node.SPEED_5) && pd.getLong(CD + "0") > before.getOrDefault(CD + "0", 0L) && pd.getLong(CD + "0") > now) {
            // the phantom step: a moment unseen after the dash
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false));
        }
    }

    /** the HUD slot of a cooldown key, or -1 */
    private static int slot(String k) {
        String s = k.substring(CD.length());
        if (s.equals("tenma")) {
            return 7;
        }
        if (s.startsWith("armor")) {
            int u = s.indexOf('_');
            return u < 0 ? -1 : com.katanaslendarias.combat.ArmorPowers.slot(Integer.parseInt(s.substring(u + 1)));
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 100 == 0) {
            apply(p);
        }
    }
}
