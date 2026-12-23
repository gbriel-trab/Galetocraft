package br.galetocraft.lacos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.lacos.Troca.Feita;
import net.minecraft.util.RandomSource;

/**
 * O pior defeito possível deste mod é um galeto sumir ou virar dois. Aqui três jogadores fazem de tudo ao acaso (capturar,
 * guardar, trazer, mudar a ordem, trocar de Bando, favoritar, soltar, trocar entre si, ganhar XP, dividir a espiga, salvar e
 * carregar), com pedidos certos e errados, e a cada passo todos os galetos têm que estar no lugar certo, uma vez só, e só muda
 * quem devia mudar.
 */
class NenhumGaletoSomeTest {
	private static final int VIDAS = 400, PASSOS = 250, JOGADORES = 3;
	private static final String[] ESPECIES = { "taturico", "vagalo", "wukoco", "quetzalcoco", "pirococo" };

	private final RandomSource rnd = RandomSource.create(20261223);
	private final EquipeTreinador[] times = new EquipeTreinador[JOGADORES];
	private final List<List<UUID>> prontos = new ArrayList<>();
	/** O que cada galeto é e com quem ele tem que estar. */
	private final Map<UUID, String> deQuem = new HashMap<>(), comoEra = new HashMap<>();
	private int trocas, soltos, espigas;

	@Test
	void depoisDeMilharesDePassosTodosEstaoNoLugarUmaVezSo() {
		for (int vida = 0; vida < VIDAS; vida++) {
			deQuem.clear();
			comoEra.clear();
			prontos.clear();
			for (int j = 0; j < JOGADORES; j++) {
				times[j] = new EquipeTreinador(List.of(), List.of(), true, false);
				prontos.add(List.of());
				capturar(j, rnd.nextBoolean());
			}
			for (int passo = 0; passo < PASSOS; passo++) {
				passo(rnd.nextInt(JOGADORES));
				conferir(vida, passo);
			}
		}
		assertTrue(trocas > 1000 && soltos > 1000 && espigas > 1000,
				"o sorteio fez de tudo: " + trocas + " trocas, " + soltos + " soltos e " + espigas + " espigas");
	}

	private void capturar(int j, boolean inicial) {
		final String especie = ESPECIES[rnd.nextInt(ESPECIES.length)];
		final Especie esp = DadosGaletocraft.get().especie(especie);
		final Individuo ind = Individuo.novo(esp, rnd, 1 + rnd.nextInt(100));
		// um galeto com história: a Têmpera e o golpe de Mestre também têm de atravessar trocas e espigas
		ind.ganharTempera(Atributo.values()[rnd.nextInt(Atributo.values().length)], 10 * (1 + rnd.nextInt(10)));
		Aprendizado.get().porMestre(esp.numero()).stream().findFirst().ifPresent(i -> ind.aprenderComMestre(i.id()));
		final Guardado g = new Guardado(UUID.randomUUID(), especie, ind);
		times[j] = inicial && !times[j].escolheuInicial() ? times[j].comInicial(g) : times[j].comCapturado(g);
		deQuem.put(g.id(), "j" + j);
		comoEra.put(g.id(), retrato(g));
	}

	private void passo(int j) {
		final EquipeTreinador eq = times[j];
		// às vezes o pedido é de um galeto que não é dele, como faria um cliente mentiroso ou atrasado
		final UUID a = qualquer(rnd.nextInt(8) == 0 ? rnd.nextInt(JOGADORES) : j);
		UUID b = qualquer(rnd.nextInt(8) == 0 ? rnd.nextInt(JOGADORES) : j);
		switch (rnd.nextInt(14)) {
			case 0, 1 -> capturar(j, rnd.nextInt(4) == 0);
			case 2 -> ficar(j, eq.trocar(a, b));
			case 3 -> ficar(j, eq.levarAoBando(a));
			case 4 -> ficar(j, eq.guardarNoPlantel(a));
			case 5 -> ficar(j, eq.porNaFrente(a));
			case 6 -> ficar(j, eq.favoritar(a));
			case 7 -> prontos.set(j, List.of(a, b, a, UUID.randomUUID(), qualquer(j), qualquer(j), qualquer(j), qualquer(j)));
			case 8 -> ficar(j, eq.comBando(prontos.get(j)));
			case 9 -> { // soltar no mato
				final EquipeTreinador depois = eq.sem(a);
				if (depois != null) {
					deQuem.remove(a);
					soltos++;
				}
				ficar(j, depois);
			}
			case 10 -> { // trocar com outro jogador
				final int k = (j + 1 + rnd.nextInt(JOGADORES - 1)) % JOGADORES;
				final Feita f = Troca.trocar(eq, a, "j" + j, times[k], b = qualquer(k), "j" + k);
				if (f != null) {
					times[j] = f.um();
					times[k] = f.outro();
					deQuem.put(a, "j" + k);
					deQuem.put(b, "j" + j);
					trocas++;
				}
			}
			case 11 -> { // XP da Rinha: muda o indivíduo no lugar, como faz o jogo
				final Guardado g = eq.achar(a);
				if (g != null) {
					g.individuo().ganharXp(rnd.nextInt(5000));
					comoEra.put(a, retrato(g));
					ficar(j, eq.copia());
				}
			}
			case 12 -> { // compadres de espiga
				final Guardado um = eq.achar(a), outro = eq.achar(b);
				final Compadres.Dividir d = new Compadres.Dividir(a, b, licao(um, outro), licao(outro, um));
				final EquipeTreinador depois = Compadres.aplicar(eq, d);
				if (depois != null) {
					for (UUID id : List.of(a, b)) {
						assertEquals(semGolpes(eq.achar(id)), semGolpes(depois.achar(id)), "a espiga só mexe nos golpes");
						assertEquals(id.equals(a) ? d.ensinaOutro() : d.ensinaUm(), depois.achar(id).individuo().golpeDeCompadre());
						comoEra.put(id, retrato(depois.achar(id)));
					}
					espigas++;
				}
				ficar(j, depois);
			}
			default -> { // fechar e abrir o mundo
				final JsonElement salvo = EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, eq).getOrThrow();
				times[j] = EquipeTreinador.CODEC.parse(JsonOps.INSTANCE, salvo).getOrThrow();
			}
		}
	}

	/** Um golpe que ele pode ensinar ao outro (ou um inventado, se não há nenhum). */
	private String licao(Guardado professor, Guardado aluno) {
		final List<Aprendizado.Item> l = professor == null || aluno == null ? List.of() : Compadres.ensina(professor, aluno);
		return l.isEmpty() ? "golpe_inventado" : l.get(rnd.nextInt(l.size())).id();
	}

	private static String semGolpes(Guardado g) {
		final JsonObject ind = Individuo.CODEC.encodeStart(JsonOps.INSTANCE, g.individuo()).getOrThrow().getAsJsonObject();
		List.of("golpes", "compadre", "compadre_de").forEach(ind::remove);
		return g.id() + " " + g.especie() + " " + ind + " " + g.memoria();
	}

	private void ficar(int j, EquipeTreinador depois) {
		if (depois != null)
			times[j] = depois;
	}

	private UUID qualquer(int j) {
		final List<Guardado> l = times[j].todos();
		return l.get(rnd.nextInt(l.size())).id();
	}

	private static String retrato(Guardado g) {
		return g.especie() + " " + Individuo.CODEC.encodeStart(JsonOps.INSTANCE, g.individuo()).getOrThrow();
	}

	private void conferir(int vida, int passo) {
		final String onde = "vida " + vida + ", passo " + passo;
		final Map<UUID, String> achados = new HashMap<>();
		for (int j = 0; j < JOGADORES; j++) {
			assertTrue(!times[j].equipe().isEmpty() && times[j].equipe().size() <= EquipeTreinador.VAGAS_EQUIPE, onde + ": Bando com " + times[j].equipe().size());
			for (Guardado g : times[j].todos()) {
				assertNull(achados.put(g.id(), "j" + j), onde + ": galeto em dobro");
				if (passo % 50 == 0)
					assertEquals(comoEra.get(g.id()), retrato(g), onde + ": o galeto mudou");
			}
		}
		assertEquals(deQuem, achados, onde);
	}
}
