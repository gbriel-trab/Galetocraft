package br.galetocraft.trabalho.obra;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Um mundo de mentira do tamanho de uma planta, com o chão de terra embaixo e em volta. Serve para perguntar aos próprios blocos se
 * param em pé, antes de pôr um só de verdade, e para desenhar a casa numa tela.
 */
public class Maquete implements LevelReader {
	private final int largura, altura, fundo;
	private final BlockState[] blocos;

	public Maquete(int largura, int altura, int fundo) {
		this.largura = largura;
		this.altura = altura;
		this.fundo = fundo;
		this.blocos = new BlockState[largura * altura * fundo];
	}

	public void por(int x, int y, int z, @Nullable BlockState estado) {
		blocos[(y * fundo + z) * largura + x] = estado;
	}

	@Override
	public BlockState getBlockState(BlockPos p) {
		if (p.getX() >= 0 && p.getX() < largura && p.getZ() >= 0 && p.getZ() < fundo && p.getY() >= 0 && p.getY() < altura) {
			final BlockState s = blocos[(p.getY() * fundo + p.getZ()) * largura + p.getX()];
			return s == null ? Blocks.AIR.defaultBlockState() : s;
		}
		return p.getY() < 0 ? Blocks.DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState();
	}

	@Override
	public FluidState getFluidState(BlockPos p) {
		return getBlockState(p).getFluidState();
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(BlockPos p) {
		return null;
	}

	/** Claro para a lavoura e escuro para o cogumelo: aqui os dois ficam bem. */
	@Override
	public int getRawBrightness(BlockPos p, int menos) {
		return 12;
	}

	/** A sombra de cada lado do bloco, como no mundo de cima. */
	@Override
	public float getShade(Direction lado, boolean comSombra) {
		return !comSombra ? 1 : switch (lado) {
			case DOWN -> 0.5f;
			case UP -> 1;
			case NORTH, SOUTH -> 0.8f;
			case WEST, EAST -> 0.6f;
		};
	}

	/** A cor do capim e das folhas; quem desenha diz a de verdade. */
	@Override
	public int getBlockTint(BlockPos p, ColorResolver cor) {
		return -1;
	}

	@Override
	public int getHeight() {
		return 384;
	}

	@Override
	public int getMinY() {
		return -64;
	}

	// ---------------------------------------------------------------- o que nenhum bloco pergunta numa maquete

	@Override
	public LevelLightEngine getLightEngine() {
		return LevelLightEngine.EMPTY;
	}

	@Override
	public @Nullable ChunkAccess getChunk(int x, int z, ChunkStatus ate, boolean esperar) {
		return null;
	}

	@Override
	public boolean hasChunk(int x, int z) {
		return true;
	}

	@Override
	public int getHeight(Heightmap.Types tipo, int x, int z) {
		return altura;
	}

	@Override
	public int getSkyDarken() {
		return 0;
	}

	@Override
	public BiomeManager getBiomeManager() {
		return new BiomeManager(this, 0);
	}

	@Override
	public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
		throw new UnsupportedOperationException("maquete não tem bioma");
	}

	@Override
	public boolean isClientSide() {
		return false;
	}

	@Override
	public int getSeaLevel() {
		return 0;
	}

	@Override
	public DimensionType dimensionType() {
		throw new UnsupportedOperationException("maquete não tem dimensão");
	}

	@Override
	public RegistryAccess registryAccess() {
		return RegistryAccess.EMPTY;
	}

	@Override
	public FeatureFlagSet enabledFeatures() {
		return FeatureFlags.DEFAULT_FLAGS;
	}

	@Override
	public EnvironmentAttributeReader environmentAttributes() {
		return EnvironmentAttributeReader.EMPTY;
	}

	@Override
	public WorldBorder getWorldBorder() {
		return new WorldBorder();
	}

	@Override
	public BlockGetter getChunkForCollisions(int x, int z) {
		return this;
	}

	@Override
	public List<VoxelShape> getEntityCollisions(@Nullable Entity quem, AABB onde) {
		return List.of();
	}
}
