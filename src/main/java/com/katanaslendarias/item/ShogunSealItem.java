package com.katanaslendarias.item;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.entity.ShogunBoss;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLEntities;
import com.katanaslendarias.registry.KLSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Broken on the ground, the seal calls Kagemaru back. */
public class ShogunSealItem extends Item {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public ShogunSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        Vec3 at = Vec3.atBottomCenterOf(ctx.getClickedPos().above());
        Player p = ctx.getPlayer();
        if (!level.getEntitiesOfClass(ShogunBoss.class, new AABB(at, at).inflate(128)).isEmpty()) {
            if (p != null) {
                p.displayClientMessage(Component.translatable("item.katanaslendarias.shogun_seal.busy").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }
        ritual(level, at);
        if (p == null || !p.getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** five seconds: the circle opens, the bell tolls three times, lightning, and he stands there */
    public static void ritual(ServerLevel level, Vec3 at) {
        KLNetwork.fx(level, GATE, at.add(0, 0.1, 0), UP, 5.5F, 0, Theme.CRIMSON, 110);
        KLNetwork.fx(level, MIST, at, UP, 12.0F, 2.5F, Theme.CRIMSON, 140);
        KLNetwork.fx(level, TINT, at, UP, 0.3F, 0, Theme.CRIMSON, 110);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            com.katanaslendarias.combat.KLPowers.later(level, i * 30, () -> {
                level.playSound(null, at.x, at.y, at.z, KLSounds.BELL_BIG.get(), SoundSource.HOSTILE, 6.0F, 0.55F + k * 0.05F);
                KLNetwork.fx(level, RING, at.add(0, 0.3, 0), UP, 10.0F + k * 2, 0, Theme.CRIMSON, 18);
                for (int q = 0; q < 4; q++) {
                    double a = q * Math.PI / 2 + k * 0.4;
                    KLNetwork.fx(level, PILLAR, at.add(Math.cos(a) * 5, 0, Math.sin(a) * 5), UP, 16.0F + k * 6, 0.5F, Theme.CRIMSON, 30);
                }
            });
        }
        com.katanaslendarias.combat.KLPowers.later(level, 92, () -> {
            for (int i = 0; i < 3; i++) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(at.x + (i - 1) * 3, at.y, at.z + (i % 2) * 2);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
            }
            ShogunBoss boss = KLEntities.SHOGUN_BOSS.get().create(level);
            if (boss == null) {
                return;
            }
            boss.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.EVENT, null);
            boss.rise();
            level.addFreshEntity(boss);
            KLNetwork.fx(level, BLAST, at, UP, 7.0F, 1, Theme.CRIMSON, 0);
            KLNetwork.fx(level, SHAKE, at, UP, 3.0F, 0, Theme.CRIMSON, 0);
            KLNetwork.fx(level, AURA, at, UP, 2.4F, 0, Theme.CRIMSON, 50);
            level.playSound(null, at.x, at.y, at.z, KLSounds.BOOM_BIG.get(), SoundSource.HOSTILE, 5.0F, 0.8F);
        });
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.katanaslendarias.shogun_seal.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.katanaslendarias.shogun_seal.use").withStyle(ChatFormatting.DARK_RED));
    }
}
