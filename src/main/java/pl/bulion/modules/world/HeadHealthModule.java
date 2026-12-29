package pl.bulion.modules.world;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import pl.bulion.render.Fonts;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.Colors;
import pl.bulion.render.GlState;
import pl.bulion.render.Render3D;
import pl.bulion.util.Health;

import java.util.Locale;

/** Zdrowie nad nickiem. Test głębi zostaje włączony, więc nie widać go przez ściany. */
public class HeadHealthModule extends Module {
	private static final Identifier ICONS = new Identifier("textures/gui/icons.png");
	/** Pozycje serc w icons.png (x; y = 0): puste, całe, połówka, złote całe, złota połówka. */
	private static final int EMPTY = 16, FULL = 52, HALF = 61, GOLD = 160, GOLD_HALF = 169;
	/** Skala napisów nad głową używana przez grę. */
	private static final float NAME_SCALE = 0.02666667F;
	private static final int MAX_SHOWN = 100;

	private final ModeSetting style = add(new ModeSetting("style", "Wygląd", "Serca", "Liczba", "Serca i liczba"));
	private final NumberSetting size = add(new NumberSetting("size", "Rozmiar", 1, 0.5, 2, 0.1));
	private final NumberSetting height = add(new NumberSetting("height", "Wysokość nad nickiem", 0, -0.5, 1, 0.05));
	private final NumberSetting range = add(new NumberSetting("range", "Zasięg (bloki)", 32, 8, 64, 4));
	private final BooleanSetting playersOnly = add(new BooleanSetting("playersOnly", "Tylko gracze", true));
	private final BooleanSetting estimate = add(new BooleanSetting("estimate", "Szacuj, gdy serwer ukrywa zdrowie (~)", true));
	private final BooleanSetting bounce = add(new BooleanSetting("bounce", "Podskok po trafieniu", true));

	public HeadHealthModule() {
		super("headhealth", "Serca nad głową", "Pokazuje nad nickiem, ile serc ma gracz.", Category.COMBAT);
	}

	@Override
	public void onRenderWorld(float pt) {
		Entity view = mc().getCameraEntity();
		if (mc().world == null || view == null) return;
		double limit = Math.min(range.get(), WorldDraw.sightLimit(pt));
		boolean belowName = mc().world.getScoreboard().getObjectiveForSlot(2) != null;
		int shown = 0;
		for (Entity e : mc().world.loadedEntities) {
			if (!(e instanceof LivingEntity) || e instanceof ArmorStandEntity || e == mc().player || e == view || e.removed) continue;
			if (playersOnly.get() && !(e instanceof PlayerEntity)) continue;
			LivingEntity living = (LivingEntity) e;
			float health = Health.of(living);
			if (health <= 0 || living.deathTime > 0 || e.isInvisibleTo(mc().player)) continue;
			if (!estimate.get() && Health.isEstimate(living)) continue;
			double distance = Math.sqrt(view.squaredDistanceTo(e));
			if (distance > limit) continue;
			// Blednie na ostatnich 4 blokach zasięgu zamiast nagle znikać.
			float alpha = (float) Math.min(1, (limit - distance) / 4 + 0.1);
			// Wynik pod nickiem (np. na serwerach) podnosi nick o jedną linię.
			boolean raised = belowName && e instanceof PlayerEntity && distance < 10;
			draw(living, health, pt, alpha, raised);
			if (++shown >= MAX_SHOWN) break;
		}
	}

	private void draw(LivingEntity e, float health, float pt, float alpha, boolean raised) {
		float max = Math.max(1, e.getMaxHealth()), gold = Health.gold(e);
		int normal = (int) Math.ceil(Math.max(max, health) / 2), extra = (int) Math.ceil(gold / 2);
		// Ponad dwa rzędy serc zasłaniałyby widok, wtedy zostaje sama liczba.
		boolean hearts = style.getIndex() != 1 && normal + extra <= 20;
		boolean number = style.getIndex() != 0 || !hearts, guess = Health.isEstimate(e);
		// Nick sięga 0,5 bloku nad głowę; napisy serwera (hologramy) mogą być wyżej.
		double lift = Math.max((raised ? 0.28 : 0) - (e.isSneaking() ? 0.25 : 0), Health.nameTop(e) - 0.5);

		double[] at = Render3D.position(e, pt);
		EntityRenderDispatcher cam = WorldDraw.camera();
		float hit = bounce.get() ? Math.max(0, e.hurtTime - pt) / 10F : 0;
		float scale = NAME_SCALE * size.getFloat() * (1 + 0.25F * hit * hit);
		GlState state = WorldDraw.begin();
		GlStateManager.pushMatrix();
		try {
			GlStateManager.translate(at[0] - cam.cameraX,
					at[1] - cam.cameraY + e.height + 0.56 + lift + height.get(), at[2] - cam.cameraZ);
			GlStateManager.rotate(-cam.yaw, 0, 1, 0);
			GlStateManager.rotate(cam.pitch * (mc().options.perspective == 2 ? -1 : 1), 1, 0, 0);
			GlStateManager.scale(-scale, -scale, scale);
			GlStateManager.enableTexture();
			GlStateManager.enableAlphaTest();
			// Bez tego serca byłyby ciemne tam, gdzie gra zostawiła włączoną mapę światła.
			mc().gameRenderer.disableLightmap();
			// Początek układu to dół napisu; kolejne wiersze idą w górę (ujemne y).
			int y = -9;
			if (hearts) {
				hearts(normal, extra, health, gold, y, guess ? alpha * 0.75F : alpha);
				if (guess && !number) Fonts.draw("~", -(Math.min(10, normal + extra) * 8 + 1) / 2F - 8, y + 1, Colors.fade(0xFFFFFFFF, alpha), true);
				y -= (normal + extra + 9) / 10 * 10;
			}
			if (number) number(guess, health, max, gold, y, alpha);
		} finally {
			GlStateManager.popMatrix();
			state.restore();
		}
	}

	private void hearts(int normal, int extra, float health, float gold, int y, float alpha) {
		mc().getTextureManager().bindTexture(ICONS);
		GlStateManager.color(1, 1, 1, alpha);
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE);
		int total = normal + extra;
		// W połówkach serc, zaokrąglone w górę jak na pasku gry.
		int red = (int) Math.ceil(health), yellow = (int) Math.ceil(gold);
		for (int i = 0; i < total; i++) {
			int row = i / 10, inRow = Math.min(10, total - row * 10);
			float x = -(inRow * 8 + 1) / 2F + i % 10 * 8;
			float top = y - row * 10;
			icon(b, x, top, EMPTY);
			int left = i < normal ? red - i * 2 : yellow - (i - normal) * 2;
			if (left >= 2) icon(b, x, top, i < normal ? FULL : GOLD);
			else if (left == 1) icon(b, x, top, i < normal ? HALF : GOLD_HALF);
		}
		Tessellator.getInstance().draw();
	}

	private static void icon(BufferBuilder b, float x, float y, int u) {
		double u0 = u / 256.0, u1 = (u + 9) / 256.0, v1 = 9 / 256.0;
		b.vertex(x, y + 9, 0).texture(u0, v1).next();
		b.vertex(x + 9, y + 9, 0).texture(u1, v1).next();
		b.vertex(x + 9, y, 0).texture(u1, 0).next();
		b.vertex(x, y, 0).texture(u0, 0).next();
	}

	/** Liczba serc (nie punktów zdrowia) z ikoną serca. */
	private void number(boolean guess, float health, float max, float gold, int y, float alpha) {
		String text = (guess ? "~" : "") + String.format(Locale.ROOT, "%.1f", health / 2);
		String plus = gold > 0 ? String.format(Locale.ROOT, " +%.1f", gold / 2) : "";
		int w = Fonts.width(text), all = w + Fonts.width(plus) + 11;
		float x = -all / 2F, f = Math.min(1, health / max);
		int color = f > 0.5F ? Colors.mix(0xFFFFD84A, 0xFF6BE070, f * 2 - 1) : Colors.mix(0xFFFF4B4B, 0xFFFFD84A, f * 2);
		Fonts.draw(text, x, y + 1, Colors.fade(color, alpha), true);
		if (!plus.isEmpty()) Fonts.draw(plus, x + w, y + 1, Colors.fade(0xFFFFD84A, alpha), true);
		mc().getTextureManager().bindTexture(ICONS);
		GlStateManager.color(1, 1, 1, alpha);
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE);
		icon(b, x + all - 9, y, EMPTY);
		icon(b, x + all - 9, y, FULL);
		Tessellator.getInstance().draw();
	}
}
