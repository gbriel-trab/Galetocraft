package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.mestre.NoiteRegras;
import br.galetocraft.rinha.Mote;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * Os Donos do Pedaço ({@code galetocraft_dados/donos.json}): quem são, como lutam e onde moram. Vale nos dois lados.
 *
 * @param donos pela espécie, do nível mais baixo ao mais alto
 */
public record DonosRegras(int longeDoComeco, int longeUmDoOutro, int folga, int raio, double milissegundosPorTick, int conheceA, int aPartirDoNivel, float tamanho, Map<String, Dono> donos) {
	public static final DonosRegras N = ler();

	/**
	 * Um Dono. O nome é o do bicho em que a espécie se inspira, numa língua do mundo.
	 *
	 * @param vigor quantas vezes o Vigor de um galeto do nível dele
	 * @param hora  quando ele está lá: "qualquer", "dia" ou "noite"
	 * @param boca  ele prefere a entrada de uma caverna
	 */
	public record Dono(String especie, String nome, int nivel, double vigor, Mote mote, String hora, boolean boca, List<String> biomas, List<String> golpes, String ajudante, List<String> golpesDoAjudante) {
		/** O desenho que ele dá para o estandarte. */
		public String trofeu() {
			return "dono_" + especie;
		}

		/** Ele e o ajudante, prontos para lutar. */
		public List<EquipeTreinador.Guardado> time(RandomSource rnd) {
			return List.of(ele(rnd), NoiteRegras.galeto(ajudante, nivel, golpesDoAjudante, rnd));
		}

		EquipeTreinador.Guardado ele(RandomSource rnd) {
			return NoiteRegras.galeto(especie, nivel, golpes, rnd);
		}
	}

	private static DonosRegras ler() {
		try (InputStream in = DonosRegras.class.getResourceAsStream("/galetocraft_dados/donos.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Dono> donos = new LinkedHashMap<>();
			for (JsonElement e : o.getAsJsonArray("donos")) {
				final JsonObject d = e.getAsJsonObject();
				final Dono dono = new Dono(d.get("especie").getAsString(), d.get("nome").getAsString(), d.get("nivel").getAsInt(), d.get("vigor").getAsDouble(),
						Mote.valueOf(d.get("mote").getAsString().toUpperCase(Locale.ROOT)), d.get("hora").getAsString(), d.has("boca_de_caverna") && d.get("boca_de_caverna").getAsBoolean(),
						textos(d, "biomas"), textos(d, "golpes"), d.get("ajudante").getAsString(), textos(d, "golpes_do_ajudante"));
				donos.put(dono.especie(), dono);
			}
			return new DonosRegras(o.get("longe_do_comeco").getAsInt(), o.get("longe_um_do_outro").getAsInt(), o.get("folga").getAsInt(), o.get("raio").getAsInt(), o.get("milissegundos_por_tick").getAsDouble(),
					o.get("conhece_a").getAsInt(), o.get("a_partir_do_nivel").getAsInt(), o.get("tamanho").getAsFloat(), Collections.unmodifiableMap(donos));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo donos.json", e);
		}
	}

	private static List<String> textos(JsonObject o, String chave) {
		return o.getAsJsonArray(chave).asList().stream().map(JsonElement::getAsString).toList();
	}

	/** @param quem o texto do corpo ("dono:vagalo") ou só a espécie */
	public @Nullable Dono dono(String quem) {
		return donos.get(quem.substring(quem.indexOf(':') + 1));
	}
}
