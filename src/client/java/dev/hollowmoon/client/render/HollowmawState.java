package dev.hollowmoon.client.render;

import dev.hollowmoon.entity.Hollowmaw;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class HollowmawState extends LivingEntityRenderState {
	public Hollowmaw.Act act = Hollowmaw.Act.STAND;
	/** Seconds into the act. */
	public float since;
	public float size = 1;
}
