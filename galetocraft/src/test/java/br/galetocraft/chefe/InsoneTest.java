package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.chefe.Insone.Ajuda;
import br.galetocraft.chefe.Insone.Livro;
import br.galetocraft.chefe.Insone.Parada;
import br.galetocraft.chefe.Insone.Vez;
import br.galetocraft.chefe.Insone.Viagem;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.rinha.Trofeus;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O galo que não dorme: quanto cansaço ele aguenta, a conta da estrada e o que fica guardado no mundo. */
@ExtendWith(MinecraftLigado.class)
class InsoneTest {
	private static final InsoneRegras N = InsoneRegras.N;
	private static final BlockPos LARGO = new BlockPos(100, 70, -40);

	@Test
	void oCansacoCresceSoAPartirDaTerceiraPessoa() {
		assertEquals(List.of(10.0, 10.0, 10.0, 15.0, 20.0, 40.0), List.of(0, 1, 2, 3, 4, 8).stream().map(N::inteiro).toList());
		assertTrue(Trofeus.TODOS.contains(InsoneRegras.TROFEU));
		assertEquals("Frankocó", DadosGaletocraft.get().especie(N.especie()).nome());
	}

	@Test
	void aEstradaCabeNumDia() {
		// da manhã (0) até o anoitecer (13.000), mesmo para a vila mais longe a que ele se atreve
		for (int longe : new int[] { 60, 400, 900, N.entreVilas() }) {
			final BlockPos ate = LARGO.east(longe);
			final Viagem v = Viagem.nova(LARGO, ate, 0, Viagem.pressa(longe));
			assertTrue(v.chega() <= 13_000, longe + " blocos: chega no tick " + v.chega());
			assertEquals(LARGO, BlockPos.containing(v.aqui(-5)));
			assertEquals(longe / 2.0, v.aqui(v.chega() / 2).x - LARGO.getX() - 0.5, 0.1);
			assertEquals(ate, BlockPos.containing(v.aqui(v.chega() + 500)));
		}
	}

	@Test
	void quemSeAtrasaNaoCorreMaisDoQuePode() {
		final BlockPos ate = LARGO.east(300);
		final Viagem v = Viagem.nova(LARGO, ate, 0, 1.5); // 200 segundos
		assertEquals(4000, v.chega());
		assertEquals(4000, v.daqui(LARGO.east(290), 3000).chega(), "adiantado: chega na mesma hora");
		final Viagem tarde = v.daqui(LARGO.east(20), 3900); // ficou parado, esperando alguém
		assertEquals(280 / Insone.DEPRESSA * 20, tarde.chega() - 3900, 1);
		assertEquals(LARGO.east(20), BlockPos.containing(tarde.aqui(3900)), "sem pular para a frente");
	}

	@Test
	void oQueSeCansaFicaGuardado() {
		final UUID eu = UUID.randomUUID();
		final Vez v = new Vez(12, List.of(new Parada(LARGO, "estepe", "vila")), LARGO, Optional.empty(), 0, Optional.empty(), 0, Map.of(), Insone.NUNCA)
				.achou(LARGO.north(30), 90).cansado(2.5).com(eu, new Ajuda("Temujin", 40, List.of(UUID.randomUUID()), 2.5)).para(new Parada(LARGO.east(500), "edo", "cidade"));
		assertTrue(v.lugar().isEmpty(), "na outra vila ele procura chão de novo");
		assertEquals(2.5, v.tirado(), "de uma noite para a outra o cansaço não volta");
		assertEquals("edo", v.parada().estilo());
		assertFalse(v.comSono());
		final Vez deitado = v.indo(Viagem.nova(LARGO, LARGO.east(8), 50, 1.8)).comSono(14);
		assertTrue(deitado.comSono() && !deitado.dorme(), "ainda anda até o largo");
		assertTrue(deitado.em(LARGO.east(8), 0).dorme());
		for (Livro l : List.of(Livro.NOVO, new Livro(12, Optional.of(v)), new Livro(12, Optional.of(deitado))))
			assertEquals(l, Livro.CODEC.parse(JsonOps.INSTANCE, Livro.CODEC.encodeStart(JsonOps.INSTANCE, l).getOrThrow()).getOrThrow());
	}

	/** O mínimo que um mundo pode ter guardado: o que falta vale o de sempre. */
	@Test
	void campoQueFaltaNaoApagaAVez() {
		final Livro l = Livro.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("""
				{"vez": {"chegou": 3, "paradas": [{"praca": [1, 64, 2], "estilo": "nilo", "tamanho": "sitio"}], "onde": [1, 64, 30]}}""")).getOrThrow();
		assertEquals(Insone.NUNCA, l.ultimo());
		assertEquals(0, l.vez().orElseThrow().tirado());
		assertFalse(l.vez().orElseThrow().comSono());
	}
}
