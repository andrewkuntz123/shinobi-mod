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

/** A flared temple bell trailing chains and weed, with one bright eye where the clapper should be. */
public final class BellModel extends EntityModel<LivingEntityRenderState> {
	private final ModelPart bell;
	private final ModelPart eye;
	private final ModelPart[] chains = new ModelPart[8];

	public BellModel(ModelPart root) {
		super(root);
		bell = root.getChild("bell");
		eye = bell.getChild("eye");
		for (int i = 0; i < chains.length; i++) {
			chains[i] = bell.getChild("chain" + i);
		}
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition bell = mesh.getRoot().addOrReplaceChild("bell", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-2, -5, -1.5F, 4, 5, 3)
			.texOffs(0, 0).addBox(-5, 0, -5, 10, 3, 10)
			.texOffs(0, 14).addBox(-7, 3, -7, 14, 8, 14)
			.texOffs(0, 37).addBox(-8.5F, 11, -8.5F, 17, 9, 17)
			.texOffs(0, 64).addBox(-10.5F, 20, -10.5F, 21, 4, 21), PartPose.offset(0, -8, 0));
		bell.addOrReplaceChild("facets", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-4.8F, 0.2F, -4.8F, 9.6F, 2.8F, 9.6F)
			.texOffs(0, 14).addBox(-6.7F, 3.2F, -6.7F, 13.4F, 7.8F, 13.4F)
			.texOffs(0, 37).addBox(-8.1F, 11.2F, -8.1F, 16.2F, 8.8F, 16.2F)
			.texOffs(0, 64).addBox(-10, 20.2F, -10, 20, 3.6F, 20), PartPose.rotation(0, Mth.HALF_PI / 2, 0));
		for (int i = 0; i < 4; i++) {
			// Raised ribs and bosses, so the bronze does not read as plain boxes.
			PartDefinition side = bell.addOrReplaceChild("side" + i, CubeListBuilder.create()
				.texOffs(88, 0).addBox(-1, 3.5F, -8, 2, 16, 1.6F)
				.texOffs(88, 0).addBox(-5.5F, 5, -7.8F, 2, 2, 1).texOffs(88, 0).addBox(3.5F, 5, -7.8F, 2, 2, 1)
				.texOffs(88, 0).addBox(-6, 13, -9.3F, 2, 2, 1).texOffs(88, 0).addBox(4, 13, -9.3F, 2, 2, 1), PartPose.rotation(0, i * Mth.HALF_PI, 0));
			side.addOrReplaceChild("rib", CubeListBuilder.create().texOffs(88, 0).addBox(-1, 11, -9.4F, 2, 9, 1), PartPose.ZERO);
		}
		bell.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(100, 0).addBox(-3, 0, -3, 6, 6, 6), PartPose.offset(0, 22, 0));
		for (int i = 0; i < 8; i++) {
			float a = i * Mth.TWO_PI / 8 + 0.4F;
			boolean weed = i % 2 == 0;
			bell.addOrReplaceChild("chain" + i, CubeListBuilder.create().texOffs(weed ? 112 : 104, 16).addBox(-1, 0, -0.5F, 2, weed ? 11 : 15, 1),
				PartPose.offsetAndRotation(Mth.cos(a) * 9.5F, 23, Mth.sin(a) * 9.5F, 0, -a + Mth.HALF_PI, 0));
		}
		return LayerDefinition.create(mesh, 128, 96);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks;
		bell.zRot = Mth.sin(t * 0.075F) * 0.13F;
		bell.xRot = Mth.cos(t * 0.06F) * 0.08F;
		bell.y += Mth.sin(t * 0.05F) * 1.2F;
		eye.zRot = -bell.zRot * 2.4F;
		eye.y += Mth.sin(t * 0.15F) * 0.6F;
		for (int i = 0; i < chains.length; i++) {
			chains[i].xRot = 0.15F + Mth.sin(t * 0.08F + i * 1.7F) * 0.22F;
		}
	}
}
