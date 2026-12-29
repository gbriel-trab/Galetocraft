package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.mixin.FornalhaAcesso;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Acende fogueira e vela; fornalha, ele acende e mantém acesa sem carvão enquanto fica por perto. */
final class Fogo implements Ordem {
	/** A fornalha já acesa só é serviço dele se não houver quem a apresse: por isso são duas ordens, uma antes e outra depois da de Energia. */
	private final boolean acesa;

	Fogo(boolean acesa) {
		this.acesa = acesa;
	}

	@Override
	public Talento talento() {
		return Talento.FOGO;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		final BlockState s = quem.level().getBlockState(alvo);
		return s.getBlock() instanceof AbstractFurnaceBlock ? s.getValue(AbstractFurnaceBlock.LIT) == acesa : !acesa && seAcende(s);
	}

	private static boolean seAcende(BlockState s) {
		return CampfireBlock.canLight(s) || CandleBlock.canLight(s) || CandleCakeBlock.canLight(s);
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		if (quem.level().getBlockState(alvo).getBlock() instanceof AbstractFurnaceBlock)
			return new Manter(quem.level(), alvo, Talentos.nivel(galeto, Talento.FOGO));
		return new Fila(List.of(alvo), Talento.FOGO) {
			@Override
			boolean serve(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
				return seAcende(mundo.getBlockState(onde)) && Maos.pode(mundo, p, onde);
			}

			@Override
			boolean fazer(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
				mundo.setBlock(onde, mundo.getBlockState(onde).setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL_IMMEDIATE);
				faisca(mundo, onde);
				return true;
			}
		};
	}

	private static void faisca(ServerLevel mundo, BlockPos p) {
		mundo.playSound(null, p, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, mundo.getRandom().nextFloat() * 0.4f + 1.1f);
		mundo.sendParticles(ParticleTypes.FLAME, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.02);
	}

	/** A fornalha pedida e, conforme o nível, outras encostadas ou quase. */
	private static final class Manter implements Tarefa {
		private static final int PERTO = 2, SOBRA = 40, INTEIRO = 200;
		private final List<BlockPos> fornalhas;
		private final Vec3 foco;
		private int tick, feitos;

		Manter(ServerLevel mundo, BlockPos alvo, int nivel) {
			this.fornalhas = Plantio.emVolta(alvo, PERTO, p -> mundo.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity).stream().limit(nivel).toList();
			this.foco = Vec3.atCenterOf(alvo);
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			final ServerLevel mundo = quem.level();
			if (!chegou && tick == 0) // depois de acesa, ele pode dar um passo para o lado sem ela se apagar
				return mundo.getBlockEntity(BlockPos.containing(foco)) instanceof AbstractFurnaceBlockEntity;
			tick++;
			boolean alguma = false;
			for (BlockPos p : fornalhas) {
				if (!mundo.isLoaded(p) || !(mundo.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity f) || !Maos.pode(mundo, quem, p))
					continue;
				alguma = true;
				final FornalhaAcesso fogo = (FornalhaAcesso) f;
				if (fogo.galetocraft$fogo() < SOBRA) {
					fogo.galetocraft$fogo(SOBRA);
					fogo.galetocraft$fogoInteiro(SOBRA);
				} else
					fogo.galetocraft$fogo(fogo.galetocraft$fogo() + 1); // o carvão que já ardia fica para depois
				final BlockState s = mundo.getBlockState(p);
				if (!s.getValue(AbstractFurnaceBlock.LIT)) {
					mundo.setBlock(p, s.setValue(AbstractFurnaceBlock.LIT, true), Block.UPDATE_ALL);
					faisca(mundo, p);
				}
				f.setChanged();
				if (tick % INTEIRO == 0 && fogo.galetocraft$assando() > 0)
					feitos++;
			}
			return alguma;
		}

		@Override
		public Vec3 foco() {
			return foco;
		}

		@Override
		public int feitos() {
			return feitos;
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return fornalhas.contains(alvo) ? DeNovo.PARA : DeNovo.OUTRO;
		}
	}
}
