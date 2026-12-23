package br.galetocraft.banda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** A partitura da bandinha: quem toca o quê e em que tique. A máquina de teste não tem som, então a prova é o registro. */
class BandinhaTest {
	private record Tocou(int tique, Batida batida) {}

	private static List<Tocou> tocar(Regente r, int de, int tiques) {
		final List<Tocou> l = new ArrayList<>();
		for (int t = de; t < de + tiques; t++)
			for (Batida b : r.tique())
				l.add(new Tocou(t, b));
		return l;
	}

	private static List<Integer> de(List<Tocou> l, String som) {
		return l.stream().filter(t -> t.batida().som().equals(som)).map(Tocou::tique).toList();
	}

	private static int compasso(Toque t, boolean depressa) {
		int soma = 0;
		for (int p : t.passos(depressa))
			soma += p * Toque.TEMPOS;
		return soma;
	}

	@Test
	void saoCincoToquesDeRitmosDiferentes() {
		final Set<String> nomes = new HashSet<>(), levadas = new HashSet<>(), melodias = new HashSet<>();
		for (Repertorio.Musica m : Repertorio.musicas()) {
			final Regente r = new Regente(m);
			r.ouvir(100, false);
			final List<Tocou> l = tocar(r, 0, compasso(m.toque(), false) * 4);
			nomes.add(m.toque().nome());
			levadas.add(de(l, "banda.zabumba").toString() + de(l, "banda.caixa"));
			melodias.add(de(l, "banda.pifano").toString());
		}
		assertEquals(5, nomes.size());
		assertEquals(5, levadas.size(), "duas levadas iguais");
		assertEquals(5, melodias.size(), "duas melodias no mesmo ritmo");
	}

	@Test
	void cadaInstrumentoEntraComASuaTorcida() {
		for (Repertorio.Musica m : Repertorio.musicas()) {
			final Regente r = new Regente(m);
			final int c = compasso(m.toque(), false);
			r.ouvir(24, false);
			assertTrue(tocar(r, 0, 60).isEmpty(), "abaixo de 25, silêncio");
			r.ouvir(25, false);
			assertFalse(r.tique().isEmpty(), "em silêncio não há compasso para esperar");
			assertEquals(Set.of(Instrumento.ZABUMBA), r.tocando());
			// a torcida sobe no meio do compasso: a caixa só entra na cabeça do próximo
			tocar(r, 1, c / 2);
			r.ouvir(50, false);
			final List<Tocou> l = tocar(r, c / 2 + 1, c);
			assertEquals(c, de(l, "banda.caixa").get(0), m.toque().nome());
			r.ouvir(75, false);
			tocar(r, 0, c);
			assertEquals(Set.of(Instrumento.ZABUMBA, Instrumento.CAIXA, Instrumento.TRIANGULO), r.tocando());
			r.ouvir(100, false);
			tocar(r, 0, c);
			assertEquals(4, r.tocando().size());
			// usou o Embalo: todos saem juntos, com uma batida de zabumba fechando o compasso
			r.ouvir(0, false);
			final List<Tocou> fim = tocar(r, 0, c * 2);
			assertTrue(r.tocando().isEmpty());
			assertTrue(fim.get(fim.size() - 1).batida().som().equals("banda.zabumba"));
			assertTrue(tocar(r, 0, c * 2).isEmpty(), "esfriou: silêncio");
		}
	}

	@Test
	void aMelodiaComecaDoComecoQuandoOPifanoEntra() {
		for (Repertorio.Musica m : Repertorio.musicas()) {
			final int c = compasso(m.toque(), false);
			final Regente direto = new Regente(m), depois = new Regente(m);
			direto.ouvir(100, false);
			final List<Integer> esperado = de(tocar(direto, 0, c * 2), "banda.pifano");
			depois.ouvir(75, false);
			tocar(depois, 0, c * 3);
			depois.ouvir(100, false);
			assertEquals(esperado, de(tocar(depois, 0, c * 2), "banda.pifano"));
		}
	}

	@Test
	void porUmFioAndaUmTiquinhoMaisDepressa() {
		for (Repertorio.Musica m : Repertorio.musicas()) {
			final double normal = compasso(m.toque(), false), ligeiro = compasso(m.toque(), true);
			assertTrue(ligeiro < normal && ligeiro >= normal * 0.85, m.toque().nome() + ": " + normal + " → " + ligeiro);
			final Regente r = new Regente(m);
			r.ouvir(25, true);
			final List<Integer> z = de(tocar(r, 0, (int) ligeiro * 4 + 1), "banda.zabumba");
			assertTrue(z.contains((int) ligeiro * 4), "o compasso ligeiro não caiu no lugar");
		}
	}

	@Test
	void fechaNaCabecaDoTempoEPara() {
		for (Repertorio.Musica m : Repertorio.musicas())
			for (Regente.Fecho f : Regente.Fecho.values()) {
				final Regente r = new Regente(m);
				r.ouvir(50, false);
				tocar(r, 0, 17);
				r.fechar(f);
				final List<Tocou> l = tocar(r, 17, 200);
				assertTrue(r.acabou());
				assertTrue(l.get(l.size() - 1).tique() < 17 + 20 + 90, "o fecho é curto");
				if (f == Regente.Fecho.SECO) // o fecho seco é uma batida só, a última: tem de cair no tempo
					assertEquals(0, l.get(l.size() - 1).tique() % (compasso(m.toque(), false) / Toque.TEMPOS), m.toque().nome() + ": o fecho caiu fora do tempo");
				assertEquals(f != Regente.Fecho.SECO, l.stream().anyMatch(t -> t.batida().instrumento() == Instrumento.PIFANO));
			}
		final Regente calado = new Regente(Repertorio.musicas().get(0));
		calado.fechar(Regente.Fecho.SECO);
		assertTrue(tocar(calado, 0, 10).isEmpty() && calado.acabou());
	}

	@Test
	void osSonsExistemECabemNoBlocoMusical() throws IOException {
		final JsonObject sons;
		try (var in = new InputStreamReader(BandinhaTest.class.getResourceAsStream("/assets/galetocraft/sounds.json"), StandardCharsets.UTF_8)) {
			sons = JsonParser.parseReader(in).getAsJsonObject();
		}
		for (Repertorio.Musica m : Repertorio.musicas()) {
			final Regente r = new Regente(m);
			r.ouvir(100, false);
			for (Tocou t : tocar(r, 0, 1200)) {
				assertTrue(sons.has(t.batida().som()), t.batida().som());
				assertTrue(t.batida().tom() >= 0.5f && t.batida().tom() <= 2 && t.batida().volume() <= 1);
			}
		}
	}

	/** Escreve o que cada toque toca, tique a tique, para ferramentas/previa_banda.py virar som. */
	@Test
	void escreveAsPreviasParaOuvir() throws IOException {
		final Path pasta = Files.createDirectories(Path.of("build", "banda"));
		for (Repertorio.Musica m : Repertorio.musicas())
			for (Regente.Fecho f : List.of(Regente.Fecho.VITORIA, Regente.Fecho.DERROTA)) {
				final Regente r = new Regente(m);
				final int c = compasso(m.toque(), false);
				final List<Tocou> l = new ArrayList<>();
				int t = 0;
				for (int torcida : f == Regente.Fecho.VITORIA ? new int[] { 25, 50, 75 } : new int[0]) {
					r.ouvir(torcida, false);
					l.addAll(tocar(r, t, c * 4));
					t += c * 4;
				}
				r.ouvir(100, false);
				final int melodia = f == Regente.Fecho.VITORIA ? m.toque().compassos(Instrumento.PIFANO) : 4;
				l.addAll(tocar(r, t, c * melodia));
				t += c * melodia;
				r.ouvir(100, true);
				l.addAll(tocar(r, t, compasso(m.toque(), true) * 4));
				t += compasso(m.toque(), true) * 4;
				r.fechar(f);
				l.addAll(tocar(r, t, 200));
				assertTrue(r.acabou());
				final StringBuilder s = new StringBuilder("tique;som;volume;tom;lado\n");
				l.forEach(x -> s.append(String.format(Locale.ROOT, "%d;%s;%.3f;%.4f;%.2f%n", x.tique(), x.batida().som(), x.batida().volume(), x.batida().tom(), x.batida().lado())));
				Files.writeString(pasta.resolve(java.text.Normalizer.normalize(m.toque().nome(), java.text.Normalizer.Form.NFD).replaceAll("[^a-z]", "")
						+ "_" + f.name().toLowerCase(Locale.ROOT) + ".csv"), s);
			}
	}
}
