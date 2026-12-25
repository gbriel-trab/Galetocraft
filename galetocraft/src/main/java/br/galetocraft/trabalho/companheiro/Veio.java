package br.galetocraft.trabalho.companheiro;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Um veio: os minérios iguais que se encostam, também em diagonal. O da ardósia é o mesmo que o da pedra. */
final class Veio {
	private Veio() {}

	/** "iron_ore" e "deepslate_iron_ore" são o mesmo minério. */
	private static String nome(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString().replace("deepslate_", "");
	}

	/** Os minérios deste veio a partir daqui (do mais perto para o mais longe), sem os que encostam em lava: esses ficam. */
	static List<BlockPos> achar(BlockGetter mundo, BlockPos daqui, BlockState minerio, int limite) {
		if (!Natureza.minerio(minerio))
			return List.of();
		final String qual = nome(minerio);
		final List<BlockPos> achados = new ArrayList<>();
		final Set<BlockPos> vistos = new HashSet<>();
		final Deque<BlockPos> fila = new ArrayDeque<>();
		vistos.add(daqui);
		fila.add(daqui);
		if (eh(mundo, daqui, qual) && !encostaEmLava(mundo, daqui))
			achados.add(daqui);
		while (!fila.isEmpty() && achados.size() < limite)
			Arvore.emVolta(fila.poll(), p -> {
				if (vistos.contains(p) || !eh(mundo, p, qual))
					return;
				vistos.add(p);
				fila.add(p);
				if (achados.size() < limite && !encostaEmLava(mundo, p))
					achados.add(p);
			});
		return achados;
	}

	private static boolean eh(BlockGetter mundo, BlockPos p, String qual) {
		final BlockState s = mundo.getBlockState(p);
		return Natureza.minerio(s) && nome(s).equals(qual);
	}

	/** Quebrar aqui soltaria lava. */
	static boolean encostaEmLava(BlockGetter mundo, BlockPos p) {
		for (Direction d : Direction.values())
			if (mundo.getFluidState(p.relative(d)).is(FluidTags.LAVA))
				return true;
		return false;
	}
}
