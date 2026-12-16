package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.ShogunBoss;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/** A body like a player's, his shogun armour drawn by the same models as the players' sets, the katana in his hand. */
public class ShogunBossRenderer extends HumanoidMobRenderer<ShogunBoss, HumanoidModel<ShogunBoss>> {
    private static final ResourceLocation SKIN = KatanasLendarias.id("textures/entity/shogun_boss.png");

    public ShogunBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.6F);
        this.addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(ShogunBoss entity) {
        return SKIN;
    }
}
