package br.galetocraft.desafio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.util.RandomSource;

/** A escada do galinheiro: subir e descer, a cor da fita, quem guarda cada degrau e os recordes. */
class EscadaTest {
	private static final RandomSource RND = RandomSource.create(25);

	private static Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	@Test
	void venceuSobeUmPerdeuDesceUmENuncaPassaDoChao() {
		Altura a = Altura.CHAO;
		a = a.depois(false);
		assertEquals(0, a.degrau());
		for (int i = 0; i < 7; i++)
			a = a.depois(true);
		assertEquals(7, a.degrau());
		assertEquals(7, a.recorde());
		a = a.depois(false).depois(false);
		assertEquals(5, a.degrau(), "um azar custa um degrau, não a sequência");
		assertEquals(7, a.recorde(), "o recorde não desce");
		a = a.depois(true).depois(true).depois(true);
		assertEquals(8, a.recorde());
	}

	@Test
	void oTrioMudaSoDepoisDaRinha() {
		final List<Guardado> trio = TrioDaEscada.sortear(4, 10, RND);
		final Altura a = new Altura(3, 3, List.of()).com(trio);
		assertEquals(trio, a.proximo());
		assertTrue(a.depois(true).proximo().isEmpty());
		assertTrue(a.depois(false).proximo().isEmpty());
	}

	@Test
	void aFitaMudaDeCorACadaCincoDegraus() {
		assertEquals(Fita.CRUA, Fita.de(0));
		assertEquals(Fita.CRUA, Fita.de(4));
		assertEquals(Fita.VERDE, Fita.de(5));
		assertEquals(Fita.AZUL, Fita.de(10));
		assertEquals(Fita.VERMELHA, Fita.de(15));
		assertEquals(Fita.DOURADA, Fita.de(20));
		assertEquals(Fita.DE_FESTA, Fita.de(29));
		assertEquals(Fita.ESTRELADA, Fita.de(30));
		assertEquals(Fita.ESTRELADA, Fita.de(400));
		for (Fita f : Fita.values()) {
			assertEquals(f, Fita.de(f.degrau()), "ela começa no degrau que diz");
			assertEquals(f != Fita.CRUA, f.prenda != null, "toda cor ganha traz um desenho");
			for (String arte : new String[] { "textures/gui/sprites/desafio/fita_", "textures/gui/sprites/desafio/fitinha_", "textures/entity/desafio/fita_" })
				assertNotNull(getClass().getResource("/assets/galetocraft/" + arte + f.id() + ".png"), arte + f.id());
		}
	}

	@Test
	void quemGuardaSaoTresEspeciesDiferentesNoNivelPedido() {
		for (int degrau = 1; degrau <= 45; degrau++)
			for (int i = 0; i < 40; i++) {
				final List<Guardado> trio = TrioDaEscada.sortear(degrau, 17, RND);
				assertEquals(3, trio.stream().map(Guardado::especie).distinct().count());
				trio.forEach(g -> assertEquals(17, g.individuo().nivel()));
			}
	}

	private static int nivel(int... niveis) {
		return TrioDaEscada.nivel(java.util.Arrays.stream(niveis)
				.mapToObj(n -> new Guardado(UUID.randomUUID(), "taturico", br.galetocraft.galo.Individuo.novo(DadosGaletocraft.get().especie("taturico"), RND, n))).toList());
	}

	@Test
	void oNivelEMetadeAMediaMetadeOMaisForteDosTresQueLutam() {
		assertEquals(20, nivel(20, 20, 20));
		assertEquals(39, nivel(58, 1, 1), "média 20, mais forte 58");
		assertEquals(39, nivel(1, 1, 58), "a ordem não importa");
		assertEquals(25, nivel(10, 20, 30));
		assertEquals(25, nivel(10, 20, 30, 90, 90), "quem está do quarto lugar em diante não luta e não conta");
		assertEquals(12, nivel(12));
		assertEquals(1, nivel());
	}

	@Test
	void comecaSoComCaipirasEAsRaridadesVaoChegando() {
		for (int degrau = 1; degrau <= 3; degrau++)
			for (int i = 0; i < 60; i++)
				TrioDaEscada.sortear(degrau, 5, RND).forEach(g -> assertEquals("Comum", especie(g).raridade()));
		assertTrue(quantos(4, "Raro") > 0, "Raçudos a partir do 4º");
		assertTrue(quantos(7, "Épico") > 0, "Campeões depois");
		assertTrue(quantos(10, "Mítico") > 0, "e então os Encantados");
		assertTrue(quantos(30, "Mítico") > quantos(17, "Mítico") && quantos(17, "Mítico") > quantos(10, "Mítico"), "cada vez mais");
		for (int degrau = 1; degrau <= 40; degrau++)
			assertEquals(0, quantos(degrau, "Lendário Original"), "a Lenda não fica de guarda em escada");
	}

	private static int quantos(int degrau, String raridade) {
		final RandomSource rnd = RandomSource.create(degrau);
		int n = 0;
		for (int i = 0; i < 200; i++)
			n += (int) TrioDaEscada.sortear(degrau, 5, rnd).stream().filter(g -> especie(g).raridade().equals(raridade)).count();
		return n;
	}

	@Test
	void deCimaParaBaixoTodoTrioSeCobre() {
		for (int i = 0; i < 1000; i++) {
			final List<Especie> t = TrioDaEscada.sortear(20, 5, RND).stream().map(EscadaTest::especie).toList();
			// o coringa fica no 2º ou no 3º lugar e cobre os outros dois
			assertTrue(TrioDaEscada.cobre(t.get(1), List.of(t.get(0), t.get(2))) || TrioDaEscada.cobre(t.get(2), List.of(t.get(0), t.get(1))), t.toString());
		}
	}

	@Test
	void osMelhoresSaemDoMaisAltoParaOMaisBaixo() {
		final Map<UUID, Escada.Recorde> m = new HashMap<>();
		for (int i = 0; i < 9; i++)
			m.put(UUID.randomUUID(), new Escada.Recorde("P" + i, i));
		assertEquals(List.of(8, 7, 6, 5, 4), Escada.melhores(m).stream().map(Escada.Recorde::degrau).toList());
		assertTrue(Escada.melhores(Map.of(UUID.randomUUID(), new Escada.Recorde("Z", 0))).isEmpty(), "quem está no chão não tem recorde");
	}

	@Test
	void guardarEAbrirDaNaMesmaEMundoAntigoComecaNoChao() {
		final Altura a = new Altura(6, 9, TrioDaEscada.sortear(7, 12, RND));
		final Altura b = Altura.CODEC.parse(JsonOps.INSTANCE, Altura.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow()).getOrThrow();
		assertEquals(6, b.degrau());
		assertEquals(9, b.recorde());
		assertEquals(a.proximo().stream().map(Guardado::especie).toList(), b.proximo().stream().map(Guardado::especie).toList());
		assertEquals(Altura.CHAO, Altura.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow());
	}
}
