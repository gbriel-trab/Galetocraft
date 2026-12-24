package br.galetocraft.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/**
 * O que esquecer quando o jogador sai do mundo ou a conexão cai. O aviso do Fabric chega na linha da rede, com a tela sendo
 * desenhada ao mesmo tempo: aqui ele só fica anotado, e a limpeza roda no próximo tique do jogo.
 */
public final class AoSair {
	private static final List<Runnable> TAREFAS = new ArrayList<>();
	private static volatile boolean saiu;

	private AoSair() {}

	static {
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> saiu = true);
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (saiu)
				esquecer();
		});
		// numa rede de servidores, o jogador passa de um para o outro sem a conexão cair: antes do primeiro aviso do novo, esquece o velho
		ClientPlayConnectionEvents.INIT.register((conexao, mc) -> esquecer());
	}

	private static void esquecer() {
		saiu = false;
		TAREFAS.forEach(Runnable::run);
	}

	public static void registrar(Runnable tarefa) {
		TAREFAS.add(tarefa);
	}
}
