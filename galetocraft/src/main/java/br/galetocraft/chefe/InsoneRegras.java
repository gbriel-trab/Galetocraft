package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** O galo que não dorme ({@code galetocraft_dados/insone.json}): quando vem, por onde anda e quanto cansaço falta para ele dormir. Vale nos dois lados. */
public record InsoneRegras(String especie, int cadaDias, int noites, int longe, int entreVilas, double vigor, double porPessoa, int teimosia, int torcida, int pessoas, int entreRodas,
		List<Integer> daRoda, double para, int espera, int cantaDe, int cantaAte) {
	public static final InsoneRegras N = ler();
	/** O desenho que ele dá para o estandarte, e o item que vem junto. */
	public static final String TROFEU = "insone", REDE = "rede";

	private static InsoneRegras ler() {
		try (InputStream in = InsoneRegras.class.getResourceAsStream("/galetocraft_dados/insone.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new InsoneRegras(o.get("especie").getAsString(), o.get("a_cada_dias").getAsInt(), o.get("noites").getAsInt(), o.get("longe").getAsInt(), o.get("entre_vilas").getAsInt(),
					o.get("vigor").getAsDouble(), o.get("por_pessoa").getAsDouble(), o.get("teimosia").getAsInt(), o.get("torcida").getAsInt(), o.get("pessoas").getAsInt(), o.get("entre_rodas").getAsInt(),
					o.getAsJsonArray("da_roda").asList().stream().map(JsonElement::getAsInt).toList(), o.get("para").getAsDouble(), o.get("espera").getAsInt(),
					o.getAsJsonArray("canta").get(0).getAsInt(), o.getAsJsonArray("canta").get(1).getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo insone.json", e);
		}
	}

	/** Quanto cansaço é preciso para ele dormir, em galetos de Vigor, com tantas pessoas que já lutaram com ele. */
	public double inteiro(int lutaram) {
		return lutaram > 2 ? Math.max(vigor, porPessoa * lutaram) : vigor;
	}
}
