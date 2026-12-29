package br.galetocraft.mato.vida;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O filhote vai atrás da mãe, bem no rabo dela: ela anda, ele anda; ela para, ele cisca por ali. Com irmãos, vira fila. No mato, é a
 * primeira forma que veio com a adulta dela; no poleiro, quem nasceu há pouco e tem a mãe morando ali
 * ({@code casa.PoleiroVida} diz quem). Ficou para trás, corre, até onde as pernas curtas dele acompanham.
 */
public final class AtrasDaMaeGoal extends Goal {
	/** Quanto ele deixa a mãe se afastar antes de ir, e a que distância do lugar dele já chegou, em blocos. */
	private static final double FOLGA = 1.3, CHEGOU = 0.45;
	/** Mais longe que isto do lugar dele, corre. E os lugares da fila guardam este espaço um do outro. */
	private static final double CORRE = 2.2, ENTRE = 0.25;
	/** De quanto em quanto tempo ele olha onde ela está, em ticks. */
	private static final int OLHADA = 4;

	private final GaloEntity galo;
	private GaloEntity mae;
	private int olha;

	public AtrasDaMaeGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE));
	}

	/** A mãe que este filhote segue agora; null = nenhuma. */
	public static @Nullable GaloEntity mae(GaloEntity g) {
		if (g.papel() == Papel.MORADOR)
			return g.mae() != null && g.mae().isAlive() && g.mae().level() == g.level() ? g.mae() : null;
		return g.papel() == Papel.MATO && g.turma() != null && g.dadosEspecie() != null && g.dadosEspecie().primeiraForma()
				&& Turma.chefe(g) instanceof GaloEntity c && c != g && c.especie().equals(g.dadosEspecie().formaAdulta()) ? c : null;
	}

	/** O lugar dele na fila: o primeiro anda no rabo dela, e cada irmão atrás do outro. */
	private Vec3 lugar() {
		final List<GaloEntity> fila = this.galo.level().getEntitiesOfClass(GaloEntity.class, this.mae.getBoundingBox().inflate(Turma.ALCANCE), o -> mae(o) == this.mae);
		fila.sort(Comparator.comparingInt(GaloEntity::getId));
		double atras = this.mae.getBbWidth() / 2 + ENTRE;
		for (GaloEntity o : fila) {
			if (o == this.galo)
				break;
			atras += o.getBbWidth() + ENTRE;
		}
		return this.mae.position().subtract(Vec3.directionFromRotation(0, this.mae.yBodyRot).scale(atras + this.galo.getBbWidth() / 2));
	}

	private boolean pode() {
		return !this.galo.guiado() && !this.galo.isDormindo() && !this.galo.isAssustado() && !this.galo.isPassenger() && !this.galo.isLeashed() && !this.mae.isVoando()
				&& !this.mae.isPassenger() && this.mae.distanceTo(this.galo) < Turma.ALCANCE;
	}

	@Override
	public boolean canUse() {
		if (this.galo.tickCount < this.olha || this.galo.papel() == Papel.MATO && !Turma.livre(this.galo))
			return false;
		this.olha = this.galo.tickCount + OLHADA;
		this.mae = mae(this.galo);
		return this.mae != null && pode() && lugar().distanceTo(this.galo.position()) > FOLGA;
	}

	@Override
	public boolean canContinueToUse() {
		return this.mae.isAlive() && mae(this.galo) == this.mae && pode() && (lugar().distanceTo(this.galo.position()) > CHEGOU || anda());
	}

	/** Ela está andando: enquanto anda, ele não para. */
	private boolean anda() {
		return this.mae.getDeltaMovement().horizontalDistanceSqr() > 4e-4;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (this.galo.tickCount < this.olha)
			return;
		this.olha = this.galo.tickCount + OLHADA;
		final Vec3 onde = lugar();
		final double longe = onde.distanceTo(this.galo.position()), pernas = GaloEntity.pernas(this.galo.especie());
		final boolean corre = longe > CORRE && pernas > 0;
		this.galo.correr(corre);
		this.galo.getNavigation().moveTo(onde.x, onde.y, onde.z, corre ? Math.max(this.galo.modPasseio(), this.galo.modPara(pernas)) : this.galo.modPasseio() * 1.1);
	}

	@Override
	public void stop() {
		this.galo.correr(false);
		this.galo.getNavigation().stop();
		this.mae = null;
	}
}
