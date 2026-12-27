package br.galetocraft.teste;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;

/** A ligação do jogador de teste com o servidor dedicado (GALETO_DEDICADO=Reentrada...): as cenas podem sair e entrar de novo. */
@SuppressWarnings("UnstableApiUsage")
public final class Rede {
	private static ClientGameTestContext contexto;
	private static TestDedicatedServerContext servidor;
	private static TestServerConnection ligacao;

	private Rede() {}

	static void entrar(ClientGameTestContext c, TestDedicatedServerContext s) {
		contexto = c;
		servidor = s;
		entrar();
	}

	/** Entra no servidor e espera o mundo aparecer. */
	public static void entrar() {
		ligacao = servidor.connect();
		TesteLeve.esperarMundo(contexto, ligacao.getClientWorld());
	}

	/** Sai do servidor, que continua rodando. */
	public static void sair() {
		ligacao.close();
		ligacao = null;
	}

	public static boolean dedicado() {
		return servidor != null;
	}
}
