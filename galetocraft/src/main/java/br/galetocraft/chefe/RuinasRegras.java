package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.StreamSupport;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

/**
 * As ruínas com galeto morando ({@code galetocraft_dados/ruinas.json}): quais são, quem manda em cada uma e quem atende à porta. Vale nos
 * dois lados.
 *
 * @param ruinas pelo nome ("templo")
 */
public record RuinasRegras(int lutas, int dias, double moradores, int conheceA, int passeiam, int daParede, List<Integer> aneis, Map<String, Ruina> ruinas) {
	public static final RuinasRegras N = ler();

	/**
	 * @param construcao a construção do Minecraft ("minecraft:desert_pyramid")
	 * @param dono       a espécie de quem manda ali
	 * @param nivel      o dele, em partes do nível médio de quem vai
	 * @param vigor      quantas vezes o Vigor de um galeto do nível dele
	 * @param premio     o enfeite da primeira vitória: um bloco do mod
	 */
	public record Ruina(String id, String construcao, String dono, double nivel, double vigor, String premio) {
		/** O desenho que ela dá para o estandarte. */
		public String trofeu() {
			return "ruina_" + id;
		}

		public MutableComponent nome() {
			return Textos.t("ruina.nome." + id);
		}
	}

	private static RuinasRegras ler() {
		try (InputStream in = RuinasRegras.class.getResourceAsStream("/galetocraft_dados/ruinas.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Ruina> l = new LinkedHashMap<>();
			for (JsonElement e : o.getAsJsonArray("ruinas")) {
				final JsonObject r = e.getAsJsonObject();
				final Ruina ruina = new Ruina(r.get("id").getAsString(), r.get("construcao").getAsString(), r.get("dono").getAsString(), r.get("nivel").getAsDouble(), r.get("vigor").getAsDouble(),
						r.get("premio").getAsString());
				l.put(ruina.id(), ruina);
			}
			return new RuinasRegras(o.get("lutas").getAsInt(), o.get("dias").getAsInt(), o.get("moradores").getAsDouble(), o.get("conhece_a").getAsInt(), o.get("passeiam").getAsInt(),
					o.get("da_parede").getAsInt(), o.getAsJsonArray("aneis").asList().stream().map(JsonElement::getAsInt).toList(), Collections.unmodifiableMap(l));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo ruinas.json", e);
		}
	}

	/** A que fica nesta construção do Minecraft, ou null. */
	public @Nullable Ruina naConstrucao(String construcao) {
		return ruinas.values().stream().filter(r -> r.construcao().equals(construcao)).findFirst().orElse(null);
	}

	/** O nível médio de quem vai: é por ele que se conta o de quem está lá. */
	public static int media(Collection<Integer> niveis) {
		return (int) Math.round(niveis.stream().mapToInt(Integer::intValue).average().orElse(1));
	}

	/** O nível de quem luta neste passo (o último é o do dono). */
	public int nivel(Ruina r, int passo, int media) {
		return Math.max(1, (int) Math.round(media * (doDono(passo) ? r.nivel() : moradores)));
	}

	/** A luta deste passo, contado de 0, é a do dono? */
	public boolean doDono(int passo) {
		return passo >= lutas - 1;
	}

	/** Quem mora em ruína: Caipiras e Raçudos do mundo inteiro, na ordem do Galetário. */
	static List<String> gente() {
		return StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(e -> !e.primeiraForma() && (Regras.caipira(e.raridade()) || "Raro".equals(e.raridade()))).map(Especie::id).toList();
	}

	/** Os moradores desta ruína nestes dias, sem repetir: dois para cada luta antes da do dono. */
	public List<String> moradores(long sementeDoMundo, long lugar, long dia) {
		final List<String> l = new ArrayList<>(gente());
		Collections.shuffle(l, new Random(sementeDoMundo * 31 + lugar * 1_000_003 + Math.floorDiv(dia, dias)));
		return List.copyOf(l.subList(0, 2 * (lutas - 1)));
	}

	/** Quem pode atender neste passo: dois moradores, ou só o dono. */
	public List<String> atendem(Ruina r, int passo, List<String> moradores) {
		return doDono(passo) ? List.of(r.dono()) : moradores.subList(2 * passo, 2 * passo + 2);
	}
}
