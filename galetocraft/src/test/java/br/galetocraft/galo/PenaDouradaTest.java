package br.galetocraft.galo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mundo.PenaDourada;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** A marca do galeto de pena dourada: sorteio, o que é salvo, as cópias, a força igual e o espaço entre uma pena e outra. */
@ExtendWith(MinecraftLigado.class)
class PenaDouradaTest {
	private static final Especie ESPINHOCO = DadosGaletocraft.get().especie("espinhoco");

	private static Individuo galeto(boolean marca) {
		final Individuo i = Individuo.novo(ESPINHOCO, RandomSource.create(7), 20);
		i.definirPenaDourada(marca);
		return i;
	}

	private static JsonObject json(Individuo i) {
		return Individuo.CODEC.encodeStart(JsonOps.INSTANCE, i).getOrThrow().getAsJsonObject();
	}

	private static Individuo doJson(JsonObject o) {
		return Individuo.CODEC.parse(JsonOps.INSTANCE, o).getOrThrow();
	}

	@Test
	void vaiEVoltaDoBandoSalvo() {
		assertTrue(doJson(json(galeto(true))).penaDourada());
		assertFalse(doJson(json(galeto(false))).penaDourada());
		assertFalse(json(galeto(false)).has("pena_dourada"), "quem não tem não ocupa lugar no arquivo");
		assertEquals(json(galeto(true)), json(doJson(json(galeto(true)))), "o resto dele também volta igual");
	}

	@Test
	void galetoAntigoFicaSem() {
		// como a versão 0.1.0 gravava
		final Individuo velho = doJson(JsonParser.parseString("{\"nivel\":12,\"xp\":900,\"sexo\":\"FEMEA\",\"ivs\":[1,2,3,4,5,6],\"evs\":[0,0,0,0,0,0]}").getAsJsonObject());
		assertFalse(velho.penaDourada());
		assertEquals(2, velho.sangue(Atributo.values()[1]));
		final CompoundTag nbt = new CompoundTag();
		nbt.putInt("nivel", 9);
		assertFalse(doMundo(nbt).penaDourada());
	}

	private static Individuo doMundo(CompoundTag nbt) {
		return Individuo.ler(TagValueInput.create(ProblemReporter.DISCARDING, HolderLookup.Provider.create(java.util.stream.Stream.empty()), nbt));
	}

	private static CompoundTag noMundo(Individuo i) {
		final TagValueOutput saida = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
		i.salvar(saida);
		return saida.buildResult();
	}

	@Test
	void vaiEVoltaDoMundoSalvo() {
		assertTrue(doMundo(noMundo(galeto(true))).penaDourada());
		assertFalse(doMundo(noMundo(galeto(false))).penaDourada());
		assertFalse(noMundo(galeto(false)).contains("pena_dourada"));
	}

	@Test
	void aCopiaLevaAMarca() {
		final Individuo dono = galeto(true), copia = dono.copia();
		assertTrue(copia.penaDourada());
		copia.definirPenaDourada(false);
		assertTrue(dono.penaDourada());
		assertFalse(galeto(false).copia().penaDourada());
	}

	@Test
	void umEmCemNoMatoENenhumForaDele() {
		assertEquals(100, PenaDourada.N.umEm());
		final RandomSource rnd = RandomSource.create(2312);
		int marcados = 0;
		for (int i = 0; i < 100_000; i++) {
			final Individuo novo = galeto(false);
			novo.sortearPenaDourada(rnd, PenaDourada.N.umEm());
			marcados += novo.penaDourada() ? 1 : 0;
		}
		assertEquals(1000, marcados, 100, "um em cada 100");
		// Mestre, galista, escada, espantalho, estreia e o inicial nascem por aqui, sem sorteio
		for (Especie e : DadosGaletocraft.get().especies())
			for (int i = 0; i < 500; i++)
				assertFalse(Individuo.novo(e, rnd, 10).penaDourada() || Individuo.selvagem(e, rnd).penaDourada());
	}

	@Test
	void aForcaEIgual() {
		for (Especie e : DadosGaletocraft.get().especies())
			for (int nivel : new int[] { 1, 12, 50, 100 }) {
				final Individuo comum = Individuo.novo(e, RandomSource.create(nivel), nivel), dourado = comum.copia();
				dourado.definirPenaDourada(true);
				for (Atributo a : Atributo.values())
					assertEquals(comum.atributo(e, a), dourado.atributo(e, a), e.id() + " " + a);
				final JsonObject j = json(dourado);
				j.remove("pena_dourada");
				assertEquals(json(comum), j, "a marca é a única diferença");
				comum.ganharXp(5000);
				dourado.ganharXp(5000);
				assertEquals(comum.nivel(), dourado.nivel());
				assertEquals(comum.xp(), dourado.xp());
			}
	}

	/** Quantas penas caem neste caminho, um passo por tick. */
	private static int penas(PenaDourada.Rastro r, Vec3 de, Vec3 passo, int ticks, boolean comJogador) {
		final RandomSource rnd = RandomSource.create(3);
		int n = 0;
		for (int i = 0; i <= ticks; i++) {
			final Vec3 rumo = r.andou(de.add(passo.scale(i)), comJogador, rnd);
			if (rumo != null) {
				n++;
				assertEquals(0, rumo.y);
			}
		}
		return n;
	}

	@Test
	void umaPenaACadaPassoLargo() {
		final double[] p = PenaDourada.N.passo(), j = PenaDourada.N.passoDoJogador();
		final int andando = penas(new PenaDourada.Rastro(), Vec3.ZERO, new Vec3(0.08, 0, 0.06), 1200, false); // 120 blocos
		assertTrue(andando >= 120 / (p[1] + 0.1) - 1 && andando <= 120 / p[0], andando + " penas em 120 blocos");
		final int noBraco = penas(new PenaDourada.Rastro(), Vec3.ZERO, new Vec3(0.2, 0, 0), 600, true);
		assertTrue(noBraco >= 120 / (j[1] + 0.2) - 1 && noBraco <= 120 / j[0], noBraco + " penas em 120 blocos no braço");
		assertTrue(noBraco < andando / 2);
		assertEquals(0, penas(new PenaDourada.Rastro(), new Vec3(4, 5, 6), Vec3.ZERO, 1200, false), "parado, nenhuma");
	}

	@Test
	void oRumoEParaOndeEleVaiETeleporteNaoEPasso() {
		final RandomSource rnd = RandomSource.create(1);
		final PenaDourada.Rastro r = new PenaDourada.Rastro();
		assertNull(r.andou(Vec3.ZERO, false, rnd));
		assertNull(r.andou(new Vec3(300, 0, 0), false, rnd), "teleporte");
		Vec3 rumo = null;
		for (int i = 1; i <= 20 && rumo == null; i++)
			rumo = r.andou(new Vec3(300 - i * 0.2, 0, 0), false, rnd);
		assertNotEquals(null, rumo);
		assertEquals(-1, rumo.x, 1e-6);
		// pular no lugar com um deles no braço não é andar; de vara em vara, é
		assertEquals(0, penas(new PenaDourada.Rastro(), Vec3.ZERO, new Vec3(0, 0.3, 0), 100, true));
		assertTrue(penas(new PenaDourada.Rastro(), Vec3.ZERO, new Vec3(0, 0.3, 0), 100, false) > 10);
	}
}
