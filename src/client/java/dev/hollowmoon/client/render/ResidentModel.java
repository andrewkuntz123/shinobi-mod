package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Robed figure with wide sleeves, a trailing scarf, and one of three kinds of headwear. */
public final class ResidentModel extends EntityModel<ResidentRenderState> {
	private final ModelPart head;
	private final ModelPart straw;
	private final ModelPart topknot;
	private final ModelPart hood;
	private final ModelPart body;
	private final ModelPart scarf;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public ResidentModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		straw = head.getChild("straw");
		topknot = head.getChild("topknot");
		hood = head.getChild("hood");
		body = root.getChild("body");
		scarf = body.getChild("scarf");
		rightArm = root.getChild("right_arm");
		leftArm = root.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
			.texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.35F)), PartPose.offset(0, 0, 0));
		head.addOrReplaceChild("straw", CubeListBuilder.create().texOffs(0, 32).addBox(-7, -7.6F, -7, 14, 1, 14)
			.texOffs(0, 32).addBox(-4.5F, -9.6F, -4.5F, 9, 2, 9).texOffs(0, 32).addBox(-2, -11.2F, -2, 4, 2, 4), PartPose.ZERO);
		head.addOrReplaceChild("topknot", CubeListBuilder.create().texOffs(40, 0).addBox(-1.5F, -11.5F, 0, 3, 4, 3)
			.texOffs(40, 0).addBox(-1, -8, 4, 2, 9, 1), PartPose.ZERO);
		head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 48).addBox(-4.7F, -8.8F, -3.6F, 9.4F, 4, 9)
			.texOffs(0, 48).addBox(-4.7F, -4.8F, 1.4F, 9.4F, 6, 4), PartPose.ZERO);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4)
			.texOffs(0, 48).addBox(-5, 11, -3, 10, 8, 6), PartPose.ZERO);
		body.addOrReplaceChild("scarf", CubeListBuilder.create().texOffs(56, 16).addBox(1, 0, 0, 3, 13, 1), PartPose.offset(0, 0.5F, 2.2F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side < 0 ? "right" : "left";
			root.addOrReplaceChild(name + "_arm", CubeListBuilder.create().mirror(side > 0).texOffs(40, 16).addBox(side < 0 ? -3 : -1, -2, -2, 4, 12, 4)
				.texOffs(32, 48).addBox(side < 0 ? -4 : -2, 3, -3, 6, 5, 6), PartPose.offset(side * 5, 2, 0));
			root.addOrReplaceChild(name + "_leg", CubeListBuilder.create().mirror(side > 0).texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(side * 1.9F, 12, 0));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(ResidentRenderState state) {
		super.setupAnim(state);
		straw.visible = state.headwear == 1;
		topknot.visible = state.headwear == 2;
		hood.visible = state.headwear == 3;
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		float swing = Mth.cos(state.walkAnimationPos * 0.66F) * state.walkAnimationSpeed;
		float breath = Mth.sin(state.ageInTicks * 0.07F);
		rightLeg.xRot = swing * 1.1F;
		leftLeg.xRot = -swing * 1.1F;
		scarf.xRot = 0.15F + state.walkAnimationSpeed * 0.9F + breath * 0.06F;
		scarf.zRot = Mth.sin(state.ageInTicks * 0.11F) * 0.08F;
		if (state.braced) {
			// Both forearms up like a closed gate.
			rightArm.xRot = -1.5F;
			leftArm.xRot = -1.5F;
			rightArm.yRot = -0.65F;
			leftArm.yRot = 0.65F;
		} else if (state.hostile) {
			// Low running stance with the arms swept back.
			body.xRot = 0.22F;
			rightArm.xRot = 0.5F + state.walkAnimationSpeed * 0.5F - state.strike * 2.4F;
			leftArm.xRot = 0.5F + state.walkAnimationSpeed * 0.5F;
			rightArm.zRot = 0.25F;
			leftArm.zRot = -0.25F;
		} else {
			// Hands resting together inside the sleeves.
			float rest = 1 - Math.min(1, state.walkAnimationSpeed * 2);
			rightArm.xRot = -0.75F * rest - swing * 0.6F + breath * 0.03F;
			leftArm.xRot = -0.75F * rest + swing * 0.6F + breath * 0.03F;
			rightArm.yRot = -0.55F * rest;
			leftArm.yRot = 0.55F * rest;
		}
	}
}
