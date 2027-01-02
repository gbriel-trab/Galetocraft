package br.galetocraft.teste.cena;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mato.vida.Turma;
import br.galetocraft.spawn.Visitas;
import net.minecraft.world.phys.Vec3;

/**
 * O mato cheio: as turmas chegam sozinhas, em volta de quem joga, e vivem: passeiam atrás do chefe, brincam, ciscam, bebem, medem
 * forças, chegam perto por curiosidade e debandam juntas.
 */
public final class TurmasCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		Relogio.comandos(palco, "fill -20 -60 -20 20 -50 20 minecraft:air", "time set 1000", "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 10");
		Relogio.bioma(palco, "savanna", 80);
		chegam();
		vivem();
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 0");
		debandam();
		semChefe();
		Relogio.comandos(palco, "gamerule spawn_mobs false");
		palco.limpar();
	}

	private List<GaloEntity> mato(net.minecraft.server.level.ServerPlayer p) {
		return Visitas.doJogador(p);
	}

	private void chegam() {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.VAZIA)); // quem está começando: o mato responde ao Bando
		palco.comando("tp @p 0.5 -60 0.5 0 8");
		final int em30 = contar(600);
		palco.log("em meio minuto: " + em30);
		palco.conferir(em30 >= 8, "em meio minuto o mato em volta já tem gente: " + em30);
		final int cheio = contar(1200);
		palco.conferir(cheio >= 12 && cheio <= 20, "e em um minuto e meio está cheio, sem passar do teto: " + cheio);
		palco.fazerNoServidor(p -> {
			final Map<UUID, List<GaloEntity>> turmas = mato(p).stream().filter(g -> g.turma() != null).collect(Collectors.groupingBy(GaloEntity::turma));
			final Map<String, Integer> especies = new TreeMap<>();
			mato(p).forEach(g -> especies.merge(g.especie(), 1, Integer::sum));
			palco.log("espécies: " + especies + "; turmas: " + turmas.values().stream().map(List::size).toList());
			palco.conferir(turmas.values().stream().allMatch(t -> t.size() <= 2 && t.stream().anyMatch(g -> g.dadosEspecie().primeiraForma())), "quem está começando só encontra mãe e filhote juntos, e não uma turma (" + turmas.size() + " duplas)");
			palco.conferir(especies.size() >= 4, "e há várias espécies em volta: " + especies);
			palco.conferir(mato(p).stream().allMatch(g -> g.individuo().nivel() <= 20), "perto do começo do mundo ninguém é forte demais: "
					+ mato(p).stream().map(g -> g.individuo().nivel()).sorted().toList());
		});
		palco.foto("1_cheio");
		for (int giro : new int[] { 90, 180, 270 }) {
			palco.comando("tp @p 0.5 -60 0.5 " + giro + " 8");
			palco.esperar(12);
			palco.foto("1_cheio_" + giro);
		}
		palco.comando("tp @p 0.5 -28 0.5 0 40");
		palco.esperar(3);
		palco.foto("1_do_alto");
		palco.comando("tp @p 0.5 -60 0.5 0 8");
	}

	private int contar(int ticks) {
		palco.esperar(ticks);
		return palco.noServidor(p -> mato(p).size());
	}

	/** Dois minutos de vida: tudo o que eles fazem tem de aparecer sozinho. */
	private void vivem() {
		// quatro poças, e nada na mão: a Pena espanta a curiosidade
		for (int[] o : new int[][] { { 9, 9 }, { -14, 10 }, { 12, -16 }, { -12, -12 } }) {
			palco.comando("fill " + o[0] + " -62 " + o[1] + " " + (o[0] + 4) + " -62 " + (o[1] + 4) + " minecraft:clay");
			palco.comando("fill " + o[0] + " -61 " + o[1] + " " + (o[0] + 4) + " -61 " + (o[1] + 4) + " minecraft:water");
		}
		palco.comando("clear @p");
		final Set<String> visto = new HashSet<>();
		final Map<UUID, Vec3> antes = new HashMap<>();
		palco.fazerNoServidor(p -> mato(p).forEach(g -> antes.put(g.getUUID(), g.position())));
		double pior = 0;
		int medidas = 0, colados = 0;
		final List<Double> folgas = new java.util.ArrayList<>();
		for (int i = 0; i < 240; i++) {
			palco.esperar(10);
			final List<String> agora = palco.noServidor(p -> mato(p).stream().flatMap(g -> g.objetivos().stream()).distinct().toList());
			for (String s : agora)
				if (visto.add(s)) {
					palco.log("aos " + i / 2 + " s: " + s);
					olharPara(s);
				}
			// a que distância está o vizinho mais perto de cada um, fora a família, quem brinca e quem briga
			final List<Double> agoraMesmo = palco.noServidor(p -> mato(p).stream().filter(g -> g.brincadeira == null)
					.map(g -> mato(p).stream().filter(o -> o != g && o.brincadeira == null && (g.turma() == null || !g.turma().equals(o.turma()))).mapToDouble(o -> o.distanceTo(g)).min().orElse(99)).toList());
			medidas += agoraMesmo.size();
			colados += (int) agoraMesmo.stream().filter(d -> d < 3).count();
			folgas.addAll(agoraMesmo);
			pior = Math.max(pior, palco.noServidor(p -> (double) p.level().getServer().getAverageTickTimeNanos() / 1e6));
		}
		if (!visto.contains("CuriosoGoal")) { // ninguém passou perto o bastante: com três a dez blocos, um deles tem de vir ver
			palco.comando("tp @p 0.5 -60 0.5 0 8");
			for (int i = 0; i < 3; i++)
				RinhaNoPalco.indomado(palco, "garnaparte:" + (5 + i), -5 + i * 5, 10.5);
			if (palco.esperarAte(1800, () -> palco.noServidor(p -> mato(p).stream().anyMatch(g -> g.objetivos().contains("CuriosoGoal")))))
				visto.add("CuriosoGoal");
		}
		if (!visto.contains("BeberGoal")) { // ninguém passou perto das poças: com a água a poucos blocos, um deles tem de ir beber
			palco.comando("tp @p 0.5 -60 0.5 0 8");
			for (int i = 0; i < 3; i++)
				RinhaNoPalco.indomado(palco, "garnaparte:" + (5 + i), 6 + i * 3, 7);
			if (palco.esperarAte(1800, () -> palco.noServidor(p -> mato(p).stream().anyMatch(g -> g.objetivos().contains("BeberGoal")))))
				visto.add("BeberGoal");
		}
		for (String s : List.of("CiscarGoal", "PegaPegaGoal", "BeberGoal", "PassearGoal", "BrigaGoal", "CuriosoGoal"))
			palco.conferir(visto.contains(s), "em dois minutos aconteceu sozinho: " + s);
		folgas.sort(null);
		palco.log(String.format(java.util.Locale.ROOT, "o vizinho mais perto: metade a mais de %.1f blocos; um em cada dez a menos de %.1f", folgas.get(folgas.size() / 2), folgas.get(folgas.size() / 10)));
		palco.conferir(medidas > 100 && colados < medidas * 0.05, "ninguém fica por cima de ninguém: " + colados + " de " + medidas + " vezes a menos de 3 blocos de outro");
		palco.conferir(folgas.get(folgas.size() / 2) >= 8, "e metade deles está a oito blocos ou mais do vizinho mais perto");
		final long andaram = palco.noServidor(p -> mato(p).stream().filter(g -> antes.containsKey(g.getUUID()) && antes.get(g.getUUID()).distanceTo(g.position()) > 3).count());
		palco.conferir(andaram >= 5, "eles não ficam plantados: " + andaram + " saíram do lugar");
		palco.conferir(pior < 25, String.format(java.util.Locale.ROOT, "e o jogo não pesa: %.1f ms por tick no pior momento (o limite do jogo é 50)", pior));
	}

	/** Chega perto de quem está fazendo isto e tira fotos. */
	private void olharPara(String oque) {
		if (oque.equals("SeguirChefeGoal") || oque.equals("PassearGoal"))
			return;
		final double[] onde = palco.noServidor(p -> mato(p).stream().filter(g -> g.objetivos().contains(oque)).findFirst().map(g -> new double[] { g.getX(), g.getY(), g.getZ() }).orElse(null));
		if (onde == null || oque.equals("CuriosoGoal")) {
			if (onde != null)
				for (int i = 0; i < 4; i++) {
					final double[] c = palco.noServidor(p -> mato(p).stream().filter(g -> g.objetivos().contains(oque)).findFirst().map(g -> new double[] { g.getX(), g.getY(), g.getZ() }).orElse(null));
					if (c == null)
						break;
					virar(c);
					palco.esperar(20);
					palco.foto("2_curioso_" + i);
				}
			return;
		}
		palco.comando(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f", onde[0] - 4.5, onde[1] + 2, onde[2] - 4.5, onde[0], onde[1] + 0.5, onde[2]));
		palco.comando("gamemode spectator @p");
		for (int i = 0; i < (oque.equals("BrigaGoal") ? 8 : 4); i++) {
			palco.esperar(oque.equals("BrigaGoal") ? 40 : 9);
			palco.foto("2_" + oque.replace("Goal", "").toLowerCase(java.util.Locale.ROOT) + "_" + i);
		}
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 0.5 0 8");
	}

	private void virar(double[] c) {
		palco.comando(String.format(java.util.Locale.ROOT, "execute as @p at @s run tp @s ~ ~ ~ facing %.2f %.2f %.2f", c[0], c[1] + 0.4, c[2]));
	}

	private List<UUID> tres() {
		palco.limpar();
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		final List<UUID> ids = new java.util.ArrayList<>();
		for (int i = 0; i < 4; i++)
			ids.add(RinhaNoPalco.indomado(palco, "garnaparte:" + (9 - i), 0.5 + i * 1.5, 5.5 + i % 2));
		palco.fazerNoServidor(p -> ids.forEach(i -> RinhaNoPalco.achar(p, i).entrarNaTurma(ids.getFirst())));
		palco.esperar(10);
		return ids;
	}

	private void debandam() {
		final List<UUID> ids = tres();
		palco.foto("3_turma");
		palco.fazerNoServidor(p -> p.attack(RinhaNoPalco.achar(p, ids.get(1))));
		palco.esperar(6);
		palco.log("depois do tapa: " + palco.noServidor(p -> ids.stream().map(i -> RinhaNoPalco.achar(p, i))
				.map(g -> g.papel() + (g.isAssustado() ? " corre" : " parado") + (g.turma() == null ? " sozinho" : "") + (g.bravo() ? " bravo" : "") + (g.preso() ? " preso" : "") + (g.isPassenger() ? " montado" : "")
						+ " a " + Math.round(g.distanceTo(RinhaNoPalco.achar(p, ids.get(1))))).toList()));
		palco.conferir(palco.noServidor(p -> ids.stream().allMatch(i -> RinhaNoPalco.achar(p, i).isAssustado())), "bateu num, a turma toda corre");
		palco.foto("3_debandada");
		palco.esperar(160);
		palco.conferir(palco.noServidor(p -> ids.stream().allMatch(i -> RinhaNoPalco.achar(p, i) != null && RinhaNoPalco.achar(p, i).getHealth() == RinhaNoPalco.achar(p, i).getMaxHealth())), "e ninguém se machuca");
	}

	private void semChefe() {
		final List<UUID> ids = tres();
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, ids.getFirst()).discard());
		palco.esperarAte(600, () -> palco.noServidor(p -> ids.subList(1, 4).stream().noneMatch(i -> ids.getFirst().equals(RinhaNoPalco.achar(p, i).turma()))));
		final UUID novo = palco.noServidor(p -> RinhaNoPalco.achar(p, ids.get(3)).turma());
		palco.conferirIgual(ids.get(1), novo, "sem o chefe, assume o mais forte dos que ficaram");
		palco.conferir(palco.noServidor(p -> ids.subList(1, 4).stream().allMatch(i -> RinhaNoPalco.achar(p, i).papel() == Papel.MATO && ids.get(1).equals(RinhaNoPalco.achar(p, i).turma()))), "e os três o seguem");
	}
}
