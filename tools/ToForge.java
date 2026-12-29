import net.fabricmc.tinyremapper.*;
import net.fabricmc.tinyremapper.extension.mixin.MixinExtension;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Nazwy intermediary (Legacy Fabric) -> SRG (Forge). Argumenty: tiny, mcp-srg.zip, gra-intermediary.jar, wejście.jar, wyjście.jar */
public class ToForge {
	public static void main(String[] a) throws Exception {
		Map<String, String> classes = new HashMap<>(), fields = new HashMap<>(), methods = new HashMap<>();
		try (ZipFile z = new ZipFile(a[1]); BufferedReader r = new BufferedReader(new InputStreamReader(z.getInputStream(z.getEntry("joined.srg"))))) {
			for (String l; (l = r.readLine()) != null; ) {
				String[] p = l.split(" ");
				if (p[0].equals("CL:")) classes.put(p[1], p[2]);
				else if (p[0].equals("FD:")) fields.put(p[1], p[2].substring(p[2].lastIndexOf('/') + 1));
				else if (p[0].equals("MD:")) methods.put(p[1] + p[2], p[3].substring(p[3].lastIndexOf('/') + 1));
			}
		}
		List<String> lines = Files.readAllLines(Paths.get(a[0]));
		String[] head = lines.get(0).split("\t");
		int obf = Arrays.asList(head).indexOf("official") - 3, mid = Arrays.asList(head).indexOf("intermediary") - 3;
		if (obf < 0 || mid < 0) throw new IllegalStateException(lines.get(0));
		// Opisy w pliku tiny są w pierwszej przestrzeni nazw.
		Map<String, String> toObf = new HashMap<>(), toMid = new HashMap<>();
		for (String l : lines) if (l.startsWith("c\t")) {
			String[] p = l.split("\t", -1);
			toObf.put(p[1], p[1 + obf]);
			toMid.put(p[1], p[1 + mid]);
		}
		int[] count = new int[3];
		IMappingProvider provider = out -> {
			String owner = null, ownerMid = null;
			for (String l : lines) {
				String[] p = l.split("\t", -1);
				if (l.startsWith("c\t")) {
					owner = p[1 + obf];
					ownerMid = p[1 + mid];
					String to = classes.get(owner);
					if (to != null) { out.acceptClass(ownerMid, to); count[0]++; }
				} else if (l.startsWith("\tm\t") || l.startsWith("\tf\t")) {
					boolean method = p[1].equals("m");
					String name = p[3 + obf], to = method ? methods.get(owner + "/" + name + desc(p[2], toObf)) : fields.get(owner + "/" + name);
					if (to == null) continue;
					IMappingProvider.Member m = new IMappingProvider.Member(ownerMid, p[3 + mid], desc(p[2], toMid));
					if (method) out.acceptMethod(m, to); else out.acceptField(m, to);
					count[method ? 1 : 2]++;
				}
			}
		};
		TinyRemapper tr = TinyRemapper.newRemapper().withMappings(provider).ignoreConflicts(true).threads(2)
				.extension(new MixinExtension()).build();
		try (OutputConsumerPath out = new OutputConsumerPath.Builder(Paths.get(a[4])).build()) {
			tr.readClassPath(Paths.get(a[2]));
			for (int i = 5; i < a.length; i++) tr.readClassPath(Paths.get(a[i]));
			tr.readInputs(Paths.get(a[3]));
			tr.apply(out);
		} finally {
			tr.finish();
		}
		System.out.println("klasy/metody/pola: " + Arrays.toString(count));
	}

	private static String desc(String d, Map<String, String> map) {
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < d.length(); i++) {
			char c = d.charAt(i);
			s.append(c);
			if (c != 'L') continue;
			int end = d.indexOf(';', i);
			String n = d.substring(i + 1, end);
			s.append(map.getOrDefault(n, n)).append(';');
			i = end;
		}
		return s.toString();
	}
}
