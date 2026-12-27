package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.GaletocraftMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Escreve uma rua de vila no morro, na altura que {@link Nivel} deu: corta o barranco que está na frente, aterra o que falta embaixo, põe
 * um degrau onde ela sobe e vira ponte por cima d'água ou de uma grota. O desenho da rua continua o mesmo; aqui só muda a altura dele.
 */
public final class Calcamento extends StructureProcessor {
	public static final MapCodec<Calcamento> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.intRange(1, 48).fieldOf("comprido").forGetter(e -> e.comprido),
			BlockState.CODEC.fieldOf("degrau").forGetter(e -> e.degrau),
			BlockState.CODEC.fieldOf("aterro").forGetter(e -> e.aterro),
			BlockState.CODEC.fieldOf("arrimo").forGetter(e -> e.arrimo),
			BlockState.CODEC.fieldOf("ponte").forGetter(e -> e.ponte),
			BlockState.CODEC.fieldOf("estaca").forGetter(e -> e.estaca)).apply(i, Calcamento::new));
	private static final StructureProcessorType<Calcamento> TIPO = () -> CODEC;

	/** Vão maior que isto não se aterra: a rua passa por cima dele em tábuas. */
	private static final int GROTA = 7;
	/** Morro mais alto que isto não se abre até o céu: a rua fura, com este tanto de altura por dentro. */
	private static final int TUNEL = 9, VAO = 5;
	/** Daqui para cima é coisa pendurada de um lado ao outro (o fio de lanternas): não atrapalha o degrau nem pede chão embaixo. */
	private static final int NO_ALTO = 6;
	private static final int FUNDO_DA_ESTACA = 14;
	/** Onde se anda: ali a ponte e o degrau vão de um lado ao outro, mesmo onde a rua tem falha ou tufo de grama. */
	private static final int PISTA_DE = 2, PISTA_ATE = 6;

	private final int comprido;
	private final BlockState degrau, aterro, arrimo, ponte, estaca;

	Calcamento(int comprido, BlockState degrau, BlockState aterro, BlockState arrimo, BlockState ponte, BlockState estaca) {
		this.comprido = comprido;
		this.degrau = degrau;
		this.aterro = aterro;
		this.arrimo = arrimo;
		this.ponte = ponte;
		this.estaca = estaca;
	}

	public static void registrar() {
		Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, GaletocraftMod.id("calcamento"), TIPO);
	}

	@Override
	protected StructureProcessorType<?> getType() {
		return TIPO;
	}

	/** O morro como está antes da rua. */
	interface Morro {
		/** O primeiro bloco livre: o de cima da terra, ou o de cima d'água. */
		int topo(int x, int z);

		BlockState em(BlockPos onde);
	}

	@Override
	public List<StructureBlockInfo> finalizeProcessing(ServerLevelAccessor mundo, BlockPos canto, BlockPos meio, List<StructureBlockInfo> planta, List<StructureBlockInfo> postos, StructurePlaceSettings como) {
		final ServerLevel m = mundo.getLevel();
		final int[] rua = Nivel.daRua(canto, como.getRotation(), comprido, m.getChunkSource().getGenerator(), m, m.getChunkSource().randomState());
		// a planta diz onde o bloco fica na rua; o que chegou aqui já passou pelas outras regras (a grama que nasce no meio da terra)
		final List<StructureBlockInfo> blocos = new ArrayList<>(postos.size());
		for (int i = 0; i < postos.size(); i++)
			blocos.add(new StructureBlockInfo(planta.get(i).pos(), postos.get(i).state(), postos.get(i).nbt()));
		final Heightmap.Types qual = mundo instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
		return escrever(blocos, rua, canto, como.getRotation(), como.getBoundingBox(), new Morro() {
			@Override
			public int topo(int x, int z) {
				return mundo.getHeight(qual, x, z);
			}

			@Override
			public BlockState em(BlockPos onde) {
				return mundo.getBlockState(onde);
			}
		});
	}

	/** caixa: o pedaço de mundo que está sendo escrito agora, ou nulo para a rua inteira. */
	List<StructureBlockInfo> escrever(List<StructureBlockInfo> planta, int[] rua, BlockPos canto, Rotation giro, @Nullable BoundingBox caixa, Morro morro) {
		final List<List<StructureBlockInfo>> colunas = new ArrayList<>();
		for (int i = 0; i < Nivel.LARGURA * comprido; i++)
			colunas.add(new ArrayList<>());
		for (StructureBlockInfo b : planta)
			colunas.get(b.pos().getX() + Nivel.LARGURA * (comprido - 1 - b.pos().getZ())).add(b);
		final List<StructureBlockInfo> r = new ArrayList<>();
		for (int t = 0; t < comprido; t++)
			for (int x = 0; x < Nivel.LARGURA; x++) {
				final BlockPos aqui = Nivel.lugar(canto, giro, comprido, x, t);
				if (caixa == null || caixa.minX() <= aqui.getX() && aqui.getX() <= caixa.maxX() && caixa.minZ() <= aqui.getZ() && aqui.getZ() <= caixa.maxZ())
					coluna(colunas.get(x + Nivel.LARGURA * t), rua, x, t, aqui, morro, r);
			}
		return r;
	}

	private void coluna(List<StructureBlockInfo> planta, int[] rua, int x, int t, BlockPos aqui, Morro morro, List<StructureBlockInfo> r) {
		final int topo = morro.topo(aqui.getX(), aqui.getZ());
		final BlockState capa = morro.em(aqui.atY(topo - 1));
		final boolean molhado = !capa.getFluidState().isEmpty();
		final int livre = molhado ? Math.max(rua[t], topo) : rua[t];
		StructureBlockInfo piso = null;
		int emCima = 0;
		for (StructureBlockInfo b : planta)
			if (b.pos().getY() == 0)
				piso = b;
			else if (b.pos().getY() < NO_ALTO)
				emCima++;
		final boolean calcado = PISTA_DE <= x && x <= PISTA_ATE || piso != null && !solto(piso.state());
		final Direction sobe = emCima == 0 && calcado && livre == rua[t] ? subida(rua, t) : null;
		if (molhado || livre - topo >= GROTA) {
			if (!calcado && emCima < 2) {                                             // flor e capim não ficam boiando; o lampião, sim, com uma tábua embaixo
				for (StructureBlockInfo b : planta)
					if (b.pos().getY() >= NO_ALTO)
						r.add(new StructureBlockInfo(aqui.atY(livre - 1 + b.pos().getY()), b.state(), b.nbt()));
				return;
			}
			por(r, aqui.atY(livre - 1), piso != null && deMadeira(piso.state()) ? piso.state() : ponte);
			if ((x == PISTA_DE || x == PISTA_ATE) && t % 4 == 1)
				estacas(morro, aqui.atY(livre - 2), r);
		} else {
			for (int y = topo - 1; y <= livre - 2; y++)
				por(r, aqui.atY(y), (x == 0 || x == Nivel.LARGURA - 1) && livre - topo > 1 ? arrimo : aterro);
			for (int y = livre; y < (topo - livre > TUNEL ? livre + VAO : topo); y++)
				por(r, aqui.atY(y), Blocks.AIR.defaultBlockState());
			if (piso != null || livre != topo)
				por(r, aqui.atY(livre - 1), piso != null ? piso.state() : capa);
		}
		// o pedaço de mundo ao lado nasce antes e já semeou capim aqui; ele não conta na altura do morro. Na terra ele fica, na pedra e no ar do corte não
		if (topo - livre <= TUNEL && (livre != topo || emCima > 0 || sobe != null || piso != null && !piso.state().is(BlockTags.DIRT)))
			for (int y = Math.max(livre, topo); y <= topo + 1; y++)
				if (morro.em(aqui.atY(y)).getBlock() instanceof VegetationBlock)
					por(r, aqui.atY(y), Blocks.AIR.defaultBlockState());
		for (StructureBlockInfo b : planta)
			if (b.pos().getY() > 0 && (topo - livre <= TUNEL || b.pos().getY() <= VAO))  // no túnel, o que passa do teto fica de fora
				r.add(new StructureBlockInfo(aqui.atY(livre - 1 + b.pos().getY()), soltarDaDescida(b.state(), rua, t), b.nbt()));
		if (sobe != null)
			por(r, aqui.atY(livre), degrau.setValue(StairBlock.FACING, sobe));
	}

	/** Para que lado da planta este passo sobe: o norte é o fim da rua. Nulo: ele é plano, ou é um rego entre duas subidas. */
	static @Nullable Direction subida(int[] rua, int t) {
		final boolean adiante = t + 1 < rua.length && rua[t + 1] > rua[t], atras = t > 0 && rua[t - 1] > rua[t];
		return adiante == atras ? null : adiante ? Direction.NORTH : Direction.SOUTH;
	}

	/** O corrimão e o muro não esticam o braço para o vazio onde o passo do lado fica mais baixo. */
	private static BlockState soltarDaDescida(BlockState b, int[] rua, int t) {
		if (t + 1 < rua.length && rua[t + 1] < rua[t])
			b = semBraco(b, Direction.NORTH);
		return t > 0 && rua[t - 1] < rua[t] ? semBraco(b, Direction.SOUTH) : b;
	}

	private static BlockState semBraco(BlockState b, Direction lado) {
		final var cerca = lado == Direction.NORTH ? BlockStateProperties.NORTH : BlockStateProperties.SOUTH;
		if (b.hasProperty(cerca))
			return b.setValue(cerca, false);
		final var muro = lado == Direction.NORTH ? BlockStateProperties.NORTH_WALL : BlockStateProperties.SOUTH_WALL;
		return b.hasProperty(muro) ? b.setValue(muro, WallSide.NONE).setValue(BlockStateProperties.UP, true) : b;
	}

	private void estacas(Morro morro, BlockPos de, List<StructureBlockInfo> r) {
		for (int i = 0; i < FUNDO_DA_ESTACA; i++) {
			final BlockState b = morro.em(de.below(i));
			if (!b.isAir() && b.getFluidState().isEmpty())
				return;
			por(r, de.below(i), estaca);
		}
	}

	private static boolean solto(BlockState b) {
		return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND);
	}

	private static boolean deMadeira(BlockState b) {
		return b.is(BlockTags.PLANKS) || b.is(BlockTags.LOGS);
	}

	private static void por(List<StructureBlockInfo> r, BlockPos onde, BlockState oQue) {
		r.add(new StructureBlockInfo(onde, oQue, null));
	}
}
