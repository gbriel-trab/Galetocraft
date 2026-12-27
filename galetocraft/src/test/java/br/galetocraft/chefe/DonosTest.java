package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.DonosRegras.Dono;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.rinha.Mote;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Os seis Donos do Pedaço: quem são, com que lutam e onde moram. */
@ExtendWith(MinecraftLigado.class)
class DonosTest {
	private static final DonosRegras N = DonosRegras.N;

	private static Especie especie(String id) {
		return DadosGaletocraft.get().especie(id);
	}

	/** O elemento do pedaço é o primeiro do Dono: o Vagaló e o Morcegalo têm também Escuridão. */
	@Test
	void umCaipiraDeCadaElementoDeDezEmDezNiveis() {
		final Set<Elemento> elementos = EnumSet.noneOf(Elemento.class);
		int nivel = 50;
		for (Dono d : N.donos().values()) {
			assertTrue(Regras.caipira(especie(d.especie()).raridade()), d.especie());
			assertTrue(elementos.add(especie(d.especie()).elementos().getFirst()), d.especie() + " repete o elemento de outro Dono");
			assertEquals(nivel, d.nivel(), d.especie());
			nivel += 10;
		}
		assertEquals(EnumSet.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR, Elemento.ELETRICO), elementos);
	}

	/** Uma regra diferente em cada pedaço, sempre das que valem para o Bando inteiro. */
	@Test
	void cadaUmTemARegraDele() {
		final List<Mote> motes = N.donos().values().stream().map(Dono::mote).toList();
		assertEquals(motes.size(), new HashSet<>(motes).size());
		for (Dono d : N.donos().values()) {
			assertEquals(3, Mote.quantos(d.mote()), d.especie());
			for (Especie e : DadosGaletocraft.get().especies())
				assertTrue(!d.mote().barra(e, null), d.especie() + " barra " + e.id());
		}
	}

	@Test
	void osGolpesSaoDosQueElesAprendem() {
		for (Dono d : N.donos().values()) {
			assertEquals(4, d.golpes().size(), d.especie());
			sabe(d.especie(), d.nivel(), d.golpes());
			assertTrue(d.golpesDoAjudante().isEmpty() || d.golpesDoAjudante().size() == 4, d.ajudante());
			sabe(d.ajudante(), d.nivel(), d.golpesDoAjudante());
			// e saem com eles, na ordem dos dados
			final List<EquipeTreinador.Guardado> time = d.time(RandomSource.create(7));
			assertEquals(List.of(d.especie(), d.ajudante()), time.stream().map(EquipeTreinador.Guardado::especie).toList());
			time.forEach(g -> assertEquals(d.nivel(), g.individuo().nivel()));
			assertEquals(d.golpes(), time.getFirst().individuo().golpesEscolhidos());
		}
	}

	private static void sabe(String quem, int nivel, List<String> golpes) {
		final int n = especie(quem).numero();
		final Set<String> aprende = Stream.concat(Aprendizado.get().aprendidosAte(n, nivel).stream(), Aprendizado.get().porMestre(n).stream()).map(Aprendizado.Item::id).collect(Collectors.toSet());
		golpes.forEach(g -> assertTrue(aprende.contains(g), quem + " não aprende " + g));
	}

	@Test
	void cadaUmTemNomeTrofeuETextos() {
		final List<String> faltam = new ArrayList<>(), chaves = new ArrayList<>();
		final Set<String> nomes = new HashSet<>();
		for (Dono d : N.donos().values()) {
			assertTrue(nomes.add(d.nome()), d.nome());
			assertTrue(Trofeus.TODOS.contains(d.trofeu()), d.trofeu());
			chaves.addAll(List.of("dono.quer_dizer." + d.especie(), "estandarte.desenho." + d.trofeu(), "estandarte.como." + d.trofeu()));
		}
		assertTrue(Trofeus.TODOS.contains(Donos.TODOS));
		chaves.addAll(List.of("estandarte.desenho." + Donos.TODOS, "estandarte.como." + Donos.TODOS));
		for (Textos.Lingua l : Textos.Lingua.values())
			chaves.stream().filter(c -> !l.textos().containsKey("galetocraft." + c)).forEach(c -> faltam.add(l + " " + c));
		assertEquals(List.of(), faltam);
	}

	/** Os biomas existem, e nenhum Dono fica sem lugar porque os outros chegaram antes. */
	@Test
	void ondeMoram() throws IllegalAccessException {
		final Set<String> existem = new HashSet<>();
		for (Field f : Biomes.class.getFields())
			if (f.get(null) instanceof ResourceKey<?> k)
				existem.add(k.identifier().toString());
		for (Dono d : N.donos().values()) {
			d.biomas().forEach(b -> assertTrue(existem.contains(b), d.especie() + ": " + b));
			assertTrue(d.biomas().size() >= 2, d.especie());
			assertTrue(Set.of("qualquer", "dia", "noite").contains(d.hora()), d.hora());
		}
		assertEquals("noite", N.dono("vagalo").hora());
		assertTrue(N.dono("morcegalo").boca());
		assertEquals(N.dono("vagalo"), N.dono("dono:vagalo"));
		assertTrue(N.longeDoComeco() > N.conheceA(), "ninguém nasce já sabendo de um Dono");
	}
}
