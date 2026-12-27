package br.galetocraft.vila;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/** Abre às cenas a balança de um largo. Os largos são ditos pelo meio deles. */
public final class AcessoBalanca {
	private AcessoBalanca() {}

	private static CompoundTag guardado(ServerLevel mundo, BlockPos praca) {
		return ((LugarMemoria) mundo.getBlockEntity(praca.below())).saveWithoutMetadata(mundo.registryAccess());
	}

	/** O estrado da balança deste largo (null = não pôs). */
	public static @Nullable BlockPos onde(ServerLevel mundo, BlockPos praca) {
		return mundo.getBlockEntity(praca.below()) instanceof LugarMemoria ? guardado(mundo, praca).read("balanca", BlockPos.CODEC).orElse(null) : null;
	}

	/** Este largo volta a ser o de uma versão de antes: sem a balança e sem saber dela. */
	public static void deAntes(ServerLevel mundo, BlockPos praca) {
		final CompoundTag t = guardado(mundo, praca);
		final BlockPos onde = onde(mundo, praca);
		if (onde != null)
			mundo.removeBlock(onde, false);
		t.remove("balanca");
		mundo.getBlockEntity(praca.below()).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), t));
	}
}
