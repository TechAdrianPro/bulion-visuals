package pl.bulion.modules.hud;

import net.minecraft.client.option.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import pl.bulion.render.Fonts;
import pl.bulion.Lang;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.render.Render2D;

import java.util.ArrayDeque;

/** Tylko odczyt wejścia: pokazuje wciśnięte klawisze i liczy kliknięcia myszy. */
public class KeystrokesModule extends BaseHud {
	private static final int WIDTH = 64;
	@SuppressWarnings("unchecked")
	private static final ArrayDeque<Long>[] CLICKS = new ArrayDeque[]{new ArrayDeque<Long>(), new ArrayDeque<Long>()};

	private final BooleanSetting mouse = add(new BooleanSetting("mouse", "Przyciski myszy", true));
	private final BooleanSetting cps = add(new BooleanSetting("cps", "Licznik CPS", true));
	private final BooleanSetting space = add(new BooleanSetting("space", "Spacja", true));

	public KeystrokesModule() {
		super("keystrokes", "Klawisze", "Klawisze ruchu i myszy z licznikiem CPS.", 0.01F, 0.75F);
	}

	/** Wywoływane z mixinu; 0 = lewy, 1 = prawy przycisk. */
	public static void click(int button) {
		ArrayDeque<Long> q = CLICKS[button];
		q.addLast(System.nanoTime());
		prune(q);
	}

	/** Kliknięcia z ostatniej sekundy; 0 = lewy, 1 = prawy. */
	static int clicksPerSecond(int button) {
		prune(CLICKS[button]);
		return CLICKS[button].size();
	}

	private static void prune(ArrayDeque<Long> q) {
		long limit = System.nanoTime() - 1000000000L;
		while (!q.isEmpty() && q.peekFirst() - limit < 0) q.removeFirst();
	}

	@Override
	public int getWidth() {
		return WIDTH;
	}

	@Override
	public int getHeight() {
		return 42 + (mouse.get() ? 24 : 0) + (space.get() ? 14 : 0);
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		boolean live = !editing && mc().currentScreen == null;
		key(x + 22, y, mc().options.forwardKey, live);
		key(x, y + 22, mc().options.leftKey, live);
		key(x + 22, y + 22, mc().options.backKey, live);
		key(x + 44, y + 22, mc().options.rightKey, live);
		int row = y + 44;
		if (mouse.get()) {
			button(x, row, Lang.t("LPM"), 0, live);
			button(x + 33, row, Lang.t("PPM"), 1, live);
			row += 24;
		}
		if (space.get()) {
			boolean down = live && mc().options.jumpKey.isPressed();
			cell(x, row, WIDTH, 12, down);
			Render2D.rect(x + 18, row + 5.5F, 28, 1.5F, down ? 0xFF101014 : textColor.get());
		}
	}

	private void cell(int x, int y, int w, int h, boolean down) {
		panel(x, y, w, h, 1);
		if (down) Render2D.roundedRect(x, y, w, h, 3, accent.get());
	}

	private void label(String s, int x, int y, boolean down) {
		if (down) Fonts.draw(s, x, y, 0xFF101014, false);
		else text(s, x, y, textColor.get());
	}

	private void key(int x, int y, KeyBinding binding, boolean live) {
		boolean down = live && binding.isPressed();
		cell(x, y, 20, 20, down);
		int code = binding.getCode();
		String name = code > 0 && code < Keyboard.KEYBOARD_SIZE ? Keyboard.getKeyName(code) : code < 0 ? "M" + (code + 101) : "-";
		if (name == null) name = "?";
		name = Fonts.trim(name, 18);
		label(name, x + 10 - width(name) / 2, y + 6, down);
	}

	private void button(int x, int y, String name, int button, boolean live) {
		boolean down = live && Mouse.isButtonDown(button);
		cell(x, y, 31, 22, down);
		label(name, x + 16 - width(name) / 2, cps.get() ? y + 3 : y + 7, down);
		if (cps.get()) {
			String count = clicksPerSecond(button) + " CPS";
			label(count, x + 16 - width(count) / 2, y + 13, down);
		}
	}
}
