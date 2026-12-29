package br.galetocraft.ninho;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.mestre.Mestres;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Os ovos que se ganham: o perdido no mato e o de cada Mestre. */
class SurpresasTest {
	private static final RandomSource RND = RandomSource.create(5);

	/** Só sai ovo de quem ela já pegou, nunca de Lenda, e o raro no mato é raro no ninho. */
	@Test
	void oOvoPerdidoEDeQuemElaJaPegou() {
		final Map<String, Double> dali = Map.of("axococo", 10.0, "taturico", 10.0, "cocorrego", 0.35, "wukoco", 1.0);
		assertNull(Surpresas.perdido(dali, id -> false, RND), "sem conhecer ninguém dali, não há ovo");
		assertNull(Surpresas.perdido(dali, "wukoco"::equals, RND), "Lenda não põe ovo");
		assertNull(Surpresas.perdido(Map.of(), id -> true, RND), "lugar sem galeto");
		assertEquals("cocorrego", Surpresas.perdido(dali, Set.of("cocorrego", "faiscoco")::contains, RND).id(), "só ele é conhecido ali");
		final Map<String, Integer> saiu = new HashMap<>();
		for (int i = 0; i < 20000; i++)
			saiu.merge(Surpresas.perdido(dali, id -> true, RND).id(), 1, Integer::sum);
		assertEquals(Set.of("axococo", "taturico", "cocorrego"), saiu.keySet());
		assertEquals(0.35 / 20.35, saiu.get("cocorrego") / 20000.0, 0.006, "o raro continua raro");
	}

	/** Cada um dos sete tem um casal no Bando dele, e o ovo é de bom Sangue. */
	@Test
	void todoMestreTemUmOvoParaDar() {
		for (Aprendizado.Mestre m : Aprendizado.get().mestres()) {
			final List<Especie> bando = Mestres.especiesDoTime(m);
			final Set<String> doBando = new HashSet<>(bando.stream().map(Especie::id).toList());
			for (int i = 0; i < 60; i++) {
				final Ovo o = Surpresas.doMestre(m.slug(), bando, 40, RND).orElseThrow(() -> new AssertionError(m.slug() + " não tem casal: " + doBando));
				final Guardado mae = o.mae().orElseThrow(), pai = o.pai().orElseThrow();
				assertNull(NinhoRegras.recusa(mae, pai), m.slug());
				assertTrue(doBando.contains(mae.especie()) && doBando.contains(pai.especie()), m.slug());
				assertTrue(bando.stream().anyMatch(e -> DadosGaletocraft.get().primeiraFormaDe(e).id().equals(o.especie())), m.slug() + ": o filhote é de uma família do Bando dele, e veio " + o.especie());
				assertEquals(Sexo.FEMEA, mae.individuo().sexo());
				assertEquals(40, pai.individuo().nivel());
				assertEquals(m.slug(), Linhagem.veioDe(o.origem(), Linhagem.DO_MESTRE));
				final Guardado filho = NinhoRegras.filhotes(o, new Segredo(List.of(new Segredo.Gema(Sexo.MACHO, false))), 20, RND).getFirst();
				for (Atributo a : Atributo.values())
					assertTrue(filho.individuo().sangue(a) >= NinhoRegras.N.sangueDoMestre(), m.slug() + " " + a);
				assertEquals(m.slug(), Linhagem.veioDe(filho.linhagem().origem(), Linhagem.DO_MESTRE));
				assertTrue(filho.linhagem().doNinho());
			}
		}
	}

	@Test
	void bandoSemCasalNaoDaOvo() {
		assertTrue(Surpresas.doMestre("mare", List.of(DadosGaletocraft.get().especie("wukoco")), 40, RND).isEmpty());
		assertFalse(NinhoRegras.fazNinho(DadosGaletocraft.get().especie("wukoco")));
	}
}
