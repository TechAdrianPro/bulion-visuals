package pl.bulion.gui;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import pl.bulion.render.Fonts;
import pl.bulion.Bulion;
import pl.bulion.Lang;
import pl.bulion.module.setting.PixelSetting;
import pl.bulion.modules.hud.CrosshairModule;
import pl.bulion.modules.other.ThemeModule;
import pl.bulion.render.Colors;
import pl.bulion.render.Render2D;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** Rysowanie własnego celownika piksel po pikselu. Skala niezależna od skali GUI, jak w menu. */
public class CrosshairEditorScreen extends Screen {
	private static final int TEXT = 0xFFF5EFE7, DIM = 0xFF9A9188;
	private static final int BACK = 0xF5161311, CARD = 0xFF231E1A, HOVER = 0xFF3A332D;
	private static final int CELL = 16, SIDE = CrosshairModule.SIDE, GRID = CELL * SIDE;
	private static final int W = 476, H = 316, UNDO_LIMIT = 50;
	private static final int[] PALETTE = {0xFFFFFFFF, 0xFF000000, 0xFFFF4B4B, 0xFFFF9A3D, 0xFFFFE04A, 0xFF55FF88, 0xFF4AE3FF,
			0xFF4D7CFF, 0xFFB066FF, 0xFFFF6BC1};
	private static final String[] PRESETS = {"Krzyż", "Krzyż+", "Kropka", "Okrąg", "Iks", "Narożniki", "Strzałka"};
	private static final String[] MIRRORS = {"Brak", "Lewo-prawo", "4 strony"};

	/** Wybór pamiętany między otwarciami edytora. */
	private static int color = PALETTE[5], mirror = 2;

	private abstract static class Button {
		final float x, y, w, h;

		Button(float x, float y, float w, float h) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}

		boolean has(float px, float py) {
			return px >= x && py >= y && px < x + w && py < y + h;
		}

		abstract void click();
	}

	private final CrosshairModule module;
	private final PixelSetting drawing;
	private final List<Button> buttons = new ArrayList<Button>();
	private final Deque<int[]> undo = new ArrayDeque<int[]>();
	/** Przycisk myszy malujący teraz po siatce (0 rysuje, 1 ściera), -1 = żaden. */
	private int painting = -1, lastX, lastY;
	/** Który suwak koloru jest ciągnięty: 0 odcień, 1 nasycenie, 2 jasność, 3 krycie, -1 = żaden. */
	private int slider = -1;
	private final float[] hsv = new float[3];
	private float scale = 1, left, top, mx, my;
	private int c1, c2;

	public CrosshairEditorScreen(CrosshairModule module) {
		this.module = module;
		this.drawing = module.getDrawing();
		readHsv();
	}

	@Override
	public void init() {
		scale = Math.max(1, Math.round(client.height / 540F));
		while (scale > 1 && (client.width / scale < W || client.height / scale < H)) scale--;
		left = Math.round((client.width / scale - W) / 2);
		top = Math.round((client.height / scale - H) / 2);
	}

	// --- Rysowanie

	@Override
	public void render(int ignoredX, int ignoredY, float partialTicks) {
		mx = Mouse.getX() / scale;
		my = (client.height - 1 - Mouse.getY()) / scale;
		c1 = ThemeModule.first();
		c2 = ThemeModule.second();
		buttons.clear();
		GlStateManager.pushMatrix();
		try {
			float k = scale / new Window(client).getScaleFactor();
			GlStateManager.scale(k, k, 1);
			Render2D.gradient(0, 0, client.width / scale, client.height / scale, 0x70000000, 0xC0000000, false);
			Render2D.roundedRect(left, top, W, H, 10, BACK);
			text(Lang.t("Edytor celownika"), left + 14, top + 12, 0xFFFFFFFF);
			Render2D.gradient(left + 14, top + 25, W - 28, 1, c1, c2, true);
			renderGrid();
			renderTools();
			text(Lang.t("LPM rysuje, PPM ściera, środkowy pobiera kolor, Ctrl+Z cofa, Esc zapisuje i wraca"), left + 14, top + H - 15, DIM);
		} finally {
			GlStateManager.popMatrix();
		}
	}

	private float gridX() {
		return left + 14;
	}

	private float gridY() {
		return top + 36;
	}

	private void renderGrid() {
		float x = gridX(), y = gridY();
		// Szachownica pokazuje przezroczystość; środkowe pole i osie są jaśniejsze.
		int[] board = new int[SIDE * SIDE];
		int m = SIDE / 2;
		for (int i = 0; i < board.length; i++) {
			int cx = i % SIDE, cy = i / SIDE;
			board[i] = (cx + cy) % 2 == 0 ? 0xFF2A2521 : 0xFF332D28;
			if (cx == m || cy == m) board[i] = Colors.mix(board[i], 0xFFFFFFFF, cx == m && cy == m ? 0.22F : 0.08F);
		}
		Render2D.pixels(x, y, CELL, board, SIDE, 1);
		Render2D.pixels(x, y, CELL, drawing.get(), SIDE, 1);
		int cx = cell(mx - x), cy = cell(my - y);
		if (painting < 0 && inGrid(cx, cy)) {
			int[] ghost = new int[SIDE * SIDE];
			for (int[] p : mirrored(cx, cy)) ghost[p[1] * SIDE + p[0]] = Colors.fade(color, 0.55F);
			Render2D.pixels(x, y, CELL, ghost, SIDE, 1);
		}
	}

	private void renderTools() {
		final float x = left + 14 + GRID + 16, w = W - GRID - 44;
		float y = top + 36;

		// Podgląd w prawdziwym rozmiarze na jasnym i ciemnym tle.
		float half = (w - 6) / 2;
		Render2D.roundedRect(x, y, half, 44, 5, 0xFF9CC4E8);
		Render2D.roundedRect(x + half + 6, y, half, 44, 5, 0xFF26301F);
		// Duży celownik zmniejszamy, żeby mieścił się w okienku.
		float cell = Math.min(module.getPixelSize() / scale, 44F / (SIDE + 2));
		module.drawCustom(x + half / 2, y + 22, cell, 1);
		module.drawCustom(x + half * 1.5F + 6, y + 22, cell, 1);
		y += 50;

		text(Lang.t("Rozmiar piksela"), x, y + 4, TEXT);
		button("+", x + w - 18, y, 18, false, new Runnable() {
			public void run() {
				module.changePixelSize(1);
			}
		});
		String size = String.valueOf(module.getPixelSize());
		text(size, x + w - 28 - Fonts.width(size) / 2F, y + 4, c1);
		button("-", x + w - 56, y, 18, false, new Runnable() {
			public void run() {
				module.changePixelSize(-1);
			}
		});
		y += 22;

		text(Lang.t("Lustro"), x, y, TEXT);
		y += 11;
		float bx = x;
		for (int i = 0; i < MIRRORS.length; i++) {
			final int index = i;
			bx += button(MIRRORS[i], bx, y, 0, mirror == i, new Runnable() {
				public void run() {
					mirror = index;
				}
			}) + 3;
		}
		y += 22;

		text(Lang.t("Kolor"), x, y, TEXT);
		y += 11;
		float swatch = (w - (PALETTE.length - 1) * 3) / PALETTE.length;
		for (int i = 0; i < PALETTE.length; i++) {
			final int value = PALETTE[i];
			float sx = x + i * (swatch + 3);
			if (value == color) Render2D.roundedRect(sx - 1.5F, y - 1.5F, swatch + 3, swatch + 3, 4, 0xFFFFFFFF);
			Render2D.roundedRect(sx, y, swatch, swatch, 3, value);
			buttons.add(new Button(sx, y, swatch, swatch) {
				void click() {
					color = value;
					readHsv();
				}
			});
		}
		y += swatch + 6;
		sliderY = y;
		int pure = Color.HSBtoRGB(hsv[0], 1, 1);
		for (int i = 0; i < 6; i++) {
			Render2D.gradient(x + w * i / 6, y, w / 6, 7, Color.HSBtoRGB(i / 6F, 1, 1), Color.HSBtoRGB((i + 1) / 6F, 1, 1), true);
		}
		Render2D.gradient(x, y + 12, w, 7, 0xFFFFFFFF, pure, true);
		Render2D.gradient(x, y + 24, w, 7, 0xFF000000, Color.HSBtoRGB(hsv[0], hsv[1], 1), true);
		Render2D.rect(x, y + 36, w, 7, HOVER);
		Render2D.gradient(x, y + 36, w, 7, color & 0xFFFFFF, color | 0xFF000000, true);
		float[] at = {hsv[0], hsv[1], hsv[2], (color >>> 24) / 255F};
		for (int i = 0; i < 4; i++) {
			Render2D.circle(x + at[i] * w, y + i * 12 + 3.5F, 5, 0xFF000000);
			Render2D.circle(x + at[i] * w, y + i * 12 + 3.5F, 4, 0xFFFFFFFF);
		}
		y += 50;

		text(Lang.t("Gotowe wzory"), x, y, TEXT);
		y += 11;
		bx = x;
		for (int i = 0; i < PRESETS.length; i++) {
			final int index = i;
			float bw = Fonts.width(Lang.t(PRESETS[i])) + 8;
			if (bx > x && bx + bw > x + w) {
				bx = x;
				y += 19;
			}
			bx += button(PRESETS[i], bx, y, 0, false, new Runnable() {
				public void run() {
					replace(CrosshairModule.preset(index, color >>> 24 == 0 ? 0xFFFFFFFF : color));
				}
			}) + 3;
		}

		// Przyciski pod siatką.
		float by = gridY() + GRID + 5;
		bx = gridX();
		bx += button("Cofnij", bx, by, 0, false, new Runnable() {
			public void run() {
				undo();
			}
		}) + 4;
		bx += button("Wyczyść", bx, by, 0, false, new Runnable() {
			public void run() {
				replace(new int[SIDE * SIDE]);
			}
		}) + 4;
		button("Gotowe", bx, by, 0, true, new Runnable() {
			public void run() {
				client.setScreen(new MenuScreen());
			}
		});
	}

	private float sliderY;

	/** Rysuje przycisk i zwraca jego szerokość; {@code w == 0} dopasowuje ją do napisu. */
	private float button(String label, float x, float y, float w, boolean active, final Runnable action) {
		label = Lang.t(label);
		int tw = Fonts.width(label);
		if (w == 0) w = tw + 8;
		Button b = new Button(x, y, w, 16) {
			void click() {
				action.run();
			}
		};
		int base = b.has(mx, my) ? HOVER : CARD;
		Render2D.roundedGradient(x, y, w, 16, 4, active ? c1 : base, active ? c2 : base, true);
		text(label, x + (w - tw) / 2, y + 4, active ? 0xFFFFFFFF : TEXT);
		buttons.add(b);
		return w;
	}

	private void text(String s, float x, float y, int argb) {
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		Fonts.draw(s, x, y, argb, false);
	}

	// --- Rysunek

	private static int cell(float offset) {
		return (int) Math.floor(offset / CELL);
	}

	private static boolean inGrid(int x, int y) {
		return x >= 0 && y >= 0 && x < SIDE && y < SIDE;
	}

	/** Pole i jego odbicia według wybranego lustra. */
	private static int[][] mirrored(int x, int y) {
		int rx = SIDE - 1 - x, ry = SIDE - 1 - y;
		if (mirror == 0) return new int[][]{{x, y}};
		if (mirror == 1) return new int[][]{{x, y}, {rx, y}};
		// Odbicia i zamiana osi: rysunek jest taki sam z każdej strony.
		return new int[][]{{x, y}, {rx, y}, {x, ry}, {rx, ry}, {y, x}, {ry, x}, {y, rx}, {ry, rx}};
	}

	private void remember() {
		undo.push(drawing.get());
		if (undo.size() > UNDO_LIMIT) undo.removeLast();
	}

	private void undo() {
		if (!undo.isEmpty()) drawing.set(undo.pop());
	}

	private void replace(int[] pixels) {
		if (Arrays.equals(pixels, drawing.get())) return;
		remember();
		drawing.set(pixels);
		module.useDrawing();
	}

	/** Maluje odcinek między polami, żeby szybki ruch myszy nie zostawiał dziur. */
	private void paint(int toX, int toY) {
		int steps = Math.max(1, Math.max(Math.abs(toX - lastX), Math.abs(toY - lastY)));
		for (int i = 0; i <= steps; i++) {
			int x = Math.round(lastX + (toX - lastX) * i / (float) steps), y = Math.round(lastY + (toY - lastY) * i / (float) steps);
			if (!inGrid(x, y)) continue;
			for (int[] p : mirrored(x, y)) drawing.set(p[0], p[1], painting == 0 ? color : 0);
		}
		lastX = toX;
		lastY = toY;
	}

	private void readHsv() {
		Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, hsv);
	}

	private void dragSlider(float x) {
		float f = Math.max(0, Math.min(1, (x - (left + 14 + GRID + 16)) / (W - GRID - 44)));
		if (slider == 3) {
			// Zupełnie przezroczysty kolor nic by nie rysował.
			color = color & 0xFFFFFF | Math.max(13, Math.round(f * 255)) << 24;
			return;
		}
		hsv[slider] = slider == 0 ? Math.min(0.999F, f) : f;
		color = color & 0xFF000000 | Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]) & 0xFFFFFF;
	}

	// --- Wejście

	private float eventX() {
		return Mouse.getEventX() / scale;
	}

	private float eventY() {
		return (client.height - 1 - Mouse.getEventY()) / scale;
	}

	@Override
	protected void mouseClicked(int ignoredX, int ignoredY, int button) {
		float x = eventX(), y = eventY();
		int cx = cell(x - gridX()), cy = cell(y - gridY());
		if (inGrid(cx, cy)) {
			if (button == 2) {
				int picked = drawing.get(cx, cy);
				if (picked >>> 24 != 0) {
					color = picked;
					readHsv();
				}
			} else if (button < 2 && painting < 0) {
				remember();
				painting = button;
				lastX = cx;
				lastY = cy;
				paint(cx, cy);
				module.useDrawing();
			}
			return;
		}
		if (button != 0) return;
		float sx = left + 14 + GRID + 16;
		if (x >= sx - 4 && x <= sx + W - GRID - 40 && y >= sliderY - 2 && y < sliderY + 46) {
			slider = Math.max(0, Math.min(3, (int) ((y - sliderY + 2) / 12)));
			dragSlider(x);
			return;
		}
		for (Button b : buttons) {
			if (b.has(x, y)) {
				b.click();
				return;
			}
		}
	}

	@Override
	protected void mouseDragged(int ignoredX, int ignoredY, int button, long time) {
		if (painting >= 0) paint(cell(eventX() - gridX()), cell(eventY() - gridY()));
		else if (slider >= 0) dragSlider(eventX());
	}

	@Override
	protected void mouseReleased(int ignoredX, int ignoredY, int button) {
		painting = -1;
		slider = -1;
	}

	@Override
	protected void keyPressed(char character, int key) {
		if (key == Keyboard.KEY_ESCAPE) client.setScreen(new MenuScreen());
		else if (key == Keyboard.KEY_RSHIFT) client.setScreen(null);
		else if (key == Keyboard.KEY_Z && painting < 0
				&& (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) undo();
	}

	@Override
	public void removed() {
		Bulion.saveConfig();
	}

	@Override
	public boolean shouldPauseGame() {
		return false;
	}
}
