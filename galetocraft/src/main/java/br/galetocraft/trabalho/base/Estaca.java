package br.galetocraft.trabalho.base;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A estaca da roça: cuida do campo de verdade em volta. Colhe o que está maduro e deixa replantado, semeia a terra arada que está vazia
 * e abre a roça aos poucos no capim encostado, enquanto houver semente. Cerca, caminho e tábua param a roça.
 */
public final class Estaca extends PostoComCaixa {
	/** De quanto em quanto tempo olha mais um pedaço do campo, em ticks. */
	private static final int OLHA = 10;
	/** Quantas vezes uma planta tem de crescer por tick, em média (três sorteios por pedaço de 16 x 16 x 16). */
	private static final double SORTEIOS = 3.0 / 4096;
	/** Quantas vezes, no máximo, uma planta cresce de uma vez quando alguém volta de longe. */
	private static final int CRESCE_NO_MAXIMO = 40;

	private final Arredores campo = new Arredores(BaseRegras.N.alcanceDaRoca(), p -> haOQueFazer((ServerLevel) level, p));
	/** O que ainda falta fazer desta volta, e as safras que o campo deu enquanto não havia ninguém. */
	private final Deque<BlockPos> afazer = new ArrayDeque<>();
	private final Deque<BlockPos> atrasadas = new ArrayDeque<>();
	private List<BlockPos> visto = List.of();
	private @Nullable BlockPos ultimo;

	public Estaca(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("estaca"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.PLANTIO;
	}

	@Override
	public void tick(ServerLevel mundo) {
		if (ligado() && dono() != null && (mundo.getGameTime() + worldPosition.hashCode()) % OLHA == 0) {
			campo.olhar(worldPosition);
			olhei();
		}
		super.tick(mundo);
	}

	private void olhei() {
		if (campo.achados() == visto)
			return;
		visto = campo.achados();
		afazer.clear();
		afazer.addAll(visto);
	}

	@Override
	protected @Nullable Parado falta(ServerLevel mundo) {
		return afazer.isEmpty() && atrasadas.isEmpty() ? Parado.ESPERANDO : null;
	}

	/** Quem cuida da roça anda por ela: fica perto do último pé em que mexeu. */
	@Override
	public Vec3 foco() {
		return ultimo == null ? super.foco() : ultimo.getCenter();
	}

	// ---------------------------------------------------------------- o que há para fazer

	private boolean haOQueFazer(ServerLevel mundo, BlockPos p) {
		return Roca.madura(mundo, p) || mundo.getBlockState(p).isAir() && (semente(mundo, p) >= 0 || daParaArar(mundo, p));
	}

	/**
	 * Que semente da caixa vai aqui (−1 = nenhuma serve): a mesma dos vizinhos, senão a que há mais. Ao lado de um pé de abóbora ou de
	 * melancia fica vazio, que é onde a fruta nasce.
	 */
	private int semente(ServerLevel mundo, BlockPos p) {
		int qual = -1, nota = 0;
		for (int i = 0; i < caixa().getContainerSize(); i++) {
			final ItemStack s = caixa().getItem(i);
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

	/** Terra ou capim encostado na estaca ou no que já é roça, com o céu livre em cima e semente para pôr nela. */
	private boolean daParaArar(ServerLevel mundo, BlockPos p) {
		final BlockState chao = mundo.getBlockState(p.below());
		if (!chao.is(Blocks.GRASS_BLOCK) && !chao.is(Blocks.DIRT)
				|| caixa().items.stream().noneMatch(s -> Roca.ehSemente(s) && !(((BlockItem) s.getItem()).getBlock() instanceof NetherWartBlock)))
			return false;
		boolean encosta = false;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			final BlockPos lado = p.relative(d);
			if (daFruta(mundo.getBlockState(lado)))
				return false;
			encosta |= lado.equals(worldPosition) || mundo.getBlockState(lado.below()).getBlock() instanceof FarmBlock;
		}
		return encosta;
	}

	/** Pé de abóbora ou de melancia: o lugar ao lado dele é da fruta. */
	private static boolean daFruta(BlockState s) {
		return s.getBlock() instanceof StemBlock || s.getBlock() instanceof AttachedStemBlock;
	}

	// ---------------------------------------------------------------- fazer

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		int fez = 0;
		while (fez < quantos && impede(mundo) == null)
			if (!atrasadas.isEmpty()) {
				safra(mundo, atrasadas.removeFirst());
				fez++;
			} else if (mexer(mundo, afazer.removeFirst())) {
				fez++;
			}
		return fez;
	}

	private boolean mexer(ServerLevel mundo, BlockPos p) {
		final var quem = porQuem(mundo);
		if (Roca.madura(mundo, p)) {
			final List<ItemStack> deu = Roca.colher(mundo, quem, p, ItemStack.EMPTY, null);
			if (deu == null)
				return false;
			guardar(mundo, deu);
			mostrar(mundo, ParticleTypes.HAPPY_VILLAGER, 3, p.getCenter(), SoundEvents.CROP_BREAK, 0.4f);
		} else {
			final int s = semente(mundo, p);
			if (s >= 0) {
				if (!Roca.plantar(mundo, quem, p, caixa().getItem(s)))
					return false;
				caixa().removeItem(s, 1);
				setChanged();
			} else {
				if (!mundo.getBlockState(p).isAir() || !daParaArar(mundo, p) || !Maos.pode(mundo, quem, p.below()))
					return false;
				mundo.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
				mostrar(mundo, ParticleTypes.COMPOSTER, 3, p.getBottomCenter(), SoundEvents.HOE_TILL, 0.4f);
				afazer.addFirst(p); // a semente já vai atrás
			}
		}
		ultimo = p;
		return true;
	}

	// ---------------------------------------------------------------- quando alguém volta de longe

	/** O pedaço de mundo fechado não cresce sozinho: a roça dá as safras que daria, e as plantas acordam crescidas. */
	@Override
	protected void voltou(ServerLevel mundo, long ticks) {
		super.voltou(mundo, ticks);
		final int safras = (int) Math.min(1000, ticks / (1200L * BaseRegras.N.safra())), cresce = (int) Math.min(CRESCE_NO_MAXIMO, ticks * SORTEIOS);
		final List<BlockPos> plantas = new ArrayList<>();
		final Arredores tudo = new Arredores(BaseRegras.N.alcanceDaRoca(), 
				p -> Roca.planta(mundo.getBlockState(p)) && !(mundo.getBlockState(p).getBlock() instanceof SaplingBlock));
		tudo.olharTudo(worldPosition);
		for (BlockPos p : tudo.achados()) {
			for (int i = 0; i < cresce; i++)
				Roca.ajudarACrescer(mundo, p);
			if (madurinha(mundo.getBlockState(p)) != null)
				plantas.add(p);
		}
		atrasadas.clear();
		for (int i = 0; i < safras; i++)
			atrasadas.addAll(plantas);
		campo.olharTudo(worldPosition);
		olhei();
	}

	/** O que um pé destes dá de colheita, já descontada a semente que volta para a terra. */
	private void safra(ServerLevel mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p), madura = madurinha(s);
		if (madura == null)
			return;
		final List<ItemStack> deu = new ArrayList<>(Block.getDrops(madura, mundo, p, null));
		final ItemStack semente = s.getCloneItemStack(mundo, p, false);
		deu.stream().filter(i -> i.is(semente.getItem())).findFirst().ifPresent(i -> i.shrink(1));
		guardar(mundo, deu);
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

	/** Só semente: é com ela que a estaca abre e enche a roça. */
	@Override
	public boolean entra(ItemStack oque) {
		return Roca.ehSemente(oque);
	}

	/** Um punhado de cada semente fica para plantar. */
	@Override
	public int sobram(ItemStack oque) {
		return super.sobram(oque) - (Roca.ehSemente(oque) ? BaseRegras.N.sementes() : 0);
	}
}
