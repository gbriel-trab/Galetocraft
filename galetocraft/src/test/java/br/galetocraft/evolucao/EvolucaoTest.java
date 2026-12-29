package br.galetocraft.evolucao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.spawn.NiveisDoMato;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** A primeira forma vira a adulta no nível 20, só pelo nível, e leva tudo o que é dela. */
class EvolucaoTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();
	private static final RandomSource SORTE = RandomSource.create(20);

	private static Guardado no(String especie, int nivel) {
		return new Guardado(UUID.randomUUID(), especie, Individuo.novo(D.especie(especie), SORTE, nivel), Memoria.NOVA.comApelido("Tufão"));
	}

	@Test
	void oComecoSaoAsOitoPrimeirasFormas() {
		assertEquals(List.of("cinerim", "marulino", "oleana", "dunico", "ventisco", "trovim", "cisneve", "corvino"), EscolhaInicial.iniciais().stream().map(Especie::id).toList());
		assertEquals(20, Evolucao.NIVEL);
	}

	@Test
	void soNoVinteESoAPrimeiraForma() {
		for (Especie e : EscolhaInicial.iniciais()) {
			assertFalse(Evolucao.pronto(no(e.id(), 19)), e.id());
			assertTrue(Evolucao.pronto(no(e.id(), 20)), e.id());
			assertTrue(Evolucao.pronto(no(e.id(), 77)), e.id());
			assertFalse(Evolucao.pronto(no(e.formaAdulta(), 50)), e.formaAdulta());
		}
		assertNull(Evolucao.adulta(no("taturico", 40)));
	}

	@Test
	void continuaOMesmoGaleto() {
		for (Especie e : EscolhaInicial.iniciais()) {
			final Guardado antes = no(e.id(), 23);
			antes.individuo().ganharTempera(Atributo.HP, 30);
			antes.individuo().definirPenaDourada(true);
			final Guardado depois = Evolucao.adulto(antes);
			assertEquals(e.formaAdulta(), depois.especie());
			assertEquals(antes.id(), depois.id());
			assertEquals(antes.memoria(), depois.memoria());
			assertEquals(antes.linhagem(), depois.linhagem());
			assertEquals(antes.individuo().nivel(), depois.individuo().nivel());
			assertEquals(antes.individuo().xp(), depois.individuo().xp());
			assertEquals(antes.individuo().sexo(), depois.individuo().sexo());
			assertTrue(depois.individuo().penaDourada());
			for (Atributo a : Atributo.values()) {
				assertEquals(antes.individuo().sangue(a), depois.individuo().sangue(a));
				assertEquals(antes.individuo().tempera(a), depois.individuo().tempera(a));
				assertTrue(depois.individuo().atributo(D.especie(depois.especie()), a) > antes.individuo().atributo(e, a), e.id() + " cresce em " + a);
			}
		}
	}

	/** O que ele escolheu levar continua, e o golpe só de adulto entra na vaga livre. */
	@Test
	void osGolpesEscolhidosVaoJunto() {
		for (Especie e : EscolhaInicial.iniciais()) {
			final Guardado antes = no(e.id(), 100);
			final List<String> dois = Aprendizado.get().porNivel(e.numero()).stream().map(Aprendizado.Item::id).filter(i -> !i.equals("concentracao")).limit(2).toList();
			antes.individuo().escolherGolpes(dois);
			final Guardado depois = Evolucao.adulto(antes);
			final Especie para = D.especie(depois.especie());
			assertEquals(3, Evolucao.novos(antes).size(), e.id() + ": no nível 100 ele aprende os três de uma vez");
			final List<String> leva = EquiparGolpes.escolhidos(para, depois.individuo());
			assertEquals(Individuo.VAGAS_GOLPES, leva.size(), e.id());
			assertTrue(leva.containsAll(dois), e.id());
			assertEquals(dois, antes.individuo().golpesEscolhidos(), "o de antes não muda");
		}
	}

	@Test
	void noMatoOPequenoNaoPassaDoDezenoveEOGrandeNaoAndaAntesDoVinte() {
		for (Especie e : EscolhaInicial.iniciais())
			for (int i = 0; i < 400; i++) {
				final int p = NiveisDoMato.sortear(e, SORTE), g = NiveisDoMato.sortear(D.especie(e.formaAdulta()), SORTE);
				assertTrue(p >= 1 && p < Evolucao.NIVEL, e.id() + " " + p);
				assertTrue(g >= Evolucao.NIVEL && g <= NiveisDoMato.TETO, e.formaAdulta() + " " + g);
			}
	}
}
