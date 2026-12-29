package pl.bulion.modules.particles;

/**
 * Kształty generowane w kodzie: obrysy w kwadracie [-1, 1], {x0, y0, x1, y1, ...}.
 * Każdy jest „gwiaździsty” względem środka, więc można go wypełnić wachlarzem trójkątów.
 */
final class Shapes {
	static final int STAR = 0, HEART = 1, SPARK = 2, DOT = 3, PETAL = 4, SQUARE = 5;

	static final float[][] OUTLINES = {
			star(5, 1F, 0.45F),
			heart(20),
			star(4, 1F, 0.18F),
			ellipse(12, 1F, 1F),
			ellipse(10, 0.55F, 1F),
			ellipse(4, 1F, 1F)
	};

	private Shapes() {
	}

	private static float[] star(int arms, float outer, float inner) {
		float[] out = new float[arms * 4];
		for (int i = 0; i < arms * 2; i++) {
			double a = Math.PI / 2 + i * Math.PI / arms;
			float r = (i & 1) == 0 ? outer : inner;
			out[i * 2] = (float) Math.cos(a) * r;
			out[i * 2 + 1] = (float) Math.sin(a) * r;
		}
		return out;
	}

	private static float[] heart(int n) {
		float[] out = new float[n * 2];
		for (int i = 0; i < n; i++) {
			double t = i * Math.PI * 2 / n;
			double s = Math.sin(t);
			out[i * 2] = (float) (s * s * s);
			out[i * 2 + 1] = (float) ((13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t)
					- Math.cos(4 * t)) / 16 + 0.15);
		}
		return out;
	}

	private static float[] ellipse(int n, float rx, float ry) {
		float[] out = new float[n * 2];
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2 / n;
			out[i * 2] = (float) Math.cos(a) * rx;
			out[i * 2 + 1] = (float) Math.sin(a) * ry;
		}
		return out;
	}
}
