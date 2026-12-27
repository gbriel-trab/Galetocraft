package br.galetocraft.lacos;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Os números dos laços que o dono pode querer mudar: {@code galetocraft_dados/lacos.json}. */
public final class Numeros {
	private static final JsonObject N = ler();
	/** Só golpe simples passa de compadre a compadre: ataque com poder até aqui, apoio com custo até aqui (BALANCEAMENTO.md). */
	public static final int COMPADRE_PODER = n("compadres_poder_ate"), COMPADRE_FOLEGO = n("compadres_folego_ate");
	/** Quantos redutos cabem por pessoa, quantos iguais soltos fazem um e até que distância um do outro. */
	public static final int REDUTOS = n("redutos_por_pessoa"), SOLTOS = n("soltos_para_reduto"), RAIO = n("raio_do_reduto");
	/** Com tantos soltos no reduto vêm dois por dia; com tantos, um deles tem sangue melhor. */
	public static final int REDUTO_DOIS = n("soltos_para_dois_por_dia"), REDUTO_SANGUE = n("soltos_para_sangue_melhor");
	/** Troca: até onde se oferece e se aperta a mão; além de {@link #TROCA_CANCELA}, ela se desfaz. */
	public static final int TROCA_ALCANCE = n("troca_distancia"), TROCA_CANCELA = n("troca_cancela_a");
	/** Ticks para o outro aceitar a oferta de trocar, e sem ninguém mexer em nada. */
	static final int ACEITAR = 20 * n("troca_segundos_para_aceitar"), PARADA = 20 * n("troca_segundos_sem_mexer");
	/** Quantos níveis acima do mais forte do Bando já pedem um aviso: os Mestres acompanham o mais forte do Bando. */
	public static final int FORTE_DEMAIS = n("troca_forte_demais");

	private Numeros() {}

	private static int n(String nome) {
		return N.get(nome).getAsInt();
	}

	private static JsonObject ler() {
		try (InputStream in = Numeros.class.getResourceAsStream("/galetocraft_dados/lacos.json")) {
			if (in == null)
				throw new IllegalStateException("lacos.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo lacos.json", e);
		}
	}
}
