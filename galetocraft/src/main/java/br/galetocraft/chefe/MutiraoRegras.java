package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.rinha.Chefe;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * O Mutirão ({@code galetocraft_dados/mutirao.json}): quem são os seis teimosos e quanto Vigor cada pessoa põe na barra que é de todos. Vale
 * nos dois lados.
 *
 * @param teimosos pela espécie, um de cada elemento
 */
public record MutiraoRegras(int cadaDias, int fica, int longe, float tamanho, int teimosia, int nivelCheio, double doNovato, int torcida, int pessoas, int entreRodas,
		List<Integer> daRoda, int cochilo, Map<String, Teimoso> teimosos) {
	public static final MutiraoRegras N = ler();

	/** @param vigor quantos galetos de Vigor cada pessoa põe na barra, com o time no nível cheio */
	public record Teimoso(String especie, double vigor) {
		/** O desenho que ele dá para o estandarte. */
		public String trofeu() {
			return "mutirao_" + especie;
		}
	}

	private static MutiraoRegras ler() {
		try (InputStream in = MutiraoRegras.class.getResourceAsStream("/galetocraft_dados/mutirao.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Teimoso> l = new LinkedHashMap<>();
			for (JsonElement e : o.getAsJsonArray("teimosos"))
				l.put(e.getAsJsonObject().get("especie").getAsString(), new Teimoso(e.getAsJsonObject().get("especie").getAsString(), e.getAsJsonObject().get("vigor").getAsDouble()));
			return new MutiraoRegras(o.get("a_cada_dias").getAsInt(), o.get("fica_dias").getAsInt(), o.get("longe").getAsInt(), o.get("tamanho").getAsFloat(), o.get("teimosia").getAsInt(),
					o.get("nivel_cheio").getAsInt(), o.get("do_novato").getAsDouble(), o.get("torcida").getAsInt(), o.get("pessoas").getAsInt(),
					o.get("entre_rodas").getAsInt(), o.getAsJsonArray("da_roda").asList().stream().map(JsonElement::getAsInt).toList(), o.get("cochilo").getAsInt(), Collections.unmodifiableMap(l));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo mutirao.json", e);
		}
	}

	/** Quantos galetos de Vigor uma pessoa com o time neste nível põe na barra. É igual para todas: a sorte de uma compensa o azar da outra, e ir junto sempre ajuda. */
	public double vigor(Teimoso t, int nivel) {
		return t.vigor() * (doNovato + (1 - doNovato) * Math.min(1, nivel / (double) nivelCheio));
	}

	/** Qualquer um dos seis, menos o da última vez. */
	public String sortear(RandomSource rnd, String ultimo) {
		final List<String> l = teimosos.keySet().stream().filter(e -> !e.equals(ultimo)).toList();
		return l.get(rnd.nextInt(l.size()));
	}

	public @Nullable Teimoso teimoso(String especie) {
		return teimosos.get(especie);
	}

	/** A barra que é de todos, contada em galetos: cresce com quem chega, e quem vai embora leva o que não usou. */
	public static final class Barra implements Chefe.Poco {
		private double inteiro, tirado;

		/** Chegou mais uma pessoa. */
		public void entra(double galetos) {
			inteiro += galetos;
		}

		/** Alguém foi embora sem usar o que pôs. */
		public void sai(double galetos) {
			inteiro -= Math.max(0, Math.min(inteiro, galetos));
		}

		@Override
		public double resta() {
			return Math.max(0, inteiro - tirado);
		}

		@Override
		public double inteiro() {
			return inteiro;
		}

		@Override
		public void tirar(double galetos) {
			tirado = Math.max(0, tirado + galetos);
		}
	}
}
