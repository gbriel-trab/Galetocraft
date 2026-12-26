package br.galetocraft.trabalho.base;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ServerLevelData;

/** Abre às cenas de teste o que a base guarda para si. */
public final class AcessoBase {
	private AcessoBase() {}

	/** O que sobra do posto depois de salvar e abrir o mundo. */
	public static PostoMemoria salvarELer(PostoMemoria p) {
		final var registros = p.getLevel().registryAccess();
		final CompoundTag salvo = p.saveWithFullMetadata(registros);
		return (PostoMemoria) BlockEntity.loadStatic(p.getBlockPos(), p.getBlockState(), salvo, registros);
	}

	/** O que se quer deste posto: a pedra, a muda. */
	public static void amostra(PostoMemoria p, Item qual) {
		((PostoComCaixa) p).lugarDaAmostra().setItem(0, new ItemStack(qual));
	}

	/** Como quem nunca teve base: a de outra cena abre vagas no poleiro desta. */
	public static void semBase(ServerPlayer p) {
		p.removeAttached(Turma.NIVEL);
		p.level().getServer().overworld().removeAttached(Turma.GUARDADAS);
	}

	/** O relógio do mundo pula este tempo, como se ninguém tivesse ficado por perto (a hora do dia não muda). */
	public static void passar(ServerLevel mundo, long ticks) {
		((ServerLevelData) mundo.getLevelData()).setGameTime(mundo.getGameTime() + ticks);
	}
}
