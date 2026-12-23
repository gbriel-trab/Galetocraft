package br.galetocraft.rinha;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Os desenhos miúdos do fim da Rinha (ideia 14), em pixel art de ferramentas/gerar_particulas_rinha.py: as estrelas de quem
 * caiu e as penas que voam quando ele se sacode. Quem as solta é o próprio galeto, no computador de cada um
 * ({@link br.galetocraft.entidade.GaloEntity}); o movimento delas fica em client/ParticulasDaQueda.
 */
public final class ParticulasRinha {
	/**
	 * Gira em volta da cabeça de um galeto desmaiado e vai embora quando ele se levanta. No lugar da velocidade vão o id do
	 * galeto e a fração da volta em que ela começa (0 a 1). Aparece mesmo com as partículas no mínimo: é o aviso de que ele só
	 * está tonto.
	 */
	public static final SimpleParticleType ESTRELA_TONTA = FabricParticleTypes.simple(true);
	/** Uma pena solta, na cor dada. */
	private static final ParticleType<ColorParticleOption> PENA_SOLTA = FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec);

	private ParticulasRinha() {}

	public static void registrar() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, GaletocraftMod.id("estrela_tonta"), ESTRELA_TONTA);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, GaletocraftMod.id("pena_solta"), PENA_SOLTA);
	}

	public static ParticleType<ColorParticleOption> tipoPena() {
		return PENA_SOLTA;
	}

	/** Uma pena desta cor (RGB). */
	public static ParticleOptions pena(int rgb) {
		return ColorParticleOption.create(PENA_SOLTA, 0xFF000000 | rgb);
	}
}
