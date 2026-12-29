package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Com um bloco na mão da pessoa, completa a camada ou a fileira ({@link Camada}), gastando os blocos da mochila dela. */
public final class Obra implements Ordem {
	@Override
	public Talento talento() {
		return Talento.OBRA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return !Camada.lugares(quem.level(), alvo, face, quem.getDirection(), naMao, 1).isEmpty();
	}

	/** O que ele vai pôr: até o limite do nível e até onde a mochila alcança. */
	public static List<BlockPos> lugares(Player quem, BlockPos alvo, Direction face, ItemStack naMao, int nivel) {
		final int tem = quem.hasInfiniteMaterials() ? Integer.MAX_VALUE : quantos(quem.getInventory(), naMao);
		return Camada.lugares(quem.level(), alvo, face, quem.getDirection(), naMao, Math.min(tem, Medidas.de("obra", nivel)));
	}

	private static int quantos(Inventory mochila, ItemStack qual) {
		int n = 0;
		for (ItemStack s : mochila)
			if (ItemStack.isSameItemSameComponents(s, qual))
				n += s.getCount();
		return n;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		final List<BlockPos> lugares = lugares(quem, alvo, face, naMao, Talentos.nivel(galeto, Talento.OBRA));
		return lugares.isEmpty() ? null : new Construir(lugares, naMao.copyWithCount(1), Camada.estado(quem.level(), alvo, naMao));
	}

	private static final class Construir extends Fila {
		private final ItemStack material;
		private final BlockState bloco;

		Construir(List<BlockPos> lugares, ItemStack material, BlockState bloco) {
			super(lugares, Talento.OBRA);
			this.material = material;
			this.bloco = bloco;
		}

		@Override
		boolean serve(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			return mundo.getBlockState(p).canBeReplaced() && Maos.pode(mundo, quem, p) && um(quem) != null;
		}

		/** De baixo para cima, e a fileira de cada andar sem pular nenhum. */
		@Override
		double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
			return super.nota(mundo, p, daqui) + 1000 * p.getY();
		}

		/** Ele estica o pescoço e larga o bloco no lugar. */
		@Override
		public double braco() {
			return 2.2;
		}

		@Override
		boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			final ItemStack um = um(quem);
			if (um == null || !Maos.por(mundo, quem, p, bloco))
				return false;
			um.consume(1, quem);
			return true;
		}

		/** A pilha de onde sai o próximo: a da mochila antes da que está na mão, para a pessoa não ficar sem o bloco que segura. */
		private @Nullable ItemStack um(ServerPlayer quem) {
			if (quem.hasInfiniteMaterials())
				return material;
			final ItemStack mao = quem.getMainHandItem();
			for (ItemStack s : quem.getInventory())
				if (s != mao && ItemStack.isSameItemSameComponents(s, material))
					return s;
			return ItemStack.isSameItemSameComponents(mao, material) ? mao : null;
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return DeNovo.PARA;
		}
	}
}
