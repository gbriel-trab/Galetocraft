package br.galetocraft.trabalho.companheiro;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Cura outra pessoa ferida que esteja por perto, meio coração de cada vez. O alvo é o lugar em que ela está. */
final class Cuidado implements Ordem {
	@Override
	public Talento talento() {
		return Talento.CUIDADO;
	}

	private static @Nullable Player ferido(Player quem, BlockPos onde) {
		return quem.level().getEntitiesOfClass(Player.class, new AABB(onde).inflate(0.4), q -> q != quem && q.isAlive() && !q.isSpectator() && q.getHealth() < q.getMaxHealth()).stream().findFirst()
				.orElse(null);
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return ferido(quem, alvo) != null;
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		return ferido(quem, alvo) instanceof ServerPlayer p ? new Curar(p, Medidas.um("ticks.coracao") / Talentos.nivel(galeto, Talento.CUIDADO)) : null;
	}

	/** Há quanto tempo esta pessoa não perde vida: só fora de perigo ela se recupera. */
	static final class Sossego {
		private float vida;
		private int perigo;

		/** Mais um tick; está fora de perigo? */
		boolean fora(ServerPlayer quem) {
			if (quem.getHealth() < vida || vida == 0 && quem.getLastDamageSource() != null) // chamado logo depois do golpe
				perigo = Medidas.um("sossego");
			vida = quem.getHealth();
			return perigo-- <= 0;
		}
	}

	/** Meio coração, à vista de todos. */
	static void curar(ServerPlayer quem) {
		quem.heal(1);
		quem.level().sendParticles(ParticleTypes.HEART, quem.getX(), quem.getY() + quem.getBbHeight() + 0.2, quem.getZ(), 1, 0.25, 0.1, 0.25, 0);
	}

	private static final class Curar implements Tarefa {
		private final ServerPlayer ferido;
		private final int leva, falta;
		private final Sossego sossego = new Sossego();
		private int tick, feitos;

		Curar(ServerPlayer ferido, int leva) {
			this.ferido = ferido;
			this.leva = leva;
			this.falta = (int) Math.ceil(ferido.getMaxHealth() - ferido.getHealth());
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			if (ferido.isRemoved() || !ferido.isAlive() || ferido.level() != quem.level() || ferido.getHealth() >= ferido.getMaxHealth())
				return false;
			if (sossego.fora(ferido) && chegou && ++tick % leva == 0) {
				curar(ferido);
				feitos++;
			}
			return true;
		}

		@Override
		public Vec3 foco() {
			return ferido.position().add(0, 1, 0);
		}

		@Override
		public double braco() {
			return 2.5;
		}

		@Override
		public int feitos() {
			return feitos;
		}

		@Override
		public int total() {
			return Math.max(falta, feitos);
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return ferido.blockPosition().closerThan(alvo, 2) ? DeNovo.PARA : DeNovo.OUTRO;
		}
	}
}
