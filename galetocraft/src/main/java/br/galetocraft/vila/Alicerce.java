package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/**
 * Casa de vila não fica solta no ar: onde o morro foge de baixo do lote, a terra do lugar sobe até ele e desce em volta, como um ombro de
 * morro. O Minecraft só engrossa uns quatro blocos embaixo de cada peça, e na ladeira íngreme a casa ficava numa laje pendurada no vazio.
 */
public final class Alicerce {
	/** Grota mais funda que isto não se enche: a casa fica na beira dela. */
	private static final int FUNDO = 64;
	/** Até onde o ombro se estende. É também até onde o Minecraft chama por uma construção: além disto ele seria cortado reto. */
	static final int OMBRO = 12;
	/** Em cima o barranco é de terra; daí para baixo, de pedra, como em qualquer morro. */
	private static final int TERRA = 3;

	/** O terreno de uma peça e a altura do bloco em que se pisa nela. */
	record Lote(BoundingBox terreno, int chao) {
		/** A quantos blocos da beira dele fica esta coluna; 0 se é dele. */
		private double longe(int x, int z) {
			return Math.hypot(Math.max(Math.max(terreno.minX() - x, x - terreno.maxX()), 0), Math.max(Math.max(terreno.minZ() - z, z - terreno.maxZ()), 0));
		}
	}

	private Alicerce() {}

	/** Depois de postas as peças de uma construção neste pedaço de mundo. Só as nossas vilas ganham alicerce. */
	public static void descer(WorldGenLevel mundo, BoundingBox pedaco, List<StructurePiece> pecas) {
		final List<Lote> lotes = new ArrayList<>(), ruas = new ArrayList<>();
		boolean areia = false;
		for (StructurePiece s : pecas)
			if (s instanceof PoolElementStructurePiece p && s.getBoundingBox().inflatedBy(OMBRO).intersects(pedaco))
				if (Nivel.ehLote(p)) {
					lotes.add(new Lote(p.getBoundingBox(), Nivel.chao(p)));
					areia |= Povos.naAreia(Nivel.planta(p).split("/")[1]);
				} else if (Nivel.ehRua(p))
					ruas.add(new Lote(p.getBoundingBox(), 0));
		if (lotes.isEmpty())
			return;
		for (int x = pedaco.minX(); x <= pedaco.maxX(); x++)
			for (int z = pedaco.minZ(); z <= pedaco.maxZ(); z++) {
				boolean mato = true;
				for (Lote l : lotes)
					if (l.longe(x, z) == 0) {
						mato = false;
						final BlockPos pe = new BlockPos(x, l.terreno.minY(), z);
						if (!vazio(mundo.getBlockState(pe)))
							encher(mundo, pe.below(), false, areia);
					}
				for (Lote r : ruas)
					mato &= r.longe(x, z) > 0;
				if (mato)
					encher(mundo, new BlockPos(x, ombro(lotes, x, z), z), true, areia);
			}
	}

	/** Até que altura a terra tem de chegar nesta coluna de fora dos lotes: perto deles desce mansa, longe desce íngreme. */
	static int ombro(List<Lote> lotes, int x, int z) {
		int alto = Integer.MIN_VALUE;
		for (Lote l : lotes) {
			final double d = l.longe(x, z);
			if (d <= OMBRO) {
				final double torto = Math.max(d + torto(x, z) * Math.min(d - 1, 3) / 4, 1);
				alto = Math.max(alto, l.chao - (int) Math.round(torto + torto * torto / 5));
			}
		}
		return alto;
	}

	/** Morro nenhum desce em degraus retos: a encosta entra e sai até dois blocos, sempre igual no mesmo lugar. */
	private static double torto(int x, int z) {
		return Math.sin(x * .37 + 2 * Math.sin(z * .23)) + Math.cos(z * .41 + 2 * Math.sin(x * .19));
	}

	private static void encher(WorldGenLevel mundo, BlockPos de, boolean mato, boolean areia) {
		if (mundo.isOutsideBuildHeight(de))
			return;
		final List<BlockState> falta = coluna(n -> mundo.getBlockState(de.below(n)), mato && mundo.getFluidState(de.above()).isEmpty(), () -> solo(mundo, de, areia));
		for (int n = 0; n < falta.size(); n++)
			mundo.setBlock(de.below(n), falta.get(n), Block.UPDATE_CLIENTS);
	}

	/** O chão do lugar, para quando embaixo só há pedra, ou o cascalho do fundo de um rio. */
	private static BlockState solo(WorldGenLevel mundo, BlockPos onde, boolean areia) {
		final Holder<Biome> bioma = mundo.getBiome(onde);
		return (bioma.is(BiomeTags.IS_BADLANDS) ? Blocks.RED_SAND : areia || bioma.is(Biomes.DESERT) ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
	}

	/**
	 * O que falta daqui até o chão, de cima para baixo. embaixo: o que há no mundo a tantos blocos daqui. aoAr: nada vai por cima, e o capim
	 * cresce. solo: a terra do lugar, para quem só acha pedra.
	 */
	static List<BlockState> coluna(IntFunction<BlockState> embaixo, boolean aoAr, Supplier<BlockState> solo) {
		int vao = 0;
		while (vao < FUNDO && vazio(embaixo.apply(vao)))
			vao++;
		final List<BlockState> r = new ArrayList<>();
		if (vao == 0 || vao == FUNDO)
			return r;
		final BlockState chao = embaixo.apply(vao), terra = ehSolo(chao) ? chao : solo.get();
		for (int n = 0; n < vao; n++)
			r.add(n > 0 || !aoAr ? camada(terra, n) : terra.is(Blocks.DIRT) ? Blocks.GRASS_BLOCK.defaultBlockState() : terra); // na sombra o capim tinha morrido
		if (chao.is(BlockTags.DIRT)) // o capim que ficou enterrado
			r.add(camada(chao, vao));
		return r;
	}

	private static BlockState camada(BlockState terra, int fundo) {
		if (terra.is(BlockTags.TERRACOTTA))
			return terra;
		if (terra.is(BlockTags.SAND))
			return (terra.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE).defaultBlockState();
		return (fundo < TERRA ? Blocks.DIRT : Blocks.STONE).defaultBlockState();
	}

	private static boolean ehSolo(BlockState b) {
		return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(BlockTags.TERRACOTTA);
	}

	/** Ar, água, capim e copa de árvore não seguram casa. */
	private static boolean vazio(BlockState b) {
		return b.isAir() || b.canBeReplaced() || b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS);
	}
}
