package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Mandar um galeto que cava desenterrar o X: a terra voa para trás, e na terceira ciscada aparece o baú. */
final class Desenterrar implements Ordem {
	private static final int CISCADAS = 3, CADA = 16;

	@Override
	public Talento talento() {
		return Talento.MINA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return alvo.equals(Rasgado.cova(quem));
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		return new Ciscar(alvo.immutable());
	}

	private static final class Ciscar implements Tarefa {
		private final BlockPos onde;
		private double fez;
		private int feitos;

		Ciscar(BlockPos onde) {
			this.onde = onde;
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			if (!onde.equals(Rasgado.cova(quem)))
				return false;
			if (!chegou)
				return true;
			fez += Math.min(ritmo, 1.3);
			if (fez < CADA * (feitos + 1))
				return true;
			feitos++;
			final ServerLevel mundo = quem.level();
			final BlockState chao = mundo.getBlockState(onde);
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chao), onde.getX() + 0.5, onde.getY() + 1.05, onde.getZ() + 0.5, 14, 0.25, 0.1, 0.25, 0.12);
			mundo.playSound(null, onde, chao.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.9f, 0.8f);
			if (feitos < CISCADAS)
				return true;
			final List<ItemStack> terra = Maos.quebrar(mundo, quem, onde, Maos.picareta(1), Companheiro.corpo(quem));
			if (terra != null) {
				Companheiro.cair(quem, Vec3.atCenterOf(onde), terra);
				Rasgado.desenterrar(quem, onde);
			}
			return false;
		}

		@Override
		public Vec3 foco() {
			return Vec3.atBottomCenterOf(onde.above());
		}

		@Override
		public BlockPos onde() {
			return onde;
		}

		@Override
		public int feitos() {
			return feitos;
		}

		@Override
		public int total() {
			return CISCADAS;
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return alvo.equals(onde) ? DeNovo.MESMO : DeNovo.OUTRO;
		}
	}
}
