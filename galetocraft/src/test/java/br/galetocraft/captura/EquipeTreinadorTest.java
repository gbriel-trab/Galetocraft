package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** A equipe salva no jogador: mundo antigo continua abrindo, e cada mudança mexe só no que devia. */
class EquipeTreinadorTest {
	private static final RandomSource RND = RandomSource.create(7);

	private static EquipeTreinador.Guardado galeto(String especie, int nivel) {
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RND, nivel));
	}

	private static EquipeTreinador equipe(int quantos) {
		EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
		for (int i = 0; i < quantos; i++)
			eq = eq.comCapturado(galeto("taturico", 5 + i));
		return eq;
	}

	private static JsonElement gravar(EquipeTreinador eq) {
		return EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, eq).getOrThrow();
	}

	@Test
	void galetoSalvoAntesDaMemoriaContinuaAbrindo() {
		final JsonObject salvo = gravar(equipe(1)).getAsJsonObject();
		salvo.getAsJsonArray("equipe").get(0).getAsJsonObject().remove("memoria");
		final EquipeTreinador.Guardado g = EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow().equipe().get(0);
		assertEquals(Memoria.NOVA, g.memoria());
		assertEquals("", g.individuo().golpeDeCompadre());
		assertEquals(5, g.individuo().nivel());
	}

	@Test
	void memoriaEGolpeDeCompadreVaoEVoltamDoArquivo() {
		final EquipeTreinador antes = equipe(2);
		final UUID id = antes.equipe().get(1).id();
		antes.equipe().get(1).individuo().aprenderComCompadre("sopro_teste");
		final EquipeTreinador mudada = antes.mudar(id, g -> g.comMemoria(new Memoria("#teimoso", true, true, false, "minecraft:savanna", 12, 3, 2, "Zeca")));
		final EquipeTreinador lida = EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, gravar(mudada)).getOrThrow();
		assertEquals(new Memoria("#teimoso", true, true, false, "minecraft:savanna", 12, 3, 2, "Zeca"), lida.achar(id).memoria());
		assertEquals("sopro_teste", lida.achar(id).individuo().golpeDeCompadre());
		assertEquals(Memoria.NOVA, lida.equipe().get(0).memoria());
	}

	@Test
	void acharMudarESem() {
		final EquipeTreinador eq = equipe(EquipeTreinador.VAGAS_EQUIPE + 2);
		assertEquals(2, eq.reservas().size());
		final UUID reserva = eq.reservas().get(1).id();
		assertEquals(reserva, eq.achar(reserva).id());
		assertNull(eq.achar(UUID.randomUUID()));
		assertEquals(5 + EquipeTreinador.VAGAS_EQUIPE + 1, eq.maiorNivel());
		final EquipeTreinador menos = eq.sem(reserva);
		assertNotNull(menos);
		assertEquals(eq.total() - 1, menos.total());
		assertNull(menos.achar(reserva));
		assertNull(eq.sem(UUID.randomUUID()));
		final EquipeTreinador um = equipe(1);
		assertNull(um.sem(um.equipe().get(0).id()), "o último do bando não sai");
	}

	@Test
	void oInicialFicaMarcadoENaoSeRepete() {
		final EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, false).comInicial(galeto("pirococo", 1));
		assertTrue(eq.equipe().get(0).memoria().inicial());
		assertFalse(eq.comCapturado(galeto("taturico", 3)).equipe().get(1).memoria().inicial());
	}

	@Test
	void copiaDoIndividuoEIndependente() {
		final Individuo a = Individuo.novo(DadosGaletocraft.get().especie("pirococo"), RND, 20);
		a.escolherGolpes(List.of("x", "y"));
		a.aprenderComCompadre("z");
		final Individuo b = a.copia();
		assertNotSame(a, b);
		assertEquals(a.golpesEscolhidos(), b.golpesEscolhidos());
		assertEquals("z", b.golpeDeCompadre());
		for (Atributo t : Atributo.values())
			assertEquals(a.sangue(t), b.sangue(t));
		b.definirNivel(50);
		b.ganharTempera(Atributo.HP, 30);
		b.escolherGolpes(List.of("w"));
		assertEquals(20, a.nivel());
		assertEquals(0, a.tempera(Atributo.HP));
		assertEquals(List.of("x", "y"), a.golpesEscolhidos());
	}

	@Test
	void apelidoLimpo() {
		assertEquals("Zé do Ovo", Apelidos.limpar("  Zé   do Ovo "));
		assertEquals("cVermelho", Apelidos.limpar("#\u00a7cVermelho"));
		assertEquals(Apelidos.TAMANHO, Apelidos.limpar("a".repeat(60)).length());
		assertEquals("", Apelidos.limpar(null));
	}

	@Test
	void trocadoGuardaSoOPrimeiroDono() {
		final Memoria m = Memoria.NOVA.comFavorito(true).trocadoPor("Zeca");
		assertEquals("Zeca", m.primeiroDono());
		assertFalse(m.favorito());
		assertEquals("Zeca", m.trocadoPor("Bia").primeiroDono());
	}
}
