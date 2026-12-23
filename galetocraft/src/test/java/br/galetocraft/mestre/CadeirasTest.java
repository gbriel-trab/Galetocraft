package br.galetocraft.mestre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** Cadeira na calçada (ideia 22): os motes de cada noite, o time do Mestre sob eles e os textos. */
class CadeirasTest {
	private static final List<Especie> TODAS = IntStream.rangeClosed(1, DadosGaletocraft.get().totalEspecies()).mapToObj(DadosGaletocraft.get()::especie).toList();

	private static List<Especie> parceiros(Aprendizado.Mestre m) {
		return "terreiro".equals(m.slug()) ? TODAS : m.parceiros().stream().map(DadosGaletocraft.get()::especie).toList();
	}

	@Test
	void doisMotesPorNoiteIguaisParaTodos() {
		for (String mestre : Plumas.MESTRES)
			for (long semente : new long[] { 0, 42, -7_777_777_777L })
				for (int volta = -1; volta < 40; volta++) {
					final Set<Mote> daVolta = EnumSet.noneOf(Mote.class);
					for (int i = 0; i < 5; i++) {
						final long noite = volta * 5L + i;
						final List<Mote> l = Motes.daNoite(semente, mestre, noite);
						assertEquals(l, Motes.daNoite(semente, mestre, noite), "todo mundo vê os mesmos");
						assertEquals(2, new HashSet<>(l).size());
						assertFalse(l.get(0).deEntrada() && l.get(1).deEntrada(), "sempre há um mote que qualquer Bando cumpre");
						daVolta.addAll(l);
					}
					assertEquals(Mote.values().length, daVolta.size(), "em cinco noites passam todos");
				}
		assertNotEquals(IntStream.range(0, 20).mapToObj(n -> Motes.daNoite(1, "braseiro", n)).toList(),
				IntStream.range(0, 20).mapToObj(n -> Motes.daNoite(1, "mare", n)).toList(), "cada Mestre tem os seus");
	}

	@Test
	void oTimeDoMestreObedeceAoMote() {
		final RandomSource rnd = RandomSource.create(3);
		for (String slug : Plumas.MESTRES) {
			final Aprendizado.Mestre m = Aprendizado.get().mestre(slug);
			for (int noite = 0; noite < 300; noite++) {
				final Elemento el = Motes.elemento(9, m, noite);
				assertTrue(el != null && el != Elemento.NEUTRO && el != Elemento.NEXO);
				assertTrue(m.elementoBase() == null || el == m.elementoBase(), slug);
				for (Mote mote : Mote.values())
					for (int n = 1; n <= Mote.quantos(mote); n++) {
						final List<Especie> t = Motes.time(m, mote, el, n, parceiros(m), TODAS, rnd);
						assertEquals(n, t.size(), slug + " " + mote);
						assertTrue(t.stream().noneMatch(e -> mote.barra(e, el)), slug + " " + mote + " " + t);
						if (mote.deEntrada())
							assertEquals(n, new HashSet<>(t).size(), "sem repetir: " + slug + " " + mote);
					}
				for (Mote mote : new Mote[] { null, Mote.DUPLA, Mote.CHUVA }) {
					final List<Especie> t = Motes.time(m, mote, el, Mote.quantos(mote), parceiros(m), TODAS, rnd);
					assertEquals(Mote.quantos(mote), new HashSet<>(t).size(), "o trio do treino não repete galeto: " + slug + " " + t);
					assertTrue(mote != Mote.CHUVA || t.stream().noneMatch(e -> "cocorrego".equals(e.id())), "quem se cura na chuva fica em casa: " + slug);
				}
			}
		}
	}

	@Test
	void osMotesCabemNoPapel() {
		for (Lingua l : Lingua.values())
			for (Mote m : Mote.values()) {
				for (String s : List.of(m.nome(l, Elemento.FOGO), m.verso(l, 1), m.verso(l, 2), m.regra(l, Elemento.FOGO))) {
					assertFalse(s.startsWith("galetocraft."), s);
					assertFalse(s.contains("%"), s);
				}
				assertTrue(m.nome(l, Elemento.ELETRICO).length() <= 20, m.nome(l, Elemento.ELETRICO));
				assertTrue(m.verso(l, 1).length() <= 44 && m.verso(l, 2).length() <= 44, m + " " + l);
				assertTrue(m.regra(l, Elemento.ELETRICO).length() <= 56, m + " " + l);
			}
		for (Lingua l : Lingua.values())
			for (Prosa p : Prosa.values())
				for (int i = 1; i <= p.quantas; i++)
					assertFalse(br.galetocraft.texto.Textos.em(l, "cadeira.fala." + p.name().toLowerCase(java.util.Locale.ROOT) + "." + i).startsWith("galetocraft."));
	}
}
