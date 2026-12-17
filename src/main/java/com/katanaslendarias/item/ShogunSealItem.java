package com.katanaslendarias.item;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleBoss;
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
        if (!level.getEntitiesOfClass(TempleBoss.class, new AABB(at, at).inflate(128), b -> b.kind == BossKind.KAGEMARU).isEmpty()) {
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

    public static void ritual(ServerLevel level, Vec3 at) {
        TempleBoss.ritual(level, at, BossKind.KAGEMARU, true);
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
