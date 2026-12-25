package br.galetocraft.client.trabalho;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.companheiro.Obra;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O contorno fino do que o construtor vai pôr, antes de a pessoa pedir: só com ele fora e um bloco na mão dela. */
final class ContornoDaObra {
	private static final int COR = 0xFFFFC23D;
	private static final float GROSSURA = 2.5f;

	private record Risco(Vec3 de, Vec3 ate) {}

	/** O serviço para o qual os riscos foram feitos. */
	private static Ajuda.@Nullable Servico feito;
	private static List<BlockPos> lugares = List.of();
	private static List<Risco> riscos = List.of();

	private ContornoDaObra() {}

	static void tique(LocalPlayer eu, Ajuda.@Nullable Servico s) {
		if (s != feito) {
			feito = s;
			lugares = s == null || s.talento() != Talento.OBRA || s.escolha().quem() == null || s.escolha().quem() != Ajuda.fora(eu) || !(s.escolha().ordem() instanceof Obra) ? List.of()
					: Obra.lugares(eu, s.alvo(), s.face(), eu.getMainHandItem(), Talentos.nivel(s.escolha().quem(), Talento.OBRA));
			riscos = contorno(lugares);
		}
		if (Ajuda.agora().talento().orElse(null) != Talento.OBRA) // enquanto ele constrói, o que se vê é a obra
			for (Risco r : riscos)
				Gizmos.line(r.de, r.ate, COR, GROSSURA);
	}

	/** Onde o contorno diz que ele vai pôr. Para as cenas de teste. */
	static List<BlockPos> lugares() {
		return lugares;
	}

	/** Só as quinas da peça inteira: entre dois blocos lado a lado não há risco nenhum. */
	private static List<Risco> contorno(List<BlockPos> blocos) {
		final Set<BlockPos> todos = new HashSet<>(blocos);
		final List<Risco> l = new ArrayList<>();
		for (BlockPos p : blocos)
			for (Axis eixo : Axis.values()) {
				final Axis a = eixo == Axis.X ? Axis.Y : Axis.X, b = eixo == Axis.Z ? Axis.Y : Axis.Z;
				for (int da = 0; da < 2; da++)
					for (int db = 0; db < 2; db++) {
						final Direction ladoA = lado(a, da), ladoB = lado(b, db);
						final boolean temA = todos.contains(p.relative(ladoA)), temB = todos.contains(p.relative(ladoB));
						if (temA != temB || temA && todos.contains(p.relative(ladoA).relative(ladoB)))
							continue;
						final Vec3 canto = Vec3.atLowerCornerOf(p).add(ladoA.getStepX() * da, ladoA.getStepY() * da, ladoA.getStepZ() * da)
								.add(ladoB.getStepX() * db, ladoB.getStepY() * db, ladoB.getStepZ() * db);
						l.add(new Risco(canto, canto.relative(lado(eixo, 1), 1)));
					}
			}
		return l;
	}

	private static Direction lado(Axis eixo, int qual) {
		return Direction.fromAxisAndDirection(eixo, qual == 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
	}
}
