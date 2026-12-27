package br.galetocraft.galista;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import net.minecraft.util.RandomSource;

/**
 * Os números e a gente do galista de passagem, de galetocraft_dados/galistas.json. O arquivo é escrito à mão: para ele vir
 * mais vezes, noutra hora ou com outro nome, é só mudar lá.
 *
 * @param horaMin  primeira e última hora do dia (ticks) em que ele aparece
 * @param intervalo de quantos em quantos ticks o jogo tenta trazer um, com {@code chance} de conseguir
 * @param perto    distância mínima e máxima de onde ele surge
 * @param raio     sem outro galista a esta distância do jogador
 * @param espera   quanto ele espera a resposta
 * @param nivelCampeao depois deste nível, às vezes um dos galetos dele é Campeão
 * @param gente    os de sempre: metade das vezes vem um deles, e na outra, alguém de um povo do mundo
 */
public record DadosGalista(int horaMin, int horaMax, int intervalo, double chance, int perto, int longe, int raio, int espera,
		int nivelCampeao, double chanceCampeao, List<Pessoa> gente) {
	/**
	 * Um galista: o nome e a cara dele.
	 *
	 * @param cara o desenho de quem é de um povo do mundo ({@link br.galetocraft.vila.Pessoa#cara}); vazia = um dos de sempre, com esta aparência
	 */
	public record Pessoa(String nome, Aparencia aparencia, String cara) {
		public Pessoa(String nome, Aparencia aparencia) {
			this(nome, aparencia, "");
		}
	}

	private static DadosGalista dados;

	public static DadosGalista get() {
		if (dados == null)
			dados = ler();
		return dados;
	}

	/** Quem vem desta vez. */
	Pessoa quemVem(List<PovoDoMundo> povos, RandomSource sorte) {
		final br.galetocraft.vila.Pessoa deLonge = Povos.deLonge(povos, Oficio.MORADOR, sorte, new HashSet<>());
		return deLonge == null ? gente.get(sorte.nextInt(gente.size())) : new Pessoa(deLonge.nome().getString(), Aparencia.VAQUEIRO, deLonge.cara());
	}

	private static DadosGalista ler() {
		try (InputStream in = DadosGalista.class.getResourceAsStream("/galetocraft_dados/galistas.json")) {
			if (in == null)
				throw new IllegalStateException("galistas.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final JsonArray hora = o.getAsJsonArray("hora_de_chegar"), distancia = o.getAsJsonArray("distancia");
			final List<Pessoa> gente = new ArrayList<>();
			o.getAsJsonArray("gente").forEach(e -> gente.add(new Pessoa(e.getAsJsonObject().get("nome").getAsString(),
					Aparencia.valueOf(e.getAsJsonObject().get("aparencia").getAsString().toUpperCase(Locale.ROOT)))));
			return new DadosGalista(hora.get(0).getAsInt(), hora.get(1).getAsInt(), Math.max(1, o.get("tenta_a_cada").getAsInt()),
					o.get("chance_por_tentativa").getAsDouble(), distancia.get(0).getAsInt(), distancia.get(1).getAsInt(),
					o.get("sem_outro_galista_a").getAsInt(), o.get("espera_a_resposta").getAsInt(),
					o.get("campeao_depois_do_nivel").getAsInt(), o.get("chance_de_campeao").getAsDouble(), List.copyOf(gente));
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo galistas.json", e);
		}
	}
}
