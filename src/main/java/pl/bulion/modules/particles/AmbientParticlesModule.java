package pl.bulion.modules.particles;

import net.minecraft.entity.Entity;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;

public final class AmbientParticlesModule extends EffectModule {
	private static final int LIMIT = 150;
	private static final int FADE_TICKS = 20;

	private final ModeSetting type = add(new ModeSetting("type", "Rodzaj", "Świetliki", "Płatki"));
	private final NumberSetting amount = add(new NumberSetting("amount", "Liczba", 50, 10, LIMIT, 5));
	private final NumberSetting radius = add(new NumberSetting("radius", "Zasięg", 8, 3, 16, 1));
	private final NumberSetting size = add(new NumberSetting("size", "Rozmiar", 0.05, 0.02, 0.15, 0.01));
	private final ColorSetting fireflyColor = add(new ColorSetting("firefly_color", "Kolor świetlików", 0xE0D8FF70));
	private final ColorSetting petalColor = add(new ColorSetting("petal_color", "Kolor płatków", 0xD0FFB7CE));

	private final ParticlePool pool = new ParticlePool(LIMIT);
	private int lastType = -1;

	public AmbientParticlesModule() {
		super("ambient_particles", "Cząsteczki otoczenia", "Świetliki lub płatki wokół gracza.", pl.bulion.module.Category.WORLD);
	}

	@Override
	protected void update() {
		Entity player = mc().player;
		if (player == null) return;
		boolean petals = type.getIndex() == 1;
		if (lastType != type.getIndex()) {
			lastType = type.getIndex();
			pool.clear();
		}
		pool.tick();
		double limit = radius.get() * 1.5;
		for (int i = pool.size() - 1; i >= 0; i--) {
			Particle p = pool.get(i);
			double dx = p.x - player.x, dy = p.y - player.y, dz = p.z - player.z;
			// Np. po teleportacji lub szybkim biegu: zrób miejsce bliżej gracza.
			if (dx * dx + dy * dy + dz * dz > limit * limit) {
				pool.remove(i);
				continue;
			}
			if (petals) {
				p.vx = Math.sin(p.age * 0.08 + p.phase) * 0.02;
				p.vz = Math.cos(p.age * 0.06 + p.phase) * 0.02;
			} else {
				p.vx = clamp(p.vx + between(-0.004F, 0.004F), 0.025);
				p.vy = clamp(p.vy + between(-0.003F, 0.003F), 0.012);
				p.vz = clamp(p.vz + between(-0.004F, 0.004F), 0.025);
			}
		}
		while (pool.size() > amount.getInt()) pool.remove(pool.size() - 1);
		// Kilka na tick, żeby nie pojawiały się wszystkie naraz.
		for (int i = 0; i < 3 && pool.size() < amount.getInt(); i++) spawn(player, petals);
	}

	private void spawn(Entity player, boolean petals) {
		double a = random.nextDouble() * Math.PI * 2;
		double d = 1 + Math.sqrt(random.nextDouble()) * (radius.get() - 1);
		float height = petals ? between(0.5F, 5F) : between(0.2F, 3F);
		Particle p = pool.spawn(player.x + Math.cos(a) * d, player.y + height, player.z + Math.sin(a) * d);
		p.shape = petals ? Shapes.PETAL : Shapes.DOT;
		p.life = 100 + random.nextInt(100);
		p.phase = between(0, 6.28F);
		p.size = between(0.7F, 1.3F);
		if (petals) {
			p.vy = -between(0.012F, 0.025F);
			p.roll = p.prevRoll = p.phase;
			p.spin = between(-0.08F, 0.08F);
		}
	}

	private static double clamp(double v, double max) {
		return Math.max(-max, Math.min(max, v));
	}

	@Override
	protected void clear() {
		pool.clear();
	}

	@Override
	protected boolean isIdle() {
		return pool.size() == 0;
	}

	@Override
	protected void draw(ParticleBatch batch, float pt) {
		boolean petals = lastType == 1;
		int color = petals ? petalColor.get() : fireflyColor.get();
		float base = size.getFloat();
		for (int i = 0; i < pool.size(); i++) {
			Particle p = pool.get(i);
			float age = p.age + pt;
			float alpha = Math.max(0, Math.min(1F, Math.min(age, p.life - age) / FADE_TICKS));
			double x = lerp(p.px, p.x, pt), y = lerp(p.py, p.y, pt), z = lerp(p.pz, p.z, pt);
			float half = base * p.size;
			if (petals) {
				batch.shape(p.shape, x, y, z, half, (float) lerp(p.prevRoll, p.roll, pt), Colors.fade(color, alpha));
			} else {
				// Powolne, łagodne pulsowanie i miękka poświata pod rdzeniem.
				alpha *= 0.65F + 0.35F * (float) Math.sin(age * 0.12F + p.phase);
				batch.shape(Shapes.DOT, x, y, z, half * 2.2F, 0, Colors.fade(color, alpha * 0.2F));
				batch.shape(Shapes.DOT, x, y, z, half * 0.8F, 0, Colors.fade(color, alpha));
			}
		}
	}
}
