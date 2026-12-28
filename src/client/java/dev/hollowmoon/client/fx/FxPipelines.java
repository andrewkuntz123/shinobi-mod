package dev.hollowmoon.client.fx;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.hollowmoon.HollowMoon;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class FxPipelines {
	private static final Identifier SHADER = Identifier.fromNamespaceAndPath(HollowMoon.MOD_ID, "core/chakra");
	private static final Map<OitStage, RenderPipeline> CACHE = new HashMap<>();

	public static final RenderType CHAKRA = RenderType.create("hollowmoon_chakra",
		RenderSetup.builder(FxPipelines::pipeline).createRenderSetup());

	private FxPipelines() {
	}

	private static synchronized RenderPipeline pipeline(OitStage stage) {
		RenderPipeline cached = CACHE.get(stage);
		if (cached == null) {
			cached = build(stage);
			CACHE.put(stage, cached);
		}
		return cached;
	}

	private static RenderPipeline build(OitStage stage) {
		RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
			.withVertexShader(SHADER)
			.withFragmentShader(SHADER)
			.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withCull(false)
			.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
		return RenderPipelines.finishDynamicPipeline(builder, "hollowmoon_chakra", true, stage,
			plain -> plain.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)),
			oit -> oit.withShaderDefine("OIT_ADDITIVE"), null, null);
	}
}
