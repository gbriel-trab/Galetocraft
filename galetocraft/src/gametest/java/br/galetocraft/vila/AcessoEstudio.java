package br.galetocraft.vila;

import br.galetocraft.foto.PanoBlock;
import br.galetocraft.registro.BlocoDoTerreiro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/** Abre às cenas o estúdio de um largo. Os largos são ditos pelo meio deles; os estúdios, pelo meio do pano. */
public final class AcessoEstudio {
	private AcessoEstudio() {}

	private static CompoundTag guardado(ServerLevel mundo, BlockPos praca) {
		return ((LugarMemoria) mundo.getBlockEntity(praca.below())).saveWithoutMetadata(mundo.registryAccess());
	}

	/** O pano do estúdio deste largo (null = não pôs). */
	public static @Nullable BlockPos onde(ServerLevel mundo, BlockPos praca) {
		return mundo.getBlockEntity(praca.below()) instanceof LugarMemoria ? guardado(mundo, praca).read("estudio", BlockPos.CODEC).orElse(null) : null;
	}

	/** Este largo volta a ser o de uma versão de antes: sem o estúdio e sem saber dele. */
	public static void deAntes(ServerLevel mundo, BlockPos praca) {
		final CompoundTag t = guardado(mundo, praca);
		final BlockPos onde = onde(mundo, praca);
		if (onde != null && mundo.getBlockState(onde).is(PanoBlock.PANO)) {
			final Direction frente = mundo.getBlockState(onde).getValue(BlocoDoTerreiro.FACING);
			mundo.removeBlock(PanoBlock.maquina(PanoBlock.tapete(onde, frente), frente), false);
			mundo.removeBlock(onde, false);
		}
		t.remove("estudio");
		mundo.getBlockEntity(praca.below()).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), t));
	}
}
