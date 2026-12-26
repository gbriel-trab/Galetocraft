package br.galetocraft.casa;

import java.util.function.BooleanSupplier;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.phys.Vec3;

/**
 * Como um dos grandes anda com o jogador nas costas: vira com o olhar, sobe um bloco sem pular, pula com espaço, nada devagar e
 * nunca voa. As contas são chamadas pelo {@link GaloEntity} de papel MONTARIA; quem o põe e tira do mundo é {@link ColoEMontaria}.
 */
public final class Montaria {
	/** Largura máxima no mundo: a de um cavalo, para passar entre as árvores. */
	private static final float LARGURA_MAXIMA = 1.4f;
	/** De lado e de ré ele anda mais devagar. */
	private static final float DE_LADO = 0.5f, DE_RE = 0.3f;
	/** Atributo de velocidade → blocos por segundo, no chão comum, com a tecla de andar apertada. */
	private static final double BLOCOS_POR_VELOCIDADE = GaloEntity.K_VELOCIDADE;
	/** O quanto a água o empurra para cima, por tick, e até que parte do assento ela chega. */
	private static final double BOIA = 0.04, LINHA_DAGUA = 0.75;
	/** Queda sem dor com um galeto nas pernas, além dos 3 blocos de sempre (a de um cavalo). */
	private static final double AMORTECE = 3;

	private Montaria() {}

	/** O tamanho dele no mundo: conta também quem está em cima. */
	public static EntityDimensions tamanho(String especie, EntityDimensions dele) {
		return EntityDimensions.scalable(Math.min(dele.width(), LARGURA_MAXIMA), ColoFichas.alturaMontado(especie, dele.height())).withEyeHeight(dele.eyeHeight());
	}

	/** Onde o jogador senta, em relação aos pés do galeto virado para {@code giro}. */
	public static Vec3 assento(String especie, float giro) {
		final ColoFichas.Sela s = ColoFichas.sela(especie);
		return s == null ? Vec3.ZERO : new Vec3(0, s.alto(), -s.atras()).yRot(-giro * Mth.DEG_TO_RAD);
	}

	/** Só no cliente: a corrida ainda não começou, e a montaria da pessoa espera parada. */
	public static BooleanSupplier segura = () -> false;

	private static boolean segura(Player jogador) {
		return jogador.isLocalPlayer() && segura.getAsBoolean();
	}

	/** Para onde as teclas mandam: a frente inteira, os lados e a ré mais devagar. */
	public static Vec3 rumo(Player jogador) {
		if (segura(jogador))
			return Vec3.ZERO;
		final float frente = jogador.zza;
		return new Vec3(jogador.xxa * DE_LADO, 0, frente < 0 ? frente * DE_RE : frente);
	}

	public static float velocidade(String especie) {
		return (float) (ColoFichas.velocidade(especie) / BLOCOS_POR_VELOCIDADE);
	}

	/** Só no computador de quem monta (é ele que manda na montaria, como num cavalo): pular e boiar. */
	public static void conduzir(GaloEntity galeto, Player jogador) {
		final boolean querPular = jogador.isJumping() && !segura(jogador);
		final double agua = galeto.getFluidHeight(FluidTags.WATER);
		final ColoFichas.Sela s = ColoFichas.sela(galeto.especie());
		if (agua > 0.4 && s != null) {
			if (agua > Math.min(s.alto() * LINHA_DAGUA, 1.1) || querPular)
				galeto.setDeltaMovement(galeto.getDeltaMovement().add(0, BOIA, 0));
			sairDaAgua(galeto, agua);
		} else if (querPular && galeto.onGround())
			galeto.jumpFromGround();
	}

	/** Encostou na margem: sobe nela sozinho, se é de um bloco e há lugar em cima. */
	private static void sairDaAgua(GaloEntity galeto, double agua) {
		if (!galeto.horizontalCollision)
			return;
		final Vec3 frente = Vec3.directionFromRotation(0, galeto.getYRot()).scale(0.4);
		final double sobe = Math.ceil(galeto.getY() + agua - 0.01) + 0.05 - galeto.getY();
		if (galeto.isFree(frente.x, sobe, frente.z)) {
			final Vec3 v = galeto.getDeltaMovement();
			galeto.setDeltaMovement(v.x, Math.max(v.y, 1.25 * Math.sqrt(0.16 * sobe)), v.z);
		}
	}

	/** A queda que sobra para quem monta. */
	public static double queda(double altura) {
		return Math.max(0, altura - AMORTECE);
	}

	/** Um chão livre do lado dele para quem desce (ou o lugar do próprio galeto, que nunca está dentro de um bloco). */
	public static Vec3 descer(GaloEntity galeto, LivingEntity quem) {
		final BlockPos aqui = galeto.blockPosition();
		final Vec3 lado = Vec3.directionFromRotation(0, galeto.getYRot() - 90);
		for (double longe : new double[] { galeto.getBbWidth() / 2 + 0.5, 1 })
			for (int sinal : new int[] { 1, -1 })
				for (int dy : new int[] { 0, 1, -1 }) {
					final Vec3 p = galeto.position().add(lado.scale(longe * sinal));
					final Vec3 chao = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, galeto.level(), BlockPos.containing(p.x, aqui.getY() + dy, p.z), true);
					if (chao != null)
						return chao;
				}
		return galeto.position();
	}
}
