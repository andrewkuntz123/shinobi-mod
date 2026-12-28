package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A blank porcelain mask above layered court robes, crowned by a ring of splinters with one missing. */
public final class RegentModel extends EntityModel<ResidentRenderState> {
	private static final int SPLINTERS = 9;
	private final ModelPart head;
	private final ModelPart halo;
	private final ModelPart robe;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart[] trains = new ModelPart[4];

	public RegentModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		halo = root.getChild("halo");
		robe = root.getChild("robe");
		rightArm = root.getChild("right_arm");
		leftArm = root.getChild("left_arm");
		for (int i = 0; i < 4; i++) {
			trains[i] = robe.getChild("train" + i);
		}
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -9, -4, 8, 9, 8)
			.texOffs(64, 0).addBox(-4.6F, -10, -2.6F, 9.2F, 12, 7.2F), PartPose.offset(0, -6, 0));
		PartDefinition halo = root.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0, -10, 6));
		for (int i = 0; i < SPLINTERS; i++) {
			halo.addOrReplaceChild("splinter" + i, CubeListBuilder.create().texOffs(100, 0).addBox(-1, -13.5F - (i % 3) * 1.5F, -0.5F, 2, 5 + (i % 3) * 1.5F, 1),
				PartPose.rotation(0, 0, i * Mth.TWO_PI / (SPLINTERS + 1.6F)));
		}
		PartDefinition robe = root.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(0, 20).addBox(-4, 0, -2.5F, 8, 13, 5)
			.texOffs(32, 20).addBox(-9, -0.6F, -4, 18, 3, 8)
			.texOffs(0, 40).addBox(-5, 12, -3.5F, 10, 8, 7)
			.texOffs(0, 60).addBox(-6.5F, 19, -5, 13, 8, 10), PartPose.offset(0, -6, 0));
		for (int i = 0; i < 4; i++) {
			robe.addOrReplaceChild("train" + i, CubeListBuilder.create().texOffs(50, 60).addBox(-2, 0, -0.5F, 4, 14, 1), PartPose.offset(-6 + i * 4, 14, 4));
		}
		for (int side = -1; side <= 1; side += 2) {
			root.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().mirror(side > 0).texOffs(50, 34).addBox(side < 0 ? -4 : 0, -1, -2, 4, 14, 4)
				.texOffs(70, 34).addBox(side < 0 ? -5.5F : -1.5F, 5, -3.5F, 7, 9, 7)
				.texOffs(100, 10).addBox(side < 0 ? -3 : 1, 13, -1, 2, 5, 2), PartPose.offset(side * 5, -5, 0));
		}
		return LayerDefinition.create(mesh, 128, 80);
	}

	@Override
	public void setupAnim(ResidentRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks;
		float hover = Mth.sin(t * 0.06F) * 0.9F;
		for (ModelPart part : new ModelPart[] {head, halo, robe, rightArm, leftArm}) {
			part.y += hover;
		}
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		halo.zRot = t * (state.hostile ? 0.09F : 0.025F);
		float spread = state.hostile ? 1.3F : 1;
		halo.xScale = spread;
		halo.yScale = spread;
		robe.xRot = state.walkAnimationSpeed * 0.22F;
		rightArm.xRot = -0.35F - state.strike * 2.2F + Mth.sin(t * 0.05F) * 0.06F;
		leftArm.xRot = -0.35F + Mth.cos(t * 0.05F) * 0.06F;
		rightArm.zRot = 0.32F + (state.hostile ? 0.35F : 0);
		leftArm.zRot = -rightArm.zRot;
		for (int i = 0; i < 4; i++) {
			trains[i].xRot = 0.35F + state.walkAnimationSpeed * 0.7F + Mth.sin(t * 0.09F + i) * 0.13F;
		}
	}
}
