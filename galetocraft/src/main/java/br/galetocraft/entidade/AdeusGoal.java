package br.galetocraft.entidade;

import br.galetocraft.efeito.Miudos;
import java.util.EnumSet;

import br.galetocraft.rinha.ParticulasRinha;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A despedida de quem volta para o mato ({@link GaloEntity#despedirDe}): olha para o dono e canta, anda uns passos, para,
 * olha para trás e segue até sumir, deixando umas penas no ar. Sem pressa e sem susto.
 */
final class AdeusGoal extends Goal {
	/** Nunca passa disto, mesmo sem caminho (ticks). */
	static final int LIMITE = 620;
	/** O computador do jogador precisa conhecer a criatura antes de o clipe tocar. */
	private static final int RESPIRO = 14;
	/** O canto mais comprido que se espera, quanto dura cada pedaço da caminhada e quanto ele fica olhando para trás. */
	private static final int CANTO_MAX = 90, ANDANDO_MAX = 170, OLHAR = 50;
	/** Quantos blocos ele anda antes de olhar para trás, e quantos depois. */
	private static final double ATE_PARAR = 5, ATE_SUMIR = 8;

	private enum Passo { CANTAR, ANDAR, OLHAR, SEGUIR }

	private final GaloEntity galo;
	private Passo passo;
	private int ticks, acaba;

	AdeusGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return this.galo.soltoPor != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.passo = Passo.CANTAR;
		this.ticks = 0;
		this.acaba = 0;
	}

	@Override
	public void tick() {
		if (this.galo.soltoPor == null)
			return; // levou um susto entre um tique e outro: não há mais de quem se despedir, e o jogo só para isto no tique seguinte
		this.ticks++;
		if (this.passo == Passo.CANTAR || this.passo == Passo.OLHAR)
			this.galo.getLookControl().setLookAt(this.galo.soltoPor, 20, 40);
		if (this.ticks == RESPIRO)
			this.acaba = this.ticks + Math.min(this.galo.cantar(), CANTO_MAX) + 10;
		if (this.ticks <= RESPIRO || this.ticks < this.acaba && !chegou())
			return;
		switch (this.passo) {
			case CANTAR -> andar(Passo.ANDAR, ATE_PARAR);
			case ANDAR -> {
				this.galo.getNavigation().stop();
				this.passo = Passo.OLHAR;
				this.acaba = this.ticks + OLHAR;
			}
			case OLHAR -> andar(Passo.SEGUIR, ATE_SUMIR);
			case SEGUIR -> sumir();
		}
	}

	private boolean chegou() {
		return (this.passo == Passo.ANDAR || this.passo == Passo.SEGUIR) && this.galo.getNavigation().isDone();
	}

	/** Segue para longe do dono, o mais reto que o terreno deixar: assim quem soltou o vê ir. */
	private void andar(Passo novo, double blocos) {
		this.passo = novo;
		this.acaba = this.ticks + ANDANDO_MAX;
		final Vec3 aqui = this.galo.position(), rumo = aqui.subtract(this.galo.soltoPor.position()).multiply(1, 0, 1);
		final double reto = rumo.lengthSqr() < 0.01 ? Math.toRadians(this.galo.soltoPor.getYRot() + 90) : Math.atan2(rumo.z, rumo.x);
		Path melhor = null;
		for (int giro : new int[] { 0, 20, -20, 40, -40, 65, -65, 90, -90, 130, -130 }) {
			final double a = reto + Math.toRadians(giro);
			final int x = (int) Math.floor(aqui.x + Math.cos(a) * blocos), z = (int) Math.floor(aqui.z + Math.sin(a) * blocos);
			final Path p = this.galo.getNavigation().createPath(new BlockPos(x, chao(x, z), z), 0);
			if (p == null || melhor != null && p.getNodeCount() <= melhor.getNodeCount() && !p.canReach())
				continue;
			melhor = p;
			if (p.canReach())
				break;
		}
		if (melhor != null)
			this.galo.getNavigation().moveTo(melhor, this.galo.modPasseio());
	}

	/** O chão perto da altura dele: numa caverna ou no Nether, a superfície do mundo não serve. */
	private int chao(int x, int z) {
		final int y = this.galo.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (Math.abs(y - this.galo.getY()) <= 5)
			return y;
		for (int dy = 3; dy >= -4; dy--) {
			final BlockPos pes = new BlockPos(x, this.galo.getBlockY() + dy, z);
			if (this.galo.level().getBlockState(pes).isAir() && !this.galo.level().getBlockState(pes.below()).isAir())
				return pes.getY();
		}
		return this.galo.getBlockY();
	}

	/** Some no mato: umas penas dele ficam no ar. */
	private void sumir() {
		final ServerLevel mundo = (ServerLevel) this.galo.level();
		final var cores = this.galo.clipes().penas();
		for (int i = 0; i < 8; i++)
			mundo.sendParticles(ParticulasRinha.pena(cores.get(i % cores.size())), this.galo.getX(), this.galo.getY(0.6), this.galo.getZ(), 1,
					this.galo.getBbWidth() * 0.4, 0.3, this.galo.getBbWidth() * 0.4, 0.05);
		mundo.sendParticles(Miudos.NUVEM, this.galo.getX(), this.galo.getY(0.4), this.galo.getZ(), 6, 0.3, 0.3, 0.3, 0.01);
		this.galo.soltoPor = null;
		this.galo.discard();
	}
}
