package br.galetocraft.vila;

import br.galetocraft.evento.PalcoMemoria;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/** Abre às cenas o caixote de canto de um largo. Os largos são ditos pelo meio deles. */
public final class AcessoCanto {
	private AcessoCanto() {}

	private static CompoundTag guardado(ServerLevel mundo, BlockPos praca) {
		return ((LugarMemoria) mundo.getBlockEntity(praca.below())).saveWithoutMetadata(mundo.registryAccess());
	}

	/** O caixote deste largo (null = não pôs). */
	public static @Nullable BlockPos onde(ServerLevel mundo, BlockPos praca) {
		return mundo.getBlockEntity(praca.below()) instanceof LugarMemoria ? guardado(mundo, praca).read("palco", BlockPos.CODEC).orElse(null) : null;
	}

	public static @Nullable PalcoMemoria tabua(ServerLevel mundo, BlockPos praca) {
		final BlockPos onde = onde(mundo, praca);
		return onde != null && mundo.getBlockEntity(onde) instanceof PalcoMemoria m ? m : null;
	}

	/** Não mora em lugar nenhum: só veio trazer um galeto para cantar. */
	public static boolean deFora(PovoEntity e) {
		return e.rotina == null;
	}

	/** Este largo volta a ser o de uma versão de antes do concurso: sem o caixote e sem saber dele. */
	public static void deAntes(ServerLevel mundo, BlockPos praca) {
		final CompoundTag t = guardado(mundo, praca);
		final BlockPos onde = onde(mundo, praca);
		if (onde != null)
			mundo.removeBlock(onde, false);
		t.remove("palco");
		mundo.getBlockEntity(praca.below()).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), t));
	}
}
