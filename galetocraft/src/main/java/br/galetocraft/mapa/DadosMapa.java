package br.galetocraft.mapa;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Os números do mapa, de galetocraft_dados/mapa.json. Distâncias em blocos.
 *
 * @param alcance     até onde um galeto aparece
 * @param andar       daqui para cima ou para baixo, o galeto ganha a setinha
 * @param figuras     no máximo quantos galetos o mapinha desenha
 * @param aCada       de quantos em quantos ticks o servidor olha se os lugares de alguém mudaram
 * @param mestreVisto a esta distância, o jogador fica sabendo do acampamento mesmo sem ter ouvido o berrante
 * @param galistaVisto a esta distância, e com ele à vista, o galista de passagem entra no mapa
 * @param chegou      a esta distância, a pessoa chegou aonde ia
 * @param notas       quantos lugares cada pessoa pode marcar
 */
public record DadosMapa(int alcance, int andar, int figuras, int aCada, int mestreVisto, int galistaVisto, int chegou, int notas) {
	private static DadosMapa dados;

	public static DadosMapa get() {
		if (dados == null)
			dados = ler();
		return dados;
	}

	private static DadosMapa ler() {
		try (InputStream in = DadosMapa.class.getResourceAsStream("/galetocraft_dados/mapa.json")) {
			if (in == null)
				throw new IllegalStateException("mapa.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new DadosMapa(o.get("alcance_dos_galetos").getAsInt(), o.get("outro_andar").getAsInt(), o.get("figuras_no_mapinha").getAsInt(),
					Math.max(1, o.get("lugares_a_cada_ticks").getAsInt()), o.get("mestre_visto_a").getAsInt(), o.get("galista_visto_a").getAsInt(),
					o.get("chegou_a").getAsInt(), o.get("notas").getAsInt());
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo mapa.json", e);
		}
	}
}
