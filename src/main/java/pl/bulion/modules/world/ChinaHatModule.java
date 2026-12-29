package pl.bulion.modules.world;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import org.lwjgl.opengl.GL11;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.GlState;
import pl.bulion.render.Render3D;

public class ChinaHatModule extends Module {
	private static final int SEGMENTS = 40;
	/** Wysokość szyi (osi obrotu głowy) modelu gracza nad stopami. */
	private static final double NECK = 1.4136;
	/** Obniżenie szyi przy skradaniu: 0,2 * 0,9375 (model) + 1 piksel (głowa). */
	private static final double SNEAK_DROP = 0.246;
	/** Rondo nad szyją; czubek głowy jest 0,47 bloku nad szyją. */
	private static final double BRIM = 0.42;

	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0x99E8A23D));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", 0x99E8566B));
	private final NumberSetting radius = add(new NumberSetting("radius", "Promień", 0.55, 0.4, 0.9, 0.05));
	private final NumberSetting height = add(new NumberSetting("height", "Wysokość", 0.3, 0.2, 0.6, 0.05));

	public ChinaHatModule() {
		super("chinahat", "Chiński kapelusz", "Stożek nad głową, widoczny w trzeciej osobie.", Category.PLAYER);
	}

	@Override
	public void onRenderWorld(float pt) {
		ClientPlayerEntity p = mc().player;
		if (p == null || mc().options.perspective == 0 || mc().getCameraEntity() != p
				|| p.isInvisible() || p.isSleeping() || p.getHealth() <= 0) return;
		double[] at = Render3D.position(p, pt);
		EntityRenderDispatcher cam = WorldDraw.camera();
		float yaw = p.prevHeadYaw + wrap(p.headYaw - p.prevHeadYaw) * pt;
		float pitch = p.prevPitch + (p.pitch - p.prevPitch) * pt;
		double r = radius.get(), top = BRIM + height.get();
		int edge = color.get();
		// Jaśniejszy czubek i ciemniejsza co druga krawędź dają wrażenie bryły bez oświetlenia.
		int tip = Colors.fade(Colors.mix(edge, second.get(), 0.5F), 0.6F);
		double flow = (System.nanoTime() / 1000000L % 4000) / 4000.0;

		GlState state = WorldDraw.begin();
		GlStateManager.pushMatrix();
		try {
			GlStateManager.translate(at[0] - cam.cameraX, at[1] - cam.cameraY + NECK - (p.isSneaking() ? SNEAK_DROP : 0),
					at[2] - cam.cameraZ);
			GlStateManager.rotate(-yaw, 0, 1, 0);
			GlStateManager.rotate(pitch, 1, 0, 0);
			BufferBuilder b = WorldDraw.buffer(GL11.GL_TRIANGLE_FAN);
			WorldDraw.vertex(b, 0, top, 0, tip);
			for (int i = 0; i <= SEGMENTS; i++) {
				double a = i * Math.PI * 2 / SEGMENTS;
				WorldDraw.vertex(b, Math.cos(a) * r, BRIM, Math.sin(a) * r, Colors.cycle(edge, second.get(), i / (double) SEGMENTS + flow));
			}
			WorldDraw.draw();

			WorldDraw.lineWidth(2);
			b = WorldDraw.buffer(GL11.GL_LINE_LOOP);
			for (int i = 0; i < SEGMENTS; i++) {
				double a = i * Math.PI * 2 / SEGMENTS;
				WorldDraw.vertex(b, Math.cos(a) * r, BRIM, Math.sin(a) * r,
						Colors.cycle(edge, second.get(), i / (double) SEGMENTS + flow) | 0xFF000000);
			}
			WorldDraw.draw();
		} finally {
			GlStateManager.popMatrix();
			state.restore();
		}
	}

	private static float wrap(float degrees) {
		float d = degrees % 360;
		if (d >= 180) d -= 360;
		if (d < -180) d += 360;
		return d;
	}
}
