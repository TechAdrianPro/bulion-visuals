package pl.bulion.modules.hud;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.math.MathHelper;
import pl.bulion.Lang;
import pl.bulion.module.setting.BooleanSetting;

import java.util.ArrayList;
import java.util.List;

public class CoordsModule extends BaseHud {
	private static final String[] DIRECTIONS = {"południe (+Z)", "zachód (-X)", "północ (-Z)", "wschód (+X)"};

	private final BooleanSetting coords = add(new BooleanSetting("coords", "Współrzędne", true));
	private final BooleanSetting direction = add(new BooleanSetting("direction", "Kierunek", true));
	private final BooleanSetting ping = add(new BooleanSetting("ping", "Ping", true));

	public CoordsModule() {
		super("coords", "Współrzędne i ping", "Pozycja, kierunek i opóźnienie.", 0.01F, 0.1F);
	}

	private List<String> lines() {
		List<String> out = new ArrayList<String>(3);
		if (mc().player == null) return out;
		// Serwer może ograniczyć informacje debugowania (tak jak w F3); szanujemy to.
		if (mc().player.getReducedDebugInfo()) {
			if (coords.get()) out.add(Lang.t("XYZ: ukryte przez serwer"));
		} else {
			if (coords.get()) {
				out.add("XYZ: " + MathHelper.floor(mc().player.x) + " / " + MathHelper.floor(mc().player.y)
						+ " / " + MathHelper.floor(mc().player.z));
			}
			if (direction.get()) out.add(Lang.t("Kierunek: ") + Lang.t(DIRECTIONS[MathHelper.floor(mc().player.yaw / 90.0 + 0.5) & 3]));
		}
		if (ping.get()) {
			ClientPlayNetworkHandler net = mc().getNetworkHandler();
			PlayerListEntry entry = net == null ? null : net.getPlayerListEntry(mc().player.getUuid());
			out.add("Ping: " + (entry == null || entry.getLatency() < 0 ? Lang.t("brak danych") : entry.getLatency() + " ms"));
		}
		return out;
	}

	@Override
	public int getWidth() {
		int w = 0;
		for (String s : lines()) w = Math.max(w, width(s) + 8);
		return w;
	}

	@Override
	public int getHeight() {
		int n = lines().size();
		return n == 0 ? 0 : n * 10 + 5;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		List<String> list = lines();
		if (list.isEmpty()) return;
		panel(x, y, getWidth(), getHeight(), 1);
		for (int i = 0; i < list.size(); i++) text(list.get(i), x + 4, y + 3 + i * 10, textColor.get());
	}
}
