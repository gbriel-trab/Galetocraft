package br.galetocraft;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/**
 * Liga os registros do Minecraft (blocos, itens, partículas) antes do primeiro teste. Vale para todos, sem anotação nenhuma
 * (src/test/resources/META-INF/services): assim cada classe de teste passa sozinha, e não só quando outra rodou antes dela.
 */
public final class MinecraftLigado implements BeforeAllCallback {
	private static boolean ligado;

	@Override
	public synchronized void beforeAll(ExtensionContext contexto) {
		if (ligado)
			return;
		ligado = true;
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}
}
