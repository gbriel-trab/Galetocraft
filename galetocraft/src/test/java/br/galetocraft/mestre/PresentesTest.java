package br.galetocraft.mestre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.mestre.Presentes.Levados;
import br.galetocraft.mestre.Presentes.Presente;
import br.galetocraft.mestre.Presentes.Tipo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.RandomSource;

/** Os presentes da Noite dos Mestres: um para a Rinha, um para o mato e um para a casa. */
class PresentesTest {
	private static final List<String> TRES = List.of("mare", "faisca", "terreiro");
	private static final RandomSource RND = RandomSource.create(11);

	private static Presente doTipo(List<Presente> l, Tipo t) {
		return l.stream().filter(p -> p.tipo() == t).findFirst().orElseThrow();
	}

	@Test
	void cadaVencidoTrazUmECadaUmDeUmTipo() {
		for (int vez = 0; vez < 60; vez++) {
			final List<Presente> l = Presentes.sortear(TRES, new Levados(vez % 3, List.of()), Set.of(), RND);
			assertEquals(3, l.size());
			assertEquals(new HashSet<>(TRES), l.stream().map(Presente::mestre).collect(Collectors.toSet()));
			assertEquals(EnumSet.allOf(Tipo.class), l.stream().map(Presente::tipo).collect(Collectors.toCollection(() -> EnumSet.noneOf(Tipo.class))));
			assertEquals("boneco_" + doTipo(l, Tipo.CASA).mestre(), doTipo(l, Tipo.CASA).item(), "o boneco é de quem o traz");
			assertEquals(1, doTipo(l, Tipo.CASA).quantos());
		}
	}

	@Test
	void naPrimeiraVezAderecoNovoEPenaMestra() {
		final Set<String> saiu = new HashSet<>();
		for (int vez = 0; vez < 200; vez++) {
			final List<Presente> l = Presentes.sortear(TRES, Levados.NENHUM, Set.of("guizo", "matraca"), RND);
			final ItemDeRinha i = ItemDeRinha.de(doTipo(l, Tipo.RINHA).item());
			assertEquals(ItemDeRinha.Uso.ADERECO, i.uso);
			assertEquals(1, doTipo(l, Tipo.RINHA).quantos());
			assertEquals(PenaEspecial.MESTRA.id, doTipo(l, Tipo.MATO).item());
			assertEquals(1, doTipo(l, Tipo.MATO).quantos());
			saiu.add(i.id);
		}
		assertEquals(Set.of("chapeu_de_palha", "lenco_no_pescoco", "botina", "laco_do_ninho"), saiu, "só os que ele não tem");
		final Set<String> todos = Set.of("guizo", "matraca", "chapeu_de_palha", "lenco_no_pescoco", "botina", "laco_do_ninho");
		assertTrue(todos.contains(doTipo(Presentes.sortear(TRES, Levados.NENHUM, todos, RND), Tipo.RINHA).item()), "tem todos: vem um repetido");
	}

	@Test
	void quemNaoEscolheLevaOQueOlhavaOuOBoneco() {
		final List<Presente> l = Presentes.sortear(TRES, Levados.NENHUM, Set.of(), RND);
		assertEquals(Tipo.CASA, Presentes.semEscolher(l, null).tipo());
		for (Presente p : l)
			assertEquals(p, Presentes.semEscolher(l, p));
	}

	@Test
	void depoisMarmitasEPenasEspeciais() {
		final Set<String> marmitas = new HashSet<>(), penas = new HashSet<>();
		for (int vez = 0; vez < 400; vez++) {
			final List<Presente> l = Presentes.sortear(TRES, new Levados(1, List.of()), Set.of(), RND);
			assertEquals(3, doTipo(l, Tipo.RINHA).quantos());
			assertEquals(2, doTipo(l, Tipo.MATO).quantos());
			marmitas.add(doTipo(l, Tipo.RINHA).item());
			penas.add(doTipo(l, Tipo.MATO).item());
		}
		assertEquals(Set.of("angu_reforcado", "pimenta_malagueta", "rapadura"), marmitas);
		assertEquals(PenaEspecial.values().length - 1, penas.size());
		assertTrue(!penas.contains(PenaEspecial.MESTRA.id), "a Mestra, só na primeira");
	}

	@Test
	void oBonecoEDeQuemAindaFalta() {
		final Map<String, Integer> vezes = new HashMap<>();
		for (int vez = 0; vez < 90; vez++)
			vezes.merge(doTipo(Presentes.sortear(TRES, new Levados(2, List.of("mare", "terreiro")), Set.of(), RND), Tipo.CASA).mestre(), 1, Integer::sum);
		assertEquals(Map.of("faisca", 90), vezes, "falta só o do Faísca");
		vezes.clear();
		for (int vez = 0; vez < 90; vez++)
			vezes.merge(doTipo(Presentes.sortear(TRES, new Levados(9, Plumas.MESTRES), Set.of(), RND), Tipo.CASA).mestre(), 1, Integer::sum);
		assertEquals(new HashSet<>(TRES), vezes.keySet(), "com os nove na estante, vem um repetido, para dar de presente");
	}

	@Test
	void aContaDoQueEleLevou() {
		final Levados uma = Levados.NENHUM.mais(new Presente("mare", Tipo.CASA, "boneco_mare", 1));
		assertEquals(new Levados(1, List.of("mare")), uma);
		assertEquals(new Levados(2, List.of("mare")), uma.mais(new Presente("mare", Tipo.CASA, "boneco_mare", 1)), "o repetido não conta duas vezes");
		assertEquals(new Levados(2, List.of("mare")), uma.mais(new Presente("faisca", Tipo.RINHA, "guizo", 1)));
		assertEquals(uma, Levados.CODEC.parse(JsonOps.INSTANCE, Levados.CODEC.encodeStart(JsonOps.INSTANCE, uma).getOrThrow()).getOrThrow());
		assertEquals(Levados.NENHUM, Levados.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow(), "mundo antigo");
	}

	@Test
	void aFalaDoPresenteCabeNoBalao() {
		for (Lingua l : Lingua.values())
			for (List<Presente> trazem : List.of(Presentes.sortear(TRES, Levados.NENHUM, Set.of(), RND), Presentes.sortear(TRES, new Levados(1, List.of()), Set.of(), RND)))
				for (Presente p : trazem) {
					final String item = p.tipo() == Tipo.CASA ? "block.galetocraft." + p.item() : "item.galetocraft." + p.item();
					final String nome = l.textos().get(item), diz = p.tipo() == Tipo.CASA ? Textos.em(l, "noite.presente.boneco") : l.textos().get(item + ".dica");
					assertNotNull(nome, item);
					assertNotNull(diz, "o Mestre sabe dizer o que faz: " + item);
					final String fala = Textos.em(l, "noite.presente.mostra", nome, diz.replace("%%", "%"));
					assertTrue(fala.length() <= 170, fala.length() + ": " + fala);
				}
	}
}
