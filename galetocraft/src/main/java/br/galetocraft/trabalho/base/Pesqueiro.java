package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O pesqueiro: com água por perto, sai peixe e, de vez em quando, tralha. Tesouro, não: esse continua com a vara do jogador. */
public final class Pesqueiro extends PostoComCaixa {
	private static final int LONGE = 3, FUNDO = 2, CONFERE = 100;

	/** A água que há por perto, do que está mais perto para o mais longe, e quando foi olhada (só no servidor). */
	private List<BlockPos> agua = List.of();
	private long olhou = -CONFERE;

	public Pesqueiro(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("pesqueiro"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.PESCA;
	}

	@Override
	protected @Nullable Parado falta(ServerLevel mundo) {
		if (mundo.getGameTime() - olhou >= CONFERE) {
			olhou = mundo.getGameTime();
			final List<BlockPos> achei = new ArrayList<>();
			for (BlockPos p : BlockPos.withinManhattan(worldPosition, LONGE, FUNDO, LONGE))
				if (p.getY() <= worldPosition.getY() && mundo.getFluidState(p).is(FluidTags.WATER) && mundo.getBlockState(p.above()).isAir())
					achei.add(p.immutable());
			agua = achei;
		}
		return agua.size() < BaseRegras.N.aguaDoPesqueiro() ? Parado.SEM_AGUA : null;
	}

	/** Quem pesca olha para a água. */
	@Override
	public Vec3 foco() {
		return agua.isEmpty() ? super.foco() : Vec3.atCenterOf(agua.get(Math.min(agua.size() - 1, 4)));
	}

	/** E fica ao lado do posto, não da água. */
	@Override
	public Vec3 perto() {
		return worldPosition.getCenter();
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		final List<ItemStack> deu = new ArrayList<>();
		for (int i = 0; i < quantos; i++) {
			final var tabela = mundo.getRandom().nextInt(100) < BaseRegras.N.tralhaEmCem() ? BuiltInLootTables.FISHING_JUNK : BuiltInLootTables.FISHING_FISH;
			deu.addAll(mundo.getServer().reloadableRegistries().getLootTable(tabela).getRandomItems(new LootParams.Builder(mundo)
					.withParameter(LootContextParams.ORIGIN, worldPosition.getCenter()).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
					.create(LootContextParamSets.FISHING)));
		}
		mostrar(mundo, ParticleTypes.SPLASH, 12, foco().add(0, 0.5, 0), SoundEvents.FISHING_BOBBER_SPLASH, 0.15f);
		guardar(mundo, deu);
		return quantos;
	}
}
