package pl.bulion.modules.world;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.GlState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** Animowany obrys wskazywanego bloku. Test głębi jest włączony, więc nie widać go przez ściany. */
public class BlockOverlayModule extends Module {
	private static final int GLIDE = 0, CLAMP = 1, FADE = 2, NONE = 3;
	private static final int FRAME = 0, CORNERS = 1, SCAN = 2, RUNNING = 3;
	/** Na tyle części dzielimy krawędź, żeby gradient i biegnące światło były gładkie. */
	private static final int PARTS = 10, MAX_GONE = 6;
	private static final float APPEAR = 0.22F, VANISH = 0.3F;

	private final ModeSetting animation = add(new ModeSetting("animation", "Animacja", "Płynne przejście", "Zaciskanie", "Zanikanie", "Brak"));
	private final ModeSetting style = add(new ModeSetting("style", "Styl", "Ramka", "Narożniki", "Skaner", "Biegnące światło"));
	private final NumberSetting speed = add(new NumberSetting("speed", "Szybkość", 1, 0.3, 3, 0.1));
	private final ColorSetting outline = add(new ColorSetting("outline", "Kolor obrysu", 0xFFE8A23D));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", 0xFFE8506A));
	private final NumberSetting width = add(new NumberSetting("width", "Grubość", 2, 1, 6, 0.5));
	private final BooleanSetting glow = add(new BooleanSetting("glow", "Poświata", true));
	private final BooleanSetting fill = add(new BooleanSetting("fill", "Wypełnienie", true));
	private final ColorSetting fillColor = add(new ColorSetting("fillColor", "Kolor wypełnienia", 0x33E8A23D));
	private final BooleanSetting pulse = add(new BooleanSetting("pulse", "Pulsowanie", true));

	private static final class Gone {
		double[] box;
		float age;
		float strength;
	}

	/** Pudełka w świecie: {minX, minY, minZ, maxX, maxY, maxZ}. */
	private double[] shown;
	private BlockPos target;
	private World world;
	private float age;
	private boolean drawn;
	private long last;
	private double clock;
	private final Deque<Gone> gone = new ArrayDeque<Gone>();

	public BlockOverlayModule() {
		super("blockoverlay", "Podświetlenie bloku", "Animowany obrys bloku, na który patrzysz.", Category.WORLD);
	}

	/** Włączony moduł albo null. */
	public static BlockOverlayModule active() {
		Module m = Bulion.modules().get("blockoverlay");
		return m != null && m.isEnabled() ? (BlockOverlayModule) m : null;
	}

	@Override
	protected void onDisable() {
		shown = null;
		target = null;
		gone.clear();
	}

	private Box selection(PlayerEntity player, BlockHitResult hit) {
		if (player == null || hit == null || hit.type != BlockHitResult.Type.BLOCK || mc().world == null) return null;
		BlockPos pos = hit.getBlockPos();
		Block block = mc().world.getBlockState(pos).getBlock();
		if (block.getMaterial() == Material.AIR || !mc().world.getWorldBorder().contains(pos)) return null;
		block.setBoundingBox(mc().world, pos);
		Box box = block.getSelectionBox(mc().world, pos);
		return box == null ? null : box.expand(0.002, 0.002, 0.002);
	}

	/** Zastępuje zwykły obrys (w tym samym miejscu klatki, więc woda go nie zasłania); warunki takie same jak w grze. */
	public void draw(PlayerEntity player, BlockHitResult hit, int pass, float pt) {
		if (pass != 0) return;
		Box box = selection(player, hit);
		if (box == null) return;
		float dt = advance();
		drawn = true;
		double[] to = {box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ};
		if (shown == null || !hit.getBlockPos().equals(target)) {
			boolean far = shown == null || distance(shown, to) > 4;
			if (shown != null && (far || animation.getIndex() != GLIDE)) leave();
			if (far || animation.getIndex() != GLIDE) {
				shown = to;
				age = 0;
			}
			target = hit.getBlockPos();
		}
		age += dt * speed.getFloat();
		// Dojście wykładnicze: szybki start, miękkie zatrzymanie, bez zależności od liczby klatek.
		double k = animation.getIndex() == GLIDE ? 1 - Math.exp(-dt * 20 * speed.get()) : 1;
		for (int i = 0; i < 6; i++) shown[i] = Math.abs(to[i] - shown[i]) < 0.001 ? to[i] : shown[i] + (to[i] - shown[i]) * k;

		float t = animation.getIndex() == NONE ? 1 : Math.min(1, age / APPEAR), eased = 1 - (1 - t) * (1 - t) * (1 - t);
		render(animation.getIndex() == CLAMP ? grown(shown, 0.22 * (1 - eased)) : shown, eased, true);
	}

	/** Znikające obrysy; tu też zauważamy, że gracz przestał patrzeć na blok. */
	@Override
	public void onRenderWorld(float pt) {
		if (world != mc().world) {
			world = mc().world;
			shown = null;
			target = null;
			gone.clear();
		}
		if (!drawn) {
			advance();
			if (shown != null) leave();
			shown = null;
			target = null;
		}
		drawn = false;
		for (Iterator<Gone> it = gone.iterator(); it.hasNext(); ) {
			Gone g = it.next();
			float t = g.age / VANISH;
			if (t >= 1) {
				it.remove();
				continue;
			}
			float left = (1 - t) * (1 - t);
			render(animation.getIndex() == CLAMP ? grown(g.box, 0.15 * (1 - left)) : g.box, left * g.strength, false);
		}
	}

	private void leave() {
		if (animation.getIndex() == NONE) return;
		Gone g = new Gone();
		g.box = shown.clone();
		// Przy szybkim rozglądaniu się ledwo pokazane obrysy nie zostawiają mocnych śladów.
		g.strength = Math.min(1, age / APPEAR) * 0.8F;
		if (gone.size() >= MAX_GONE) gone.removeFirst();
		gone.addLast(g);
	}

	private float advance() {
		long now = System.nanoTime();
		float dt = Math.max(0, Math.min(0.1F, (now - last) / 1e9F));
		last = now;
		clock += dt * speed.get();
		for (Gone g : gone) g.age += dt * speed.getFloat();
		return dt;
	}

	private static double distance(double[] a, double[] b) {
		double sum = 0;
		for (int i = 0; i < 3; i++) {
			double d = (a[i] + a[i + 3] - b[i] - b[i + 3]) / 2;
			sum += d * d;
		}
		return Math.sqrt(sum);
	}

	private static double[] grown(double[] b, double by) {
		return new double[]{b[0] - by, b[1] - by, b[2] - by, b[3] + by, b[4] + by, b[5] + by};
	}

	// --- Rysowanie

	private void render(double[] world, float alpha, boolean detailed) {
		if (alpha <= 0.01F) return;
		EntityRenderDispatcher cam = WorldDraw.camera();
		double[] b = {world[0] - cam.cameraX, world[1] - cam.cameraY, world[2] - cam.cameraZ,
				world[3] - cam.cameraX, world[4] - cam.cameraY, world[5] - cam.cameraZ};
		float beat = pulse.get() ? (float) (0.5 + 0.5 * Math.sin(clock * 3.2)) : 1;
		GlState state = WorldDraw.begin();
		try {
			if (fill.get()) {
				WorldDraw.boxFaces(WorldDraw.buffer(GL11.GL_QUADS), new Box(b[0], b[1], b[2], b[3], b[4], b[5]),
						Colors.fade(fillColor.get(), alpha * (0.55F + 0.45F * beat)));
				WorldDraw.draw();
			}
			if (style.getIndex() == SCAN && detailed) scan(b, alpha);
			if (glow.get()) {
				GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
				lines(b, 0, 6 + width.getFloat() * 2, alpha * (0.3F + 0.25F * beat));
				GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
			}
			lines(b, width.getFloat(), 0.7F, alpha);
		} finally {
			state.restore();
		}
	}

	private void lines(double[] b, float core, float soft, float alpha) {
		BufferBuilder buffer = WorldDraw.thickLines();
		for (int axis = 0; axis < 3; axis++) {
			int u = (axis + 1) % 3, v = (axis + 2) % 3;
			for (int corner = 0; corner < 4; corner++) {
				double[] p = new double[3];
				p[u] = b[u + (corner & 1) * 3];
				p[v] = b[v + (corner >> 1) * 3];
				double from = b[axis], length = b[axis + 3] - from;
				for (int i = 0; i < PARTS; i++) {
					// Narożniki: tylko po 30% z każdego końca.
					if (style.getIndex() == CORNERS && i >= 3 && i < PARTS - 3) continue;
					double[] q = p.clone();
					p[axis] = from + length * i / PARTS;
					q[axis] = from + length * (i + 1) / PARTS;
					WorldDraw.thick(buffer, p, q, colorAt(b, p, alpha), colorAt(b, q, alpha), core, soft);
				}
			}
		}
		WorldDraw.draw();
	}

	/** Kolor płynie po skosie bryły; biegnące światło krąży wokół jej pionowej osi. */
	private int colorAt(double[] b, double[] p, float alpha) {
		double x = part(b, p, 0), y = part(b, p, 1), z = part(b, p, 2);
		int color = Colors.cycle(outline.get(), second.get(), (x + y + z) / 3 * 0.8 - clock * 0.25);
		if (style.getIndex() == RUNNING) {
			double angle = Math.atan2(z - 0.5, x - 0.5) / (Math.PI * 2) + y * 0.25 - clock * 0.55;
			double wave = 0.5 + 0.5 * Math.cos(angle * Math.PI * 4);
			alpha *= (float) (0.12 + 0.88 * wave * wave * wave);
		}
		return Colors.fade(color, alpha);
	}

	private static double part(double[] b, double[] p, int axis) {
		double length = b[axis + 3] - b[axis];
		return length < 1e-6 ? 0.5 : (p[axis] - b[axis]) / length;
	}

	/** Pas światła jeżdżący po bokach w górę i w dół, z gasnącym ogonem. */
	private void scan(double[] b, float alpha) {
		double phase = clock * 0.45 % 1 * 2;
		boolean up = phase < 1;
		double t = up ? phase : 2 - phase, height = b[4] - b[1];
		t = t * t * (3 - 2 * t);
		double y = b[1] + height * t, tail = Math.max(b[1], Math.min(b[4], y + (up ? -0.35 : 0.35) * height));
		double[][] ring = {{b[0], b[2]}, {b[3], b[2]}, {b[3], b[5]}, {b[0], b[5]}, {b[0], b[2]}};
		int bright = Colors.fade(Colors.cycle(outline.get(), second.get(), t * 0.5), alpha * 0.55F);
		BufferBuilder buffer = WorldDraw.buffer(GL11.GL_QUADS);
		for (int i = 0; i < 4; i++) {
			WorldDraw.vertex(buffer, ring[i][0], y, ring[i][1], bright);
			WorldDraw.vertex(buffer, ring[i + 1][0], y, ring[i + 1][1], bright);
			WorldDraw.vertex(buffer, ring[i + 1][0], tail, ring[i + 1][1], bright & 0xFFFFFF);
			WorldDraw.vertex(buffer, ring[i][0], tail, ring[i][1], bright & 0xFFFFFF);
		}
		WorldDraw.draw();
		buffer = WorldDraw.thickLines();
		int line = Colors.fade(bright | 0xFF000000, alpha);
		for (int i = 0; i < 4; i++) {
			WorldDraw.thick(buffer, new double[]{ring[i][0], y, ring[i][1]}, new double[]{ring[i + 1][0], y, ring[i + 1][1]}, line, line, width.getFloat(), 0.7);
		}
		WorldDraw.draw();
	}
}
