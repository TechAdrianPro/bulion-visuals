package pl.bulion.render;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/**
 * Kształty w świecie; wywołuj tylko z onRenderWorld. Współrzędne to pozycje w świecie.
 * Test głębi jest zawsze włączony (nic nie jest widoczne przez ściany).
 */
public final class Render3D {
	private Render3D() {
	}

	/** Interpolowana pozycja encji: {x, y (stopy), z}. */
	public static double[] position(Entity e, float partialTicks) {
		return new double[]{
				e.prevTickX + (e.x - e.prevTickX) * partialTicks,
				e.prevTickY + (e.y - e.prevTickY) * partialTicks,
				e.prevTickZ + (e.z - e.prevTickZ) * partialTicks};
	}

	private static EntityRenderDispatcher camera() {
		return MinecraftClient.getInstance().getEntityRenderManager();
	}

	private static void setup() {
		Draw.setup();
		GlStateManager.disableFog();
		GlStateManager.enableDepthTest();
		GlStateManager.depthMask(false);
	}

	/** Kwadrat zwrócony do kamery, o boku {@code size} bloków, obrócony o {@code roll} stopni. */
	public static void billboard(double x, double y, double z, float size, float roll, int color) {
		EntityRenderDispatcher cam = camera();
		GlState state = GlState.capture();
		GlStateManager.pushMatrix();
		try {
			setup();
			GlStateManager.translate(x - cam.cameraX, y - cam.cameraY, z - cam.cameraZ);
			GlStateManager.rotate(-cam.yaw, 0, 1, 0);
			int flip = MinecraftClient.getInstance().options.perspective == 2 ? -1 : 1;
			GlStateManager.rotate(cam.pitch * flip, 1, 0, 0);
			GlStateManager.rotate(roll, 0, 0, 1);
			double h = size / 2.0;
			BufferBuilder b = Draw.begin(GL11.GL_QUADS);
			Draw.vertex(b, -h, -h, 0, color);
			Draw.vertex(b, -h, h, 0, color);
			Draw.vertex(b, h, h, 0, color);
			Draw.vertex(b, h, -h, 0, color);
			Draw.end();
		} finally {
			GlStateManager.popMatrix();
			state.restore();
		}
	}

	/** Łamana w świecie: {x0, y0, z0, x1, y1, z1, ...}. */
	public static void polyline(double[] xyz, float width, int color) {
		EntityRenderDispatcher cam = camera();
		GlState state = GlState.capture();
		try {
			setup();
			GL11.glEnable(GL11.GL_LINE_SMOOTH);
			GL11.glLineWidth(width);
			BufferBuilder b = Draw.begin(GL11.GL_LINE_STRIP);
			for (int i = 0; i + 2 < xyz.length; i += 3) {
				Draw.vertex(b, xyz[i] - cam.cameraX, xyz[i + 1] - cam.cameraY, xyz[i + 2] - cam.cameraZ, color);
			}
			Draw.end();
		} finally {
			state.restore();
		}
	}

	/** Poziomy okrąg wokół punktu. */
	public static void circle(double x, double y, double z, double radius, float width, int color) {
		double[] points = new double[65 * 3];
		for (int i = 0; i <= 64; i++) {
			double a = i * Math.PI * 2 / 64;
			points[i * 3] = x + Math.cos(a) * radius;
			points[i * 3 + 1] = y;
			points[i * 3 + 2] = z + Math.sin(a) * radius;
		}
		polyline(points, width, color);
	}
}
