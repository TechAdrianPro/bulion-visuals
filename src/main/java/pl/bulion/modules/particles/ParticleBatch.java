package pl.bulion.modules.particles;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import org.lwjgl.opengl.GL11;
import pl.bulion.render.GlState;

/**
 * Wsadowe rysowanie kształtów zwróconych do kamery: jeden zapis stanu GL i jeden draw call
 * między {@link #begin()} a {@link #end()}. Test głębi zostaje włączony.
 */
final class ParticleBatch {
	private static final int RING_SEGMENTS = 32;
	private static final double[] COS = new double[RING_SEGMENTS + 1];
	private static final double[] SIN = new double[RING_SEGMENTS + 1];

	static {
		for (int i = 0; i <= RING_SEGMENTS; i++) {
			double a = i * Math.PI * 2 / RING_SEGMENTS;
			COS[i] = Math.cos(a);
			SIN[i] = Math.sin(a);
		}
	}

	private GlState state;
	private BufferBuilder buffer;
	private double camX, camY, camZ;
	/** Wektory „w prawo” i „w górę” płaszczyzny ekranu. */
	private double rx, rz, ux, uy, uz;

	void begin() {
		MinecraftClient mc = MinecraftClient.getInstance();
		EntityRenderDispatcher cam = mc.getEntityRenderManager();
		camX = cam.cameraX;
		camY = cam.cameraY;
		camZ = cam.cameraZ;
		double yaw = Math.toRadians(cam.yaw);
		double pitch = Math.toRadians(cam.pitch * (mc.options.perspective == 2 ? -1 : 1));
		rx = Math.cos(yaw);
		rz = Math.sin(yaw);
		ux = -Math.sin(yaw) * Math.sin(pitch);
		uy = Math.cos(pitch);
		uz = Math.cos(yaw) * Math.sin(pitch);

		state = GlState.capture();
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.disableTexture();
		GlStateManager.disableAlphaTest();
		GlStateManager.disableCull();
		GlStateManager.disableLighting();
		GlStateManager.disableFog();
		GlStateManager.enableDepthTest();
		GlStateManager.depthMask(false);
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(GL11.GL_TRIANGLES, VertexFormats.POSITION_COLOR);
	}

	/** Sumowanie kolorów (świecenie) albo zwykłe mieszanie; dotyczy tylko kolejnych kształtów. */
	void additive(boolean on) {
		Tessellator.getInstance().draw();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, on ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		buffer.begin(GL11.GL_TRIANGLES, VertexFormats.POSITION_COLOR);
	}

	/** Rysuje zebraną geometrię i przywraca stan GL. Zawsze wołaj w finally po {@link #begin()}. */
	void end() {
		try {
			Tessellator.getInstance().draw();
		} finally {
			state.restore();
			state = null;
			buffer = null;
		}
	}

	/** Kształt o „promieniu” {@code half} bloków, obrócony o {@code roll} radianów. */
	void shape(int shape, double x, double y, double z, float half, float roll, int color) {
		if (color >>> 24 == 0) return;
		float[] o = Shapes.OUTLINES[shape];
		double cos = Math.cos(roll) * half, sin = Math.sin(roll) * half;
		x -= camX;
		y -= camY;
		z -= camZ;
		int n = o.length;
		for (int i = 0; i < n; i += 2) {
			int j = (i + 2) % n;
			vertex(x, y, z, color);
			corner(x, y, z, o[i] * cos - o[i + 1] * sin, o[i] * sin + o[i + 1] * cos, color);
			corner(x, y, z, o[j] * cos - o[j + 1] * sin, o[j] * sin + o[j + 1] * cos, color);
		}
	}

	/** Pierścień zwrócony do kamery; osobne kolory krawędzi wewnętrznej i zewnętrznej. */
	void ring(double x, double y, double z, double inner, double outer, int innerColor, int outerColor) {
		x -= camX;
		y -= camY;
		z -= camZ;
		for (int i = 0; i < RING_SEGMENTS; i++) {
			int j = i + 1;
			corner(x, y, z, COS[i] * inner, SIN[i] * inner, innerColor);
			corner(x, y, z, COS[i] * outer, SIN[i] * outer, outerColor);
			corner(x, y, z, COS[j] * outer, SIN[j] * outer, outerColor);
			corner(x, y, z, COS[i] * inner, SIN[i] * inner, innerColor);
			corner(x, y, z, COS[j] * outer, SIN[j] * outer, outerColor);
			corner(x, y, z, COS[j] * inner, SIN[j] * inner, innerColor);
		}
	}

	/** Miękka plamka światła zwrócona do kamery. */
	void glow(double x, double y, double z, double radius, int color) {
		if (color >>> 24 == 0) return;
		x -= camX;
		y -= camY;
		z -= camZ;
		int edge = color & 0xFFFFFF;
		for (int i = 0; i < RING_SEGMENTS; i += 2) {
			vertex(x, y, z, color);
			corner(x, y, z, COS[i] * radius, SIN[i] * radius, edge);
			corner(x, y, z, COS[i + 2] * radius, SIN[i + 2] * radius, edge);
		}
	}

	/** Poziomy pierścień (na ziemi). */
	void flatRing(double x, double y, double z, double inner, double outer, int innerColor, int outerColor) {
		x -= camX;
		y -= camY;
		z -= camZ;
		for (int i = 0; i < RING_SEGMENTS; i++) {
			int j = i + 1;
			vertex(x + COS[i] * inner, y, z + SIN[i] * inner, innerColor);
			vertex(x + COS[i] * outer, y, z + SIN[i] * outer, outerColor);
			vertex(x + COS[j] * outer, y, z + SIN[j] * outer, outerColor);
			vertex(x + COS[i] * inner, y, z + SIN[i] * inner, innerColor);
			vertex(x + COS[j] * outer, y, z + SIN[j] * outer, outerColor);
			vertex(x + COS[j] * inner, y, z + SIN[j] * inner, innerColor);
		}
	}

	/** Odcinek o grubości zwróconej do kamery; {@code w0}, {@code w1} to połowy szerokości końców. */
	void beam(double x0, double y0, double z0, double x1, double y1, double z1, double w0, double w1, int c0, int c1) {
		x0 -= camX;
		y0 -= camY;
		z0 -= camZ;
		x1 -= camX;
		y1 -= camY;
		z1 -= camZ;
		double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
		// W bok = kierunek odcinka x kierunek patrzenia.
		double sx = dy * z0 - dz * y0, sy = dz * x0 - dx * z0, sz = dx * y0 - dy * x0;
		double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
		if (length < 1e-7) return;
		sx /= length;
		sy /= length;
		sz /= length;
		vertex(x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, c0);
		vertex(x0 + sx * w0, y0 + sy * w0, z0 + sz * w0, c0);
		vertex(x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, c1);
		vertex(x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, c0);
		vertex(x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, c1);
		vertex(x1 - sx * w1, y1 - sy * w1, z1 - sz * w1, c1);
	}

	private void corner(double x, double y, double z, double right, double up, int color) {
		vertex(x + rx * right + ux * up, y + uy * up, z + rz * right + uz * up, color);
	}

	private void vertex(double x, double y, double z, int argb) {
		buffer.vertex(x, y, z).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).next();
	}
}
