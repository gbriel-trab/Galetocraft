package br.galetocraft.efeito;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * As coisas miúdas que o mod solta no mundo: a fumacinha de quem some, o coração, a nota, a faísca... Usam-se como qualquer partícula
 * do Minecraft, só que cada uma é um modelinho 3D de cubinhos, e não uma figura chapada virada para a câmera. Quem as desenha é
 * {@code client.golpe.Soltas}.
 */
public final class Miudos {
	/** A fumacinha branca de quem chega, some ou é guardado. */
	public static final SimpleParticleType NUVEM = nova();
	/** Fumaça escura, que sobe devagar. */
	public static final SimpleParticleType FUMACA = nova();
	public static final SimpleParticleType CORACAO = nova();
	/** Estrelinhas verdes: deu certo. */
	public static final SimpleParticleType BRILHO = nova();
	/** Estrelinhas de ouro: festa. */
	public static final SimpleParticleType ESTRELINHA = nova();
	/** Nota de música. A cor sai da velocidade em x, como na do Minecraft. */
	public static final SimpleParticleType NOTA = nova();
	public static final SimpleParticleType CHAMA = nova();
	public static final SimpleParticleType FAISCA = nova();
	/** Água que espirra. */
	public static final SimpleParticleType GOTA = nova();
	/** Água que escorre: cai de onde nasce. */
	public static final SimpleParticleType PINGO = nova();
	/** Brasa que pula do fogo e fica um pouco no chão. */
	public static final SimpleParticleType BRASA = nova();
	/** A fumacinha vermelha de quem está bravo. */
	public static final SimpleParticleType RAIVA = nova();
	/** Purpurina: um cubinho que brilha e cai devagar. A velocidade em x é o elemento que lhe dá a cor ({@code Elemento#ordinal}). */
	public static final SimpleParticleType PURPURINA = nova();

	private Miudos() {}

	private static SimpleParticleType nova() {
		return FabricParticleTypes.simple();
	}

	public static void registrar() {
		registrar("NUVEM", NUVEM);
		registrar("FUMACA", FUMACA);
		registrar("CORACAO", CORACAO);
		registrar("BRILHO", BRILHO);
		registrar("ESTRELINHA", ESTRELINHA);
		registrar("NOTA", NOTA);
		registrar("CHAMA", CHAMA);
		registrar("FAISCA", FAISCA);
		registrar("GOTA", GOTA);
		registrar("PINGO", PINGO);
		registrar("BRASA", BRASA);
		registrar("RAIVA", RAIVA);
		registrar("PURPURINA", PURPURINA);
	}

	private static void registrar(String nome, SimpleParticleType tipo) {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, GaletocraftMod.id("miudo_" + nome.toLowerCase(Locale.ROOT)), tipo);
	}
}
