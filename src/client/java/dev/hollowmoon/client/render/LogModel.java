package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** A length of birch with a stub of branch and a paper tag. */
public final class LogModel extends EntityModel<LivingEntityRenderState> {
	private final ModelPart log;

	public LogModel(ModelPart root) {
		super(root);
		log = root.getChild("log");
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("log", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -11, -4.5F, 9, 22, 9)
			.texOffs(36, 0).addBox(4.5F, -5, -1.5F, 4, 3, 3).texOffs(36, 8).addBox(-2.5F, -7, -4.8F, 5, 9, 0), PartPose.offset(0, 13, 0));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		// Falls over once and rocks to a stop.
		float fall = Math.min(1, state.ageInTicks / 14);
		log.zRot = 1.57F * fall * fall + 0.12F * (float) Math.sin(state.ageInTicks * 0.7F) * Math.max(0, 1 - state.ageInTicks / 30);
		log.y = 13 + 6.5F * fall * fall;
		log.yRot = state.ageInTicks < 14 ? state.ageInTicks * 0.12F : 1.68F;
	}
}
