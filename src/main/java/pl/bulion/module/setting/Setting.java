package pl.bulion.module.setting;

import com.google.gson.JsonElement;
import pl.bulion.Lang;

/** Ustawienie modułu. {@code id} to stały klucz w JSON, {@code name} to napis w menu. */
public abstract class Setting {
	private final String id;
	private final String name;

	protected Setting(String id, String name) {
		this.id = id;
		this.name = name;
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return Lang.t(name);
	}

	public abstract JsonElement toJson();

	/** Może rzucić wyjątek przy złym typie; konfiguracja zostawia wtedy wartość domyślną. */
	public abstract void fromJson(JsonElement json);
}
