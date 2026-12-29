package pl.bulion.modules.hud;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;

import java.util.ArrayList;
import java.util.List;

public class ArmorHudModule extends BaseHud {
	private final ModeSetting layout = add(new ModeSetting("layout", "Układ", "Pionowo", "Poziomo"));
	private final ModeSetting durability = add(new ModeSetting("durability", "Wytrzymałość", "Liczba", "Procent", "Brak"));
	private final BooleanSetting held = add(new BooleanSetting("held", "Trzymany przedmiot", true));

	public ArmorHudModule() {
		super("armorhud", "Zbroja", "Noszona zbroja i trzymany przedmiot z wytrzymałością.", 0.99F, 0.75F);
	}

	private List<ItemStack> stacks() {
		List<ItemStack> out = new ArrayList<ItemStack>(5);
		if (preview()) {
			out.add(new ItemStack(Items.DIAMOND_HELMET));
			out.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
			out.add(new ItemStack(Items.DIAMOND_LEGGINGS));
			out.add(new ItemStack(Items.DIAMOND_BOOTS));
			if (held.get()) out.add(new ItemStack(Items.DIAMOND_SWORD));
		} else if (mc().player != null) {
			for (int i = 3; i >= 0; i--) add(out, mc().player.getArmorSlot(i));
			if (held.get()) add(out, mc().player.getStackInHand());
		}
		return out;
	}

	private static void add(List<ItemStack> list, ItemStack stack) {
		if (stack != null && stack.getItem() != null) list.add(stack);
	}

	private String label(ItemStack s) {
		if (durability.getIndex() == 2 || !s.isDamageable() || s.getMaxDamage() <= 0) return "";
		int left = s.getMaxDamage() - s.getDamage();
		return durability.getIndex() == 0 ? String.valueOf(left) : Math.round(left * 100F / s.getMaxDamage()) + "%";
	}

	private boolean horizontal() {
		return layout.getIndex() == 1;
	}

	private int cell(ItemStack s) {
		return Math.max(18, width(label(s)) + 2);
	}

	@Override
	public int getWidth() {
		List<ItemStack> list = stacks();
		if (list.isEmpty()) return 0;
		int w = 0;
		for (ItemStack s : list) {
			if (horizontal()) w += cell(s);
			else w = Math.max(w, label(s).isEmpty() ? 16 : 20 + width(label(s)));
		}
		return w + 6;
	}

	@Override
	public int getHeight() {
		int n = stacks().size();
		if (n == 0) return 0;
		if (horizontal()) return durability.getIndex() == 2 ? 22 : 32;
		return n * 18 + 4;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		List<ItemStack> list = stacks();
		if (list.isEmpty()) return;
		panel(x, y, getWidth(), getHeight(), 1);
		int cx = x + 3, cy = y + 3;
		for (ItemStack s : list) {
			String label = label(s);
			int color = s.isDamageable() && s.getMaxDamage() > 0
					? healthColor(1 - (float) s.getDamage() / s.getMaxDamage()) : textColor.get();
			if (horizontal()) {
				int w = cell(s);
				item(s, cx + (w - 16) / 2, cy);
				text(label, cx + (w - width(label)) / 2, cy + 19, color);
				cx += w;
			} else {
				item(s, cx, cy);
				text(label, cx + 20, cy + 4, color);
				cy += 18;
			}
		}
	}
}
