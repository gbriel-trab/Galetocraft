package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.RandomSource;

/** As caixas numeradas: cada galeto fica no lugar em que a pessoa o deixou, ninguém some e dois não moram no mesmo ninho. */
class CaixasTest {
	private static final RandomSource RND = RandomSource.create(3);

	private static Guardado galeto(int vaga) {
		final Guardado g = new Guardado(UUID.randomUUID(), "taturico", Individuo.novo(DadosGaletocraft.get().especie("taturico"), RND, 5));
		return g.comMemoria(g.memoria().comVaga(vaga));
	}

	private static EquipeTreinador equipe(int noBando, int... vagas) {
		final List<Guardado> b = new ArrayList<>(), r = new ArrayList<>();
		for (int i = 0; i < noBando; i++)
			b.add(galeto(-1));
		for (int v : vagas)
			r.add(galeto(v));
		return new EquipeTreinador(List.copyOf(b), List.copyOf(r), true, true);
	}

	private static List<Integer> vagas(EquipeTreinador eq) {
		return eq.reservas().stream().map(g -> g.memoria().vaga()).toList();
	}

	@Test
	void quemNaoTemLugarGanhaOPrimeiroLivre() {
		assertEquals(List.of(0, 1, 2), vagas(Caixas.arrumar(equipe(1, -1, -1, -1))), "mundo de antes das caixas: na ordem em que estavam");
		assertEquals(List.of(1, 0, 35, 2), vagas(Caixas.arrumar(equipe(1, 1, -1, 35, -1))));
		assertEquals(List.of(4, 0), vagas(Caixas.arrumar(equipe(1, 4, 4))), "dois no mesmo lugar: o segundo se muda");
		assertEquals(List.of(0), vagas(Caixas.arrumar(equipe(1, Integer.MAX_VALUE))), "lugar que não existe");
		final EquipeTreinador certa = equipe(2, 5, 3);
		assertSame(certa, Caixas.arrumar(certa), "sem nada a mudar, é a mesma");
	}

	@Test
	void arrumarUmaCaixaNaoMexeNasOutras() {
		final EquipeTreinador eq = equipe(2, 7, 3, 20, 31, 44);
		for (Capas.Ordem o : Capas.Ordem.values()) {
			final EquipeTreinador nova = Capas.ordenar(eq, 0, o);
			assertNotNull(nova);
			assertEquals(List.of(0, 1, 2, 31, 44), vagas(nova).stream().sorted().toList(), o + ": os três desta caixa vão para o começo dela");
			assertEquals(eq.equipe(), nova.equipe(), "o Bando fica como está");
			assertEquals(eq.reservas().stream().map(Guardado::id).toList(), nova.reservas().stream().map(Guardado::id).toList(), "ninguém some");
			assertNull(Capas.ordenar(nova, 0, o), "já em ordem, não há o que fazer");
		}
		assertNull(Capas.ordenar(eq, 9, Capas.Ordem.NUMERO), "caixa vazia");
	}

	@Test
	void nomeDaCaixaLimpo() {
		assertEquals("Iniciais", Capas.limpar("  \u00a7Iniciais\n "));
		assertEquals(Capas.TAMANHO, Capas.limpar("a".repeat(60)).length());
	}

	@Test
	void porTrocarETirar() {
		final EquipeTreinador eq = equipe(2, 0, 1, 40);
		final UUID a = eq.equipe().get(0).id(), b = eq.equipe().get(1).id(), x = eq.reservas().get(0).id(), y = eq.reservas().get(1).id();
		final EquipeTreinador guardou = Caixas.por(eq, b, 77);
		assertEquals(1, guardou.equipe().size());
		assertEquals(77, guardou.achar(b).memoria().vaga());
		assertNull(Caixas.por(guardou, a, 78), "o último do Bando não vai para a Caixa");
		final EquipeTreinador trocou = Caixas.por(guardou, a, 1);
		assertEquals(List.of(y), trocou.equipe().stream().map(Guardado::id).toList(), "num lugar ocupado, os dois trocam: até o último do Bando pode");
		assertEquals(1, trocou.achar(a).memoria().vaga());
		assertEquals(-1, trocou.achar(y).memoria().vaga());
		final EquipeTreinador mudou = Caixas.por(eq, x, 1);
		assertEquals(List.of(1, 0), List.of(mudou.achar(x).memoria().vaga(), mudou.achar(y).memoria().vaga()), "dentro da Caixa também trocam");
		assertEquals(29, Caixas.por(eq, x, 29).achar(x).memoria().vaga());
		assertNull(Caixas.por(eq, x, 0), "no próprio lugar, nada muda");
		assertNull(Caixas.por(eq, x, -1));
		assertNull(Caixas.por(eq, x, Caixas.MINIMO * Caixas.LUGARES));
		assertNull(Caixas.por(eq, UUID.randomUUID(), 3));
		// levar e trazer pelo caminho de sempre: quem entra fica no lugar de quem saiu
		final EquipeTreinador pelaTroca = Caixas.arrumar(eq.trocar(a, eq.reservas().get(2).id()));
		assertEquals(40, pelaTroca.achar(a).memoria().vaga());
	}

	@Test
	void primeiroLivreEQuantasCaixas() {
		final int[] trinta = new int[30];
		for (int i = 0; i < 30; i++)
			trinta[i] = i;
		final EquipeTreinador cheia = equipe(1, trinta);
		assertEquals(30, Caixas.livre(cheia, 0), "a primeira está cheia: o próximo lugar é na segunda");
		assertEquals(150, Caixas.livre(cheia, 5));
		assertEquals(Caixas.MINIMO, Caixas.quantas(cheia));
		assertEquals(52, Caixas.quantas(equipe(1, 50 * 30)), "passou da última: aparece mais uma vazia");
		final int[] todos = new int[1500];
		for (int i = 0; i < todos.length; i++)
			todos[i] = i;
		final EquipeTreinador lotada = equipe(1, todos);
		assertEquals(51, Caixas.quantas(lotada));
		assertEquals(1500, Caixas.livre(lotada, 49));
	}

	/** Mil pedidos ao acaso: ninguém some, ninguém se repete, ninguém mora em cima de outro, e o Bando nunca fica vazio. */
	@Test
	void ninguemSomeNaMudanca() {
		final Random r = new Random(9);
		EquipeTreinador eq = Caixas.arrumar(equipe(5, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1));
		final var todos = new HashSet<>(eq.todos().stream().map(Guardado::id).toList());
		final List<UUID> ids = List.copyOf(todos);
		for (int i = 0; i < 1000; i++) {
			final UUID quem = ids.get(r.nextInt(ids.size())), outro = ids.get(r.nextInt(ids.size()));
			final EquipeTreinador depois = switch (r.nextInt(4)) {
				case 0 -> Caixas.por(eq, quem, r.nextInt(60));
				case 1 -> OrganizarBando.aplicar(eq, new OrganizarBando.Pedido("trocar", quem, outro));
				case 2 -> OrganizarBando.aplicar(eq, new OrganizarBando.Pedido("levar", quem, quem));
				default -> OrganizarBando.aplicar(eq, new OrganizarBando.Pedido("guardar", quem, quem));
			};
			if (depois == null)
				continue;
			eq = Caixas.arrumar(depois);
			assertEquals(todos, new HashSet<>(eq.todos().stream().map(Guardado::id).toList()));
			assertEquals(ids.size(), eq.total());
			assertTrue(!eq.equipe().isEmpty() && eq.equipe().size() <= EquipeTreinador.VAGAS_EQUIPE);
			assertEquals(eq.reservas().size(), new HashSet<>(vagas(eq)).size());
			assertTrue(vagas(eq).stream().allMatch(v -> v >= 0) && eq.equipe().stream().allMatch(g -> g.memoria().vaga() == -1));
		}
	}

	@Test
	void oLugarVaiEVoltaDoArquivo() {
		final EquipeTreinador eq = equipe(1, 77);
		final var salvo = EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, eq).getOrThrow();
		final EquipeTreinador lida = EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow();
		assertEquals(77, lida.reservas().getFirst().memoria().vaga());
		assertNotNull(Caixas.em(lida, 77));
		assertEquals(-1, lida.reservas().getFirst().memoria().trocadoPor("Zeca").vaga(), "trocado com outra pessoa, ele chega sem lugar");
		assertEquals(77, lida.reservas().getFirst().memoria().comRinha(true).comFavorito(true).comNome("Bolinha").comApelido("#teimoso").vaga());
	}
}
