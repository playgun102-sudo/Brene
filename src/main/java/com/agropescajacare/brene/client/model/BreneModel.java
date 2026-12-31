package com.agropescajacare.brene.client.model;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import com.agropescajacare.brene.BreneModule;

public class BreneModel {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(BreneModule.id("brene"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Corpo em triângulo invertido (largo no topo, pontudo embaixo)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -14.0F, -3.0F, 12.0F, 3.0F, 6.0F) // Topo + cabelo
                .texOffs(0, 9).addBox(-5.0F, -11.0F, -3.0F, 10.0F, 3.0F, 6.0F) // Ombros do terno
                .texOffs(0, 18).addBox(-3.5F, -8.0F, -2.5F, 7.0F, 3.0F, 5.0F)  // Meio + gravata
                .texOffs(0, 26).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // Ponta inferior
                .texOffs(16, 26).addBox(-1.0F, -2.0F, -1.5F, 2.0F, 1.5F, 3.0F), // Vértice
                PartPose.offset(0.0F, 22.0F, 0.0F));

        // Braços pequenos saindo das laterais
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(36, 0).addBox(0.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offset(5.0F, -10.5F, 0.0F));

        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(44, 0).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offset(-5.0F, -10.5F, 0.0F));

        // Pernas pequenas
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(36, 8).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(1.5F, 21.0F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(44, 8).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(-1.5F, 21.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }
}
