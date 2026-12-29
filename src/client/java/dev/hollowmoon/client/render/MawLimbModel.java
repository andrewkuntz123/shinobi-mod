package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The end of a tail with its hook in the stone, or a heart: a knot of red crystal that beats. */
public final class MawLimbModel extends EntityModel<ResidentRenderState> {
	private final ModelPart hook;
	private final ModelPart heart;

	public MawLimbModel(ModelPart root) {
		super(root);
		hook = root.getChild("hook");
		heart = root.getChild("heart");
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition hook = mesh.getRoot().addOrReplaceChild("hook", CubeListBuilder.create().texOffs(128, 66).addBox(-1.5F, -12, -2.5F, 3, 14, 5), PartPose.offset(0, 24, 0));
		PartDefinition low = hook.addOrReplaceChild("low", CubeListBuilder.create().texOffs(8, 90).addBox(-3, -13, -3, 6, 14, 6), PartPose.offsetAndRotation(0, -11, 0, 0.25F, 0, 0));
		low.addOrReplaceChild("high", CubeListBuilder.create().texOffs(20, 100).addBox(-3.6F, -14, -3.6F, 7.2F, 15, 7.2F), PartPose.offsetAndRotation(0, -12, 0, 0.4F, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			low.addOrReplaceChild("barb" + side, CubeListBuilder.create().texOffs(140, 70).addBox(-0.8F, -7, -0.8F, 1.6F, 8, 1.6F), PartPose.offsetAndRotation(side * 3, -6, 0, 0, 0, side * 1.1F));
		}
		PartDefinition heart = mesh.getRoot().addOrReplaceChild("heart", CubeListBuilder.create().texOffs(34, 194).addBox(-3.5F, -5, -3.5F, 7, 10, 7), PartPose.offset(0, 8, 0));
		for (int i = 0; i < 8; i++) {
			double a = i * Math.TAU / 8;
			float tilt = i % 2 == 0 ? 0.9F : 2.1F;
			heart.addOrReplaceChild("spike" + i, CubeListBuilder.create().texOffs(130 + i * 5, 70).addBox(-1.3F, -11, -1.3F, 2.6F, 11, 2.6F), PartPose.offsetAndRotation((float) Math.sin(a) * 2, 0, (float) Math.cos(a) * 2, tilt, (float) a + Mth.PI, 0));
		}
		return LayerDefinition.create(mesh, 256, 256);
	}

	@Override
	public void setupAnim(ResidentRenderState state) {
		super.setupAnim(state);
		hook.visible = !state.hostile;
		heart.visible = state.hostile;
		hook.zRot = Mth.sin(state.ageInTicks * 0.9F) * 0.05F;
		heart.yRot = state.ageInTicks * 0.05F;
		heart.y += Mth.sin(state.ageInTicks * 0.12F) * 1.5F;
	}
}
