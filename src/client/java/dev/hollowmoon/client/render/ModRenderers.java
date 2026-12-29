package dev.hollowmoon.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.entity.AshenRogue;
import dev.hollowmoon.entity.DrownedBell;
import dev.hollowmoon.entity.GatePangolin;
import dev.hollowmoon.entity.GlassStag;
import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.entity.LanternMoth;
import dev.hollowmoon.entity.MawBody;
import dev.hollowmoon.entity.MawLimb;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.RegentNull;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.entity.Squadmate;
import dev.hollowmoon.entity.SwapLog;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.story.Script;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class ModRenderers {
	private static final ModelLayerLocation PERSON = new ModelLayerLocation(HollowMoon.id("resident"), "main");
	private static final ModelLayerLocation STAG = new ModelLayerLocation(HollowMoon.id("glass_stag"), "main");

	private static final ModelLayerLocation BELL = new ModelLayerLocation(HollowMoon.id("drowned_bell"), "main");
	private static final ModelLayerLocation REGENT = new ModelLayerLocation(HollowMoon.id("regent_null"), "main");

	private static final ModelLayerLocation PANGOLIN = new ModelLayerLocation(HollowMoon.id("gate_pangolin"), "main");
	private static final ModelLayerLocation MOTH = new ModelLayerLocation(HollowMoon.id("lantern_moth"), "main");

	private static final ModelLayerLocation LOG = new ModelLayerLocation(HollowMoon.id("swap_log"), "main");

	private static final ModelLayerLocation LIMB = new ModelLayerLocation(HollowMoon.id("maw_limb"), "main");
	private static final ModelLayerLocation MAW = new ModelLayerLocation(HollowMoon.id("hollowmaw"), "main");

	private ModRenderers() {
	}

	public static void init() {
		ModelLayerRegistry.registerModelLayer(PERSON, ResidentModel::create);
		ModelLayerRegistry.registerModelLayer(STAG, StagModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.RESIDENT, PersonRenderer<Resident>::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.ASHEN_ROGUE, PersonRenderer<AshenRogue>::new);
		ModelLayerRegistry.registerModelLayer(LOG, LogModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.RIVAL, PersonRenderer<RivalShinobi>::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SQUADMATE, PersonRenderer<Squadmate>::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SWAP_LOG, LogRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.GLASS_STAG, StagRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.THROWN_TOOL, ThrownItemRenderer::new);
		ModelLayerRegistry.registerModelLayer(MAW, HollowmawModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.HOLLOWMAW, MawRenderer<Hollowmaw>::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.WAKING_MAW, MawRenderer<WakingMaw>::new);
		ModelLayerRegistry.registerModelLayer(LIMB, MawLimbModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.MAW_LIMB, LimbRenderer::new);
		ModelLayerRegistry.registerModelLayer(BELL, BellModel::create);
		ModelLayerRegistry.registerModelLayer(REGENT, RegentModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.DROWNED_BELL, BellRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.REGENT_NULL, RegentRenderer::new);
		ModelLayerRegistry.registerModelLayer(PANGOLIN, PangolinModel::create);
		ModelLayerRegistry.registerModelLayer(MOTH, MothModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.GATE_PANGOLIN, PangolinRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.LANTERN_MOTH, MothRenderer::new);
	}

	private static Identifier texture(String name) {
		return HollowMoon.id("textures/entity/" + name + ".png");
	}

	private static final class PersonRenderer<T extends Mob> extends MobRenderer<T, ResidentRenderState, ResidentModel> {
		PersonRenderer(EntityRendererProvider.Context context) {
			super(context, new ResidentModel(context.bakeLayer(PERSON)), 0.45F);
		}

		@Override
		public ResidentRenderState createRenderState() {
			return new ResidentRenderState();
		}

		@Override
		public void extractRenderState(T entity, ResidentRenderState state, float partialTicks) {
			super.extractRenderState(entity, state, partialTicks);
			state.hostile = entity instanceof AshenRogue || entity instanceof RivalShinobi || entity instanceof Squadmate mate && mate.isAggressive();
			state.strike = entity.getSwingAnimation(partialTicks);
			Role role = entity instanceof Resident resident ? resident.role() : null;
			state.texture = role == null ? "ashen_rogue" : role.texture();
			state.headwear = role == null ? 3 : switch (role) {
				case BRAM, GARDENER, MASON, FISHER -> 1;
				case ISHE, TOMA, WEAVER, TEAKEEPER -> 2;
				case QUILL, NETTLE, LAMPLIGHTER -> 3;
				case VESPER, SORREL, CARPENTER -> 0;
				case ODALYS -> 2;
			};
			if (entity instanceof RivalShinobi rival) {
				state.texture = "rival_" + rival.style().name().toLowerCase(java.util.Locale.ROOT);
				state.headwear = switch (rival.style()) {
					case MIST, INK -> 3;
					case NEEDLE, IRON -> 2;
					case KILN -> 0;
				};
				state.braced = rival.braced();
			} else if (entity instanceof Squadmate mate) {
				state.texture = mate.who() == 0 ? "suzu" : "jiro";
				state.headwear = mate.who() == 0 ? 2 : 0;
			}
		}

		@Override
		public Identifier getTextureLocation(ResidentRenderState state) {
			return texture(state.texture);
		}
	}

	private static final class LogRenderer extends MobRenderer<SwapLog, LivingEntityRenderState, LogModel> {
		LogRenderer(EntityRendererProvider.Context context) {
			super(context, new LogModel(context.bakeLayer(LOG)), 0.4F);
		}

		@Override
		public LivingEntityRenderState createRenderState() {
			return new LivingEntityRenderState();
		}

		@Override
		public Identifier getTextureLocation(LivingEntityRenderState state) {
			return texture("swap_log");
		}
	}

	private static final class MawRenderer<T extends Mob & MawBody> extends MobRenderer<T, HollowmawState, HollowmawModel> {
		private static final float SCALE = 5.4F;

		MawRenderer(EntityRendererProvider.Context context) {
			super(context, new HollowmawModel(context.bakeLayer(MAW)), 0);
			addLayer(new Glow(this, "hollowmaw_glow", false));
			addLayer(new Glow(this, "hollowmaw_rage", true));
		}

		@Override
		public HollowmawState createRenderState() {
			return new HollowmawState();
		}

		@Override
		public void extractRenderState(T entity, HollowmawState state, float partialTicks) {
			super.extractRenderState(entity, state, partialTicks);
			state.act = entity.act();
			state.since = entity.actAge(partialTicks);
			state.size = entity instanceof WakingMaw maw ? maw.size(partialTicks) : 1;
			state.severed = entity.severed();
			state.rage = entity.phase() == 3;
			if (entity instanceof Hollowmaw && Theater.playing()) {
				// The camera and the beast run on one clock, so neither ever trembles against the other.
				double tick = Theater.time(partialTicks);
				Script.Pose pose = Script.pose(tick);
				Vec3 at = Theater.center().add(pose.at());
				state.x = at.x;
				state.y = at.y;
				state.z = at.z;
				state.bodyRot = pose.yaw();
				state.act = pose.act();
				state.since = (float) (tick - pose.since()) / 20;
				state.size = Script.size(tick);
			}
		}

		@Override
		protected boolean affectedByCulling(T entity) {
			return false;
		}

		@Override
		public Identifier getTextureLocation(HollowmawState state) {
			return texture("hollowmaw");
		}

		@Override
		protected int getBlockLightLevel(T entity, BlockPos pos) {
			return 15;
		}

		@Override
		protected void scale(HollowmawState state, PoseStack pose) {
			pose.scale(SCALE * state.size, SCALE * state.size, SCALE * state.size);
		}
	}

	/** The light in its cracks: one layer for its usual colour, one for the last phase. */
	private static final class Glow extends EyesLayer<HollowmawState, HollowmawModel> {
		private final RenderType type;
		private final boolean rage;

		Glow(RenderLayerParent<HollowmawState, HollowmawModel> parent, String name, boolean rage) {
			super(parent);
			type = RenderTypes.eyes(texture(name));
			this.rage = rage;
		}

		@Override
		public RenderType renderType() {
			return type;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector out, int light, HollowmawState state, float yRot, float xRot) {
			if (state.rage == rage) {
				super.submit(pose, out, light, state, yRot, xRot);
			}
		}
	}

	private static final class LimbRenderer extends MobRenderer<MawLimb, ResidentRenderState, MawLimbModel> {
		LimbRenderer(EntityRendererProvider.Context context) {
			super(context, new MawLimbModel(context.bakeLayer(LIMB)), 1.2F);
		}

		@Override
		public ResidentRenderState createRenderState() {
			return new ResidentRenderState();
		}

		@Override
		public void extractRenderState(MawLimb entity, ResidentRenderState state, float partialTicks) {
			super.extractRenderState(entity, state, partialTicks);
			state.hostile = entity.isHeart();
		}

		@Override
		public Identifier getTextureLocation(ResidentRenderState state) {
			return texture(state.hostile ? "hollowmaw_rage" : "hollowmaw");
		}

		@Override
		protected int getBlockLightLevel(MawLimb entity, BlockPos pos) {
			return 15;
		}

		@Override
		protected void scale(ResidentRenderState state, PoseStack pose) {
			pose.scale(2, 2, 2);
		}
	}

	private static final class PangolinRenderer extends MobRenderer<GatePangolin, ResidentRenderState, PangolinModel> {
		PangolinRenderer(EntityRendererProvider.Context context) {
			super(context, new PangolinModel(context.bakeLayer(PANGOLIN)), 1.4F);
		}

		@Override
		public ResidentRenderState createRenderState() {
			return new ResidentRenderState();
		}

		@Override
		public void extractRenderState(GatePangolin entity, ResidentRenderState state, float partialTicks) {
			super.extractRenderState(entity, state, partialTicks);
			state.hostile = entity.isRolling();
			state.strike = entity.getSwingAnimation(partialTicks);
		}

		@Override
		public Identifier getTextureLocation(ResidentRenderState state) {
			return texture("gate_pangolin");
		}

		@Override
		protected int getBlockLightLevel(GatePangolin entity, BlockPos pos) {
			return 11;
		}

		@Override
		protected void scale(ResidentRenderState state, PoseStack pose) {
			pose.scale(2.2F, 2.2F, 2.2F);
		}
	}

	private static final class MothRenderer extends MobRenderer<LanternMoth, LivingEntityRenderState, MothModel> {
		MothRenderer(EntityRendererProvider.Context context) {
			super(context, new MothModel(context.bakeLayer(MOTH)), 1.0F);
		}

		@Override
		public LivingEntityRenderState createRenderState() {
			return new LivingEntityRenderState();
		}

		@Override
		public Identifier getTextureLocation(LivingEntityRenderState state) {
			return texture("lantern_moth");
		}

		@Override
		protected int getBlockLightLevel(LanternMoth entity, BlockPos pos) {
			return 15;
		}

		@Override
		protected void scale(LivingEntityRenderState state, PoseStack pose) {
			pose.scale(1.9F, 1.9F, 1.9F);
		}
	}

	private static final class BellRenderer extends MobRenderer<DrownedBell, LivingEntityRenderState, BellModel> {
		BellRenderer(EntityRendererProvider.Context context) {
			super(context, new BellModel(context.bakeLayer(BELL)), 1.2F);
		}

		@Override
		public LivingEntityRenderState createRenderState() {
			return new LivingEntityRenderState();
		}

		@Override
		public Identifier getTextureLocation(LivingEntityRenderState state) {
			return texture("drowned_bell");
		}

		@Override
		protected int getBlockLightLevel(DrownedBell entity, BlockPos pos) {
			return 12;
		}

		@Override
		protected void scale(LivingEntityRenderState state, PoseStack pose) {
			pose.scale(2.1F, 2.1F, 2.1F);
		}
	}

	private static final class RegentRenderer extends MobRenderer<RegentNull, ResidentRenderState, RegentModel> {
		RegentRenderer(EntityRendererProvider.Context context) {
			super(context, new RegentModel(context.bakeLayer(REGENT)), 0.7F);
		}

		@Override
		public ResidentRenderState createRenderState() {
			return new ResidentRenderState();
		}

		@Override
		public void extractRenderState(RegentNull entity, ResidentRenderState state, float partialTicks) {
			super.extractRenderState(entity, state, partialTicks);
			state.hostile = entity.isEnraged();
			state.strike = entity.getSwingAnimation(partialTicks);
		}

		@Override
		public Identifier getTextureLocation(ResidentRenderState state) {
			return texture("regent_null");
		}

		@Override
		protected int getBlockLightLevel(RegentNull entity, BlockPos pos) {
			return 14;
		}

		@Override
		protected void scale(ResidentRenderState state, PoseStack pose) {
			pose.scale(1.3F, 1.3F, 1.3F);
		}
	}

	private static final class StagRenderer extends MobRenderer<GlassStag, LivingEntityRenderState, StagModel> {
		StagRenderer(EntityRendererProvider.Context context) {
			super(context, new StagModel(context.bakeLayer(STAG)), 1.1F);
		}

		@Override
		public LivingEntityRenderState createRenderState() {
			return new LivingEntityRenderState();
		}

		@Override
		public Identifier getTextureLocation(LivingEntityRenderState state) {
			return texture("glass_stag");
		}

		@Override
		protected RenderType getRenderType(LivingEntityRenderState state, boolean visible, boolean transparent, boolean glowing) {
			return visible ? RenderTypes.entityTranslucent(getTextureLocation(state)) : super.getRenderType(state, visible, transparent, glowing);
		}

		@Override
		protected int getBlockLightLevel(GlassStag entity, BlockPos pos) {
			return 15;
		}

		@Override
		protected void scale(LivingEntityRenderState state, PoseStack pose) {
			pose.scale(1.75F, 1.75F, 1.75F);
		}
	}
}
