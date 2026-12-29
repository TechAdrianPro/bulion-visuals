package pl.bulion.render;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import org.lwjgl.opengl.GL11;

/** Wspólne dla Render2D i Render3D. */
final class Draw {
	private Draw() {
	}

	/** Ustawia stan dla płaskich kształtów. Wywołuj po GlState.capture(). */
	static void setup() {
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.disableTexture();
		GlStateManager.disableAlphaTest();
		GlStateManager.disableCull();
		GlStateManager.disableLighting();
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
	}

	static BufferBuilder begin(int mode) {
		BufferBuilder buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(mode, VertexFormats.POSITION_COLOR);
		return buffer;
	}

	static void vertex(BufferBuilder buffer, double x, double y, double z, int argb) {
		buffer.vertex(x, y, z).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).next();
	}

	static void end() {
		Tessellator.getInstance().draw();
	}
}
