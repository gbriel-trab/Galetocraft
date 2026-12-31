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
	/** Broa: % do Vigor. Caldo: Fôlego. Chá: % do Vigor e rodadas sem pegar estado ruim. */
	public static final int BROA_VIGOR = n("broa_vigor"), CALDO_FOLEGO = n("caldo_folego"), CHA_VIGOR = n("cha_vigor"), CHA_RODADAS = n("cha_rodadas");
	/** Angu: % a mais de Vigor. Pimenta: % no primeiro ataque que acerta. Rapadura: Fôlego por rodada. */
	public static final int ANGU_VIGOR = n("angu_vigor"), PIMENTA_DANO = n("pimenta_dano"), RAPADURA_FOLEGO = n("rapadura_folego");
	/** Guizo: ataques que saem na frente. Chapéu: % no primeiro golpe que ele leva. Botina: % de Agilidade. Matraca: a Torcida sobe até aqui. */
	public static final int GUIZO_ATAQUES = n("guizo_ataques"), CHAPEU_DANO = n("chapeu_dano"), BOTINA_AGILIDADE = n("botina_agilidade"),
			MATRACA_TORCIDA = n("matraca_torcida");
	/** Laço do Ninho: % de ataque e defesa, dos dois tipos. */
	public static final int LACO_FORCA = n("laco_forca");
	/** Caneleira: quantas vezes a XP, e % de Agilidade. Cofrinho: quantas vezes os Grãos da vitória. */
	public static final int CANELEIRA_XP = n("caneleira_xp"), CANELEIRA_AGILIDADE = n("caneleira_agilidade"), COFRINHO_GRAOS = n("cofrinho_graos");
	/** Ração de Treino: Têmpera no atributo escolhido. */
	public static final int RACAO_TEMPERA = n("racao_tempera");
	/** Espigas: a XP de cada tamanho. */
	public static final int ESPIGA_PEQUENA = n("espiga_pequena"), ESPIGA_MEDIA = n("espiga_media"), ESPIGA_GRANDE = n("espiga_grande");
	/** Toda Rinha vencida: a chance em cem de uma Espiga Pequena, e os Grãos: tantos, e mais um a cada tantos níveis de quem perdeu. */
	public static final int VITORIA_ESPIGA = n("vitoria_espiga_em_cem"), VITORIA_GRAOS = n("vitoria_graos"), VITORIA_GRAOS_NIVEL = n("vitoria_graos_um_a_cada");
	/** Ímã: até que distância ele puxa. Sela: % a mais na corrida. Bússola: até onde ela sente. */
	public static final int IMA_BLOCOS = n("ima_blocos"), SELA_CORRIDA = n("sela_corrida"), BUSSOLA_BLOCOS = n("bussola_blocos");
	/** Paraquedas: a descida, em blocos por segundo. */
	public static final int PARAQUEDAS_DESCE = n("paraquedas_desce");
	/** Pluma Viva: quantas iguais chamam o evento. */
	public static final int PLUMAS_CHAMAM = n("plumas_chamam");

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
