package br.galetocraft.trabalho.obra;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.companheiro.Ordem;
import br.galetocraft.trabalho.companheiro.Tarefa;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Uma casa de vila que a pessoa ainda não tem no livro: o companheiro a mede, com risquinhos de giz, e a planta é dela. */
final class MedirCasa implements Ordem {
	/** Quanto leva, em ticks, saiba ele muito ou pouco. */
	private static final int MEDE = 60;

	@Override
	public Talento talento() {
		return Talento.OBRA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return Medicao.mira(quem).nova(alvo);
	}

	@Override
	public Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		final Medicao.Mira casa = Medicao.mira(quem);
		return new Medir(casa, casa.caixa().orElseThrow(), alvo, quem.getDirection());
	}

	private static final class Medir implements Tarefa {
		private final Medicao.Mira casa;
		private final BoundingBox caixa;
		private final Vec3 de, ate;
		private int t;

		/** Ele vai de uma ponta à outra da parede para onde a pessoa olha. */
		Medir(Medicao.Mira casa, BoundingBox caixa, BlockPos alvo, Direction olha) {
			this.casa = casa;
			this.caixa = caixa;
			final double y = alvo.getY() + 0.5;
			if (olha.getAxis() == Direction.Axis.X) {
				final double x = olha.getStepX() > 0 ? caixa.minX() - 0.5 : caixa.maxX() + 1.5;
				de = new Vec3(x, y, Math.max(caixa.minZ(), alvo.getZ() - 5));
				ate = new Vec3(x, y, Math.min(caixa.maxZ() + 1, alvo.getZ() + 6));
			} else {
				final double z = olha.getStepZ() > 0 ? caixa.minZ() - 0.5 : caixa.maxZ() + 1.5;
				de = new Vec3(Math.max(caixa.minX(), alvo.getX() - 5), y, z);
				ate = new Vec3(Math.min(caixa.maxX() + 1, alvo.getX() + 6), y, z);
			}
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo) {
			Medicao.riscar(quem.level(), caixa, t / (double) MEDE, (t + 1) / (double) MEDE);
			if (t % 8 == 0)
				quem.level().playSound(null, foco().x, foco().y, foco().z, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.NEUTRAL, 0.5f, 1.2f);
			if (++t < MEDE)
				return true;
			Medicao.copiar(quem, casa);
			return false;
		}

		@Override
		public Vec3 foco() {
			return de.lerp(ate, t / (double) MEDE);
		}

		@Override
		public int feitos() {
			return t < MEDE ? 0 : 1;
		}

		@Override
		public int total() {
			return 1;
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return caixa.isInside(alvo) ? DeNovo.MESMO : DeNovo.OUTRO;
		}
	}
}
