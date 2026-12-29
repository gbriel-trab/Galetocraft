package br.galetocraft.trabalho.companheiro;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Uma árvore do mato, e não a parede de uma casa de toras: tem copa que nasceu ali e nenhum tronco encosta em coisa de gente
 * ({@link Natureza}). Cogumelo gigante, caule do Nether e mangue também são árvores.
 *
 * @param toras de cima para baixo: quem corta só um pedaço nunca deixa um pedaço no ar
 * @param pes   onde ela nasce da terra: é onde a muda volta
 * @param copa  as folhas (ou o chapéu) que podem cair depois dela
 */
public record Arvore(List<BlockPos> toras, List<BlockPos> pes, List<BlockPos> copa) {
	/** Quantas toras e quantas folhas olha, no máximo, e até onde para os lados. */
	private static final int PROCURA = 600, LADO = 10;
	/** Folhas que nasceram ali encostadas nos troncos de cima, no mínimo; e pés no chão, no máximo: uma parede de toras tem mais. */
	private static final int FOLHAS = 4, PES = 8;
	/** Quantos andares contam como "de cima", e a quantos passos do tronco uma folha ainda é desta árvore. */
	private static final int ANDARES = 3, PASSOS = 6;
	/** Quantos troncos podem faltar no meio, e ela ainda ser uma só. */
	private static final int VAO = 4;

	/** A árvore deste tronco, ou null se não é tronco ou se pode ser coisa de alguém. */
	public static @Nullable Arvore achar(BlockGetter mundo, BlockPos tronco) {
		final BlockState s = mundo.getBlockState(tronco);
		if (!Natureza.tora(s))
			return null;
		final Arvore a = de(mundo, tronco, List.of(tronco), s);
		if (a == null) { // só o toco? A copa está por cima do que falta
			BlockPos p = tronco.above();
			while (igual(s, mundo.getBlockState(p)))
				p = p.above();
			p = passar(mundo, p, Direction.UP);
			return igual(s, mundo.getBlockState(p)) ? de(mundo, tronco, List.of(tronco, p), s) : null;
		}
		if (!a.pes.isEmpty())
			return a;
		// alguém já tirou uns troncos de baixo: o toco que ficou é dela, e a muda volta ao chão de antes
		final BlockPos p = passar(mundo, a.toras.getLast().below(), Direction.DOWN);
		if (igual(s, mundo.getBlockState(p)))
			return Objects.requireNonNullElse(de(mundo, tronco, List.of(tronco, p), s), a);
		return chao(mundo, p) ? new Arvore(a.toras, List.of(p.above()), a.copa) : a;
	}

	/** Atravessa o vão que alguém abriu no tronco. */
	private static BlockPos passar(BlockGetter mundo, BlockPos p, Direction para) {
		BlockPos q = p;
		for (int i = 0; i < VAO && mundo.getBlockState(q).canBeReplaced(); i++)
			q = q.relative(para);
		return q;
	}

	/** Apontou para a copa? O tronco a que esta folha está presa; o próprio tronco, se já é ele (null = nem um nem outro). */
	public static @Nullable BlockPos tronco(BlockGetter mundo, BlockPos p) {
		BlockPos daqui = p;
		for (int falta = LeavesBlock.DECAY_DISTANCE - 1; falta > 0;) {
			final BlockState s = mundo.getBlockState(daqui);
			if (Natureza.tora(s))
				return daqui;
			if (!Natureza.folha(s) || s.getValue(LeavesBlock.DISTANCE) > falta)
				return null;
			falta = s.getValue(LeavesBlock.DISTANCE) - 1;
			BlockPos passo = null;
			for (Direction d : Direction.values()) {
				final BlockState v = mundo.getBlockState(daqui.relative(d));
				if (falta == 0 ? Natureza.tora(v) : Natureza.folha(v) && v.getValue(LeavesBlock.DISTANCE) == falta) {
					passo = daqui.relative(d);
					break;
				}
			}
			if (passo == null)
				return null;
			daqui = passo;
			if (falta == 0)
				return daqui;
		}
		return null;
	}

	/** Alguém acabou de tirar um tronco destes daqui: o que sobrou da árvore dele. */
	static @Nullable Arvore resto(BlockGetter mundo, BlockPos falta, BlockState tronco) {
		if (!Natureza.tora(tronco))
			return null;
		final List<BlockPos> volta = new ArrayList<>();
		emVolta(falta, p -> {
			if (igual(tronco, mundo.getBlockState(p)))
				volta.add(p);
		});
		final Arvore a = volta.isEmpty() ? null : de(mundo, falta, volta, tronco);
		return a == null || !chao(mundo, falta.below()) ? a : new Arvore(a.toras, com(a.pes, falta), a.copa);
	}

	private static List<BlockPos> com(List<BlockPos> l, BlockPos mais) {
		final List<BlockPos> r = new ArrayList<>(l);
		r.add(mais);
		return List.copyOf(r);
	}

	private static @Nullable Arvore de(BlockGetter mundo, BlockPos meio, Collection<BlockPos> comeco, BlockState tipo) {
		final Set<BlockPos> toras = new HashSet<>(comeco);
		final Deque<BlockPos> fila = new ArrayDeque<>(comeco);
		while (!fila.isEmpty() && toras.size() < PROCURA)
			emVolta(fila.poll(), p -> {
				if (perto(meio, p) && !toras.contains(p) && igual(tipo, mundo.getBlockState(p))) {
					toras.add(p);
					fila.add(p);
				}
			});
		int topo = Integer.MIN_VALUE;
		final List<BlockPos> pes = new ArrayList<>();
		for (BlockPos t : toras) {
			topo = Math.max(topo, t.getY());
			for (Direction d : Direction.values())
				if (!Natureza.natural(mundo.getBlockState(t.relative(d))))
					return null;
			if (chao(mundo, t.below()))
				pes.add(t);
		}
		if (pes.size() > PES)
			return null;
		final Predicate<BlockState> copa = copa(tipo);
		final Set<BlockPos> encostadas = new HashSet<>();
		for (BlockPos t : toras)
			if (t.getY() > topo - ANDARES)
				emVolta(t, p -> {
					if (copa.test(mundo.getBlockState(p)))
						encostadas.add(p);
				});
		if (encostadas.size() < FOLHAS)
			return null;
		final Comparator<BlockPos> deCima = Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed().thenComparingDouble(p -> p.distSqr(meio)).thenComparing(Comparator.naturalOrder());
		return new Arvore(toras.stream().sorted(deCima).toList(), List.copyOf(pes), copa(mundo, toras, copa));
	}

	/** As folhas a poucos passos dos troncos, das mais perto para as mais longe. */
	private static List<BlockPos> copa(BlockGetter mundo, Set<BlockPos> toras, Predicate<BlockState> copa) {
		final Map<BlockPos, Integer> passos = new HashMap<>();
		final Deque<BlockPos> fila = new ArrayDeque<>(toras);
		final List<BlockPos> folhas = new ArrayList<>();
		while (!fila.isEmpty() && folhas.size() < PROCURA) {
			final BlockPos de = fila.poll();
			final int n = passos.getOrDefault(de, 0) + 1;
			if (n <= PASSOS)
				emVolta(de, p -> {
					if (!toras.contains(p) && !passos.containsKey(p) && copa.test(mundo.getBlockState(p))) {
						passos.put(p, n);
						folhas.add(p);
						fila.add(p);
					}
				});
		}
		return List.copyOf(folhas);
	}

	private static Predicate<BlockState> copa(BlockState tipo) {
		if (tipo.is(Blocks.MUSHROOM_STEM))
			return s -> s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK);
		if (tipo.is(BlockTags.CRIMSON_STEMS) || tipo.is(BlockTags.WARPED_STEMS))
			return s -> s.is(BlockTags.WART_BLOCKS) || s.is(Blocks.SHROOMLIGHT);
		return Natureza::folha;
	}

	/** O mangue é uma árvore só, do tronco às raízes. */
	private static boolean igual(BlockState tipo, BlockState s) {
		return s.is(tipo.getBlock()) || mangue(tipo) && mangue(s);
	}

	private static boolean mangue(BlockState s) {
		return s.is(Blocks.MANGROVE_LOG) || s.is(Blocks.MANGROVE_ROOTS);
	}

	/** Terra, areia, pedra: o que segura uma árvore. */
	private static boolean chao(BlockGetter mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		return !s.canBeReplaced() && !Natureza.tora(s) && !Natureza.folha(s) && Natureza.natural(s);
	}

	private static boolean perto(BlockPos meio, BlockPos p) {
		return Math.abs(p.getX() - meio.getX()) <= LADO && Math.abs(p.getZ() - meio.getZ()) <= LADO;
	}

	/** Os 26 lugares em volta, também em diagonal. */
	static void emVolta(BlockPos p, java.util.function.Consumer<BlockPos> cada) {
		for (int x = -1; x <= 1; x++)
			for (int y = -1; y <= 1; y++)
				for (int z = -1; z <= 1; z++)
					if (x != 0 || y != 0 || z != 0)
						cada.accept(p.offset(x, y, z));
	}
}
