package pl.bulion.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BooleanSetting extends Setting {
	private boolean value;

	public BooleanSetting(String id, String name, boolean def) {
		super(id, name);
		value = def;
	}

	public boolean get() {
		return value;
	}

	public void set(boolean v) {
		value = v;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json.getAsJsonPrimitive().isBoolean()) value = json.getAsBoolean();
	}
}
