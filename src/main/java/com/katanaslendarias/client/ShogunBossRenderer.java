package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.entity.TempleMinion;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** A body like a player's, armour drawn by the same models as the players' sets, a blade in the hand. One skin per kind. */
public class ShogunBossRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
    public ShogunBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.6F);
        this.addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        String id = entity instanceof TempleBoss b ? b.kind.id : entity instanceof TempleMinion m ? m.kind.name().toLowerCase(java.util.Locale.ROOT) : "shogun_boss";
        return KatanasLendarias.id("textures/entity/" + id + ".png");
    }
}
