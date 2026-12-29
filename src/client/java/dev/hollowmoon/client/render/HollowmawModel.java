package dev.hollowmoon.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Hollowmaw: a heavy four-legged body under a cracked bone mask, a mane of moon shards, and six long tails that end in hooks. */
public final class HollowmawModel extends EntityModel<HollowmawState> {
	private static final int TAILS = 6;
	private static final int LINKS = 6;
	private final ModelPart core;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart[] legs = new ModelPart[4];
	private final ModelPart[] shins = new ModelPart[4];
	private final ModelPart[][] tails = new ModelPart[TAILS][LINKS];

	public HollowmawModel(ModelPart root) {
		super(root);
		core = root.getChild("core");
		neck = core.getChild("neck");
		head = neck.getChild("head");
		jaw = head.getChild("jaw");
		for (int i = 0; i < 4; i++) {
			legs[i] = core.getChild("leg" + i);
			shins[i] = legs[i].getChild("shin");
		}
		for (int i = 0; i < TAILS; i++) {
			ModelPart part = core;
			for (int j = 0; j < LINKS; j++) {
				part = part.getChild(j == 0 ? "tail" + i : "link");
				tails[i][j] = part;
			}
		}
	}

	private static CubeListBuilder hide(int u, int v) {
		return CubeListBuilder.create().texOffs(u, v);
	}

	private static PartPose at(double x, double y, double z, double xRot, double yRot, double zRot) {
		return PartPose.offsetAndRotation((float) x, (float) y, (float) z, (float) xRot, (float) yRot, (float) zRot);
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition core = mesh.getRoot().addOrReplaceChild("core", hide(0, 0).addBox(-11, -12, -20, 22, 20, 22).texOffs(20, 60).addBox(-8.5F, -10, 1, 17, 16, 19), PartPose.offset(0, -14, 0));
		core.addOrReplaceChild("hump", hide(4, 90).addBox(-8, -6, -8, 16, 8, 17), at(0, -11, -9, 0.18, 0, 0));
		// Shards of the moon, driven through its back.
		for (int i = 0; i < 9; i++) {
			double tall = 9 + 7 * Math.sin(Math.PI * (i + 1) / 9.5);
			for (int side = -1; side <= 1; side++) {
				double lean = side * (0.5 + 0.12 * (i % 3));
				float high = (float) (side == 0 ? tall : tall * 0.68);
				core.addOrReplaceChild("shard" + i + "_" + (side + 1), CubeListBuilder.create().texOffs(128 + i * 3, 66).addBox(-1.5F, -high, -1, 3, high + 3, 2.4F)
					.texOffs(140, 90).addBox(-0.8F, -high - 3, -0.4F, 1.6F, 3, 1.2F), at(side * 5.5, -12 + Math.abs(side) * 1.5 - (i < 5 ? 3 : 0), -18 + i * 4.2, -0.55 - 0.05 * i, 0, lean));
			}
		}
		PartDefinition neck = core.addOrReplaceChild("neck", hide(10, 10).addBox(-6.5F, -7, -13, 13, 14, 15), at(0, -6, -18, -0.45, 0, 0));
		neck.addOrReplaceChild("ruff", hide(0, 70).addBox(-9, -8, -5, 18, 17, 7), PartPose.offset(0, 0, -1));
		for (int i = 0; i < 7; i++) {
			double a = Math.PI * (i + 0.5) / 7;
			neck.addOrReplaceChild("mane" + i, CubeListBuilder.create().texOffs(130 + i * 4, 70).addBox(-1.4F, -13, -1, 2.8F, 13, 2), at(Math.cos(a) * 8, -Math.sin(a) * 6, -3, -0.75, 0, Math.PI / 2 - a));
		}
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(130, 2).addBox(-7, -6, -10, 14, 11, 12).texOffs(150, 20).addBox(-4.5F, -2.5F, -20, 9, 7, 11)
			.texOffs(130, 30).addBox(-7.8F, -6.8F, -9, 15.6F, 3, 6), at(0, -1, -13, 0.5, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			String s = side < 0 ? "r" : "l";
			head.addOrReplaceChild("eye" + s, CubeListBuilder.create().texOffs(0, 194).addBox(-1.6F, -0.8F, -0.6F, 3.2F, 1.6F, 1.4F), at(side * 4.4, -1.3, -10, 0, 0, side * 0.35));
			head.addOrReplaceChild("eyelow" + s, CubeListBuilder.create().texOffs(0, 194).addBox(-0.9F, -0.5F, -0.6F, 1.8F, 1, 1.4F), at(side * 5.6, 1.4, -10, 0, 0, side * 0.35));
			PartDefinition horn = head.addOrReplaceChild("horn" + s, CubeListBuilder.create().texOffs(194, 66).addBox(-2.2F, -2.2F, 0, 4.4F, 4.4F, 10), at(side * 5.5, -4.5, -3, 0.75, side * 0.65, 0));
			PartDefinition bend = horn.addOrReplaceChild("bend", CubeListBuilder.create().texOffs(196, 84).addBox(-1.6F, -1.6F, 0, 3.2F, 3.2F, 9), at(0, 0, 9.2, 0.55, side * -0.5, 0));
			bend.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(196, 100).addBox(-0.9F, -0.9F, 0, 1.8F, 1.8F, 9), at(0, 0, 8.4, 0.55, side * -0.45, 0));
			for (int i = 0; i < 4; i++) {
				head.addOrReplaceChild("fang" + s + i, CubeListBuilder.create().texOffs(134, 40).addBox(-0.7F, 0, -0.7F, 1.4F, i == 0 ? 5 : 2.8F, 1.4F), PartPose.offset(side * 3.6F, 4.2F, -19 + i * 2.7F));
			}
		}
		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(160, 40).addBox(-4, 0, -16, 8, 3, 17), PartPose.offset(0, 4.6F, -2));
		jaw.addOrReplaceChild("throat", CubeListBuilder.create().texOffs(32, 194).addBox(-2.6F, -0.5F, -10, 5.2F, 0.6F, 9), PartPose.ZERO);
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 0; i < 3; i++) {
				jaw.addOrReplaceChild("tooth" + side + "_" + i, CubeListBuilder.create().texOffs(134, 40).addBox(-0.6F, -2.6F, -0.6F, 1.2F, 2.8F, 1.2F), PartPose.offset(side * 3.1F, 0, -15 + i * 3));
			}
		}
		for (int i = 0; i < 4; i++) {
			boolean front = i < 2;
			int side = i % 2 == 0 ? -1 : 1;
			PartDefinition leg = core.addOrReplaceChild("leg" + i, hide(60, 0).addBox(-4.5F, -4, -5, 9, front ? 24 : 22, 10), at(side * (front ? 10.5 : 8.5), front ? 0 : 1, front ? -13 : 14, 0, 0, 0));
			PartDefinition shin = leg.addOrReplaceChild("shin", hide(80, 100).addBox(-3.2F, 0, -3.5F, 6.4F, front ? 19 : 18, 7), at(0, front ? 18 : 17, 0.5, 0, 0, 0));
			shin.addOrReplaceChild("spur", CubeListBuilder.create().texOffs(150, 80).addBox(-1, -8, -1, 2, 9, 2), at(side * 2.5, 4, 2, -0.9, 0, side * 0.5));
			PartDefinition paw = shin.addOrReplaceChild("paw", hide(40, 110).addBox(-5, 0, -9, 10, 4.5F, 13), PartPose.offset(0, front ? 15.5F : 15.5F, 0));
			for (int claw = -1; claw <= 1; claw++) {
				paw.addOrReplaceChild("claw" + claw, CubeListBuilder.create().texOffs(200, 100).addBox(-1, 0, -6, 2, 2.6F, 7), at(claw * 3.3, 1.8, -9, 0.2, -claw * 0.12, 0));
			}
		}
		for (int i = 0; i < TAILS; i++) {
			PartDefinition part = core;
			for (int j = 0; j < LINKS; j++) {
				float w = 6.4F - j * 0.75F;
				part = part.addOrReplaceChild(j == 0 ? "tail" + i : "link", hide((i * 9 + j * 6) % 60, 86 + j * 5).addBox(-w / 2, -w / 2, 0, w, w, 13),
					j == 0 ? PartPose.offset((i - 2.5F) * 2.6F, -6.5F + Math.abs(i - 2.5F) * 1.3F, 17) : PartPose.offset(0, 0, 12.2F));
			}
			PartDefinition hook = part.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(128, 100).addBox(-1, -2, 0, 2, 4, 9), at(0, 0, 12, 0.45, 0, 0));
			PartDefinition curve = hook.addOrReplaceChild("curve", CubeListBuilder.create().texOffs(128, 100).addBox(-0.8F, -1.7F, 0, 1.6F, 3.4F, 8), at(0, 0, 8, 0.8, 0, 0));
			curve.addOrReplaceChild("point", CubeListBuilder.create().texOffs(128, 100).addBox(-0.5F, -1.1F, 0, 1, 2.2F, 7), at(0, 0, 7, 0.8, 0, 0));
		}
		return LayerDefinition.create(mesh, 256, 256);
	}

	private static float ramp(float t, float from, float to) {
		float k = Math.clamp((t - from) / (to - from), 0.0F, 1.0F);
		return k * k * (3 - 2 * k);
	}

	@Override
	public void setupAnim(HollowmawState state) {
		super.setupAnim(state);
		float time = state.ageInTicks * 0.05F;
		float t = state.since;
		// Tails first: always moving, each a little behind its neighbour.
		float raise = 0.5F;
		float curl = 0.2F;
		float swing = 0;
		float whip = 0.22F;
		core.y += Mth.sin(time * 1.6F) * 0.5F;
		jaw.xRot = 0.12F + 0.05F * Mth.sin(time * 1.6F);
		switch (state.act) {
			case FALL -> {
				core.xRot = 0.35F;
				for (int i = 0; i < 4; i++) {
					legs[i].xRot = i < 2 ? -0.8F : 0.7F;
					shins[i].xRot = i < 2 ? 0.5F : -0.3F;
					legs[i].zRot = (i % 2 == 0 ? 1 : -1) * 0.25F;
				}
				raise = 1.35F;
				curl = 0.05F;
				jaw.xRot = 0.6F;
			}
			case STAND -> {
				float land = 1 - ramp(t, 0, 0.8F);
				core.y += 9 * land;
				crouch(0.55F * land);
				neck.xRot += 0.35F * land;
			}
			case ROAR -> {
				float up = ramp(t, 0, 0.35F) * (1 - ramp(t, 2, 2.4F));
				neck.xRot -= 0.55F * up;
				head.xRot -= 0.25F * up;
				head.yRot = Mth.sin(time * 9) * 0.1F * up;
				head.zRot = Mth.sin(time * 13) * 0.07F * up;
				jaw.xRot = 0.12F + 0.95F * up;
				raise = 0.5F + 0.75F * up;
				whip = 0.22F + 0.12F * up;
			}
			case RUN -> {
				float p = time * 9;
				for (int i = 0; i < 4; i++) {
					float phase = p + (i < 2 ? 0 : 2.6F) + (i % 2) * 0.55F;
					legs[i].xRot = Mth.sin(phase) * 0.85F;
					shins[i].xRot = Math.max(0, Mth.cos(phase)) * 0.8F;
				}
				core.y -= Math.abs(Mth.sin(p)) * 3;
				core.xRot = Mth.sin(p + 0.6F) * 0.12F;
				neck.xRot -= Mth.sin(p + 0.6F) * 0.18F;
				raise = 0.2F;
				curl = 0.07F;
				jaw.xRot = 0.35F;
			}
			case CLAW -> {
				float wind = ramp(t, 0, 0.32F);
				float hit = ramp(t, 0.32F, 0.5F);
				float rest = 1 - ramp(t, 1, 1.5F);
				core.xRot = (-0.42F * wind + 0.62F * hit) * rest;
				legs[1].xRot = (-2.1F * wind + 1.7F * hit) * rest;
				legs[1].zRot = (-0.55F * wind + 0.95F * hit) * rest;
				shins[1].xRot = (0.7F * wind - 0.7F * hit) * rest;
				legs[2].xRot = 0.3F * wind * rest;
				legs[3].xRot = 0.3F * wind * rest;
				neck.yRot = -0.35F * hit * rest;
				jaw.xRot = 0.6F * rest;
				raise = 0.9F;
			}
			case SWEEP -> {
				float wind = ramp(t, 0, 0.55F);
				float go = ramp(t, 0.55F, 0.95F);
				float rest = 1 - ramp(t, 1.4F, 2);
				swing = (-0.42F * wind + 0.95F * go) * rest;
				core.yRot = (0.35F * wind - 0.8F * go) * rest;
				core.zRot = 0.1F * go * rest;
				raise = 0.5F - 0.65F * wind * rest;
				curl = 0.2F * (1 - wind * rest);
				neck.yRot = 0.4F * go * rest;
				whip = 0.08F;
			}
			case CHARGE, FIRE -> {
				boolean fire = state.act == dev.hollowmoon.entity.Hollowmaw.Act.FIRE;
				float set = fire ? 1 : ramp(t, 0, 0.9F);
				crouch(0.3F * set);
				core.y += 4 * set + (fire ? Mth.sin(time * 40) * 0.5F : 0);
				neck.xRot += 0.35F * set;
				head.xRot -= 0.3F * set;
				jaw.xRot = fire ? 1.05F : 0.12F + 0.55F * set;
				// All six hooks reach over its back and point where it looks.
				raise = 0.5F + 0.85F * set;
				curl = 0.2F + 0.22F * set;
				whip = fire ? 0.05F : 0.1F;
			}
			case PROWL -> {
				float p = time * 4.2F;
				for (int i = 0; i < 4; i++) {
					// Diagonal pairs, low and slow.
					float phase = p + (i == 0 || i == 3 ? 0 : Mth.PI);
					legs[i].xRot = Mth.sin(phase) * 0.42F - 0.12F;
					shins[i].xRot = 0.22F + Math.max(0, Mth.cos(phase)) * 0.55F;
				}
				core.y += 2 + Math.abs(Mth.sin(p)) * 1.2F;
				core.zRot = Mth.sin(p) * 0.05F;
				neck.xRot += 0.3F;
				head.xRot -= 0.2F;
				neck.yRot = -Mth.sin(p) * 0.08F;
				raise = 0.75F;
				curl = 0.24F;
				jaw.xRot = 0.25F;
			}
			case STAB -> {
				float set = ramp(t, 0, 0.35F);
				crouch(0.32F * set);
				core.y += 4 * set;
				core.xRot = 0.16F * set;
				neck.xRot += 0.15F * set;
				jaw.xRot = 0.12F + 0.5F * set;
				// Over its own back and down, one after another.
				raise = 0.5F + 0.95F * set;
				curl = 0.2F + 0.16F * set;
				whip = 0.3F;
			}
			case CROUCH -> {
				float set = ramp(t, 0, 0.4F);
				crouch(0.75F * set);
				core.y += 11 * set;
				core.xRot = 0.12F * set;
				core.zRot = Mth.sin(time * 26) * 0.02F * set;
				neck.xRot += 0.3F * set;
				head.xRot -= 0.3F * set;
				jaw.xRot = 0.12F + 0.4F * set;
				raise = 0.5F + 0.45F * set;
				whip = 0.3F;
			}
			case STAGGER -> {
				float down = ramp(t, 0, 0.3F);
				for (int i = 0; i < 4; i++) {
					legs[i].xRot = (i < 2 ? -1.35F : 1.2F) * down;
					legs[i].zRot = (i % 2 == 0 ? 1 : -1) * 0.5F * down;
					shins[i].xRot = (i < 2 ? 1.1F : -0.6F) * down;
				}
				core.y += 21 * down;
				core.zRot = 0.09F * down + Mth.sin(time * 3) * 0.015F;
				neck.xRot += 0.62F * down;
				neck.yRot = 0.3F * down + Mth.sin(time * 2.2F) * 0.1F;
				head.xRot -= 0.25F * down;
				head.zRot = 0.25F * down;
				jaw.xRot = 0.45F * down + Mth.sin(time * 4) * 0.1F;
				raise = 0.5F - 0.72F * down;
				curl = 0.2F - 0.17F * down;
				whip = 0.05F;
			}
			case SUN -> {
				float up = ramp(t, 0, 1);
				core.xRot = -0.3F * up;
				legs[0].xRot = -0.2F * up;
				legs[1].xRot = -0.2F * up;
				neck.xRot -= 0.75F * up;
				head.xRot -= 0.35F * up;
				head.zRot = Mth.sin(time * 11) * 0.05F * up;
				jaw.xRot = 0.12F + 0.85F * up;
				raise = 0.5F + 0.75F * up;
				curl = 0.2F - 0.1F * up;
				whip = 0.18F;
			}
			case BOUND -> {
				float pull = ramp(t, 0, 0.6F);
				for (int i = 0; i < 4; i++) {
					legs[i].xRot = Mth.sin(time * 14 + i * 1.7F) * 0.55F * pull;
					legs[i].zRot = Mth.cos(time * 11 + i * 2.1F) * 0.3F * pull;
				}
				core.zRot = Mth.sin(time * 9) * 0.14F * pull;
				neck.xRot -= 0.5F * pull;
				neck.yRot = Mth.sin(time * 12) * 0.35F * pull;
				jaw.xRot = 0.9F * pull;
				raise = 0.7F;
				whip = 0.4F;
			}
		}
		for (int i = 0; i < TAILS; i++) {
			float spread = (i - 2.5F) / 2.5F;
			// Only the stump of a cut tail is left.
			tails[i][1].visible = (state.severed & 1 << i) == 0;
			for (int j = 0; j < LINKS; j++) {
				ModelPart link = tails[i][j];
				float wave = time * 2.1F + i * 0.9F - j * 0.75F;
				if (j == 0) {
					link.xRot = raise * (1 - 0.25F * Math.abs(spread)) + Mth.sin(wave) * 0.08F;
					link.yRot = spread * 0.62F + swing;
				} else {
					link.xRot = curl * (j < 3 ? 1 : 0.7F) + Mth.sin(wave) * whip * 0.7F;
					link.yRot = spread * 0.05F + swing * 0.35F + Mth.cos(wave * 0.8F) * whip;
				}
			}
		}
	}

	private void crouch(float bend) {
		for (int i = 0; i < 4; i++) {
			legs[i].xRot = -bend;
			shins[i].xRot = bend * 1.9F;
		}
	}
}
