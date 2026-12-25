package br.galetocraft.client.tela;

import java.util.Map;

import net.minecraft.client.input.KeyEvent;
import org.jspecify.annotations.Nullable;

/** O que o teste automático pede a qualquer tela do mod, seja uma {@link TelaBase} ou uma tela de guardar itens do jogo. */
public interface TelaDaCasa {
	/** O meio de uma área de tocar pelo nome, ou null. */
	double[] testeToque(String nome);

	/** Tudo o que se toca agora, cada coisa com {x, y, largura, altura}. */
	Map<String, int[]> testeToques();

	/** Quem o teclado escolheu, ou "". */
	String testeTeclado();

	/** O teclado vai direto para esta coisa. */
	void testeIr(String nome);

	/** Onde está a dica, com a moldura {x, y, largura, altura}, ou null. */
	int @Nullable [] testeDica();

	boolean keyPressed(KeyEvent evento);
}
