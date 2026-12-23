package br.galetocraft.mundo;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * A pena dourada que voa: partícula "galetocraft:pena_dourada" (assets/particles e textures/particle, desenho de
 * ferramentas/gerar_pena_dourada.py). Com velocidade, ela voa naquele rumo; sem, desce balançando como pena de verdade.
 * Qualquer parte do jogo pode soltar a mesma pena: {@link #soltar} e {@link #voar}. No lado do jogador, quem precisa apontar
 * um lugar usa {@code client.mundo.PenasDouradas.apontar}.
 */
public final class PenaDourada {
	/** Aparece mesmo com as partículas do jogo no mínimo: ela é o único aviso de onde veio o canto. */
	public static final SimpleParticleType TIPO = FabricParticleTypes.simple(true);

	private PenaDourada() {}

	public static void registrar() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, GaletocraftMod.id("pena_dourada"), TIPO);
	}

	/** Solta penas em volta de um ponto; elas descem balançando. */
	public static void soltar(ServerLevel mundo, Vec3 onde, int quantas) {
		mundo.sendParticles(TIPO, onde.x, onde.y, onde.z, quantas, 0.35, 0.4, 0.35, 0.02);
	}

	/** Uma pena que sai deste ponto voando neste rumo (blocos por tick; 0,3 é um voo calmo). */
	public static void voar(ServerLevel mundo, Vec3 de, Vec3 rumo) {
		mundo.sendParticles(TIPO, de.x, de.y, de.z, 0, rumo.x, rumo.y, rumo.z, 1);
	}
}
