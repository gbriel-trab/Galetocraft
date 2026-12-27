package br.galetocraft.client.tela;

import java.util.List;
import java.util.Optional;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** A placa que leva um galeto do Bando pelo mundo: no braço, se ele é dos pequenos, ou de montaria (cartão 9). */
final class BotaoLevar {
	static final int LADO = 16;
	private static final int ICONE = 12;

	private BotaoLevar() {}

	/** O que o botão deste galeto faz agora: "levar", "montar" ou "guardar" (null = ele não é do Bando). */
	private static String acao(EquipeTreinador.Guardado g) {
		final LocalPlayer p = Minecraft.getInstance().player;
		if (p == null || p.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().stream().noneMatch(e -> e.id().equals(g.id())))
			return null;
		final Colo c = Colo.de(p);
		if (c != null && c.galeto().equals(g.id()))
			return "guardar";
		if (ColoFichas.sela(g.especie()) == null)
			return "levar";
		// quem está sendo montado é sempre o primeiro do Bando
		final boolean nele = p.getVehicle() instanceof GaloEntity m && m.especie().equals(g.especie())
				&& p.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().getFirst().id().equals(g.id());
		return nele ? "guardar" : "montar";
	}

	/** Largura da placa com o nome escrito (0 = este galeto não tem o botão). */
	static int largura(Font font, EquipeTreinador.Guardado g) {
		final String acao = acao(g);
		return acao == null ? 0 : ICONE + 12 + font.width(Textos.s("colo." + acao));
	}

	/** Desenha a placa, só com o ícone (w = {@link #LADO}) ou com o nome ao lado. Devolve se ela está acesa. */
	static boolean desenhar(GuiGraphics g, Font font, Areas toque, String nome, EquipeTreinador.Guardado gd, int x, int y, int w, int mx, int my,
			List<FormattedCharSequence> dica) {
		final String acao = acao(gd);
		if (acao == null)
			return false;
		final boolean sobre = toque.por(nome, x, y, w, LADO, mx, my, () -> apertar(gd));
		Terreiro.placa(g, x, y, w, LADO, sobre, true);
		final String icone = acao.equals("levar") ? "braco" : acao.equals("montar") ? "montar" : "voltar";
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "colo/" + icone), x + 2, y + 2, ICONE, ICONE);
		if (w > LADO)
			g.drawString(font, Textos.s("colo." + acao), x + ICONE + 6, y + 4, sobre ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		if (sobre) {
			if (w == LADO)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("colo." + acao)));
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("colo." + acao + ".dica", GaletocraftClient.TECLA_LEVAR.getTranslatedKeyMessage())));
		}
		return sobre;
	}

	/** Pede ao servidor e fecha a tela: o galeto aparece no mundo. */
	private static void apertar(EquipeTreinador.Guardado g) {
		ClientPlayNetworking.send(new ColoEMontaria.Pedido(Optional.of(g.id())));
		Minecraft.getInstance().setScreen(null);
	}
}
