package br.galetocraft.client.tela;

import net.minecraft.client.CameraType;
import net.minecraft.client.Options;

/** Enquanto uma tela mostra o mundo, a barra do jogo e a mira saem da frente e se olha pelo olho da pessoa; ao fechar, tudo volta como estava. */
final class VistaLivre {
	private final Options opcoes;
	private boolean aberta, semBarra;
	private CameraType camera;

	VistaLivre(Options opcoes) {
		this.opcoes = opcoes;
	}

	void abrir() {
		if (aberta)
			return;
		semBarra = opcoes.hideGui;
		camera = opcoes.getCameraType();
		opcoes.hideGui = true;
		opcoes.setCameraType(CameraType.FIRST_PERSON);
		aberta = true;
	}

	void fechar() {
		if (!aberta)
			return;
		opcoes.hideGui = semBarra;
		opcoes.setCameraType(camera);
		aberta = false;
	}
}
