package pl.bulion.modules.particles;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import pl.bulion.event.GoneReason;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Kilkuetapowe animacje po śmierci zaatakowanego celu; tylko po stronie klienta i bez błysków na cały ekran. */
public final class KillEffectModule extends EffectModule {
	private static final int LIMIT = 700, MAX_BURSTS = 6, BURST_LIFE = 50;
	private static final int DISSOLVE = 0, NOVA = 1, FIREWORKS = 2, LIGHTNING = 3, SOUL = 4, STARS = 5, HEARTS = 6, CONFETTI = 7;
	/** Kiedy Nova przechodzi z wciągania w wybuch. */
	private static final int NOVA_BLAST = 9;
	private static final int[] PALETTE = {0xFFFF6B6B, 0xFFFFD93D, 0xFF6BCB77, 0xFF4D96FF, 0xFFC77DFF};

	private final ModeSetting style = add(new ModeSetting("style", "Styl",
			"Rozpad", "Nova", "Fajerwerki", "Piorun", "Dusza", "Gwiazdy", "Serca", "Konfetti", "Spirala"));
	private final NumberSetting count = add(new NumberSetting("count", "Liczba", 48, 10, 120, 2));
	private final NumberSetting size = add(new NumberSetting("size", "Rozmiar", 0.1, 0.04, 0.25, 0.01));
	private final ColorSetting color = add(new ColorSetting("color", "Kolor (bez konfetti)", 0xFFFF8FB1));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", 0xFF8F7BFF));
	private final BooleanSetting wave = add(new BooleanSetting("wave", "Fala uderzeniowa", true));
	private final BooleanSetting glow = add(new BooleanSetting("glow", "Poświata i smugi", true));
	private final BooleanSetting vanish = add(new BooleanSetting("vanish", "Także gdy cel znika po ciosie", true));

	private static final class Burst {
		int style, age;
		double x, y, z, height;
		/** Łamana pioruna: x, y, z kolejnych punktów. */
		double[] bolt;
	}

	private final ParticlePool pool = new ParticlePool(LIMIT);
	private final List<Burst> bursts = new ArrayList<Burst>();
	private Entity lastHit;
	private int sinceHit;

	public KillEffectModule() {
		super("kill_effect", "Efekt zabójstwa", "Animacja, gdy zaatakowany cel ginie.");
	}

	@Override
	public void onAttack(Entity target) {
		lastHit = target;
		sinceHit = 0;
	}

	@Override
	public void onTargetGone(LivingEntity target, GoneReason reason) {
		if (target instanceof ArmorStandEntity || mc().player == null) return;
		if (reason != GoneReason.DEATH) {
			// Na serwerach z pojedynkami pokonany często od razu znika, bez zwykłej śmierci.
			if (!vanish.get() || !(target instanceof PlayerEntity) || target != lastHit || sinceHit > 20
					|| mc().player.squaredDistanceTo(target) > 64) return;
		}
		checkWorld();
		Burst b = new Burst();
		b.style = style.getIndex();
		b.x = target.x;
		b.y = target.y;
		b.z = target.z;
		b.height = target.height;
		if (bursts.size() >= MAX_BURSTS) bursts.remove(0);
		bursts.add(b);
		begin(b, target);
	}

	// --- Powstawanie cząsteczek

	private int gradient(float t) {
		return Colors.mix(color.get(), second.get(), t);
	}

	private Particle spawn(double x, double y, double z, int shape, int argb, int life) {
		Particle p = pool.spawn(x, y, z);
		p.shape = shape;
		p.color = argb;
		p.life = life;
		p.size = size.getFloat() * between(0.7F, 1.25F);
		p.glow = glow.get() ? 1 : 0;
		return p;
	}

	private void sphere(double x, double y, double z, int n, float speed, int shape, boolean trail, int fixedColor) {
		for (int i = 0; i < n; i++) {
			// Równomiernie po kuli (spirala Fibonacciego), z lekkim rozrzutem.
			double up = 1 - 2 * (i + 0.5) / n, side = Math.sqrt(1 - up * up), a = i * 2.39996;
			float v = speed * between(0.75F, 1.15F);
			Particle p = spawn(x, y, z, shape, fixedColor != 0 ? fixedColor : gradient(random.nextFloat()), 20 + random.nextInt(14));
			p.endColor = fixedColor != 0 ? 0 : second.get();
			p.vx = Math.cos(a) * side * v;
			p.vy = up * v + 0.03;
			p.vz = Math.sin(a) * side * v;
			p.drag = 0.9F;
			p.gravity = 0.007F;
			p.spin = between(-0.25F, 0.25F);
			p.trail = trail && glow.get() ? 2.5F : 0;
		}
	}

	private void begin(Burst b, LivingEntity target) {
		int n = count.getInt();
		double middle = b.y + b.height * 0.5;
		switch (b.style) {
			case DISSOLVE: dissolve(b, target, n * 3); break;
			case NOVA:
				for (int i = 0; i < n; i++) {
					double up = between(-1, 1), side = Math.sqrt(1 - up * up), a = random.nextDouble() * Math.PI * 2, r = between(1.2F, 2);
					Particle p = spawn(b.x + Math.cos(a) * side * r, middle + up * r, b.z + Math.sin(a) * side * r, Shapes.SPARK,
							gradient(random.nextFloat()), NOVA_BLAST);
					// Dolatuje do środka dokładnie na czas wybuchu.
					p.vx = (b.x - p.x) / NOVA_BLAST;
					p.vy = (middle - p.y) / NOVA_BLAST;
					p.vz = (b.z - p.z) / NOVA_BLAST;
					p.trail = glow.get() ? 1.5F : 0;
				}
				break;
			case LIGHTNING:
				strike(b);
				sphere(b.x, b.y + 0.2, b.z, n / 2, 0.2F, Shapes.SPARK, true, 0);
				break;
			case STARS: sphere(b.x, middle, b.z, n, 0.2F, Shapes.STAR, true, 0); break;
			case HEARTS:
				for (int i = 0; i < n; i++) {
					double a = random.nextDouble() * Math.PI * 2;
					Particle p = spawn(b.x + Math.cos(a) * 0.35, b.y + random.nextDouble() * b.height, b.z + Math.sin(a) * 0.35,
							Shapes.HEART, gradient(random.nextFloat()), 28 + random.nextInt(20));
					p.vx = Math.cos(a) * 0.05;
					p.vz = Math.sin(a) * 0.05;
					p.vy = between(0.03F, 0.08F);
					p.drag = 0.96F;
					p.swirl = 0.12F;
					p.delay = random.nextInt(8);
				}
				break;
			case CONFETTI:
				for (int i = 0; i < n; i++) {
					double a = random.nextDouble() * Math.PI * 2;
					float v = between(0.04F, 0.17F);
					Particle p = spawn(b.x, middle, b.z, i % 3 == 0 ? Shapes.SQUARE : Shapes.PETAL, PALETTE[random.nextInt(PALETTE.length)], 40 + random.nextInt(25));
					p.size *= 0.8F;
					p.glow = 0;
					p.vx = Math.cos(a) * v;
					p.vy = between(0.2F, 0.42F);
					p.vz = Math.sin(a) * v;
					p.gravity = 0.018F;
					p.drag = 0.92F;
					p.spin = between(-0.45F, 0.45F);
					p.swirl = between(-0.08F, 0.08F);
					p.delay = i % 3 * 2;
				}
				break;
			default: break; // Fajerwerki, Dusza i Spirala dodają cząsteczki stopniowo.
		}
	}

	/** Sylwetka celu z małych kwadratów, która rozsypuje się od stóp do głowy. */
	private void dissolve(Burst b, LivingEntity target, int n) {
		double yaw = Math.toRadians(target.bodyYaw), cos = Math.cos(yaw), sin = Math.sin(yaw);
		boolean human = target instanceof PlayerEntity;
		for (int i = 0; i < n; i++) {
			double side, up, depth;
			if (human) {
				float part = random.nextFloat();
				if (part < 0.2F) { // głowa
					side = between(-0.25F, 0.25F);
					up = between(1.4F, 1.9F);
					depth = between(-0.25F, 0.25F);
				} else if (part < 0.5F) { // tułów
					side = between(-0.25F, 0.25F);
					up = between(0.7F, 1.4F);
					depth = between(-0.12F, 0.12F);
				} else if (part < 0.72F) { // ręce
					side = between(0.25F, 0.5F) * (random.nextBoolean() ? 1 : -1);
					up = between(0.7F, 1.4F);
					depth = between(-0.12F, 0.12F);
				} else { // nogi
					side = between(-0.25F, 0.25F);
					up = between(0, 0.7F);
					depth = between(-0.12F, 0.12F);
				}
			} else {
				side = between(-0.5F, 0.5F) * target.width;
				depth = between(-0.5F, 0.5F) * target.width;
				up = random.nextFloat() * b.height;
			}
			float level = (float) (up / Math.max(0.1, b.height));
			Particle p = spawn(b.x + side * cos - depth * sin, b.y + up, b.z + side * sin + depth * cos, Shapes.SQUARE,
					gradient(level), 22 + random.nextInt(16));
			p.size *= 0.55F;
			p.roll = p.prevRoll = (float) (Math.PI / 4);
			p.delay = 3 + Math.round(level * 14) + random.nextInt(3);
			double a = random.nextDouble() * Math.PI * 2;
			p.vx = Math.cos(a) * 0.025;
			p.vz = Math.sin(a) * 0.025;
			p.vy = between(0.02F, 0.07F);
			p.gravity = -0.0015F;
			p.drag = 0.97F;
			p.spin = between(-0.12F, 0.12F);
			p.swirl = 0.09F;
			p.endColor = second.get();
		}
	}

	private void strike(Burst b) {
		int joints = 12;
		b.bolt = new double[(joints + 1) * 3];
		for (int i = 0; i <= joints; i++) {
			// Pierwszy punkt przy ziemi trafia w cel, wyżej piorun się rozchodzi.
			float spread = i == 0 ? 0 : 0.35F;
			b.bolt[i * 3] = b.x + between(-spread, spread);
			b.bolt[i * 3 + 1] = b.y + i * 0.7;
			b.bolt[i * 3 + 2] = b.z + between(-spread, spread);
		}
	}

	@Override
	protected void update() {
		sinceHit++;
		if (sinceHit > 200) lastHit = null;
		for (Iterator<Burst> it = bursts.iterator(); it.hasNext(); ) {
			Burst b = it.next();
			b.age++;
			if (b.age > BURST_LIFE) it.remove();
			else advance(b);
		}
		pool.tick();
	}

	/** Kolejne etapy animacji. */
	private void advance(Burst b) {
		int n = count.getInt();
		double middle = b.y + b.height * 0.5;
		if (b.style == NOVA && b.age == NOVA_BLAST) {
			sphere(b.x, middle, b.z, n, 0.3F, Shapes.SPARK, true, 0);
			sphere(b.x, middle, b.z, n / 2, 0.14F, Shapes.DOT, false, 0);
		} else if (b.style == FIREWORKS && b.age % 6 == 1 && b.age < 24) {
			double x = b.x + between(-1, 1), y = b.y + 1.2 + b.age * 0.07, z = b.z + between(-1, 1);
			sphere(x, y, z, n / 2, 0.19F, Shapes.STAR, true, b.age == 1 ? color.get() : b.age == 7 ? second.get() : PALETTE[random.nextInt(PALETTE.length)]);
		} else if (b.style == LIGHTNING && b.age < 10 && b.age % 3 == 0) {
			strike(b);
		} else if (b.style == SOUL && b.age < 34) {
			double h = b.y + 0.2 + b.age * 0.075;
			for (int i = 0; i < 2; i++) {
				double a = b.age * 0.42 + i * Math.PI, r = 0.6 * (1 - b.age / 50.0);
				Particle p = spawn(b.x + Math.cos(a) * r, h, b.z + Math.sin(a) * r, Shapes.DOT, i == 0 ? color.get() : second.get(), 20);
				p.size *= 0.6F;
				p.vy = -0.008;
			}
		} else if (b.style > CONFETTI && b.age < 22) {
			// Spirala: dwie wstęgi rosnące od stóp ponad głowę.
			for (int i = 0; i < 4; i++) {
				double f = (b.age + (i >> 1) * 0.5) / 22, a = f * Math.PI * 5 + (i & 1) * Math.PI;
				Particle p = spawn(b.x + Math.cos(a) * 0.7, b.y + f * (b.height + 0.5), b.z + Math.sin(a) * 0.7, Shapes.SPARK, gradient((float) f), 22);
				p.vx = Math.cos(a) * 0.012;
				p.vz = Math.sin(a) * 0.012;
				p.vy = 0.01;
				p.spin = 0.15F;
			}
		}
	}

	@Override
	protected void clear() {
		pool.clear();
		bursts.clear();
		lastHit = null;
	}

	@Override
	protected boolean isIdle() {
		return pool.size() == 0 && bursts.isEmpty();
	}

	// --- Rysowanie

	@Override
	protected void draw(ParticleBatch batch, float pt) {
		batch.additive(true);
		for (Burst b : bursts) drawBurst(batch, b, b.age + pt);
		drawGlow(batch, pool, pt);
		batch.additive(false);
		drawFading(batch, pool, pt);
	}

	private void drawBurst(ParticleBatch batch, Burst b, float time) {
		float start = b.style == NOVA ? NOVA_BLAST : 0;
		if (wave.get()) {
			for (int i = 0; i < 2; i++) {
				float t = (time - start - i * 4) / 18;
				if (t <= 0 || t >= 1) continue;
				float eased = 1 - (1 - t) * (1 - t) * (1 - t);
				double r = 0.3 + (2.4 - i * 0.7) * eased;
				int c = Colors.fade(i == 0 ? color.get() : second.get(), (1 - t) * 0.8F);
				batch.flatRing(b.x, b.y + 0.06 + i * 0.02, b.z, r * 0.6, r, c & 0xFFFFFF, c);
				batch.flatRing(b.x, b.y + 0.06 + i * 0.02, b.z, r, r + 0.06, c, c & 0xFFFFFF);
			}
		}
		double middle = b.y + b.height * 0.5;
		if (b.style == NOVA) {
			// Jądro rośnie przy wciąganiu, a po wybuchu szybko gaśnie.
			float k = time < NOVA_BLAST ? time / NOVA_BLAST : Math.max(0, 1 - (time - NOVA_BLAST) / 9);
			batch.glow(b.x, middle, b.z, 0.25 + 0.55 * k + (time > NOVA_BLAST ? (1 - k) * 0.8 : 0), Colors.fade(gradient(1 - k), k * 0.8F));
		} else if (b.style == LIGHTNING && b.bolt != null && time < 14) {
			float k = 1 - time / 14;
			int core = Colors.fade(Colors.mix(color.get(), 0xFFFFFFFF, 0.7F), k), halo = Colors.fade(color.get(), k * 0.1F);
			for (int i = 0; i + 5 < b.bolt.length; i += 3) {
				double[] q = b.bolt;
				// Kilka coraz szerszych warstw daje miękką poświatę.
				for (double w = 0.05; w < 0.2; w += 0.03) batch.beam(q[i], q[i + 1], q[i + 2], q[i + 3], q[i + 4], q[i + 5], w, w, halo, halo);
				batch.beam(q[i], q[i + 1], q[i + 2], q[i + 3], q[i + 4], q[i + 5], 0.035, 0.035, core, core);
			}
			batch.glow(b.x, b.y + 0.2, b.z, 0.9, Colors.fade(color.get(), k * 0.6F));
		} else if (b.style == SOUL && time < 44) {
			float k = Math.min(1, Math.min(time / 6, (44 - time) / 12));
			double y = b.y + 0.4 + time * 0.075, sway = Math.sin(time * 0.25) * 0.08;
			batch.glow(b.x + sway, y, b.z, 0.55, Colors.fade(color.get(), k * 0.6F));
			batch.glow(b.x + sway, y, b.z, 0.2, Colors.fade(0xFFFFFFFF, k * 0.8F));
			batch.beam(b.x + sway, y, b.z, b.x, y - 0.9, b.z, 0.13, 0, Colors.fade(color.get(), k * 0.6F), second.get() & 0xFFFFFF);
		}
	}
}
