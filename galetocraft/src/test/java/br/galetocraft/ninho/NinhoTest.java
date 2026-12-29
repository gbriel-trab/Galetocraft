package br.galetocraft.ninho;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;

import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.ninho.NinhoRegras.Recusa;
import br.galetocraft.texto.Textos.Lingua;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** O ninho de choco: quem cruza com quem, o que nasce, o tempo do ovo e o que o filhote herda. */
class NinhoTest {
	private static final RandomSource RND = RandomSource.create(28);
	private static final GlobalPos AQUI = GlobalPos.of(Level.OVERWORLD, new BlockPos(10, 64, -20)), LA = GlobalPos.of(Level.OVERWORLD, new BlockPos(50, 70, 9));

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	private static List<Especie> todas() {
		return StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).toList();
	}

	private static boolean tem(Especie e, Sexo s) {
		return s == Sexo.MACHO ? e.probabilidadeMacho() > 0 : e.probabilidadeMacho() < 1;
	}

	private static Guardado galeto(String id, Sexo sexo, int nivel) {
		for (int i = 0; i < 500; i++) {
			final Individuo ind = Individuo.novo(especie(id), RND, nivel);
			if (ind.sexo() == sexo)
				return new Guardado(UUID.randomUUID(), id, ind);
		}
		throw new AssertionError(id + " não tem " + sexo);
	}

	private static Ovo ovo(String mae, String pai) {
		return Ovo.de(galeto(mae, Sexo.FEMEA, 20), galeto(pai, Sexo.MACHO, 20));
	}

	private static Guardado mae(Ovo o) {
		return o.mae().orElseThrow();
	}

	private static Guardado pai(Ovo o) {
		return o.pai().orElseThrow();
	}

	/** Um só, sem pena dourada, macho ou fêmea como a espécie manda. */
	private static final Segredo UM = new Segredo(List.of(new Segredo.Gema(Sexo.FEMEA, false)));
	private static final Segredo DOIS = new Segredo(List.of(new Segredo.Gema(Sexo.FEMEA, false), new Segredo.Gema(Sexo.MACHO, true)));

	private static Guardado filhote(Ovo o) {
		return NinhoRegras.filhotes(o, UM, 0, RND).getFirst();
	}

	private static int sangue(Guardado g, Atributo a) {
		return g.individuo().sangue(a);
	}

	// ---------------------------------------------------------------- o casal

	@Test
	void soCasalComAlaEmComumFazNinho() {
		int combinam = 0;
		for (Especie a : todas())
			for (Especie b : todas()) {
				assertEquals(NinhoRegras.combinam(a, b), NinhoRegras.combinam(b, a), a.id() + " e " + b.id());
				if (!tem(a, Sexo.FEMEA) || !tem(b, Sexo.MACHO))
					continue;
				final Guardado mae = galeto(a.id(), Sexo.FEMEA, 5), pai = galeto(b.id(), Sexo.MACHO, 5);
				final Recusa r = NinhoRegras.recusa(mae, pai);
				if (Regras.lendario(a.raridade()) || Regras.lendario(b.raridade()))
					assertEquals(Recusa.LENDA, r, a.id() + " e " + b.id());
				else
					assertEquals(NinhoRegras.combinam(a, b) ? null : Recusa.ALA, r, a.id() + " e " + b.id());
				assertEquals(Recusa.SEXO, NinhoRegras.recusa(pai, mae), "trocados");
				if (r == null)
					combinam++;
			}
		assertTrue(combinam > 100, "casais possíveis: " + combinam);
	}

	/** Todo galeto que não é Lenda pode sair de um ovo, na forma em que a família dele começa: quem evolui não nasce adulto. */
	@Test
	void todoGaletoQueNaoELendaPodeNascer() {
		final Set<String> nascem = new HashSet<>();
		for (Especie a : todas())
			for (Especie b : todas())
				if (tem(a, Sexo.FEMEA) && tem(b, Sexo.MACHO) && NinhoRegras.recusa(galeto(a.id(), Sexo.FEMEA, 5), galeto(b.id(), Sexo.MACHO, 5)) == null) {
					final Especie n = NinhoRegras.nasce(a, b);
					assertSame(DadosGaletocraft.get().primeiraFormaDe(b.probabilidadeMacho() >= 1 ? b : a), n);
					nascem.add(n.id());
				}
		for (Especie e : todas())
			assertEquals(!Regras.lendario(e.raridade()) && DadosGaletocraft.get().primeiraFormaDe(e) == e, nascem.contains(e.id()), e.id());
	}

	// ---------------------------------------------------------------- o tempo

	@Test
	void cadaRaridadeTemOSeuTempo() {
		for (Especie e : todas())
			if (NinhoRegras.fazNinho(e))
				assertTrue(NinhoRegras.N.minutos().containsKey(e.raridade()), e.raridade());
		assertEquals(12_000, NinhoRegras.demora(todas().stream().filter(e -> e.raridade().equals("Comum")).findFirst().orElseThrow()));
	}

	@Test
	void oFogoDobraOPassoEONinhoQueSomePara() {
		final Ovo novo = ovo("faiscoco", "cocorak");
		final long todo = NinhoRegras.demora(especie(novo.especie()));
		assertFalse(novo.pronto(Long.MAX_VALUE), "ovo guardado não choca");
		final Ovo frio = novo.noNinho(AQUI, 1000, false);
		assertEquals(todo, frio.restam(1000));
		assertFalse(frio.pronto(1000 + todo - 1));
		assertTrue(frio.pronto(1000 + todo));
		// na metade do caminho, acendem o fogo: o que falta cai pela metade
		final long meio = 1000 + todo / 2;
		final Ovo quente = frio.comCalor(meio, true);
		assertEquals(todo / 4, quente.restam(meio));
		assertTrue(quente.quente());
		assertSame(quente, quente.comCalor(meio + 5, true), "nada mudou: nada se grava");
		// apagam o fogo e volta ao que era
		assertEquals(todo / 2, quente.comCalor(meio, false).restam(meio));
		// quebram o ninho: o que já chocou não se perde, e o tempo para
		final Ovo guardado = quente.semNinho(meio + todo / 8);
		assertEquals(todo / 4, guardado.restam(0));
		assertEquals(todo / 4, guardado.restam(99_999_999));
		final Ovo outra = guardado.noNinho(LA, 5_000_000, false);
		assertEquals(5_000_000 + todo / 4, outra.pronto());
		assertEquals(LA, outra.onde().orElseThrow());
		// pronto continua pronto, com ou sem fogo
		assertSame(outra, outra.comCalor(9_000_000, true));
		assertTrue(outra.semNinho(9_000_000).noNinho(AQUI, 9_100_000, false).pronto(9_100_000));
	}

	// ---------------------------------------------------------------- a herança

	@Test
	void oEscolhidoVemCertoEOsOutrosNuncaSaemAbaixoDoMaisFraco() {
		final Ovo base = ovo("faiscoco", "cocorak");
		for (Atributo a : Atributo.values())
			for (boolean daMae : new boolean[] { true, false }) {
				final Ovo o = base.puxando(a.ordinal(), daMae);
				assertEquals(0, o.faltaEscolher());
				int iguais = 0, vezes = 0;
				for (int i = 0; i < 400; i++) {
					final Guardado f = filhote(o);
					assertEquals(sangue(daMae ? mae(o) : pai(o), a), sangue(f, a));
					assertEquals(1, f.individuo().nivel());
					assertEquals(0, f.individuo().tempera(a));
					assertEquals(o.id(), f.id());
					assertEquals(o.especie(), f.especie());
					for (Atributo b : Atributo.values()) {
						final int s = sangue(f, b);
						assertTrue(s >= NinhoRegras.piso(mae(o), pai(o), b) && s <= Individuo.SANGUE_MAX, b + " " + s);
						if (b != a) {
							vezes++;
							if (s == sangue(mae(o), b) || s == sangue(pai(o), b))
								iguais++;
						}
					}
				}
				assertTrue(iguais / (double) vezes > 0.44, "puxaram a um dos dois: " + iguais / (double) vezes);
			}
	}

	/** Dois pais fortes: ninguém sai com o Sangue de um galeto do mato, e o sorteio ainda pode dar mais do que os dois têm. */
	@Test
	void oPisoNaoTiraOSorteio() {
		final Guardado m = new Guardado(UUID.randomUUID(), "faiscoco", Individuo.doOvo(new int[] { 30, 30, 30, 30, 30, 30 }, Sexo.FEMEA));
		final Guardado p = new Guardado(UUID.randomUUID(), "cocorak", Individuo.doOvo(new int[] { 34, 34, 34, 34, 34, 34 }, Sexo.MACHO));
		final Ovo o = Ovo.de(m, p).puxando(0, false);
		boolean passou = false;
		for (int i = 0; i < 600; i++) {
			final Guardado f = filhote(o);
			for (Atributo a : Atributo.values()) {
				assertTrue(sangue(f, a) >= 30);
				passou |= sangue(f, a) > 34;
			}
		}
		assertTrue(passou, "de vez em quando ele passa dos dois");
	}

	// ---------------------------------------------------------------- a anilha

	@Test
	void aAnilhaDaMaisUmAtributoDeQuemAUsaEVaiParaOPeDoFilhote() {
		for (boolean naMae : new boolean[] { true, false }) {
			final Ovo sem = ovo("faiscoco", "cocorak");
			final Ovo o = Ovo.de(mae(sem), pai(sem), new Anilha.Posta(Anilha.OURO.id, naMae), "");
			assertEquals(2, o.faltaEscolher());
			// do lado de quem a usa podem vir os dois
			final Ovo dois = o.puxando(1, naMae).puxando(4, naMae);
			assertEquals(0, dois.faltaEscolher());
			assertTrue(dois.vemCerto(Atributo.values()[1], naMae) && dois.vemCerto(Atributo.values()[4], naMae));
			// ou um de cada, em qualquer ordem
			for (Ovo misto : List.of(o.puxando(1, naMae).puxando(4, !naMae), o.puxando(4, !naMae).puxando(1, naMae))) {
				assertEquals(0, misto.faltaEscolher());
				assertTrue(misto.vemCerto(Atributo.values()[1], naMae) && misto.vemCerto(Atributo.values()[4], !naMae));
				final Guardado f = filhote(misto);
				assertEquals(sangue(naMae ? mae(o) : pai(o), Atributo.values()[1]), sangue(f, Atributo.values()[1]));
				assertEquals(sangue(naMae ? pai(o) : mae(o), Atributo.values()[4]), sangue(f, Atributo.values()[4]));
				assertEquals("ouro", f.individuo().anilha());
				assertEquals(2, f.linhagem().puxou().size());
			}
			// do lado sem anilha nunca vêm dois, e o mesmo atributo não vem dos dois
			assertEquals(1, o.puxando(2, !naMae).puxando(3, !naMae).certos().size());
			assertEquals(1, o.puxando(2, naMae).puxando(2, !naMae).certos().size());
			assertEquals(1, o.puxando(2, !naMae).puxando(2, naMae).certos().size());
			// tocar de novo tira
			assertEquals(1, dois.puxando(4, naMae).certos().size());
			assertEquals(0, dois.puxando(4, naMae).puxando(1, naMae).certos().size());
		}
		// sem anilha é um só, e trocar é tocar noutro
		final Ovo sem = ovo("faiscoco", "cocorak").puxando(1, true).puxando(4, false);
		assertEquals(List.of(new Linhagem.Puxou(4, false)), sem.certos());
		assertTrue(filhote(sem).individuo().anilha().isEmpty());
	}

	// ---------------------------------------------------------------- o que já está decidido lá dentro

	@Test
	void oSegredoDoOvoESempreOMesmoENaoSaiPelaRede() {
		int gemeos = 0, femeas = 0;
		final Ovo casal = ovo("faiscoco", "cocorak");
		for (int i = 0; i < 4000; i++) {
			final Ovo o = casal.outro();
			final Segredo s = Segredo.de(o, 42);
			assertEquals(s, Segredo.de(o.puxando(3, true).comAviso(), 42), "olhar, escolher ou esperar não muda quem está lá");
			gemeos += s.gemeos() ? 1 : 0;
			femeas += s.gemas().getFirst().sexo() == Sexo.FEMEA ? 1 : 0;
		}
		assertTrue(gemeos > 140 && gemeos < 260, "5 em 100, e foram " + gemeos + " em 4000");
		final double esperadas = 1 - especie("faiscoco").probabilidadeMacho();
		assertTrue(Math.abs(femeas / 4000.0 - esperadas) < 0.05, femeas + " fêmeas em 4000, esperadas " + esperadas);
		boolean mudou = false;
		for (int i = 0; i < 50 && !mudou; i++) {
			final Ovo o = casal.outro();
			mudou = !Segredo.de(o, 1).equals(Segredo.de(o, 2));
		}
		assertTrue(mudou, "sem a semente do mundo não dá para saber");
		assertFalse(Ovo.CODEC.encodeStart(JsonOps.INSTANCE, casal).getOrThrow().toString().contains("gema"));
		// quem só tem machos só dá machos
		for (int i = 0; i < 200; i++)
			assertTrue(Segredo.de(ovo("faiscoco", "garnaparte"), i).gemas().stream().allMatch(g -> g.sexo() == Sexo.MACHO));
	}

	@Test
	void osGemeosTemAMesmaEscolhaEUmSabeDoOutro() {
		final Ovo casal = ovo("faiscoco", "cocorak");
		final Guardado padrinho = galeto("cocorrego", Sexo.MACHO, 60);
		final String golpe = Compadres.ensina(padrinho, NinhoRegras.aluno(casal)).getFirst().id();
		final Ovo o = Ovo.de(mae(casal), pai(casal), new Anilha.Posta("cobre", true), "").puxando(2, true).puxando(5, false).aprendendo(padrinho, golpe);
		final List<Guardado> dois = NinhoRegras.filhotes(o, DOIS, 12, RND);
		assertEquals(2, dois.size());
		final Guardado a = dois.get(0), b = dois.get(1);
		assertEquals(o.id(), a.id());
		assertFalse(a.id().equals(b.id()));
		assertEquals(b.id(), a.linhagem().gemeo().orElseThrow().id());
		assertEquals(a.id(), b.linhagem().gemeo().orElseThrow().id());
		assertEquals(Assinatura.de(b), a.linhagem().gemeo().orElseThrow().quem());
		assertEquals(List.of(Sexo.FEMEA, Sexo.MACHO), dois.stream().map(g -> g.individuo().sexo()).toList());
		assertEquals(List.of(false, true), dois.stream().map(g -> g.individuo().penaDourada()).toList());
		assertEquals(List.of("cobre", ""), dois.stream().map(g -> g.individuo().anilha()).toList(), "o anel é um só");
		for (Guardado g : dois) {
			assertEquals(sangue(mae(o), Atributo.values()[2]), sangue(g, Atributo.values()[2]));
			assertEquals(sangue(pai(o), Atributo.values()[5]), sangue(g, Atributo.values()[5]));
			assertEquals(golpe, g.individuo().golpeDeCompadre());
			assertEquals(12, g.individuo().pressa());
			assertEquals(List.of(mae(o).id(), pai(o).id()), g.linhagem().pais());
		}
	}

	// ---------------------------------------------------------------- o que ele aprende depressa

	@Test
	void eleAprendeEmDobroAteAMetadeDoMaisFracoDosPais() {
		assertEquals(10, NinhoRegras.pressa(20, 45));
		assertEquals(10, NinhoRegras.pressa(45, 21));
		assertEquals(30, NinhoRegras.pressa(100, 100), "nunca passa do 30");
		assertEquals(0, NinhoRegras.pressa(1, 80));
		final Individuo ind = NinhoRegras.filhotes(ovo("faiscoco", "cocorak"), UM, 10, RND).getFirst().individuo(), sem = ind.copia();
		assertEquals(10, ind.pressa());
		sem.trazerDoNinho("", 0);
		ind.ganharXp(100);
		sem.ganharXp(200);
		assertEquals(sem.xp(), ind.xp(), "o dobro");
		// na chegada ao nível 10 o dobro acaba, e o que passa dele conta uma vez só
		ind.ganharXp(DadosGaletocraft.get().xpTotal(20));
		assertTrue(ind.nivel() > 10);
		final long antes = ind.xp();
		assertEquals(0, ind.aMais(500));
		ind.ganharXp(500);
		assertEquals(antes + 500, ind.xp());
	}

	/** Uma leva grande de XP não leva o dobro para além do nível combinado. */
	@Test
	void oDobroParaNoNivelCombinado() {
		final Individuo ind = NinhoRegras.filhotes(ovo("faiscoco", "cocorak"), UM, 10, RND).getFirst().individuo();
		final long ate10 = DadosGaletocraft.get().xpTotal(10);
		ind.ganharXp(ate10); // sozinho já chegaria lá: a metade dele basta, e o resto vale o que vale
		assertTrue(ind.xp() <= ate10 + ate10 / 2 + 2, ind.xp() + " de " + ate10);
	}

	// ---------------------------------------------------------------- o ovo achado, o presente e a família

	@Test
	void oOvoAchadoNaoTemPaisMasTrazUmAtributoForte() {
		for (Especie e : todas()) {
			if (!NinhoRegras.fazNinho(e))
				continue;
			final Ovo o = Ovo.achado(e, "minecraft:taiga");
			assertTrue(o.semPais());
			assertEquals(0, o.faltaEscolher(), "não há a quem puxar");
			for (int i = 0; i < 40; i++) {
				final Guardado f = filhote(o);
				assertTrue(Arrays.stream(Atributo.values()).anyMatch(a -> sangue(f, a) >= 30));
				assertTrue(f.linhagem().doNinho());
				assertEquals("", f.linhagem().mae());
				assertEquals("minecraft:taiga", Linhagem.veioDe(f.linhagem().origem(), Linhagem.ACHADO));
			}
		}
	}

	@Test
	void oOvoDadoGuardaQuemOTeveEEsperaComOTempoParado() {
		final Ovo casal = ovo("faiscoco", "cocorak");
		final long todo = NinhoRegras.demora(especie(casal.especie()));
		final Ovo naMao = casal.noNinho(AQUI, 1000, false).puxando(3, true).naMao(1000 + todo / 4);
		assertEquals(todo - todo / 4, naMao.falta(9_999_999));
		assertEquals(1, naMao.faltaEscolher(), "quem o puser no ninho escolhe a quem ele puxou");
		final Ovo dado = naMao.dadoPor("Zeca").dadoPor("Outro");
		assertEquals("Zeca", dado.presente(), "vale quem o fez, e não quem passou adiante");
		assertEquals("Zeca", filhote(dado.puxando(0, false)).linhagem().presente());
	}

	@Test
	void aFamiliaVemDaMaeOuDoPaiEAPessoaEscolheSeForemDuas() {
		final Ovo sem = ovo("faiscoco", "cocorak");
		final Familia dela = new Familia("#trovoada", 2), dele = new Familia("Serrana", 5);
		final Guardado m = mae(sem).comLinhagem(mae(sem).linhagem().comFamilia(dela)), p = pai(sem).comLinhagem(pai(sem).linhagem().comFamilia(dele));
		assertEquals(Familia.NENHUMA, sem.familia());
		assertEquals(dela, Ovo.de(m, pai(sem)).familia());
		assertEquals(dele, Ovo.de(mae(sem), p).familia());
		assertFalse(Ovo.de(mae(sem), p).duasFamilias());
		final Ovo duas = Ovo.de(m, p);
		assertTrue(duas.duasFamilias());
		assertEquals(dela, duas.familia());
		assertEquals(dele, duas.daFamilia(true).familia());
		assertEquals(dele, filhote(duas.daFamilia(true).puxando(0, true)).linhagem().familia());
		assertEquals("Família Serrana", dele.completo(Lingua.PT));
		for (String pronto : Familia.PRONTOS)
			for (Lingua l : Lingua.values())
				assertFalse(new Familia("#" + pronto, 0).completo(l).contains("#") || new Familia("#" + pronto, 0).completo(l).contains("familia."), pronto);
	}

	/** O que a página do Galetário mostra: os mesmos casais que o ninho aceita, em qualquer dos dois papéis. */
	@Test
	void osCasaisDoGaletarioSaoOsDoNinho() {
		for (Especie a : todas()) {
			final List<Especie> pares = NinhoRegras.pares(a);
			if (!NinhoRegras.fazNinho(a)) {
				assertTrue(pares.isEmpty());
				continue;
			}
			assertFalse(pares.isEmpty(), a.id());
			for (Especie b : todas()) {
				final boolean mae = tem(a, Sexo.FEMEA) && tem(b, Sexo.MACHO) && NinhoRegras.recusa(galeto(a.id(), Sexo.FEMEA, 5), galeto(b.id(), Sexo.MACHO, 5)) == null;
				final boolean pai = tem(a, Sexo.MACHO) && tem(b, Sexo.FEMEA) && NinhoRegras.recusa(galeto(b.id(), Sexo.FEMEA, 5), galeto(a.id(), Sexo.MACHO, 5)) == null;
				assertEquals(mae || pai, pares.contains(b), a.id() + " e " + b.id());
			}
		}
	}

	@Test
	void dePaiDeMaeOuDePadrinhoOPrimeiroGolpeFicaNaVagaDoCompadre() {
		final Ovo base = ovo("faiscoco", "cocorak").puxando(0, true);
		final Guardado aluno = NinhoRegras.aluno(base), padrinho = galeto("cocorrego", Sexo.MACHO, 60).comMemoria(Memoria.NOVA.comApelido("Zeca"));
		for (Guardado quem : List.of(mae(base), pai(base), padrinho)) {
			final List<Aprendizado.Item> pode = Compadres.ensina(quem, aluno);
			assertFalse(pode.isEmpty(), quem.especie());
			final Ovo o = base.aprendendo(quem, pode.getFirst().id());
			assertEquals(quem == padrinho, o.padrinho());
			final Guardado f = filhote(o);
			assertEquals(pode.getFirst().id(), f.individuo().golpeDeCompadre());
			assertEquals(Assinatura.de(quem), f.individuo().quemEnsinou());
			assertEquals(quem == padrinho ? Assinatura.de(padrinho) : "", f.linhagem().padrinho());
			assertTrue(Aprendizado.get().sabe(especie(f.especie()).numero(), f.individuo()).stream().anyMatch(i -> i.id().equals(o.golpe())));
			// mudou de ideia: ninguém ensina
			assertTrue(filhote(o.aprendendo(quem, "")).individuo().golpeDeCompadre().isEmpty());
		}
	}

	/** Quem sai do ovo no nível 1 já tem com que bater, seja de que espécie for. */
	@Test
	void ninguemNasceSemGolpeDeDano() {
		for (Especie e : todas()) {
			final Individuo i = Individuo.doOvo(new int[] { 20, 20, 20, 20, 20, 20 }, Individuo.sortearSexo(e, RND));
			assertTrue(Aprendizado.get().sabe(e.numero(), i).stream().anyMatch(g -> g.poder() != null && g.poder() > 0), e.id());
			if (e.probabilidadeMacho() >= 1)
				assertEquals(Sexo.MACHO, i.sexo());
			if (e.probabilidadeMacho() <= 0)
				assertEquals(Sexo.FEMEA, i.sexo());
		}
	}

	@Test
	void aPenaDouradaCorreNoSangue() {
		final Guardado mae = galeto("faiscoco", Sexo.FEMEA, 20), pai = galeto("cocorak", Sexo.MACHO, 20);
		mae.individuo().definirPenaDourada(true);
		pai.individuo().definirPenaDourada(false);
		final Ovo o = Ovo.de(mae, pai).puxando(0, true);
		int douradas = 0;
		for (int i = 0; i < 4000; i++)
			if (Segredo.de(o.outro(), i).gemas().getFirst().penaDourada())
				douradas++;
		assertTrue(douradas > 300 && douradas < 500, "10 em 100, e saíram " + douradas + " em 4000");
	}

	// ---------------------------------------------------------------- a linhagem

	@Test
	void aArvoreGuardaPaisEAvos() {
		final Guardado avo = galeto("faiscoco", Sexo.FEMEA, 30).comMemoria(Memoria.NOVA.comApelido("Dona")), avoo = galeto("cocorak", Sexo.MACHO, 30);
		final Guardado filha = filhote(Ovo.de(avo, avoo).puxando(3, true));
		assertTrue(filha.linhagem().doNinho());
		assertFalse(filha.linhagem().temAvos());
		assertEquals(Assinatura.de(avo), filha.linhagem().mae());
		assertEquals(Assinatura.de(avoo), filha.linhagem().pai());
		assertEquals(List.of(new Linhagem.Puxou(3, true)), filha.linhagem().puxou());
		assertEquals(List.of(avo.id(), avoo.id()), filha.linhagem().pais());
		final Guardado neto = filhote(Ovo.de(filha, galeto("cocorak", Sexo.MACHO, 9)).puxando(0, false));
		assertTrue(neto.linhagem().temAvos());
		assertEquals(Assinatura.de(avo), neto.linhagem().parente(2));
		assertEquals(Assinatura.de(avoo), neto.linhagem().parente(3));
		assertEquals("", neto.linhagem().parente(4));
		assertEquals("", neto.linhagem().parente(5));
		assertTrue(Assinatura.nome(Lingua.PT, neto.linhagem().parente(2)).contains("Dona"));
		assertTrue(Assinatura.femea(neto.linhagem().parente(2)));
		// quem veio do mato não ganha família nenhuma, e o que não se escreveu não aparece
		assertFalse(Linhagem.DO_MATO.doNinho());
		assertEquals("", Linhagem.DO_MATO.mae());
		assertTrue(Linhagem.DO_MATO.puxou().isEmpty() && Linhagem.DO_MATO.gemeo().isEmpty() && !Linhagem.DO_MATO.familia().tem());
		assertFalse(Guardado.CODEC.encodeStart(JsonOps.INSTANCE, avo).getOrThrow().toString().contains("linhagem"), "galeto do mato não pesa mais no mundo salvo");
		final Guardado volta = Guardado.CODEC.parse(JsonOps.INSTANCE, Guardado.CODEC.encodeStart(JsonOps.INSTANCE, neto).getOrThrow()).getOrThrow();
		assertEquals(neto.linhagem(), volta.linhagem());
		for (Guardado g : List.of(neto.comAgrado(null), neto.comIndividuo(neto.individuo()), neto.comMemoria(Memoria.NOVA)))
			assertEquals(neto.linhagem(), g.linhagem(), "a família não se perde quando outra coisa muda");
	}

	// ---------------------------------------------------------------- o que se guarda

	/** O maior caso: todos os ovos, com pais que também têm família, no limite do que viaja para quem joga. */
	@Test
	void osOvosCabemNoPacoteEVoltamIguais() {
		final String comprido = "Zé Trovão do Alto da Serra Grande";
		final List<Ovo> ovos = new ArrayList<>();
		for (int i = 0; i < NinhoRegras.N.ovos(); i++) {
			Guardado mae = galeto("faiscoco", Sexo.FEMEA, 100).comMemoria(Memoria.NOVA.comApelido(comprido));
			Guardado pai = galeto("cocorak", Sexo.MACHO, 100).comMemoria(Memoria.NOVA.comApelido(comprido));
			final Linhagem cheia = new Linhagem(java.util.Collections.nCopies(6, Assinatura.de(mae)), List.of(mae.id(), pai.id()), Assinatura.de(pai),
					List.of(new Linhagem.Puxou(5, true), new Linhagem.Puxou(4, true)), Optional.of(new Linhagem.Gemeo(mae.id(), Assinatura.de(pai))), "achado|minecraft:windswept_gravelly_hills",
					"NomeCompridoDe16", new Familia("Nome de família bem comprido", 7));
			mae = mae.comLinhagem(cheia);
			pai = pai.comLinhagem(cheia);
			final Guardado padrinho = galeto("cocorrego", Sexo.MACHO, 100).comMemoria(Memoria.NOVA.comApelido(comprido));
			ovos.add(Ovo.de(mae, pai, new Anilha.Posta("cobre", true), "mestre|assombracao").dadoPor("NomeCompridoDe16").noNinho(AQUI, 123_456_789L, true).puxando(5, true).puxando(3, true).aprendendo(padrinho, "um_golpe_de_nome_bem_comprido_mesmo").comAviso());
		}
		final RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		final var rede = ByteBufCodecs.fromCodec(Ovo.CODEC.listOf());
		rede.encode(b, ovos);
		System.out.println("ovos no pacote: " + b.readableBytes() + " bytes");
		assertTrue(b.readableBytes() < 12_000, b.readableBytes() + " bytes: o limite de um dado que viaja é 16.384");
		final List<Ovo> la = rede.decode(b);
		for (int i = 0; i < ovos.size(); i++) {
			final Ovo a = ovos.get(i), v = la.get(i);
			assertEquals(List.of(a.id(), a.especie(), a.tempo(), a.escolha()),
					List.of(v.id(), v.especie(), v.tempo(), v.escolha()));
			assertEquals(List.of(a.anilha(), a.origem(), a.presente(), a.certos()), List.of(v.anilha(), v.origem(), v.presente(), v.certos()));
			assertEquals(mae(a).linhagem(), mae(v).linhagem());
			assertEquals(Arrays.stream(Atributo.values()).map(x -> sangue(pai(a), x)).toList(), Arrays.stream(Atributo.values()).map(x -> sangue(pai(v), x)).toList());
		}
	}

	/** O que a 0.8.0 gravou continua valendo: o ovo com os tempos soltos e a Linhagem de um atributo só. */
	@Test
	void oQueAVersaoAnteriorGravouContinuaValendo() {
		final var ovo = JsonParser.parseString(Ovo.CODEC.encodeStart(JsonOps.INSTANCE, ovo("faiscoco", "cocorak")).getOrThrow().toString()).getAsJsonObject();
		for (String novo : List.of("anilha", "anilha_na_mae", "origem", "presente"))
			assertFalse(ovo.has(novo), "ovo comum não pesa mais no mundo salvo: " + novo);
		ovo.add("onde", GlobalPos.CODEC.encodeStart(JsonOps.INSTANCE, AQUI).getOrThrow());
		ovo.addProperty("falta", 9000);
		ovo.addProperty("pronto", 77_000);
		ovo.addProperty("quente", true);
		ovo.add("escolha", JsonParser.parseString("{\"puxou\":3,\"da_mae\":true}"));
		final Ovo volta = Ovo.CODEC.parse(JsonOps.INSTANCE, ovo).getOrThrow();
		assertEquals(AQUI, volta.onde().orElseThrow());
		assertEquals(77_000, volta.pronto());
		assertTrue(volta.quente() && volta.vemCerto(Atributo.values()[3], true));
		assertEquals(0, volta.faltaEscolher());
		final Guardado g = galeto("taturico", Sexo.MACHO, 7);
		final var antigo = JsonParser.parseString(Guardado.CODEC.encodeStart(JsonOps.INSTANCE, g).getOrThrow().toString()).getAsJsonObject();
		final String m = Assinatura.de(galeto("axococo", Sexo.FEMEA, 9)), p = Assinatura.de(g);
		final var l = new com.google.gson.JsonObject();
		final var arvore = new com.google.gson.JsonArray();
		arvore.add(m);
		arvore.add(p);
		l.add("arvore", arvore);
		l.addProperty("puxou", 2);
		l.addProperty("da_mae", true);
		antigo.add("linhagem", l);
		final Linhagem lida = Guardado.CODEC.parse(JsonOps.INSTANCE, antigo).getOrThrow().linhagem();
		assertEquals(m, lida.mae());
		assertEquals(List.of(new Linhagem.Puxou(2, true)), lida.puxou());
		assertTrue(lida.doNinho() && !lida.familia().tem());
	}

	@Test
	void osDesenhosDoOvoNaCestaExistem() {
		final var cl = NinhoTest.class;
		for (Especie e : todas()) {
			org.junit.jupiter.api.Assertions.assertNotNull(cl.getResource("/assets/galetocraft/models/item/ovo/" + e.id() + ".json"), e.id());
			org.junit.jupiter.api.Assertions.assertNotNull(cl.getResource("/assets/galetocraft/textures/item/ovo/" + e.id() + ".png"), e.id());
		}
		for (Anilha a : Anilha.values()) {
			org.junit.jupiter.api.Assertions.assertNotNull(cl.getResource("/assets/galetocraft/textures/item/anilha_de_" + a.id + ".png"), a.id);
			org.junit.jupiter.api.Assertions.assertNotNull(cl.getResource("/data/galetocraft/recipe/anilha_de_" + a.id + ".json"), a.id);
		}
	}

	/** O ovo de cada espécie tem as cores dela. */
	@Test
	void todaEspecieTemCorDeOvo() throws Exception {
		try (var in = NinhoTest.class.getResourceAsStream("/galetocraft_dados/ovo_cores.json")) {
			final var cores = JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
			for (Especie e : todas()) {
				assertTrue(cores.has(e.id()), e.id());
				assertEquals(2, cores.getAsJsonArray(e.id()).size());
				assertFalse(cores.getAsJsonArray(e.id()).get(0).equals(cores.getAsJsonArray(e.id()).get(1)), e.id());
			}
		}
	}

	/** Os pios vão se juntando até o fim, e só no último minuto. */
	@Test
	void oOvoPiaCadaVezMaisDepressa() {
		assertEquals(0, Pio.intervalo(Pio.COMECA + 1), "antes do último minuto, silêncio");
		assertEquals(0, Pio.intervalo(0), "pronto, silêncio");
		int antes = Integer.MAX_VALUE, pios = 0;
		for (long resta = Pio.COMECA; resta > 0;) {
			final int d = Pio.intervalo(resta);
			assertTrue(d >= Pio.JUNTO && d <= antes, "a " + resta + " do fim: " + d);
			antes = d;
			resta -= d;
			pios++;
		}
		assertTrue(pios >= 10 && pios <= 30, "pios num ovo: " + pios);
	}
}
