package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** Faceted stag: a shard-ridged back and branching antlers like a broken window. */
public final class StagModel extends EntityModel<LivingEntityRenderState> {
	private final ModelPart neck;
	private final ModelPart body;
	private final ModelPart[] legs = new ModelPart[4];

	public StagModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		for (int i = 0; i < 4; i++) {
			legs[i] = root.getChild("leg" + i);
		}
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -5, -10, 10, 10, 20), PartPose.offset(0, 6, 0));
		for (int i = 0; i < 5; i++) {
			body.addOrReplaceChild("ridge" + i, CubeListBuilder.create().texOffs(24, 34).addBox(-1.5F, -6 - (i % 2) * 2, -1, 3, 7 + (i % 2) * 2, 2),
				PartPose.offsetAndRotation(0, -4, -7 + i * 3.6F, -0.55F, 0, (i % 2 == 0 ? 1 : -1) * 0.22F));
		}
		body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(24, 34).addBox(-1, 0, 0, 2, 8, 2), PartPose.offsetAndRotation(0, -3, 9.5F, 0.6F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(60, 0).addBox(-2.5F, -12, -2.5F, 5, 14, 5), PartPose.offsetAndRotation(0, -2, -8.5F, 0.5F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(60, 20).addBox(-3, -3, -7, 6, 6, 10)
			.texOffs(60, 36).addBox(-1.8F, -1, -11, 3.6F, 3.6F, 4), PartPose.offsetAndRotation(0, -12, 0, -0.4F, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			String name = side < 0 ? "r" : "l";
			PartDefinition beam = head.addOrReplaceChild("antler_" + name, CubeListBuilder.create().texOffs(16, 34).addBox(-0.8F, -14, -0.8F, 1.6F, 14, 1.6F),
				PartPose.offsetAndRotation(side * 2, -2.5F, 0, -0.35F, 0, side * 0.6F));
			for (int t = 0; t < 4; t++) {
				beam.addOrReplaceChild("tine" + t, CubeListBuilder.create().texOffs(16, 34).addBox(-0.6F, -7 + t, -0.6F, 1.2F, 7 - t, 1.2F),
					PartPose.offsetAndRotation(0, -4 - t * 3, 0, (t % 2 == 0 ? -0.9F : 0.7F), 0, side * (0.7F - t * 0.35F)));
			}
		}
		for (int i = 0; i < 4; i++) {
			root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(0, 32).addBox(-1.5F, 0, -1.5F, 3, 14, 3), PartPose.offset(i % 2 == 0 ? -3.4F : 3.4F, 10, i < 2 ? -7.5F : 7.5F));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		float stride = Math.min(1, state.walkAnimationSpeed);
		for (int i = 0; i < 4; i++) {
			legs[i].xRot = Mth.cos(state.walkAnimationPos * 0.5F + (i == 0 || i == 3 ? 0 : Mth.PI)) * stride * 0.95F;
		}
		body.y += Mth.sin(state.ageInTicks * 0.06F) * 0.35F;
		neck.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F + stride * 0.35F;
		neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
	}
}
