package pl.bulion.modules.hud;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.util.Window;
import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.module.setting.PixelSetting;
import pl.bulion.render.Render2D;

/**
 * Zastępuje zwykły celownik. Rysowany z mixinu dokładnie wtedy, gdy gra narysowałaby swój,
 * więc w edytorze HUD widać go na środku ekranu (nie da się go przesuwać).
 */
public class CrosshairModule extends Module {
	public static final int SIDE = 15;
	private static final int CUSTOM = 5;
	private static CrosshairModule instance;

	private final ModeSetting shape = add(new ModeSetting("shape", "Kształt", "Krzyż", "T", "Kropka", "Okrąg", "Kwadrat", "Własny rysunek"));
	private final PixelSetting drawing = add(new PixelSetting("drawing", "Własny rysunek", SIDE, preset(0, 0xFF55FF88)));
	private final NumberSetting pixel = add(new NumberSetting("pixel", "Rozmiar piksela rysunku", 2, 1, 6, 1));
	private final NumberSetting size = add(new NumberSetting("size", "Rozmiar", 4, 1, 15, 1));
	private final NumberSetting gap = add(new NumberSetting("gap", "Odstęp", 2, 0, 10, 1));
	private final NumberSetting thickness = add(new NumberSetting("thickness", "Grubość", 1, 1, 5, 1));
	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFF55FF88));
	private final BooleanSetting outline = add(new BooleanSetting("outline", "Czarna obwódka", true));
	private final BooleanSetting dot = add(new BooleanSetting("dot", "Kropka w środku", false));

	public CrosshairModule() {
		super("crosshair", "Własny celownik", "Celownik o wybranym kształcie i kolorze.", Category.HUD);
		instance = this;
	}

	public PixelSetting getDrawing() {
		return drawing;
	}

	public int getPixelSize() {
		return pixel.getInt();
	}

	public void changePixelSize(int by) {
		pixel.set(pixel.get() + by);
	}

	/** Włącza celownik z rysunkiem; wołane po pierwszej zmianie w edytorze. */
	public void useDrawing() {
		shape.setIndex(CUSTOM);
		setEnabled(true);
	}

	/** Gotowe wzory: 0 krzyż, 1 krzyż z kropką, 2 kropka, 3 okrąg, 4 iks, 5 narożniki, 6 strzałka. */
	public static int[] preset(int kind, int color) {
		int[] out = new int[SIDE * SIDE];
		int m = SIDE / 2;
		for (int y = 0; y < SIDE; y++) {
			for (int x = 0; x < SIDE; x++) {
				int dx = Math.abs(x - m), dy = Math.abs(y - m);
				boolean cross = (dx == 0 || dy == 0) && dx + dy >= 2 && dx + dy <= 5;
				boolean on;
				switch (kind) {
					case 0: on = cross; break;
					case 1: on = cross || dx + dy == 0; break;
					case 2: on = dx <= 1 && dy <= 1; break;
					case 3: on = Math.round(Math.sqrt(dx * dx + dy * dy)) == 5 || dx + dy == 0; break;
					case 4: on = dx == dy && dx >= 2 && dx <= 5; break;
					case 5: on = Math.max(dx, dy) == 5 && Math.min(dx, dy) >= 3 || dx + dy == 0; break;
					default: on = y >= m && y - m <= 4 && dx == y - m; break;
				}
				if (on) out[y * SIDE + x] = color;
			}
		}
		return out;
	}

	/** Rysunek powiększony o 1 piksel z każdej strony, z obwódką wokół zamalowanych pól. */
	private int[] composed() {
		int side = SIDE + 2;
		int[] out = new int[side * side];
		for (int y = 0; y < side; y++) {
			for (int x = 0; x < side; x++) {
				int c = drawing.get(x - 1, y - 1);
				if (c >>> 24 == 0) {
					boolean edge = drawing.get(x - 2, y - 1) >>> 24 != 0 || drawing.get(x, y - 1) >>> 24 != 0
							|| drawing.get(x - 1, y - 2) >>> 24 != 0 || drawing.get(x - 1, y) >>> 24 != 0;
					c = outline.get() && edge ? 0xC0000000 : 0;
				}
				out[y * side + x] = c;
			}
		}
		return out;
	}

	/** Rysunek ze środkiem w podanym punkcie; {@code cell} to bok piksela. */
	public void drawCustom(float cx, float cy, float cell, float alpha) {
		int side = SIDE + 2;
		Render2D.pixels(cx - side * cell / 2, cy - side * cell / 2, cell, composed(), side, alpha);
	}

	/** Zwraca true, jeśli narysowano własny celownik i zwykły trzeba pominąć. */
	public static boolean replaceVanilla() {
		CrosshairModule m = instance;
		if (m == null || !m.isEnabled()) return false;
		try {
			m.render();
			// Gra włącza test alfa razem ze swoim celownikiem; zachowujemy ten skutek uboczny.
			GlStateManager.enableAlphaTest();
			return true;
		} catch (RuntimeException e) {
			Bulion.LOG.error("Moduł crosshair zgłosił błąd i został wyłączony", e);
			m.setEnabled(false);
			return false;
		}
	}

	private void render() {
		Window window = new Window(mc());
		int cx = (int) window.getScaledWidth() / 2, cy = (int) window.getScaledHeight() / 2;
		int t = thickness.getInt(), s = size.getInt(), g = gap.getInt();
		int left = cx - t / 2, top = cy - t / 2;
		int kind = shape.getIndex();
		if (kind == CUSTOM) {
			// W pikselach ekranu, z krawędziami dokładnie na granicach pikseli, żeby rysunek był ostry.
			float factor = window.getScaleFactor();
			int side = (SIDE + 2) * pixel.getInt();
			float x = Math.round((mc().width - side) / 2F) / factor, y = Math.round((mc().height - side) / 2F) / factor;
			Render2D.pixels(x, y, pixel.getInt() / factor, composed(), SIDE + 2, 1);
			return;
		}
		if (kind == 0 || kind == 1) {
			box(left - g - s, top, s, t);
			box(left + t + g, top, s, t);
			if (kind == 0) box(left, top - g - s, t, s);
			box(left, top + t + g, t, s);
			if (dot.get() || g == 0) box(left, top, t, t);
		} else if (kind == 2) {
			int d = Math.max(t, (s + 1) / 2);
			box(cx - d / 2, cy - d / 2, d, d);
		} else {
			int r = g + s;
			if (kind == 3) {
				float scale = window.getScaleFactor();
				float centre = t % 2 / 2F;
				if (outline.get()) Render2D.ring(cx + centre, cy + centre, r, (t + 1) * scale, 0xC0000000);
				Render2D.ring(cx + centre, cy + centre, r, t * scale, color.get());
			} else {
				box(left - r, top - r, 2 * r + t, t);
				box(left - r, top + r, 2 * r + t, t);
				box(left - r, top - r + t, t, 2 * r - t);
				box(left + r, top - r + t, t, 2 * r - t);
			}
			if (dot.get()) box(left, top, t, t);
		}
	}

	private void box(int x, int y, int w, int h) {
		if (w <= 0 || h <= 0) return;
		if (outline.get()) {
			// Obwódka wokół, nie pod spodem, żeby półprzezroczysty kolor nie ciemniał.
			Render2D.rect(x - 0.5F, y - 0.5F, w + 1, 0.5F, 0xC0000000);
			Render2D.rect(x - 0.5F, y + h, w + 1, 0.5F, 0xC0000000);
			Render2D.rect(x - 0.5F, y, 0.5F, h, 0xC0000000);
			Render2D.rect(x + w, y, 0.5F, h, 0xC0000000);
		}
		Render2D.rect(x, y, w, h, color.get());
	}
}
