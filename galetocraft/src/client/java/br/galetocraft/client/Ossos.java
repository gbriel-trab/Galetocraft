package br.galetocraft.client;

import java.util.List;
import java.util.Map;

import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import org.jspecify.annotations.Nullable;

/**
 * Onde fica a cabeça de um polvo? Nem todo galeto tem os ossos com os nomes de um galo: o baiacu é quase todo cabeça, a tartaruga tem
 * nadadeiras, o polvo tem oito braços. Aqui cada parte do corpo tem os outros nomes que ela pode ter, na ordem em que se procura.
 */
public final class Ossos {
	private static final Map<String, List<String>> OUTROS = Map.ofEntries(
			Map.entry("cabeca", List.of("volume", "rosto")),
			Map.entry("palpebras", List.of("piscar", "piscar_d", "pisca_d")),
			Map.entry("corpo", List.of("tronco")),
			Map.entry("peito", List.of("volume", "corpo", "tronco")),
			Map.entry("bico", List.of("mandibula", "cabeca", "rosto")),
			Map.entry("asa_d", List.of("braco_d2", "aleta_d", "mao_d")),
			Map.entry("asa_e", List.of("braco_e2", "aleta_e", "mao_e")),
			Map.entry("pe_d", List.of("pata_d", "ponta_d1")),
			Map.entry("pe_e", List.of("pata_e", "ponta_e1")),
			Map.entry("canela_d", List.of("perna_d", "tarso_d", "pata_d", "braco_d1", "fita_d_1", "cauda")),
			Map.entry("cauda", List.of("cauda_0", "cauda_d")));

	private Ossos() {}

	/** O osso desta parte do corpo, com o nome que ela tem neste modelo, ou null se ele não tem nada parecido. */
	public static @Nullable GeoBone de(BakedGeoModel modelo, String parte) {
		return modelo.getBone(nome(modelo, parte)).orElse(null);
	}

	/** Não tem pescoço nem cabeça separada do corpo: o polvo e o baiacu são uma cabeça que nada. */
	public static boolean soCabeca(BakedGeoModel modelo) {
		return modelo.getBone("cabeca").isEmpty();
	}

	/** O nome que esta parte do corpo tem neste modelo; se não tiver nenhum, o próprio nome dela. */
	public static String nome(BakedGeoModel modelo, String parte) {
		if (modelo.getBone(parte).isEmpty())
			for (String outro : OUTROS.getOrDefault(parte, List.of()))
				if (modelo.getBone(outro).isPresent())
					return outro;
		return parte;
	}
}
