package pl.bulion.modules.world;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import pl.bulion.render.GlState;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.Render3D;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class JumpRingsModule extends Module {
	private static final int MAX_RINGS = 10;

	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFFE8A23D));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", 0xFFE8566B));
	private final NumberSetting radius = add(new NumberSetting("radius", "Promień końcowy", 1.4, 0.5, 4, 0.1));
	private final NumberSetting duration = add(new NumberSetting("duration", "Czas (ticki)", 16, 5, 40, 1));
	private final NumberSetting width = add(new NumberSetting("width", "Grubość", 3, 1, 6, 0.5));

	private static final class Ring {
		double[] at;
		int age;
	}

	private final List<Ring> rings = new ArrayList<Ring>();
	private World world;

	public JumpRingsModule() {
		super("jumprings", "Kręgi skoku", "Rozszerzający się krąg po skoku.", Category.PLAYER);
	}

	private void checkWorld() {
		if (mc().world != world) {
			world = mc().world;
			rings.clear();
		}
	}

	@Override
	public void onJump() {
		if (mc().player == null) return;
		checkWorld();
		Ring ring = new Ring();
		ring.at = Render3D.position(mc().player, 1);
		if (rings.size() >= MAX_RINGS) rings.remove(0);
		rings.add(ring);
	}

	@Override
	public void onTick() {
		checkWorld();
		for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) {
			if (++it.next().age >= duration.getInt()) it.remove();
		}
	}

	@Override
	protected void onDisable() {
		rings.clear();
		world = null;
	}

	@Override
	public void onRenderWorld(float pt) {
		if (mc().world != world) return;
		if (rings.isEmpty()) return;
		EntityRenderDispatcher cam = WorldDraw.camera();
		GlState state = WorldDraw.begin();
		try {
			for (Ring ring : rings) {
				float t = Math.min(1, (ring.age + pt) / duration.getInt());
				float eased = 1 - (1 - t) * (1 - t);
				double outer = 0.3 + (radius.get() - 0.3) * eased, inner = outer * (0.45 + 0.4 * t);
				double x = ring.at[0] - cam.cameraX, y = ring.at[1] + 0.02 - cam.cameraY, z = ring.at[2] - cam.cameraZ;
				// Miękkie wypełnienie do środka, potem wyraźna krawędź.
				BufferBuilder b = WorldDraw.buffer(GL11.GL_QUAD_STRIP);
				for (int i = 0; i <= 64; i++) {
					double a = i * Math.PI * 2 / 64;
					int c = Colors.fade(Colors.cycle(color.get(), second.get(), i / 64.0 + t * 0.5), 1 - t);
					WorldDraw.vertex(b, x + Math.cos(a) * inner, y, z + Math.sin(a) * inner, c & 0xFFFFFF);
					WorldDraw.vertex(b, x + Math.cos(a) * outer, y, z + Math.sin(a) * outer, Colors.fade(c, 0.5F));
				}
				WorldDraw.draw();
				WorldDraw.lineWidth(width.getFloat());
				b = WorldDraw.buffer(GL11.GL_LINE_STRIP);
				for (int i = 0; i <= 64; i++) {
					double a = i * Math.PI * 2 / 64;
					WorldDraw.vertex(b, x + Math.cos(a) * outer, y, z + Math.sin(a) * outer,
							Colors.fade(Colors.cycle(color.get(), second.get(), i / 64.0 + t * 0.5), 1 - t));
				}
				WorldDraw.draw();
			}
		} finally {
			state.restore();
		}
	}
}
