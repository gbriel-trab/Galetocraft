package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Molha a roça: a terra fica úmida e cada planta dá um pulo, uma vez a cada tanto. */
final class Rega implements Ordem {
	/** Uma planta ganha, em média, uma chance de crescer a cada tantos segundos, pelo jogo. */
	private static final double CHANCE_DO_JOGO = 4096 / 3.0 / 20;
	/** A planta mais lenta cresce uma vez em cada dez: com tantas tentativas, nenhuma fica para trás. */
	private static final int TENTA = 200;
	/** Até onde vai o jato, além da metade do corpo dele. */
	private static final double JATO = 2.6;

	@Override
	public Talento talento() {
		return Talento.REGA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return Plantio.naRoca(quem.level(), alvo) != null || quem.level().getBlockState(alvo).getBlock() instanceof FarmBlock;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		final BlockPos meio = quem.level().getBlockState(alvo).getBlock() instanceof FarmBlock ? alvo.above() : alvo;
		final boolean pula = Companheiro.podeRegar(quem);
		return new Fila(Plantio.emVolta(meio, Medidas.de("colheita", Talentos.nivel(galeto, Talento.REGA)), p -> Roca.planta(quem.level().getBlockState(p)) || seca(quem.level(), p.below())),
				Talento.REGA) {
			@Override
			boolean serve(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
				return Maos.pode(mundo, p, onde) && (Roca.planta(mundo.getBlockState(onde)) || seca(mundo, onde.below()));
			}

			/** O jato vai mais longe que o bico. */
			@Override
			public double braco() {
				return JATO;
			}

			@Override
			boolean fazer(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
				esguichar(mundo, Companheiro.corpo(p), Vec3.atCenterOf(onde));
				final boolean molhou = Roca.regar(mundo, onde.below()), cresceu = pula && pular(mundo, onde);
				if (!molhou && !cresceu && !Roca.planta(mundo.getBlockState(onde)))
					return false;
				mundo.sendParticles(ParticleTypes.SPLASH, onde.getX() + 0.5, onde.getY() + 0.6, onde.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.1);
				mundo.playSound(null, onde, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.12f, 1.4f + mundo.getRandom().nextFloat() * 0.4f);
				return true;
			}
		};
	}

	/** Do bico até ali, um fio de água. */
	private static void esguichar(ServerLevel mundo, @Nullable GaloEntity c, Vec3 ate) {
		if (c == null)
			return;
		final Vec3 bico = c.position().add(Vec3.directionFromRotation(0, c.yBodyRot).scale(c.getBbWidth() / 2)).add(0, c.getBbHeight() * 0.75, 0);
		for (int i = 0; i < 8; i++) {
			final double t = i / 8.0;
			final Vec3 p = bico.lerp(ate, t);
			mundo.sendParticles(ParticleTypes.FALLING_WATER, p.x, p.y + 0.7 * Math.sin(Math.PI * t), p.z, 2, 0.04, 0.04, 0.04, 0);
		}
	}

	private static boolean seca(Level mundo, BlockPos terra) {
		final BlockState s = mundo.getBlockState(terra);
		return s.getBlock() instanceof FarmBlock && s.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE;
	}

	/** Cresce um pouco agora mesmo: insiste até a planta mudar, porque cada vez é só uma chance. */
	private static boolean pular(ServerLevel mundo, BlockPos p) {
		final BlockState antes = mundo.getBlockState(p);
		if (!Roca.cresce(antes))
			return false;
		for (int i = 0; i < TENTA && mundo.getBlockState(p) == antes; i++)
			Roca.ajudarACrescer(mundo, p);
		mundo.levelEvent(null, LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, p, 5);
		return mundo.getBlockState(p) != antes;
	}

	/** Uma vez por segundo, com ele por perto: a terra fica úmida, as plantas crescem mais depressa e o fogo solto se apaga. */
	static void perto(ServerPlayer quem, Vec3 onde, int nivel, double ritmo) {
		final ServerLevel mundo = quem.level();
		final int raio = Medidas.de("rega", nivel), andares = 3;
		final BlockPos meio = BlockPos.containing(onde);
		final RandomSource sorte = mundo.getRandom();
		final int lugares = (2 * raio + 1) * (2 * raio + 1) * (2 * andares + 1);
		for (double n = lugares * ritmo / CHANCE_DO_JOGO; n > 0; n--) {
			if (n < 1 && sorte.nextDouble() > n)
				break;
			final BlockPos p = meio.offset(sorte.nextInt(2 * raio + 1) - raio, sorte.nextInt(2 * andares + 1) - andares, sorte.nextInt(2 * raio + 1) - raio);
			if (!mundo.isLoaded(p) || !Roca.cresce(mundo.getBlockState(p)) || !Maos.pode(mundo, quem, p))
				continue;
			Roca.regar(mundo, p.below());
			Roca.ajudarACrescer(mundo, p);
			mundo.sendParticles(ParticleTypes.SPLASH, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0);
		}
		for (BlockPos p : BlockPos.betweenClosed(meio.offset(-raio, -andares, -raio), meio.offset(raio, andares, raio)))
			if (mundo.isLoaded(p) && fogoSolto(mundo, p) && Maos.pode(mundo, quem, p))
				apagar(mundo, p.immutable());
	}

	/** Fogo que se espalha; o que alguém acendeu em cima de rocha do Nether, para ficar, continua. */
	private static boolean fogoSolto(ServerLevel mundo, BlockPos p) {
		return mundo.getBlockState(p).is(Blocks.FIRE) && !mundo.getBlockState(p.below()).is(mundo.dimensionType().infiniburn());
	}

	private static void apagar(ServerLevel mundo, BlockPos p) {
		mundo.levelEvent(null, LevelEvent.SOUND_EXTINGUISH_FIRE, p, 0);
		mundo.sendParticles(ParticleTypes.SPLASH, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0);
		mundo.removeBlock(p, false);
	}

	/** Lava parada vira obsidiana, e a que escorre, pedregulho; no Nether a água some antes. */
	static final class Lava implements Ordem {
		@Override
		public Talento talento() {
			return Talento.REGA;
		}

		private static boolean lava(Level mundo, BlockPos p) {
			return mundo.getFluidState(p).is(FluidTags.LAVA) && mundo.getBlockState(p).is(Blocks.LAVA);
		}

		@Override
		public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
			return lava(quem.level(), alvo) && !quem.level().environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, alvo);
		}

		@Override
		public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
			return new Fila(poca(quem.level(), alvo, Medidas.de("veio", Talentos.nivel(galeto, Talento.REGA))), Talento.REGA) {
				@Override
				boolean serve(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
					return lava(mundo, onde) && Maos.pode(mundo, p, onde);
				}

				@Override
				int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
					return ritmo < 2 ? 2 : 1;
				}

				@Override
				public double braco() {
					return JATO;
				}

				@Override
				boolean fazer(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
					esguichar(mundo, Companheiro.corpo(p), Vec3.atCenterOf(onde));
					if (!Maos.por(mundo, p, onde, (mundo.getFluidState(onde).isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState()))
						return false;
					mundo.levelEvent(null, LevelEvent.LAVA_FIZZ, onde, 0);
					return true;
				}
			};
		}

		/** A lava que se encosta nesta, da mais perto para a mais longe. */
		private static List<BlockPos> poca(Level mundo, BlockPos alvo, int limite) {
			final List<BlockPos> l = new ArrayList<>(List.of(alvo));
			for (int i = 0; i < l.size() && l.size() < limite; i++)
				for (Direction d : Direction.values()) {
					final BlockPos p = l.get(i).relative(d);
					if (l.size() < limite && lava(mundo, p) && !l.contains(p))
						l.add(p);
				}
			l.sort(Comparator.comparingDouble(p -> p.distSqr(alvo)));
			return l;
		}
	}
}
