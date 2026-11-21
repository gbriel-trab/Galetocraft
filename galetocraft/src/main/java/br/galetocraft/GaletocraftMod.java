package br.galetocraft;

import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.captura.EventosTreinador;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.world.entity.EntityType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Ponto de entrada do mod (lado comum: servidor e cliente). */
public class GaletocraftMod implements ModInitializer {
	public static final String MOD_ID = "galetocraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String caminho) {
		return Identifier.fromNamespaceAndPath(MOD_ID, caminho);
	}

	@Override
	public void onInitialize() {
		ModEntidades.registrar();
		ModItens.registrar();

		// dados do banco vigente (espécies, golpes, regras) e surgimento natural pelo habitat
		DadosGaletocraft.get();
		final List<EntityType<? extends GaloEntity>> tipos = new ArrayList<>();
		tipos.add(ModEntidades.PIROCOCO);
		tipos.addAll(ModEntidades.GALOS);
		HabitatGaletos.registrar(tipos);

		// Pena de Captura, equipe do treinador e /galetos
		EventosTreinador.registrar();

		// Rinha: arremessar o galeto (tecla R) num selvagem abre o combate por turnos
		GerenciadorRinhas.registrar();
		// Mestres Elementais: surgem pelo habitat e ensinam golpes em treino
		br.galetocraft.mestre.Mestres.registrar();
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(entradas -> entradas.accept(ModItens.PENA_CAPTURA));

		// os ovos dos galos aparecem na aba de ovos geradores do modo criativo
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(entradas -> {
					entradas.accept(ModItens.OVO_PIROCOCO);
					ModItens.OVOS_GALOS.forEach(entradas::accept);
				});

		LOGGER.info("Galetocraft carregado: {} galos prontos!", 1 + ModEntidades.GALOS.size());
	}
}
