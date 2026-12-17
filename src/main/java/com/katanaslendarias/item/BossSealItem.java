package com.katanaslendarias.item;

import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.registry.KLData;
import com.katanaslendarias.registry.KLEntities;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The seal a fallen lord leaves behind. Broken on the ground it calls him back, and every time he has fallen he comes back
 * stronger: this is how the fights go on once every temple is cleared.
 */
public class BossSealItem extends Item {
    public BossSealItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Item item, BossKind kind) {
        ItemStack s = new ItemStack(item);
        s.set(KLData.BOSS.get(), kind.id);
        return s;
    }

    @Nullable
    public static BossKind kind(ItemStack s) {
        String id = s.get(KLData.BOSS.get());
        if (id == null) {
            return null;
        }
        for (BossKind k : BossKind.values()) {
            if (k.id.equals(id)) {
                return k;
            }
        }
        return null;
    }

    @Override
    public Component getName(ItemStack stack) {
        BossKind k = kind(stack);
        return k == null ? super.getName(stack) : Component.translatable("item.katanaslendarias.boss_seal.of", KLEntities.boss(k).getDescription());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BossKind kind = kind(ctx.getItemInHand());
        if (kind == null || kind == BossKind.SHUTEN) {
            return InteractionResult.PASS;
        }
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        Vec3 at = Vec3.atBottomCenterOf(ctx.getClickedPos().above());
        Player p = ctx.getPlayer();
        if (!level.getEntitiesOfClass(TempleBoss.class, new AABB(at, at).inflate(128), b -> b.kind == kind && b.isAlive()).isEmpty()) {
            if (p != null) {
                p.displayClientMessage(Component.translatable("item.katanaslendarias.boss_seal.busy").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }
        TempleBoss.ritual(level, at, kind, false);
        if (p == null || !p.getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.katanaslendarias.boss_seal.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.katanaslendarias.boss_seal.use").withStyle(ChatFormatting.DARK_RED));
    }
}
