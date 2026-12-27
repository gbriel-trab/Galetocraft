package br.galetocraft.vila;

import br.galetocraft.desafio.CopaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/** Abre às cenas o lugar da chave da Copa num largo. Os largos são ditos pelo meio deles. */
public final class AcessoCopa {
	private AcessoCopa() {}

	private static CompoundTag guardado(ServerLevel mundo, BlockPos praca) {
		return ((LugarMemoria) mundo.getBlockEntity(praca.below())).saveWithoutMetadata(mundo.registryAccess());
	}

	/** O bloco do meio da chave deste largo (null = não pôs). */
	public static @Nullable BlockPos onde(ServerLevel mundo, BlockPos praca) {
		return guardado(mundo, praca).read("copa", BlockPos.CODEC).orElse(null);
	}

	/** Este largo volta a ser o de uma versão de antes da Copa: sem a chave e sem saber dela. */
	public static void deAntes(ServerLevel mundo, BlockPos praca) {
		final CompoundTag t = guardado(mundo, praca);
		final BlockPos c = onde(mundo, praca);
		if (c != null && mundo.getBlockState(c) instanceof BlockState b && b.getBlock() instanceof CopaBlock)
			CopaBlock.nove(c, b.getValue(CopaBlock.FACING)).forEach(p -> mundo.removeBlock(p, false));
		t.remove("copa");
		mundo.getBlockEntity(praca.below()).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), t));
	}
}
