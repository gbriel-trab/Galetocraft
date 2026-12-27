package br.galetocraft.vila.passagem;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Os números da gente de passagem, de galetocraft_dados/passagem.json. O arquivo é escrito à mão: para ela vir mais vezes, noutra
 * hora ou em maior número, é só mudar lá.
 *
 * @param dias      passa alguém um dia em cada tantos
 * @param horaMin   primeira e última hora do dia (ticks) em que alguém chega; {@code horaDeIr}: quando todos vão embora
 * @param intervalo de quantos em quantos ticks o jogo tenta trazer alguém
 * @param perto     distância mínima e máxima de onde a pessoa sai
 * @param semOutro  ninguém mais chegando a esta distância do jogador
 * @param pregao    de quantos em quantos ticks quem vende apregoa, no mínimo e no máximo; {@code ouve}: só com alguém a esta distância
 */
record DadosDaPassagem(int dias, int horaMin, int horaMax, int horaDeIr, int intervalo, int perto, int longe, int semOutro, Faixa pregao, double ouve, Mascate mascate,
		Regatao regatao, Feira feira) {
	record Faixa(int de, int ate) {}

	/** @param galeto a espécie em que ele vem montado; {@code para}: a que distância do jogador ele apeia */
	record Mascate(String galeto, double passo, double para) {}

	record Regatao(double passo, int agua) {}

	/** @param doSino a que distância do sino cada um arma; {@code entre}: o mínimo de uma barraca à outra */
	record Feira(int chama, Faixa feirantes, Faixa doSino, double entre, double passo) {}

	private static DadosDaPassagem dados;

	static DadosDaPassagem get() {
		if (dados == null)
			dados = ler();
		return dados;
	}

	private static Faixa faixa(JsonObject o, String chave) {
		final JsonArray a = o.getAsJsonArray(chave);
		return new Faixa(a.get(0).getAsInt(), a.get(1).getAsInt());
	}

	private static DadosDaPassagem ler() {
		try (InputStream in = DadosDaPassagem.class.getResourceAsStream("/galetocraft_dados/passagem.json")) {
			if (in == null)
				throw new IllegalStateException("passagem.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final JsonObject m = o.getAsJsonObject("mascate"), r = o.getAsJsonObject("regatao"), f = o.getAsJsonObject("feira");
			final Faixa hora = faixa(o, "hora_de_chegar"), distancia = faixa(o, "distancia");
			return new DadosDaPassagem(Math.max(1, o.get("um_dia_em_cada").getAsInt()), hora.de(), hora.ate(), o.get("hora_de_ir").getAsInt(),
					Math.max(1, o.get("tenta_a_cada").getAsInt()), distancia.de(), distancia.ate(), o.get("sem_outro_a").getAsInt(), faixa(o, "pregao_a_cada"),
					o.get("pregao_ouve").getAsDouble(), new Mascate(m.get("galeto").getAsString(), m.get("passo").getAsDouble(), m.get("para_a").getAsDouble()),
					new Regatao(r.get("passo").getAsDouble(), r.get("agua_perto").getAsInt()),
					new Feira(f.get("chama_a").getAsInt(), faixa(f, "feirantes"), faixa(f, "do_sino"), f.get("entre_barracas").getAsDouble(), f.get("passo").getAsDouble()));
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo passagem.json", e);
		}
	}
}
