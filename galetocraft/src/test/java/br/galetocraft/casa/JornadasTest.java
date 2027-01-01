package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.util.RandomSource;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.trabalho.base.Base;
import br.galetocraft.trabalho.base.BaseRegras;

/** As viagens: o que cada um traz, quem é de lá e o que fica guardado. */
class JornadasTest {
	private static Guardado galeto(String id) {
		return new Guardado(UUID.nameUUIDFromBytes(id.getBytes()), id, Individuo.novo(DadosGaletocraft.get().especie(id), RandomSource.create(7), 10));
	}

	@Test
	void osTresJuntosTrazemDeTudo() {
		for (Regiao r : Regioes.todas()) {
			final List<Guardado> foram = List.of(galeto("taturico"), galeto("polvoco"), galeto("quartzalo"));
			for (int comeca = 0; comeca < 3; comeca++) {
				final List<Balaio.Presente> l = Jornadas.trazer(r, foram, comeca);
				assertEquals(3, l.stream().map(p -> p.item().getItem()).collect(Collectors.toSet()).size(), r.id() + ": três coisas diferentes");
				for (int i = 0; i < 3; i++)
					assertEquals(r.traz().get((comeca + i) % 3).quantos() * (Jornadas.deLa(foram.get(i), r) ? 2 : 1), l.get(i).item().getCount(), r.id() + ", o dobro só para quem é de lá");
			}
		}
	}

	@Test
	void emTodaRegiaoHaQuemRendaODobro() {
		for (Regiao r : Regioes.todas()) {
			final Collection<String> dela = HabitatGaletos.daRegiao(r);
			assertTrue(!dela.isEmpty(), r.id());
			dela.forEach(id -> assertTrue(Jornadas.deLa(galeto(id), r), id));
		}
		assertTrue(IntStream.of(BaseRegras.jornada().galetos(), BaseRegras.jornada().servicos()).allMatch(n -> n > 0) && BaseRegras.jornada().pista() <= 100);
	}

	@Test
	void aViagemFicaGuardada() {
		final Jornada j = new Jornada("neve", List.of(new UUID(1, 2)), 12, false);
		assertEquals(j, Jornada.CODEC.parse(JsonOps.INSTANCE, Jornada.CODEC.encodeStart(JsonOps.INSTANCE, j).getOrThrow()).getOrThrow());
		assertTrue(j.deVolta().voltou());
	}

	/** O nome e o foco vão junto com a base, e um mundo antigo, que não os tem, abre sem eles. */
	@Test
	void oNomeEOFocoFicamNaBase() {
		final Base b = Base.NOVA.comNome("Terreiro do Sol").comFoco("lenha").noNivel(3);
		assertEquals(b, Base.CODEC.parse(JsonOps.INSTANCE, Base.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow()).getOrThrow());
		assertEquals("", Base.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow().nome());
		assertEquals("", Base.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow().foco());
		assertEquals(NomeDoTerreiro.TAMANHO, NomeDoTerreiro.limpar("x".repeat(40)).length(), "nome comprido é cortado");
		assertEquals("Ninho Alto", NomeDoTerreiro.limpar("  Ninho   Alto "));
	}

	/** O lugar no mapa de antes era só a posição: um mundo antigo ainda abre. */
	@Test
	void oMapaAntigoAindaAbre() {
		final net.minecraft.core.GlobalPos onde = net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.OVERWORLD, new net.minecraft.core.BlockPos(4, 70, -9));
		final var antigo = net.minecraft.core.GlobalPos.CODEC.encodeStart(JsonOps.INSTANCE, onde).getOrThrow();
		assertEquals(new Moradores.Anotado(onde, ""), Moradores.Anotado.CODEC.parse(JsonOps.INSTANCE, antigo).getOrThrow());
		final Moradores.Anotado novo = new Moradores.Anotado(onde, "Ninho Alto");
		assertEquals(novo, Moradores.Anotado.CODEC.parse(JsonOps.INSTANCE, Moradores.Anotado.CODEC.encodeStart(JsonOps.INSTANCE, novo).getOrThrow()).getOrThrow());
	}
}
