package br.galetocraft.casa;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

/** Quem vai debaixo do braço, quem vira montaria e as medidas de cada um (galetocraft_dados/colo_e_montaria.json). */
public final class ColoFichas {
	/**
	 * Um dos pequenos no braço do jogador, em blocos.
	 *
	 * @param altura o tamanho dele ali
	 * @param lado   os pés dele, do meio do corpo do jogador para o lado do braço
	 * @param cima   do ombro para cima (negativo = abaixo)
	 * @param frente do meio do corpo para a frente
	 */
	public record Braco(float altura, float lado, float cima, float frente) {}

	/**
	 * Um dos grandes com o jogador nas costas, em blocos.
	 *
	 * @param alto   o assento, a partir do chão
	 * @param atras  o assento, do meio do galeto para trás
	 * @param pernas quanto as pernas do jogador se abrem, em graus
	 * @param passo  até quantas vezes o andar dele acelera
	 * @param osso   a parte do corpo que balança o assento
	 * @param some   as partes que quem monta não vê em primeira pessoa, porque tapariam a mira
	 * @param abre   as partes que viram para trás (em graus) enquanto há alguém em cima, para não o atravessarem
	 * @param nado   o assento de quem se deita para nadar, {alto, atrás}; null = o mesmo do chão
	 */
	public record Sela(double alto, double atras, float pernas, double passo, String osso, List<String> some, Map<String, Float> abre, double @Nullable [] nado) {}

	/** Do assento até o alto da cabeça de quem está sentado. */
	private static final float ACIMA_DO_ASSENTO = 1.25f;

	private static final Map<String, Braco> BRACO = new HashMap<>();
	private static final Map<String, Sela> SELA = new HashMap<>();
	private static double agilidadeMenor, agilidadeMaior, velocidadeMenor, velocidadeMaior;

	static {
		ler();
	}

	private ColoFichas() {}

	/** Como ele vai no braço (null = é dos grandes). */
	public static Braco braco(String especie) {
		return BRACO.get(especie);
	}

	/** Como se monta nele (null = é dos pequenos). */
	public static Sela sela(String especie) {
		return SELA.get(especie);
	}

	/** Altura que a montaria ocupa no mundo com alguém em cima: assim a cabeça de quem monta nunca entra num bloco. */
	public static float alturaMontado(String especie, float altura) {
		final Sela s = sela(especie);
		return s == null ? altura : Math.max(altura, (float) s.alto() + ACIMA_DO_ASSENTO);
	}

	/** Blocos por segundo com alguém nas costas: quanto mais Agilidade tem a espécie, mais ela corre. */
	public static double velocidade(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return velocidade(e == null ? agilidadeMenor : e.base(Atributo.VELOCIDADE));
	}

	static double velocidade(double agilidade) {
		final double quanto = Math.clamp((agilidade - agilidadeMenor) / (agilidadeMaior - agilidadeMenor), 0, 1);
		return velocidadeMenor + (velocidadeMaior - velocidadeMenor) * quanto;
	}

	private static void ler() {
		try (InputStream in = ColoFichas.class.getResourceAsStream("/galetocraft_dados/colo_e_montaria.json")) {
			if (in == null)
				throw new IllegalStateException("colo_e_montaria.json ausente");
			final JsonObject raiz = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			raiz.getAsJsonObject("braco").entrySet().forEach(e -> {
				final JsonObject o = e.getValue().getAsJsonObject();
				BRACO.put(e.getKey(), new Braco(o.get("altura").getAsFloat(), o.get("lado").getAsFloat(), o.get("cima").getAsFloat(), o.get("frente").getAsFloat()));
			});
			raiz.getAsJsonObject("montaria").entrySet().forEach(e -> {
				final JsonObject o = e.getValue().getAsJsonObject();
				SELA.put(e.getKey(), new Sela(o.get("alto").getAsDouble(), o.get("atras").getAsDouble(), o.get("pernas").getAsFloat(), o.get("passo").getAsDouble(),
						o.has("osso") ? o.get("osso").getAsString() : "corpo",
						o.has("some") ? o.getAsJsonArray("some").asList().stream().map(JsonElement::getAsString).toList() : List.of(),
						o.has("abre") ? o.getAsJsonObject("abre").entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, x -> x.getValue().getAsFloat())) : Map.of(),
						o.has("nado") ? new double[] { o.getAsJsonObject("nado").get("alto").getAsDouble(), o.getAsJsonObject("nado").get("atras").getAsDouble() } : null));
			});
			final JsonObject v = raiz.getAsJsonObject("velocidade");
			final JsonArray agilidade = v.getAsJsonArray("agilidade"), blocos = v.getAsJsonArray("blocos");
			agilidadeMenor = agilidade.get(0).getAsDouble();
			agilidadeMaior = agilidade.get(1).getAsDouble();
			velocidadeMenor = blocos.get(0).getAsDouble();
			velocidadeMaior = blocos.get(1).getAsDouble();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo colo_e_montaria.json", e);
		}
	}
}
