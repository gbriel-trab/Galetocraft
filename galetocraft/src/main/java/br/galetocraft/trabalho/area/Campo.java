package br.galetocraft.trabalho.area;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.base.BaseRegras;
import br.galetocraft.trabalho.base.Estaca;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A roça: colhe o que está maduro e deixa replantado, semeia a terra arada que está vazia e ara o que falta da área, enquanto houver semente. */
final class Campo extends Roteiro {
	/** Quantas vezes uma planta tem de crescer por tick, em média (três sorteios por pedaço de 16 x 16 x 16). */
	private static final double SORTEIOS = 3.0 / 4096;
	/** Quantas vezes, no máximo, uma planta cresce de uma vez quando alguém volta de longe. */
	private static final int CRESCE_NO_MAXIMO = 40;
	/** Em quantas olhadas a área inteira é vista. */
	private static final int VOLTA = 16;

	/** As safras que o campo deu enquanto não havia ninguém. */
	private final Deque<BlockPos> atrasadas = new ArrayDeque<>();
	private int coluna;

	Campo(Estaca estaca, Area area) {
		super(estaca, area);
	}

	@Override
	public void olhar(ServerLevel mundo) {
		olhar(mundo, Math.max(48, area.chao() / VOLTA));
	}

	@Override
	public void olharTudo(ServerLevel mundo) {
		olhar(mundo, area.chao());
	}

	private void olhar(ServerLevel mundo, int quantas) {
		final var caixa = area.caixa();
		for (int n = 0; n < Math.min(quantas, area.chao()); n++, coluna = (coluna + 1) % area.chao())
			for (int y = caixa.minY(); y <= caixa.maxY(); y++) {
				final BlockPos p = new BlockPos(area.x0() + coluna % area.largura(), y, area.z0() + coluna / area.largura());
				if (!afazer.contains(p) && serve(mundo, p, 1) && estaca.tentar(p))
					afazer.add(p);
			}
	}

	@Override
	public boolean serve(ServerLevel mundo, BlockPos p, int nivel) {
		return Roca.madura(mundo, p) || mundo.getBlockState(p).isAir() && !p.equals(estaca.getBlockPos()) && (semente(mundo, p) >= 0 || daParaArar(mundo, p));
	}

	@Override
	public boolean tem() {
		return super.tem() || !atrasadas.isEmpty();
	}

	/**
	 * Que semente da caixa vai aqui (−1 = nenhuma serve): a mesma dos vizinhos, senão a que há mais. Ao lado de um pé de abóbora ou de
	 * melancia fica vazio, que é onde a fruta nasce.
	 */
	private int semente(ServerLevel mundo, BlockPos p) {
		int qual = -1, nota = 0;
		for (int i = 0; i < estaca.caixa().getContainerSize(); i++) {
			final ItemStack s = estaca.caixa().getItem(i);
			if (!Roca.ehSemente(s))
				continue;
			final Block planta = ((BlockItem) s.getItem()).getBlock();
			if (!planta.defaultBlockState().canSurvive(mundo, p))
				continue;
			int iguais = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				final BlockState v = mundo.getBlockState(p.relative(d));
				if (daFruta(v))
					return -1;
				if (v.is(planta))
					iguais++;
			}
			if (qual < 0 || iguais * 100 + s.getCount() > nota) {
				qual = i;
				nota = iguais * 100 + s.getCount();
			}
		}
		return qual;
	}

	/** Terra ou capim de dentro da área, com o céu livre em cima e semente para pôr nela. */
	private boolean daParaArar(ServerLevel mundo, BlockPos p) {
		final BlockState chao = mundo.getBlockState(p.below());
		if (!chao.is(Blocks.GRASS_BLOCK) && !chao.is(Blocks.DIRT)
				|| estaca.caixa().items.stream().noneMatch(s -> Roca.ehSemente(s) && !(((BlockItem) s.getItem()).getBlock() instanceof NetherWartBlock)))
			return false;
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (daFruta(mundo.getBlockState(p.relative(d))))
				return false;
		return true;
	}

	/** Pé de abóbora ou de melancia: o lugar ao lado dele é da fruta. */
	private static boolean daFruta(BlockState s) {
		return s.getBlock() instanceof StemBlock || s.getBlock() instanceof AttachedStemBlock;
	}

	/** Colher vem antes de semear, e semear antes de arar mais; a terra nova é a mais perto da estaca. */
	@Override
	double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
		final double perto = Vec3.atBottomCenterOf(p).distanceToSqr(daqui);
		return !mundo.getBlockState(p).isAir() ? perto : mundo.getBlockState(p.below()).is(Blocks.FARMLAND) ? 2000 + perto : 1e5 + p.distSqr(estaca.getBlockPos()) * 4 + perto;
	}

	@Override
	public @Nullable List<ItemStack> fazer(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c, BlockPos p, int nivel) {
		if (Roca.madura(mundo, p))
			return Roca.colher(mundo, quem, p, ItemStack.EMPTY, c);
		if (!mundo.getBlockState(p).isAir())
			return null;
		final int s = semente(mundo, p);
		if (s >= 0) {
			if (!Roca.plantar(mundo, quem, p, estaca.caixa().getItem(s)))
				return null;
			estaca.caixa().removeItem(s, 1);
			return List.of();
		}
		if (!daParaArar(mundo, p) || !Maos.pode(mundo, quem, p.below()))
			return null;
		mundo.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
		if (c != null) {
			mundo.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, 5, 0.25, 0.05, 0.25, 0.04);
			mundo.playSound(null, p, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 0.6f, 1);
		}
		return List.of();
	}

	// ---------------------------------------------------------------- quando alguém volta de longe

	/** O pedaço de mundo fechado não cresce sozinho: a roça dá as safras que daria, e as plantas acordam crescidas. */
	@Override
	public void voltou(ServerLevel mundo, long ticks) {
		final int safras = (int) Math.min(1000, ticks / (1200L * BaseRegras.safra())), cresce = (int) Math.min(CRESCE_NO_MAXIMO, ticks * SORTEIOS);
		final List<BlockPos> plantas = new ArrayList<>();
		final var caixa = area.caixa();
		for (BlockPos q : BlockPos.betweenClosed(caixa.minX(), caixa.minY(), caixa.minZ(), caixa.maxX(), caixa.maxY(), caixa.maxZ())) {
			final BlockState s = mundo.getBlockState(q);
			if (!Roca.planta(s) || s.getBlock() instanceof SaplingBlock)
				continue;
			final BlockPos p = q.immutable();
			for (int i = 0; i < cresce; i++)
				Roca.ajudarACrescer(mundo, p);
			if (madurinha(mundo.getBlockState(p)) != null)
				plantas.add(p);
		}
		atrasadas.clear();
		for (int i = 0; i < safras; i++)
			atrasadas.addAll(plantas);
		olharTudo(mundo);
	}

	/** A próxima safra atrasada, já colhida (null = não há mais). */
	@Override
	public @Nullable List<ItemStack> atrasada(ServerLevel mundo) {
		if (atrasadas.isEmpty())
			return null;
		final BlockPos p = atrasadas.removeFirst();
		final BlockState s = mundo.getBlockState(p), madura = madurinha(s);
		if (madura == null)
			return List.of();
		final List<ItemStack> deu = new ArrayList<>(Block.getDrops(madura, mundo, p, null));
		// a semente volta para a terra
		final ItemStack semente = s.getCloneItemStack(mundo, p, false);
		deu.stream().filter(i -> i.is(semente.getItem())).findFirst().ifPresent(i -> i.shrink(1));
		return deu;
	}

	/** Esta planta no ponto de colher (null = não é das que dão safra no mesmo pé). */
	private static @Nullable BlockState madurinha(BlockState s) {
		return switch (s.getBlock()) {
			case CropBlock c -> c.getStateForAge(c.getMaxAge());
			case NetherWartBlock v -> s.setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE);
			case CocoaBlock c -> s.setValue(CocoaBlock.AGE, CocoaBlock.MAX_AGE);
			default -> null;
		};
	}

	// ---------------------------------------------------------------- as sementes

	/** Um punhado de cada semente fica para plantar. */
	@Override
	public int guarda(ItemStack oque) {
		return Roca.ehSemente(oque) ? BaseRegras.sementes() : 0;
	}
}
