package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Quem são os galetos de cada vila: sempre os mesmos, quase todos Caipiras, e juntos dão conta de todo o serviço. */
@ExtendWith(MinecraftLigado.class)
class GaletosDaVilaTest {
	private static final List<String> TAMANHOS = List.of("sitio", "vila", "cidade");

	private static List<Guardado> largo(String estilo, String tamanho, long semente) {
		final int desenhados = tamanho.equals("sitio") ? 2 : 3;
		return GaletosDaVila.completar(List.of(), semente, desenhados, DadosDaVila.galetos(tamanho, true, desenhados), DadosDaVila.galetos(estilo), true);
	}

	private static List<Guardado> fundos(String estilo, String tamanho, long semente) {
		return GaletosDaVila.completar(List.of(), semente, 2, DadosDaVila.galetos(tamanho, false, 2), DadosDaVila.galetos(estilo), false);
	}

	private static List<Guardado> todos(String estilo, String tamanho, long semente) {
		final List<Guardado> l = new ArrayList<>(largo(estilo, tamanho, semente));
		l.addAll(fundos(estilo, tamanho, semente * 31 + 5));
		return l;
	}

	private static Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	@Test
	void cadaTamanhoTemOSeuTanto() {
		for (String estilo : DadosDaVila.estilos()) {
			assertEquals(5, todos(estilo, "sitio", 9).size(), estilo);
			assertEquals(8, todos(estilo, "vila", 9).size(), estilo);
			assertEquals(14, todos(estilo, "cidade", 9).size(), estilo);
		}
		// no Sertão o terreiro dos fundos tem dois poleiros de um: juntos eles dão o mesmo tanto, ou um a mais
		assertEquals(1, DadosDaVila.galetos("sitio", false, 1));
		assertEquals(2, DadosDaVila.galetos("vila", false, 1));
		assertEquals(3, DadosDaVila.galetos("cidade", false, 1));
	}

	/** O que o jogo fazia antes de as vilas terem mais gente. */
	private static List<Guardado> comoAntes(String estilo, long semente, int quantos) {
		final RandomSource sorte = RandomSource.create(semente);
		final List<String> especies = new ArrayList<>(DadosDaVila.galetos(estilo));
		Util.shuffle(especies, sorte);
		final List<Guardado> l = new ArrayList<>();
		for (int i = 0; i < quantos; i++) {
			final Especie e = DadosGaletocraft.get().especie(especies.get(i % especies.size()));
			l.add(new Guardado(new UUID(sorte.nextLong(), sorte.nextLong()), e.id(), Individuo.novo(e, sorte, sorte.nextIntBetweenInclusive(5, 16))));
		}
		return l;
	}

	@Test
	void quemJaMoravaContinua() {
		for (String estilo : DadosDaVila.estilos())
			for (long semente = 0; semente < 20; semente++) {
				final List<Guardado> antes = comoAntes(estilo, semente, 3), nova = largo(estilo, "cidade", semente),
						velha = GaletosDaVila.completar(antes, semente, 3, 9, DadosDaVila.galetos(estilo), true);
				assertEquals(antes.stream().map(g -> g.id() + g.especie() + g.individuo().nivel()).toList(), nova.stream().limit(3).map(g -> g.id() + g.especie() + g.individuo().nivel()).toList());
				assertEquals(nova.stream().map(Guardado::id).toList(), velha.stream().map(Guardado::id).toList(), "o mundo antigo ganha os mesmos que o novo");
				assertEquals(nova, GaletosDaVila.completar(nova, semente, 3, 9, DadosDaVila.galetos(estilo), true), "completar de novo não muda ninguém");
			}
	}

	@Test
	void quaseTodosSaoCaipirasENenhumELenda() {
		int raros = 0, tudo = 0;
		final Set<String> quais = new HashSet<>();
		for (String estilo : DadosDaVila.estilos())
			for (String tamanho : TAMANHOS)
				for (long semente = 0; semente < 40; semente++) {
					final List<Guardado> l = todos(estilo, tamanho, semente);
					final long r = l.stream().filter(g -> !Regras.caipira(especie(g).raridade())).count();
					raros += r;
					tudo += l.size();
					l.stream().filter(g -> !Regras.caipira(especie(g).raridade())).forEach(g -> quais.add(g.especie()));
					assertTrue(r * 2 <= l.size(), estilo + " " + tamanho + ": metade ou mais não é Caipira: " + l.stream().map(Guardado::especie).toList());
					l.forEach(g -> assertTrue(!Regras.lendario(especie(g).raridade()), g.especie()));
				}
		final double parte = raros / (double) tudo;
		assertTrue(parte > 0.12 && parte < 0.34, "um em cada quatro é raro, mais ou menos: " + parte);
		assertTrue(quais.size() >= 7, "os raros variam de vila para vila: " + quais);
	}

	/** Em toda parte há quem faça fogo ou luz; da vila para cima, também água, horta e carga; na cidade, quase tudo. */
	@Test
	void juntosDaoContaDoServico() {
		final Map<String, Integer> menos = new TreeMap<>();
		for (String estilo : DadosDaVila.estilos())
			for (String tamanho : TAMANHOS)
				for (long semente = 0; semente < 40; semente++) {
					final Set<Talento> sabem = todos(estilo, tamanho, semente).stream().flatMap(g -> Talentos.de(g.especie()).keySet().stream()).collect(Collectors.toCollection(() -> EnumSet.noneOf(Talento.class)));
					menos.merge(tamanho, sabem.size(), Math::min);
					final String onde = estilo + " " + tamanho + " " + semente + ": " + sabem;
					assertTrue(sabem.contains(Talento.FOGO) || sabem.contains(Talento.ENERGIA), onde);
					if (!tamanho.equals("sitio"))
						assertTrue(sabem.containsAll(EnumSet.of(Talento.REGA, Talento.PLANTIO, Talento.CARGA)), onde);
				}
		assertTrue(menos.get("sitio") >= 4 && menos.get("vila") >= 6 && menos.get("cidade") >= 8, "trabalhos diferentes que se vê fazer: " + menos);
	}

	@Test
	void cadaUmTemUmApelido() {
		for (String estilo : DadosDaVila.estilos())
			for (long semente = 0; semente < 40; semente++) {
				final List<String> nomes = largo(estilo, "cidade", semente).stream().map(g -> g.especie() + g.memoria().apelido()).toList();
				assertTrue(nomes.stream().allMatch(n -> n.contains("#")), nomes.toString());
				assertEquals(nomes.size(), new HashSet<>(nomes).size(), "dois com o mesmo nome no mesmo poleiro: " + nomes);
			}
		for (String apelido : DadosDaVila.APELIDOS)
			for (String sexo : List.of("m", "f"))
				assertTrue(Textos.tem("apelido." + apelido + "." + sexo), apelido);
	}

	@Test
	void oQueElesLevamExiste() {
		DadosDaVila.CARGAS.forEach(c -> assertTrue(BuiltInRegistries.ITEM.getValue(c) != Items.AIR, c.toString()));
	}

	/** Tudo o que um galeto da vila pode estar fazendo tem um texto. */
	@Test
	void todoServicoTemNome() {
		for (Talento t : Talento.values())
			assertTrue(Textos.tem("vila.faz." + t.id()), t.id());
		for (String s : List.of("folga", "dormindo", "acende", "apaga"))
			assertTrue(Textos.tem("vila.faz." + s), s);
	}
}
