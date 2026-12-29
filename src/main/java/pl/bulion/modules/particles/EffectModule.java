package pl.bulion.modules.particles;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.render.Colors;

import java.util.Random;

/** Wspólna baza efektów: czyszczenie przy wyłączeniu i zmianie świata, pauza gry. */
abstract class EffectModule extends Module {
	protected final Random random = new Random();
	private final double[] hit = new double[3];
	private World world;

	protected EffectModule(String id, String name, String description) {
		this(id, name, description, Category.COMBAT);
	}

	protected EffectModule(String id, String name, String description, Category category) {
		super(id, name, description, category);
	}

	/** Usuwa wszystkie trwające efekty. */
	protected abstract void clear();

	/** Jeden tick efektów (nie w trakcie pauzy). */
	protected void update() {
	}

	protected abstract boolean isIdle();

	protected abstract void draw(ParticleBatch batch, float partialTicks);

	private final ParticleBatch batch = new ParticleBatch();

	/** Czyści efekty po zmianie świata. */
	protected final void checkWorld() {
		World current = mc().world;
		if (current != world) {
			world = current;
			clear();
		}
	}

	@Override
	public void onTick() {
		checkWorld();
		if (!mc().isPaused()) update();
	}

	@Override
	public void onRenderWorld(float partialTicks) {
		checkWorld();
		if (isIdle()) return;
		batch.begin();
		try {
			draw(batch, partialTicks);
		} finally {
			batch.end();
		}
	}

	@Override
	protected void onDisable() {
		clear();
		world = null;
	}

	/** Czy atak na tę encję ma dawać efekty (żywy cel, nie stojak na zbroję). */
	protected static boolean isCombatTarget(Entity target) {
		return target instanceof LivingEntity && !(target instanceof ArmorStandEntity)
				&& ((LivingEntity) target).getHealth() > 0;
	}

	/**
	 * Punkt trafienia: miejsce pod celownikiem (albo środek celu), lekko przysunięty do kamery,
	 * żeby efekt nie chował się w modelu. Zwracana tablica jest współdzielona.
	 */
	protected final double[] hitPoint(Entity target) {
		BlockHitResult result = mc().result;
		if (result != null && result.entity == target && result.pos != null) {
			hit[0] = result.pos.x;
			hit[1] = result.pos.y;
			hit[2] = result.pos.z;
		} else {
			hit[0] = target.x;
			hit[1] = target.y + target.height * 0.6;
			hit[2] = target.z;
		}
		Entity viewer = mc().player;
		if (viewer != null) {
			double dx = viewer.x - hit[0];
			double dy = viewer.y + viewer.getEyeHeight() - hit[1];
			double dz = viewer.z - hit[2];
			double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (length > 0.5) {
				double f = 0.2 / length;
				hit[0] += dx * f;
				hit[1] += dy * f;
				hit[2] += dz * f;
			}
		}
		return hit;
	}

	protected final float between(float min, float max) {
		return min + random.nextFloat() * (max - min);
	}

	protected static double lerp(double a, double b, float t) {
		return a + (b - a) * t;
	}

	private static float progress(Particle p, float pt) {
		return p.delay > 0 ? 0 : Math.min(1F, (p.age + pt) / p.life);
	}

	private static int colorAt(Particle p, float t) {
		return p.endColor == 0 ? p.color : Colors.mix(p.color, p.endColor, t);
	}

	/** Rysuje cząsteczki puli, które pod koniec życia bledną i maleją. */
	protected static void drawFading(ParticleBatch batch, ParticlePool pool, float pt) {
		for (int i = 0; i < pool.size(); i++) {
			Particle p = pool.get(i);
			float t = progress(p, pt), fade = t < 0.6F ? 1F : (1F - t) / 0.4F;
			batch.shape(p.shape, lerp(p.px, p.x, pt), lerp(p.py, p.y, pt), lerp(p.pz, p.z, pt),
					p.size * (0.6F + 0.4F * fade), (float) lerp(p.prevRoll, p.roll, pt),
					Colors.fade(colorAt(p, t), fade));
		}
	}

	/** Poświata i smugi; najlepiej wyglądają przy sumowaniu kolorów. */
	protected static void drawGlow(ParticleBatch batch, ParticlePool pool, float pt) {
		for (int i = 0; i < pool.size(); i++) {
			Particle p = pool.get(i);
			if (p.glow <= 0 && p.trail <= 0) continue;
			float t = progress(p, pt), fade = t < 0.6F ? 1F : (1F - t) / 0.4F;
			double x = lerp(p.px, p.x, pt), y = lerp(p.py, p.y, pt), z = lerp(p.pz, p.z, pt);
			int c = colorAt(p, t);
			if (p.glow > 0) batch.glow(x, y, z, p.size * 2.4, Colors.fade(c, fade * 0.3F * p.glow));
			if (p.trail > 0) {
				batch.beam(x, y, z, x - p.vx * p.trail, y - p.vy * p.trail, z - p.vz * p.trail, p.size * 0.45, 0, Colors.fade(c, fade * 0.7F), c & 0xFFFFFF);
			}
		}
	}
}
