package br.galetocraft.comercio;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.vila.Oficio;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** Nomes de gente para quem trabalha e mora nas vilas: "Dona Cida", "Seu Bento", "Jussara" (galetocraft_dados/gente.json). */
public final class NomesDeGente {
	/** Como se chama cada corpo de cada ofício: "dona", "moca", "seu", "moco", "menina" ou "menino". */
	private static final Map<Oficio, List<String>> CORPOS = new EnumMap<>(Oficio.class);
	private static final List<String> DE_MULHER = List.of("dona", "moca", "menina");
	private static final List<String> MULHERES, HOMENS;

	static {
		try (InputStream in = NomesDeGente.class.getResourceAsStream("/galetocraft_dados/gente.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			MULHERES = lista(o.getAsJsonArray("mulheres"));
			HOMENS = lista(o.getAsJsonArray("homens"));
			o.getAsJsonObject("corpos").entrySet().forEach(e -> CORPOS.put(Oficio.de(e.getKey()), lista(e.getValue().getAsJsonArray())));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo gente.json", e);
		}
	}

	private NomesDeGente() {}

	private static List<String> lista(JsonArray a) {
		final List<String> l = new ArrayList<>();
		a.forEach(e -> l.add(e.getAsString()));
		return List.copyOf(l);
	}

	/** O nome desta pessoa. A mesma semente dá sempre o mesmo nome: use, por exemplo, o lugar da casa ou da banca dela. */
	public static Component de(Oficio oficio, int corpo, long semente) {
		return daLista(oficio, corpo, RandomSource.create(semente * 31 + oficio.ordinal() * 1009L + corpo).nextInt(MULHERES.size() * HOMENS.size()));
	}

	/** O nome que está neste lugar da lista, que dá a volta no fim: lugares seguidos dão nomes diferentes. */
	public static Component daLista(Oficio oficio, int corpo, long lugar) {
		final String jeito = CORPOS.get(oficio).get(corpo);
		final List<String> nomes = DE_MULHER.contains(jeito) ? MULHERES : HOMENS;
		final String nome = nomes.get((int) Math.floorMod(lugar, (long) nomes.size()));
		return Component.literal(switch (jeito) {
			case "dona" -> "Dona " + nome;
			case "seu" -> "Seu " + nome;
			default -> nome;
		});
	}

	/**
	 * O nome desta pessoa, sem repetir o de quem já está ali: onde mora a Dona Luzia não há outra Luzia.
	 *
	 * @param usados os nomes dos outros, sem "Dona" nem "Seu"; o dela entra
	 */
	public static Component novo(Oficio oficio, int corpo, long semente, Set<String> usados) {
		for (int vez = 0;; vez++) {
			final Component nome = de(oficio, corpo, semente + vez * 104729L);
			if (usados.add(semTratamento(nome)) || vez >= 500)
				return nome;
		}
	}

	public static String semTratamento(Component nome) {
		return nome.getString().replaceFirst("^(Dona|Seu) ", "");
	}

	public static boolean crianca(Oficio oficio, int corpo) {
		return CORPOS.get(oficio).get(corpo).startsWith("menin");
	}

	/** O primeiro corpo de mulher, ou de homem, deste ofício. */
	public static int corpo(Oficio oficio, boolean mulher) {
		final List<String> l = CORPOS.get(oficio);
		return IntStream.range(0, l.size()).filter(i -> DE_MULHER.contains(l.get(i)) == mulher).findFirst().orElse(0);
	}
}
