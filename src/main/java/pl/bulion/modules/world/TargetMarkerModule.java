package pl.bulion.modules.world;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import pl.bulion.event.GoneReason;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.GlState;
import pl.bulion.render.Render3D;

public class TargetMarkerModule extends Module {
	private static final int SEGMENTS = 48;
	/** Po odwróceniu wzroku; ostatnie 10 ticków to zanikanie. */
	private static final int LOOK_TICKS = 14;

	private final ModeSetting trigger = add(new ModeSetting("trigger", "Kiedy pokazać",
			"Po uderzeniu", "Po najechaniu", "Jedno i drugie"));
	private final ModeSetting style = add(new ModeSetting("style", "Styl",
			"Duchy", "Celownik", "Fala", "Kryształy", "Spirala"));
	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFFFF5555));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", 0xFFE8A23D));
	private final NumberSetting size = add(new NumberSetting("size", "Rozmiar", 1, 0.5, 2, 0.1));
	private final NumberSetting speed = add(new NumberSetting("speed", "Szybkość", 1, 0.2, 3, 0.1));
	private final BooleanSetting hurt = add(new BooleanSetting("hurt", "Czerwienieje po trafieniu", true));
	private final NumberSetting duration = add(new NumberSetting("duration", "Czas po uderzeniu (s)", 5, 1, 30, 1));
	private final NumberSetting width = add(new NumberSetting("width", "Grubość", 3, 1, 6, 0.5));

	private LivingEntity target;
	private World world;
	/** Czas od ostatniego ataku lub spojrzenia oraz od pojawienia się znacznika (ticki). */
	private int age, shown;
	/** Po ilu tickach od ostatniego ataku lub spojrzenia znacznik znika. */
	private int lifetime;
	/** Kolory bieżącej klatki, z zanikaniem i reakcją na trafienie. */
	private int c1, c2;
	/** Mnożnik rozmiaru z animacji pojawiania i trafienia. */
	private double pop = 1;

	public TargetMarkerModule() {
		super("targetmarker", "Oznaczenie celu", "Animowany efekt wokół celu, którego bijesz albo na którego patrzysz z zasięgu ciosu.", Category.COMBAT);
	}

	@Override
	public void onAttack(Entity entity) {
		if (trigger.getIndex() != 1) mark(entity, duration.getInt() * 20);
	}

	private void mark(Entity entity, int ticks) {
		if (!(entity instanceof LivingEntity) || ((LivingEntity) entity).getHealth() <= 0) return;
		if (entity != target) shown = 0;
		// Spojrzenie na uderzony cel nie skraca czasu po uderzeniu.
		else if (lifetime - age > ticks) return;
		target = (LivingEntity) entity;
		world = mc().world;
		age = 0;
		lifetime = ticks;
	}

	@Override
	public void onTick() {
		// Gra sama wskazuje encję pod celownikiem tylko w zasięgu ciosu i nie przez ściany.
		Entity aimed = mc().targetedEntity;
		if (trigger.getIndex() != 0 && aimed != null && !(aimed instanceof ArmorStandEntity) && !aimed.isInvisible()) {
			mark(aimed, LOOK_TICKS);
		}
		if (target == null) return;
		shown++;
		if (!valid() || ++age > lifetime) clear();
	}

	private boolean valid() {
		return mc().world == world && world != null && !target.removed && target.getHealth() > 0
				&& world.getEntityById(target.getEntityId()) == target;
	}

	@Override
	public void onTargetGone(LivingEntity entity, GoneReason reason) {
		if (entity == target) clear();
	}

	private void clear() {
		target = null;
		world = null;
	}

	@Override
	protected void onDisable() {
		clear();
	}

	@Override
	public void onRenderWorld(float pt) {
		// Niewidzialnego celu nie oznaczamy, żeby nie zdradzać jego pozycji.
		if (target == null || !valid() || target.isInvisible()) return;
		Entity view = mc().getCameraEntity();
		double limit = WorldDraw.sightLimit(pt);
		if (view == null || view.squaredDistanceTo(target) > limit * limit) return;
		double[] at = Render3D.position(target, pt);
		EntityRenderDispatcher cam = WorldDraw.camera();
		float time = (shown + pt) * speed.getFloat();
		float left = lifetime - age - pt;
		float fade = Math.max(0, Math.min(1, Math.min((shown + pt) / 6F, left / 10F)));
		float red = hurt.get() ? Math.max(0, Math.min(1, (target.hurtTime - pt) / 10F)) : 0;
		c1 = Colors.fade(Colors.mix(color.get(), color.get() & 0xFF000000 | 0xFF2020, red), fade);
		c2 = Colors.fade(Colors.mix(second.get(), second.get() & 0xFF000000 | 0xFF2020, red), fade);
		// Wjazd z większego rozmiaru, a po ciosie krótkie odbicie.
		pop = (1 + 0.7 * (1 - fade) * (1 - fade)) * (1 + 0.18 * red * red);
		double x = at[0] - cam.cameraX, y = at[1] - cam.cameraY, z = at[2] - cam.cameraZ;
		double h = target.height, r = (target.width * 0.75 + 0.15) * size.get() * pop;

		GlState state = WorldDraw.begin();
		try {
			switch (style.getIndex()) {
				case 0: ghosts(x, y, z, h, r, time); break;
				case 1: reticle(x, y, z, h, time, cam); break;
				case 2: wave(x, y, z, h, r, time); break;
				case 3: crystals(x, y, z, h, r, time); break;
				default: helix(x, y, z, h, r, time); break;
			}
		} finally {
			state.restore();
		}
	}

	/** Dodawanie kolorów daje wrażenie świecenia; stan przywraca GlState. */
	private static void glow() {
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
	}

	/** Miękka plamka zwrócona do kamery (względem kamery punkt to zarazem kierunek patrzenia). */
	private static void spot(BufferBuilder b, double x, double y, double z, double radius, int color) {
		double flat = Math.sqrt(x * x + z * z), len = Math.sqrt(flat * flat + y * y);
		if (len < 0.05) return;
		double rx = flat < 1e-4 ? 1 : -z / flat, rz = flat < 1e-4 ? 0 : x / flat;
		// Iloczyn wektorowy: „w prawo” x kierunek patrzenia.
		double ux = -rz * y / len, uy = (rz * x - rx * z) / len, uz = rx * y / len;
		int edge = color & 0xFFFFFF;
		for (int i = 0; i < 10; i++) {
			double a0 = i * Math.PI / 5, a1 = (i + 1) * Math.PI / 5;
			double p0 = Math.cos(a0) * radius, q0 = Math.sin(a0) * radius;
			double p1 = Math.cos(a1) * radius, q1 = Math.sin(a1) * radius;
			WorldDraw.vertex(b, x, y, z, color);
			WorldDraw.vertex(b, x + rx * p0 + ux * q0, y + uy * q0, z + rz * p0 + uz * q0, edge);
			WorldDraw.vertex(b, x + rx * p1 + ux * q1, y + uy * q1, z + rz * p1 + uz * q1, edge);
		}
	}

	/** Trzy świecące kule z ogonami krążące na różnych wysokościach. */
	private void ghosts(double x, double y, double z, double h, double r, float time) {
		glow();
		BufferBuilder b = WorldDraw.buffer(GL11.GL_TRIANGLES);
		int tail = 22;
		for (int g = 0; g < 3; g++) {
			for (int i = tail - 1; i >= 0; i--) {
				double t = time * 0.2 - i * 0.075;
				double a = t + g * Math.PI * 2 / 3;
				double up = h * (0.5 + 0.35 * Math.sin(t * 0.8 + g * Math.PI * 2 / 3));
				float f = 1 - i / (float) tail;
				spot(b, x + Math.cos(a) * r, y + up, z + Math.sin(a) * r, 0.17 * size.get() * (0.35 + 0.65 * f),
						Colors.fade(Colors.mix(c2, c1, f), f * 0.75F));
			}
		}
		WorldDraw.draw();
	}

	/** Dwie przeciwbieżne ramki zwrócone do kamery, z płynącym gradientem i poświatą. */
	private void reticle(double x, double y, double z, double h, float time, EntityRenderDispatcher cam) {
		y += h * 0.55;
		double len = Math.sqrt(x * x + y * y + z * z);
		if (len < 0.3) return;
		// Przysunięcie do kamery, żeby ramka nie chowała się w modelu celu.
		double k = 1 - Math.min(target.width * 0.75 + 0.1, len * 0.5) / len;
		double half = 0.55 * size.get() * pop * (1 + 0.06 * Math.sin(time * 0.2)) * Math.max(1, target.width);
		double thick = half * (0.02 + 0.014 * width.getFloat());
		// Obrót skokami: płynnie rusza, zwalnia i chwilę stoi.
		double turn = time / 30.0, whole = Math.floor(turn), part = turn - whole;
		double angle = (whole + part * part * part * (part * (part * 6 - 15) + 10)) * 90;
		GlStateManager.pushMatrix();
		try {
			GlStateManager.translate(x * k, y * k, z * k);
			GlStateManager.rotate(-cam.yaw, 0, 1, 0);
			GlStateManager.rotate(cam.pitch * (mc().options.perspective == 2 ? -1 : 1), 1, 0, 0);
			GlStateManager.rotate((float) angle, 0, 0, 1);
			brackets(half, thick, time * 0.02, 1);
			GlStateManager.rotate((float) (-2 * angle + 45), 0, 0, 1);
			brackets(half * 0.55, thick * 0.6, -time * 0.02, 0.6F);
		} finally {
			GlStateManager.popMatrix();
		}
	}

	/** Cztery zaokrąglone narożniki; ramiona zwężają się i bledną ku końcom. */
	private void brackets(double half, double thick, double flow, float strength) {
		int steps = 24;
		double radius = half * 0.35, arm = half * 0.35;
		double arc = radius * Math.PI / 2, total = arc + 2 * arm;
		double[] px = new double[steps + 1], py = new double[steps + 1], nx = new double[steps + 1], ny = new double[steps + 1];
		for (int i = 0; i <= steps; i++) {
			double d = total * i / steps;
			double a = d < arm ? 0 : d > arm + arc ? Math.PI / 2 : (d - arm) / radius;
			nx[i] = Math.cos(a);
			ny[i] = Math.sin(a);
			px[i] = half - radius + nx[i] * radius - Math.max(0, d - arm - arc);
			py[i] = half - radius + ny[i] * radius - Math.max(0, arm - d);
		}
		for (int corner = 0; corner < 4; corner++) {
			double cos = corner == 0 ? 1 : corner == 2 ? -1 : 0, sin = corner == 1 ? 1 : corner == 3 ? -1 : 0;
			// 0: poświata na zewnątrz, 1: do środka, 2: sama ramka.
			for (int layer = 0; layer < 3; layer++) {
				if (layer == 2) {
					GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
				} else {
					glow();
				}
				BufferBuilder b = WorldDraw.buffer(GL11.GL_QUAD_STRIP);
				for (int i = 0; i <= steps; i++) {
					double f = i / (double) steps;
					float taper = (float) Math.sin(Math.PI * (0.08 + 0.84 * f));
					int c = Colors.fade(Colors.cycle(c1, c2, (corner + f) / 4 + flow), taper * strength);
					double w = thick * (0.35 + 0.65 * taper);
					double from = layer == 0 ? w : -w, to = layer == 0 ? w + thick * 3 : layer == 1 ? -w - thick * 3 : w;
					int start = layer == 2 ? c : Colors.fade(c, 0.45F), end = layer == 2 ? c : c & 0xFFFFFF;
					point(b, px[i] + nx[i] * from, py[i] + ny[i] * from, cos, sin, start);
					point(b, px[i] + nx[i] * to, py[i] + ny[i] * to, cos, sin, end);
				}
				WorldDraw.draw();
			}
		}
	}

	private static void point(BufferBuilder b, double x, double y, double cos, double sin, int color) {
		WorldDraw.vertex(b, x * cos - y * sin, x * sin + y * cos, 0, color);
	}

	/** Pierścień jeżdżący w górę i w dół z zanikającą zasłoną za sobą. */
	private void wave(double x, double y, double z, double h, double r, float time) {
		double phase = time * 0.12;
		double top = y + h * (0.5 + 0.5 * Math.sin(phase));
		// Zasłona ciągnie się przeciwnie do ruchu i znika na końcach.
		double end = top - h * 0.35 * Math.cos(phase);
		BufferBuilder b = WorldDraw.buffer(GL11.GL_QUAD_STRIP);
		for (int i = 0; i <= SEGMENTS; i++) {
			double a = i * Math.PI * 2 / SEGMENTS;
			int c = around(i);
			WorldDraw.vertex(b, x + Math.cos(a) * r, top, z + Math.sin(a) * r, Colors.fade(c, 0.55F));
			WorldDraw.vertex(b, x + Math.cos(a) * r, end, z + Math.sin(a) * r, c & 0xFFFFFF);
		}
		WorldDraw.draw();
		WorldDraw.lineWidth(width.getFloat());
		b = WorldDraw.buffer(GL11.GL_LINE_STRIP);
		for (int i = 0; i <= SEGMENTS; i++) {
			double a = i * Math.PI * 2 / SEGMENTS;
			WorldDraw.vertex(b, x + Math.cos(a) * r, top, z + Math.sin(a) * r, around(i));
		}
		WorldDraw.draw();
	}

	/** Płynne przejście między kolorami dookoła okręgu, bez szwu. */
	private int around(int i) {
		return Colors.cycle(c1, c2, i * 2.0 / SEGMENTS + (shown % 100) / 50.0);
	}

	/** Ośmiościenne kryształki krążące wokół celu, z miękką poświatą. */
	private void crystals(double x, double y, double z, double h, double r, float time) {
		int n = 8;
		double w = 0.075 * size.get(), tall = 0.16 * size.get();
		BufferBuilder b = WorldDraw.buffer(GL11.GL_TRIANGLES);
		for (int i = 0; i < n; i++) {
			double a = time * 0.08 + i * Math.PI * 2 / n;
			double cx = x + Math.cos(a) * r, cz = z + Math.sin(a) * r;
			double cy = crystalY(y, h, i, time);
			int base = i % 2 == 0 ? c1 : c2;
			for (int s = 0; s < 4; s++) {
				double a0 = time * 0.1 + s * Math.PI / 2, a1 = a0 + Math.PI / 2;
				// Różne odcienie ścian zastępują oświetlenie.
				int light = Colors.mix(base, base | 0xFFFFFF, s % 2 == 0 ? 0.35F : 0.1F);
				int dark = Colors.mix(base, base & 0xFF000000, s % 2 == 0 ? 0.15F : 0.35F);
				for (int side = 1; side >= -1; side -= 2) {
					int c = side > 0 ? light : dark;
					WorldDraw.vertex(b, cx, cy + side * tall, cz, Colors.mix(c, i % 2 == 0 ? c2 : c1, 0.8F));
					WorldDraw.vertex(b, cx + Math.cos(a0) * w, cy, cz + Math.sin(a0) * w, c);
					WorldDraw.vertex(b, cx + Math.cos(a1) * w, cy, cz + Math.sin(a1) * w, c);
				}
			}
		}
		WorldDraw.draw();
		glow();
		b = WorldDraw.buffer(GL11.GL_TRIANGLES);
		for (int i = 0; i < n; i++) {
			double a = time * 0.08 + i * Math.PI * 2 / n;
			spot(b, x + Math.cos(a) * r, crystalY(y, h, i, time), z + Math.sin(a) * r, tall * 1.8,
					Colors.fade(i % 2 == 0 ? c1 : c2, 0.35F));
		}
		WorldDraw.draw();
	}

	private static double crystalY(double y, double h, int i, float time) {
		return y + h * (i % 2 == 0 ? 0.3 : 0.7) + 0.08 * Math.sin(time * 0.15 + i);
	}

	/** Dwie wstęgi oplatające cel od stóp do głowy. */
	private void helix(double x, double y, double z, double h, double r, float time) {
		glow();
		int steps = 48;
		double thick = 0.035 * width.getFloat() * size.get();
		for (int s = 0; s < 2; s++) {
			BufferBuilder b = WorldDraw.buffer(GL11.GL_QUAD_STRIP);
			for (int i = 0; i <= steps; i++) {
				double f = i / (double) steps;
				double a = time * 0.15 + f * Math.PI * 3 + s * Math.PI;
				int c = Colors.fade(Colors.cycle(c1, c2, f + s * 0.5 - time * 0.02), (float) Math.sin(f * Math.PI));
				double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
				WorldDraw.vertex(b, px, y + f * h - thick, pz, c);
				WorldDraw.vertex(b, px, y + f * h + thick, pz, c);
			}
			WorldDraw.draw();
		}
	}
}
