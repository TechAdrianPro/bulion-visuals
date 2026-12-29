package pl.bulion.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Wybór jednej z opcji. Pierwsza opcja jest domyślna. */
public class ModeSetting extends Setting {
	private final List<String> modes;
	private int index;

	public ModeSetting(String id, String name, String... modes) {
		super(id, name);
		if (modes.length == 0) throw new IllegalArgumentException("brak opcji: " + id);
		this.modes = Arrays.asList(modes.clone());
	}

	public String get() {
		return modes.get(index);
	}

	public int getIndex() {
		return index;
	}

	public List<String> getModes() {
		return Collections.unmodifiableList(modes);
	}

	public void setIndex(int i) {
		if (i >= 0 && i < modes.size()) index = i;
	}

	public boolean is(String mode) {
		return get().equals(mode);
	}

	public void cycle(int direction) {
		index = ((index + direction) % modes.size() + modes.size()) % modes.size();
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get());
	}

	@Override
	public void fromJson(JsonElement json) {
		int i = modes.indexOf(json.getAsString());
		if (i >= 0) index = i;
	}
}
