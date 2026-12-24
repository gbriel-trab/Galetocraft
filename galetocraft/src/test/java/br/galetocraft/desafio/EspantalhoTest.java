package br.galetocraft.desafio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** O espantalho desafiante: a primeira vitória do dia e os bilhetes do chapéu, nas duas línguas. */
class EspantalhoTest {
	private static final UUID ZECA = new UUID(1, 2), BIA = new UUID(3, 4);

	@Test
	void soAPrimeiraVitoriaDoDiaVale() {
		Fregues f = Fregues.novo(ZECA);
		assertTrue(f.vale(7));
		f = f.depois(7, false);
		assertTrue(f.vale(7), "perder não gasta o prêmio");
		f = f.depois(7, true);
		assertFalse(f.vale(7), "a segunda vitória é por esporte");
		f = f.depois(7, true).depois(7, false);
		assertFalse(f.vale(7));
		assertTrue(f.vale(8), "amanhã vale de novo");
		assertFalse(f.vale(3), "voltar o relógio do mundo não faz valer outra vez");
		assertEquals(1, f.dias(), "tudo no mesmo dia conta um dia");
		assertEquals(2, f.depois(9, false).dias());
		assertTrue(f.depois(7, true).vale(8), "a Rinha que começou por esporte conta no dia em que começou: a de amanhã vale");
	}

	@Test
	void cadaDonoPagaUmaVezPorDiaTenhaQuantosEspantalhosTiver() {
		Map<UUID, Long> pagos = Map.of();
		assertTrue(Espantalhos.vale(pagos, BIA, 7));
		pagos = Espantalhos.pagou(pagos, BIA, 7);
		assertFalse(Espantalhos.vale(pagos, BIA, 7), "outro espantalho da mesma dona, no mesmo dia, é por esporte");
		assertTrue(Espantalhos.vale(pagos, ZECA, 7), "o do Zeca é outra visita");
		assertTrue(Espantalhos.vale(pagos, BIA, 8), "amanhã vale de novo");
		assertFalse(Espantalhos.vale(pagos, BIA, 3), "voltar o relógio do mundo não faz valer outra vez");
		pagos = Espantalhos.pagou(pagos, ZECA, 9);
		assertEquals(Map.of(ZECA, 9L), pagos, "quem foi vencido em outro dia sai da conta");
		assertTrue(Espantalhos.vale(pagos, null, 9), "espantalho sem dono, posto por comando");
	}

	/** Todas as frases que este papel pode ter, conforme a pessoa. */
	private static Set<String> jeitos(Lingua l, int perdeu, int venceu, int teima) {
		final Set<String> s = new HashSet<>();
		for (int i = 0; i < 60; i++)
			s.add(new Bilhete(new UUID(i, i * 7L), "Zeca", 3, perdeu, venceu, teima).texto(l));
		return s;
	}

	@Test
	void osBilhetesContamODiaNasDuasLinguas() {
		assertTrue(jeitos(Lingua.PT, 3, 0, 0).contains("Zeca tentou três vezes e perdeu."), "a frase do cartão");
		assertTrue(jeitos(Lingua.EN, 3, 0, 0).contains("Zeca tried three times and lost."));
		assertTrue(jeitos(Lingua.PT, 0, 1, 4).contains("Zeca venceu no 4º dia."), "a teima do cartão");
		assertTrue(jeitos(Lingua.PT, 1, 0, 0).contains("Zeca tentou a sorte e perdeu."));
		assertTrue(jeitos(Lingua.PT, 2, 1, 1).contains("Zeca perdeu duas vezes, insistiu e venceu."));
		assertTrue(jeitos(Lingua.EN, 2, 0, 0).contains("Zeca tried twice and lost."));
		assertTrue(jeitos(Lingua.PT, 14, 0, 0).contains("Zeca tentou 14 vezes e perdeu."));
		for (Lingua l : Lingua.values())
			for (int perdeu : new int[] { 0, 1, 2, 12 })
				for (int venceu : new int[] { 0, 1, 5 })
					for (int teima : new int[] { 0, 1, 3 }) {
						if (perdeu + venceu == 0 || teima > 0 && venceu == 0)
							continue;
						final Set<String> s = jeitos(l, perdeu, venceu, teima);
						assertEquals(3, s.size(), "três jeitos de contar: " + s);
						s.forEach(t -> assertTrue(t.contains("Zeca") && !t.contains("%") && !t.contains("espantalho."), t));
					}
	}

	@Test
	void oMesmoDiaVaiNumPapelSo() {
		List<Bilhete> l = List.of();
		l = Bilhete.anotar(l, ZECA, "Zeca", 5, false, 0);
		l = Bilhete.anotar(l, BIA, "Bia", 5, true, 1);
		l = Bilhete.anotar(l, ZECA, "Zeca", 5, false, 0);
		assertEquals(2, l.size());
		assertEquals(new Bilhete(ZECA, "Zeca", 5, 2, 0, 0), l.getLast(), "o último a lutar fica por cima");
		l = Bilhete.anotar(l, ZECA, "Zeca", 5, true, 1);
		l = Bilhete.anotar(l, ZECA, "Zeca", 5, false, 0);
		assertEquals(new Bilhete(ZECA, "Zeca", 5, 2, 1, 1), l.getLast(), "perder depois de vencer não desmancha a vitória");
		l = Bilhete.anotar(l, ZECA, "Zeca", 6, false, 0);
		assertEquals(3, l.size(), "outro dia, outro papel");
	}

	@Test
	void noChapeuCabemVinte() {
		List<Bilhete> l = List.of();
		for (int dia = 0; dia < 50; dia++)
			l = Bilhete.anotar(l, ZECA, "Zeca", dia, false, 0);
		assertEquals(Bilhete.CABEM, l.size());
		assertEquals(30, l.getFirst().dia());
		assertEquals(49, l.getLast().dia());
	}

	@Test
	void quandoFoi() {
		final Bilhete b = new Bilhete(ZECA, "Zeca", 10, 1, 0, 0);
		assertEquals("Hoje", b.quando(Lingua.PT, 10));
		assertEquals("Ontem", b.quando(Lingua.PT, 11));
		assertEquals("Há 5 dias", b.quando(Lingua.PT, 15));
		assertEquals("5 days ago", b.quando(Lingua.EN, 15));
		assertEquals("Hoje", b.quando(Lingua.PT, 2), "relógio do mundo voltou: não há dia negativo");
	}

	@Test
	void papelGuardadoVoltaIgualEEspecieQueSumiuFicaDeFora() {
		final Bilhete b = new Bilhete(ZECA, "Zeca", 10, 1, 2, 3);
		assertEquals(b, Bilhete.CODEC.parse(JsonOps.INSTANCE, Bilhete.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow()).getOrThrow());
		final Individuo i = Individuo.novo(DadosGaletocraft.get().especie("taturico"), RandomSource.create(1), 5);
		assertEquals(1, Ficha.queExistem(List.of(new Guardado(ZECA, "galeto_de_antes", i), new Guardado(BIA, "taturico", i))).size());
	}
}
