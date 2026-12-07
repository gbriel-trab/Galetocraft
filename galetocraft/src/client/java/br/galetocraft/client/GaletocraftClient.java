package br.galetocraft.client;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.rinha.RedeRinha;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
	/** Categoria "Galetocraft" das teclas (só pode ser registrada uma vez). */
	private static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(GaletocraftMod.id("galetocraft"));

	/** Tecla G: abre a tela da Equipe (os galetos capturados que o jogador carrega). */
	public static final KeyMapping TECLA_EQUIPE = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.galetocraft.equipe", InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORIA));

	/** Tecla H: abre o Galetário (introdução aos elementos e as espécies capturadas). */
	public static final KeyMapping TECLA_GALETARIO = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.galetocraft.galetario", InputConstants.Type.KEYSYM, InputConstants.KEY_H, CATEGORIA));

	/** Tecla R: arremessa o primeiro galeto da equipe no galeto selvagem da mira e abre a Rinha. */
	public static final KeyMapping TECLA_LANCAR = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.galetocraft.lancar", InputConstants.Type.KEYSYM, InputConstants.KEY_R,
			KeyMapping.Category.register(GaletocraftMod.id("rinha"))));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (TECLA_EQUIPE.consumeClick())
				if (mc.player != null && mc.screen == null)
					mc.setScreen(new TelaEquipe());
			while (TECLA_GALETARIO.consumeClick())
				if (mc.player != null && mc.screen == null)
					mc.setScreen(new br.galetocraft.client.tela.TelaGaletario());
			while (TECLA_LANCAR.consumeClick())
				if (mc.player != null && mc.screen == null)
					ClientPlayNetworking.send(new RedeRinha.Lancar());
		});
		// escolha do galeto inicial (primeira entrada ou /galetos inicial)
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.captura.EscolhaInicial.Abrir.TIPO, (pacote, ctx) -> {
			if (!(ctx.client().screen instanceof TelaRinha))
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaInicial());
		});
		// estado da Rinha vindo do servidor: abre, atualiza ou fecha a tela
		ClientPlayNetworking.registerGlobalReceiver(RedeRinha.Estado.TIPO, (pacote, ctx) -> {
			final JsonObject estado = JsonParser.parseString(pacote.json()).getAsJsonObject();
			final var mc = ctx.client();
			if (!estado.get("aberta").getAsBoolean()) {
				if (mc.screen instanceof TelaRinha)
					mc.setScreen(null);
			} else if (mc.screen instanceof TelaRinha tela) {
				tela.atualizar(estado);
			} else {
				mc.setScreen(new TelaRinha(estado));
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> TelaBase.limparModelos());

		// textura da Pena de Captura muda com o nível (items/pena_captura.json)
		net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER
				.put(GaletocraftMod.id("nivel_pena"), NivelPenaProperty.MAP_CODEC);

		EntityRenderers.register(ModEntidades.PIROCOCO, PirococoRenderer::new);
		EntityRenderers.register(ModEntidades.MESTRE, br.galetocraft.client.mestre.MestreRenderer::new);
		EntityRenderers.register(ModEntidades.GALINHA_TORCIDA, GalinhaTorcidaRenderer::new);
		// conversa com um Mestre Elemental: abre a tela de treino
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.mestre.Mestres.Abrir.TIPO, (pacote, ctx) -> {
			if (!(ctx.client().screen instanceof TelaRinha))
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaMestre(pacote.entidade(), pacote.slug(), pacote.classe()));
		});

		for (EntityType<GaloEntity> tipo : ModEntidades.GALOS) {
			final String id = ModEntidades.id(tipo);
			final float sombra = Math.max(0.4f, tipo.getWidth() * 0.8f);
			// cauda comprida (Salambrasa) ou enorme (Cocórak): mais folga para não sumir na borda da tela
			final double folga = switch (id) {
				case "salambrasa" -> 1.4;
				case "cocorak" -> 1.0;
				case "cocorrego" -> 0.9;   // mangas abertas: o modelo tem ~2,5 blocos de largura
				case "esporoco" -> 1.0;    // a flor da cauda pende a quase 1 bloco do centro
				case "cocorion" -> 1.0;    // as penas-lâmina abrem a ~2 blocos de largura
				case "cocorvolt" -> 1.4;   // a asa esticada da briga e o raio do golpe vão a ~2 blocos do centro
				case "axococo" -> 1;
				case "vagalo" -> 1;
				case "taturico" -> 0.7;
				case "espinhoco" -> 1;
				case "morcegalo" -> 1.3;
				case "carangoco" -> 1.1;
				case "libeloco" -> 1.3;
				case "quartzalo" -> 1.1;
				case "faiscoco" -> 0.7;
				case "mariposoco" -> 0.7;
				case "castoroco" -> 0.7;
				default -> 0.7;
			};
			// escala só do desenho, para os modelos feitos no padrão novo (mais unidades que 16 por bloco):
			// o Cocórrego oficial (v25, aprovado em 20/11/2026) tem 64 unidades de altura e fica com 2,75 blocos (44 px)
			final float escala = switch (id) {
				case "cocorrego" -> 44f / 64f;
				// a Esporocó oficial (v12, oficializada em 20/11/2026) tem 46 unidades e fica com 1,75 bloco (28 px)
				case "esporoco" -> 28f / 46f;
				// o Cocórak v80 (aprovado em 23/11/2026) tem 68 unidades até o alto da crista e fica com ~3,7 blocos (escala 56/64)
				case "cocorak" -> 56f / 64f;
				// o Cocórion v80 (aprovado em 27/11/2026): o dono quer NO MÁXIMO 2 blocos de altura no jogo; o ponto mais alto
				// dele em todas as animações chega a 66,5 unidades (parado ~65) → 66,5 u = 2 blocos (32 px)
				case "cocorion" -> 32f / 66.5f;
				// o Cocórvolt v20 (aprovado em 05/12/2026) tem 52,9 u até o alto do chapéu e foi desenhado para 2,6 blocos
				// (densidade 1,25: 20 u por bloco) → 16 px a cada 20 u
				case "cocorvolt" -> 41.6f / 52f;
				// axococo: 30.3 u no modelo = 1.15 blocos (18.4 px)
				case "axococo" -> 18.4f / 30.3f;
				// vagalo: 29.2 u no modelo = 1.2 blocos (19.2 px)
				case "vagalo" -> 19.2f / 29.2f;
				// taturico: 26.1 u no modelo = 1.2 blocos (19.2 px)
				case "taturico" -> 19.2f / 26.1f;
				// espinhoco: 27.4 u no modelo = 1.25 blocos (20 px)
				case "espinhoco" -> 20f / 27.4f;
				// salambrasa: 25.5 u no modelo = 1.1 blocos (17.6 px)
				case "salambrasa" -> 17.6f / 25.5f;
				// morcegalo: 28 u no modelo = 1.25 blocos (20 px)
				case "morcegalo" -> 20f / 28f;
				// carangoco: 33.6 u no modelo = 1.5 blocos (24 px)
				case "carangoco" -> 24f / 33.6f;
				// libeloco: 33.8 u no modelo = 1.5 blocos (24 px)
				case "libeloco" -> 24f / 33.8f;
				// quartzalo: 38 u no modelo = 1.5 blocos (24 px)
				case "quartzalo" -> 24f / 38f;
				// faiscoco: 36.6 u no modelo = 1.55 blocos (24.8 px)
				case "faiscoco" -> 24.8f / 36.6f;
				// mariposoco: 38 u no modelo = 1.65 blocos (26.4 px)
				case "mariposoco" -> 26.4f / 38f;
				// castoroco: 32 u no modelo = 1.34 blocos (21.4 px)
				case "castoroco" -> 21.4f / 32f;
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
