package pl.bulion.modules.hud;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import pl.bulion.render.Fonts;
import pl.bulion.gui.HudEditorScreen;
import pl.bulion.module.HudModule;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.GlState;
import pl.bulion.render.Render2D;

/** Wspólny wygląd i bezpieczne rysowanie elementów HUD. */
abstract class BaseHud extends HudModule {
	private final BooleanSetting background = add(new BooleanSetting("background", "Tło", true));
	private final ColorSetting backgroundColor = add(new ColorSetting("backgroundColor", "Kolor tła", 0xA0101014));
	protected final ColorSetting textColor = add(new ColorSetting("textColor", "Kolor tekstu", 0xFFFFFFFF));
	protected final ColorSetting accent = add(new ColorSetting("accent", "Kolor akcentu", 0xFFE8A23D));

	BaseHud(String id, String name, String description, float x, float y) {
		super(id, name, description, x, y);
	}

	/**
	 * getWidth()/getHeight() nie dostają flagi "editing", więc podgląd rozpoznajemy po ekranie edytora;
	 * dzięki temu rozmiar i rysunek zawsze się zgadzają.
	 */
	protected final boolean preview() {
		return mc().currentScreen instanceof HudEditorScreen;
	}

	@Override
	public final void draw(int x, int y, float partialTicks, boolean editing) {
		if (mc().player == null || mc().world == null) return;
		GlState state = GlState.capture();
		try {
			GlStateManager.enableBlend();
			GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
			GlStateManager.enableAlphaTest();
			GlStateManager.enableTexture();
			GlStateManager.disableLighting();
			render(x, y, editing);
		} finally {
			state.restore();
		}
	}

	protected abstract void render(int x, int y, boolean editing);

	/** Półprzezroczyste zaokrąglone tło. */
	protected final void panel(float x, float y, float w, float h, float alpha) {
		if (!background.get()) return;
		Render2D.roundedRect(x, y, w, h, 3, Colors.fade(backgroundColor.get(), alpha));
	}

	protected final int width(String s) {
		return Fonts.width(s);
	}

	protected final void text(String s, int x, int y, int color) {
		Fonts.draw(s, x, y, color, true);
	}

	/** Fragment tekstury; kolor i tekstura są ustawiane tu, stan przywraca draw(). */
	protected final void blit(Identifier texture, int x, int y, float u, float v, int uw, int vh,
			int w, int h, float texW, float texH, float alpha) {
		GlStateManager.enableTexture();
		GlStateManager.enableBlend();
		GlStateManager.color(1, 1, 1, alpha);
		mc().getTextureManager().bindTexture(texture);
		DrawableHelper.drawTexture(x, y, u, v, uw, vh, w, h, texW, texH);
		GlStateManager.color(1, 1, 1, 1);
	}

	/** Ikona przedmiotu jak na pasku szybkiego dostępu (z paskiem wytrzymałości i liczbą). */
	protected final void item(ItemStack stack, int x, int y) {
		if (stack == null || stack.getItem() == null) return;
		GlState state = GlState.capture();
		boolean rescale = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
		try {
			GlStateManager.color(1, 1, 1, 1);
			GlStateManager.enableRescaleNormal();
			GlStateManager.enableDepthTest();
			DiffuseLighting.enableNormally();
			mc().getItemRenderer().renderInGuiWithOverrides(stack, x, y);
			mc().getItemRenderer().renderGuiItemOverlay(mc().textRenderer, stack, x, y);
		} finally {
			DiffuseLighting.disable();
			if (rescale) GlStateManager.enableRescaleNormal();
			else GlStateManager.disableRescaleNormal();
			state.restore();
		}
	}

	/** Zielony (1) przez żółty do czerwonego (0). */
	protected static int healthColor(float f) {
		f = Math.max(0, Math.min(1, f));
		int r = f < 0.5F ? 235 : Math.round(235 - (f - 0.5F) * 2 * 155);
		int g = f > 0.5F ? 215 : Math.round(70 + f * 2 * 145);
		return 0xFF000000 | r << 16 | g << 8 | 70;
	}
}
