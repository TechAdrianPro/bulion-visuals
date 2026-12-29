package pl.bulion.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Liczba z zakresu [min, max], przyciągana do kroku. */
public class NumberSetting extends Setting {
	private final double min, max, step;
	private double value;

	public NumberSetting(String id, String name, double def, double min, double max, double step) {
		super(id, name);
		if (!(max > min)) throw new IllegalArgumentException("max musi być > min: " + id);
		this.min = min;
		this.max = max;
		this.step = step;
		set(def);
	}

	public double get() {
		return value;
	}

	public float getFloat() {
		return (float) value;
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public double getMin() {
		return min;
	}

	public double getMax() {
		return max;
	}

	public void set(double v) {
		if (Double.isNaN(v)) return;
		if (step > 0) v = min + Math.round((v - min) / step) * step;
		value = Math.max(min, Math.min(max, v));
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json.getAsDouble());
	}
}
