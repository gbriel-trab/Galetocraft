package br.galetocraft.client;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.entidade.GaloEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import br.galetocraft.registro.ModEntidades;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;

/** Ponto de entrada do lado do cliente: registra como as criaturas são desenhadas. */
public class GaletocraftClient implements ClientModInitializer {
	/** Tecla G: abre a tela da Equipe (os galetos capturados que o jogador carrega). */
	public static final KeyMapping TECLA_EQUIPE = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.galetocraft.equipe", InputConstants.Type.KEYSYM, InputConstants.KEY_G,
			KeyMapping.Category.register(GaletocraftMod.id("galetocraft"))));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (TECLA_EQUIPE.consumeClick())
				if (mc.player != null && mc.screen == null)
					mc.setScreen(new TelaEquipe());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> TelaBase.limparModelos());

		EntityRenderers.register(ModEntidades.PIROCOCO, PirococoRenderer::new);

		for (EntityType<GaloEntity> tipo : ModEntidades.GALOS) {
			final String id = ModEntidades.id(tipo);
			final float sombra = Math.max(0.4f, tipo.getWidth() * 0.8f);
			// cauda comprida (Salambrasa) ou enorme (Cocórak): mais folga para não sumir na borda da tela
			final double folga = switch (id) {
				case "salambrasa" -> 1.4;
				case "cocorak" -> 1.0;
				case "cocorrego" -> 0.9;   // mangas abertas: o modelo tem ~2,5 blocos de largura
				case "esporoco" -> 1.0;    // a flor da cauda pende a quase 1 bloco do centro
				default -> 0.7;
			};
			// escala só do desenho, para os modelos feitos no padrão novo (mais unidades que 16 por bloco):
			// o Cocórrego oficial (v25, aprovado em 20/11/2026) tem 64 unidades de altura e fica com 2,75 blocos (44 px)
			final float escala = switch (id) {
				case "cocorrego" -> 44f / 64f;
				// a Esporocó oficial (v12, oficializada em 20/11/2026) tem 46 unidades e fica com 1,75 bloco (28 px)
				case "esporoco" -> 28f / 46f;
				default -> 1f;
			};

			EntityRenderers.register(tipo, contexto -> {
				final GaloRenderer<GaloEntity> desenho = new GaloRenderer<>(contexto, id, sombra, folga);

				if (escala != 1f)
					desenho.withScale(escala);

				return desenho;
			});
		}
	}
}
