package br.galetocraft.galista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.vila.DadosDaVila;
import br.galetocraft.vila.PovosDeMentira;
import net.minecraft.util.RandomSource;

/** Quem é o galista e que galetos ele traz: dois, no nível do jogador, quase sempre Caipiras e Raçudos. */
class TimeGalistaTest {
	private static final RandomSource RND = RandomSource.create(21);

	private static List<Guardado> bando(int... niveis) {
		return Arrays.stream(niveis).mapToObj(n -> new Guardado(UUID.randomUUID(), "taturico", Individuo.novo(DadosGaletocraft.get().especie("taturico"), RND, n))).toList();
	}

	private static Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	@Test
	void oNivelEAMediaDosTresPrimeirosDoBando() {
		assertEquals(12, TimeGalista.nivel(bando(12)));
		assertEquals(15, TimeGalista.nivel(bando(10, 20)));
		assertEquals(20, TimeGalista.nivel(bando(10, 20, 30)));
		assertEquals(20, TimeGalista.nivel(bando(10, 20, 30, 90, 90, 90)), "quem está do quarto lugar em diante não luta e não conta");
		assertEquals(11, TimeGalista.nivel(bando(10, 11, 11)), "10,67 arredonda para 11");
		assertEquals(10, TimeGalista.nivel(bando(10, 10, 11)), "10,33 arredonda para 10");
		assertEquals(1, TimeGalista.nivel(List.of()));
	}

	@Test
	void oNivelNuncaPassaDoMaiorGaletoQueConta() {
		for (int i = 0; i < 400; i++) {
			final int a = 1 + RND.nextInt(100), b = 1 + RND.nextInt(100), c = 1 + RND.nextInt(100), n = TimeGalista.nivel(bando(a, b, c));
			assertTrue(n >= Math.min(a, Math.min(b, c)) && n <= Math.max(a, Math.max(b, c)), a + " " + b + " " + c + " deu " + n);
		}
	}

	@Test
	void doisGaletosDiferentesNoNivelDoJogadorESemElementoRepetido() {
		for (int i = 0; i < 400; i++) {
			final List<Guardado> time = TimeGalista.sortear(bando(8, 9, 10), DadosGalista.get(), RND);
			assertEquals(TimeGalista.QUANTOS, time.size());
			assertNotEquals(time.get(0).especie(), time.get(1).especie());
			assertTrue(java.util.Collections.disjoint(especie(time.get(0)).elementos(), especie(time.get(1)).elementos()), "a Rinha curta tem duas caras");
			for (Guardado g : time)
				assertEquals(9, g.individuo().nivel());
		}
	}

	@Test
	void ateONivel25SoCaipiraERacudoEDepoisAsVezesUmCampeao() {
		final Set<String> vistos = new HashSet<>();
		for (int i = 0; i < 600; i++)
			for (Guardado g : TimeGalista.sortear(bando(25, 25, 25), DadosGalista.get(), RND)) {
				vistos.add(g.especie());
				assertTrue(Set.of("Comum", "Raro").contains(especie(g).raridade()), g.especie());
			}
		assertEquals(22, vistos.size(), "todo Caipira e Raçudo tem a sua vez: " + vistos);

		int comCampeao = 0, primeiro = 0;
		for (int i = 0; i < 2000; i++) {
			final List<Guardado> time = TimeGalista.sortear(bando(26, 26, 26), DadosGalista.get(), RND);
			final long campeoes = time.stream().filter(g -> "Épico".equals(especie(g).raridade())).count();
			assertTrue(campeoes <= 1, "no máximo um Campeão");
			assertTrue(time.stream().noneMatch(g -> Set.of("Mítico", "Lendário", "Lendário Original").contains(especie(g).raridade())), "nunca Encantado nem Lenda");
			comCampeao += (int) campeoes;
			primeiro += "Épico".equals(especie(time.get(0)).raridade()) ? 1 : 0;
		}
		assertEquals(DadosGalista.get().chanceCampeao(), comCampeao / 2000.0, 0.05);
		assertTrue(primeiro > 0 && primeiro < comCampeao, "o Campeão nem sempre entra primeiro");
	}

	@Test
	void aGenteDaEstrada() {
		final DadosGalista d = DadosGalista.get();
		assertEquals(12, d.gente().size());
		assertEquals(12, d.gente().stream().map(DadosGalista.Pessoa::nome).distinct().count());
		assertEquals(EnumSet.allOf(Aparencia.class), EnumSet.copyOf(d.gente().stream().map(DadosGalista.Pessoa::aparencia).toList()));
		assertEquals(32, d.perto());
		assertEquals(48, d.longe());
		assertTrue(d.horaMin() >= 0 && d.horaMin() < d.horaMax() && d.horaMax() <= 9500, "de manhã até o meio da tarde");
		for (Aparencia a : Aparencia.values())
			assertTrue(getClass().getResource("/assets/galetocraft/textures/entity/galista/" + a.id() + ".png") != null, a.id());
	}

	@Test
	void metadeDosGalistasVemDeUmPovoDoMundo() {
		final DadosGalista d = DadosGalista.get();
		final List<DadosGalista.Pessoa> vieram = Stream.generate(() -> d.quemVem(PovosDeMentira.povos(3), RND)).limit(2000).toList();
		final List<DadosGalista.Pessoa> doMundo = vieram.stream().filter(p -> !p.cara().isEmpty()).toList();
		assertEquals(200 * DadosDaVila.deFora("estrada"), doMundo.size(), 100);
		assertEquals(Set.of("mentiraa", "mentirab", "mentirac"), doMundo.stream().map(p -> p.cara().split("/")[0]).collect(Collectors.toSet()));
		assertTrue(doMundo.stream().noneMatch(p -> p.cara().endsWith("_8") || p.cara().endsWith("_9")), "criança não viaja sozinha");
		assertTrue(doMundo.stream().allMatch(p -> p.nome().startsWith("El")), "o nome é da terra dele");
		assertEquals(Set.copyOf(d.gente()), vieram.stream().filter(p -> p.cara().isEmpty()).collect(Collectors.toSet()), "na outra metade, os doze de sempre");
		assertTrue(Stream.generate(() -> d.quemVem(List.of(), RND)).limit(100).allMatch(d.gente()::contains), "sem povo nenhum, só eles");
	}
}
