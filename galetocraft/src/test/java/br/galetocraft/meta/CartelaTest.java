package br.galetocraft.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.meta.MetaDaCartela.Caso;
import br.galetocraft.meta.MetaDaCartela.Quem;
import br.galetocraft.meta.MetaDaCartela.Tipo;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha.Fato;
import br.galetocraft.rinha.EventosRinha.Fim;
import br.galetocraft.rinha.EventosRinha.Resultado;
import br.galetocraft.rinha.XpBando;
import net.minecraft.util.RandomSource;

/** A cartela do terreiro: as linhas, a cartela nova, o que cada Rinha cumpre, o prêmio e o que fica salvo. */
class CartelaTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();

	private static Guardado galeto(String especie, int nivel, int rinhas) {
		final Guardado g = new Guardado(UUID.randomUUID(), especie, Individuo.novo(D.especie(especie), RandomSource.create(3), nivel));
		Guardado r = g;
		for (int i = 0; i < rinhas; i++)
			r = r.comMemoria(r.memoria().comRinha(true));
		return r;
	}

	private static Quem quem(String... bando) {
		return new Quem(Stream.of(bando).map(g -> galeto(g.split(":")[0], Integer.parseInt(g.split(":")[1]), 0)).toList(), false, e -> false);
	}

	private static final Quem SEM_NINGUEM = new Quem(List.of(), false, e -> false), COMECO = quem("pirococo:1"), MEIO = quem("pirococo:14", "taturico:12", "axococo:9"),
			VETERANO = new Quem(quem("pirococo:100", "taturico:100", "frankoco:100", "wukoco:100", "sirenoco:100").bando(), true, e -> true);

	// ---------------------------------------------------------------- as linhas

	@Test
	void oitoLinhas() {
		final Set<Set<Integer>> linhas = new HashSet<>();
		for (int l : Cartela.LINHAS)
			linhas.add(new HashSet<>(IntStream.range(0, 9).filter(i -> (l >> i & 1) == 1).boxed().toList()));
		assertEquals(Set.of(Set.of(0, 1, 2), Set.of(3, 4, 5), Set.of(6, 7, 8), Set.of(0, 3, 6), Set.of(1, 4, 7), Set.of(2, 5, 8), Set.of(0, 4, 8), Set.of(2, 4, 6)), linhas);
	}

	/** Todas as 512 marcações: fecha quando há uma linha inteira, e só então. */
	@Test
	void fechaSoComLinhaInteira() {
		final List<String> nove = Cartela.nova(MEIO, 0, new Random(1)).metas();
		int fechadas = 0;
		for (int feitas = 0; feitas < 512; feitas++) {
			boolean linha = false;
			for (int i = 0; i < 3; i++)
				linha |= tem(feitas, i, i + 3, i + 6) || tem(feitas, i * 3, i * 3 + 1, i * 3 + 2);
			linha |= tem(feitas, 0, 4, 8) || tem(feitas, 2, 4, 6);
			assertEquals(linha, new Cartela(nove, feitas, 0).fechou(), Integer.toBinaryString(feitas));
			fechadas += linha ? 1 : 0;
		}
		assertTrue(fechadas > 100 && fechadas < 400, String.valueOf(fechadas));
	}

	private static boolean tem(int feitas, int... casas) {
		return Arrays.stream(casas).allMatch(c -> (feitas >> c & 1) == 1);
	}

	@Test
	void aLinhaQueFaltaMenos() {
		final List<String> nove = Cartela.nova(MEIO, 0, new Random(1)).metas();
		assertEquals(0, new Cartela(nove, 0, 0).maisPerto(), "sem carimbo, nenhuma");
		assertEquals(0b000_000_111, new Cartela(nove, 0b000_000_011, 0).maisPerto(), "duas de três ganham de uma de três");
		for (int feitas = 1; feitas < 512; feitas++) {
			final Cartela c = new Cartela(nove, feitas, 0);
			final int f = feitas, melhor = Integer.bitCount(c.maisPerto() & feitas);
			assertTrue(Cartela.LINHAS.contains(c.maisPerto()));
			assertTrue(Cartela.LINHAS.stream().allMatch(l -> Integer.bitCount(l & f) <= melhor), Integer.toBinaryString(feitas));
		}
	}

	// ---------------------------------------------------------------- a cartela nova

	@Test
	void todaCartelaNovaDaParaJogar() {
		final Set<String> sairam = new HashSet<>();
		for (Quem q : List.of(SEM_NINGUEM, COMECO, MEIO, VETERANO))
			for (int semente = 0; semente < 5000; semente++) {
				final Cartela c = Cartela.nova(q, 7, new Random(semente));
				final String qual = "semente " + semente + ": " + c.metas();
				assertTrue(c.vale(), qual);
				assertEquals(9, new HashSet<>(c.metas()).size(), "repetida, " + qual);
				assertEquals(0, c.feitas());
				assertEquals(7, c.fechadas());
				final List<MetaDaCartela> nove = c.metas().stream().map(MetaDaCartela::de).toList();
				assertTrue(nove.stream().allMatch(m -> m.cabe(q)), "não dá para cumprir, " + qual);
				assertTrue(nove.stream().anyMatch(MetaDaCartela::elemento), "sem elemento, " + qual);
				final long sozinhas = nove.stream().filter(m -> m.tipo == Tipo.DE_PASSAGEM).count();
				final boolean podeEscolher = cabem(q).stream().filter(m -> m.tipo == Tipo.DE_PROPOSITO).count() >= 4;
				if (podeEscolher)
					assertEquals(CartelaRegras.N.sozinhas(), sozinhas, "das que saem sozinhas, " + qual);
				int faceis = 0;
				for (int l : Cartela.LINHAS) {
					final List<Tipo> t = IntStream.range(0, 9).filter(i -> (l >> i & 1) == 1).mapToObj(i -> nove.get(i).tipo).toList();
					faceis += t.contains(Tipo.PROCURA) ? 0 : 1;
					final long naLinha = t.stream().filter(x -> x == Tipo.DE_PASSAGEM).count();
					assertTrue(naLinha <= (podeEscolher ? 1 : 2), "fecharia sem querer, " + qual);
				}
				assertTrue(faceis >= 3, faceis + " linhas fáceis, " + qual);
				sairam.addAll(c.metas());
			}
		assertEquals(MetaDaCartela.values().length, sairam.size(), "meta que nunca sai");
	}

	@Test
	void aMesmaSementeDaAMesmaCartelaEOutraDaOutra() {
		assertEquals(Cartela.nova(MEIO, 0, new Random(5)), Cartela.nova(MEIO, 0, new Random(5)));
		assertNotEquals(Cartela.nova(MEIO, 0, new Random(5)), Cartela.nova(MEIO, 0, new Random(6)));
	}

	@Test
	void quemNaoTemORecursoNaoRecebeAMeta() {
		final Set<MetaDaCartela> comeco = cabem(COMECO), meio = cabem(MEIO), veterano = cabem(VETERANO);
		for (MetaDaCartela m : List.of(MetaDaCartela.SUPER_EFICAZ, MetaDaCartela.SUPORTE, MetaDaCartela.QUATRO_GOLPES, MetaDaCartela.DOIS, MetaDaCartela.CAIPIRA,
				MetaDaCartela.MENOS_LUTOU, MetaDaCartela.ULTIMO_DE_PE, MetaDaCartela.ESCADA)) {
			assertFalse(comeco.contains(m), m + " no começo");
			assertTrue(veterano.contains(m), m + " para o veterano");
		}
		assertTrue(meio.containsAll(List.of(MetaDaCartela.SUPER_EFICAZ, MetaDaCartela.DOIS, MetaDaCartela.CAIPIRA, MetaDaCartela.MAIS_FORTE, MetaDaCartela.FALTA_NO_LIVRO)));
		assertFalse(veterano.contains(MetaDaCartela.MAIS_FORTE), "ninguém passa do nível 100");
		assertFalse(veterano.contains(MetaDaCartela.FALTA_NO_LIVRO), "já tem todas");
		assertTrue(cabem(quem("salambrasa:20")).contains(MetaDaCartela.PESADO));
		final double leve = D.especie("cocorak").pesoKg();
		final boolean ha = Stream.of("quartzalo", "carangoco", "castoroco", "faiscoco", "taturico").anyMatch(e -> D.especie(e).pesoKg() > leve);
		assertEquals(ha, cabem(quem("cocorak:20")).contains(MetaDaCartela.PESADO), "o Bando mais pesado do mato");
	}

	/** O mato para no 50: para um Bando acima disso, não há a quem vencer. */
	@Test
	void vencerUmMaisForteSoEnquantoOMatoTemUm() {
		assertTrue(cabem(quem("pirococo:49")).contains(MetaDaCartela.MAIS_FORTE));
		assertTrue(cabem(quem("pirococo:80", "taturico:12")).contains(MetaDaCartela.MAIS_FORTE), "basta pôr o mais novo na luta");
		assertFalse(cabem(quem("pirococo:50", "taturico:62")).contains(MetaDaCartela.MAIS_FORTE));
	}

	/** Mundo de outra versão: a cartela nova sai quando o jogador entra, e um erro ali o deixaria de fora. */
	@Test
	void galetoDeEspecieQueSaiuDoJogoNaoAtrapalha() {
		final Guardado sumido = new Guardado(UUID.randomUUID(), "galo_que_saiu", galeto("taturico", 12, 0).individuo());
		final Quem q = new Quem(List.of(sumido, galeto("pirococo", 14, 0)), false, e -> false);
		assertEquals(cabem(quem("pirococo:14")), cabem(q));
		assertTrue(Cartela.nova(q, 0, new Random(1)).vale());
	}

	@Test
	void temporalAoMeioDiaNaoENoite() {
		assertFalse(Cartelas.noite(true, 6000), "escureceu porque troveja");
		assertTrue(Cartelas.noite(true, 24000 * 3 + 18000));
		assertFalse(Cartelas.noite(false, 1000));
	}

	private static Set<MetaDaCartela> cabem(Quem q) {
		final Set<MetaDaCartela> s = EnumSet.noneOf(MetaDaCartela.class);
		Arrays.stream(MetaDaCartela.values()).filter(m -> m.cabe(q)).forEach(s::add);
		return s;
	}

	// ---------------------------------------------------------------- carimbar

	@Test
	void carimbaSoAsQueEstaoNela() {
		final Cartela c = Cartela.nova(MEIO, 2, new Random(9));
		final MetaDaCartela quinta = c.meta(4), fora = Arrays.stream(MetaDaCartela.values()).filter(m -> !c.metas().contains(m.id())).findFirst().orElseThrow();
		assertSame(c, c.carimbar(List.of(fora)));
		final Cartela uma = c.carimbar(List.of(quinta, fora));
		assertEquals(0b000_010_000, uma.feitas());
		assertEquals(2, uma.fechadas());
		assertEquals(c.metas(), uma.metas());
		assertSame(uma, uma.carimbar(List.of(quinta)), "de novo não muda nada");
		assertFalse(uma.fechou());
		assertTrue(uma.carimbar(List.of(c.meta(3), c.meta(5))).fechou());
	}

	// ---------------------------------------------------------------- o que uma Rinha cumpre

	private static Resultado rinha(Desafio d, Fim fim, List<Guardado> lutaram, List<String> deles, int rodadas, Fato... fatos) {
		final List<Especie> adv = deles.stream().map(D::especie).toList();
		return new Resultado(null, d, fim, lutaram, adv, 12, null, rodadas, Set.of(fatos));
	}

	private static Set<MetaDaCartela> cumpridas(Resultado r, List<Guardado> bando) {
		return MetaDaCartela.cumpridas(new Caso(r, true, false, bando, e -> e.equals("taturico")));
	}

	private static Desafio desafio(Desafio.Tipo tipo) {
		return new Desafio(tipo, "Fulano", "Fulano", List.of());
	}

	@Test
	void umaVitoriaComum() {
		final Guardado meu = galeto("taturico", 12, 1);
		assertEquals(EnumSet.of(MetaDaCartela.TERRA, MetaDaCartela.SEM_TROCAR, MetaDaCartela.RAPIDA, MetaDaCartela.DIA, MetaDaCartela.CAIPIRA, MetaDaCartela.MENOS_LUTOU),
				cumpridas(rinha(null, Fim.VITORIA, List.of(meu), List.of("taturico"), 5), List.of(meu)));
	}

	@Test
	void cadaElementoContaOsDoisDeQuemTemDois() {
		final Guardado meu = galeto("pirococo", 12, 1);
		final Set<MetaDaCartela> m = cumpridas(rinha(null, Fim.VITORIA, List.of(meu), List.of("libeloco"), 9), List.of(meu));
		assertTrue(m.containsAll(List.of(MetaDaCartela.AGUA, MetaDaCartela.AR)));
		assertTrue(Stream.of(MetaDaCartela.FOGO, MetaDaCartela.PLANTA, MetaDaCartela.TERRA, MetaDaCartela.ELETRICO).noneMatch(m::contains), m.toString());
		final Set<MetaDaCartela> trio = cumpridas(rinha(desafio(Desafio.Tipo.GALISTA), Fim.VITORIA, List.of(meu), List.of("salambrasa", "espinhoco", "vagalo"), 9), List.of(meu));
		assertTrue(trio.containsAll(List.of(MetaDaCartela.FOGO, MetaDaCartela.PLANTA, MetaDaCartela.ELETRICO, MetaDaCartela.GALISTA)));
	}

	@Test
	void seisRodadasNaoERapida() {
		final Guardado meu = galeto("pirococo", 12, 1);
		assertFalse(cumpridas(rinha(null, Fim.VITORIA, List.of(meu), List.of("taturico"), 6), List.of(meu)).contains(MetaDaCartela.RAPIDA));
	}

	@Test
	void doisEmCampoEQuemMenosLutou() {
		final Guardado veterano = galeto("pirococo", 12, 10), novato = galeto("axococo", 12, 3), parado = galeto("vagalo", 12, 3);
		final List<Guardado> bando = List.of(veterano, novato, parado);
		final Set<MetaDaCartela> soOVeterano = cumpridas(rinha(null, Fim.VITORIA, List.of(veterano), List.of("taturico"), 9), bando);
		assertFalse(soOVeterano.contains(MetaDaCartela.MENOS_LUTOU));
		assertFalse(soOVeterano.contains(MetaDaCartela.DOIS));
		final Set<MetaDaCartela> osDois = cumpridas(rinha(null, Fim.VITORIA, List.of(veterano, novato), List.of("taturico"), 9), bando);
		assertTrue(osDois.containsAll(List.of(MetaDaCartela.MENOS_LUTOU, MetaDaCartela.DOIS, MetaDaCartela.CAIPIRA)), "o novato tinha 2 antes desta; o parado, 3");
		assertFalse(osDois.contains(MetaDaCartela.SEM_TROCAR));
		// empate de antes: quem lutou agora aparece com uma a mais e continua valendo
		final Guardado a = galeto("axococo", 12, 4);
		assertTrue(cumpridas(rinha(null, Fim.VITORIA, List.of(a), List.of("taturico"), 9), List.of(a, parado)).contains(MetaDaCartela.MENOS_LUTOU));
	}

	@Test
	void pesoRaridadeELivro() {
		final Guardado leve = galeto("mariposoco", 12, 1), pesado = galeto("frankoco", 12, 1);
		assertTrue(D.especie("frankoco").pesoKg() > D.especie("mariposoco").pesoKg());
		final Set<MetaDaCartela> v = cumpridas(rinha(null, Fim.VITORIA, List.of(leve), List.of("frankoco"), 9), List.of(leve));
		assertTrue(v.containsAll(List.of(MetaDaCartela.PESADO, MetaDaCartela.RARO, MetaDaCartela.FALTA_NO_LIVRO)));
		final Set<MetaDaCartela> n = cumpridas(rinha(null, Fim.VITORIA, List.of(leve, pesado), List.of("taturico"), 9), List.of(leve, pesado));
		assertTrue(Stream.of(MetaDaCartela.PESADO, MetaDaCartela.RARO, MetaDaCartela.FALTA_NO_LIVRO).noneMatch(n::contains), n.toString());
	}

	@Test
	void aHoraEAsFacanhasDaLuta() {
		final Guardado meu = galeto("pirococo", 12, 1);
		final Resultado r = rinha(null, Fim.VITORIA, List.of(meu), List.of("taturico"), 9, Fato.values());
		final Set<MetaDaCartela> noite = MetaDaCartela.cumpridas(new Caso(r, false, true, List.of(meu), e -> true));
		assertTrue(noite.contains(MetaDaCartela.NOITE));
		assertFalse(noite.contains(MetaDaCartela.DIA));
		assertTrue(noite.containsAll(NA_LUTA));
		assertTrue(noite.containsAll(SO_VENCENDO));
		final Set<MetaDaCartela> nada = cumpridas(rinha(null, Fim.VITORIA, List.of(meu), List.of("taturico"), 9), List.of(meu));
		assertTrue(NA_LUTA.stream().noneMatch(nada::contains) && SO_VENCENDO.stream().noneMatch(nada::contains));
	}

	private static final Set<MetaDaCartela> NA_LUTA = EnumSet.of(MetaDaCartela.CHUVA, MetaDaCartela.SUPORTE, MetaDaCartela.CONCENTRACAO, MetaDaCartela.SUPER_EFICAZ,
			MetaDaCartela.QUATRO_GOLPES, MetaDaCartela.EMBALO, MetaDaCartela.ESTADO);
	private static final Set<MetaDaCartela> SO_VENCENDO = EnumSet.of(MetaDaCartela.FOLGADO, MetaDaCartela.ULTIMO_DE_PE, MetaDaCartela.MAIS_FORTE);

	@Test
	void perderECapturarContamSoOQueSeFezNaLuta() {
		final Guardado meu = galeto("taturico", 12, 1);
		for (Fim fim : List.of(Fim.DERROTA, Fim.CAPTURA))
			assertEquals(NA_LUTA, cumpridas(rinha(null, fim, List.of(meu), List.of("frankoco"), 2, Fato.values()), List.of(meu)), fim.name());
	}

	@Test
	void fugirELargarNaoContamNada() {
		final Guardado meu = galeto("taturico", 12, 1);
		for (Fim fim : List.of(Fim.FUGA, Fim.INTERROMPIDA))
			assertEquals(Set.of(), cumpridas(rinha(null, fim, List.of(meu), List.of("frankoco"), 2, Fato.values()), List.of(meu)), fim.name());
	}

	@Test
	void rinhaSemXpNaoContaMenosAEscadaNaMetaDela() {
		final Guardado meu = galeto("taturico", 12, 1);
		for (Desafio.Tipo tipo : List.of(Desafio.Tipo.ESPANTALHO, Desafio.Tipo.NOITE, Desafio.Tipo.REVANCHE))
			assertEquals(Set.of(), cumpridas(rinha(desafio(tipo).semXp(), Fim.VITORIA, List.of(meu), List.of("frankoco"), 2, Fato.values()), List.of(meu)), tipo.name());
		assertEquals(Set.of(MetaDaCartela.ESCADA),
				cumpridas(rinha(desafio(Desafio.Tipo.ESCADA).semXp(), Fim.VITORIA, List.of(meu), List.of("frankoco"), 2, Fato.values()), List.of(meu)));
		assertEquals(Set.of(), cumpridas(rinha(desafio(Desafio.Tipo.ESCADA).semXp(), Fim.DERROTA, List.of(meu), List.of("frankoco"), 2, Fato.values()), List.of(meu)));
		assertTrue(cumpridas(rinha(desafio(Desafio.Tipo.TREINO), Fim.VITORIA, List.of(meu), List.of("frankoco"), 2, Fato.values()), List.of(meu)).containsAll(NA_LUTA));
	}

	/** Toda meta tem um jeito de ser cumprida: numa Rinha ou por fora dela. */
	@Test
	void nenhumaMetaESemSaida() {
		final Guardado um = galeto("mariposoco", 12, 1), dois = galeto("morcegalo", 12, 1);
		final Set<MetaDaCartela> s = EnumSet.of(MetaDaCartela.CAPTURA, MetaDaCartela.COLO);
		for (Desafio d : new Desafio[] { null, desafio(Desafio.Tipo.GALISTA), desafio(Desafio.Tipo.ESCADA) })
			for (List<Guardado> time : List.of(List.of(um), List.of(um, dois)))
				for (boolean dia : new boolean[] { true, false })
					s.addAll(MetaDaCartela.cumpridas(new Caso(rinha(d, Fim.VITORIA, time, List.of("frankoco", "salambrasa", "libeloco", "espinhoco", "vagalo"), 3, Fato.values()), dia, !dia,
							List.of(um, dois), e -> false)));
		assertEquals(EnumSet.allOf(MetaDaCartela.class), s);
	}

	// ---------------------------------------------------------------- prêmio, desenhos e o que fica salvo

	@Test
	void oPremioEAXpDeVencerUmCaipiraDoMesmoNivel() {
		for (int n : new int[] { 1, 10, 50, 100 })
			assertEquals(XpBando.vitoria(D.especie("taturico"), n, n), XpBando.daCartela(n));
		assertEquals(525, XpBando.daCartela(10));
	}

	@Test
	void cadaMetaTemODesenhoDela() throws Exception {
		final Path pasta = Path.of("src/main/resources/assets/galetocraft/textures/gui/sprites/cartela");
		for (MetaDaCartela m : MetaDaCartela.values())
			assertTrue(Files.exists(pasta.resolve(m.id() + ".png")), "falta o desenho " + m.id());
		for (String peca : List.of("carimbo", "carimbo_azul", "carimbo_verde", "carimbo_dourada", "carimbo_de_festa", "papel", "tachinha", "pilha"))
			assertTrue(Files.exists(pasta.resolve(peca + ".png")), "falta " + peca);
		try (Stream<Path> l = Files.list(pasta)) {
			assertEquals(MetaDaCartela.values().length + 8, l.filter(p -> p.toString().endsWith(".png")).count(), "desenho sobrando");
		}
	}

	@Test
	void aTintaDoCarimboMudaComAsFechadas() {
		final int[] fechadas = { 0, 4, 5, 9, 10, 24, 25, 49, 50, 999 };
		final List<Tinta> tintas = List.of(Tinta.VERMELHA, Tinta.VERMELHA, Tinta.AZUL, Tinta.AZUL, Tinta.VERDE, Tinta.VERDE, Tinta.DOURADA, Tinta.DOURADA, Tinta.DE_FESTA, Tinta.DE_FESTA);
		assertEquals(tintas, IntStream.of(fechadas).mapToObj(Tinta::de).toList());
		assertEquals(Tinta.AZUL, Tinta.de(0).proxima());
		assertNull(Tinta.de(50).proxima());
	}

	@Test
	void salvaELe() {
		final Cartela c = new Cartela(Cartela.nova(MEIO, 3, new Random(4)).metas(), 0b010_000_101, 3);
		final var salvo = Cartela.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow();
		assertEquals(c, Cartela.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow());
	}

	@Test
	void cartelaDeOutraVersaoNaoServeMasGuardaAConta() {
		assertFalse(Cartela.NENHUMA.vale(), "quem vem de um mundo antigo ainda não tem");
		assertEquals(Cartela.NENHUMA, Cartela.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
		final Cartela velha = Cartela.CODEC.parse(JsonOps.INSTANCE,
				JsonParser.parseString("{metas:[fogo,agua,planta,terra,ar,eletrico,dia,noite,sumiu],feitas:7,fechadas:12}")).getOrThrow();
		assertFalse(velha.vale());
		assertEquals(12, velha.fechadas());
		assertNull(MetaDaCartela.de("sumiu"));
	}
}
