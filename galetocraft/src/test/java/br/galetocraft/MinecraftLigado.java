package br.galetocraft;

import java.util.IdentityHashMap;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import br.galetocraft.registro.ModEntidades;
import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;

/**
 * Liga os registros do Minecraft (blocos, itens, partículas) antes do primeiro teste. Vale para todos, sem anotação nenhuma
 * (src/test/resources/META-INF/services): assim cada classe de teste passa sozinha, e não só quando outra rodou antes dela.
 */
public final class MinecraftLigado implements BeforeAllCallback {
	private static boolean ligado;

	@Override
	public synchronized void beforeAll(ExtensionContext contexto) throws ReflectiveOperationException {
		if (ligado)
			return;
		ligado = true;
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		registrarOsGaletos();
	}

	/** No jogo, o Fabric deixa o mod registrar antes de o Minecraft fechar a lista de entidades. Aqui ela é aberta e fechada de novo. */
	private static void registrarOsGaletos() throws ReflectiveOperationException {
		final var lista = (MappedRegistry<?>) BuiltInRegistries.ENTITY_TYPE;
		final var fechada = MappedRegistry.class.getDeclaredField("frozen");
		final var esperando = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		fechada.setAccessible(true);
		esperando.setAccessible(true);
		fechada.setBoolean(lista, false);
		esperando.set(lista, new IdentityHashMap<>());
		ModEntidades.GALOS.size(); // carregar a classe já registra todos
		esperando.set(lista, null);
		fechada.setBoolean(lista, true);
	}
}
