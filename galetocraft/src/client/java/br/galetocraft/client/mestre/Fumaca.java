package br.galetocraft.client.mestre;

import br.galetocraft.efeito.Miudos;
import br.galetocraft.mestre.MestreEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A fumaça da fogueira do Mestre (ideia 20: onde há fumaça, há Mestre). É a fumaça de sinal do jogo, que aparece a qualquer
 * distância, inclinada pelo vento; para quem vê de longe os rolos saem maiores e sobem mais, senão a coluna some no
 * horizonte. De perto, o fogo estala e solta fagulha.
 */
public final class Fumaca {
	/** Dentro desta distância a fumaça é a de uma fogueira comum; a partir da outra, a coluna inteira de sinal. */
	private static final double PERTO = 24, LONGE = 90;

	private Fumaca() {}

	/** Uma vez por tick para cada Mestre à vista do cliente. */
	public static void soltar(MestreEntity mestre) {
		if (!mestre.fogoAceso())
			return;
		final Minecraft mc = Minecraft.getInstance();
		final RandomSource r = mestre.getRandom();
		final Vec3 f = mestre.campo().fogo();
		final double d = mc.gameRenderer.getMainCamera().position().distanceTo(f);
		final float longe = (float) Mth.clamp((d - PERTO) / (LONGE - PERTO), 0, 1);
		if (r.nextFloat() < 0.13f + 0.09f * longe)
			for (int i = 0; i < 2; i++) {
				final Particle p = mc.particleEngine.createParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, f.x + r.triangle(0, 0.28), f.y + 0.5 + r.nextDouble() * 0.6,
						f.z + r.triangle(0, 0.28), 0.007 + r.triangle(0, 0.004 + 0.008 * longe), 0.07 + 0.045 * longe, 0.004 + r.triangle(0, 0.004 + 0.008 * longe));
				if (p != null)
					p.scale((1 + 1.8f * longe) * (0.85f + r.nextFloat() * 0.4f));
			}
		if (d > PERTO)
			return;
		if (r.nextInt(45) == 0)
			mc.particleEngine.createParticle(Miudos.BRASA, f.x, f.y + 0.5, f.z, r.nextFloat() / 2, 0, r.nextFloat() / 2);
		if (r.nextInt(50) == 0)
			mestre.level().playLocalSound(f.x, f.y + 0.5, f.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5f + r.nextFloat(), r.nextFloat() * 0.7f + 0.6f, false);
	}
}
