package pl.bulion.modules.world;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.GlState;
import pl.bulion.render.Render3D;

import java.util.ArrayDeque;
import java.util.Iterator;

public class TrailModule extends Module {
	/** Większy skok między tickami uznajemy za teleport. */
	private static final double TELEPORT_SQ = 4 * 4;

	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xAAE8A23D));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", 0xAAE8566B));
	private final NumberSetting length = add(new NumberSetting("length", "Długość (ticki)", 20, 5, 60, 1));
	private final NumberSetting height = add(new NumberSetting("height", "Wysokość wstęgi", 0.4, 0.05, 1.8, 0.05));
	private final BooleanSetting firstPerson = add(new BooleanSetting("firstPerson", "Widoczny w 1. osobie", true));

	private static final class Point {
		final double x, y, z;
		int age;

		Point(double x, double y, double z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	/** Od najstarszego do najnowszego; co najwyżej jeden punkt na tick, więc rozmiar ogranicza długość. */
	private final ArrayDeque<Point> points = new ArrayDeque<Point>();
	/** Gracz, do którego należą punkty; nowy obiekt oznacza zmianę świata lub odrodzenie. */
	private Entity owner;

	public TrailModule() {
		super("trail", "Ślad", "Zanikająca wstęga za graczem.", Category.PLAYER);
	}

	@Override
	public void onTick() {
		Entity p = mc().player;
		if (p != owner) {
			points.clear();
			owner = p;
		}
		for (Point point : points) point.age++;
		int max = length.getInt();
		while (!points.isEmpty() && points.peekFirst().age > max) points.pollFirst();

		Point last = points.peekLast();
		if (last != null) {
			double d = sq(p.x - last.x, p.y - last.y, p.z - last.z);
			if (d > TELEPORT_SQ) points.clear();
			else if (d < 0.0004) return;
		}
		if (sq(p.x - p.prevTickX, p.y - p.prevTickY, p.z - p.prevTickZ) > TELEPORT_SQ) points.clear();
		points.addLast(new Point(p.x, p.y, p.z));
	}

	private static double sq(double x, double y, double z) {
		return x * x + y * y + z * z;
	}

	@Override
	protected void onDisable() {
		points.clear();
		owner = null;
	}

	@Override
	public void onRenderWorld(float pt) {
		Entity p = mc().player;
		if (p == null || p != owner || points.isEmpty()) return;
		if (!firstPerson.get() && mc().options.perspective == 0) return;
		double[] head = Render3D.position(p, pt);
		EntityRenderDispatcher cam = WorldDraw.camera();
		float max = length.getInt() + 1;
		double h = height.get();
		GlState state = WorldDraw.begin();
		try {
			BufferBuilder b = WorldDraw.buffer(GL11.GL_QUAD_STRIP);
			// Ostatni punkt to bieżąca pozycja z tego ticku; rysujemy zamiast niego pozycję interpolowaną.
			Point newest = points.peekLast();
			for (Iterator<Point> it = points.iterator(); it.hasNext(); ) {
				Point q = it.next();
				if (q == newest) break;
				float old = (q.age + pt) / max;
				int c = Colors.fade(Colors.mix(color.get(), second.get(), old), 1 - old);
				WorldDraw.vertex(b, q.x - cam.cameraX, q.y - cam.cameraY + 0.05, q.z - cam.cameraZ, c);
				WorldDraw.vertex(b, q.x - cam.cameraX, q.y - cam.cameraY + 0.05 + h, q.z - cam.cameraZ, c);
			}
			if (sq(head[0] - newest.x, head[1] - newest.y, head[2] - newest.z) <= TELEPORT_SQ) {
				int c = color.get();
				WorldDraw.vertex(b, head[0] - cam.cameraX, head[1] - cam.cameraY + 0.05, head[2] - cam.cameraZ, c);
				WorldDraw.vertex(b, head[0] - cam.cameraX, head[1] - cam.cameraY + 0.05 + h, head[2] - cam.cameraZ, c);
			}
			WorldDraw.draw();
		} finally {
			state.restore();
		}
	}
}
