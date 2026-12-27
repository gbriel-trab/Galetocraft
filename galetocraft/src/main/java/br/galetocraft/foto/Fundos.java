package br.galetocraft.foto;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import br.galetocraft.mestre.Mestres;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/** Que terra aparece atrás de quem foi fotografado no mato: cada bioma cai num dos fundos pintados. A lista está em galetocraft_dados/foto.json. */
public final class Fundos {
	/** Onde não se vê o céu. */
	public static final String GRUTA = "gruta";
	static final String NEVE = "neve";
	private static final Map<String, List<String>> BIOMAS = new LinkedHashMap<>();
	private static final String RESTO;

	static {
		final JsonObject o;
		try (InputStream in = Fundos.class.getResourceAsStream("/galetocraft_dados/foto.json")) {
			o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo foto.json", e);
		}
		o.getAsJsonObject("fundos").entrySet().forEach(e -> BIOMAS.put(e.getKey(), e.getValue().getAsJsonArray().asList().stream().map(x -> x.getAsString()).toList()));
		RESTO = o.get("resto").getAsString();
	}

	private Fundos() {}

	/** Os fundos do mato, todos. */
	public static List<String> doMato() {
		return List.copyOf(BIOMAS.keySet());
	}

	/** A terra de um bioma. */
	public static String de(Holder<Biome> bioma) {
		return de(l -> Mestres.combina(bioma, l));
	}

	/** A terra de quem vive nestes biomas ("minecraft:desert", "#minecraft:is_forest"), sem precisar de um mundo: a do primeiro deles que tem desenho. */
	public static String daLista(List<String> biomas) {
		for (String b : biomas) {
			final String nome = b.startsWith("#") ? b : b.substring(b.indexOf(':') + 1);
			for (Map.Entry<String, List<String>> e : BIOMAS.entrySet())
				if (e.getValue().contains(nome))
					return e.getKey();
		}
		return RESTO;
	}

	/** O primeiro da lista que serve: os nomes certos vêm antes das famílias de biomas, para os de outros mods também acharem o seu. */
	static String de(Predicate<List<String>> combina) {
		for (boolean familia : new boolean[] { false, true })
			for (Map.Entry<String, List<String>> e : BIOMAS.entrySet()) {
				final List<String> l = e.getValue().stream().filter(b -> b.startsWith("#") == familia).toList();
				if (!l.isEmpty() && combina.test(l))
					return e.getKey();
			}
		return RESTO;
	}
}
