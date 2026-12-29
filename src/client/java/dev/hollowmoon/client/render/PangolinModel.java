package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Overlapping stone scales, a long tapering tail, and a small timber gate hung with two lanterns on its back. */
public final class PangolinModel extends EntityModel<ResidentRenderState> {
	private final ModelPart core;
	private final ModelPart head;
	private final ModelPart gate;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailTip;
	private final ModelPart[] lanterns = new ModelPart[2];
	private final ModelPart[] legs = new ModelPart[4];

	public PangolinModel(ModelPart root) {
		super(root);
		core = root.getChild("core");
		head = core.getChild("head");
		gate = core.getChild("gate");
		tail = core.getChild("tail");
		tailMid = tail.getChild("mid");
		tailTip = tailMid.getChild("tip");
		for (int i = 0; i < 2; i++) {
			lanterns[i] = gate.getChild("lantern" + i);
		}
		for (int i = 0; i < 4; i++) {
			legs[i] = core.getChild("leg" + i);
		}
	}

	private static CubeListBuilder plate() {
		return CubeListBuilder.create().texOffs(0, 30).addBox(-6.5F, -1.5F, 0, 13, 3, 6);
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition core = mesh.getRoot().addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -5, -9, 12, 10, 18), PartPose.offset(0, 13, 0));
		for (int i = 0; i < 5; i++) {
			core.addOrReplaceChild("plate" + i, plate(), PartPose.offsetAndRotation(0, -4.6F - (i == 2 ? 0.6F : i % 4 == 0 ? -0.4F : 0.2F), -9.5F + i * 3.7F, 0.5F, 0, 0));
			for (int side = -1; side <= 1; side += 2) {
				core.addOrReplaceChild("flank" + i + (side < 0 ? "r" : "l"), CubeListBuilder.create().texOffs(0, 30).addBox(-3, -1, 0, 7, 2, 6),
					PartPose.offsetAndRotation(side * 6.2F, -1 + (i % 2) * 1.2F, -9 + i * 3.7F, 0.48F, 0, side * 1.35F));
			}
		}
		PartDefinition head = core.addOrReplaceChild("head", CubeListBuilder.create().texOffs(62, 0).addBox(-2.5F, -2, -6, 5, 4, 7)
			.texOffs(62, 14).addBox(-1.2F, -0.4F, -12.5F, 2.4F, 2.2F, 7), PartPose.offset(0, 0.5F, -9));
		head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(0, 30).addBox(-3, -1, 0, 6, 2, 7), PartPose.offsetAndRotation(0, -1.9F, -6.6F, 0.22F, 0, 0));
		PartDefinition tail = core.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 42).addBox(-4.5F, -3, 0, 9, 6, 9), PartPose.offset(0, 0, 8));
		PartDefinition mid = tail.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(38, 42).addBox(-3, -2, 0, 6, 4, 9), PartPose.offset(0, 0.6F, 8.5F));
		mid.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(70, 42).addBox(-1.5F, -1.5F, 0, 3, 3, 8), PartPose.offset(0, 0.3F, 8.5F));
		for (int i = 0; i < 4; i++) {
			core.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(92, 0).addBox(-2, 0, -2, 4, 7, 4).texOffs(92, 12).addBox(-2, 5, -4.5F, 4, 2, 3),
				PartPose.offset(i % 2 == 0 ? -4.6F : 4.6F, 4, i < 2 ? -6 : 6));
		}
		PartDefinition gate = core.addOrReplaceChild("gate", CubeListBuilder.create().texOffs(110, 0).addBox(-6.5F, -15, -1, 2, 14, 2).texOffs(110, 0).addBox(4.5F, -15, -1, 2, 14, 2)
			.texOffs(40, 30).addBox(-10, -17, -1.5F, 20, 2, 3).texOffs(40, 36).addBox(-7, -12.5F, -1, 14, 2, 2), PartPose.offset(0, -4, 1));
		for (int i = 0; i < 2; i++) {
			gate.addOrReplaceChild("lantern" + i, CubeListBuilder.create().texOffs(62, 23).addBox(-1.5F, 1, -1.5F, 3, 4, 3).texOffs(110, 0).addBox(-0.25F, -0.5F, -0.25F, 0.5F, 2, 0.5F), PartPose.offset(i == 0 ? -8.6F : 8.6F, -15, 0));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(ResidentRenderState state) {
		super.setupAnim(state);
		float stride = Math.min(1, state.walkAnimationSpeed);
		if (state.hostile) {
			// Rolling: everything folds under the scales.
			core.xRot = state.ageInTicks * 0.85F;
			core.y -= 1;
			gate.visible = false;
			head.xRot = 1.5F;
			tail.xRot = -1.2F;
			tailMid.xRot = -1.1F;
			tailTip.xRot = -1.0F;
			for (ModelPart leg : legs) {
				leg.y -= 4;
			}
			return;
		}
		gate.visible = true;
		for (int i = 0; i < 4; i++) {
			legs[i].xRot = Mth.cos(state.walkAnimationPos * 0.55F + (i == 0 || i == 3 ? 0 : Mth.PI)) * stride * 0.7F;
		}
		core.zRot = Mth.sin(state.walkAnimationPos * 0.55F) * stride * 0.06F;
		head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F + Mth.sin(state.ageInTicks * 0.05F) * 0.05F - state.strike * 0.8F;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
		tail.yRot = Mth.sin(state.ageInTicks * 0.06F) * 0.14F;
		tailMid.yRot = Mth.sin(state.ageInTicks * 0.06F - 0.7F) * 0.2F;
		tailTip.yRot = Mth.sin(state.ageInTicks * 0.06F - 1.4F) * 0.26F;
		tail.xRot = -0.12F;
		for (int i = 0; i < 2; i++) {
			lanterns[i].zRot = Mth.sin(state.ageInTicks * 0.09F + i) * 0.12F - core.zRot;
			lanterns[i].xRot = -stride * 0.3F;
		}
	}
}
