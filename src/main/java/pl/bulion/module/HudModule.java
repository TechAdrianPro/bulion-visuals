package pl.bulion.module;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.util.Window;
import pl.bulion.gui.HudEditorScreen;

/**
 * Element HUD z przesuwaną pozycją. Pozycja to ułamek 0..1 wolnego miejsca na ekranie,
 * więc element nie ucieka poza ekran po zmianie rozdzielczości lub skali GUI.
 */
public abstract class HudModule extends Module {
	public static final float MIN_SCALE = 0.5F, MAX_SCALE = 3;

	private float posX, posY, scale = 1;

	protected HudModule(String id, String name, String description, float defaultX, float defaultY) {
		super(id, name, description, Category.HUD);
		setPosition(defaultX, defaultY);
	}

	/** Rozmiar przed skalowaniem. */
	public abstract int getWidth();

	public abstract int getHeight();

	/** Rysuje element w podanym lewym górnym rogu. {@code editing} = tryb przesuwania (pokaż przykładowe dane). */
	public abstract void draw(int x, int y, float partialTicks, boolean editing);

	@Override
	public final void onRenderHud(float partialTicks) {
		if (mc().currentScreen instanceof HudEditorScreen) return;
		Window window = new Window(mc());
		drawOnScreen((int) window.getScaledWidth(), (int) window.getScaledHeight(), partialTicks, false);
	}

	/** Rysuje element w jego miejscu i skali. */
	public final void drawOnScreen(int screenWidth, int screenHeight, float partialTicks, boolean editing) {
		GlStateManager.pushMatrix();
		try {
			GlStateManager.translate(getX(screenWidth), getY(screenHeight), 0);
			GlStateManager.scale(scale, scale, 1);
			draw(0, 0, partialTicks, editing);
		} finally {
			GlStateManager.popMatrix();
		}
	}

	public final int getScaledWidth() {
		return Math.round(getWidth() * scale);
	}

	public final int getScaledHeight() {
		return Math.round(getHeight() * scale);
	}

	public final float getScale() {
		return scale;
	}

	public final void setScale(float value) {
		if (!Float.isNaN(value)) scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
	}

	public final int getX(int screenWidth) {
		return Math.round(posX * Math.max(0, screenWidth - getScaledWidth()));
	}

	public final int getY(int screenHeight) {
		return Math.round(posY * Math.max(0, screenHeight - getScaledHeight()));
	}

	public final float getPosX() {
		return posX;
	}

	public final float getPosY() {
		return posY;
	}

	public final void setPosition(float x, float y) {
		posX = x >= 0 ? Math.min(1, x) : 0;
		posY = y >= 0 ? Math.min(1, y) : 0;
	}
}
