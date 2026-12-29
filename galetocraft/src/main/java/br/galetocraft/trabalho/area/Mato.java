package br.galetocraft.trabalho.area;

import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.base.BaseRegras;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.Arvore;
import br.galetocraft.trabalho.companheiro.Natureza;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** O mato da pessoa: cada árvore de dentro tomba e volta como muda; com mudas na caixa, ele planta mais, em fileiras. */
final class Mato extends Roteiro {
	/** De quantos em quantos blocos se planta uma muda, e quantas colunas olha de cada vez. */
	private static final int FILEIRA = 4, COLUNAS = 64;
	/** Quanto tempo longe já fez uma muda virar árvore (ticks). */
	private static final int CRESCE = 24000;

	private int coluna;

	Mato(Estaca estaca, Area area) {
		super(estaca, area);
	}

	@Override
	public void olhar(ServerLevel mundo) {
		olhar(mundo, COLUNAS);
	}

	@Override
	public void olharTudo(ServerLevel mundo) {
		olhar(mundo, area.chao());
	}

	private void olhar(ServerLevel mundo, int quantas) {
		final var caixa = area.caixa();
		for (int n = 0; n < Math.min(quantas, area.chao()); n++, coluna = (coluna + 1) % area.chao()) {
			final int x = area.x0() + coluna % area.largura(), z = area.z0() + coluna / area.largura();
			for (int y = caixa.maxY(); y >= caixa.minY(); y--) {
				final BlockPos p = new BlockPos(x, y, z);
				final BlockState s = mundo.getBlockState(p);
				if (Natureza.tora(s) ? !Natureza.tora(mundo.getBlockState(p.below())) : s.canBeReplaced() && s.getFluidState().isEmpty() && daParaPlantar(mundo, p)) {
					if (!afazer.contains(p) && estaca.tentar(p) && serve(mundo, p, 1))
						afazer.add(p);
					break;
				}
			}
		}
	}

	/** Na fileira, em terra boa, longe de outra árvore, e com muda na caixa. */
	private boolean daParaPlantar(ServerLevel mundo, BlockPos p) {
		if (Math.floorMod(p.getX() - area.x0(), FILEIRA) != Math.min(1, area.largura() - 1) || Math.floorMod(p.getZ() - area.z0(), FILEIRA) != Math.min(1, area.fundo() - 1)
				|| !mundo.getBlockState(p.below()).is(BlockTags.DIRT) || muda(mundo, p) < 0)
			return false;
		for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 1, 2)))
			if (mundo.getBlockState(q).getBlock() instanceof SaplingBlock || Natureza.tora(mundo.getBlockState(q)))
				return false;
		return true;
	}

	/** Que muda da caixa vai aqui (−1 = nenhuma). As que só crescem de quatro em quatro voltam sozinhas depois do tombo. */
	private int muda(ServerLevel mundo, BlockPos p) {
		for (int i = 0; i < estaca.caixa().getContainerSize(); i++) {
			final ItemStack s = estaca.caixa().getItem(i);
			if (s.is(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem b && b.getBlock() != Blocks.DARK_OAK_SAPLING && b.getBlock() != Blocks.PALE_OAK_SAPLING
					&& b.getBlock().defaultBlockState().canSurvive(mundo, p))
				return i;
		}
		return -1;
	}

	@Override
	public boolean serve(ServerLevel mundo, BlockPos p, int nivel) {
		return Natureza.tora(mundo.getBlockState(p)) ? arvore(mundo, p) != null : mundo.getBlockState(p).canBeReplaced() && daParaPlantar(mundo, p);
	}

	@Override
	public @Nullable Arvore arvore(ServerLevel mundo, BlockPos p) {
		return Arvore.achar(mundo, p);
	}

	@Override
	public @Nullable List<ItemStack> fazer(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c, BlockPos p, int nivel) {
		final int i = muda(mundo, p);
		if (i < 0 || !Maos.por(mundo, quem, p, ((BlockItem) estaca.caixa().getItem(i).getItem()).getBlock().defaultBlockState()))
			return null;
		estaca.caixa().removeItem(i, 1);
		return List.of();
	}

	/** As mudas não pararam de crescer porque ninguém olhava. */
	@Override
	public void voltou(ServerLevel mundo, long ticks) {
		final var caixa = area.caixa();
		for (BlockPos p : BlockPos.betweenClosed(caixa.minX(), caixa.minY(), caixa.minZ(), caixa.maxX(), caixa.maxY(), caixa.maxZ()))
			for (int i = 0; i < 2 && mundo.getBlockState(p).getBlock() instanceof SaplingBlock s && mundo.getRandom().nextInt(CRESCE) < ticks; i++)
				s.advanceTree(mundo, p.immutable(), mundo.getBlockState(p), mundo.getRandom());
	}

	@Override
	public int guarda(ItemStack oque) {
		return oque.is(ItemTags.SAPLINGS) ? BaseRegras.sementes() : 0;
	}
}
