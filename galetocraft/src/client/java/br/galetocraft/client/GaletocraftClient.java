package br.galetocraft.client;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.SincroniaEquipe;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.desafio.CopaBlock;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.desafio.EspantalhoBlock;
import br.galetocraft.desafio.TacaBlock;
import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.rinha.RedeRinha;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import br.galetocraft.entidade.GaloEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.KeyMapping;
import br.galetocraft.registro.ModEntidades;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.gui.screens.MenuScreens;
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

	/** Tecla R: num toque, solta ou guarda o escolhido, ou o lança na Rinha contra o indomado da mira; segurada, abre a roda de ações. Quem a lê é {@link br.galetocraft.client.tela.Escolhendo}. */
	public static final KeyMapping TECLA_LANCAR = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.galetocraft.lancar", InputConstants.Type.KEYSYM, InputConstants.KEY_R, CATEGORIA));

	/** Tecla V: leva o escolhido no braço, ou monta nele; de novo, ele volta para o bando. */
	public static final KeyMapping TECLA_LEVAR = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.galetocraft.levar", InputConstants.Type.KEYSYM, InputConstants.KEY_V, CATEGORIA));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (TECLA_EQUIPE.consumeClick())
				if (mc.player != null && mc.screen == null)
					mc.setScreen(new TelaEquipe());
			while (TECLA_GALETARIO.consumeClick())
				if (mc.player != null && mc.screen == null)
					mc.setScreen(new br.galetocraft.client.tela.TelaGaletario());
			while (TECLA_LEVAR.consumeClick())
				if (mc.player != null && mc.screen == null)
					ClientPlayNetworking.send(new br.galetocraft.casa.ColoEMontaria.Pedido(java.util.Optional.empty()));
		});
		// escolha do galeto inicial (primeira entrada ou /galetos inicial)
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.captura.EscolhaInicial.Abrir.TIPO, (pacote, ctx) -> {
			if (!(ctx.client().screen instanceof TelaRinha))
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaInicial());
		});
		// estado da Rinha vindo do servidor: abre, atualiza ou fecha a tela
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.jogador.AjustesDoMundo.Estado.TIPO, (pacote, ctx) -> br.galetocraft.jogador.AjustesDoMundo.chegou(pacote));
		ClientPlayNetworking.registerGlobalReceiver(RedeRinha.Estado.TIPO, (pacote, ctx) -> {
			final JsonObject estado = JsonParser.parseString(pacote.json()).getAsJsonObject();
			final var mc = ctx.client();
			br.galetocraft.client.banda.Bandinha.ouvir(estado);
			if (!estado.get("aberta").getAsBoolean()) {
				if (mc.screen instanceof TelaRinha)
					mc.setScreen(null);
			} else if (mc.screen instanceof TelaRinha tela) {
				tela.atualizar(estado);
			} else {
				mc.setScreen(new TelaRinha(estado));
			}
		});
		AoSair.registrar(() -> TelaBase.limparModelos());

		// textura da Pena de Captura muda com o nível (items/pena_captura.json)
		net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER
				.put(GaletocraftMod.id("nivel_pena"), NivelPenaProperty.MAP_CODEC);

		br.galetocraft.client.mestre.MestreRenderer.registrarCorpos();
		EntityRenderers.register(ModEntidades.MESTRE, br.galetocraft.client.mestre.MestreRenderer::new);
		EntityRenderers.register(ModEntidades.GALINHA_TORCIDA, GalinhaTorcidaRenderer::new);
		// conversa com um Mestre Elemental: abre a tela de treino
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.mestre.Mestres.Abrir.TIPO, (pacote, ctx) -> {
			if (!(ctx.client().screen instanceof TelaRinha))
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaMestre(pacote));
		});

		// o bloco da Caixa: é o único jeito de abrir a tela dela
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.captura.Caixas.Abrir.TIPO, (pacote, ctx) -> {
			if (!(ctx.client().screen instanceof TelaRinha))
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaCaixa(null));
		});

		// a Pena na tela mostra o nível de quem está jogando neste computador
		br.galetocraft.captura.PenaCapturaItem.quemOlha = () -> net.minecraft.client.Minecraft.getInstance().player;

		// Cada parte do jogo registra o que é dela (desenhos, telas, pacotes, sons). A ordem não importa.
		// ---- mundo: visitas, cantos e vozes ----
		br.galetocraft.client.mundo.PenasDouradas.registrar();
		br.galetocraft.client.mundo.LuzDaRinha.registrar();
		br.galetocraft.client.mundo.Cantoria.registrar();
		br.galetocraft.client.mundo.GaloDoTelhadoRenderer.registrar();

		// ---- mato: o nível de quem está na mira e o momento da captura ----
		NivelNaMira.registrar();
		BotaoDaAba.registrar();
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, br.galetocraft.mato.NinhoDoMatoBlock.BLOCO, br.galetocraft.mato.Milho.PE);
		br.galetocraft.client.captura.FeixeDaPena.registrar();
		br.galetocraft.client.captura.MatoNaTela.registrar();

		// ---- depois da Rinha: rival, nome de guerra, XP do Bando ----
		br.galetocraft.client.golpe.Soltas.registrar();
		br.galetocraft.client.golpe.EfeitosDosGolpes.registrar();
		br.galetocraft.client.golpe.ItemNoAr.registrar();
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.captura.NomeDeGuerra.Gritou.TIPO,
				(pacote, ctx) -> br.galetocraft.client.tela.TelaNome.ouvir(pacote));
		ClientTickEvents.END_CLIENT_TICK.register(br.galetocraft.client.tela.Sossego::tique);
		ClientTickEvents.END_CLIENT_TICK.register(br.galetocraft.client.tela.TelaNome::esperar);
		br.galetocraft.client.tela.AvisoDaCartela.registrar();
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.ninho.Familias.Oferecer.TIPO, (pacote, ctx) -> br.galetocraft.client.tela.TelaFamilia.ouvir(ctx.client(), pacote));
		ClientTickEvents.END_CLIENT_TICK.register(br.galetocraft.client.tela.TelaFamilia::esperar);
		AoSair.registrar(() -> br.galetocraft.client.tela.TelaFamilia.ouvir(net.minecraft.client.Minecraft.getInstance(), null));
		AoSair.registrar(() -> br.galetocraft.client.tela.TelaNome.ouvir(null));
		br.galetocraft.client.tela.EvolucaoNaTela.registrar();
		br.galetocraft.client.tela.EncantadoNaTela.registrar();
		br.galetocraft.client.tela.FichaNaTela.registrar();

		// ---- Mestres: fogueira e galista de passagem ----
		br.galetocraft.mestre.MestreEntity.fumaca = br.galetocraft.client.mestre.Fumaca::soltar;
		br.galetocraft.client.galista.GalistaRenderer.registrarCorpos();
		EntityRenderers.register(br.galetocraft.galista.Galistas.TIPO, br.galetocraft.client.galista.GalistaRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.galista.Galistas.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(br.galetocraft.client.tela.TelaConversa.galista(pacote.entidade(), pacote.galetos()));
		});

		// ---- chefes: a placa de um Dono do Pedaço ----
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.chefe.Donos.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null && br.galetocraft.chefe.DonosRegras.N.dono(pacote.quem()) != null)
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaDono(pacote));
		});
		// e a casa que não estava ali ontem, vencida: ela quer saber para onde vai
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.chefe.CasaDaMata.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaCasa(pacote));
		});
		br.galetocraft.client.tela.TelaRuina.registrar();
		br.galetocraft.client.tela.TelaDeTodos.registrar();
		br.galetocraft.registro.EnfeitesDoDia.todos().forEach(b -> BlockRenderLayerMap.putBlock(b, ChunkSectionLayer.CUTOUT));
		// o velho do Fim, o céu dele e o que ele dá
		br.galetocraft.client.chefe.VelhoRenderer.registrarCorpo();
		EntityRenderers.<br.galetocraft.vila.PovoEntity>register(br.galetocraft.chefe.VelhoEntity.TIPO, br.galetocraft.client.chefe.VelhoRenderer::new);
		br.galetocraft.client.chefe.CeuDoVelho.registrar();
		br.galetocraft.client.tela.TelaVelho.registrar();
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, br.galetocraft.registro.EnfeitesDoVelho.RODA, br.galetocraft.registro.EnfeitesDoVelho.MANTO);

		// ---- Bando: bandos prontos e a Pena que renasce ----
		ClientPlayNetworking.registerGlobalReceiver(SincroniaEquipe.Pacote.TIPO, (pacote, ctx) -> SincroniaEquipe.receber(ctx.player(), pacote));

		// ---- casa: poleiro, colo e montaria ----
		BlockRenderLayerMap.putBlock(PoleiroBlock.POLEIRO, ChunkSectionLayer.CUTOUT);
		BlockRenderLayerMap.putBlock(br.galetocraft.casa.RedeBlock.REDE, ChunkSectionLayer.CUTOUT);
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.casa.Moradores.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaPoleiro(pacote));
		});
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.casa.Moradores.Ficha.TIPO, (pacote, ctx) -> {
			final var galeto = ctx.player().getAttachedOrElse(br.galetocraft.captura.EquipeTreinador.TIPO, br.galetocraft.captura.EquipeTreinador.VAZIA).achar(pacote.galeto());
			if (ctx.client().screen == null && galeto != null)
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaGaleto(null, galeto));
		});
		br.galetocraft.client.casa.GaletoNoColo.registrar();
		br.galetocraft.client.ninho.NinhoRenderer.registrar();

		// ---- os recantos: a cor das penas do marco, o ar em volta e a tela ----
		BlockRenderLayerMap.putBlock(br.galetocraft.regiao.MarcoBlock.MARCO, ChunkSectionLayer.CUTOUT);
		ColorProviderRegistry.BLOCK.register((estado, mundo, onde, qual) -> mundo != null && onde != null && mundo.getBlockEntityRenderData(onde) instanceof Integer cor ? 0xFF000000 | cor : 0xFFF4F1EA,
				br.galetocraft.regiao.MarcoBlock.MARCO);
		br.galetocraft.client.golpe.ArDoRecanto.registrar();
		br.galetocraft.client.tela.TelaMarco.registrar();

		// ---- a base: postos ----
		br.galetocraft.trabalho.base.PostosDaBase.todos().forEach(b -> BlockRenderLayerMap.putBlock(b, ChunkSectionLayer.CUTOUT));
		MenuScreens.register(br.galetocraft.trabalho.base.PostoMenu.tipo(), br.galetocraft.client.tela.TelaPosto::new);
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.trabalho.base.BaseNaTela.Estado.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen instanceof br.galetocraft.client.tela.TelaTurma tela)
				tela.receber(pacote);
		});
		br.galetocraft.client.casa.BaseNoMundo.registrar();
		br.galetocraft.client.obra.ObraNoCliente.registrar();
		br.galetocraft.client.trabalho.PecaNascendo.registrar();

		// ---- desafios: cadeira, Noite dos Mestres, escada e espantalho ----
		br.galetocraft.client.tela.TelaEstandarte.ouvir();
		EntityRenderers.register(br.galetocraft.mestre.AssentoEntity.TIPO, net.minecraft.client.renderer.entity.NoopRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.mestre.Cadeiras.Abrir.TIPO, (pacote, ctx) -> {
			if (!(ctx.client().screen instanceof TelaRinha))
				ctx.client().setScreen(new br.galetocraft.client.tela.TelaCadeira(pacote));
		});
		CadeiraBlock.cadeiras().values().forEach(b -> BlockRenderLayerMap.putBlock(b, ChunkSectionLayer.CUTOUT));
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, EscadaBlock.ESCADA, EspantalhoBlock.ESPANTALHO, CopaBlock.COPA, TacaBlock.TACA);
		br.galetocraft.client.mestre.NoiteNoTerreiro.registrar();
		ClientTickEvents.END_CLIENT_TICK.register(br.galetocraft.client.tela.TelaNoite::mostrar);
		br.galetocraft.client.tela.TelaFolha.registrar();
		br.galetocraft.client.tela.TelaGaletario.registrar();
		br.galetocraft.client.evento.TrioNaTela.registrar();
		br.galetocraft.client.tela.TelaBalanca.registrar();
		BlockRenderLayerMap.putBlock(br.galetocraft.balanca.BalancaBlock.BALANCA, ChunkSectionLayer.CUTOUT);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(br.galetocraft.balanca.BalancaMemoria.TIPO, br.galetocraft.client.balanca.BalancaRenderer::new);
		br.galetocraft.client.corrida.PorteiraRenderer.registrarModelo();
		BlockRenderLayerMap.putBlock(br.galetocraft.corrida.PorteiraBlock.PORTEIRA, ChunkSectionLayer.CUTOUT);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(br.galetocraft.corrida.PorteiraMemoria.TIPO, br.galetocraft.client.corrida.PorteiraRenderer::new);
		br.galetocraft.client.corrida.CorridaNaTela.registrar();
		br.galetocraft.client.rasgado.Rasgados.registrar();
		br.galetocraft.client.tela.TelaPista.registrar();
		br.galetocraft.client.foto.Fotos.registrar();
		br.galetocraft.client.foto.Visor.registrar();
		br.galetocraft.client.tela.TelaRetratista.registrar();
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, br.galetocraft.foto.PanoBlock.PANO, br.galetocraft.foto.MaquinaBlock.MAQUINA);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(br.galetocraft.foto.PanoMemoria.TIPO, br.galetocraft.client.foto.PanoRenderer::new);
		br.galetocraft.client.tela.TelaCanto.registrar();
		BlockRenderLayerMap.putBlock(br.galetocraft.evento.PalcoBlock.PALCO, ChunkSectionLayer.CUTOUT);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(br.galetocraft.evento.PalcoMemoria.TIPO, br.galetocraft.client.evento.PalcoRenderer::new);
		EntityRenderers.register(br.galetocraft.mestre.NoiteRoda.TIPO, br.galetocraft.client.mestre.NoiteRodaRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(br.galetocraft.mestre.NoiteDosMestres.Escolher.TIPO, (pacote, ctx) -> {
			br.galetocraft.client.tela.TelaNoite.chamar(pacote);
		});
		br.galetocraft.client.desafio.Desafios.registrar();

		// ---- festa: estreia, bandinha e arquibancada ----
		br.galetocraft.client.banda.Bandinha.registrar();
		br.galetocraft.client.tela.TelaConvite.registrar();
		br.galetocraft.client.tela.VistaDoFeno.registrar();

		// ---- laços: compadres, de volta ao mato e troca ----
		br.galetocraft.client.lacos.LacosCliente.registrar();

		// ---- itens: agrados do Bando ----
		br.galetocraft.client.itens.ItensCliente.registrar();

		// ---- gente: comércio e vilas ----
		br.galetocraft.client.comercio.ComercioCliente.registrar();
		br.galetocraft.client.vila.VilasCliente.registrar();

		// ---- mapa ----
		br.galetocraft.client.mapa.Mapa.registrar();

		// ---- trabalho: o companheiro e a tecla da ajuda ----
		br.galetocraft.client.trabalho.Ajuda.registrar();
		br.galetocraft.client.tela.GuiaNaTela.registrar();
		br.galetocraft.client.tela.TimeNaTela.registrar();
		br.galetocraft.client.tela.PularFesta.registrar();
		br.galetocraft.client.tela.Escolhendo.registrar();

		// o tamanho no jogo é a altura da caixa da espécie (ModEntidades): o GaloRenderer mede o modelo e escala
		for (EntityType<GaloEntity> tipo : ModEntidades.GALOS) {
			final String id = ModEntidades.id(tipo);
			final float sombra = Math.max(0.4f, tipo.getWidth() * 0.8f);

			EntityRenderers.register(tipo, contexto -> new GaloRenderer<>(contexto, id, ModEntidades.alturaDoDesenho(tipo), sombra));
		}
	}
}
