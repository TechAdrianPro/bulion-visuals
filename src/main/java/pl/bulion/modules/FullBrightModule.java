package pl.bulion.modules;

import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.NumberSetting;

public class FullBrightModule extends Module {
	private final NumberSetting strength = add(new NumberSetting("strength", "Jasność", 15, 1, 15, 1));

	public FullBrightModule() {
		super("fullbright", "Pełna jasność", "Rozjaśnia ciemne miejsca. Nie zmienia options.txt.", Category.WORLD);
	}

	/** Wywoływane z mixinu przy przeliczaniu lightmapy. */
	public static float gamma(float vanilla) {
		Module m = Bulion.modules().get("fullbright");
		return m != null && m.isEnabled() ? ((FullBrightModule) m).strength.getFloat() : vanilla;
	}
}
