package br.galetocraft.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.Revoada.Membro;
import br.galetocraft.evento.Revoada.Viagem;
import br.galetocraft.evento.RevoadaRegras.Rastro;
import br.galetocraft.evento.RevoadaRegras.Rota;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** A revoada: quem viaja, por onde ela passa, o rastro da fila e o que fica guardado no mundo. */
@ExtendWith(MinecraftLigado.class)
class RevoadaTest {
	private static final RevoadaRegras.Numeros N = RevoadaRegras.N;
	private static final Vec3 PESSOA = new Vec3(1000.5, 70, -300.5);
	private static final BlockPos LARGO = new BlockPos(0, 64, 0);

	@Test
	void osNumerosQueAPessoaAprovou() {
		assertEquals(12, N.quantos());
		assertEquals(3, N.porPessoa());
		assertEquals(6000, N.canta());
	}

	@Test
	void soViajaQuemEhCaipira() {
		final List<Especie> l = Revoada.viajantes();
		assertEquals(11, l.size());
		assertTrue(l.stream().allMatch(e -> Regras.caipira(e.raridade())), "" + l);
		for (Especie e : l)
			assertTrue(Files.exists(Path.of("src/main/resources/assets/galetocraft/textures/gui/sprites/mapa/lugar_" + Revoada.tipoNoMapa(e.id()) + ".png")), "sem fileira no mapa: " + e.id());
	}

	/** Ninguém patina: a fila anda no máximo tão depressa quanto as pernas daquela espécie correm. */
	@Test
	void aPressaCabeNasPernas() {
		for (Especie e : Revoada.viajantes()) {
			final double pernas = GaloEntity.pernas(e.id()), v = N.pressa(pernas);
			assertTrue(v >= 1 && v <= 2, e.id() + ": " + v);
			assertTrue(pernas == 0 || v <= pernas * 1.02, e.id() + " corre a " + pernas + " e a fila vai a " + v);
		}
	}

	@Test
	void aEstradaPassaPertoMasNaoPorCima() {
		for (int s = 0; s < 200; s++) {
			final Rota r = RevoadaRegras.estrada(PESSOA, 500, 100, 12_100, RandomSource.create(s), (x, z) -> false);
			assertEquals(500, r.comprimento(), 2);
			final double longe = RevoadaRegras.noPlano(PESSOA, Vec3.atBottomCenterOf(r.maisPerto(PESSOA)));
			assertTrue(longe >= N.passaA()[0] - 2 && longe <= N.passaA()[1] + 2, "passa a " + longe);
			assertEquals(0.42, RevoadaRegras.noPlano(Vec3.atBottomCenterOf(r.de()), Vec3.atBottomCenterOf(r.maisPerto(PESSOA))) / 500, 0.01);
		}
	}

	/** Com o mar de um lado, ela vai pelo outro. */
	@Test
	void aEstradaFogeDaAgua() {
		for (int s = 0; s < 50; s++) {
			final Rota r = RevoadaRegras.estrada(PESSOA, 500, 0, 12_000, RandomSource.create(s), (x, z) -> x > PESSOA.x + 125);
			int molha = 0;
			for (int t = 0; t <= 100; t++)
				if (r.aqui(120L * t).x > PESSOA.x + 125)
					molha++;
			assertTrue(molha <= 8, molha + " de 100 pontos na água, com a semente " + s);
		}
	}

	@Test
	void aContaAndaSozinhaEEsperaQuemParou() {
		final Rota r = new Rota(LARGO, LARGO.east(400), 1000, 9000);
		assertEquals(LARGO, BlockPos.containing(r.aqui(0)));
		assertEquals(200.5, r.aqui(5000).x, 1.0e-6);
		assertEquals(LARGO.east(400), BlockPos.containing(r.aqui(90_000)));
		assertEquals(r.aqui(5000), r.espera(300).aqui(5300), "300 ticks parados, no mesmo lugar");
		final Rota outra = r.daqui(LARGO.east(120), 5000); // os corpos ficaram para trás da conta
		assertEquals(LARGO.east(120), BlockPos.containing(outra.aqui(5000)), "sem pular para a frente");
		assertEquals(9000, outra.chega(), "e chegam na mesma hora");
	}

	/** O que a vila conta, na véspera e no dia, tem o que dizer no quadro e mais de um jeito de dizer na loja. */
	@Test
	void todaNoticiaTemFrase() {
		for (String n : List.of("revoada.hoje", "revoada.amanha", "lua.hoje", "lua.amanha")) {
			assertTrue(Textos.tem("quadro.aviso." + n), n);
			assertTrue(Textos.quantos("comercio.fala.evento." + n + ".%d", 1) >= 2, n);
		}
	}

	// ---------------------------------------------------------------- o rastro

	private static Vec3 em(double x) {
		return new Vec3(x, 64, 0);
	}

	@Test
	void aFilaSegueOPassoDeQuemVaiNaFrente() {
		final Rastro r = new Rastro();
		for (double x = 0; x <= 20; x += 0.1)
			r.anotar(em(x));
		assertEquals(20, r.andado(), 0.6);
		assertEquals(7.3, r.em(7.3).x, 0.05);
		assertEquals(1, r.rumo(10).x, 1.0e-6);
		assertEquals(r.em(r.andado()), r.em(99), "além do fim, é o fim");
		assertEquals(em(0), r.em(-3));
		r.apagar(15);
		assertTrue(r.tamanho() < 14, r.tamanho() + " passos");
		assertEquals(16, r.em(16).x, 0.05, "o que ficou não mudou de lugar");
	}

	/** O rio que ele cruzou num pulo não estica a fila: quem vem atrás dá o mesmo pulo. */
	@Test
	void oPuloNaoContaComoChaoAndado() {
		final Rastro r = new Rastro();
		for (double x = 0; x <= 5; x += 0.5)
			r.anotar(em(x));
		for (double x = 25; x <= 30; x += 0.5)
			r.anotar(em(x));
		assertEquals(10, r.andado(), 1.0e-6);
		assertNull(r.pulo(0, 4));
		assertEquals(em(25), r.pulo(4, 5.4));
		assertNull(r.pulo(5.1, 9), "já pulou");
		assertEquals(4.5, r.em(4.5).x, 0.05);
		assertEquals(25.5, r.em(5.5).x, 0.05);
	}

	@Test
	void quandoOPrimeiroSaiMandaOSegundo() {
		final Rastro r = new Rastro();
		for (double x = 0; x <= 12; x += 0.5)
			r.anotar(em(x));
		r.cortar(8);
		assertEquals(8, r.andado(), 1.0e-6);
		r.anotar(new Vec3(8, 64, 1));
		assertEquals(9, r.andado(), 1.0e-6);
	}

	// ---------------------------------------------------------------- o que fica guardado

	private static JsonElement gravado(Viagem v) {
		return Viagem.CODEC.encodeStart(JsonOps.INSTANCE, v).getOrThrow();
	}

	@Test
	void aViagemVoltaIgualDepoisDeFecharOMundo() {
		final Especie taturico = Revoada.viajantes().getFirst();
		final UUID ana = new UUID(1, 1), bia = new UUID(2, 2);
		final List<Membro> doze = java.util.stream.IntStream.range(0, 12).mapToObj(i -> new Membro(i, Individuo.novo(taturico, RandomSource.create(i), 10 + i))).toList();
		final Viagem v = new Viagem(9, taturico.id(), new Rota(LARGO, LARGO.east(400), 1000, 9000), doze, Map.of(), false, false)
				.com(ana, 0).com(bia, 2).com(ana, 1).sem(4).cantaram();
		final Viagem volta = Viagem.CODEC.parse(JsonOps.INSTANCE, gravado(v)).getOrThrow();
		assertEquals(gravado(v), gravado(volta));
		assertEquals(Map.of(ana, 1, bia, 2), volta.pegou());
		assertEquals(11, volta.restam().size());
		assertTrue(volta.restam().stream().noneMatch(m -> m.vaga() == 4));
		assertEquals(15, volta.restam().get(4).quem().nivel(), "a quinta vaga da fila agora é do sexto, que segue o mesmo");
		assertTrue(volta.cantou());
		assertFalse(volta.acabou());
		assertTrue(Viagem.CODEC.parse(JsonOps.INSTANCE, gravado(volta.noFim())).getOrThrow().acabou());
	}

	/** Guardada por uma versão que não sabia quem pegou, nem se já cantaram. */
	@Test
	void aViagemSemOsCamposNovosTambemAbre() {
		final var j = gravado(new Viagem(9, "taturico", new Rota(LARGO, LARGO.east(400), 1000, 9000), List.of(), Map.of(), true, true)).getAsJsonObject();
		for (String campo : List.of("pegou", "cantou", "acabou"))
			j.remove(campo);
		final Viagem v = Viagem.CODEC.parse(JsonOps.INSTANCE, j).getOrThrow();
		assertNotNull(v.pegou());
		assertFalse(v.cantou() || v.acabou());
	}
}
