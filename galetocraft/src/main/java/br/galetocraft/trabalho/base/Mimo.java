package br.galetocraft.trabalho.base;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Um mimo: um bloco comum do Minecraft que, posto perto do poleiro, os moradores passam a usar quando descansam. Cada mimo diferente
 * anima a base inteira um pouco.
 */
public enum Mimo {
	/** Cochilam em cima do fardo; os grandes, encostados nele. */
	FENO(Items.HAY_BLOCK, 1),
	/** Deitam em roda, de frente para o fogo. */
	FOGUEIRA(Items.CAMPFIRE, 4),
	/** Água aberta: jogam água nas costas e se sacodem. */
	BANHO(Items.WATER_BUCKET, 2),
	/** A caixa de música: com um disco, é arrasta-pé (quem manda nele é a dança). */
	MUSICA(Items.JUKEBOX, 0),
	/** O alvo: treinam os golpes nele, e cada acerto dá sinal de redstone. */
	ALVO(Items.TARGET, 1);

	/** O que o mostra nas telas. */
	public final Item icone;
	/** Quantos usam o mesmo ao mesmo tempo (0 = ninguém vai até ele no descanso). */
	public final int cabem;

	Mimo(Item icone, int cabem) {
		this.icone = icone;
		this.cabem = cabem;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Ainda há um aqui? */
	public boolean serve(ServerLevel mundo, BlockPos p) {
		return eh(mundo, p, mundo.getBlockState(p));
	}

	/** Este bloco é um, e dá para usar? */
	boolean eh(ServerLevel mundo, BlockPos p, BlockState b) {
		return switch (this) {
			case FENO -> b.is(Blocks.HAY_BLOCK) && mundo.getBlockState(p.above()).isAir();
			case FOGUEIRA -> b.is(BlockTags.CAMPFIRES) && b.getValue(CampfireBlock.LIT);
			case BANHO -> b.is(Blocks.WATER) && b.getFluidState().is(FluidTags.WATER) && b.getFluidState().isSource() && mundo.getBlockState(p.above()).isAir();
			case MUSICA -> b.is(Blocks.JUKEBOX);
			case ALVO -> b.is(Blocks.TARGET);
		};
	}
}
