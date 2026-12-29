package pl.bulion.render;

public final class Colors {
	private Colors() {
	}

	/** Ten sam kolor z alfą pomnożoną przez {@code factor} (0..1). */
	public static int fade(int argb, float factor) {
		int a = Math.round((argb >>> 24) * Math.max(0, Math.min(1, factor)));
		return a << 24 | argb & 0xFFFFFF;
	}

	/** Płynne przejście między kolorami (z alfą); t w zakresie 0..1. */
	public static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int from = a >>> shift & 255, to = b >>> shift & 255;
			out |= Math.round(from + (to - from) * t) << shift;
		}
		return out;
	}

	/** Gradient w tę i z powrotem, bez szwu: pełny cykl co 1 jednostkę {@code phase}. */
	public static int cycle(int a, int b, double phase) {
		return mix(a, b, (float) (0.5 - 0.5 * Math.cos(phase * Math.PI * 2)));
	}
}
