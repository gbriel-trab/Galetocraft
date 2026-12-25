package br.galetocraft.trabalho.base;

import java.util.List;

import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A pedreira: a pedra brota no próprio bloco, igual à da amostra. De vez em quando vem um minério junto, nunca um tesouro. */
public final class Pedreira extends PostoComCaixa {
	public Pedreira(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("pedreira"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.MINA;
	}

	@Override
	public boolean serveDeAmostra(ItemStack oque) {
		return oque.is(PostosDaBase.PEDRAS);
	}

	@Override
	protected @Nullable Parado falta(ServerLevel mundo) {
		return amostra().isEmpty() ? Parado.SEM_PEDIDO : null;
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		final List<ItemStack> deu = pilhas(amostra(), quantos);
		for (int i = 0; i < quantos; i++) {
			final Item junto = BaseRegras.minerio(nivel(), mundo.getRandom());
			if (junto != null)
				deu.add(new ItemStack(junto));
		}
		mostrar(mundo, new ItemParticleOption(ParticleTypes.ITEM, amostra()), 7, worldPosition.getCenter().add(0, 0.3, 0), SoundEvents.STONE_HIT, 0.4f);
		guardar(mundo, deu);
		fase(mundo, (fase() + quantos) % FASES);
		return quantos;
	}
}
