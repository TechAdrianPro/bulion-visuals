package pl.bulion.modules.hud;

import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class PotionHudModule extends BaseHud {
	private static final Identifier ICONS = new Identifier("textures/gui/container/inventory.png");
	private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

	private final BooleanSetting icons = add(new BooleanSetting("icons", "Ikony", true));
	private final BooleanSetting blink = add(new BooleanSetting("blink", "Ostrzegaj przed końcem", true));
	private final ModeSetting order = add(new ModeSetting("order", "Kolejność", "Najkrótsze na górze", "Najdłuższe na górze"));

	public PotionHudModule() {
		super("potionhud", "Mikstury", "Aktywne efekty z poziomem i czasem.", 0.01F, 0.3F);
	}

	private static StatusEffect effect(StatusEffectInstance i) {
		int id = i.getEffectId();
		return id >= 0 && id < StatusEffect.STATUS_EFFECTS.length ? StatusEffect.STATUS_EFFECTS[id] : null;
	}

	private List<StatusEffectInstance> effects() {
		List<StatusEffectInstance> out = new ArrayList<StatusEffectInstance>();
		if (preview()) {
			out.add(new StatusEffectInstance(StatusEffect.SPEED.id, 1800, 1));
			out.add(new StatusEffectInstance(StatusEffect.STRENGTH.id, 3600, 0));
		} else if (mc().player != null) {
			for (StatusEffectInstance i : mc().player.getStatusEffectInstances()) {
				if (effect(i) != null) out.add(i);
			}
		}
		final int direction = order.getIndex() == 0 ? 1 : -1;
		Collections.sort(out, new Comparator<StatusEffectInstance>() {
			public int compare(StatusEffectInstance a, StatusEffectInstance b) {
				return direction * Integer.compare(a.getDuration(), b.getDuration());
			}
		});
		return out;
	}

	private static String title(StatusEffectInstance i) {
		int a = i.getAmplifier();
		String level = a >= 0 && a < ROMAN.length ? ROMAN[a] : " " + (a + 1);
		return I18n.translate(effect(i).getTranslationKey()) + level;
	}

	private int textOffset() {
		return icons.get() ? 26 : 5;
	}

	@Override
	public int getWidth() {
		List<StatusEffectInstance> list = effects();
		if (list.isEmpty()) return 0;
		int w = 30;
		for (StatusEffectInstance i : list) w = Math.max(w, width(title(i)));
		return textOffset() + w + 5;
	}

	@Override
	public int getHeight() {
		int n = effects().size();
		return n == 0 ? 0 : n * 22 + 4;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		List<StatusEffectInstance> list = effects();
		if (list.isEmpty()) return;
		panel(x, y, getWidth(), getHeight(), 1);
		int row = y + 3;
		for (StatusEffectInstance i : list) {
			StatusEffect e = effect(i);
			if (icons.get() && e.hasIcon()) {
				int index = e.getIconLevel();
				blit(ICONS, x + 4, row + 1, index % 8 * 18, 198 + index / 8 * 18, 18, 18, 18, 18, 256, 256, 1);
			}
			text(title(i), x + textOffset(), row + 1, textColor.get());
			boolean ending = blink.get() && !i.isPermanent() && i.getDuration() < 200
					&& System.currentTimeMillis() / 400 % 2 == 0;
			text(StatusEffect.getFormattedDuration(i), x + textOffset(), row + 11, ending ? 0xFFFF5555 : 0xFFC8C8D0);
			row += 22;
		}
	}
}
