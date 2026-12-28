package dev.hollowmoon.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.entity.AshenRogue;
import dev.hollowmoon.entity.GlassStag;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

public final class ModRenderers {
	private static final ModelLayerLocation PERSON = new ModelLayerLocation(HollowMoon.id("resident"), "main");
	private static final ModelLayerLocation STAG = new ModelLayerLocation(HollowMoon.id("glass_stag"), "main");

	private ModRenderers() {
	}

	public static void init() {
		ModelLayerRegistry.registerModelLayer(PERSON, ResidentModel::create);
		ModelLayerRegistry.registerModelLayer(STAG, StagModel::create);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.RESIDENT, PersonRenderer<Resident>::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.ASHEN_ROGUE, PersonRenderer<AshenRogue>::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.GLASS_STAG, StagRenderer::new);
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
			state.hostile = entity instanceof AshenRogue;
			state.strike = entity.getSwingAnimation(partialTicks);
			Role role = entity instanceof Resident resident ? resident.role() : null;
			state.texture = role == null ? "ashen_rogue" : role.texture();
			state.headwear = role == null ? 3 : switch (role) {
				case BRAM, GARDENER, MASON -> 1;
				case ISHE, TOMA, WEAVER -> 2;
				case QUILL, NETTLE -> 3;
				case VESPER -> 0;
			};
		}

		@Override
		public Identifier getTextureLocation(ResidentRenderState state) {
			return texture(state.texture);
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
