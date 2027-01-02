package br.galetocraft.mestre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A Noite dos nove Mestres e o cordel (cartão 23): trios, horas, lugares, falas e versos. */
class NoiteTest {
	private static final NoiteRegras REGRAS = NoiteRegras.get();
	private static final RandomSource RND = RandomSource.create(7);

	private static Especie especie(String id) {
		final Especie e = DadosGaletocraft.get().especie(id);
		assertNotNull(e, id);
		return e;
	}

	@Test
	void cadaMestreTrazTresDiferentesComCoringa() {
		assertEquals(new HashSet<>(NoiteLugar.ORDEM), REGRAS.trios().keySet());
		assertEquals(new HashSet<>(Plumas.MESTRES), new HashSet<>(NoiteLugar.ORDEM), "os nove são os das plumas");
		REGRAS.trios().forEach((mestre, trios) -> {
			assertTrue(trios.size() >= 2, mestre + " não traz sempre o mesmo trio");
			final var dele = Aprendizado.get().mestre(mestre).elementoBase();
			for (List<String> t : trios) {
				assertEquals(3, new HashSet<>(t).size(), mestre + ": três diferentes " + t);
				if (dele == null)
					continue;
				final long do_elemento = t.stream().filter(e -> especie(e).elementos().contains(dele)).count();
				assertEquals(2, do_elemento, mestre + ": dois do elemento dele e um coringa " + t);
			}
		});
	}

	@Test
	void osTriosSaoNoNivelDaNoiteESoUsamGolpesQueElesPodemSaber() {
		assertEquals(50, REGRAS.nivel());
		for (String mestre : NoiteLugar.ORDEM)
			for (Guardado g : REGRAS.trio(mestre, RND))
				assertEquals(50, g.individuo().nivel());
		REGRAS.trios().values().forEach(l -> l.forEach(t -> t.forEach(e -> assertTrue(REGRAS.golpes().containsKey(e), e + " tem golpes escolhidos"))));
		REGRAS.golpes().forEach((id, golpes) -> {
			final Guardado g = REGRAS.galeto(id, RND);
			final List<String> tem = Aprendizado.get().equipados(especie(id).numero(), g.individuo()).stream().map(Golpe::id).toList();
			assertEquals(4, new HashSet<>(golpes).size(), id + ": quatro golpes diferentes");
			assertTrue(tem.containsAll(golpes), id + " sabe todos: pediu " + golpes + ", tem " + tem);
		});
	}

	@Test
	void anoitecerEAmanhecer() {
		assertFalse(REGRAS.escuro(6000));
		assertTrue(REGRAS.escuro(18000));
		assertTrue(REGRAS.escuro(24000 * 5 + REGRAS.chegamDe()));
		assertFalse(REGRAS.escuro(REGRAS.chegamAte()));
		assertEquals(REGRAS.noite(1000), REGRAS.noite(18000), "chamar de dia vale para a noite do mesmo dia");
		assertEquals(REGRAS.noite(18000) + 1, REGRAS.noite(REGRAS.chegamAte()), "de madrugada, já é para a próxima");
		assertEquals(REGRAS.noite(REGRAS.chegamAte()), REGRAS.noite(24000 + 18000));
	}

	/** As nove cadeiras na altura do chão do meio. */
	private static final int REAIS = java.util.stream.IntStream.range(0, 9).map(i -> NoiteLugar.LADEIRA << i * NoiteLugar.BITS).sum();

	@Test
	void ninguemSentaEmCimaDeNinguem() {
		for (float giro = -180; giro < 180; giro += 37) {
			final NoiteLugar l = new NoiteLugar(new BlockPos(10, 64, -5), giro, REAIS, REAIS);
			for (int i = 0; i < Plumas.MESTRES.size(); i++) {
				assertEquals(64, l.cadeira(i).y, 1e-6);
				assertTrue(l.palanque(i).distanceTo(l.meio()) > 7, "o palanque fica fora da arena");
				olha(l.cadeira(i), l.olhaDaCadeira(i), l.meio());
				olha(l.palanque(i), l.olhaDoPalanque(i), l.meio());
				for (int j = 0; j < i; j++) {
					assertTrue(l.cadeira(i).distanceTo(l.cadeira(j)) > 1.6);
					assertTrue(l.palanque(i).distanceTo(l.palanque(j)) > 1.6);
				}
				assertTrue(l.cadeira(i).distanceTo(l.doJogador()) > 4, "a meia-lua fica diante do jogador, não em cima dele");
			}
			assertTrue(l.doJogador().subtract(l.meio()).dot(l.cadeira(NoiteLugar.MEIO).subtract(l.meio())) < 0, "o Mestre do meio fica de frente para o jogador");
		}
	}

	@Test
	void ninguemAssisteDeDentroDoBarranco() {
		final BlockPos centro = new BlockPos(0, 64, 0);
		final Vec3 meio = Vec3.atBottomCenterOf(centro);
		// a 8 blocos do fogo o chão muda: sobe um barranco, desce um buraco ou vira água
		final IntFunction<ToIntFunction<Vec3>> borda = h -> p -> p.distanceTo(meio) > 8 ? h : 0;
		assertNotNull(NoiteLugar.montar(borda.apply(2), centro, 0, 2), "um degrau não atrapalha");
		for (int h : new int[] { 5, -5, 99 })
			assertNull(NoiteLugar.montar(borda.apply(h), centro, 0, 2), "primeiro o chão plano");
		assertNull(NoiteLugar.montar(borda.apply(5), centro, 0, 1), "depois, qualquer lugar sem Mestre dentro da terra");
		assertNotNull(NoiteLugar.montar(borda.apply(-5), centro, 0, 1), "buraco");
		assertNotNull(NoiteLugar.montar(borda.apply(99), centro, 0, 1), "água");
		assertNotNull(NoiteLugar.montar(borda.apply(5), centro, 0, 0), "e por fim o que der");
		assertNull(NoiteLugar.montar(p -> p.distanceTo(meio) > 4 ? 99 : 0, centro, 0, 0), "cadeira na água, nunca");
	}

	private static void olha(Vec3 de, float giro, Vec3 para) {
		final double certo = Math.toDegrees(Math.atan2(-(para.x - de.x), para.z - de.z));
		assertEquals(0, Mth.wrapDegrees(certo - giro), 0.5);
	}

	@Test
	void cadaMestreTemTodasAsFalas() {
		for (Lingua l : Lingua.values())
			for (String m : NoiteLugar.ORDEM)
				for (String f : List.of("desafio", "perde", "ganha", "palpite.1", "palpite.2")) {
					final String chave = "noite." + m + "." + f, texto = Textos.em(l, chave);
					assertFalse(texto.contains(chave), chave);
					assertTrue(texto.length() <= 90, "a fala cabe em três ou quatro linhas do balão: " + texto);
				}
	}

	private static List<NoiteCordel.Luta> lutas(int galetosPorLuta) {
		final List<NoiteCordel.Luta> l = new ArrayList<>();
		for (String m : List.of("mare", "faisca", "terreiro")) {
			final List<Guardado> g = new ArrayList<>();
			for (int i = 0; i < galetosPorLuta; i++)
				g.add(REGRAS.galeto(NoiteTest.QUAIS.get((l.size() * 3 + i) % QUAIS.size()), RND));
			l.add(new NoiteCordel.Luta(m, g, g.get(0).id()));
		}
		return l;
	}

	private static final List<String> QUAIS = List.of("taturico", "axococo", "cocorvolt", "morcegalo", "espinhoco", "quartzalo", "sirenoco", "cabacoco", "libeloco");

	@Test
	void oCordelTemOitoPaginas() {
		assertEquals(8, NoiteCordel.paginas("Ana", 12, lutas(1), RND).size());
		final List<net.minecraft.network.chat.Component> p = NoiteCordel.paginas("Ana", 12, lutas(3), RND);
		assertEquals(8, p.size());
		assertEquals(9, p.get(6).getString().chars().filter(c -> c == '★').count(), "o rol traz os nove que lutaram");
		// com nome de guerra cada um toma duas linhas: numa página só, os últimos ficariam fora do papel
		final List<NoiteCordel.Luta> comNome = lutas(3).stream().map(x -> new NoiteCordel.Luta(x.mestre(),
				x.galetos().stream().map(g -> g.comMemoria(g.memoria().comApelido("Rei do Milho Verde"))).toList(), x.decisivo())).toList();
		final List<String> rol = NoiteCordel.paginas("Ana", 12, comNome, RND).stream().map(net.minecraft.network.chat.Component::getString)
				.filter(x -> x.startsWith("galetocraft.noite.cordel.rol")).toList();
		assertEquals(9, rol.stream().mapToLong(x -> x.chars().filter(c -> c == '★').count()).sum(), "os nove estão no rol");
		for (String x : rol)
			assertTrue(3 + 2 * x.chars().filter(c -> c == '★').count() <= 14, "e cabem na página: " + x);
	}

	@Test
	void oGaletoDaEstrofeEQuemFechouALuta() {
		final List<Guardado> g = List.of(REGRAS.galeto("taturico", RND), REGRAS.galeto("axococo", RND), REGRAS.galeto("morcegalo", RND));
		assertEquals("axococo", new NoiteCordel.Luta("mare", g, g.get(1).id()).heroi().especie());
		assertEquals("morcegalo", new NoiteCordel.Luta("mare", g, UUID.randomUUID()).heroi().especie(), "sem saber, o último que entrou");
	}

	@Test
	void oLivroEDoMinecraftComACapaNossa() throws Exception {
		final var livro = NoiteCordel.fazer(Lingua.PT, "NomeCompridoDe16", 3, lutas(3), RND);
		final var texto = livro.get(DataComponents.WRITTEN_BOOK_CONTENT);
		assertEquals("Cordel de NomeCompridoDe16", texto.title().raw());
		assertEquals("Mestre Terreiro", texto.author());
		assertTrue(NoiteCordel.titulo(Lingua.EN, "NomeCompridoDe16").length() <= 32);
		assertEquals("galetocraft:cordel", livro.get(DataComponents.ITEM_MODEL).toString());
		for (String a : List.of("items/cordel.json", "models/item/cordel.json", "textures/item/cordel.png", "textures/gui/plumas/lugar_noite.png"))
			try (InputStream in = NoiteTest.class.getResourceAsStream("/assets/galetocraft/" + a)) {
				assertNotNull(in, a);
			}
	}

	@Test
	void cadaEstrofeTemSeisVersos() {
		final List<String> chaves = new ArrayList<>(List.of("abertura.1", "abertura.2", "meio.1", "meio.2", "fim.1", "fim.2"));
		NoiteLugar.ORDEM.forEach(m -> chaves.add("luta." + m));
		for (Lingua l : Lingua.values())
			for (String c : chaves) {
				final String[] versos = Textos.em(l, "noite.cordel." + c, "Nome").split("\n");
				assertEquals(6, versos.length, c + " em " + l);
				if (l == Lingua.PT)
					assertEquals(rima(versos[1]), rima(versos[5]), c + ": o segundo e o sexto verso rimam");
			}
	}

	/** Da última vogal em diante, sem acento nem pontuação. */
	private static String rima(String v) {
		final String s = java.text.Normalizer.normalize(v.replaceAll("[^\\p{L}]", "").toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return s.replaceAll("^.*?([aeiou]+[^aeiou]*)$", "$1");
	}
}
