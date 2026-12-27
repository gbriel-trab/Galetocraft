package br.galetocraft.meta;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Os números da cartela do terreiro (galetocraft_dados/cartela.json). */
public final class CartelaRegras {
	/**
	 * @param rodadas  até quantas rodadas uma vitória é rápida
	 * @param vigor    a fração do Vigor que é de sobra
	 * @param faceis   quantas das nove metas são fáceis
	 * @param sozinhas quantas das fáceis são das que uma vitória comum cumpre sem pensar
	 */
	public record Numeros(int rodadas, double vigor, int faceis, int sozinhas) {}

	public static final Numeros N = ler();

	private CartelaRegras() {}

	private static Numeros ler() {
		try (InputStream in = CartelaRegras.class.getResourceAsStream("/galetocraft_dados/cartela.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new Numeros(o.get("rodadas_da_rapida").getAsInt(), o.get("vigor_de_sobra").getAsDouble(),
					Math.max(6, Math.min(Cartela.CASAS, o.get("metas_faceis").getAsInt())), Math.max(0, Math.min(4, o.get("metas_que_saem_sozinhas").getAsInt())));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo cartela.json", e);
		}
	}
}
