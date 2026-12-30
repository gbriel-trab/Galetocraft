package br.galetocraft.client.tela;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * O que se pode fazer agora com o escolhido, do mesmo jeito em toda tela: o desenho, o nome curto, a tecla que faz o mesmo sem abrir nada e
 * a frase que explica.
 */
final class Acoes {
	static final int DESENHO = 16;

	/** @param pode false = o botão aparece apagado, e a frase diz por quê */
	record Acao(String id, String nome, @Nullable KeyMapping tecla, boolean pode, Component dica, Runnable faz) {
		void desenho(GuiGraphics g, int x, int y) {
			Acoes.desenho(g, this.id, x, y, this.pode ? -1 : 0x70FFFFFF);
		}
	}

	private Acoes() {}

	static void desenho(GuiGraphics g, String nome, int x, int y, int cor) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "acao/" + nome), x, y, DESENHO, DESENHO, cor);
	}

	private static Acao acao(String id, @Nullable KeyMapping tecla, boolean pode, Runnable faz) {
		return new Acao(id, Textos.s("acao." + id), tecla, pode, Textos.t("acao." + id + (pode ? ".dica" : ".nao")), faz);
	}

	/** O que a tela faz no mundo só se vê com ela fechada. */
	private static Runnable noMundo(Runnable faz) {
		return () -> {
			Minecraft.getInstance().setScreen(null);
			faz.run();
		};
	}

	/** Ele está fora do Bando agora, no chão, no braço ou levando a pessoa? */
	static boolean fora(LocalPlayer eu, Guardado g) {
		final Guardado la = Ajuda.fora(eu);
		return la != null && la.id().equals(g.id());
	}

	private static boolean noBraco(LocalPlayer eu, Guardado g) {
		final Colo c = Colo.de(eu);
		return c != null && c.galeto().equals(g.id());
	}

	/** O que a tecla de lançar faz: chama para a Rinha o indomado da mira, solta o escolhido ou o guarda. */
	static Acao lancar(LocalPlayer eu, Guardado g) {
		final boolean andando = fora(eu, g) && !noBraco(eu, g) && !BotaoLevar.montado(eu, g);
		final String id = NivelNaMira.antesDaTela() != null ? "rinha" : andando ? "guardar" : "soltar";
		return acao(id, GaletocraftClient.TECLA_LANCAR, true, noMundo(() -> ClientPlayNetworking.send(new RedeRinha.Lancar())));
	}

	/** O que a tecla de levar faz: no braço os pequenos, na sela os grandes; e de volta. */
	static Acao levar(LocalPlayer eu, Guardado g) {
		final String id = noBraco(eu, g) ? "guardar" : BotaoLevar.montado(eu, g) ? "descer" : ColoFichas.sela(g.especie()) != null ? "montar" : "levar";
		return acao(id, GaletocraftClient.TECLA_LEVAR, true, noMundo(() -> ClientPlayNetworking.send(new ColoEMontaria.Pedido(Optional.of(g.id())))));
	}

	/** O serviço que está na mira. O nome é o do trabalho. */
	static Acao ajudar(Ajuda.@Nullable Servico s) {
		final Acao a = acao("ajudar", Ajuda.TECLA, s != null, noMundo(() -> {
			if (s != null)
				Ajuda.pedir(s);
		}));
		return s == null ? a : new Acao(a.id, s.talento().nome().getString(), a.tecla, true, a.dica, a.faz);
	}

	static Acao de(String id, @Nullable KeyMapping tecla, Runnable faz) {
		return acao(id, tecla, true, faz);
	}
}
