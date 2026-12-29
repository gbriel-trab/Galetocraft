package br.galetocraft.trabalho.companheiro;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.PostoMemoria;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Faz uma fornalha ou um posto da base andar duas vezes mais depressa por um tempo. */
final class Energia implements Ordem {
	@Override
	public Talento talento() {
		return Talento.ENERGIA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		final BlockEntity b = quem.level().getBlockEntity(alvo);
		return b instanceof AbstractFurnaceBlockEntity || b instanceof PostoMemoria;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		quem.level().playSound(null, alvo, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.5f, 1.6f);
		return new Apressar(alvo);
	}

	/** Pressa para todo mundo que está perto dele, enquanto está. */
	static void perto(ServerPlayer quem, Vec3 onde, int nivel) {
		final double raio = Medidas.um("alcance.energia");
		for (Player p : quem.level().getEntitiesOfClass(Player.class, AABB.ofSize(onde, 2 * raio, 2 * raio, 2 * raio), q -> !q.isSpectator() && q.isAlive() && q.distanceToSqr(onde) <= raio * raio))
			p.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, nivel > 2 ? 1 : 0, true, false, true), quem);
	}

	private static final class Apressar implements Tarefa {
		/** De quantos em quantos ticks conta um serviço e solta faísca. */
		private static final int BATE = 60;
		private final BlockPos onde;
		private final int dura = Medidas.um("energia_dura");
		private int tick;

		Apressar(BlockPos onde) {
			this.onde = onde;
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			final ServerLevel mundo = quem.level();
			if (!mundo.isLoaded(onde) || !Maos.pode(mundo, quem, onde))
				return false;
			if (!chegou)
				return true;
			final BlockEntity b = mundo.getBlockEntity(onde);
			if (b instanceof AbstractFurnaceBlockEntity f)
				AbstractFurnaceBlockEntity.serverTick(mundo, onde, mundo.getBlockState(onde), f);
			else if (b instanceof PostoMemoria p)
				p.adiantar(1);
			else
				return false;
			if (tick % 6 == 0)
				mundo.sendParticles(ParticleTypes.ELECTRIC_SPARK, onde.getX() + 0.5, onde.getY() + 0.6, onde.getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0.1);
			return ++tick < dura;
		}

		@Override
		public Vec3 foco() {
			return Vec3.atCenterOf(onde);
		}

		@Override
		public double braco() {
			return 2.5;
		}

		@Override
		public int feitos() {
			return tick / BATE;
		}

		@Override
		public int total() {
			return dura / BATE;
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return alvo.equals(onde) ? DeNovo.MESMO : DeNovo.OUTRO;
		}
	}
}
