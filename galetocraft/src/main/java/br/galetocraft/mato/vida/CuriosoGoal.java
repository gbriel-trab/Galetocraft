package br.galetocraft.mato.vida;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.PenaCapturaItem;
import br.galetocraft.captura.PenaEspecialItem;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Curioso: de vez em quando um deles chega perto de quem está por ali, vira a cabeça, olha bem e volta para a turma. Pena na mão espanta a curiosidade. */
final class CuriosoGoal extends Goal {
	private static final int CHANCE = 240, DESCANSO = 500;
	/** De cada pessoa, quando outro curioso pode vir (tempo do mundo): um de cada vez. */
	private static final Map<UUID, Long> VEZ = new HashMap<>();

	private final GaloEntity galo;
	private Player quem;
	private int ate, olhando;

	CuriosoGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	private static boolean assusta(Player p) {
		return p.getMainHandItem().getItem() instanceof PenaCapturaItem || p.getMainHandItem().getItem() instanceof PenaEspecialItem || p.isSprinting()
				|| p instanceof ServerPlayer s && GerenciadorRinhas.emCena(s);
	}

	@Override
	public boolean canUse() {
		if (this.galo.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || !Turma.livre(this.galo))
			return false;
		this.quem = Turma.pessoaPerto(this.galo, 24);
		return this.quem != null && this.quem.distanceTo(this.galo) > 5 && !assusta(this.quem) && this.quem.getDeltaMovement().horizontalDistanceSqr() < 0.01
				&& descansou() && this.galo.getSensing().hasLineOfSight(this.quem);
	}

	private boolean descansou() {
		final long falta = VEZ.getOrDefault(this.quem.getUUID(), 0L) - this.galo.level().getGameTime();
		return falta <= 0 || falta > DESCANSO; // passou do descanso inteiro: a conta é de outro mundo
	}

	@Override
	public void start() {
		VEZ.put(this.quem.getUUID(), this.galo.level().getGameTime() + DESCANSO);
		this.ate = this.galo.tickCount + 260;
		this.olhando = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return this.galo.tickCount < this.ate && this.quem.isAlive() && !assusta(this.quem) && !this.galo.isAssustado() && !this.galo.emRinha() && !this.galo.isDormindo() && this.quem.distanceTo(this.galo) < 32;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		this.galo.getLookControl().setLookAt(this.quem, 30, 30);
		final double perto = 2.6 + this.galo.getBbWidth();
		if (this.olhando == 0 && this.galo.distanceTo(this.quem) > perto) {
			if (this.galo.tickCount % 10 == 0)
				this.galo.getNavigation().moveTo(this.quem, this.galo.modPasseio());
			return;
		}
		this.galo.getNavigation().stop();
		if (this.olhando++ == 12)
			this.galo.acionar("olhar", 1);
		if (this.olhando == 50 && this.galo.level() instanceof ServerLevel mundo) {
			mundo.sendParticles(ParticleTypes.NOTE, this.galo.getX(), this.galo.getY(1.15), this.galo.getZ(), 1, 0.1, 0, 0.1, 0.5);
			this.galo.playAmbientSound();
		}
		if (this.olhando > 110)
			this.ate = 0;
	}

	@Override
	public void stop() {
		this.galo.getNavigation().stop();
	}
}
