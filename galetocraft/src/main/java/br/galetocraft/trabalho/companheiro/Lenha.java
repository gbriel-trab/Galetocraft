package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Derruba a árvore inteira, de cima para baixo; as folhas que ficam soltas caem em segundos e uma muda volta para o lugar. */
final class Lenha implements Ordem {
	@Override
	public Talento talento() {
		return Talento.LENHA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return Arvore.achar(quem.level(), alvo) != null;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		return derrubar(galeto, Arvore.achar(quem.level(), alvo));
	}

	/** A pessoa quebrou um tronco: ele cuida do resto. */
	static @Nullable Tarefa sozinho(ServerPlayer quem, Guardado galeto, BlockPos falta, BlockState tronco) {
		return derrubar(galeto, Arvore.resto(quem.level(), falta, tronco));
	}

	private static @Nullable Tarefa derrubar(Guardado galeto, @Nullable Arvore a) {
		return a == null ? null : new Derrubar(a, Medidas.de("arvore", Talentos.nivel(galeto, Talento.LENHA)));
	}

	private static final class Derrubar extends Fila {
		/** As folhas do jogo levam uns tiques para saber que ficaram sem tronco; se nada cai por este tempo, acabou. */
		private static final int QUIETAS = 25, POR_VEZ = 4;
		private final Arvore arvore;
		private final boolean inteira;
		private final List<BlockPos> copa;
		private final List<ItemStack> mudas = new ArrayList<>();
		private int quietas;

		Derrubar(Arvore a, int limite) {
			super(a.toras().subList(0, Math.min(limite, a.toras().size())), Medidas.um("ticks.tora"));
			this.arvore = a;
			this.inteira = a.toras().size() <= limite;
			this.copa = new ArrayList<>(a.copa());
		}

		/** O machado de quem está ao lado vale para ele também (Toque de seda, Fortuna), sem gastar. */
		private static ItemStack machado(ServerPlayer quem) {
			return quem.getMainHandItem().is(ItemTags.AXES) ? quem.getMainHandItem() : ItemStack.EMPTY;
		}

		@Override
		boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			final List<ItemStack> deu = Natureza.tora(mundo.getBlockState(p)) ? Maos.quebrar(mundo, quem, p, machado(quem), Companheiro.corpo(quem)) : null;
			if (deu == null)
				return false;
			Entrega.dar(quem, deu);
			return true;
		}

		/** Sem tronco, a copa desmancha: as folhas de uma árvore vizinha, que ainda têm o delas, ficam. */
		@Override
		boolean depois(ServerPlayer quem, ServerLevel mundo) {
			if (!inteira || copa.isEmpty() || ++quietas > QUIETAS) {
				plantar(quem, mundo);
				return false;
			}
			int caiu = 0;
			for (int i = copa.size() - 1; i >= 0 && caiu < POR_VEZ; i--) {
				final BlockPos p = copa.get(i);
				final BlockState s = mundo.getBlockState(p);
				if (s.getBlock() instanceof LeavesBlock && (s.getValue(LeavesBlock.PERSISTENT) || s.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE))
					continue;
				copa.remove(i);
				if (s.canBeReplaced() || !Natureza.natural(s) || !Maos.pode(mundo, quem, p))
					continue;
				final List<ItemStack> deu = new ArrayList<>(Block.getDrops(s, mundo, p, null, quem, machado(quem)));
				mundo.destroyBlock(p, false, quem);
				guardarMudas(deu);
				Entrega.dar(quem, deu);
				olhar(Vec3.atCenterOf(p));
				caiu++;
				quietas = 0;
			}
			return true;
		}

		private void guardarMudas(List<ItemStack> deu) {
			for (ItemStack s : deu)
				while (s.is(ItemTags.SAPLINGS) && !s.isEmpty() && mudas.size() < arvore.pes().size())
					mudas.add(s.split(1));
			deu.removeIf(ItemStack::isEmpty);
		}

		/** Uma muda para cada pé: a árvore de quatro troncos só cresce de novo com as quatro. */
		private void plantar(ServerPlayer quem, ServerLevel mundo) {
			for (BlockPos pe : arvore.pes())
				if (!mudas.isEmpty() && mudas.getLast().getItem() instanceof BlockItem b && Maos.por(mundo, quem, pe, b.getBlock().defaultBlockState()))
					mudas.removeLast();
			Entrega.dar(quem, mudas);
			mudas.clear();
		}

		@Override
		public void encerrar(ServerPlayer quem) {
			Entrega.dar(quem, mudas);
			mudas.clear();
		}
	}
}
