package br.galetocraft.teste.cena;

import java.util.Objects;

import net.minecraft.client.CameraType;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** A câmera das cenas de braço e montaria: dá a volta no jogador, de perto, sem virar o jogador. */
public final class Olhar {
	/** Graus somados à direção da câmera (0 = por trás do jogador, 180 = de frente, 90 = pelo lado esquerdo dele). */
	public static float volta, altura;

	private Olhar() {}

	/** De fora, a tantos blocos, girado em volta do jogador e um pouco de cima. */
	static void deFora(Palco palco, float volta, float altura, double longe) {
		palco.fazerNoServidor(p -> Objects.requireNonNull(p.getAttribute(Attributes.CAMERA_DISTANCE)).setBaseValue(longe));
		palco.fazerNoCliente(mc -> {
			Olhar.volta = volta;
			Olhar.altura = altura;
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			mc.options.hideGui = true;
		});
		palco.esperar(3);
	}

	/** Pelos olhos do jogador, com a interface. */
	static void deDentro(Palco palco) {
		palco.fazerNoCliente(mc -> {
			volta = altura = 0;
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			mc.options.hideGui = false;
		});
		palco.esperar(3);
	}
}
