package pl.bulion.modules.world;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.material.Material;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.util.math.Box;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import pl.bulion.render.GlState;

import java.nio.FloatBuffer;

/**
 * Zbiorcze rysowanie w świecie (jeden draw call na kształt). Współrzędne są już względne
 * wobec kamery. Test głębi jest zawsze włączony.
 */
final class WorldDraw {
	private WorldDraw() {
	}

	static EntityRenderDispatcher camera() {
		return MinecraftClient.getInstance().getEntityRenderManager();
	}

	/** Zapamiętuje stan GL i ustawia płaskie kształty; zawsze sparuj z restore() w finally. */
	static GlState begin() {
		GlState state = GlState.capture();
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.disableTexture();
		GlStateManager.disableAlphaTest();
		GlStateManager.disableCull();
		GlStateManager.disableLighting();
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		GlStateManager.enableDepthTest();
		GlStateManager.depthMask(false);
		return state;
	}

	/**
	 * Jak daleko wolno pokazywać oznaczenia encji. Przy rysowaniu modułów mgła gry jest już wyłączona,
	 * więc bez tego ramki przebijałyby ślepotę, wodę i lawę.
	 */
	static double sightLimit(float partialTicks) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Entity view = mc.getCameraEntity();
		if (mc.world == null || view == null) return 0;
		Material in = Camera.getSubmergedBlock(mc.world, view, partialTicks).getMaterial();
		if (in == Material.LAVA) return 1.5;
		if (view instanceof LivingEntity && ((LivingEntity) view).hasStatusEffect(StatusEffect.BLINDNESS)) return 5;
		return in == Material.WATER ? 16 : Double.MAX_VALUE;
	}

	static void lineWidth(float width) {
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(width);
	}

	static BufferBuilder buffer(int mode) {
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(mode, VertexFormats.POSITION_COLOR);
		return b;
	}

	static void vertex(BufferBuilder b, double x, double y, double z, int argb) {
		b.vertex(x, y, z).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).next();
	}

	static void draw() {
		Tessellator.getInstance().draw();
	}

	private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
	/** Ile bloków ma piksel w odległości 1 bloku od kamery. */
	private static double pixel;

	/**
	 * Zaczyna grube odcinki ({@link #thick}). Zwykłych linii GL nie używamy: wiele sterowników rysuje je
	 * zawsze z grubością 1 piksela.
	 */
	static BufferBuilder thickLines() {
		GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
		pixel = 2 / Math.max(0.01, Math.abs(PROJECTION.get(5))) / Math.max(1, MinecraftClient.getInstance().height);
		return buffer(GL11.GL_QUADS);
	}

	/** Odcinek zwrócony do kamery: środek o grubości {@code core} pikseli i {@code soft} pikseli gasnącej krawędzi. */
	static void thick(BufferBuilder b, double[] from, double[] to, int c0, int c1, double core, double soft) {
		double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
		double sx = dy * from[2] - dz * from[1], sy = dz * from[0] - dx * from[2], sz = dx * from[1] - dy * from[0];
		double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
		if (length < 1e-9) return;
		double w0 = Math.sqrt(from[0] * from[0] + from[1] * from[1] + from[2] * from[2]) * pixel / length;
		double w1 = Math.sqrt(to[0] * to[0] + to[1] * to[1] + to[2] * to[2]) * pixel / length;
		double half = core / 2, edge = half + soft;
		strip(b, from, to, sx, sy, sz, w0, w1, -edge, -half, c0 & 0xFFFFFF, c1 & 0xFFFFFF, c0, c1);
		if (half > 0) strip(b, from, to, sx, sy, sz, w0, w1, -half, half, c0, c1, c0, c1);
		strip(b, from, to, sx, sy, sz, w0, w1, half, edge, c0, c1, c0 & 0xFFFFFF, c1 & 0xFFFFFF);
	}

	private static void strip(BufferBuilder b, double[] p, double[] q, double sx, double sy, double sz, double w0, double w1,
			double a, double c, int pa, int qa, int pc, int qc) {
		near(b, p, sx, sy, sz, w0 * a, pa);
		near(b, q, sx, sy, sz, w1 * a, qa);
		near(b, q, sx, sy, sz, w1 * c, qc);
		near(b, p, sx, sy, sz, w0 * c, pc);
	}

	/** Przysuwa punkt o 1,5% do kamery: na ekranie jest w tym samym miejscu, ale połowa wstążki nie wnika w blok. */
	private static void near(BufferBuilder b, double[] p, double sx, double sy, double sz, double w, int color) {
		vertex(b, (p[0] + sx * w) * 0.985, (p[1] + sy * w) * 0.985, (p[2] + sz * w) * 0.985, color);
	}

	/** 12 krawędzi pudełka jako grube odcinki. */
	static void boxThick(BufferBuilder b, Box box, int color, double width) {
		double[] x = {box.minX, box.maxX}, y = {box.minY, box.maxY}, z = {box.minZ, box.maxZ};
		for (int i = 0; i < 2; i++) {
			for (int j = 0; j < 2; j++) {
				thick(b, new double[]{x[0], y[i], z[j]}, new double[]{x[1], y[i], z[j]}, color, color, width, 0.7);
				thick(b, new double[]{x[i], y[0], z[j]}, new double[]{x[i], y[1], z[j]}, color, color, width, 0.7);
				thick(b, new double[]{x[i], y[j], z[0]}, new double[]{x[i], y[j], z[1]}, color, color, width, 0.7);
			}
		}
	}

	/** 6 ścian pudełka jako GL_QUADS. */
	static void boxFaces(BufferBuilder b, Box box, int color) {
		double x0 = box.minX, x1 = box.maxX, y0 = box.minY, y1 = box.maxY, z0 = box.minZ, z1 = box.maxZ;
		double[][] faces = {
				{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
				{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
				{x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
				{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
				{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
				{x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}};
		for (double[] f : faces) {
			for (int i = 0; i < 12; i += 3) vertex(b, f[i], f[i + 1], f[i + 2], color);
		}
	}
}
