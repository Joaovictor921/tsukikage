package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.SmithEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** the smith of the villages: a man in a work kimono with a leather apron */
public class SmithRenderer extends HumanoidMobRenderer<SmithEntity, PlayerModel<SmithEntity>> {
    private static final ResourceLocation SKIN = KatanasLendarias.id("textures/entity/smith.png");

    public SmithRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SmithEntity e) {
        return SKIN;
    }
}
