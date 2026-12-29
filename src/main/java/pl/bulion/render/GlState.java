package pl.bulion.render;

import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.nio.FloatBuffer;

/**
 * Migawka stanu GL. Przywracanie idzie przez GlStateManager, żeby jego pamięć
 * podręczna zgadzała się z OpenGL. Użycie: {@code GlState s = GlState.capture(); try {...} finally {s.restore();}}
 */
public final class GlState {
	private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
	private final boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
	private final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
	private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
	private final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
	private final boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
	private final boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
	private final boolean lineSmooth = GL11.glIsEnabled(GL11.GL_LINE_SMOOTH);
	private final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
	private final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
	private final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
	private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
	private final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
	private final int shade = GL11.glGetInteger(GL11.GL_SHADE_MODEL);
	private final float lineWidth = GL11.glGetFloat(GL11.GL_LINE_WIDTH);
	private final FloatBuffer color = BufferUtils.createFloatBuffer(16);

	private GlState() {
		GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color);
	}

	public static GlState capture() {
		return new GlState();
	}

	public void restore() {
		if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
		if (texture) GlStateManager.enableTexture(); else GlStateManager.disableTexture();
		if (depth) GlStateManager.enableDepthTest(); else GlStateManager.disableDepthTest();
		if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
		if (alpha) GlStateManager.enableAlphaTest(); else GlStateManager.disableAlphaTest();
		if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
		if (fog) GlStateManager.enableFog(); else GlStateManager.disableFog();
		if (lineSmooth) GL11.glEnable(GL11.GL_LINE_SMOOTH); else GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GlStateManager.depthMask(depthMask);
		GlStateManager.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
		GlStateManager.shadeModel(shade);
		GL11.glLineWidth(lineWidth);
		// Dwa wywołania wymuszają zapis mimo pamięci podręcznej (tablice kolorów ją unieważniają).
		float r = color.get(0), g = color.get(1), b = color.get(2), a = color.get(3);
		GlStateManager.color(r, g, b, a == 0 ? 1 : 0);
		GlStateManager.color(r, g, b, a);
	}
}
