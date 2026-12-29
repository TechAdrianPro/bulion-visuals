package pl.bulion.modules.hud;

import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;

/** Osobny licznik kliknięć; dane zbiera KeystrokesModule (sam odczyt myszy). */
public class CpsModule extends BaseHud {
	private final ModeSetting show = add(new ModeSetting("show", "Pokazuj", "Oba przyciski", "Tylko lewy", "Tylko prawy"));
	private final BooleanSetting label = add(new BooleanSetting("label", "Napis „CPS”", true));

	public CpsModule() {
		super("cps", "Licznik CPS", "Kliknięcia myszy na sekundę.", 0.14F, 0.01F);
	}

	private String line() {
		int left = preview() ? 8 : KeystrokesModule.clicksPerSecond(0), right = preview() ? 3 : KeystrokesModule.clicksPerSecond(1);
		String value = show.getIndex() == 0 ? left + " | " + right : String.valueOf(show.getIndex() == 1 ? left : right);
		return label.get() ? value + " CPS" : value;
	}

	@Override
	public int getWidth() {
		return width(line()) + 8;
	}

	@Override
	public int getHeight() {
		return 15;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		panel(x, y, getWidth(), getHeight(), 1);
		text(line(), x + 4, y + 4, textColor.get());
	}
}
