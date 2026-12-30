package br.galetocraft.mato.vida;

import java.util.Comparator;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.spawn.Lugares;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O passeio à toa. No mato, cada um tem o seu espaço: quem está perto demais de outro vai para longe dele, e ninguém escolhe passear para
 * o lado de outro. Só o filhote e a mãe andam colados. Nenhum vai para o meio de uma Rinha, e o chefe sem quintal não sai do lugar.
 */
public final class PassearGoal extends WaterAvoidingRandomStrollGoal {
	/** Mais perto que isto, estão amontoados; o lugar para onde se passeia fica a mais que isto dos outros. */
	static final double APERTO = 5, FOLGA = 8;
	/** De quanto em quanto tempo ele repara em quem está perto (ticks). */
	private static final int REPARA = 30;
	private final GaloEntity galo;

	public PassearGoal(GaloEntity galo, double ritmo) {
		super(galo, ritmo);
		this.galo = galo;
	}

	/** Os outros galetos do mato em volta deste, fora o filhote e a mãe dele. */
	static List<GaloEntity> vizinhos(GaloEntity g, double ate) {
		return g.level().getEntitiesOfClass(GaloEntity.class, g.getBoundingBox().inflate(ate, 4, ate),
				o -> o != g && o.isAlive() && o.papel() == Papel.MATO && !maeEFilhote(g, o));
	}

	private static boolean maeEFilhote(GaloEntity a, GaloEntity b) {
		return a.turma() != null && a.turma().equals(b.turma()) && a.dadosEspecie().primeiraForma() != b.dadosEspecie().primeiraForma();
	}

	@Override
	public boolean canUse() {
		if (this.galo.papel() == Papel.MATO && (this.galo.tickCount + this.galo.getId()) % REPARA < 2 && this.galo.brincadeira == null && Turma.livre(this.galo) && !vizinhos(this.galo, APERTO).isEmpty())
			trigger();
		return super.canUse();
	}

	@Override
	protected @Nullable Vec3 getPosition() {
		if (this.galo.papel() == Papel.CHEFE && this.galo.getHomeRadius() <= 1)
			return null;
		final Vec3 para = this.galo.papel() == Papel.MATO ? noMato() : super.getPosition();
		return para != null && this.galo.level() instanceof ServerLevel mundo && Lugares.pertoDeRinha(mundo, para) ? null : para;
	}

	private @Nullable Vec3 noMato() {
		final List<GaloEntity> outros = vizinhos(this.galo, 24);
		final GaloEntity perto = outros.stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(this.galo))).orElse(null);
		final boolean aperto = perto != null && perto.distanceTo(this.galo) < APERTO;
		Vec3 melhor = null;
		double folga = -1;
		for (int i = 0; i < 5; i++) {
			final Vec3 q = aperto ? LandRandomPos.getPosAway(this.galo, 12, 5, perto.position()) : super.getPosition();
			if (q == null)
				continue;
			final double f = outros.stream().mapToDouble(o -> o.position().distanceTo(q)).min().orElse(FOLGA);
			if (f >= FOLGA)
				return q;
			if (f > folga) {
				folga = f;
				melhor = q;
			}
		}
		// sem lugar melhor que o de agora, fica onde está
		return aperto || folga >= APERTO ? melhor : null;
	}
}
