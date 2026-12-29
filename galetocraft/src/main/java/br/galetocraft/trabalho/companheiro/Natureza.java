package br.galetocraft.trabalho.companheiro;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import java.util.Set;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MossyCarpetBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

/** O que o mundo põe sozinho e o que é coisa de gente. Na dúvida, é coisa de gente, e o companheiro não mexe. */
public final class Natureza {
	private static final Set<Block> DO_MATO = Set.of(Blocks.VINE, Blocks.COCOA, Blocks.BEE_NEST, Blocks.GLOW_LICHEN, Blocks.GRAVEL, Blocks.CLAY, Blocks.CACTUS, Blocks.SUGAR_CANE,
			Blocks.PUMPKIN, Blocks.MELON, Blocks.MOSS_CARPET, Blocks.PALE_HANGING_MOSS, Blocks.CREAKING_HEART, Blocks.RESIN_CLUMP, Blocks.BIG_DRIPLEAF, Blocks.BIG_DRIPLEAF_STEM,
			Blocks.SPORE_BLOSSOM, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.RED_MUSHROOM_BLOCK, Blocks.BROWN_MUSHROOM_BLOCK, Blocks.SHROOMLIGHT, Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT,
			Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.DIRT_PATH, Blocks.HANGING_ROOTS,
			Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK, Blocks.POINTED_DRIPSTONE, Blocks.CHORUS_PLANT, Blocks.END_STONE);

	private Natureza() {}

	/** Tora de árvore como nasce no mundo (inclui caule do Nether, pé de cogumelo gigante e raiz de mangue): nem descascada, nem de seis lados iguais. */
	public static boolean tora(BlockState s) {
		if (s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.MANGROVE_ROOTS))
			return true;
		if (!s.is(BlockTags.LOGS))
			return false;
		final String nome = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return !nome.startsWith("stripped_") && !nome.endsWith("_wood") && !nome.endsWith("_hyphae");
	}

	/** Folha que nasceu ali: a que alguém pôs fica marcada pelo próprio jogo. */
	public static boolean folha(BlockState s) {
		return s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT);
	}

	/** Bloco que existe no mato sem ninguém ter posto. */
	public static boolean natural(BlockState s) {
		return s.getBlock() instanceof LeavesBlock ? folha(s)
				: s.canBeReplaced() || tora(s) || s.getBlock() instanceof VegetationBlock || s.getBlock() instanceof BambooStalkBlock || s.getBlock() instanceof MossyCarpetBlock
						|| s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.NYLIUM)
						|| s.is(BlockTags.WART_BLOCKS) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || DO_MATO.contains(s.getBlock()) || minerio(s);
	}

	public static boolean minerio(BlockState s) {
		return s.is(ConventionalBlockTags.ORES) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.COPPER_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.GOLD_ORES)
				|| s.is(BlockTags.LAPIS_ORES) || s.is(BlockTags.REDSTONE_ORES) || s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.EMERALD_ORES) || s.is(Blocks.NETHER_QUARTZ_ORE)
				|| s.is(Blocks.ANCIENT_DEBRIS);
	}

	/** Pedra de debaixo da terra, onde um corredor pode começar. */
	static boolean pedra(BlockState s) {
		return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(Blocks.CALCITE) || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.END_STONE);
	}

	/** O que um corredor atravessa: a pedra, os minérios e os bolsões de terra e cascalho. */
	static boolean chaoFundo(BlockState s) {
		return pedra(s) || minerio(s) || s.is(BlockTags.DIRT) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL);
	}

	/** O que mais o mundo tem debaixo da terra, além do que é {@link #natural}: arenito, terracota, basalto, obsidiana, veio de minério bruto. */
	private static final Set<Block> DO_FUNDO = Set.of(Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.BASALT, Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.MAGMA_BLOCK,
			Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.AMETHYST_BLOCK, Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.BONE_BLOCK, Blocks.PRISMARINE,
			Blocks.GLOWSTONE, Blocks.SCULK, Blocks.COBWEB, Blocks.INFESTED_STONE, Blocks.INFESTED_DEEPSLATE);

	/** Bloco do terreno que se tira de um buraco: nem planta, nem árvore, nem coisa de gente. */
	public static boolean terreno(BlockState s) {
		if (s.isAir() || s.canBeReplaced() || tora(s) || s.getBlock() instanceof LeavesBlock || s.getBlock() instanceof VegetationBlock || s.getBlock() instanceof BambooStalkBlock)
			return false;
		return natural(s) || s.is(BlockTags.TERRACOTTA) || DO_FUNDO.contains(s.getBlock());
	}

	/** Tirar este bloco soltaria água ou lava no buraco. */
	public static boolean seguraLiquido(BlockGetter mundo, BlockPos p) {
		for (Direction d : Direction.values())
			if (d != Direction.DOWN && !mundo.getFluidState(p.relative(d)).isEmpty() || mundo.getFluidState(p.relative(d)).is(FluidTags.LAVA))
				return true;
		return false;
	}
}
