package br.galetocraft.client.mapa;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * A cor de cada coluna do chão, vista de cima: a do mapa de papel do Minecraft (com a grama e a água do bioma), clareada e
 * escurecida pelo relevo, com um traço de tinta na beira da água e um pouco do pergaminho por baixo. Só na linha do cliente.
 */
final class Tinta implements BlockAndTintGetter {
	static final int PAPEL = 0xFFE4CF9E;
	private static final int TRACO = 0xFF54351C;
	/** A média da textura: no mapa de papel a lava é um vermelho puro, da cor da seta e do rival, e o gelo é lilás. */
	private static final int LAVA = 0xFFD45A12, GELO = 0xFF91B7FD;
	/** Quanto do papel aparece por baixo da tinta, e quanto o traço da beira da água cobre. */
	private static final float NO_PAPEL = 0.2f, FORCA_TRACO = 0.42f;
	/** Quanto a textura escurece a cor do bioma (medido nas do jogo: grama 0,58, folha 0,56 com furos, água 0,69). */
	private static final float GRAMA = 0.62f, FOLHA = 0.5f, AGUA = 0.74f;
	private static final float PLANO = 0.88f, DEGRAU = 0.06f, MAIS_ESCURO = 0.55f, MAIS_CLARO = 1.1f, PAREDE = 0.42f;
	private static final int FUNDO_MAX = 10;
	/** 17 por 17: as colunas do pedaço e, antes delas, as do vizinho do norte e as do oeste. */
	private static final int L = 17;

	private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
	private final int[] altura = new int[L * L];
	private final boolean[] agua = new boolean[L * L];
	private ClientLevel mundo;
	private BiomeManager biomas;

	/** Os biomas deste pedaço e de mais nenhum: o vizinho que ainda não chegou diz "planícies", e a beira ficaria manchada. */
	static BiomeManager.NoiseBiomeSource soDele(ChunkPos onde, BiomeManager.NoiseBiomeSource pedaco) {
		final int x0 = QuartPos.fromSection(onde.x), z0 = QuartPos.fromSection(onde.z);
		return (x, y, z) -> pedaco.getNoiseBiome(Mth.clamp(x, x0, x0 + 3), y, Mth.clamp(z, z0, z0 + 3));
	}

	/**
	 * Enche as 256 cores do pedaço (z * 16 + x); 0 = nada ali. Sem um dos vizinhos, a beira daquele lado sai plana e o pedaço
	 * volta à fila quando ele chegar.
	 *
	 * @param teto de onde começar a descer: só importa onde o céu é pedra (o Nether)
	 */
	void pintar(ClientLevel mundo, LevelChunk c, @Nullable LevelChunk norte, @Nullable LevelChunk oeste, int teto, int[] saida) {
		this.mundo = mundo;
		biomas = mundo.getBiomeManager().withDifferentSource(soDele(c.getPos(), c));
		final int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(), nada = mundo.getMinY() - 1;
		for (int z = 0; z < 16; z++)
			for (int x = 0; x < 16; x++) {
				final int y = descer(c, x0 + x, z0 + z, teto), i = (z + 1) * L + x + 1;
				altura[i] = y;
				saida[z << 4 | x] = y == nada ? 0 : cor(c, y, y == teto);
				agua[i] = y != nada && c.getFluidState(p).is(FluidTags.WATER);
			}
		for (int k = 0; k < 16; k++) {
			vizinha(norte, x0 + k, z0 - 1, teto, k + 1, L + k + 1);
			vizinha(oeste, x0 - 1, z0 + k, teto, (k + 1) * L, (k + 1) * L + 1);
		}
		for (int z = 0; z < 16; z++)
			for (int x = 0; x < 16; x++) {
				final int i = (z + 1) * L + x + 1, n = i - L, o = i - 1, k = z << 4 | x;
				if (saida[k] == 0)
					continue;
				// a luz vem do noroeste; no fundo da água quem manda é a profundidade
				float luz = agua[i] ? 1 : Mth.clamp(PLANO + DEGRAU * (2 * altura[i] - altura[n] - altura[o]), MAIS_ESCURO, MAIS_CLARO);
				int cor = vezes(saida[k], luz);
				if (agua[i] != agua[n] || agua[i] != agua[o])
					cor = misturar(cor, TRACO, FORCA_TRACO);
				saida[k] = misturar(cor, PAPEL, NO_PAPEL);
			}
		this.mundo = null;
		biomas = null;
	}

	/** A coluna do pedaço ao lado, para a sombra e o traço da beira; sem ele, copia a de dentro. */
	private void vizinha(@Nullable LevelChunk c, int x, int z, int teto, int fora, int dentro) {
		final int y = c == null ? altura[dentro] : descer(c, x, z, teto);
		altura[fora] = y < mundo.getMinY() ? altura[dentro] : y;
		agua[fora] = c == null || y < mundo.getMinY() ? agua[dentro] : c.getFluidState(p).is(FluidTags.WATER);
	}

	/** Deixa {@link #p} no bloco que se vê de cima e devolve a altura dele, ou uma abaixo do fundo do mundo se não há nenhum. */
	private int descer(LevelChunk c, int x, int z, int teto) {
		final int min = mundo.getMinY();
		int y = Math.min(c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), teto);
		BlockState s = c.getBlockState(p.set(x, y, z));
		MapColor cor = s.getMapColor(this, p);
		// passa pelo ar e pelo vidro, e também pelo capim, pela flor e pelo trigo verde: o que se vê é o chão deles
		while (y > min && (cor == MapColor.NONE || cor == MapColor.PLANT && !s.blocksMotion())) {
			s = c.getBlockState(p.setY(--y));
			cor = s.getMapColor(this, p);
		}
		return cor == MapColor.NONE ? min - 1 : y;
	}

	/** @param parede o bloco está na altura do teto da fatia: no Nether, é um paredão e não o chão */
	private int cor(LevelChunk c, int y, boolean parede) {
		final BlockState s = c.getBlockState(p);
		final MapColor cor = s.getMapColor(this, p);
		final int propria = s.getFluidState().is(FluidTags.LAVA) ? LAVA : cor == MapColor.ICE ? GELO : 0xFF000000 | cor.col;
		if (parede)
			return vezes(propria, PAREDE);
		if (cor == MapColor.WATER && s.getFluidState().is(FluidTags.WATER)) {
			int fundo = 0;
			q.set(p);
			while (fundo < FUNDO_MAX && c.getFluidState(q.setY(y - fundo - 1)).is(FluidTags.WATER))
				fundo++;
			return vezes(getBlockTint(p, BiomeColors.WATER_COLOR_RESOLVER), AGUA * (1.22f - 0.05f * fundo));
		}
		final int tinta = Minecraft.getInstance().getBlockColors().getColor(s, this, p, 0);
		return tinta == -1 ? propria : vezes(tinta, s.is(BlockTags.LEAVES) ? FOLHA : GRAMA);
	}

	private static int vezes(int rgb, float k) {
		final int r = Math.min(255, (int) ((rgb >> 16 & 255) * k)), g = Math.min(255, (int) ((rgb >> 8 & 255) * k)), b = Math.min(255, (int) ((rgb & 255) * k));
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	static int misturar(int a, int b, float quanto) {
		final int r = (int) Mth.lerp(quanto, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(quanto, a >> 8 & 255, b >> 8 & 255),
				z = (int) Mth.lerp(quanto, a & 255, b & 255);
		return 0xFF000000 | r << 16 | g << 8 | z;
	}

	// ---- por onde o BlockColors olha: a cor do bioma daquela coluna, sem a média de 25 delas nem o cache do mundo, que só
	// guarda 256 pedaços e aqui daria sempre errado

	@Override
	public int getBlockTint(BlockPos onde, ColorResolver qual) {
		return qual.getColor(biomas.getBiome(onde).value(), onde.getX(), onde.getZ());
	}

	@Override
	public float getShade(Direction lado, boolean sombra) {
		return 1;
	}

	@Override
	public LevelLightEngine getLightEngine() {
		return mundo.getLightEngine();
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(BlockPos onde) {
		return mundo.getBlockEntity(onde);
	}

	@Override
	public BlockState getBlockState(BlockPos onde) {
		return mundo.getBlockState(onde);
	}

	@Override
	public FluidState getFluidState(BlockPos onde) {
		return mundo.getFluidState(onde);
	}

	@Override
	public int getHeight() {
		return mundo.getHeight();
	}

	@Override
	public int getMinY() {
		return mundo.getMinY();
	}
}
