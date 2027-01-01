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
	private int dadas;
	/** Em que tick do mundo o bico encosta (0 = nenhum gesto no ar), quando esta bicada foi vista pela última vez, e se é a Pancada de Mestre. */
	private long encosta, vista;
	private boolean mestre, bateu;
	/** Antes disto o gesto da última pancada ainda está no ar. */
	private long livre;
	/** Quantos blocos ainda caem de uma bicada só, depois de uma Pancada de Mestre. */
	private int folego;

	/** Quantas bicadas este bloco leva: a pedra dura leva mais, e quem sabe mais dá menos. */
	public static int quantas(double dureza, double ritmo) {
		return Mth.clamp(Mth.ceil((1 + 1.3 * Math.max(0, dureza)) / Math.max(0.5, ritmo) - 1e-6), 1, MAIS);
	}

	/** O bico encostou neste tick? */
	public boolean bateu() {
		return bateu;
	}

	/** Gasta um bloco do fôlego da Pancada de Mestre. False = não há mais. */
	public boolean emendar() {
		return folego > 0 && folego-- > 0;
	}

	/** Mais um tick bicando aqui, no compasso de todos ({@link Toada}). True = esta foi a última que faltava. */
	public boolean bicar(ServerLevel mundo, GaloEntity c, BlockPos p, int quantas, Talento gesto) {
		if (!p.equals(onde)) {
			parar(mundo, c);
			onde = p.immutable();
		}
		final long agora = mundo.getGameTime();
		if (encosta != 0 && (agora > encosta || agora - vista > 2)) // parou no meio: o gesto se perdeu
			encosta = 0;
		vista = agora;
		bateu = false;
		if (encosta == 0) {
			if (!Toada.vez(agora, c.getId()) || agora < livre)
				return false;
			mestre = c.labuta().golpear(gesto);
			encosta = agora + (mestre ? Labuta.PANCADA : PEGA);
			livre = agora + (mestre ? Labuta.PANCADA_INTEIRA : 0);
			return false;
		}
		if (agora != encosta)
			return false;
		encosta = 0;
		bateu = true;
		final Vec3 meio = Vec3.atCenterOf(p);
		if (mestre) {
			folego = Toada.emenda(c.labuta().jeito());
			c.labuta().pancada(mundo, batida(c, p));
		} else
			c.labuta().bateu(mundo, gesto, meio);
		dadas += mestre || emendar() ? quantas : 1;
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

	/** O ponto do bloco em que o bico bate. */
	private static Vec3 batida(GaloEntity c, BlockPos p) {
		final Vec3 meio = Vec3.atCenterOf(p), bico = c.position().add(0, c.getBbHeight() * 0.8, 0), d = bico.subtract(meio);
		final double maior = Math.max(Math.abs(d.x), Math.max(Math.abs(d.y), Math.abs(d.z)));
		return maior < 0.01 ? meio : meio.add(d.scale(0.55 / maior));
	}

	/** As lascas saem do lado em que o bico bate. */
	static void lascar(ServerLevel mundo, GaloEntity c, BlockPos p, BlockState s) {
		final Vec3 lado = batida(c, p);
		mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), lado.x, lado.y, lado.z, 9, 0.16, 0.16, 0.16, 0.05);
		final var som = s.getSoundType();
		mundo.playSound(null, p, som.getHitSound(), SoundSource.BLOCKS, (som.getVolume() + 1) / 4, som.getPitch() * 0.6f);
	}

	/** Este bloco caiu na emenda, sem ninguém encostar nele: salta um punhado de lascas. */
	public static void estalar(ServerLevel mundo, BlockPos p, BlockState era) {
		final Vec3 meio = Vec3.atCenterOf(p);
		if (!era.isAir() && era.getFluidState().isEmpty())
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, era), meio.x, meio.y, meio.z, 14, 0.28, 0.28, 0.28, 0.12);
		mundo.sendParticles(ParticleTypes.CRIT, meio.x, meio.y, meio.z, 4, 0.3, 0.3, 0.3, 0.1);
	}

	/** Largou este bloco: a rachadura some. */
	public void parar(ServerLevel mundo, @Nullable GaloEntity c) {
		if (onde != null && dadas > 0 && c != null)
			mundo.destroyBlockProgress(c.getId(), onde, -1);
		onde = null;
		dadas = 0;
	}
}
