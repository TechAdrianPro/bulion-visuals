package pl.bulion.modules.particles;

import net.minecraft.entity.Entity;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;

public final class HitBubbleModule extends EffectModule {
	private static final int LIMIT = 16;

	private final NumberSetting radius = add(new NumberSetting("radius", "Promień", 0.6, 0.2, 1.5, 0.05));
	private final NumberSetting duration = add(new NumberSetting("duration", "Czas trwania (ticki)", 9, 4, 30, 1));
	private final NumberSetting thickness = add(new NumberSetting("thickness", "Grubość", 0.08, 0.02, 0.25, 0.01));
	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xC07FD8FF));

	/** Pierścienie to nieruchome cząsteczki z puli. */
	private final ParticlePool pool = new ParticlePool(LIMIT);

	public HitBubbleModule() {
		super("hit_bubble", "Bąbel trafienia", "Rozszerzający się pierścień w miejscu ataku.");
	}

	@Override
	public void onAttack(Entity target) {
		if (!isCombatTarget(target)) return;
		checkWorld();
		double[] at = hitPoint(target);
		pool.spawn(at[0], at[1], at[2]).life = duration.getInt();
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
		for (int i = 0; i < pool.size(); i++) {
			Particle p = pool.get(i);
			float t = Math.min(1F, (p.age + pt) / p.life);
			double outer = radius.get() * (1 - (1 - t) * (1 - t));
			double inner = Math.max(0, outer - thickness.get());
			int c = Colors.fade(color.get(), 1 - t);
			batch.ring(p.x, p.y, p.z, inner, outer, Colors.fade(c, 0.2F), c);
		}
	}
}
