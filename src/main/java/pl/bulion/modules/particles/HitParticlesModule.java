package pl.bulion.modules.particles;

import net.minecraft.entity.Entity;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;

public final class HitParticlesModule extends EffectModule {
	private static final int LIMIT = 300;

	/** Kolejność opcji odpowiada stałym w {@link Shapes}; ostatnia miesza kształty. */
	private final ModeSetting shape = add(new ModeSetting("shape", "Kształt",
			"Gwiazdka", "Serce", "Iskra", "Kółko", "Mieszane"));
	private final NumberSetting count = add(new NumberSetting("count", "Liczba", 8, 1, 30, 1));
	private final NumberSetting size = add(new NumberSetting("size", "Rozmiar", 0.08, 0.03, 0.25, 0.01));
	private final NumberSetting life = add(new NumberSetting("life", "Czas życia (ticki)", 18, 5, 60, 1));
	private final NumberSetting speed = add(new NumberSetting("speed", "Prędkość", 0.12, 0.02, 0.4, 0.02));
	private final NumberSetting gravity = add(new NumberSetting("gravity", "Grawitacja", 0.01, 0, 0.04, 0.005));
	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFFFFD45A));

	private final ParticlePool pool = new ParticlePool(LIMIT);

	public HitParticlesModule() {
		super("hit_particles", "Cząsteczki trafienia", "Kształty rozsypujące się z miejsca ataku.");
	}

	@Override
	public void onAttack(Entity target) {
		if (!isCombatTarget(target)) return;
		checkWorld();
		double[] at = hitPoint(target);
		float v = speed.getFloat();
		for (int i = 0; i < count.getInt(); i++) {
			Particle p = pool.spawn(at[0], at[1], at[2]);
			p.shape = shape.getIndex() > Shapes.DOT ? random.nextInt(Shapes.DOT + 1) : shape.getIndex();
			p.color = color.get();
			p.size = size.getFloat() * between(0.75F, 1.25F);
			p.life = Math.max(2, Math.round(life.getInt() * between(0.75F, 1.25F)));
			p.vx = between(-1, 1) * v;
			p.vy = between(-0.4F, 1.2F) * v;
			p.vz = between(-1, 1) * v;
			p.gravity = gravity.getFloat();
			p.drag = 0.9F;
			// Serca zostają pionowo, reszta wiruje.
			if (p.shape != Shapes.HEART) {
				p.roll = p.prevRoll = between(0, 6.28F);
				p.spin = between(-0.25F, 0.25F);
			}
		}
	}

	@Override
	protected void update() {
		pool.tick();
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
		drawFading(batch, pool, pt);
	}
}
