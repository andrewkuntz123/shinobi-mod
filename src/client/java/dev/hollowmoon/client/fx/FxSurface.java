package dev.hollowmoon.client.fx;

/** Surface styles understood by chakra.fsh. Order must match the shader. */
public enum FxSurface {
	GLOW, FLOW, BROKEN_RING, BEAM, FACET, WATER, MOLTEN, FEATHER, PUFF;

	float packU(float u) {
		return ordinal() * 64.0F + 1.0F + u;
	}
}
