package br.galetocraft.entidade;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O galeto do mar nadando: o corpo desce até a linha da água dele e fica ali, subindo e descendo com a onda. Os de terra boiam como
 * qualquer bicho, aos pulinhos, de cabeça para fora. Quem sabe nadar é quem tem o clipe {@value #CLIPE}.
 */
public final class Nado {
	public static final String CLIPE = "nado";
	/** Até que parte da altura dele a água chega: conferido nos nove, com o corpo deitado do nado. */
	private static final double LINHA = 0.43;
	/** O mais depressa que ele sobe ou desce até a linha, por tick, e o tamanho da onda. */
	private static final double ACERTA = 0.09, ONDA = 0.05;
	/** Na água ele passeia neste ritmo, seja como for que anda no chão: a tartaruga é lenta só fora dela. */
	public static final double PASSEIO = 0.95;

	private Nado() {}

	/** Esta espécie nada de verdade. */
	public static boolean sabe(String especie) {
		return Animacoes.de(especie).tem(CLIPE);
	}

	/** Quantos blocos dele ficam debaixo da água. */
	static double linha(GaloEntity g) {
		return LINHA * ModEntidades.alturaDoDesenho(g.getType()) * g.getScale();
	}

	/** Está nadando agora: na água, e sem pé (ou com ela quase na linha dele). Vale nos dois lados. */
	static boolean nadando(GaloEntity g) {
		return g.nada() && g.isInWater() && (!g.onGround() || g.getFluidHeight(FluidTags.WATER) > 0.8 * linha(g));
	}

	/** Servidor, depois de andar: leva o corpo até a linha, com a onda por baixo, e sobe na margem em que ele encostou. */
	static void boiar(GaloEntity g, Vec3 vontade) {
		final double agua = g.getFluidHeight(FluidTags.WATER), onda = ONDA * Math.sin((g.tickCount + g.getId() * 13) * 0.11);
		final Vec3 v = g.getDeltaMovement();
		final double quer = Mth.clamp((agua - linha(g) + onda) * 0.14, -ACERTA, ACERTA);
		g.setDeltaMovement(v.x, v.y + (quer - v.y) * 0.35, v.z);
		if (g.horizontalCollision && vontade.lengthSqr() > 1e-5)
			subirNaMargem(g, agua);
	}

	/** Encostou na margem: sobe nela sozinho, se é de um bloco e há lugar em cima. */
	public static void subirNaMargem(GaloEntity g, double agua) {
		if (!g.horizontalCollision)
			return;
		final Vec3 frente = Vec3.directionFromRotation(0, g.getYRot()).scale(0.4);
		final double sobe = Math.ceil(g.getY() + agua - 0.01) + 0.05 - g.getY();
		if (g.isFree(frente.x, sobe, frente.z)) {
			final Vec3 v = g.getDeltaMovement();
			g.setDeltaMovement(v.x, Math.max(v.y, 1.25 * Math.sqrt(0.16 * sobe)), v.z);
		}
	}
}
