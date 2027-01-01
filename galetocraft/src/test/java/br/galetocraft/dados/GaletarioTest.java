package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EscolhaInicial;

/**
 * A ordem do Galetário, como o dono pediu (01/01/2027): os iniciais no começo, junto das formas pequenas; a pequena sempre logo antes da
 * final; as Lendas sempre por último. A regra é de ferramentas/galetario.py; aqui se confere o que ela deixou em especies.json.
 */
class GaletarioTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();
	/** Da mais comum à mais rara. "Lendário Original" é Lenda também. */
	private static final List<String> RARIDADES = List.of("Comum", "Raro", "Épico", "Mítico", "Lendário");

	private static List<Especie> fila() {
		final List<Especie> l = new ArrayList<>();
		D.especies().forEach(l::add);
		return l;
	}

	private static int raridade(Especie e) {
		return IntStream.range(0, RARIDADES.size()).filter(i -> D.raridadeDaFamilia(e).startsWith(RARIDADES.get(i))).findFirst().orElseThrow();
	}

	@Test
	void cadaUmTemOSeuLugarSemBuracoNemRepetido() {
		final List<Especie> fila = fila();
		assertEquals(D.totalEspecies(), fila.size());
		for (int i = 0; i < fila.size(); i++) {
			assertEquals(i + 1, fila.get(i).lugar(), fila.get(i).nome());
			assertEquals(String.format("#%03d", i + 1), fila.get(i).codigo());
		}
	}

	@Test
	void osIniciaisAbremAFilaCadaPequenaAntesDaFinal() {
		final List<String> esperado = new ArrayList<>();
		for (Especie pequena : EscolhaInicial.iniciais()) {
			esperado.add(pequena.id());
			esperado.add(pequena.formaAdulta());
		}
		assertEquals(16, esperado.size());
		assertEquals(esperado, fila().subList(0, esperado.size()).stream().map(Especie::id).toList());
		// um de cada elemento, na ordem em que os elementos aparecem em todo o jogo
		assertEquals(Elemento.OITO, EscolhaInicial.iniciais().stream().map(e -> e.elementos().getFirst()).toList());
	}

	/** Vale também para as famílias que ainda vão chegar. */
	@Test
	void aPequenaVemLogoAntesDeQuemElaVira() {
		for (Especie e : fila())
			if (e.primeiraForma())
				assertEquals(e.lugar() + 1, D.especie(e.formaAdulta()).lugar(), e.nome());
	}

	@Test
	void asOutrasVaoDaMaisComumAMaisRaraEAsLendasFecham() {
		final List<Especie> outras = fila().subList(16, D.totalEspecies());
		assertEquals(outras.stream().sorted(Comparator.comparingInt(GaletarioTest::raridade)).toList(), outras);
		for (Especie a : fila())
			for (Especie b : fila())
				assertTrue(!Regras.lendario(a.raridade()) || Regras.lendario(b.raridade()) || a.lugar() > b.lugar(), a.nome() + " é Lenda e veio antes de " + b.nome());
		// na mesma raridade, pelo primeiro elemento
		for (int i = 1; i < outras.size(); i++)
			if (raridade(outras.get(i)) == raridade(outras.get(i - 1)) && !outras.get(i - 1).primeiraForma())
				assertTrue(Elemento.OITO.indexOf(outras.get(i - 1).elementos().getFirst()) <= Elemento.OITO.indexOf(outras.get(i).elementos().getFirst()), outras.get(i).nome());
	}

	/** O número de criação guarda os golpes: cada um com o seu, e ele continua achando a espécie. */
	@Test
	void oNumeroDeCriacaoContinuaOMesmo() {
		final var vistos = new HashSet<Integer>();
		for (Especie e : fila()) {
			assertTrue(vistos.add(e.numero()), e.nome());
			assertEquals(e, D.especie(e.numero()));
		}
		assertEquals(1, D.especie("pirococo").numero());
		assertEquals(41, D.especie("vesperon").numero());
	}
}
