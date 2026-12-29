package pl.bulion.modules.hud;

import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardPlayerScore;
import net.minecraft.scoreboard.Team;
import pl.bulion.render.Fonts;
import pl.bulion.module.setting.BooleanSetting;

import java.util.ArrayList;
import java.util.List;

/**
 * Zastępuje tabelę wyników gry (ScoreboardMixin zawsze pomija oryginalną), więc wyłączenie modułu ją ukrywa.
 * Domyślnie włączony, żeby bez zmian w ustawieniach tabela była widoczna.
 */
public class ScoreboardModule extends BaseHud {
	private static final int MAX_LINES = 15, LINE = 9;

	private final BooleanSetting numbers = add(new BooleanSetting("numbers", "Czerwone liczby", true));
	private final BooleanSetting shadow = add(new BooleanSetting("shadow", "Cień tekstu", false));

	private static ScoreboardObjective current;
	private static long currentAt;

	private String title = "";
	private final List<String> names = new ArrayList<String>(), scores = new ArrayList<String>();
	private int nameWidth;

	public ScoreboardModule() {
		super("scoreboard", "Scoreboard", "Tabela wyników z serwera. Wyłącz moduł, aby ją ukryć.", 0.995F, 0.45F);
		setEnabled(true);
	}

	/** Wywoływane z mixinu, gdy gra chce narysować tabelę (sama wybiera właściwą, np. dla drużyny). */
	public static void capture(ScoreboardObjective objective) {
		current = objective;
		currentAt = System.nanoTime();
	}

	/** Zbiera treść; zwraca false, gdy nie ma czego pokazać. */
	private boolean collect() {
		names.clear();
		scores.clear();
		// Gra zgłasza tabelę w każdej klatce; brak zgłoszeń oznacza, że zniknęła.
		ScoreboardObjective objective = System.nanoTime() - currentAt < 500000000L ? current : null;
		if (objective == null) current = null;
		if (objective != null && mc().world != null && objective.getScoreboard() == mc().world.getScoreboard()) {
			Scoreboard board = objective.getScoreboard();
			title = objective.getDisplayName();
			List<ScoreboardPlayerScore> all = new ArrayList<ScoreboardPlayerScore>();
			for (ScoreboardPlayerScore s : board.getAllPlayerScores(objective)) {
				if (s.getPlayerName() != null && !s.getPlayerName().startsWith("#")) all.add(s);
			}
			// Lista rośnie według wyniku, a tabela pokazuje najwyższy na górze.
			for (int i = all.size() - 1; i >= Math.max(0, all.size() - MAX_LINES); i--) {
				ScoreboardPlayerScore s = all.get(i);
				names.add(Team.decorateName(board.getPlayerTeam(s.getPlayerName()), s.getPlayerName()));
				scores.add(String.valueOf(s.getScore()));
			}
		}
		if (names.isEmpty() && preview()) {
			title = "§6§lSCOREBOARD";
			String[] sample = {"§7 ", "§fNick: §aPlayer", "§fRank: §eVIP", "§fCoins: §61250", "§8 ", "§eexample.net"};
			if (mc().player != null) sample[1] = "§fNick: §a" + mc().player.getGameProfile().getName();
			for (int i = 0; i < sample.length; i++) {
				names.add(sample[i]);
				scores.add(String.valueOf(sample.length - i));
			}
		}
		nameWidth = width(title);
		for (int i = 0; i < names.size(); i++) {
			nameWidth = Math.max(nameWidth, width(names.get(i)) + (numbers.get() ? width(scores.get(i)) + 8 : 0));
		}
		return !names.isEmpty();
	}

	@Override
	public int getWidth() {
		return collect() ? nameWidth + 8 : 0;
	}

	@Override
	public int getHeight() {
		return collect() ? (names.size() + 1) * LINE + 8 : 0;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		if (!collect()) return;
		int w = nameWidth + 8;
		panel(x, y, w, (names.size() + 1) * LINE + 8, 1);
		line(title, x + (w - width(title)) / 2, y + 3);
		for (int i = 0; i < names.size(); i++) {
			int row = y + 6 + (i + 1) * LINE;
			line(names.get(i), x + 4, row);
			if (numbers.get()) line("§c" + scores.get(i), x + w - 4 - width(scores.get(i)), row);
		}
	}

	private void line(String s, int x, int y) {
		Fonts.draw(s, x, y, textColor.get(), shadow.get());
	}
}
