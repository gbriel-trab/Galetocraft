package br.galetocraft.trabalho.obra;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Arvore;
import br.galetocraft.trabalho.companheiro.Natureza;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A vistoria de um lugar: tudo o que impede uma casa de ficar ali. A conta é a mesma no jogo de quem escolhe o lugar, que pinta de
 * vermelho, e no servidor, que decide.
 *
 * @param problemas onde está cada um (nem todos, se são muitos)
 * @param pedras    quantos blocos de pedra o alicerce vai pedir
 */
public record Vistoria(Map<Nao, List<BlockPos>> problemas, int pedras) {
	/** Por que não dá, do que mais importa para o que menos importa. */
	public enum Nao {
		/** O meio da casa está longe demais da prancheta. */
		LONGE,
		/** Alto, baixo ou longe demais no mundo. */
		FORA,
		/** É a base de outra pessoa (só o servidor sabe). */
		BASE_DE_OUTRO,
		/** O dono não pode mexer ali (só o servidor sabe). */
		PROIBIDO,
		OUTRA_OBRA,
		/** Um bloco que alguém pôs. */
		OCUPADO,
		AGUA,
		/** O chão está fundo demais para um alicerce. */
		FUNDO;

		public Component frase() {
			return Textos.t("obra.nao." + name().toLowerCase(Locale.ROOT));
		}
	}

	private static final int MOSTRA = 200;

	public boolean serve() {
		return problemas.isEmpty();
	}

	/** O problema que se conta primeiro, ou null se não há nenhum. */
	public @Nullable Nao primeiro() {
		for (Nao n : Nao.values())
			if (problemas.containsKey(n))
				return n;
		return null;
	}

	void mais(Nao n, BlockPos onde) {
		final List<BlockPos> l = problemas.computeIfAbsent(n, i -> new ArrayList<>());
		if (l.size() < MOSTRA)
			l.add(onde);
	}

	/** Vistoria este lugar com o que os dois lados sabem. */
	public static Vistoria de(LevelReader mundo, BlockPos prancheta, Encaixe casa) {
		final Vistoria v = new Vistoria(new EnumMap<>(Nao.class), 0);
		final Planta planta = casa.planta();
		final double x = casa.meio().x - prancheta.getX() - 0.5, z = casa.meio().z - prancheta.getZ() - 0.5;
		if (x * x + z * z > Custos.LONGE * Custos.LONGE || Math.abs(casa.canto().getY() - prancheta.getY()) > Custos.LONGE)
			v.mais(Nao.LONGE, casa.canto());
		final Set<BlockPos> toras = new HashSet<>();
		final int area = planta.largura() * planta.fundo();
		for (int i = 0; i < planta.lugares(); i++) {
			final BlockState pede = casa.estado(i);
			if (pede == null)
				continue;
			final BlockPos p = casa.onde(i);
			if (mundo.isOutsideBuildHeight(p) || !mundo.getWorldBorder().isWithinBounds(p))
				v.mais(Nao.FORA, p);
			else if (!mundo.hasChunkAt(p))
				v.mais(Nao.LONGE, p);
			else if (i < area && planta.chao(i) != Planta.Chao.BLOCO && Canteiro.firme(mundo, p) && !mundo.getBlockState(p).hasBlockEntity())
				continue; // chão é chão, seja de quem for
			else {
				final Nao n = atrapalha(mundo, p, pede, i < area, toras);
				if (n != null)
					v.mais(n, p);
			}
		}
		int pedras = 0;
		for (int c = 0; c < area; c++)
			if (planta.chao(c) != Planta.Chao.NADA)
				pedras += alicerce(mundo, casa, c, v, toras);
		return new Vistoria(v.problemas, pedras);
	}

	private static @Nullable Nao atrapalha(LevelReader mundo, BlockPos p, BlockState pede, boolean noChao, Set<BlockPos> toras) {
		final BlockState ali = mundo.getBlockState(p);
		if (ali.isAir() || Planta.igual(ali, pede))
			return null;
		if (ali.getBlock() instanceof LiquidBlock || ali.getFluidState().is(FluidTags.LAVA))
			return noChao && ali.getFluidState().is(FluidTags.WATER) ? null : Nao.AGUA;
		if (ali.hasBlockEntity() || !Natureza.natural(ali))
			return Nao.OCUPADO;
		if (Natureza.tora(ali) && !toras.contains(p)) {
			final Arvore a = Arvore.achar(mundo, p);
			if (a == null)
				return Nao.OCUPADO; // uma parede de toras é de alguém
			toras.addAll(a.toras());
		}
		return null;
	}

	/** Desce por esta coluna até achar chão, e diz quantas pedras vão ali. */
	private static int alicerce(LevelReader mundo, Encaixe casa, int coluna, Vistoria v, Set<BlockPos> toras) {
		final Planta.Chao chao = casa.planta().chao(coluna);
		final BlockPos topo = casa.onde(coluna);
		int d = chao == Planta.Chao.BLOCO ? 1 : 0;
		final int comeco = d;
		for (; d <= Custos.FUNDO; d++) {
			final BlockPos p = topo.below(d);
			if (mundo.isOutsideBuildHeight(p) || !mundo.hasChunkAt(p))
				return 0;
			if (Canteiro.firme(mundo, p))
				return Canteiro.ehTerra(casa, coluna) ? 0 : d - comeco;
			final Nao n = d == 0 ? null : atrapalha(mundo, p, casa.estado(coluna), true, toras);
			if (n != null) {
				v.mais(n, p);
				return 0;
			}
		}
		v.mais(Nao.FUNDO, topo);
		return 0;
	}
}
