package com.katanaslendarias.item;

import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.world.KLWorldData;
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
import net.minecraft.world.phys.Vec3;

/** The heart Shuten leaves behind. Laid on the ground, it calls the Demon King back, as long as he is not already walking the world. */
public class DemonHeartItem extends Item {
    public DemonHeartItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        Player p = ctx.getPlayer();
        KLWorldData data = KLWorldData.of(level);
        if (data.shuten() == KLWorldData.Shuten.AWAKE) {
            if (p != null) {
                p.displayClientMessage(Component.translatable("item.katanaslendarias.demon_heart.awake").withStyle(ChatFormatting.DARK_PURPLE), true);
            }
            return InteractionResult.FAIL;
        }
        TempleBoss.ritual(level, Vec3.atBottomCenterOf(ctx.getClickedPos().above()), BossKind.SHUTEN, false);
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
        tooltip.add(Component.translatable("item.katanaslendarias.demon_heart.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.katanaslendarias.demon_heart.use").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
