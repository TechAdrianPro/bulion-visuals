package pl.bulion;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Język interfejsu. Kluczem tłumaczenia jest polski napis z kodu; w konfiguracji zostają polskie wartości. */
public final class Lang {
	private static final Map<String, String> EN = new HashMap<String, String>();
	private static boolean english;

	private Lang() {
	}

	public static boolean isEnglish() {
		return english;
	}

	public static void setEnglish(boolean value) {
		english = value;
	}

	/** Napis w wybranym języku; bez tłumaczenia zostaje polski. */
	public static String t(String polish) {
		if (!english) return polish;
		String out = EN.get(polish);
		return out == null ? polish : out;
	}

	public static Map<String, String> table() {
		return Collections.unmodifiableMap(EN);
	}

	private static void add(String... pairs) {
		for (int i = 0; i < pairs.length; i += 2) EN.put(pairs[i], pairs[i + 1]);
	}

	static {
		// Menu i edytory
		add("Walka", "Combat", "Gracz", "Player", "Świat", "World", "Inne", "Other",
				"Przesuń HUD", "Move HUD", "Pisz, aby wyszukać moduł", "Type to search modules", "Nic nie znaleziono", "Nothing found",
				"naciśnij klawisz…", "press a key…", "Klawisz", "Key", "brak", "none", "Otwórz edytor", "Open editor",
				"Krzyż", "Cross", "Krzyż+", "Cross+", "Kropka", "Dot", "Okrąg", "Ring", "Iks", "X", "Narożniki", "Corners", "Strzałka", "Arrow",
				"Brak", "None", "Lewo-prawo", "Left-right", "4 strony", "4 sides", "Edytor celownika", "Crosshair editor",
				"LPM rysuje, PPM ściera, środkowy pobiera kolor, Ctrl+Z cofa, Esc zapisuje i wraca",
				"LMB draws, RMB erases, middle picks color, Ctrl+Z undoes, Esc saves and exits",
				"Rozmiar piksela", "Pixel size", "Lustro", "Mirror", "Gotowe wzory", "Presets", "Cofnij", "Undo", "Wyczyść", "Clear", "Gotowe", "Done",
				"Przeciągnij, aby przesunąć. Kółko lub narożnik zmienia rozmiar.", "Drag to move. Scroll or drag the corner to resize.",
				"PPM przywraca rozmiar, Shift wyłącza przyciąganie, Esc zapisuje i wraca.", "RMB resets size, Shift disables snapping, Esc saves and exits.",
				"Najpierw włącz moduły w kategorii HUD.", "Enable some modules in the HUD category first.");
		// Wspólne ustawienia
		add("Kolor", "Color", "Drugi kolor", "Second color", "Pierwszy kolor", "First color", "Rozmiar", "Size", "Grubość", "Thickness",
				"Styl", "Style", "Wygląd", "Look", "Liczba", "Number", "Promień", "Radius", "Wysokość", "Height", "Zasięg", "Range",
				"Zasięg (bloki)", "Range (blocks)", "Prędkość", "Speed", "Szybkość", "Speed", "Czas (ticki)", "Duration (ticks)",
				"Czas trwania (ticki)", "Duration (ticks)", "Czas życia (ticki)", "Lifetime (ticks)", "Kształt", "Shape",
				"Tło", "Background", "Kolor tła", "Background color", "Kolor tekstu", "Text color", "Kolor akcentu", "Accent color",
				"Zaokrąglenie", "Corner radius", "Tylko gracze", "Players only", "Odstęp", "Gap");
		// HUD
		add("Licznik FPS", "FPS counter", "Pokazuje liczbę klatek na sekundę.", "Shows frames per second.",
				"HUD celu", "Target HUD", "Zdrowie, dystans i pancerz atakowanego lub wskazanego celu.", "Health, distance and armor of your target.",
				"Wybór celu", "Target selection", "Atak i celownik", "Attack and crosshair", "Tylko atak", "Attack only",
				"Pancerz i przedmiot", "Armor and held item", "Czas po utracie celu (s)", "Time after losing target (s)", "Przykładowy gracz", "Example player",
				"Zbroja", "Armor", "Noszona zbroja i trzymany przedmiot z wytrzymałością.", "Worn armor and held item with durability.",
				"Układ", "Layout", "Pionowo", "Vertical", "Poziomo", "Horizontal", "Wytrzymałość", "Durability", "Procent", "Percent", "Trzymany przedmiot", "Held item",
				"Mikstury", "Potions", "Aktywne efekty z poziomem i czasem.", "Active effects with level and time.", "Ikony", "Icons",
				"Ostrzegaj przed końcem", "Warn before expiry", "Kolejność", "Order", "Najkrótsze na górze", "Shortest first", "Najdłuższe na górze", "Longest first",
				"Lista modułów", "Module list", "Nazwy włączonych modułów.", "Names of enabled modules.", "Wyrównanie", "Alignment", "Do prawej", "Right", "Do lewej", "Left",
				"Sortowanie", "Sorting", "Długość", "Length", "Alfabet", "Alphabetical",
				"Klawisze", "Keystrokes", "Klawisze ruchu i myszy z licznikiem CPS.", "Movement and mouse keys with CPS.",
				"Przyciski myszy", "Mouse buttons", "Spacja", "Space bar", "LPM", "LMB", "PPM", "RMB",
				"Licznik CPS", "CPS counter", "Kliknięcia myszy na sekundę.", "Mouse clicks per second.", "Pokazuj", "Show", "Oba przyciski", "Both buttons",
				"Tylko lewy", "Left only", "Tylko prawy", "Right only", "Napis „CPS”", "“CPS” label",
				"Współrzędne i ping", "Coordinates and ping", "Pozycja, kierunek i opóźnienie.", "Position, direction and latency.", "Współrzędne", "Coordinates",
				"Kierunek", "Direction", "Kierunek: ", "Direction: ", "południe (+Z)", "south (+Z)", "zachód (-X)", "west (-X)", "północ (-Z)", "north (-Z)", "wschód (+X)", "east (+X)",
				"XYZ: ukryte przez serwer", "XYZ: hidden by server", "brak danych", "no data",
				"Własny celownik", "Custom crosshair", "Celownik o wybranym kształcie i kolorze.", "Crosshair with your own shape and color.",
				"Kwadrat", "Square", "Własny rysunek", "Custom drawing", "Rozmiar piksela rysunku", "Drawing pixel size", "Czarna obwódka", "Black outline", "Kropka w środku", "Center dot",
				"Scoreboard", "Scoreboard", "Tabela wyników z serwera. Wyłącz moduł, aby ją ukryć.", "The server's sidebar. Turn the module off to hide it.",
				"Czerwone liczby", "Red numbers", "Cień tekstu", "Text shadow");
		// Walka
		add("Oznaczenie celu", "Target marker", "Animowany efekt wokół celu, którego bijesz albo na którego patrzysz z zasięgu ciosu.", "Animated effect around the target you hit or aim at within reach.",
				"Kiedy pokazać", "When to show", "Po uderzeniu", "After hitting", "Po najechaniu", "When aiming", "Jedno i drugie", "Both",
				"Duchy", "Ghosts", "Celownik", "Reticle", "Fala", "Wave", "Kryształy", "Crystals", "Spirala", "Spiral",
				"Czerwienieje po trafieniu", "Turns red on hit", "Czas po uderzeniu (s)", "Time after hit (s)",
				"Serca nad głową", "Hearts above head", "Pokazuje nad nickiem, ile serc ma gracz.", "Shows a player's hearts above their name.",
				"Serca", "Hearts", "Serca i liczba", "Hearts and number", "Wysokość nad nickiem", "Height above name", "Podskok po trafieniu", "Bounce on hit",
				"Szacuj, gdy serwer ukrywa zdrowie (~)", "Estimate if server hides health (~)",
				"Hitboxy", "Hitboxes", "Ramki encji w ich faktycznym rozmiarze.", "Entity boxes at their real size.", "Tylko żywe istoty", "Living entities only",
				"Cząsteczki trafienia", "Hit particles", "Kształty rozsypujące się z miejsca ataku.", "Shapes bursting from where you hit.",
				"Gwiazdka", "Star", "Serce", "Heart", "Iskra", "Spark", "Kółko", "Circle", "Mieszane", "Mixed", "Grawitacja", "Gravity",
				"Bąbel trafienia", "Hit bubble", "Rozszerzający się pierścień w miejscu ataku.", "Expanding ring where you hit.",
				"Efekt zabójstwa", "Kill effect", "Animacja, gdy zaatakowany cel ginie.", "Animation when your target dies.",
				"Rozpad", "Dissolve", "Nova", "Nova", "Fajerwerki", "Fireworks", "Piorun", "Lightning", "Dusza", "Soul",
				"Fala uderzeniowa", "Shockwave", "Poświata i smugi", "Glow and trails", "Także gdy cel znika po ciosie", "Also when target vanishes after hit", "Gwiazdy", "Stars", "Konfetti", "Confetti",
				"Kolor (bez konfetti)", "Color (except confetti)",
				"Dźwięki trafień", "Hit sounds", "Lokalny dźwięk przy ataku.", "Local sound when you attack.", "Dźwięk", "Sound", "Dzyń", "Ding", "Pyk", "Pop", "Trafienie", "Hit",
				"Nutka", "Note", "Harfa", "Harp", "Klik", "Click", "Plum", "Plop", "Głośność", "Volume", "Ton", "Pitch", "Losowe wahania tonu", "Random pitch variation");
		// Gracz, świat, inne
		add("Ślad", "Trail", "Zanikająca wstęga za graczem.", "Fading ribbon behind you.", "Długość (ticki)", "Length (ticks)", "Wysokość wstęgi", "Ribbon height",
				"Widoczny w 1. osobie", "Visible in first person", "Kręgi skoku", "Jump rings", "Rozszerzający się krąg po skoku.", "Expanding ring when you jump.", "Promień końcowy", "Final radius",
				"Chiński kapelusz", "China hat", "Stożek nad głową, widoczny w trzeciej osobie.", "Cone above your head, visible in third person.",
				"Podświetlenie bloku", "Block highlight", "Animowany obrys bloku, na który patrzysz.", "Animated outline of the block you look at.",
				"Animacja", "Animation", "Płynne przejście", "Glide", "Zaciskanie", "Clamp", "Zanikanie", "Fade", "Ramka", "Frame", "Narożniki", "Corners",
				"Skaner", "Scanner", "Biegnące światło", "Running light", "Poświata", "Glow", "Pulsowanie", "Pulse",
				"Kolor obrysu", "Outline color", "Wypełnienie", "Fill", "Kolor wypełnienia", "Fill color",
				"Pora dnia", "Time of day", "Zmienia porę dnia tylko na Twoim ekranie.", "Changes the time only on your screen.", "Godzina", "Hour",
				"Mgła", "Fog", "Kolor i odległość zwykłej mgły.", "Color and distance of normal fog.", "Własny kolor", "Custom color", "Początek (% zasięgu)", "Start (% of view)", "Koniec (% zasięgu)", "End (% of view)",
				"Pełna jasność", "Fullbright", "Rozjaśnia ciemne miejsca. Nie zmienia options.txt.", "Brightens dark places. Does not change options.txt.", "Jasność", "Brightness",
				"Cząsteczki otoczenia", "Ambient particles", "Świetliki lub płatki wokół gracza.", "Fireflies or petals around you.", "Rodzaj", "Type", "Świetliki", "Fireflies", "Płatki", "Petals",
				"Kolor świetlików", "Firefly color", "Kolor płatków", "Petal color",
				"Fake player", "Fake player", "Sztuczny gracz do testowania efektów. Widzisz go tylko Ty.", "A dummy for testing effects. Only you can see it.",
				"Jak moja", "Same as mine", "Diamentowa", "Diamond", "Żelazna", "Iron", "Regeneracja", "Regeneration", "Może zginąć", "Can die", "Patrzy na mnie", "Looks at me", "Niewidzialność", "Invisible",
				"Nowa czcionka", "Modern font", "Gładka czcionka w menu i na ekranie. Po wyłączeniu wraca czcionka Minecrafta.", "Smooth font in menus and HUD. Turn off for the Minecraft font.",
				"Kolory menu", "Menu colors", "Własny gradient menu. Po wyłączeniu wracają domyślne kolory.", "Custom menu gradient. Turn off to restore the defaults.");
	}
}
