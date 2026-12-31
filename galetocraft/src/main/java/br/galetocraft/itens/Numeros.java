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
	/** Cantil: abaixo de tantos % do Vigor ele bebe, e recupera tantos %. Chifre de Banquete e Cuia: % do Vigor que volta. */
	public static final int CANTIL_ABAIXO = n("cantil_abaixo_de"), CANTIL_VIGOR = n("cantil_vigor"), CHIFRE_VIGOR = n("chifre_vigor"), CUIA_VIGOR = n("cuia_vigor");
	/** Taiko: de cada tantos ataques, o último causa tantos % a mais. */
	public static final int TAIKO_CADA = n("taiko_de_cada"), TAIKO_DANO = n("taiko_dano");
	/** % no dano que causa (Antolhos, Âncora, Pipa) ou que leva (Poncho). */
	public static final int ANTOLHOS_DANO = n("antolhos_dano"), ANCORA_DANO = n("ancora_dano"), PIPA_DANO = n("pipa_dano"), PONCHO_DANO = n("poncho_dano");
	/** Ampulheta: rodadas do clima. Trevo: quantas vezes a chance. Bombinhas: % do Vigor de quem o derrubou. Gongo: Fôlego do adversário. */
	public static final int AMPULHETA_RODADAS = n("ampulheta_rodadas"), TREVO_VEZES = n("trevo_vezes"), BOMBINHAS_VIGOR = n("bombinhas_vigor"), GONGO_FOLEGO = n("gongo_folego");
	/** Sais e Sopa: % do Vigor de quem está no banco. Quebra-queixo: rodadas grudado. Tinta: % de chance de errar. */
	public static final int SAIS_VIGOR = n("sais_vigor"), SOPA_VIGOR = n("sopa_vigor"), QUEIXO_RODADAS = n("quebra_queixo_rodadas"), TINTA_ERRA = n("tinta_erra");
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
