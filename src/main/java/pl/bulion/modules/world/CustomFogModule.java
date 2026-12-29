package pl.bulion.modules.world;

import net.minecraft.block.material.Material;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.NumberSetting;

public class CustomFogModule extends Module {
	private final BooleanSetting useColor = add(new BooleanSetting("useColor", "Własny kolor", true));
	/** Alfa określa siłę zabarwienia. */
	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFF8FA8D8));
	private final NumberSetting start = add(new NumberSetting("start", "Początek (% zasięgu)", 40, 0, 90, 5));
	private final NumberSetting end = add(new NumberSetting("end", "Koniec (% zasięgu)", 100, 25, 100, 5));

	public CustomFogModule() {
		super("customfog", "Mgła", "Kolor i odległość zwykłej mgły.", Category.WORLD);
	}

	/**
	 * Włączony moduł albo null, także gdy działa mgła z ograniczeniem widoczności
	 * (ślepota, woda, lawa): tej nie ruszamy.
	 */
	public static CustomFogModule active(float partialTicks) {
		Module m = Bulion.modules().get("customfog");
		if (m == null || !m.isEnabled()) return null;
		MinecraftClient mc = MinecraftClient.getInstance();
		Entity view = mc.getCameraEntity();
		if (mc.world == null || view == null) return null;
		if (view instanceof LivingEntity && ((LivingEntity) view).hasStatusEffect(StatusEffect.BLINDNESS)) return null;
		Material in = Camera.getSubmergedBlock(mc.world, view, partialTicks).getMaterial();
		if (in == Material.WATER || in == Material.LAVA) return null;
		return (CustomFogModule) m;
	}

	public boolean useColor() {
		return useColor.get();
	}

	/** Miesza kanał mgły gry z kanałem koloru (0 = R, 1 = G, 2 = B). */
	public float tint(float vanilla, int channel) {
		float own = color.getChannel(channel) / 255F;
		return vanilla + (own - vanilla) * (color.getChannel(3) / 255F);
	}

	public float startFraction() {
		return Math.min(start.getFloat(), end.getFloat() - 5) / 100F;
	}

	public float endFraction() {
		return end.getFloat() / 100F;
	}
}
