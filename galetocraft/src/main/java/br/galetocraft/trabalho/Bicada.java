package br.galetocraft.trabalho;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * As bicadas de um galeto num bloco de cada vez: a cada uma o corpo faz o gesto do trabalho, a rachadura do jogo cresce e lascas do
 * próprio bloco pulam. É uma por corpo.
 */
public final class Bicada {
	/** De uma bicada a outra, e quanto depois de o gesto começar o bico encosta (ticks). */
	public static final int ENTRE = 14, PEGA = 7;
	private static final int MAIS = 10, RACHA = 9;

	private @Nullable BlockPos onde;
	private int relogio, dadas;

	/** Quantas bicadas este bloco leva: a pedra dura leva mais, e quem sabe mais dá menos. */
	public static int quantas(double dureza, double ritmo) {
		return Mth.clamp(Mth.ceil((1 + 1.3 * Math.max(0, dureza)) / Math.max(0.5, ritmo) - 1e-6), 1, MAIS);
	}

	/** Mais um tick bicando aqui. True = esta foi a última que faltava. */
	public boolean bicar(ServerLevel mundo, GaloEntity c, BlockPos p, int quantas, Talento gesto) {
		if (!p.equals(onde)) {
			parar(mundo, c);
			onde = p.immutable();
		}
		if (++relogio >= ENTRE)
			relogio = 0;
		if (relogio == 1)
			c.trabalhar(gesto);
		if (relogio != PEGA)
			return false;
		dadas++;
		final BlockState s = mundo.getBlockState(p);
		if (!s.isAir() && s.getFluidState().isEmpty())
			lascar(mundo, c, p, s);
		if (dadas < quantas) {
			if (s.isCollisionShapeFullBlock(mundo, p))
				mundo.destroyBlockProgress(c.getId(), p, Math.min(RACHA, dadas * 10 / quantas));
			return false;
		}
		parar(mundo, c);
		return true;
	}

	/** As lascas saem do lado em que o bico bate. */
	private static void lascar(ServerLevel mundo, GaloEntity c, BlockPos p, BlockState s) {
		final Vec3 meio = Vec3.atCenterOf(p), bico = c.position().add(0, c.getBbHeight() * 0.8, 0), d = bico.subtract(meio);
		final double maior = Math.max(Math.abs(d.x), Math.max(Math.abs(d.y), Math.abs(d.z)));
		final Vec3 lado = maior < 0.01 ? meio : meio.add(d.scale(0.55 / maior));
		mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), lado.x, lado.y, lado.z, 9, 0.16, 0.16, 0.16, 0.05);
		final var som = s.getSoundType();
		mundo.playSound(null, p, som.getHitSound(), SoundSource.BLOCKS, (som.getVolume() + 1) / 4, som.getPitch() * 0.6f);
	}

	/** Largou este bloco: a rachadura some. */
	public void parar(ServerLevel mundo, @Nullable GaloEntity c) {
		if (onde != null && dadas > 0 && c != null)
			mundo.destroyBlockProgress(c.getId(), onde, -1);
		onde = null;
		dadas = 0;
	}
}
