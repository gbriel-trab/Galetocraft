package br.galetocraft.ninho;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;

import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador.Guardado;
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

	/** Todo galeto que não é Lenda pode sair de um ovo, e ninguém nasce de sexo que a espécie não tem. */
	@Test
	void todoGaletoQueNaoELendaPodeNascer() {
		final Set<String> nascem = new HashSet<>();
		for (Especie a : todas())
			for (Especie b : todas())
				if (tem(a, Sexo.FEMEA) && tem(b, Sexo.MACHO) && NinhoRegras.recusa(galeto(a.id(), Sexo.FEMEA, 5), galeto(b.id(), Sexo.MACHO, 5)) == null) {
					final Especie n = NinhoRegras.nasce(a, b);
					assertSame(b.probabilidadeMacho() >= 1 ? b : a, n);
					nascem.add(n.id());
				}
		for (Especie e : todas())
			assertEquals(!Regras.lendario(e.raridade()), nascem.contains(e.id()), e.id());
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
	void oEscolhidoVemCertoEOsOutrosPuxamMetadeDasVezes() {
		final Ovo base = ovo("faiscoco", "cocorak");
		for (Atributo a : Atributo.values())
			for (boolean daMae : new boolean[] { true, false }) {
				final Ovo o = base.puxando(a.ordinal(), daMae);
				final int certo = (daMae ? o.mae() : o.pai()).individuo().sangue(a);
				int iguais = 0, vezes = 0;
				for (int i = 0; i < 400; i++) {
					final Guardado f = NinhoRegras.filhote(o, RND);
					assertEquals(certo, f.individuo().sangue(a));
					assertEquals(1, f.individuo().nivel());
					assertEquals(0, f.individuo().tempera(a));
					assertEquals(o.id(), f.id());
					assertEquals(o.especie(), f.especie());
					for (Atributo b : Atributo.values()) {
						final int s = f.individuo().sangue(b);
						assertTrue(s >= Individuo.SANGUE_MIN && s <= Individuo.SANGUE_MAX);
						if (b != a) {
							vezes++;
							if (s == o.mae().individuo().sangue(b) || s == o.pai().individuo().sangue(b))
								iguais++;
						}
					}
				}
				final double parte = iguais / (double) vezes;
				assertTrue(parte > 0.44 && parte < 0.62, "puxaram a um dos dois: " + parte);
			}
	}

	@Test
	void dePaiDeMaeOuDePadrinhoOPrimeiroGolpeFicaNaVagaDoCompadre() {
		final Ovo base = ovo("faiscoco", "cocorak").puxando(0, true);
		final Guardado aluno = NinhoRegras.aluno(base), padrinho = galeto("cocorrego", Sexo.MACHO, 60).comMemoria(Memoria.NOVA.comApelido("Zeca"));
		for (Guardado quem : List.of(base.mae(), base.pai(), padrinho)) {
			final List<Aprendizado.Item> pode = Compadres.ensina(quem, aluno);
			assertFalse(pode.isEmpty(), quem.especie());
			final Ovo o = base.aprendendo(quem, pode.getFirst().id());
			assertEquals(quem == padrinho, o.padrinho());
			final Guardado f = NinhoRegras.filhote(o, RND);
			assertEquals(pode.getFirst().id(), f.individuo().golpeDeCompadre());
			assertEquals(Assinatura.de(quem), f.individuo().quemEnsinou());
			assertEquals(quem == padrinho ? Assinatura.de(padrinho) : "", f.linhagem().padrinho());
			assertTrue(Aprendizado.get().sabe(especie(f.especie()).numero(), f.individuo()).stream().anyMatch(i -> i.id().equals(o.golpe())));
			// mudou de ideia: ninguém ensina
			assertTrue(NinhoRegras.filhote(o.aprendendo(quem, ""), RND).individuo().golpeDeCompadre().isEmpty());
		}
	}

	/** Quem sai do ovo no nível 1 já tem com que bater, seja de que espécie for. */
	@Test
	void ninguemNasceSemGolpeDeDano() {
		for (Especie e : todas()) {
			final Individuo i = Individuo.doOvo(e, new int[] { 20, 20, 20, 20, 20, 20 }, RND);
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
			if (NinhoRegras.filhote(o, RND).individuo().penaDourada())
				douradas++;
		assertTrue(douradas > 300 && douradas < 500, "10 em 100, e saíram " + douradas + " em 4000");
	}

	// ---------------------------------------------------------------- a linhagem

	@Test
	void aArvoreGuardaPaisEAvos() {
		final Guardado avo = galeto("faiscoco", Sexo.FEMEA, 30).comMemoria(Memoria.NOVA.comApelido("Dona")), avoo = galeto("cocorak", Sexo.MACHO, 30);
		Guardado filha = null;
		for (int i = 0; i < 200 && (filha == null || filha.individuo().sexo() != Sexo.FEMEA); i++)
			filha = NinhoRegras.filhote(Ovo.de(avo, avoo).puxando(3, true), RND);
		assertTrue(filha.linhagem().doNinho());
		assertFalse(filha.linhagem().temAvos());
		assertEquals(Assinatura.de(avo), filha.linhagem().mae());
		assertEquals(Assinatura.de(avoo), filha.linhagem().pai());
		assertEquals(Atributo.values()[3], filha.linhagem().atributo());
		assertTrue(filha.linhagem().daMae());
		final Guardado neto = NinhoRegras.filhote(Ovo.de(filha, galeto("cocorak", Sexo.MACHO, 9)).puxando(0, false), RND);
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
		assertNull(Linhagem.DO_MATO.atributo());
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
			final Linhagem cheia = new Linhagem(java.util.Collections.nCopies(6, Assinatura.de(mae)), Assinatura.de(pai), 5, true);
			mae = mae.comLinhagem(cheia);
			pai = pai.comLinhagem(cheia);
			final Guardado padrinho = galeto("cocorrego", Sexo.MACHO, 100).comMemoria(Memoria.NOVA.comApelido(comprido));
			ovos.add(Ovo.de(mae, pai).noNinho(AQUI, 123_456_789L, true).puxando(5, true).aprendendo(padrinho, "um_golpe_de_nome_bem_comprido_mesmo").comAviso());
		}
		final RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		final var rede = ByteBufCodecs.fromCodec(Ovo.CODEC.listOf());
		rede.encode(b, ovos);
		System.out.println("ovos no pacote: " + b.readableBytes() + " bytes");
		assertTrue(b.readableBytes() < 12_000, b.readableBytes() + " bytes: o limite de um dado que viaja é 16.384");
		final List<Ovo> la = rede.decode(b);
		for (int i = 0; i < ovos.size(); i++) {
			final Ovo a = ovos.get(i), v = la.get(i);
			assertEquals(List.of(a.id(), a.especie(), a.onde(), a.falta(), a.pronto(), a.quente(), a.avisado(), a.escolha()),
					List.of(v.id(), v.especie(), v.onde(), v.falta(), v.pronto(), v.quente(), v.avisado(), v.escolha()));
			assertEquals(a.mae().linhagem(), v.mae().linhagem());
			assertEquals(Arrays.stream(Atributo.values()).map(a.pai().individuo()::sangue).toList(), Arrays.stream(Atributo.values()).map(v.pai().individuo()::sangue).toList());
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
}
