package br.galetocraft;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import br.galetocraft.comercio.Pratos;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.vila.Calcamento;
import br.galetocraft.vila.ChaoDoLugar;
import br.galetocraft.vila.PovosDeMentira;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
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
		registrarOsNossos();
	}

	/**
	 * No jogo, o Fabric deixa o mod registrar antes de o Minecraft fechar as listas. Aqui as que o mod usa são abertas e
	 * fechadas de novo; carregar a classe já registra tudo o que é dela.
	 */
	private static void registrarOsNossos() throws ReflectiveOperationException {
		final var listas = List.of(BuiltInRegistries.ENTITY_TYPE, BuiltInRegistries.ITEM, BuiltInRegistries.DATA_COMPONENT_TYPE, BuiltInRegistries.MOB_EFFECT,
				BuiltInRegistries.STRUCTURE_PROCESSOR);
		for (var l : listas)
			fechada(l, false);
		ModEntidades.GALOS.size();
		ModItens.registrar();
		Pratos.registrar();
		PovosDeMentira.registrarPrato();
		Calcamento.registrar();
		ChaoDoLugar.registrar();
		for (var l : listas)
			fechada(l, true);
	}

	private static void fechada(Registry<?> lista, boolean sim) throws ReflectiveOperationException {
		final var fechada = MappedRegistry.class.getDeclaredField("frozen");
		final var esperando = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		fechada.setAccessible(true);
		esperando.setAccessible(true);
		// só as listas de entidades e de itens guardam quem ainda espera o registro
		if (lista == BuiltInRegistries.ENTITY_TYPE || lista == BuiltInRegistries.ITEM)
			esperando.set(lista, sim ? null : new IdentityHashMap<>());
		fechada.setBoolean(lista, sim);
		if (sim)
			prender(lista);
	}

	/** Quem acabou de entrar numa lista só responde pelo nome depois que ela fecha; aqui quem fecha somos nós. */
	private static void prender(Registry<?> lista) throws ReflectiveOperationException {
		final var porValor = MappedRegistry.class.getDeclaredField("byValue");
		final var prende = Holder.Reference.class.getDeclaredMethod("bindValue", Object.class);
		porValor.setAccessible(true);
		prende.setAccessible(true);
		for (var e : ((Map<?, ?>) porValor.get(lista)).entrySet())
			if (!((Holder<?>) e.getValue()).isBound())
				prende.invoke(e.getValue(), e.getKey());
	}
}
