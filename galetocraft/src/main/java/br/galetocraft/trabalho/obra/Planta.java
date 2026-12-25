package br.galetocraft.trabalho.obra;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.Nullable;

/**
 * Uma casa que se pode levantar, lida de uma peça de vila ou de uma das plantas do começo ({@link Plantas}).
 *
 * <p>A camada 0 é a do chão, no lugar do bloco de grama; a frente olha para o norte (z = 0). Cada lugar tem o bloco que fica ali, ar
 * (o que for do mato sai) ou nada (o que houver ali não importa). Da vila não vem o que chama gente, o que há nos baús nem a terra: no
 * quintal vale a de quem constrói.
 */
public final class Planta {
	/** O que o chão de uma coluna pede: nada, terra (a que houver serve), pedra escondida debaixo da casa, ou aquele bloco mesmo. */
	public enum Chao { NADA, TERRA, PEDRA, BLOCO }

	/**
	 * O que se põe de uma vez: quase sempre um bloco só. Porta, cama e planta alta são dois; o primeiro é o que segura.
	 *
	 * @param lugares onde, pela conta de {@link Planta#lugar}
	 * @param custo   em décimos de cada {@link Material}
	 */
	public record Passo(int[] lugares, int[] custo) {
		public int lugar() {
			return lugares[0];
		}
	}

	private final String id, variante;
	private final int largura, altura, fundo;
	private final BlockState[] estados;
	private final Chao[] chao;
	private final Map<Integer, CompoundTag> memorias = new HashMap<>();
	private final List<Passo> passos;
	private final int[] custo = new int[Material.values().length];
	private int soltos;

	/** @param corte quantas camadas da peça ficam abaixo do chão (o alicerce que a vila leva na ladeira); 0 = não é peça de vila */
	Planta(String id, String variante, CompoundTag peca, int corte) {
		this.id = id;
		this.variante = variante;
		final ListTag tam = peca.getListOrEmpty("size");
		this.largura = tam.getIntOr(0, 0);
		this.fundo = tam.getIntOr(2, 0);
		final List<BlockState> paleta = peca.getListOrEmpty("palette").stream().map(t -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) t)).toList();
		final Map<Integer, BlockState> lidos = new HashMap<>();
		int topo = 0;
		for (var t : peca.getListOrEmpty("blocks")) {
			final CompoundTag b = (CompoundTag) t;
			final ListTag p = b.getListOrEmpty("pos");
			final int y = p.getIntOr(1, 0) - corte;
			if (y < 0)
				continue;
			final BlockState s = limpar(paleta.get(b.getIntOr("state", 0)), b.getCompoundOrEmpty("nbt"), corte > 0);
			if (s == null)
				continue;
			final int onde = (y * fundo + p.getIntOr(2, 0)) * largura + p.getIntOr(0, 0);
			lidos.put(onde, s);
			if (s.getBlock() instanceof AbstractBannerBlock || s.getBlock() instanceof SignBlock)
				b.getCompound("nbt").ifPresent(n -> memorias.put(onde, n));
			if (!s.isAir())
				topo = Math.max(topo, y);
		}
		this.altura = topo + 1;
		this.estados = new BlockState[largura * altura * fundo];
		lidos.forEach((onde, s) -> {
			if (onde < estados.length)
				estados[onde] = s;
		});
		this.chao = new Chao[largura * fundo];
		for (int i = 0; i < chao.length; i++)
			if (estados[i] != null && estados[i].isAir())
				estados[i] = emVolta(i);
		final Maquete piso = new Maquete(largura, 2, fundo);
		for (int i = 0; i < Math.min(2 * chao.length, estados.length); i++)
			piso.por(i % largura, i / chao.length, i / largura % fundo, estados[i]);
		for (int i = 0; i < chao.length; i++)
			chao[i] = lerChao(piso, i);
		this.passos = List.copyOf(emOrdem());
		for (Passo p : passos)
			for (int m = 0; m < custo.length; m++)
				custo[m] += p.custo[m];
	}

	// ---------------------------------------------------------------- o que entra na planta

	/** O bloco da peça como ele fica na casa de quem constrói, ou null se ali não importa o que houver. */
	private static @Nullable BlockState limpar(BlockState estado, CompoundTag memoria, boolean daVila) {
		BlockState s = estado;
		if (s.is(Blocks.JIGSAW))
			s = encaixe(memoria.getStringOr("final_state", "minecraft:air"));
		if (s.is(Blocks.STRUCTURE_VOID))
			return null;
		final BlockState outro = Custos.troca(s.getBlock(), daVila);
		if (outro != null)
			return outro;
		// água que corre nasce sozinha da que está parada
		if (s.getBlock() instanceof LiquidBlock && !s.getFluidState().isSource())
			return null;
		if (s.hasProperty(BlockStateProperties.PERSISTENT))
			s = s.setValue(BlockStateProperties.PERSISTENT, true);
		if (s.getBlock() instanceof CopperBulbBlock)
			s = s.setValue(CopperBulbBlock.LIT, true);
		if (s.getBlock() instanceof AbstractFurnaceBlock)
			s = s.setValue(AbstractFurnaceBlock.LIT, false);
		if (s.getBlock() instanceof LecternBlock)
			s = s.setValue(LecternBlock.HAS_BOOK, false);
		if (s.getBlock() instanceof ComposterBlock)
			s = s.setValue(ComposterBlock.LEVEL, 0);
		if (s.getBlock() instanceof CakeBlock)
			s = s.setValue(CakeBlock.BITES, 0);
		if (s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.getBlock() instanceof CocoaBlock)
			s = nova(s);
		return s;
	}

	/** Lavoura recém-plantada: quem come a primeira colheita é quem cuidou dela. */
	private static BlockState nova(BlockState s) {
		for (var p : s.getProperties())
			if (p instanceof IntegerProperty idade && p.getName().equals("age"))
				return s.setValue(idade, 0);
		return s;
	}

	private static BlockState encaixe(String texto) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, texto, false).blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalStateException("encaixe de peça sem sentido: " + texto, e);
		}
	}

	private Chao lerChao(Maquete piso, int coluna) {
		if (estados[coluna] == null)
			return Chao.NADA;
		final BlockState s = estados[coluna], cima = altura > 1 ? estados[coluna + largura * fundo] : null;
		if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.DIRT_PATH) && cima != null && !cima.isAir())
			return cima != null && soFicaNesta(piso, coluna, cima) ? Chao.BLOCO : Chao.TERRA;
		return inteiro(s) && cima != null && inteiro(cima) ? Chao.PEDRA : Chao.BLOCO;
	}

	/** O que está em cima pede a terra dele (a flor, o cacto na areia, a cana na beira da água), ou o chão que houver serve? */
	private boolean soFicaNesta(Maquete piso, int coluna, BlockState cima) {
		final int x = coluna % largura, z = coluna / largura;
		final BlockPos onde = new BlockPos(x, 1, z);
		boolean emQualquer = true;
		for (Block outra : List.of(Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.STONE)) {
			piso.por(x, 0, z, outra.defaultBlockState());
			emQualquer &= cima.canSurvive(piso, onde);
		}
		piso.por(x, 0, z, estados[coluna]);
		return !emQualquer && cima.canSurvive(piso, onde);
	}

	/** O ladrilho em que a gente da vila se reúne não vem; no lugar dele fica o piso que há mais em volta. */
	private BlockState emVolta(int coluna) {
		final int x = coluna % largura, z = coluna / largura;
		final Map<BlockState, Integer> vistos = new LinkedHashMap<>();
		for (int i = Math.max(0, x - 1); i <= Math.min(largura - 1, x + 1); i++)
			for (int j = Math.max(0, z - 1); j <= Math.min(fundo - 1, z + 1); j++) {
				final BlockState s = estados[j * largura + i];
				if (s != null && !s.isAir())
					vistos.merge(s, 1, Integer::sum);
			}
		return vistos.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(Blocks.GRASS_BLOCK.defaultBlockState());
	}

	/** O que muda sozinho num bloco, ou com o uso: a cerca que encosta na outra, a porta aberta, a planta que cresceu. */
	private static final Set<String> MUDA = Set.of("north", "south", "east", "west", "up", "down", "shape", "open", "powered", "lit", "occupied", "in_wall", "age", "stage", "moisture", "distance", "snowy",
			"waterlogged", "honey_level", "tilt", "thickness", "leaves", "note", "instrument", "attached", "disarmed", "layers", "side_chain", "signal_fire", "enabled", "triggered", "berries", "bloom", "cheio");
	private static final Set<Block> TERRAS = Set.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.DIRT_PATH);

	/** O que está no mundo é o que a planta pede? */
	public static boolean igual(BlockState ali, BlockState pede) {
		if (ali == pede)
			return true;
		if (!ali.is(pede.getBlock()))
			return TERRAS.contains(ali.getBlock()) && TERRAS.contains(pede.getBlock()) || pede.getBlock() instanceof WeatheringCopper && ali.getBlock() instanceof WeatheringCopper
					&& WeatheringCopper.getFirst(ali.getBlock()) == WeatheringCopper.getFirst(pede.getBlock());
		for (Property<?> p : pede.getProperties())
			if (!MUDA.contains(p.getName()) && p != BlockStateProperties.CHEST_TYPE && !ali.getValue(p).equals(pede.getValue(p)))
				return false;
		return true;
	}

	private static boolean inteiro(BlockState s) {
		return s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	// ---------------------------------------------------------------- a ordem de quem constrói

	/**
	 * De baixo para cima, e em cada camada primeiro o que se segura sozinho, dando a volta na casa. Quem se apoia em outro espera por ele,
	 * e a água vem por último, com o que boia nela. Quem responde se um bloco para em pé é o próprio bloco, numa maquete que cresce junto.
	 */
	private List<Passo> emOrdem() {
		final Maquete m = new Maquete(largura, altura, fundo);
		for (int i = 0; i < chao.length; i++)
			if (chao[i] == Chao.TERRA || chao[i] == Chao.PEDRA)
				m.por(i % largura, 0, i / largura, estados[i]);
		final List<Passo> ordem = new ArrayList<>(), espera = new ArrayList<>(), agua = new ArrayList<>();
		for (int y = 0; y < altura; y++) {
			for (Passo p : camada(y))
				(estado(p.lugar()).getBlock() instanceof LiquidBlock ? agua : espera).add(p);
			firmar(m, espera, ordem);
		}
		firmar(m, agua, ordem);
		firmar(m, espera, ordem);
		soltos = espera.size() + agua.size();
		ordem.addAll(espera);
		return ordem;
	}

	/** Passa para a ordem tudo o que já para em pé, quantas voltas forem precisas. */
	private void firmar(Maquete m, List<Passo> espera, List<Passo> ordem) {
		for (boolean andou = true; andou;) {
			andou = false;
			for (final Iterator<Passo> i = espera.iterator(); i.hasNext();) {
				final Passo p = i.next();
				if (!fica(m, onde(p.lugar()), estado(p.lugar())))
					continue;
				for (int l : p.lugares)
					m.por(onde(l).getX(), onde(l).getY(), onde(l).getZ(), estado(l));
				ordem.add(p);
				i.remove();
				andou = true;
			}
		}
	}

	/** Este bloco para em pé aqui? */
	static boolean fica(LevelReader mundo, BlockPos p, BlockState s) {
		if (s.getBlock() instanceof FallingBlock)
			return !FallingBlock.isFree(mundo.getBlockState(p.below()));
		if (s.getBlock() instanceof BigDripleafStemBlock)
			return mundo.getBlockState(p.below()).is(BlockTags.BIG_DRIPLEAF_PLACEABLE);
		if (s.canSurvive(mundo, p))
			return true;
		// enfeite que só encosta, e que o jogo deixa onde a gente o pôs: o bolo na mesa de andaime, a fruta na folha, a torneira na parede
		if (s.getBlock() instanceof CakeBlock)
			return !mundo.getBlockState(p.below()).canBeReplaced();
		return (s.getBlock() instanceof ButtonBlock || s.getBlock() instanceof TripWireHookBlock) && !mundo.getBlockState(p.relative(preso(s))).canBeReplaced();
	}

	private static Direction preso(BlockState s) {
		if (s.hasProperty(FaceAttachedHorizontalDirectionalBlock.FACE))
			switch (s.getValue(FaceAttachedHorizontalDirectionalBlock.FACE)) {
				case FLOOR:
					return Direction.DOWN;
				case CEILING:
					return Direction.UP;
				default:
			}
		return s.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
	}

	private List<Passo> camada(int y) {
		final List<Passo> cubos = new ArrayList<>(), resto = new ArrayList<>();
		for (int i = y * largura * fundo; i < (y + 1) * largura * fundo; i++) {
			final BlockState s = estados[i];
			if (s == null || s.isAir() || y == 0 && chao[i] != Chao.BLOCO)
				continue;
			final int[] lugares = juntos(i, s);
			if (lugares.length > 0)
				(inteiro(s) ? cubos : resto).add(new Passo(lugares, Custos.de(s)));
		}
		final List<Passo> r = emVoltaDaCasa(cubos, y);
		r.addAll(emVoltaDaCasa(resto, y));
		return r;
	}

	/** Os lugares que se põem de uma vez com este (vazio se ele é a parte de cima de outro). */
	private int[] juntos(int i, BlockState s) {
		if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			final int cima = i + largura * fundo;
			return s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER || cima >= estados.length || estados[cima] == null
					|| !estados[cima].is(s.getBlock()) ? new int[0] : new int[] { i, cima };
		}
		if (s.getBlock() instanceof BedBlock) {
			final Direction d = s.getValue(BedBlock.FACING);
			final int x = i % largura + d.getStepX(), z = i / largura % fundo + d.getStepZ(), cabeceira = i + d.getStepX() + d.getStepZ() * largura;
			return s.getValue(BedBlock.PART) == BedPart.HEAD || x < 0 || x >= largura || z < 0 || z >= fundo || estados[cabeceira] == null
					|| !estados[cabeceira].is(s.getBlock()) ? new int[0] : new int[] { i, cabeceira };
		}
		if (s.getBlock() instanceof BigDripleafStemBlock || s.getBlock() instanceof BigDripleafBlock) {
			// o talo não fica em pé sem a folha: vai a planta inteira
			if (i >= 2 * largura * fundo && estados[i - largura * fundo] != null && estados[i - largura * fundo].getBlock() instanceof BigDripleafStemBlock)
				return new int[0];
			int n = 1;
			while (i + n * largura * fundo < estados.length && estados[i + (n - 1) * largura * fundo].getBlock() instanceof BigDripleafStemBlock && estados[i + n * largura * fundo] != null)
				n++;
			final int[] l = new int[n];
			Arrays.setAll(l, k -> i + k * largura * fundo);
			return l;
		}
		return new int[] { i };
	}

	/** Parede se sobe dando a volta; piso e telhado cheio, fileira por fileira, indo e vindo. Cada camada começa por um lado. */
	private List<Passo> emVoltaDaCasa(List<Passo> l, int y) {
		int x0 = largura, x1 = 0, z0 = fundo, z1 = 0;
		for (Passo p : l) {
			final BlockPos o = onde(p.lugar());
			x0 = Math.min(x0, o.getX());
			x1 = Math.max(x1, o.getX());
			z0 = Math.min(z0, o.getZ());
			z1 = Math.max(z1, o.getZ());
		}
		final boolean piso = l.size() * 5 > (x1 - x0 + 1) * (z1 - z0 + 1) * 3;
		final double cx = (x0 + x1) / 2.0, cz = (z0 + z1) / 2.0, comeco = y * Math.PI / 2;
		final Comparator<Passo> ordem = piso
				? Comparator.<Passo>comparingInt(p -> onde(p.lugar()).getZ()).thenComparingInt(p -> onde(p.lugar()).getX() * (onde(p.lugar()).getZ() % 2 == 0 ? 1 : -1))
				: Comparator.comparingDouble(p -> {
					final BlockPos o = onde(p.lugar());
					final double a = (Math.atan2(o.getZ() - cz, o.getX() - cx) - comeco) % (2 * Math.PI);
					return a < 0 ? a + 2 * Math.PI : a;
				});
		final List<Passo> r = new ArrayList<>(l);
		r.sort(ordem);
		if (piso && y % 2 == 1)
			Collections.reverse(r);
		return r;
	}

	// ---------------------------------------------------------------- o que perguntam dela

	public String id() {
		return id;
	}

	public String variante() {
		return variante;
	}

	public int largura() {
		return largura;
	}

	public int altura() {
		return altura;
	}

	public int fundo() {
		return fundo;
	}

	/** Todos os lugares da planta, em ordem: x, depois z, depois y. */
	public int lugares() {
		return estados.length;
	}

	public int lugar(int x, int y, int z) {
		return (y * fundo + z) * largura + x;
	}

	/** Onde fica este lugar dentro da planta. */
	public BlockPos onde(int lugar) {
		return new BlockPos(lugar % largura, lugar / (largura * fundo), lugar / largura % fundo);
	}

	/** O bloco deste lugar; ar é para ficar vazio; null, tanto faz. */
	public @Nullable BlockState estado(int lugar) {
		return estados[lugar];
	}

	/** O que o chão pede nesta coluna (x + z × largura). */
	public Chao chao(int coluna) {
		return chao[coluna];
	}

	/** O desenho de uma bandeira ou o que está escrito numa placa. */
	public @Nullable CompoundTag memoria(int lugar) {
		return memorias.get(lugar);
	}

	/** Na ordem em que se constrói. */
	public List<Passo> passos() {
		return passos;
	}

	/** Quanto custa a casa inteira, em décimos de cada material, sem o alicerce da ladeira. */
	public int custo(Material m) {
		return custo[m.ordinal()];
	}

	/** A mesma casa na mesma cor é a mesma planta, lida quantas vezes for. */
	@Override
	public boolean equals(Object outra) {
		return outra instanceof Planta p && p.id.equals(id) && p.variante.equals(variante);
	}

	@Override
	public int hashCode() {
		return id.hashCode() * 31 + variante.hashCode();
	}

	/** Quantos blocos o próprio Minecraft diz que não param em pé (nenhum, numa planta certa). */
	int soltos() {
		return soltos;
	}
}
