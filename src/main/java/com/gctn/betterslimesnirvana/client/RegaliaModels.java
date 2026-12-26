package com.gctn.betterslimesnirvana.client;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

final class RegaliaModels {
    static final ModelLayerLocation CROWN = new ModelLayerLocation(BetterSlimesNirvana.id("crown"), "main");
    static final ModelLayerLocation HELM = new ModelLayerLocation(BetterSlimesNirvana.id("helm"), "main");

    private RegaliaModels() {}

    // 由 art-src/regalia 中的 Blockbench 工程导出。两件配饰共用脚底原点，偏移和缩放统一由渲染层处理。
    static LayerDefinition crown() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7F, -19F, -7F, 14F, 3F, 2F)
                .texOffs(33, 0).addBox(-3F, -20F, -7F, 6F, 1F, 2F)
                .texOffs(50, 0).addBox(-2F, -21F, -7F, 4F, 1F, 2F)
                .texOffs(63, 0).addBox(-1F, -23F, -7F, 2F, 2F, 2F)
                .texOffs(72, 0).addBox(-2F, -20F, -8F, 4F, 3F, 1F)
                .texOffs(83, 0).addBox(-1F, -19.5F, -9F, 2F, 2F, 1F)
                .texOffs(90, 0).addBox(5F, -21F, -7F, 2F, 2F, 2F)
                .texOffs(99, 0).addBox(6F, -22F, -7F, 1F, 1F, 1F)
                .texOffs(104, 0).addBox(4F, -18F, -8F, 1F, 1F, 1F)
                .texOffs(109, 0).addBox(-7F, -21F, -7F, 2F, 2F, 2F)
                .texOffs(118, 0).addBox(-7F, -22F, -7F, 1F, 1F, 1F)
                .texOffs(123, 0).addBox(-5F, -18F, -8F, 1F, 1F, 1F)
                .texOffs(0, 6).addBox(5F, -19F, -5F, 2F, 3F, 10F)
                .texOffs(25, 6).addBox(5F, -20F, -2F, 2F, 1F, 4F)
                .texOffs(38, 6).addBox(5F, -22F, -1F, 2F, 2F, 2F)
                .texOffs(47, 6).addBox(7F, -19F, -1F, 1F, 2F, 2F)
                .texOffs(54, 6).addBox(-7F, -19F, 5F, 14F, 3F, 2F)
                .texOffs(87, 6).addBox(-3F, -20F, 5F, 6F, 1F, 2F)
                .texOffs(104, 6).addBox(-2F, -21F, 5F, 4F, 1F, 2F)
                .texOffs(117, 6).addBox(-1F, -23F, 5F, 2F, 2F, 2F)
                .texOffs(0, 20).addBox(-2F, -20F, 7F, 4F, 3F, 1F)
                .texOffs(11, 20).addBox(-1F, -19.5F, 8F, 2F, 2F, 1F)
                .texOffs(18, 20).addBox(5F, -21F, 5F, 2F, 2F, 2F)
                .texOffs(27, 20).addBox(6F, -22F, 6F, 1F, 1F, 1F)
                .texOffs(32, 20).addBox(4F, -18F, 7F, 1F, 1F, 1F)
                .texOffs(37, 20).addBox(-7F, -21F, 5F, 2F, 2F, 2F)
                .texOffs(46, 20).addBox(-7F, -22F, 6F, 1F, 1F, 1F)
                .texOffs(51, 20).addBox(-5F, -18F, 7F, 1F, 1F, 1F)
                .texOffs(56, 20).addBox(-7F, -19F, -5F, 2F, 3F, 10F)
                .texOffs(81, 20).addBox(-7F, -20F, -2F, 2F, 1F, 4F)
                .texOffs(94, 20).addBox(-7F, -22F, -1F, 2F, 2F, 2F)
                .texOffs(103, 20).addBox(-8F, -19F, -1F, 1F, 2F, 2F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition helm() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("helm", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9F, -18F, -9F, 18F, 2F, 18F)
                .texOffs(0, 21).addBox(-7F, -19F, -7F, 14F, 1F, 14F)
                .texOffs(57, 21).addBox(-9F, -16F, -9F, 18F, 3F, 1F)
                .texOffs(0, 37).addBox(-9F, -16F, 8F, 18F, 6F, 1F)
                .texOffs(39, 37).addBox(-1F, -16F, -10F, 2F, 9F, 1F)
                .texOffs(46, 37).addBox(-1F, -16F, -11F, 2F, 2F, 1F)
                .texOffs(53, 37).addBox(8F, -16F, -8F, 1F, 7F, 16F)
                .texOffs(88, 37).addBox(7F, -13F, -9F, 2F, 8F, 1F)
                .texOffs(95, 37).addBox(1F, -14F, -10F, 8F, 2F, 1F)
                .texOffs(114, 37).addBox(9F, -15F, -4F, 1F, 5F, 6F)
                .texOffs(0, 61).addBox(10F, -14F, -2F, 1F, 3F, 3F)
                .texOffs(9, 61).addBox(1F, -7F, -9F, 6F, 1F, 1F)
                .texOffs(24, 61).addBox(6F, -7F, -10F, 1F, 3F, 1F)
                .texOffs(29, 61).addBox(4F, -7F, -10F, 1F, 3F, 1F)
                .texOffs(34, 61).addBox(2F, -7F, -10F, 1F, 3F, 1F)
                .texOffs(39, 61).addBox(7F, -14F, -11F, 1F, 1F, 1F)
                .texOffs(44, 61).addBox(-9F, -16F, -8F, 1F, 7F, 16F)
                .texOffs(79, 61).addBox(-9F, -13F, -9F, 2F, 8F, 1F)
                .texOffs(86, 61).addBox(-9F, -14F, -10F, 8F, 2F, 1F)
                .texOffs(105, 61).addBox(-10F, -15F, -4F, 1F, 5F, 6F)
                .texOffs(120, 61).addBox(-11F, -14F, -2F, 1F, 3F, 3F)
                .texOffs(0, 85).addBox(-7F, -7F, -9F, 6F, 1F, 1F)
                .texOffs(15, 85).addBox(-3F, -7F, -10F, 1F, 3F, 1F)
                .texOffs(20, 85).addBox(-5F, -7F, -10F, 1F, 3F, 1F)
                .texOffs(25, 85).addBox(-7F, -7F, -10F, 1F, 3F, 1F)
                .texOffs(30, 85).addBox(-8F, -14F, -11F, 1F, 1F, 1F)
                .texOffs(35, 85).addBox(-2F, -20F, -4F, 4F, 1F, 9F)
                .texOffs(62, 85).addBox(-1F, -22F, -4F, 2F, 2F, 11F)
                .texOffs(89, 85).addBox(-1F, -23F, -3F, 2F, 1F, 12F)
                .texOffs(0, 99).addBox(-1F, -24F, -1F, 2F, 1F, 9F)
                .texOffs(23, 99).addBox(-1F, -25F, 2F, 2F, 1F, 4F)
                .texOffs(36, 99).addBox(-1F, -22F, 7F, 2F, 2F, 4F)
                .texOffs(49, 99).addBox(-1F, -20F, 10F, 2F, 2F, 2F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
}
