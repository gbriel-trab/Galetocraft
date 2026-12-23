package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Escolha do galeto inicial: os 6 iniciais em cartões com o modelo 3D, elemento e o papel na Rinha. Os que ainda
 * não estão no jogo (modelo em aprovação) aparecem como silhueta "Em breve". Clique para escolher, confirme
 * em "Este é o meu!". No terreiro: tábua, faixa de pano e cartões de pergaminho; letra inteira e
 * pouco texto (detalhe ao passar o mouse).
 */
public class TelaInicial extends TelaBase {
	private static final int DOURADO = 0xFFFFC23D, CREME = 0xFFFFF4E0, TAN = 0xFFDCC3A0, APAGADO = 0xFF9A8068;

	private final List<Especie> iniciais = EscolhaInicial.iniciais();
	private int escolhido = -1;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaInicial() {
		super(Textos.t("inicial.tela"));
	}

	/** Para o teste automático. */
	public void escolher(String id) {
		for (int i = 0; i < iniciais.size(); i++)
			if (iniciais.get(i).id().equals(id))
				escolhido = i;
	}

	public void confirmar() {
		if (escolhido < 0 || !EscolhaInicial.disponivel(iniciais.get(escolhido)))
			return;
		ClientPlayNetworking.send(new EscolhaInicial.Escolher(iniciais.get(escolhido).id()));
		// introdução: logo depois do inicial, o Galetário abre na aba Começo (elementos e a troca)
		if (minecraft != null)
			minecraft.setScreen(new TelaGaletario(0));
		else
			onClose();
	}

	/** Papel do galeto na Rinha, pelo maior atributo da ficha. */
	private static String papel(Especie e) {
		Atributo maior = Atributo.ATAQUE_FISICO;
		for (Atributo a : Atributo.values())
			if (e.base(a) > e.base(maior))
				maior = a;
		return Textos.s("inicial.papel." + switch (maior) {
			case ATAQUE_FISICO -> "ataque_fisico";
			case ATAQUE_MAGICO -> "ataque_magico";
			case DEFESA_FISICA, DEFESA_MAGICA -> "defesa";
			case VELOCIDADE -> "agilidade";
			case HP -> "vigor";
		});
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final int w = Math.min(width - 20, 340), h = Math.min(height - 20, 236);
		final int x = (width - w) / 2, y = (height - h) / 2 + 4;
		Terreiro.tabua(g, x, y, w, h, false);
		Terreiro.faixaTitulo(g, font, x + w / 2, y - 7, Textos.s("inicial.titulo"), Terreiro.PANO_VERMELHO);

		// 6 cartões de pergaminho (3 × 2)
		final int esp = 6, cw = (w - 24 - 2 * esp) / 3, ch = (h - 14 - 30 - esp) / 2;
		Especie sob = null;
		for (int i = 0; i < iniciais.size(); i++) {
			final Especie e = iniciais.get(i);
			final boolean pronto = EscolhaInicial.disponivel(e);
			final int cx = x + 12 + (i % 3) * (cw + esp), cy0 = y + 14 + (i / 3) * (ch + esp);
			final boolean s = mx >= cx && mx < cx + cw && my >= cy0 && my < cy0 + ch;
			final boolean sel = i == escolhido;
			if (s)
				sob = e;
			if (!pronto) {
				// ainda não está no jogo: madeira rebaixada com a silhueta
				g.fill(cx, cy0, cx + cw, cy0 + ch, 0x60140A04);
				g.renderOutline(cx, cy0, cw, ch, 0x60000000);
				final int lado = Math.min(cw - 30, ch - 36);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						cx + (cw - lado) / 2, cy0 + 6, lado, lado, 0x50FFE8C8);
				final String nome = e.nome();
				g.drawString(font, nome, cx + (cw - font.width(nome)) / 2, cy0 + ch - 25, APAGADO, false);
				final String breve = Textos.s("inicial.em_breve");
				g.drawString(font, breve, cx + (cw - font.width(breve)) / 2, cy0 + ch - 13, 0x80E0C8A0, false);
				continue;
			}
			final int cy = (s || sel) ? cy0 - 2 : cy0;
			g.fill(cx + 2, cy + 3, cx + cw + 2, cy + ch + 3, 0x60000000);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), cx, cy, cw, ch);
			if (sel) {
				g.renderOutline(cx - 1, cy - 1, cw + 2, ch + 2, DOURADO);
				g.renderOutline(cx - 2, cy - 2, cw + 4, ch + 4, 0x80FFC23D);
			} else if (s)
				g.renderOutline(cx - 1, cy - 1, cw + 2, ch + 2, 0xC0FFE8C8);
			modelo(g, e.id(), cx + 4, cy + 5, cx + cw - 4, cy + ch - 27, mx, my);
			// elemento no canto
			final Elemento el = e.elementos().isEmpty() ? null : e.elementos().get(0);
			final String spr = LivroAntigo.spriteElemento(el);
			if (spr != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(spr), cx + 4, cy + 4, 12, 12);
			// selo de cera quando escolhido
			if (sel)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("selo"), cx + cw - 20, cy + 3, 16, 16);
			// nome e papel a tinta, em letra inteira
			final String nome = LivroAntigo.caber(font, e.nome(), cw - 6);
			g.drawString(font, nome, cx + (cw - font.width(nome)) / 2, cy + ch - 24, el == null ? LivroAntigo.TINTA : LivroAntigo.tinta(el), false);
			final String pap = LivroAntigo.caber(font, papel(e), cw - 6);
			g.drawString(font, pap, cx + (cw - font.width(pap)) / 2, cy + ch - 13, LivroAntigo.TINTA_SUAVE, false);
			final int k = i;
			areas.add(new Area(cx, cy0 - 2, cw, ch + 2, () -> escolhido = k));
		}

		// rodapé: o escolhido e a placa de confirmar
		final int by = y + h - 26;
		if (escolhido >= 0) {
			final Especie e = iniciais.get(escolhido);
			final String ok = Textos.s("inicial.confirmar");
			final int bw = font.width(ok) + 28, bx = x + w - bw - 12;
			final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + 18;
			Terreiro.placa(g, bx, by, bw, 18, s, true);
			g.renderOutline(bx, by, bw, 18, s ? 0xFFFFE08A : DOURADO);
			g.drawString(font, ok, bx + (bw - font.width(ok)) / 2, by + 5, s ? 0xFFFFF4C0 : DOURADO, true);
			areas.add(new Area(bx, by, bw, 18, this::confirmar));
			g.drawString(font, Textos.s("inicial.escolhido", e.nome(), EscolhaInicial.NIVEL_INICIAL), x + 14, by + 5, CREME, true);
		} else {
			g.drawString(font, Textos.s("inicial.clique"), x + 14, by + 5, TAN, true);
		}

		// dica ao passar o mouse: elemento, raridade e passiva
		if (sob != null) {
			final Textos.Lingua lingua = Textos.Lingua.daTela();
			final List<FormattedCharSequence> l = new ArrayList<>();
			final Elemento el = sob.elementos().isEmpty() ? null : sob.elementos().get(0);
			l.addAll(font.split(Component.literal(sob.codigo() + " " + sob.nome()).withColor(el == null ? 0xFFF4E0 : el.cor), 200));
			l.addAll(font.split(Component.literal(fatos(el == null ? "" : el.nome(lingua), Nomes.raridade(lingua, sob.raridade()))).withColor(0xDCC3A0), 200));
			if (!EscolhaInicial.disponivel(sob))
				l.addAll(font.split(Textos.t("inicial.em_breve.dica"), 200));
			else if (sob.passiva() != null) {
				l.addAll(font.split(Component.literal("◆ " + sob.passiva(lingua)).withColor(0xFFD54A), 200));
				if (sob.passivaDescricao() != null)
					l.addAll(font.split(Component.literal(sob.passivaDescricao(lingua)), 200));
			}
			g.setTooltipForNextFrame(font, l, mx, my, Terreiro.DICA);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			final Area a = areas.get(i);
			if (evento.x() >= a.x() && evento.x() < a.x() + a.w() && evento.y() >= a.y() && evento.y() < a.y() + a.h()) {
				a.acao().run();
				return true;
			}
		}
		return super.mouseClicked(evento, duplo);
	}
}
