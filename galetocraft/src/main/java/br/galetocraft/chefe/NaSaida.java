package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.galetocraft.desafio.Rodas;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Procura, na saída de uma vila, um chão para um galeto que é de todos, com rodas em volta dele: um lugar por tick, só onde já há terreno,
 * a começar pela porteira mais perto de quem vem. Acaba na primeira porteira onde cabem duas pessoas ou mais; se nenhuma serve, fica com uma
 * roda só, e por fim com a beira do largo.
 */
final class NaSaida {
	/** Quantos blocos para fora da porteira ele pode ficar, do melhor ao pior, e quantos para o lado da rua. */
	private static final int[] DA_PORTEIRA = { 12, 17, 23, 30 }, DO_LADO = { 0, -6, 6 };

	/** @param rodas quantas cabem em volta */
	record Lugar(BlockPos onde, float giro, int rodas) {}

	/** Um lugar a olhar, quantas rodas são precisas em volta e de que porteira ele é (−1 = da beira do largo). */
	private record Candidato(BlockPos onde, float giro, int rodas, int porteira) {}

	private final BlockPos praca;
	private final DeTodos quem;
	private final List<Candidato> faltam = new ArrayList<>();
	private @Nullable Lugar melhor;

	private NaSaida(BlockPos praca, DeTodos quem) {
		this.praca = praca;
		this.quem = quem;
	}

	/**
	 * Uma procura nova; null se a vila ainda não está carregada.
	 *
	 * @param daqui de onde ele vem andando: fica na porteira mais perto dali, sem atravessar a vila (null = na mais perto de alguém)
	 */
	static @Nullable NaSaida comecar(ServerLevel mundo, BlockPos praca, DeTodos quem, @Nullable Vec3 daqui) {
		final List<Vilas.Entrada> entradas = new ArrayList<>(Vilas.entradas(mundo, praca));
		if (entradas.isEmpty() && !mundo.isPositionEntityTicking(praca))
			return null;
		final List<Vec3> dePerto = daqui != null ? List.of(daqui) : mundo.players().stream().map(p -> p.position()).toList();
		entradas.sort(Comparator.comparingDouble(e -> dePerto.stream().mapToDouble(p -> p.distanceToSqr(Vec3.atCenterOf(e.beira()))).min().orElse(0)));
		final NaSaida n = new NaSaida(praca, quem);
		for (int rodas : new int[] { 2, 1 })
			for (Vilas.Entrada e : entradas)
				for (int longe : DA_PORTEIRA)
					for (int lado : DO_LADO)
						n.faltam.add(new Candidato(e.beira().relative(e.fora(), longe).relative(e.fora().getClockWise(), lado), e.fora().getClockWise().toYRot(), rodas,
								entradas.indexOf(e)));
		for (Direction d : Direction.Plane.HORIZONTAL)
			n.faltam.add(new Candidato(praca.relative(d, 9), d.getClockWise().toYRot(), 1, -1));
		return n;
	}

	/** Um pedaço da procura, que espera o terreno que falta. Devolve se ela acabou. */
	boolean passo(ServerLevel mundo) {
		// uma roda só, e a beira do largo, só depois de olhar em volta de todas as porteiras
		final boolean cede = faltam.stream().noneMatch(k -> k.rodas() > 1);
		final Candidato c = faltam.stream().filter(k -> (cede || k.rodas() > 1) && chegou(mundo, k.onde())).findFirst().orElse(null);
		if (c == null)
			return faltam.isEmpty() || cede && melhor != null;
		faltam.remove(c);
		final BlockPos onde = Estrada.chao(mundo, c.onde().getX(), c.onde().getZ());
		final int rodas = cabe(mundo, praca, onde) ? Rodas.emVolta(mundo, Vec3.atBottomCenterOf(onde), quem.daRoda(), quem.entreRodas(), quem.pessoas()).size() : 0;
		if (rodas >= c.rodas() && (melhor == null || rodas > melhor.rodas()))
			melhor = new Lugar(onde, c.giro(), rodas);
		return melhor != null && (melhor.rodas() == quem.pessoas() || faltam.stream().noneMatch(k -> k.rodas() == c.rodas() && k.porteira() == c.porteira()));
	}

	/** O lugar que ela achou; null se nenhum serve. */
	@Nullable Lugar achou() {
		return melhor;
	}

	/** O terreno em que ela está de olho: é ali que o mapa mostra quem ainda não tem lugar. */
	BlockPos olhando() {
		return faltam.isEmpty() ? praca : faltam.getFirst().onde();
	}

	/** O terreno em volta deste ponto já chegou? */
	private boolean chegou(ServerLevel mundo, BlockPos onde) {
		final int longe = quem.daRoda().getLast() + 8;
		return mundo.hasChunksAt(onde.offset(-longe, 0, -longe), onde.offset(longe, 0, longe));
	}

	/** Um galeto grande cabe deitado aqui: chão firme, seco e plano, fora das casas e do quintal de alguém. */
	static boolean cabe(ServerLevel mundo, BlockPos praca, BlockPos onde) {
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++) {
				final BlockPos b = Estrada.chao(mundo, onde.getX() + x, onde.getZ() + z);
				if (Math.abs(b.getY() - onde.getY()) > 1 || !Estrada.chaoFirme(mundo, b))
					return false;
			}
		if (onde.distManhattan(praca.atY(onde.getY())) < 12)
			return true; // no largo, a peça da vila é a própria praça
		for (BoundingBox c : Vilas.pecas(mundo, praca))
			if (onde.getX() >= c.minX() - 1 && onde.getX() <= c.maxX() + 1 && onde.getZ() >= c.minZ() - 1 && onde.getZ() <= c.maxZ() + 1)
				return false;
		return true;
	}
}
