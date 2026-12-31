package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.NomesDeGente;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Um povo do mundo (galetocraft_dados/povos/&lt;id&gt;.json): quem é a gente dele, o que come e o que vende. O estilo das vilas dele
 * tem o mesmo nome, e os textos estão em ferramentas/idiomas/povo_&lt;id&gt;.json.
 *
 * @param galetos    quem mora no poleiro das vilas dele
 * @param daTerra    o que se faz ali, e por isso sai mais barato nas lojas dele
 * @param guarda     o item de Rinha que só ele dá, a quem vence o rival de uma vila dele
 * @param areia      as vilas dele nascem na areia
 * @param gente      os corpos, na ordem do desenho
 * @param tratamento idade → como se chama com respeito alguém dela ("%s-san"). Quase nenhum povo tem
 * @param prato      a comida que só se acha com ele
 * @param lanterna   o bloco que a gente dele leva aceso na mão nas noites de lua cheia
 * @param bancas     o que a banca de cada ofício tem sempre nas vilas dele, no lugar do que tem nas outras
 */
public record PovoDoMundo(String id, List<String> galetos, List<String> daTerra, Lote guarda, boolean areia, List<Corpo> gente, List<String> mulheres, List<String> homens,
		Map<String, String> tratamento, Prato prato, String lanterna, Map<Oficio, List<JsonElement>> bancas) {
	/**
	 * Um desenho de gente.
	 *
	 * @param cara  "estepe/estepe_3": o povo e o nome do desenho (gente/povos/estepe_3.geo.json e textures/entity/povos/estepe_3.png)
	 * @param idade "crianca", "moca", "moco", "adulta", "adulto", "velha" ou "velho"
	 * @param nomes os nomes que só este desenho usa (os robôs do Amanhã). Vazio: os do povo
	 */
	public record Corpo(String cara, boolean mulher, String idade, List<String> nomes) {
		public boolean crianca() {
			return idade.equals("crianca");
		}
	}

	/** @param sustento quanto a fome demora a voltar, como em qualquer comida do Minecraft */
	public record Prato(String id, int fome, float sustento, Identifier efeito, int segundos) {}

	/** Lê um povo. O que falta ou está escrito errado é erro, com o nome do que é. */
	static PovoDoMundo ler(String id, JsonObject o) {
		final List<Corpo> gente = o.getAsJsonArray("gente").asList().stream().map(JsonElement::getAsJsonObject)
				.map(c -> new Corpo(id + "/" + c.get("corpo").getAsString(), c.get("mulher").getAsBoolean(), c.get("idade").getAsString(),
						c.has("nomes") ? lista(c, "nomes") : List.of())).toList();
		if (gente.stream().allMatch(Corpo::crianca))
			throw new IllegalArgumentException("nenhum adulto para trabalhar");
		final Map<String, String> tratamento = new HashMap<>();
		if (o.has("tratamento"))
			o.getAsJsonObject("tratamento").entrySet().forEach(e -> tratamento.put(e.getKey(), e.getValue().getAsString()));
		if (!o.has("guarda"))
			throw new IllegalArgumentException("falta \"guarda\": o item que só este povo dá");
		final JsonObject p = o.getAsJsonObject("prato");
		final Map<Oficio, List<JsonElement>> bancas = new EnumMap<>(Oficio.class);
		if (o.has("bancas"))
			o.getAsJsonObject("bancas").entrySet().forEach(e -> {
				final Oficio oficio = Oficio.de(e.getKey());
				if (!Oficio.DE_BANCA.contains(oficio))
					throw new IllegalArgumentException("não existe a banca \"" + e.getKey() + "\"");
				bancas.put(oficio, List.copyOf(e.getValue().getAsJsonArray().asList()));
			});
		return new PovoDoMundo(id, lista(o, "galetos"), lista(o, "da_terra"), Lote.ler("1 " + o.get("guarda").getAsString()), o.get("areia").getAsBoolean(), gente, lista(o, "mulheres"), lista(o, "homens"),
				Map.copyOf(tratamento), new Prato(p.get("id").getAsString(), p.get("fome").getAsInt(), p.get("sustento").getAsFloat(),
						Identifier.parse(p.get("efeito").getAsString()), p.get("segundos").getAsInt()), o.get("lanterna").getAsString(), bancas);
	}

	private static List<String> lista(JsonObject o, String campo) {
		final List<String> l = new ArrayList<>();
		o.getAsJsonArray(campo).forEach(e -> l.add(e.getAsString()));
		if (l.isEmpty())
			throw new IllegalArgumentException("\"" + campo + "\" está vazio");
		return List.copyOf(l);
	}

	/** Os nomes que uma pessoa com este corpo pode ter. */
	private List<String> nomes(Corpo corpo) {
		return !corpo.nomes().isEmpty() ? corpo.nomes() : corpo.mulher() ? mulheres : homens;
	}

	/** Ainda há nome que ninguém dali tem para alguém com este corpo? */
	boolean temNome(Corpo corpo, Set<String> usados) {
		return !usados.containsAll(nomes(corpo));
	}

	/**
	 * Uma pessoa deste povo. O nome é o primeiro da lista dela, a partir deste ponto, que ninguém dali tem.
	 *
	 * @param usados os nomes de quem já está ali; o dela entra
	 */
	Pessoa pessoa(Oficio oficio, Corpo corpo, long ponto, Set<String> usados) {
		final List<String> nomes = nomes(corpo);
		int i = (int) Math.floorMod(ponto, (long) nomes.size());
		for (int vez = 1; !usados.add(nomes.get(i)) && vez < nomes.size(); vez++)
			i = (i + 1) % nomes.size();
		return new Pessoa(oficio, NomesDeGente.corpo(oficio, corpo.mulher()), corpo.cara(),
				Component.literal(tratamento.getOrDefault(corpo.idade(), "%s").formatted(nomes.get(i))));
	}
}
