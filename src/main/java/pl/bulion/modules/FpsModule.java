package pl.bulion.modules;

import net.minecraft.client.MinecraftClient;
import pl.bulion.render.Fonts;
import pl.bulion.module.HudModule;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Render2D;

public class FpsModule extends HudModule {
	private final ModeSetting format = add(new ModeSetting("format", "Format", "120 FPS", "FPS: 120"));
	private final ColorSetting textColor = add(new ColorSetting("textColor", "Kolor tekstu", 0xFFFFE0A3));
	private final BooleanSetting background = add(new BooleanSetting("background", "Tło", true));
	private final ColorSetting backgroundColor = add(new ColorSetting("backgroundColor", "Kolor tła", 0x90101014));
	private final NumberSetting radius = add(new NumberSetting("radius", "Zaokrąglenie", 3, 0, 8, 1));

	public FpsModule() {
		super("fps", "Licznik FPS", "Pokazuje liczbę klatek na sekundę.", 0.01F, 0.01F);
	}

	private String text() {
		int fps = MinecraftClient.getCurrentFps();
		return format.getIndex() == 0 ? fps + " FPS" : "FPS: " + fps;
	}

	@Override
	public int getWidth() {
		return Fonts.width(text()) + 8;
	}

	@Override
	public int getHeight() {
		return 9 + 6;
	}

	@Override
	public void draw(int x, int y, float partialTicks, boolean editing) {
		if (background.get()) {
			Render2D.roundedRect(x, y, getWidth(), getHeight(), radius.getFloat(), backgroundColor.get());
		}
		Fonts.draw(text(), x + 4, y + 3.5F, textColor.get(), true);
	}
}
