package br.galetocraft.client.mundo;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.Opcoes;
import br.galetocraft.mundo.CantoRaro;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O lado do jogador do {@link CantoRaro}: toca a melodia de quem chegou, vinda do lugar dele, e solta as penas douradas. Quem
 * desligou o canto raro (fita "♪" do Galetário) não ouve nem vê nada.
 */
public final class Cantoria {
	/** Até aqui o canto vem inteiro; daqui até {@link #SOME} ele vai baixando. */
	private static final double INTEIRO = 24, SOME = 110;

	/** As notas da última melodia, na ordem (os testes olham aqui: a máquina deles não tem placa de som). */
	private static List<SoundInstance> ultima = List.of();

	private Cantoria() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(CantoRaro.Chegou.TIPO, (aviso, ctx) -> {
			if (!Opcoes.cantoRaro() || !CantoRaro.tem(aviso.especie()))
				return;
			tocar(ctx.client(), aviso.especie(), aviso.onde());
			PenasDouradas.apontar(aviso.onde());
		});
	}

	/** Toca a melodia desta espécie vinda deste lugar. */
	public static void tocar(Minecraft mc, String especie, Vec3 onde) {
		final float parte = mc.player == null ? 1 : distancia(mc.player.position().distanceTo(onde));
		final List<SoundInstance> notas = new ArrayList<>();
		for (CantoRaro.Nota n : CantoRaro.melodia(especie)) {
			// sem a atenuação do jogo, que acaba em 16 blocos: o volume já sai certo para a distância, e o lado continua valendo
			final SoundInstance som = new SimpleSoundInstance(CantoRaro.som(especie, n), SoundSource.NEUTRAL, n.forca() * parte, n.tom(),
					SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, onde.x, onde.y, onde.z, false);
			notas.add(som);
			mc.getSoundManager().playDelayed(som, n.quando());
		}
		ultima = List.copyOf(notas);
	}

	/** Quanto sobra do volume a esta distância: a 80 blocos, uns 35%; perto, nunca passa do volume da nota. */
	static float distancia(double blocos) {
		return (float) Mth.clamp((SOME - blocos) / (SOME - INTEIRO), 0, 1);
	}

	/** As notas da última melodia tocada neste computador, na ordem. */
	public static List<SoundInstance> ultima() {
		return ultima;
	}
}
