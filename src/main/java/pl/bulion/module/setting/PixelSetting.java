package pl.bulion.module.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Kwadratowy rysunek ARGB (0 = pusty piksel); w JSON wiersze po 8 cyfr szesnastkowych na piksel. */
public class PixelSetting extends Setting {
	private final int side;
	private int[] pixels;

	public PixelSetting(String id, String name, int side, int[] def) {
		super(id, name);
		this.side = side;
		this.pixels = def.clone();
	}

	public int getSide() {
		return side;
	}

	/** Kopia rysunku, wierszami od góry. */
	public int[] get() {
		return pixels.clone();
	}

	public int get(int x, int y) {
		return x < 0 || y < 0 || x >= side || y >= side ? 0 : pixels[y * side + x];
	}

	public void set(int x, int y, int argb) {
		if (x >= 0 && y >= 0 && x < side && y < side) pixels[y * side + x] = argb;
	}

	public void set(int[] value) {
		if (value.length == side * side) pixels = value.clone();
	}

	@Override
	public JsonElement toJson() {
		JsonArray rows = new JsonArray();
		for (int y = 0; y < side; y++) {
			StringBuilder row = new StringBuilder();
			for (int x = 0; x < side; x++) row.append(String.format("%08X", get(x, y)));
			rows.add(new JsonPrimitive(row.toString()));
		}
		return rows;
	}

	@Override
	public void fromJson(JsonElement json) {
		JsonArray rows = json.getAsJsonArray();
		if (rows.size() != side) return;
		int[] out = new int[side * side];
		for (int y = 0; y < side; y++) {
			String row = rows.get(y).getAsString();
			if (!row.matches("[0-9a-fA-F]{" + side * 8 + "}")) return;
			for (int x = 0; x < side; x++) out[y * side + x] = (int) Long.parseLong(row.substring(x * 8, x * 8 + 8), 16);
		}
		pixels = out;
	}
}
