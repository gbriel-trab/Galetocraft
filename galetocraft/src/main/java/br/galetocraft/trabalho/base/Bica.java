package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A bica de bambu: com água encostada, molha a terra arada em volta, apressa as plantas e enche os caldeirões. */
public final class Bica extends PostoDaBase {
	/** De quanto em quanto tempo olha mais um pedaço do que há em volta, em ticks. */
	private static final int OLHA = 10;
	/** Quantas vezes, em média, uma planta tem a vez de crescer em cada serviço de 5 segundos, sem ajuda (três sorteios por 4096 blocos). */
	private static final double VEZES = 3.0 / 4096;

	private final Arredores volta = new Arredores(BaseRegras.N.alcanceDaRoca(), p -> interessa(level.getBlockState(p)));
	private List<BlockPos> visto = List.of();
	/** As plantas que ganham uma vez a mais: o pedaço que sobrou da conta fica para o serviço seguinte. */
	private double devo;
	private @Nullable BlockPos ultimo;

	public Bica(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("bica"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.REGA;
	}

	private static boolean interessa(BlockState s) {
		return s.getBlock() instanceof FarmBlock || s.is(Blocks.CAULDRON) || s.is(Blocks.WATER_CAULDRON) || Roca.planta(s);
	}

	@Override
	public void tick(ServerLevel mundo) {
		if (ligado() && dono() != null && (mundo.getGameTime() + worldPosition.hashCode()) % OLHA == 0) {
			volta.olhar(worldPosition);
			if (volta.achados() != visto) {
				visto = volta.achados();
				contar(mundo);
			}
		}
		super.tick(mundo);
	}

	private void contar(ServerLevel mundo) {
		servidos(visto.stream().map(mundo::getBlockState).collect(Collectors.toMap(
				s -> s.getBlock() instanceof FarmBlock ? Items.FARMLAND : Roca.planta(s) ? Items.WHEAT : Items.CAULDRON, s -> 1, Integer::sum)));
	}

	@Override
	protected @Nullable Parado impede(ServerLevel mundo) {
		return !temAgua(mundo) ? Parado.SEM_AGUA : visto.isEmpty() ? Parado.ESPERANDO : null;
	}

	/** A água vem de um lado, de baixo, de cima, do próprio lugar da bica ou da poça ao lado, que fica um degrau abaixo dela. */
	private boolean temAgua(ServerLevel mundo) {
		if (getBlockState().getValue(PostoBlock.WATERLOGGED))
			return true;
		for (Direction d : Direction.values())
			if (mundo.getFluidState(worldPosition.relative(d)).is(FluidTags.WATER) || d.getAxis().isHorizontal() && mundo.getFluidState(worldPosition.relative(d).below()).is(FluidTags.WATER))
				return true;
		return false;
	}

	/** Quem rega anda pela roça: olha para o último pé que molhou. */
	@Override
	public Vec3 foco() {
		return ultimo == null ? super.foco() : ultimo.getCenter();
	}

	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		final List<BlockPos> plantas = new ArrayList<>();
		int caldeirao = quantos;
		for (BlockPos p : visto) {
			final BlockState s = mundo.getBlockState(p);
			if (Roca.regar(mundo, p) || !Roca.cresce(s) && !(s.getBlock() instanceof LayeredCauldronBlock) && !s.is(Blocks.CAULDRON))
				continue;
			if (Roca.cresce(s))
				plantas.add(p);
			else
				for (; caldeirao > 0 && encher(mundo, p); caldeirao--)
					ultimo = p;
		}
		if (plantas.isEmpty())
			return quantos;
		// o que passou longe daqui já passou: as plantas não crescem tudo de uma vez
		devo += plantas.size() * VEZES * ticksPorServico() * BaseRegras.N.crescer() / 100.0 * (devendo() ? 1 : quantos);
		for (; devo >= 1; devo--) {
			ultimo = plantas.get(mundo.getRandom().nextInt(plantas.size()));
			Roca.ajudarACrescer(mundo, ultimo);
			mostrar(mundo, ParticleTypes.SPLASH, 6, ultimo.getCenter(), SoundEvents.WATER_AMBIENT, 0.1f);
		}
		return quantos;
	}

	/** Um dedo de água a mais neste caldeirão. */
	private static boolean encher(ServerLevel mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p), cheio = s.is(Blocks.CAULDRON) ? Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1)
				: s.is(Blocks.WATER_CAULDRON) && s.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL ? s.cycle(LayeredCauldronBlock.LEVEL) : null;
		if (cheio == null)
			return false;
		mundo.setBlock(p, cheio, Block.UPDATE_ALL);
		mundo.playSound(null, p, SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 0.3f, 1.2f);
		return true;
	}
}
