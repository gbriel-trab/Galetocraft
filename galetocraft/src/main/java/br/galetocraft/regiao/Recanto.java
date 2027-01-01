package br.galetocraft.regiao;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import br.galetocraft.regiao.Regioes.Pedido;
import br.galetocraft.regiao.Regioes.Regiao;

/**
 * Um recanto: um canto da base que se parece com uma região do mundo. O marco conta os blocos em volta e sabe sozinho com qual delas o
 * lugar se parece; cada um dos três pedidos da região que está cumprido é uma estrela. Aqui ficam só as contas.
 */
public final class Recanto {
	/** Até onde o marco olha: para os lados, para baixo e para cima. */
	public static final int RAIO = 5, FUNDO = 2, ALTO = 6;
	public static final int ESTRELAS = 3;
	/** O que dá e sobra para dizer que o lugar já se parece com alguma coisa, e quanto outra região precisa ganhar para tomar o lugar da de antes. */
	private static final double PARECE = 1, MUDA = 0.5;

	/** Quais pedidos cada bloco atende: um por bit, três por região. */
	private static final Map<Block, Long> ATENDE = new IdentityHashMap<>();

	/** @param tem quantos blocos de cada pedido há em volta */
	public record Leitura(List<Integer> tem, int estrelas) {}

	private Recanto() {}

	static void registrar() {
		CommonLifecycleEvents.TAGS_LOADED.register((registros, cliente) -> {
			synchronized (ATENDE) {
				ATENDE.clear();
			}
		});
	}

	// ---------------------------------------------------------------- que bloco serve para quê

	/** Este bloco serve para este pedido? */
	public static boolean serve(Pedido p, BlockState estado) {
		return p.blocos().stream().anyMatch(b -> b.startsWith("#") ? estado.is(grupo(b)) : estado.is(bloco(b)));
	}

	static TagKey<Block> grupo(String nome) {
		return TagKey.create(Registries.BLOCK, Identifier.parse(nome.substring(1)));
	}

	static Block bloco(String nome) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.parse(nome));
	}

	private static long atende(Block b) {
		synchronized (ATENDE) {
			return ATENDE.computeIfAbsent(b, x -> {
				long bits = 0;
				final List<Regiao> todas = Regioes.todas();
				for (int r = 0; r < todas.size(); r++)
					for (int p = 0; p < ESTRELAS; p++)
						if (serve(todas.get(r).pedidos().get(p), x.defaultBlockState()))
							bits |= 1L << r * ESTRELAS + p;
				return bits;
			});
		}
	}

	// ---------------------------------------------------------------- as contas

	/** Quantos blocos de cada pedido de cada região há em volta deste ponto: três números por região, na ordem do Atlas. */
	public static int[] contar(BlockGetter mundo, BlockPos meio) {
		final int[] n = new int[Regioes.todas().size() * ESTRELAS];
		final long agua = atende(Blocks.WATER);
		for (BlockPos p : BlockPos.betweenClosed(meio.offset(-RAIO, -FUNDO, -RAIO), meio.offset(RAIO, ALTO, RAIO))) {
			final BlockState e = mundo.getBlockState(p);
			if (e.isAir())
				continue;
			long bits = atende(e.getBlock()) | (e.getFluidState().is(FluidTags.WATER) ? agua : 0);
			while (bits != 0) {
				n[Long.numberOfTrailingZeros(bits)]++;
				bits &= bits - 1;
			}
		}
		return n;
	}

	public static Leitura ler(int[] contagem, Regiao r) {
		final int de = Regioes.todas().indexOf(r) * ESTRELAS;
		final List<Integer> tem = IntStream.range(0, ESTRELAS).mapToObj(i -> contagem[de + i]).toList();
		return new Leitura(tem, (int) IntStream.range(0, ESTRELAS).filter(i -> tem.get(i) >= r.pedidos().get(i).quantos()).count());
	}

	/** O quanto o lugar se parece com esta região: de 0 a 3, e cada estrela pesa mais do que a metade de dois pedidos. */
	static double parece(int[] contagem, Regiao r) {
		final Leitura l = ler(contagem, r);
		return l.estrelas() + IntStream.range(0, ESTRELAS).mapToDouble(i -> Math.min(1, l.tem().get(i) / (double) r.pedidos().get(i).quantos())).sum();
	}

	/**
	 * Com que região o lugar se parece mais. A de antes só dá a vez se a outra ganha com folga; e, enquanto ainda não há nada montado, vale a
	 * do bioma em que o marco está.
	 */
	public static @Nullable Regiao parecida(int[] contagem, @Nullable Regiao antes, @Nullable Regiao doBioma) {
		final Regiao atual = antes != null ? antes : doBioma;
		Regiao melhor = atual;
		double quanto = atual == null ? 0 : parece(contagem, atual);
		for (Regiao r : Regioes.todas()) {
			final double p = parece(contagem, r);
			if (p >= PARECE && p > quanto + (melhor == atual && atual != null ? MUDA : 0)) {
				melhor = r;
				quanto = p;
			}
		}
		return melhor;
	}
}
