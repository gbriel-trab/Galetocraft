package br.galetocraft;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import br.galetocraft.comercio.Pratos;
import br.galetocraft.corrida.PorteiraBlock;
import br.galetocraft.mato.Milho;
import br.galetocraft.mato.NinhoDoMatoBlock;
import br.galetocraft.ninho.Anilha;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.vila.BarroPintado;
import br.galetocraft.vila.Calcamento;
import br.galetocraft.vila.ChaoDoLugar;
import br.galetocraft.vila.PovosDeMentira;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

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
				BuiltInRegistries.STRUCTURE_PROCESSOR, BuiltInRegistries.STRUCTURE_PIECE, BuiltInRegistries.STRUCTURE_TYPE, BuiltInRegistries.BLOCK);
		for (var l : listas)
			fechada(l, false);
		ModEntidades.GALOS.size();
		ModItens.registrar();
		Pratos.registrar();
		PovosDeMentira.registrarPrato();
		Calcamento.registrar();
		ChaoDoLugar.registrar();
		BarroPintado.registrar();
		inteiro(BarroPintado.BARRO);
		PorteiraBlock.registrar();
		Milho.ESPIGA.asItem(); // o milho e o ninho nascem com a classe deles; os arquivos de mundo falam do ninho
		NinhoDoMatoBlock.BLOCO.asItem();
		Anilha.OURO.item.asItem();
		OvoItem.ITEM.asItem();
		Class.forName("br.galetocraft.terra.Tipos"); // os tipos das construções soltas e das terras
		for (var l : listas)
			fechada(l, true);
	}

	/** De bloco, só o que é parede: nele se encosta escada, porta e prateleira, e sem ele a casa pintada pareceria oca. */
	private static void inteiro(Block bloco) {
		bloco.getStateDefinition().getPossibleStates().forEach(e -> {
			Block.BLOCK_STATE_REGISTRY.add(e);
			e.initCache();
		});
		final Item item = BuiltInRegistries.ITEM.getValue(BuiltInRegistries.BLOCK.getKey(bloco));
		((BlockItem) item).registerBlocks(Item.BY_BLOCK, item);
	}

	private static void fechada(Registry<?> lista, boolean sim) throws ReflectiveOperationException {
		final var fechada = MappedRegistry.class.getDeclaredField("frozen");
		final var esperando = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		fechada.setAccessible(true);
		esperando.setAccessible(true);
		// só as listas de entidades, de itens e de blocos guardam quem ainda espera o registro
		if (lista == BuiltInRegistries.ENTITY_TYPE || lista == BuiltInRegistries.ITEM || lista == BuiltInRegistries.BLOCK)
			esperando.set(lista, sim ? null : new IdentityHashMap<>());
		fechada.setBoolean(lista, sim);
		if (sim)
			prender(lista);
	}

	/** Quem acabou de entrar numa lista só responde pelo nome depois que ela fecha; aqui quem fecha somos nós. */
	private static void prender(Registry<?> lista) throws ReflectiveOperationException {
		final var porValor = MappedRegistry.class.getDeclaredField("byValue");
		final var prende = Holder.Reference.class.getDeclaredMethod("bindValue", Object.class);
		final var etiquetas = Holder.Reference.class.getDeclaredField("tags");
		porValor.setAccessible(true);
		prende.setAccessible(true);
		etiquetas.setAccessible(true);
		for (var e : ((Map<?, ?>) porValor.get(lista)).entrySet()) {
			if (!((Holder<?>) e.getValue()).isBound())
				prende.invoke(e.getValue(), e.getKey());
			if (etiquetas.get(e.getValue()) == null)
				etiquetas.set(e.getValue(), Set.of());
		}
	}
}
