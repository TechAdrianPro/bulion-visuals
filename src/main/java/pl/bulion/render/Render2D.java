package pl.bulion.render;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.render.BufferBuilder;

/** Kształty 2D w pikselach GUI, kolory ARGB. Każda metoda przywraca stan GL. */
public final class Render2D {
	private Render2D() {
	}

	public static void rect(float x, float y, float w, float h, int color) {
		gradient(x, y, w, h, color, color, false);
	}

	/** Gradient od {@code from} do {@code to}: w poziomie albo w pionie. */
	public static void gradient(float x, float y, float w, float h, int from, int to, boolean horizontal) {
		GlState state = GlState.capture();
		try {
			Draw.setup();
			BufferBuilder b = Draw.begin(GL11.GL_QUADS);
			Draw.vertex(b, x, y, 0, from);
			Draw.vertex(b, x, y + h, 0, horizontal ? from : to);
			Draw.vertex(b, x + w, y + h, 0, to);
			Draw.vertex(b, x + w, y, 0, horizontal ? to : from);
			Draw.end();
		} finally {
			state.restore();
		}
	}

	/** Kwadratowe piksele rysunku (0 = pusty) w jednym wywołaniu; wierszami, {@code side} na wiersz. */
	public static void pixels(float x, float y, float cell, int[] argb, int side, float alpha) {
		GlState state = GlState.capture();
		try {
			Draw.setup();
			BufferBuilder b = Draw.begin(GL11.GL_QUADS);
			for (int i = 0; i < argb.length; i++) {
				if (argb[i] >>> 24 == 0) continue;
				int color = Colors.fade(argb[i], alpha);
				float left = x + i % side * cell, top = y + i / side * cell;
				Draw.vertex(b, left, top, 0, color);
				Draw.vertex(b, left, top + cell, 0, color);
				Draw.vertex(b, left + cell, top + cell, 0, color);
				Draw.vertex(b, left + cell, top, 0, color);
			}
			Draw.end();
		} finally {
			state.restore();
		}
	}

	public static void roundedRect(float x, float y, float w, float h, float radius, int color) {
		roundedGradient(x, y, w, h, radius, color, color, true);
	}

	/** Zaokrąglony prostokąt z gradientem i miękką krawędzią (bez ząbków). */
	public static void roundedGradient(float x, float y, float w, float h, float radius, int from, int to, boolean horizontal) {
		if (w <= 0 || h <= 0) return;
		float r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
		if (r == 0) {
			gradient(x, y, w, h, from, to, horizontal);
			return;
		}
		int n = 4 * 9;
		float[] px = new float[n + 1], py = new float[n + 1], nx = new float[n + 1], ny = new float[n + 1];
		int[] color = new int[n + 1];
		for (int i = 0; i <= n; i++) {
			int k = i % n, c = k / 9;
			double a = Math.toRadians(c * 90 + k % 9 * 11.25);
			nx[i] = (float) Math.cos(a);
			ny[i] = (float) Math.sin(a);
			px[i] = (c == 0 || c == 3 ? x + w - r : x + r) + nx[i] * r;
			py[i] = (c < 2 ? y + h - r : y + r) + ny[i] * r;
			color[i] = Colors.mix(from, to, horizontal ? (px[i] - x) / w : (py[i] - y) / h);
		}
		GlState state = GlState.capture();
		try {
			Draw.setup();
			BufferBuilder b = Draw.begin(GL11.GL_TRIANGLE_FAN);
			Draw.vertex(b, x + w / 2, y + h / 2, 0, Colors.mix(from, to, 0.5F));
			for (int i = 0; i <= n; i++) Draw.vertex(b, px[i], py[i], 0, color[i]);
			Draw.end();
			b = Draw.begin(GL11.GL_QUAD_STRIP);
			for (int i = 0; i <= n; i++) {
				Draw.vertex(b, px[i], py[i], 0, color[i]);
				Draw.vertex(b, px[i] + nx[i] * 0.5F, py[i] + ny[i] * 0.5F, 0, color[i] & 0xFFFFFF);
			}
			Draw.end();
		} finally {
			state.restore();
		}
	}

	public static void circle(float cx, float cy, float radius, int color) {
		GlState state = GlState.capture();
		try {
			Draw.setup();
			BufferBuilder b = Draw.begin(GL11.GL_TRIANGLE_FAN);
			Draw.vertex(b, cx, cy, 0, color);
			for (int i = 0; i <= 48; i++) {
				double a = i * Math.PI * 2 / 48;
				Draw.vertex(b, cx + Math.cos(a) * radius, cy + Math.sin(a) * radius, 0, color);
			}
			Draw.end();
		} finally {
			state.restore();
		}
	}

	/** Okrąg (sam obwód) o podanej grubości linii. */
	public static void ring(float cx, float cy, float radius, float width, int color) {
		float[] points = new float[49 * 2];
		for (int i = 0; i <= 48; i++) {
			double a = i * Math.PI * 2 / 48;
			points[i * 2] = (float) (cx + Math.cos(a) * radius);
			points[i * 2 + 1] = (float) (cy + Math.sin(a) * radius);
		}
		polyline(points, width, color);
	}

	public static void line(float x1, float y1, float x2, float y2, float width, int color) {
		polyline(new float[]{x1, y1, x2, y2}, width, color);
	}

	/** Łamana: {x0, y0, x1, y1, ...}. Grubość w pikselach ekranu. */
	public static void polyline(float[] xy, float width, int color) {
		GlState state = GlState.capture();
		try {
			Draw.setup();
			GL11.glEnable(GL11.GL_LINE_SMOOTH);
			GL11.glLineWidth(width);
			BufferBuilder b = Draw.begin(GL11.GL_LINE_STRIP);
			for (int i = 0; i + 1 < xy.length; i += 2) Draw.vertex(b, xy[i], xy[i + 1], 0, color);
			Draw.end();
		} finally {
			state.restore();
		}
	}
}
