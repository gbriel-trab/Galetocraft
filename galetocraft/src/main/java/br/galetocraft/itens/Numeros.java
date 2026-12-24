package br.galetocraft.itens;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Os números da comida, da marmita e do adereço que o dono pode querer mudar: {@code galetocraft_dados/itens.json}. */
public final class Numeros {
	private static final JsonObject N = ler();
	/** Quantas comidas cabem numa Rinha (nunca duas iguais). */
	public static final int COMIDAS = n("comidas_por_rinha");
	/** Broa: % do Vigor. Caldo: Fôlego. Chá: rodadas sem pegar estado ruim. */
	public static final int BROA_VIGOR = n("broa_vigor"), CALDO_FOLEGO = n("caldo_folego"), CHA_RODADAS = n("cha_rodadas");
	/** Angu: % a mais de Vigor. Pimenta: % no primeiro ataque que acerta. Rapadura: Fôlego por rodada. */
	public static final int ANGU_VIGOR = n("angu_vigor"), PIMENTA_DANO = n("pimenta_dano"), RAPADURA_FOLEGO = n("rapadura_folego");
	/** Chapéu: % no primeiro golpe que ele leva. Matraca: pontos de Torcida. */
	public static final int CHAPEU_DANO = n("chapeu_dano"), MATRACA_TORCIDA = n("matraca_torcida");
	/** Ração de Treino: Têmpera no atributo escolhido. */
	public static final int RACAO_TEMPERA = n("racao_tempera");

	private Numeros() {}

	private static int n(String nome) {
		return N.get(nome).getAsInt();
	}

	private static JsonObject ler() {
		try (InputStream in = Numeros.class.getResourceAsStream("/galetocraft_dados/itens.json")) {
			if (in == null)
				throw new IllegalStateException("itens.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo itens.json", e);
		}
	}
}
