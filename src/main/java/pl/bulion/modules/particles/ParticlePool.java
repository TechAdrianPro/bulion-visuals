package pl.bulion.modules.particles;

/** Pula o stałej pojemności (twardy limit). Po zapełnieniu nowe cząsteczki nadpisują istniejące, po kolei. */
final class ParticlePool {
	private final Particle[] items;
	private int count, next;

	ParticlePool(int capacity) {
		items = new Particle[capacity];
		for (int i = 0; i < capacity; i++) items[i] = new Particle();
	}

	int size() {
		return count;
	}

	Particle get(int i) {
		return items[i];
	}

	/** Zwraca wyzerowaną cząsteczkę w podanym punkcie. */
	Particle spawn(double x, double y, double z) {
		Particle p;
		if (count < items.length) {
			p = items[count++];
		} else {
			p = items[next];
			next = (next + 1) % items.length;
		}
		p.x = p.px = x;
		p.y = p.py = y;
		p.z = p.pz = z;
		p.vx = p.vy = p.vz = 0;
		p.age = 0;
		p.life = 20;
		p.shape = Shapes.DOT;
		p.color = -1;
		p.size = 0.1F;
		p.roll = p.prevRoll = p.spin = p.gravity = p.phase = 0;
		p.drag = 1;
		p.endColor = p.delay = 0;
		p.swirl = p.glow = p.trail = 0;
		return p;
	}

	/** Usuwa element, przestawiając ostatni na jego miejsce; iteruj od końca. */
	void remove(int i) {
		Particle p = items[i];
		items[i] = items[--count];
		items[count] = p;
	}

	/** Ruch i starzenie; usuwa martwe cząsteczki. */
	void tick() {
		for (int i = count - 1; i >= 0; i--) {
			Particle p = items[i];
			if (p.delay > 0) {
				p.delay--;
				continue;
			}
			if (++p.age >= p.life) {
				remove(i);
				continue;
			}
			p.px = p.x;
			p.py = p.y;
			p.pz = p.z;
			p.prevRoll = p.roll;
			if (p.swirl != 0) {
				double cos = Math.cos(p.swirl), sin = Math.sin(p.swirl), vx = p.vx;
				p.vx = vx * cos - p.vz * sin;
				p.vz = vx * sin + p.vz * cos;
			}
			p.vy -= p.gravity;
			p.vx *= p.drag;
			p.vy *= p.drag;
			p.vz *= p.drag;
			p.x += p.vx;
			p.y += p.vy;
			p.z += p.vz;
			p.roll += p.spin;
		}
	}

	void clear() {
		count = 0;
		next = 0;
	}
}
