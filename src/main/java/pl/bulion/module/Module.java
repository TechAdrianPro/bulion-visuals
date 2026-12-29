package pl.bulion.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.lwjgl.input.Keyboard;
import pl.bulion.Lang;
import pl.bulion.event.GoneReason;
import pl.bulion.module.setting.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bazowa klasa modułu. Metody on...() są wywoływane tylko dla włączonych modułów,
 * na wątku klienta.
 */
public abstract class Module {
	protected final MinecraftClient mc() {
		return MinecraftClient.getInstance();
	}

	private final String id;
	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting> settings = new ArrayList<Setting>();
	private boolean enabled;
	private int key = Keyboard.KEY_NONE;

	protected Module(String id, String name, String description, Category category) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
	}

	/** Dodaje ustawienie (w kolejności wyświetlania) i je zwraca. */
	protected final <T extends Setting> T add(T setting) {
		for (Setting s : settings) {
			if (s.getId().equals(setting.getId())) throw new IllegalArgumentException("powtórzone id: " + setting.getId());
		}
		settings.add(setting);
		return setting;
	}

	public final String getId() {
		return id;
	}

	public final String getName() {
		return Lang.t(name);
	}

	public final String getDescription() {
		return Lang.t(description);
	}

	public final Category getCategory() {
		return category;
	}

	public final List<Setting> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final void setEnabled(boolean value) {
		if (value == enabled) return;
		enabled = value;
		if (value) onEnable();
		else onDisable();
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	/** Kod klawisza LWJGL; {@link Keyboard#KEY_NONE} = brak. */
	public final int getKey() {
		return key;
	}

	public final void setKey(int key) {
		this.key = key > 0 && key < Keyboard.KEYBOARD_SIZE ? key : Keyboard.KEY_NONE;
	}

	/** Uwaga: może zostać wywołane podczas startu gry, gdy świat i OpenGL nie są gotowe. */
	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Koniec ticku klienta (20/s), gdy istnieje świat i gracz. */
	public void onTick() {
	}

	/** Po narysowaniu HUD-u gry; współrzędne to przeskalowane piksele GUI. */
	public void onRenderHud(float partialTicks) {
	}

	/** Po narysowaniu świata, przed ręką. Używaj {@code pl.bulion.render.Render3D}. */
	public void onRenderWorld(float partialTicks) {
	}

	/** Lokalny gracz atakuje encję. */
	public void onAttack(Entity target) {
	}

	/** Zaatakowany wcześniej (w ciągu 10 s) cel umarł lub zniknął. */
	public void onTargetGone(LivingEntity target, GoneReason reason) {
	}

	/** Skok lokalnego gracza. */
	public void onJump() {
	}

	/** Wciśnięcie klawisza w grze (bez otwartego ekranu, bez powtórzeń). */
	public void onKey(int key) {
	}
}
