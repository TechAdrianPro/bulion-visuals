package pl.bulion.modules.hud;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerModelPart;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import pl.bulion.render.Fonts;
import pl.bulion.Lang;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.Render2D;
import pl.bulion.util.Health;

import java.util.Locale;

public class TargetHudModule extends BaseHud {
	private static final int WIDTH = 144;
	private static final float FADE_IN_MS = 150, FADE_OUT_MS = 400;

	private final ModeSetting source = add(new ModeSetting("source", "Wybór celu", "Atak i celownik", "Tylko atak"));
	private final BooleanSetting playersOnly = add(new BooleanSetting("playersOnly", "Tylko gracze", false));
	private final BooleanSetting armor = add(new BooleanSetting("armor", "Pancerz i przedmiot", true));
	private final NumberSetting hold = add(new NumberSetting("hold", "Czas po utracie celu (s)", 3, 1, 10, 0.5));

	/** Dane zapamiętane, gdy cel był widoczny; za ścianą nie są odświeżane. */
	private static final class Snapshot {
		String name = "";
		float health, maxHealth = 20, absorption, distance;
		final ItemStack[] items = new ItemStack[5];
		Identifier skin;
		boolean hat, estimate;
	}

	private Snapshot data;
	private LivingEntity target;
	private World world;
	private long shownAt, seenAt, lastFrame;
	private float shownFraction;

	public TargetHudModule() {
		super("targethud", "HUD celu", "Zdrowie, dystans i pancerz atakowanego lub wskazanego celu.", 0.62F, 0.62F);
	}

	private static long now() {
		return System.nanoTime() / 1000000L;
	}

	private boolean valid(Entity e) {
		return e instanceof LivingEntity && e != mc().player && !(e instanceof ArmorStandEntity)
				&& (!playersOnly.get() || e instanceof PlayerEntity)
				&& e.world == mc().world && !e.removed && !e.isInvisibleTo(mc().player);
	}

	private void select(LivingEntity e) {
		if (e != target || alpha() <= 0) {
			target = e;
			data = null;
			shownAt = now();
		}
		refresh();
	}

	private void refresh() {
		if (target == null || !valid(target) || !mc().player.canSee(target)) return;
		Snapshot s = data;
		boolean fresh = s == null;
		if (fresh) s = new Snapshot();
		s.name = target.getName().asFormattedString();
		s.health = Math.max(0, Health.of(target));
		s.estimate = Health.isEstimate(target);
		s.maxHealth = Math.max(1, target.getMaxHealth());
		s.absorption = Health.gold(target);
		s.distance = mc().player.distanceTo(target);
		for (int i = 0; i < 4; i++) s.items[i] = target.getArmorSlot(3 - i);
		s.items[4] = target.getStackInHand();
		if (target instanceof AbstractClientPlayerEntity) {
			AbstractClientPlayerEntity p = (AbstractClientPlayerEntity) target;
			Identifier skin = p.getSkinId();
			s.skin = skin != null ? skin : DefaultSkinHelper.getTexture(p.getUuid());
			s.hat = p.isPartVisible(PlayerModelPart.HAT);
		}
		if (fresh) shownFraction = Math.min(1, s.health / s.maxHealth);
		data = s;
		world = mc().world;
		seenAt = now();
	}

	@Override
	public void onAttack(Entity e) {
		if (mc().player != null && valid(e)) select((LivingEntity) e);
	}

	@Override
	public void onTick() {
		if (world != null && world != mc().world) clear();
		Entity aimed = mc().targetedEntity;
		if (source.getIndex() == 0 && aimed != null && valid(aimed) && mc().player.canSee(aimed)) {
			select((LivingEntity) aimed);
		} else {
			refresh();
		}
	}

	private void clear() {
		data = null;
		target = null;
		world = null;
	}

	@Override
	protected void onDisable() {
		clear();
	}

	private float alpha() {
		if (data == null || world != mc().world) return 0;
		long t = now();
		float out = 1 - (t - seenAt - hold.getFloat() * 1000) / FADE_OUT_MS;
		float in = (t - shownAt) / FADE_IN_MS;
		return Math.max(0, Math.min(1, Math.min(in, out)));
	}

	@Override
	public int getWidth() {
		return WIDTH;
	}

	@Override
	public int getHeight() {
		return armor.get() ? 60 : 40;
	}

	private Snapshot example() {
		Snapshot s = new Snapshot();
		s.name = Lang.t("Przykładowy gracz");
		s.health = 14;
		s.distance = 3.2F;
		s.items[0] = new ItemStack(Items.DIAMOND_HELMET);
		s.items[1] = new ItemStack(Items.DIAMOND_CHESTPLATE);
		s.items[2] = new ItemStack(Items.DIAMOND_LEGGINGS);
		s.items[3] = new ItemStack(Items.DIAMOND_BOOTS);
		s.items[4] = new ItemStack(Items.DIAMOND_SWORD);
		s.skin = mc().player.getSkinId();
		s.hat = true;
		return s;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		Snapshot s = editing ? example() : data;
		float a = editing ? 1 : alpha();
		if (s == null || a <= 0) return;
		float fraction = Math.min(1, s.health / s.maxHealth);
		if (!editing) {
			long t = now();
			float dt = Math.min(0.25F, (t - lastFrame) / 1000F);
			lastFrame = t;
			shownFraction += (fraction - shownFraction) * (float) (1 - Math.exp(-dt * 10));
		}
		float bar = editing ? fraction : shownFraction;

		panel(x, y, WIDTH, getHeight(), a);
		if (s.skin != null) {
			blit(s.skin, x + 4, y + 4, 8, 8, 8, 8, 32, 32, 64, 64, a);
			if (s.hat) blit(s.skin, x + 4, y + 4, 40, 8, 8, 8, 32, 32, 64, 64, a);
		} else {
			Render2D.roundedRect(x + 4, y + 4, 32, 32, 3, Colors.fade(0x60FFFFFF, a));
			String plain = s.name.replaceAll("§.", "");
			String letter = plain.isEmpty() ? "?" : plain.substring(0, 1).toUpperCase(Locale.ROOT);
			text(letter, x + 20 - width(letter) / 2, y + 16, Colors.fade(textColor.get(), a));
		}
		int left = x + 40, barWidth = WIDTH - 44;
		text(Fonts.trim(s.name, barWidth), left, y + 5, Colors.fade(textColor.get(), a));
		String hp = (s.estimate ? "~" : "") + number(s.health) + " HP" + (s.absorption > 0 ? " §e+" + number(s.absorption) : "");
		text(hp, left, y + 17, Colors.fade(healthColor(fraction), a));
		String distance = number(s.distance) + " m";
		text(distance, x + WIDTH - 4 - width(distance), y + 17, Colors.fade(0xFFC8C8D0, a));
		Render2D.roundedRect(left, y + 29, barWidth, 6, 2, Colors.fade(0xC0000000, a));
		if (bar > 0.005F) {
			int end = Colors.fade(healthColor(bar), a);
			Render2D.roundedGradient(left, y + 29, barWidth * Math.min(1, bar), 6, 2, Colors.mix(end, black(a), 0.45F), end, true);
		}
		// Ikon przedmiotów nie da się płynnie przygasić, znikają w połowie zanikania.
		if (armor.get() && a >= 0.5F) {
			for (int i = 0; i < 5; i++) item(s.items[i], x + 40 + i * 19, y + 40);
		}
	}

	private static int black(float a) {
		return Colors.fade(0xFF000000, a);
	}

	private static String number(float v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}
}
