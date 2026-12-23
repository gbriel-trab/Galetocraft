package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import net.minecraft.util.RandomSource;

/** Busca, filtro e ordem do Plantel. */
class FiltroPlantelTest {
	private static final RandomSource RND = RandomSource.create(30);

	private static EquipeTreinador.Guardado galeto(String especie, int nivel, String apelido, boolean favorito) {
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RND, nivel),
				Memoria.NOVA.comApelido(apelido).comFavorito(favorito));
	}

	private static String nome(EquipeTreinador.Guardado g) {
		return Apelidos.nome(Textos.Lingua.PT, g);
	}

	private static List<String> ver(List<EquipeTreinador.Guardado> plantel, String busca, Elemento elemento) {
		return FiltroPlantel.ver(plantel, busca, elemento, FiltroPlantelTest::nome).stream()
				.map(g -> g.especie() + ":" + g.individuo().nivel()).toList();
	}

	private static final List<EquipeTreinador.Guardado> PLANTEL = List.of(
			galeto("taturico", 12, "", false), galeto("pirococo", 5, "Zé do Ovo", false), galeto("taturico", 40, "", false),
			galeto("axococo", 9, "", true), galeto("taturico", 3, "Pérola", true), galeto("pirococo", 30, "", false));

	@Test
	void favoritoVemPrimeiroEOsIguaisFicamJuntos() {
		assertEquals(List.of("taturico:3", "axococo:9", "pirococo:30", "pirococo:5", "taturico:40", "taturico:12"), ver(PLANTEL, "", null));
	}

	@Test
	void buscaNaoLigaParaAcentoMaiusculaNemOrdemDasPalavras() {
		for (String b : List.of("pirococó", "PIROCOCO", "  piroc ", "PirocoCÓ"))
			assertEquals(List.of("pirococo:30", "pirococo:5"), ver(PLANTEL, b, null), b);
		for (String b : List.of("ze do ovo", "ovo zé", "OVO", "zé piro"))
			assertEquals(List.of("pirococo:5"), ver(PLANTEL, b, null), b);
		assertEquals(List.of("taturico:3"), ver(PLANTEL, "perola", null));
		assertEquals(List.of(), ver(PLANTEL, "wukoco", null));
	}

	@Test
	void filtroPorElementoSomaComABusca() {
		final Elemento fogo = DadosGaletocraft.get().especie("pirococo").elementos().get(0);
		assertEquals(List.of("pirococo:30", "pirococo:5"), ver(PLANTEL, "", fogo));
		assertEquals(List.of("pirococo:5"), ver(PLANTEL, "ze", fogo));
		assertEquals(List.of(), ver(PLANTEL, "taturico", fogo));
		// quem tem dois elementos aparece nos dois
		for (Elemento e : DadosGaletocraft.get().especie("axococo").elementos())
			assertTrue(ver(PLANTEL, "axo", e).contains("axococo:9"));
	}

	@Test
	void trezentosGaletosFiltramNumPiscar() {
		final List<String> especies = List.of("taturico", "pirococo", "axococo", "cocorak", "vagalo");
		final List<EquipeTreinador.Guardado> muitos = IntStream.range(0, 300).mapToObj(i -> galeto(especies.get(i % 5), 1 + i % 60, "", i % 17 == 0)).toList();
		assertEquals(300, ver(muitos, "", null).size());
		final long antes = System.nanoTime();
		for (int i = 0; i < 20; i++)
			assertEquals(60, ver(muitos, "vagaló", null).size());
		assertTrue((System.nanoTime() - antes) / 20 < 20_000_000, "cada letra digitada custa menos de 20 ms com 300 galetos");
		assertFalse(ver(muitos, "", null).get(0).isEmpty());
	}
}
