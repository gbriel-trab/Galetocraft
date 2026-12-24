package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem mora: de dia passeia devagar entre a porta de casa e a praça, à tardinha senta na calçada, com chuva ou de noite entra. Se
 * tem Rinha na praça, vai para a beira da roda.
 */
final class Morador extends Rotina {
	/** Só passeia até aqui de casa. */
	private static final double PERTO = 52;
	/** Quem assiste a uma Rinha fica fora da roda e da arquibancada, mas não longe. */
	private static final double DA_RODA = 9.6, ATE_A_RODA = 20;
	private static final int TARDINHA = 11200;

	private boolean assistindo;

	Morador(PovoEntity eu, LugarMemoria casa, int vaga) {
		super(eu, casa, vaga);
	}

	/** Esta pessoa está na rua a esta hora? Cada uma tem a sua hora de levantar e de se recolher, e ninguém passeia na chuva. */
	static boolean saiDeCasa(ServerLevel mundo, LugarMemoria casa, int vaga, int hora) {
		final int sorte = (int) Math.floorMod(casa.semente(vaga) >>> 9, 3000L);
		return (hora > 22900 + sorte / 3 || hora < 12800 + sorte) && !Povo.chove(mundo, casa.getBlockPos());
	}

	static void chamar(ServerLevel mundo, LugarMemoria casa, int vaga, boolean chegou, int hora) {
		final List<Povo.Porta> portas = Povo.portas(mundo, casa, vaga);
		if (!chegou && !portas.isEmpty() && mundo.isLoaded(portas.getFirst().batente())) {
			final Povo.Porta p = portas.getFirst();
			final PovoEntity quem = Povo.trazer(mundo, casa, vaga, dentro(p), p.dentro().getOpposite().toYRot());
			if (quem != null)
				quem.rotina.sair(mundo, p, () -> quem.rotina.ficar(20));
			return;
		}
		// quem chega de longe já encontra a rua com gente: na roça, no banco ou à toa
		final List<Marca.Lugar> opcoes = new ArrayList<>(casa.lugares(vaga > 0 && hora < TARDINHA ? "quintal" : hora >= TARDINHA && hora < 22000 ? "banco" : "ponto").toList());
		casa.lugares("ponto").forEach(opcoes::add);
		portas.forEach(p -> opcoes.add(new Marca.Lugar("ponto", p.fora(), null)));
		for (Marca.Lugar l : opcoes) {
			final boolean banco = l.tipo().equals("banco");
			if (!banco && !livre(mundo, l.onde()) || Povo.acordados(mundo).stream().anyMatch(o -> o.rotina != null && l.onde().equals(o.rotina.destino())))
				continue;
			final PovoEntity quem = Povo.trazer(mundo, casa, vaga, banco ? assento(l) : Vec3.atBottomCenterOf(l.onde()), banco ? l.lado().toYRot() : mundo.getRandom().nextFloat() * 360);
			if (quem != null && quem.rotina instanceof Morador m) {
				if (banco)
					m.sentar(l, 40 + mundo.getRandom().nextInt(700));
				else
					m.chegouEm(l, 40 + mundo.getRandom().nextInt(500));
			}
			return;
		}
	}

	private void chegouEm(Marca.Lugar l, int ticks) {
		parou(l.onde());
		ficar(ticks);
		eu.trabalhar(l.tipo().equals("quintal"));
	}

	@Override
	void decidir(ServerLevel mundo, int hora) {
		eu.trabalhar(false);
		final List<Marca.Lugar> quintal = casa.lugares("quintal").toList();
		if (quintal.stream().anyMatch(l -> l.onde().distManhattan(eu.blockPosition()) < 7)) { // na roça dos fundos: dali só se sai pela porta
			ir(quintal.getFirst().onde(), () -> chegouEm(quintal.getFirst(), 300 + sorte.nextInt(600)));
			return;
		}
		final LugarMemoria praca = casa.praca();
		final Vec3 rinha = praca == null ? null : praca.rinha;
		if (rinha != null && rinha.closerThan(eu.position(), PERTO)) {
			assistir(mundo, praca, rinha);
			return;
		}
		assistindo = false;
		final boolean tarde = hora >= TARDINHA && hora < 22000;
		if (sorte.nextFloat() < (tarde ? 0.7f : 0.2f)) {
			final Marca.Lugar banco = escolher(bancos(mundo).stream().filter(b -> !b.onde().equals(destino())), tarde ? 24 : PERTO);
			if (banco != null) {
				sentarEm(mundo, banco, (tarde ? 700 : 400) + sorte.nextInt(600));
				return;
			}
		}
		final Marca.Lugar ponto = escolher(pontos(praca).filter(l -> livre(mundo, l.onde())), PERTO);
		if (ponto == null)
			ficar(200);
		else
			ir(ponto.onde(), () -> chegouEm(ponto, 100 + sorte.nextInt(300)));
	}

	private Stream<Marca.Lugar> pontos(@Nullable LugarMemoria praca) {
		return praca == null || praca == casa ? casa.lugares("ponto") : Stream.concat(casa.lugares("ponto"), praca.lugares("ponto"));
	}

	/** Um lugar vago ao acaso, até esta distância de onde ela está. */
	private Marca.@Nullable Lugar escolher(Stream<Marca.Lugar> lugares, double perto) {
		final BlockPos aqui = eu.blockPosition();
		final List<Marca.Lugar> l = lugares.filter(x -> x.onde().closerThan(aqui, perto) && x.onde().distManhattan(aqui) > 1 && !Povo.ocupado(eu, x.onde())).toList();
		return l.isEmpty() ? null : l.get(sorte.nextInt(l.size()));
	}

	/** O lugar vago mais perto dali que não atrapalha a luta. Já está num bom? Então torce. */
	private void assistir(ServerLevel mundo, LugarMemoria praca, Vec3 rinha) {
		if (assistindo && eu.position().closerThan(rinha, ATE_A_RODA + 2)) {
			if (sorte.nextInt(3) == 0)
				acenar(30);
			ficar(40 + sorte.nextInt(60));
			virar(giro(eu.position(), rinha));
			return;
		}
		final Marca.Lugar l = praca.lugares().stream().filter(x -> x.tipo().equals("ponto") || x.tipo().equals("banco"))
				.filter(x -> !Povo.ocupado(eu, x.onde()) && (x.tipo().equals("banco") || livre(mundo, x.onde()))).filter(x -> {
					final double d = Vec3.atBottomCenterOf(x.onde()).distanceTo(rinha);
					return d > DA_RODA && d < ATE_A_RODA;
				}).min(Comparator.comparingDouble(x -> x.onde().distSqr(eu.blockPosition()))).orElse(null);
		if (l == null) {
			ficar(100);
			return;
		}
		assistindo = true;
		if (l.tipo().equals("banco"))
			sentarEm(mundo, l, 200);
		else
			ir(l.onde(), () -> {
				parou(l.onde());
				virar(giro(eu.position(), rinha));
				ficar(40);
			});
	}

	@Override
	boolean acabouODia(ServerLevel mundo, int hora) {
		final LugarMemoria praca = casa.praca();
		if (praca != null && praca.rinha != null && !assistindo && !voltando()) // começou uma Rinha: quem está à toa olha na hora
			largar();
		return !saiDeCasa(mundo, casa, vaga, hora);
	}

	@Override
	String oi(ServerLevel mundo, int hora) {
		return assistindo ? "rinha" : Povo.chove(mundo, eu.blockPosition()) ? "chuva" : hora < 6000 || hora > 22000 ? "dia" : hora < Povo.SEIS_DA_TARDE ? "tarde" : "noite";
	}
}
