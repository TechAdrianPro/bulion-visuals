package pl.bulion.modules.other;

import pl.bulion.module.Category;
import pl.bulion.module.Module;

/** Przełącznik czcionki moda; stan odczytuje {@link pl.bulion.render.Fonts}. */
public final class FontModule extends Module {
	public FontModule() {
		super("font", "Nowa czcionka", "Gładka czcionka w menu i na ekranie. Po wyłączeniu wraca czcionka Minecrafta.", Category.OTHER);
		setEnabled(true);
	}
}
