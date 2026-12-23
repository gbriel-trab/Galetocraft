package br.galetocraft.entidade;

import java.util.EnumSet;

import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.spawn.FilaDeCantos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Os primeiros segundos de uma visita ({@link GaloEntity#chegar}): canta, se for o caso, anda um pouco na direção de quem
 * mora ali e para para ciscar. Depois disso é um galeto do mato como os outros. Uma briga interrompe a chegada.
 */
final class ChegarGoal extends Goal {
	/**
	 * @param rumo     para onde anda (null = fica por ali)
	 * @param cantando canta assim que chega (de manhã, quando chega a vez dele na {@link FilaDeCantos})
	 */
	record Chegada(Vec3 rumo, boolean cantando) {}

	/** Nunca passa disto (ticks). Dá para quem anda devagar, como o Espinhocó, vir de longe até onde não some sozinho. */
	private static final int LIMITE = 1000;
	/** O computador do jogador precisa conhecer a criatura antes de o clipe tocar. */
	private static final int RESPIRO = 8;
	/** Quanto fica parado ciscando, no mínimo. */
	private static final int SOSSEGO = 50;

	private final GaloEntity galo;
	private int ticks, acaba;
	/** Quanto faltava para chegar quando começou o último pedaço do caminho. */
	private double faltava;

	ChegarGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return this.galo.chegada != null && this.galo.isAlive() && this.galo.getTarget() == null && !this.galo.emRinha()
				&& this.galo.papel() != Papel.DESPEDIDA;
	}

	@Override
	public boolean canContinueToUse() {
		return canUse() && this.ticks < LIMITE;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.ticks = 0;
		this.acaba = 0;
		this.faltava = Double.MAX_VALUE;
	}

	@Override
	public void tick() {
		final ChegarGoal.Chegada chegada = this.galo.chegada;
		if (chegada == null)
			return; // mandaram sossegar neste mesmo tique
		this.ticks++;
		if (this.ticks == RESPIRO && chegada.cantando() && !FilaDeCantos.espera(this.galo))
			cantar();
		if (this.ticks <= RESPIRO || this.galo.ocupado())
			return;
		if (this.acaba > 0) {
			if (this.ticks >= this.acaba)
				this.galo.chegada = null;
			return;
		}
		if (this.ticks < LIMITE - 100) {
			if (!this.galo.getNavigation().isDone() || andarMais(chegada.rumo()))
				return;
		}
		this.galo.getNavigation().stop();
		// deixa a passada acabar antes de baixar a cabeça
		if (!this.galo.paradoNoLugar())
			return;
		if (!this.galo.acionar("ciscar", 1))
			this.galo.acionar("olhar", 1); // quem flutua não cisca
		this.acaba = this.ticks + SOSSEGO;
	}

	/** Ele só enxerga caminho curto: vai de pedaço em pedaço, enquanto cada um o deixar mais perto. */
	private boolean andarMais(Vec3 rumo) {
		if (rumo == null)
			return false;
		final double falta = rumo.subtract(this.galo.position()).horizontalDistance();
		if (falta < 2 || falta > this.faltava - 1)
			return false;
		this.faltava = falta;
		return this.galo.getNavigation().moveTo(rumo.x, rumo.y, rumo.z, this.galo.modPasseio());
	}

	/** O corpo inteiro canta. Quem tem canto raro não cacareja por cima: a melodia dele já está tocando ({@link CantoRaro}). */
	private void cantar() {
		final Player perto = this.galo.level().getNearestPlayer(this.galo, 48);
		if (perto != null)
			this.galo.getLookControl().setLookAt(perto);
		if (!CantoRaro.tem(this.galo.especie()))
			Vozes.cantarAoLonge(this.galo);
		if (!this.galo.acionar(GaloEntity.CANTO, 1))
			this.galo.acionar(GaloEntity.CANTAR, 1);
	}

	@Override
	public void stop() {
		this.galo.chegada = null;
		this.galo.getNavigation().stop();
	}
}
