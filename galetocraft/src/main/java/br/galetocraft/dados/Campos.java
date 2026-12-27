package br.galetocraft.dados;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Climas e santuários da Rinha (banco vigente: environmental_fields, aprovados em 09/11/2026), lidos de
 * {@code galetocraft_dados/campos.json} (gerado por ferramentas/exportar_suportes.py).
 * <p>
 * Um clima e um santuário podem estar ativos ao mesmo tempo; o novo substitui o anterior do mesmo tipo; o campo é dos
 * dois lados e continua depois das trocas.
 */
public final class Campos {
	/**
	 * @param dano    bônus de dano pelo elemento do GOLPE (0,25 = +25%; negativo = redução)
	 * @param defesa  bônus de defesa pelo elemento da ESPÉCIE (Ventania: Ar +10% DfM)
	 * @param energia fôlego extra no começo da rodada para a espécie do elemento em campo
	 * @param cura    fração do Vigor máximo curada no fim da rodada para a espécie do elemento em campo
	 */
	public record Def(String id, String nome, boolean clima, int rodadas, Map<Elemento, Double> dano,
			Map<Elemento, Map<Atributo, Double>> defesa, Map<Elemento, Integer> energia, Map<Elemento, Double> cura) {
		/** Nome na língua de quem lê. */
		public String nome(Lingua l) {
			return Textos.dado(l, "campo." + id, nome);
		}
	}

	private static Campos instancia;
	private final Map<String, Def> defs = new LinkedHashMap<>();

	public static synchronized Campos get() {
		if (instancia == null)
			instancia = new Campos();
		return instancia;
	}

	private Campos() {
		try (InputStream in = Campos.class.getResourceAsStream("/galetocraft_dados/campos.json")) {
			if (in == null)
				throw new IllegalStateException("galetocraft_dados/campos.json não encontrado");
			final JsonObject raiz = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : raiz.getAsJsonObject("campos").entrySet()) {
				final JsonObject o = e.getValue().getAsJsonObject();
				final Map<Elemento, Map<Atributo, Double>> defesa = new EnumMap<>(Elemento.class);
				for (Map.Entry<String, JsonElement> d : o.getAsJsonObject("defesa_por_elemento_da_especie").entrySet()) {
					final Map<Atributo, Double> m = new EnumMap<>(Atributo.class);
					for (Map.Entry<String, JsonElement> a : d.getValue().getAsJsonObject().entrySet())
						m.put(Atributo.valueOf(a.getKey()), a.getValue().getAsDouble());
					defesa.put(Elemento.deNome(d.getKey()), Collections.unmodifiableMap(m));
				}
				final Map<Elemento, Integer> energia = new EnumMap<>(Elemento.class);
				for (Map.Entry<String, JsonElement> d : o.getAsJsonObject("energia_inicio_rodada_por_elemento").entrySet())
					energia.put(Elemento.deNome(d.getKey()), d.getValue().getAsInt());
				defs.put(e.getKey(), new Def(e.getKey(), o.get("nome").getAsString(), "clima".equals(o.get("tipo").getAsString()),
						o.get("rodadas").getAsInt(), porElemento(o.getAsJsonObject("dano_por_elemento_do_golpe")),
						Collections.unmodifiableMap(defesa), Collections.unmodifiableMap(energia),
						porElemento(o.getAsJsonObject("cura_fim_rodada_por_elemento"))));
			}
		} catch (java.io.IOException ex) {
			throw new IllegalStateException("erro lendo campos.json", ex);
		}
	}

	private static Map<Elemento, Double> porElemento(JsonObject o) {
		final Map<Elemento, Double> m = new EnumMap<>(Elemento.class);
		for (Map.Entry<String, JsonElement> d : o.entrySet())
			m.put(Elemento.deNome(d.getKey()), d.getValue().getAsDouble());
		return Collections.unmodifiableMap(m);
	}

	/** O campo pelo id ("ensolarado", "santuario_raizes"...), ou null. */
	public Def def(String id) {
		return id == null ? null : defs.get(id);
	}

	public Map<String, Def> todos() {
		return Collections.unmodifiableMap(defs);
	}
}
