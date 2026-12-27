package br.galetocraft.trabalho.base;

import java.util.List;

import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** O toco do lenhador: a muda da amostra cresce em cima dele, uma fase por serviço; na última, a árvore cai e vira toras. */
public final class Toco extends PostoComCaixa {
	/** Quantas já caíram desde a última muda. */
	private int arvores;

	public Toco(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("toco"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.LENHA;
	}

	@Override
	public boolean serveDeAmostra(ItemStack oque) {
		return BaseRegras.tora(oque.getItem()) != null;
	}

	@Override
	protected @Nullable Parado falta(ServerLevel mundo) {
		return amostra().isEmpty() ? Parado.SEM_PEDIDO : null;
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		final int golpes = fase() + quantos, caem = golpes / FASES;
		final ItemStack tora = new ItemStack(BaseRegras.tora(amostra().getItem()));
		if (caem > 0) {
			final List<ItemStack> deu = pilhas(tora, caem * BaseRegras.N.torasPorArvore());
			deu.addAll(pilhas(amostra(), (arvores + caem) / BaseRegras.N.arvoresPorMuda()));
			arvores = (arvores + caem) % BaseRegras.N.arvoresPorMuda();
			guardar(mundo, deu);
		}
		mostrar(mundo, new ItemParticleOption(ParticleTypes.ITEM, tora), caem > 0 ? 14 : 5, worldPosition.getCenter().add(0, 0.4, 0),
				caem > 0 ? SoundEvents.WOOD_BREAK : SoundEvents.WOOD_HIT, 0.4f);
		fase(mundo, golpes % FASES);
		return quantos;
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		arvores = entrada.getIntOr("arvores", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.putInt("arvores", arvores);
	}
}
