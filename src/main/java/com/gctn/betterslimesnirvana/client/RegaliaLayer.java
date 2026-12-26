package com.gctn.betterslimesnirvana.client;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Slime;

final class RegaliaLayer extends RenderLayer<Slime, SlimeModel<Slime>> {
    private final ModelPart model;
    private final ResourceLocation texture;

    RegaliaLayer(SlimeRenderer parent, EntityRendererProvider.Context context, ModelLayerLocation layer) {
        super(parent);
        model = context.bakeLayer(layer);
        texture = BetterSlimesNirvana.id("textures/entity/" + layer.getModel().getPath() + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Slime slime, float limbSwing,
            float limbAmount, float partialTick, float age, float yaw, float pitch) {
        if (slime.isInvisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(slime)) {
            return;
        }
        RenderType renderType = slime.isInvisible() ? RenderType.outline(texture) : RenderType.entityCutoutNoCull(texture);
        pose.pushPose();
        // 史莱姆渲染器已处理跳跃伸缩。配饰以十六像素宽的身体建模，原版外层宽八单位。
        // 让帽檐略微伸出外壳，防止透明层与金属内壁处于同一平面时闪烁。
        pose.translate(0.0F, 1.502F, 0.0F);
        pose.scale(0.502F, 0.5F, 0.502F);
        model.render(pose, buffers.getBuffer(renderType), light, LivingEntityRenderer.getOverlayCoords(slime, 0.0F));
        pose.popPose();
    }
}
