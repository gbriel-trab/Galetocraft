package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

/** O balaio da manhã: que degrau tem cada galeto, a tabela de presentes e a conta de um por dia. */
class BalaioTest {
	private static final List<Elemento> COM_PRESENTE = List.of(Elemento.FOGO, Elemento.AGUA, Elemento.AR, Elemento.PLANTA, Elemento.TERRA, Elemento.ELETRICO,
			Elemento.ESCURIDAO);

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	private static Guardado galeto(String id, int sangue, int semente) {
		final JsonObject o = Individuo.CODEC.encodeStart(JsonOps.INSTANCE, Individuo.novo(especie(id), RandomSource.create(semente), 10)).getOrThrow().getAsJsonObject();
		final JsonArray a = new JsonArray();
		for (int i = 0; i < 6; i++)
			a.add(sangue / 6 + (i < sangue % 6 ? 1 : 0));
		o.add("sangue", a);
		return new Guardado(new UUID(7, semente), id, Individuo.CODEC.parse(JsonOps.INSTANCE, o).getOrThrow());
	}

	private static String nome(ItemStack s) {
		return s.getCount() + " " + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
	}

	@Test
	void aRaridadeDaOPartidaEOSangueSobe() {
		final Map<String, Integer> partida = Map.of("Comum", 1, "Raro", 2, "Épico", 3, "Mítico", 4, "Lendário", 5, "Lendário Original", 5);
		partida.forEach((raridade, degrau) -> {
			assertEquals(degrau, BalaioRegras.degrau(raridade, 6), raridade);
			assertEquals(degrau, BalaioRegras.degrau(raridade, 149), raridade);
			assertEquals(Math.min(5, degrau + 1), BalaioRegras.degrau(raridade, 150), raridade);
			assertEquals(Math.min(5, degrau + 1), BalaioRegras.degrau(raridade, 179), raridade);
			assertEquals(Math.min(5, degrau + 2), BalaioRegras.degrau(raridade, 180), raridade);
			assertEquals(Math.min(5, degrau + 2), BalaioRegras.degrau(raridade, 240), raridade);
		});
	}

	@Test
	void todaEspecieTemARaridadeNaTabela() {
		final Set<Integer> degraus = new HashSet<>();
		for (Especie e : DadosGaletocraft.get().especies()) {
			degraus.add(BalaioRegras.daRaridade(e.raridade()));
			assertFalse(BalaioRegras.porElemento(e, 1).isEmpty(), e.id() + " não traz nada");
		}
		assertEquals(Set.of(1, 2, 3, 4, 5), degraus);
	}

	/** A conta do cartão: uns 17 em 100 nascem com 150 ou mais e uns 2 em 100 com 180 ou mais. */
	@Test
	void quantosNascemComSangueBom() {
		final RandomSource sorte = RandomSource.create(23);
		int bons = 0, otimos = 0;
		final int n = 40000;
		for (int i = 0; i < n; i++) {
			final int s = BalaioRegras.doSangue(BalaioRegras.sangue(Individuo.novo(especie("taturico"), sorte, 5)));
			bons += s >= 1 ? 1 : 0;
			otimos += s >= 2 ? 1 : 0;
		}
		assertEquals(17, 100.0 * bons / n, 1);
		assertEquals(2, 100.0 * otimos / n, 0.5);
	}

	@Test
	void aTabelaEstaCompletaESoTemCoisaPermitida() {
		final List<String> proibidos = List.of("diamond", "emerald", "netherite", "ancient_debris", "elytra", "totem", "enchanted_golden_apple", "nether_star", "egg");
		for (Elemento e : COM_PRESENTE) {
			final Especie dele = DadosGaletocraft.get().especies().iterator().next();
			final Especie so = comElementos(dele, List.of(e));
			final Set<String> vistos = new HashSet<>();
			for (int degrau = 1; degrau <= 5; degrau++) {
				final List<BalaioRegras.Opcao> l = BalaioRegras.porElemento(so, degrau).get(0);
				assertTrue(degrau == 1 ? !l.isEmpty() : l.size() >= 2 && l.size() <= 3, e + " " + degrau + ": " + l.size() + " presentes");
				for (BalaioRegras.Opcao o : l) {
					final String nome = nome(o.pilha());
					assertTrue(o.quantos() > 0 && o.quantos() <= o.pilha().getMaxStackSize(), nome);
					assertTrue(proibidos.stream().noneMatch(nome::contains), nome);
					assertTrue(vistos.add(nome), nome + " aparece em dois degraus de " + e);
				}
			}
		}
	}

	/** O mesmo item num degrau mais alto vem sempre em quantidade maior: subir nunca é pior. */
	@Test
	void subirDeDegrauNuncaDaMenosDoMesmo() {
		for (Elemento e : COM_PRESENTE) {
			final Especie so = comElementos(DadosGaletocraft.get().especies().iterator().next(), List.of(e));
			final Map<Object, Integer> antes = new java.util.HashMap<>();
			for (int degrau = 1; degrau <= 5; degrau++)
				for (BalaioRegras.Opcao o : BalaioRegras.porElemento(so, degrau).get(0)) {
					final Integer a = antes.put(o.item(), o.quantos());
					assertTrue(a == null || o.quantos() > a, e + " degrau " + degrau + ": " + nome(o.pilha()));
				}
		}
	}

	private static Especie comElementos(Especie e, List<Elemento> elementos) {
		return new Especie(e.numero(), e.id(), e.nome(), e.raridade(), elementos, e.atributosNivel50(), e.pesoKg(), e.passivaId(), e.passiva(), e.alaPrincipal(), e.alaSecundaria(),
				e.probabilidadeMacho(), e.passivaDescricao(), e.habito(), e.formaAdulta());
	}

	/** O exemplo do cartão no degrau 1, e quem tem dois elementos traz ora de um, ora de outro. */
	@Test
	void oElementoDizOQueVem() {
		final Map<Elemento, Set<String>> primeiro = Map.of(Elemento.FOGO, Set.of("1 coal"), Elemento.AGUA, Set.of("1 cod", "1 salmon"), Elemento.AR, Set.of("1 feather"),
				Elemento.TERRA, Set.of("1 leather"), Elemento.ELETRICO, Set.of("1 copper_ingot"), Elemento.ESCURIDAO, Set.of("1 ink_sac", "1 flint"));
		primeiro.forEach((e, itens) -> assertEquals(itens, sorteados(comElementos(especie("taturico"), List.of(e)), galeto("taturico", 100, 1).individuo())));
		assertTrue(sorteados(comElementos(especie("taturico"), List.of(Elemento.PLANTA)), galeto("taturico", 100, 1).individuo()).stream().allMatch(s -> s.endsWith("_sapling")));
		assertEquals(Set.of("1 leather", "1 copper_ingot"), sorteados(especie("quartzalo"), galeto("quartzalo", 100, 2).individuo()));
		// o Quetzalcocó é Ar e Planta
		assertEquals(Set.of("1 ender_pearl", "1 breeze_rod", "1 golden_apple", "4 golden_carrot"), sorteados(especie("quetzalcoco"), galeto("quetzalcoco", 60, 3).individuo()));
	}

	private static Set<String> sorteados(Especie e, Individuo i) {
		final RandomSource sorte = RandomSource.create(5);
		final Set<String> r = new HashSet<>();
		for (int k = 0; k < 400; k++)
			r.add(nome(BalaioRegras.sortear(e, i, sorte, 0)));
		assertEquals(new HashSet<>(BalaioRegras.possiveis(e, i).stream().map(BalaioTest::nome).toList()), r, "a tela promete exatamente o que o sorteio dá");
		return r;
	}

	// ---------------------------------------------------------------- um por dia

	private final RandomSource sorte = RandomSource.create(9);

	@Test
	void quemSeMudouHojeSoComecaAmanha() {
		final List<Guardado> l = List.of(galeto("taturico", 100, 1), galeto("pirococo", 100, 2));
		Balaio.Conta c = Balaio.Conta.VAZIA.mudou(List.of(), l, 10);
		assertSame(c, c.em(10, l, sorte, 0), "no dia da mudança não acontece nada");
		c = c.em(11, l, sorte, 0);
		assertEquals(2, c.presentes().size());
		assertEquals(List.of(1, 4), c.presentes().stream().map(Balaio.Presente::degrau).toList());
		assertSame(c, c.em(11, l, sorte, 0), "um só por dia");
	}

	@Test
	void naoAcumulaNemEstraga() {
		final List<Guardado> l = List.of(galeto("taturico", 100, 1), galeto("pirococo", 100, 2));
		Balaio.Conta c = Balaio.Conta.VAZIA.mudou(List.of(), l, 1).em(2, l, sorte, 0);
		final List<Balaio.Presente> primeiros = c.presentes();
		for (long dia = 3; dia < 30; dia++)
			c = c.em(dia, l, sorte, 0);
		assertEquals(primeiros, c.presentes(), "o mesmo presente, à espera");
		c = c.semPresentes();
		assertTrue(c.em(29, l, sorte, 0).presentes().isEmpty(), "pegou hoje: o próximo só amanhã");
		assertEquals(2, c.em(30, l, sorte, 0).presentes().size());
		assertEquals(2, c.em(90, l, sorte, 0).presentes().size(), "dias fora valem um presente só");
	}

	@Test
	void sairEVoltarNaoRendeOutro() {
		final Guardado a = galeto("taturico", 100, 1), b = galeto("pirococo", 100, 2);
		Balaio.Conta c = Balaio.Conta.VAZIA.mudou(List.of(), List.of(a, b), 1).em(2, List.of(a, b), sorte, 0).semPresentes();
		c = c.mudou(List.of(a, b), List.of(b), 2).mudou(List.of(b), List.of(a, b), 2);
		assertTrue(c.em(2, List.of(a, b), sorte, 0).presentes().isEmpty());
		assertEquals(2, c.em(3, List.of(a, b), sorte, 0).presentes().size());
		// saiu com o presente à espera: o presente fica, e na volta ele não põe outro em cima
		c = c.em(3, List.of(a, b), sorte, 0).mudou(List.of(a, b), List.of(b), 3);
		assertEquals(2, c.presentes().size());
		assertEquals(2, c.mudou(List.of(b), List.of(a, b), 4).em(5, List.of(a, b), sorte, 0).presentes().size());
	}

	/** Poleiro da versão 0.2.0: tem moradores e nenhuma conta. Eles moram ali há tempo: já deixam o primeiro. */
	@Test
	void poleiroDeAntesDoBalaioComecaNaHora() {
		final List<Guardado> l = List.of(galeto("taturico", 100, 1));
		assertEquals(1, Balaio.Conta.VAZIA.em(40, l, sorte, 0).presentes().size());
	}

	@Test
	void comDezMoradoresAFraseContaSoOsMelhores() {
		final List<Guardado> l = new ArrayList<>(IntStream.range(0, 9).mapToObj(i -> galeto("taturico", 100, i)).toList());
		l.add(galeto("quetzalcoco", 100, 50));
		final List<Balaio.Presente> p = Balaio.Conta.VAZIA.em(1, l, sorte, 0).presentes();
		assertEquals(10, p.size());
		final List<String> frase = naFrase(p);
		assertEquals(4, frase.size(), "três presentes e quantos mais: " + frase);
		assertTrue(frase.get(0).startsWith("Quetzalcoc"), "o melhor vem primeiro: " + frase);
		assertEquals("7", frase.get(3));
		assertEquals(4, naFrase(p.subList(0, 4)).size());
		assertTrue(naFrase(p.subList(0, 4)).stream().allMatch(n -> n.startsWith("Taturic")), "com quatro, todos aparecem");
	}

	/** De quem é cada pedaço da frase, e no fim quantos ficaram de fora. */
	private static List<String> naFrase(List<Balaio.Presente> p) {
		final Component lista = (Component) ((TranslatableContents) Balaio.frase(p).getContents()).getArgs()[0];
		return lista.getSiblings().stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
				.map(c -> c.getArgs()[c.getArgs().length - 1]).map(o -> o instanceof Component n ? n.getString() : String.valueOf(o)).toList();
	}
}
