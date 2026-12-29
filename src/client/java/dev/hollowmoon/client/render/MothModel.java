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

/** Furred collar, comb antennae and four patterned wings. A lantern swings below each of the great wings. */
public final class MothModel extends EntityModel<LivingEntityRenderState> {
	private final ModelPart core;
	private final ModelPart abdomen;
	private final ModelPart[] upper = new ModelPart[2];
	private final ModelPart[] lower = new ModelPart[2];
	private final ModelPart[] lanterns = new ModelPart[2];

	public MothModel(ModelPart root) {
		super(root);
		core = root.getChild("core");
		abdomen = core.getChild("abdomen");
		for (int i = 0; i < 2; i++) {
			upper[i] = core.getChild("upper" + i);
			lower[i] = core.getChild("lower" + i);
			lanterns[i] = upper[i].getChild("lantern");
		}
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition core = mesh.getRoot().addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2.5F, -3, 5, 5, 6)
			.texOffs(24, 0).addBox(-3.5F, -3.5F, -4.5F, 7, 7, 3), PartPose.offset(0, 13, 0));
		PartDefinition head = core.addOrReplaceChild("head", CubeListBuilder.create().texOffs(76, 0).addBox(-2, -2, -3, 4, 4, 3), PartPose.offset(0, -0.5F, -4));
		core.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(46, 0).addBox(-2, -2, 0, 4, 4, 10), PartPose.offsetAndRotation(0, 0.3F, 2.5F, -0.2F, 0, 0));
		for (int i = 0; i < 2; i++) {
			int side = i == 0 ? -1 : 1;
			boolean flip = side < 0;
			head.addOrReplaceChild("antenna" + i, CubeListBuilder.create().texOffs(92, 0).addBox(-0.5F, -7, -1.5F, 1, 7, 3), PartPose.offsetAndRotation(side * 1.2F, -1.6F, -1.5F, 0.55F, 0, side * 0.5F));
			PartDefinition wing = core.addOrReplaceChild("upper" + i, CubeListBuilder.create().mirror(flip).texOffs(0, 16).addBox(flip ? -22 : 0, -0.5F, -10, 22, 1, 16), PartPose.offsetAndRotation(side * 2, -2, -1, 0, side * 0.12F, 0));
			wing.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(80, 36).addBox(-2, 2, -2, 4, 5, 4).texOffs(92, 0).addBox(-0.25F, 0, -0.25F, 0.5F, 2, 0.5F), PartPose.offset(side * 17, 0, -2));
			core.addOrReplaceChild("lower" + i, CubeListBuilder.create().mirror(flip).texOffs(0, 36).addBox(flip ? -15 : 0, -0.5F, 0, 15, 1, 12), PartPose.offsetAndRotation(side * 1.8F, -1.4F, 1.5F, 0, -side * 0.35F, 0));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		float beat = Mth.sin(state.ageInTicks * 0.42F);
		core.y += -beat * 1.1F;
		core.xRot = -0.16F;
		abdomen.xRot += Mth.sin(state.ageInTicks * 0.42F - 0.8F) * 0.14F;
		for (int i = 0; i < 2; i++) {
			int side = i == 0 ? -1 : 1;
			upper[i].zRot = side * (-0.22F + beat * 0.6F);
			lower[i].zRot = side * (-0.1F + Mth.sin(state.ageInTicks * 0.42F - 0.5F) * 0.5F);
			lanterns[i].zRot = -upper[i].zRot + Mth.sin(state.ageInTicks * 0.16F + i) * 0.12F;
		}
	}
}
