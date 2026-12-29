package dev.hollowmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.hollowmoon.jutsu.Sign;
import java.util.Arrays;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Collects one frame of energy geometry in camera space, so every effect draws in one batch. */
public final class FxCanvas {
	private static final int STRIDE = 5;
	private static final int MAX_VERTICES = 120_000;
	private float[] data = new float[4096 * STRIDE];
	private int[] colors = new int[4096];
	private int count;
	private Vec3 camera = Vec3.ZERO;
	private Vec3 viewer = Vec3.ZERO;
	private float scale = 1;
	private final Vector3f right = new Vector3f();
	private final Vector3f up = new Vector3f();

	void begin(Vec3 cameraPos, Quaternionf orientation) {
		count = 0;
		camera = cameraPos;
		viewer = cameraPos;
		scale = 1;
		orientation.transform(right.set(1, 0, 0));
		orientation.transform(up.set(0, 1, 0));
	}

	/** Everything drawn until the next call is this many times larger, growing out from one point. */
	void enlarge(Vec3 from, double times) {
		scale = (float) times;
		camera = from.add(viewer.subtract(from).scale(1 / times));
	}

	boolean isEmpty() {
		return count == 0;
	}

	void flush(PoseStack.Pose pose, VertexConsumer out) {
		for (int i = 0; i < count; i++) {
			int o = i * STRIDE;
			out.addVertex(pose, data[o], data[o + 1], data[o + 2]).setUv(data[o + 3], data[o + 4]).setColor(colors[i]);
		}
	}

	public static int color(int rgb, double alpha) {
		int a = (int) (Math.clamp(alpha, 0.0, 1.0) * 255.0);
		return a << 24 | rgb & 0xFFFFFF;
	}

	private void vertex(FxSurface s, Vec3 p, float u, float v, int color) {
		if (count == colors.length) {
			colors = Arrays.copyOf(colors, count * 2);
			data = Arrays.copyOf(data, count * 2 * STRIDE);
		}
		int o = count * STRIDE;
		data[o] = (float) (p.x - camera.x) * scale;
		data[o + 1] = (float) (p.y - camera.y) * scale;
		data[o + 2] = (float) (p.z - camera.z) * scale;
		data[o + 3] = s.packU(u);
		data[o + 4] = v;
		colors[count++] = color;
	}

	public void quad(FxSurface s, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int near, int far) {
		quad(s, a, b, c, d, 0, 1, near, far);
	}

	/** Quad covering u0..u1 along its length, so neighbouring segments join without a seam. */
	public void quad(FxSurface s, Vec3 a, Vec3 b, Vec3 c, Vec3 d, double u0, double u1, int near, int far) {
		if (count + 4 > MAX_VERTICES) {
			return;
		}
		vertex(s, a, (float) u0, 0, near);
		vertex(s, b, (float) u0, 1, near);
		vertex(s, c, (float) u1, 1, far);
		vertex(s, d, (float) u1, 0, far);
	}

	/** Camera-facing sprite, pulled toward the viewer so large glows are not sliced by the ground. */
	public void sprite(FxSurface s, Vec3 at, double radius, int color) {
		Vec3 toCamera = camera.subtract(at);
		double pull = Math.min(0.6, radius * 0.8 / Math.max(0.5, toCamera.length()));
		at = at.add(toCamera.scale(pull));
		radius *= 1 - pull;
		Vec3 r = new Vec3(right.x, right.y, right.z).scale(radius);
		Vec3 u = new Vec3(up.x, up.y, up.z).scale(radius);
		quad(s, at.subtract(r).subtract(u), at.subtract(r).add(u), at.add(r).add(u), at.add(r).subtract(u), color, color);
	}

	/** A glow behind something, so its outline shows. Pushed away from the viewer by the given distance. */
	public void halo(Vec3 at, double radius, double behind, int color) {
		Vec3 away = at.subtract(camera).normalize();
		Vec3 r = new Vec3(right.x, right.y, right.z).scale(radius);
		Vec3 u = new Vec3(up.x, up.y, up.z).scale(radius);
		at = at.add(away.scale(behind));
		quad(FxSurface.GLOW, at.subtract(r).subtract(u), at.subtract(r).add(u), at.add(r).add(u), at.add(r).subtract(u), color, color);
	}

	/** Flat disc lying in the plane spanned by two unit axes. */
	public void disc(FxSurface s, Vec3 at, Vec3 axisA, Vec3 axisB, double radius, int color) {
		Vec3 a = axisA.scale(radius);
		Vec3 b = axisB.scale(radius);
		quad(s, at.subtract(a).subtract(b), at.subtract(a).add(b), at.add(a).add(b), at.add(a).subtract(b), color, color);
	}

	/** Strip between two points that always turns its face to the camera. */
	public void beam(FxSurface s, Vec3 from, Vec3 to, double w0, double w1, int c0, int c1) {
		Vec3 side = to.subtract(from).cross(camera.subtract(from)).normalize();
		Vec3 a = side.scale(w0);
		Vec3 b = side.scale(w1);
		quad(s, from.subtract(a), from.add(a), to.add(b), to.subtract(b), c0, c1);
	}

	/** A sign that faces the viewer. */
	public void glyph(Sign sign, Vec3 at, double size, double width, int color) {
		glyphFlat(sign, at, new Vec3(right.x, right.y, right.z), new Vec3(up.x, up.y, up.z), size, width, color);
	}

	/** A sign written on the plane spanned by two unit axes. */
	public void glyphFlat(Sign sign, Vec3 at, Vec3 axisX, Vec3 axisY, double size, double width, int color) {
		for (double[] stroke : Glyphs.of(sign)) {
			for (int i = 0; i + 3 < stroke.length; i += 2) {
				Vec3 from = at.add(axisX.scale(stroke[i] * size)).add(axisY.scale(stroke[i + 1] * size));
				Vec3 to = at.add(axisX.scale(stroke[i + 2] * size)).add(axisY.scale(stroke[i + 3] * size));
				beam(FxSurface.BEAM, from, to, width, width, color, color);
			}
		}
	}

	/** One feather lying in the plane of its direction and its side axis, from quill to tip. */
	public void feather(Vec3 quill, Vec3 direction, Vec3 side, double length, double width, int color, int tip) {
		Vec3 half = side.scale(width / 2);
		Vec3 end = quill.add(direction.scale(length));
		quad(FxSurface.FEATHER, quill.subtract(half), quill.add(half), end.add(half), end.subtract(half), color, tip);
	}

	/** Ball made of bands, so its surface can move. */
	public void ball(FxSurface s, Vec3 at, double radius, int rings, int sides, double spin, int top, int bottom) {
		if (s == FxSurface.MOLTEN) {
			crust(at, radius, rings, sides, spin, top, bottom);
			return;
		}
		for (int i = 0; i < rings; i++) {
			double a0 = Math.PI * i / rings - Math.PI / 2;
			double a1 = Math.PI * (i + 1) / rings - Math.PI / 2;
			band(s, at, Math.cos(a0) * radius, Math.sin(a0) * radius, Math.cos(a1) * radius, Math.sin(a1) * radius, sides, spin, i < rings / 2 ? bottom : top, i < rings / 2 ? bottom : top);
		}
	}

	/** A ball whose pattern runs unbroken from pole to pole and is drawn only on the near side, so it looks solid. */
	private void crust(Vec3 at, double radius, int rings, int sides, double spin, int top, int bottom) {
		for (int i = 0; i < rings; i++) {
			double a0 = Math.PI * i / rings - Math.PI / 2;
			double a1 = Math.PI * (i + 1) / rings - Math.PI / 2;
			int color = i < rings / 2 ? bottom : top;
			for (int j = 0; j < sides; j++) {
				double t0 = spin + j * Math.TAU / sides;
				double t1 = spin + (j + 1) * Math.TAU / sides;
				Vec3 n = new Vec3(Math.cos((t0 + t1) / 2) * Math.cos((a0 + a1) / 2), Math.sin((a0 + a1) / 2), Math.sin((t0 + t1) / 2) * Math.cos((a0 + a1) / 2));
				if (count + 4 > MAX_VERTICES || !faces(at.add(n.scale(radius)), n)) {
					continue;
				}
				float u0 = (float) (7 * (1 - Math.abs(2.0 * j / sides - 1)));
				float u1 = (float) (7 * (1 - Math.abs(2.0 * (j + 1) / sides - 1)));
				float v0 = 5F * i / rings;
				float v1 = 5F * (i + 1) / rings;
				vertex(FxSurface.MOLTEN, at.add(Math.cos(t0) * Math.cos(a0) * radius, Math.sin(a0) * radius, Math.sin(t0) * Math.cos(a0) * radius), u0, v0, color);
				vertex(FxSurface.MOLTEN, at.add(Math.cos(t0) * Math.cos(a1) * radius, Math.sin(a1) * radius, Math.sin(t0) * Math.cos(a1) * radius), u0, v1, color);
				vertex(FxSurface.MOLTEN, at.add(Math.cos(t1) * Math.cos(a1) * radius, Math.sin(a1) * radius, Math.sin(t1) * Math.cos(a1) * radius), u1, v1, color);
				vertex(FxSurface.MOLTEN, at.add(Math.cos(t1) * Math.cos(a0) * radius, Math.sin(a0) * radius, Math.sin(t1) * Math.cos(a0) * radius), u1, v0, color);
			}
		}
	}

	/** Whether a surface at a point is turned toward the viewer. */
	public boolean faces(Vec3 at, Vec3 normal) {
		return camera.subtract(at).dot(normal) > 0;
	}

	/** From 0 at the viewer's face to 1 at some distance, so things that fly past do not white out the screen. */
	public double clear(Vec3 at, double distance) {
		return Math.clamp((camera.distanceTo(at) - 1) / distance, 0.0, 1.0);
	}

	/** Eight-sided crystal. */
	public void shard(Vec3 at, Vec3 axis, double length, double width, double spin, int color) {
		Vec3 n = axis.normalize();
		Vec3 a = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 x = n.cross(a).normalize();
		Vec3 y = n.cross(x);
		Vec3 tip = at.add(n.scale(length));
		Vec3 tail = at.subtract(n.scale(length * 0.55));
		for (int i = 0; i < 4; i++) {
			double t0 = spin + i * Math.PI / 2;
			double t1 = t0 + Math.PI / 2;
			Vec3 p0 = at.add(x.scale(Math.cos(t0) * width)).add(y.scale(Math.sin(t0) * width));
			Vec3 p1 = at.add(x.scale(Math.cos(t1) * width)).add(y.scale(Math.sin(t1) * width));
			quad(FxSurface.FACET, p0, p1, tip, tip, color, color);
			quad(FxSurface.FACET, p0, p1, tail, tail, color, color);
		}
	}

	/** Runs out and back around a circle so the pattern meets itself. */
	private static float mirrored(int i, int sides, double diameter) {
		double k = i / (double) sides;
		return (float) (Math.min(60, Math.max(1, diameter * 0.7)) * (1 - Math.abs(2 * k - 1)));
	}

	/** Open band around a vertical axis; used for shockwaves, barrels and halos. */
	public void band(FxSurface s, Vec3 at, double r0, double y0, double r1, double y1, int sides, double spin, int c0, int c1) {
		for (int i = 0; i < sides; i++) {
			double t0 = spin + i * Math.TAU / sides;
			double t1 = spin + (i + 1) * Math.TAU / sides;
			Vec3 a = at.add(Math.cos(t0) * r0, y0, Math.sin(t0) * r0);
			Vec3 b = at.add(Math.cos(t0) * r1, y1, Math.sin(t0) * r1);
			Vec3 c = at.add(Math.cos(t1) * r1, y1, Math.sin(t1) * r1);
			Vec3 d = at.add(Math.cos(t1) * r0, y0, Math.sin(t1) * r0);
			if (count + 4 > MAX_VERTICES) {
				return;
			}
			float u0 = mirrored(i, sides, r0 + r1);
			float u1 = mirrored(i + 1, sides, r0 + r1);
			vertex(s, a, u0, 0, c0);
			vertex(s, b, u0, 1, c1);
			vertex(s, c, u1, 1, c1);
			vertex(s, d, u1, 0, c0);
		}
	}
}
