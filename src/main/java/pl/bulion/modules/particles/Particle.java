package pl.bulion.modules.particles;

/** Jedna cząsteczka z puli; obiekty są używane wielokrotnie. */
final class Particle {
	int shape, color, age, life;
	/** Pozycja w świecie oraz pozycja z poprzedniego ticku (do interpolacji). */
	double x, y, z, px, py, pz;
	/** Prędkość w blokach na tick. */
	double vx, vy, vz;
	float size, roll, prevRoll, spin, gravity, drag;
	/** Indywidualna faza (kołysanie, pulsowanie). */
	float phase;
	/** Kolor na końcu życia (0 = bez zmiany). */
	int endColor;
	/** Ticki bezruchu przed startem; cząsteczka jest widoczna, ale się nie starzeje. */
	int delay;
	/** Skręt prędkości wokół osi pionowej (radiany na tick). */
	float swirl;
	/** Siła poświaty (0..1) i długość smugi w tickach ruchu. */
	float glow, trail;
}
