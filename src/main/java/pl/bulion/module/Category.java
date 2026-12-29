package pl.bulion.module;

public enum Category {
	HUD("HUD"),
	COMBAT("Walka"),
	PLAYER("Gracz"),
	WORLD("Świat"),
	OTHER("Inne");

	public final String title;

	Category(String title) {
		this.title = title;
	}
}
