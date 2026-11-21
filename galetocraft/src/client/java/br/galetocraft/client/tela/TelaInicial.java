package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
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
 * em "Este é o meu!". Paleta Terreiro, pouco texto (detalhe ao passar o mouse).
 */
public class TelaInicial extends TelaBase {
	private static final int FUNDO = 0xF52B1B13, CARTAO = 0xF03A2518, CARTAO_SOBRE = 0xF0563721, DOURADO = 0xFFFFC23D,
			CREME = 0xFFFFF4E0, TAN = 0xFFDCC3A0, APAGADO = 0xFF85705C;

	private final List<Especie> iniciais = EscolhaInicial.iniciais();
	private int escolhido = -1;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaInicial() {
		super(Component.literal("Escolha seu inicial"));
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
		return switch (maior) {
			case ATAQUE_FISICO -> "Ataque físico";
			case ATAQUE_MAGICO -> "Ataque mágico";
			case DEFESA_FISICA, DEFESA_MAGICA -> "Resistente";
			case VELOCIDADE -> "Veloz";
			case HP -> "Muita vida";
		};
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final int w = Math.min(width - 20, 330), h = Math.min(height - 16, 232);
		final int x = (width - w) / 2, y = (height - h) / 2;
		painel(g, x, y, w, h);

		// título
		g.fill(x + 6, y + 6, x + w - 6, y + 24, 0xE07A5410);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 10, y + 7, 16, 16);
		g.drawString(font, "Escolha seu primeiro galeto!", x + 30, y + 11, 0xFFFFF0C0, true);

		// 6 cartões (3 × 2)
		final int esp = 5, cw = (w - 16 - 2 * esp) / 3, ch = (h - 24 - 6 - 30 - esp) / 2;
		Especie sob = null;
		for (int i = 0; i < iniciais.size(); i++) {
			final Especie e = iniciais.get(i);
			final boolean pronto = EscolhaInicial.disponivel(e);
			final int cx = x + 8 + (i % 3) * (cw + esp), cy = y + 30 + (i / 3) * (ch + esp);
			final boolean s = mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;
			final boolean sel = i == escolhido;
			final Elemento el = e.elementos().isEmpty() ? null : e.elementos().get(0);
			final int corEl = el == null ? DOURADO : 0xFF000000 | el.cor;
			g.fill(cx, cy, cx + cw, cy + ch, sel ? 0xF06A4A1A : s && pronto ? CARTAO_SOBRE : CARTAO);
			g.renderOutline(cx, cy, cw, ch, sel ? DOURADO : s && pronto ? corEl : 0x40FFEBCC);
			g.fill(cx + 1, cy + 1, cx + cw - 1, cy + 3, pronto ? corEl : APAGADO);
			if (pronto) {
				modelo(g, e.id(), cx + 4, cy + 5, cx + cw - 4, cy + ch - 26, mx, my);
			} else {
				final int lado = Math.min(cw - 20, ch - 34);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						cx + (cw - lado) / 2, cy + 6, lado, lado, 0xFF5A3A22);
				final String breve = "Em breve";
				g.fill(cx + (cw - font.width(breve)) / 2 - 3, cy + ch / 2 - 12, cx + (cw + font.width(breve)) / 2 + 3, cy + ch / 2 - 2, 0xC0140A05);
				g.drawString(font, breve, cx + (cw - font.width(breve)) / 2, cy + ch / 2 - 11, TAN, false);
			}
			// nome e etiquetas
			final String nome = e.nome();
			g.drawString(font, nome, cx + (cw - font.width(nome)) / 2, cy + ch - 23, pronto ? CREME : APAGADO, true);
			final String elTxt = el == null ? "" : el.nome;
			final String pap = papel(e);
			final float esc = 0.65f;
			final int wEl = (int) (font.width(elTxt) * esc) + 6, wPap = (int) (font.width(pap) * esc) + 6;
			int ex = cx + (cw - wEl - wPap - 3) / 2;
			etiquetaPequena(g, elTxt, ex, cy + ch - 11, pronto ? corEl : APAGADO, pronto ? (0x40000000 | (corEl & 0xFFFFFF)) : 0x20FFEBCC, esc);
			etiquetaPequena(g, pap, ex + wEl + 3, cy + ch - 11, pronto ? TAN : APAGADO, 0x20FFEBCC, esc);
			if (sel)
				g.drawString(font, "✔", cx + cw - 10, cy + 5, DOURADO, true);
			if (s)
				sob = e;
			final int k = i;
			if (pronto)
				areas.add(new Area(cx, cy, cw, ch, () -> escolhido = k));
		}

		// rodapé: botão de confirmar
		final int by = y + h - 26;
		if (escolhido >= 0) {
			final Especie e = iniciais.get(escolhido);
			final String ok = "Este é o meu!";
			final int bw = font.width(ok) + 24, bx = x + w - bw - 10;
			final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + 18;
			g.fill(bx, by, bx + bw, by + 18, s ? 0xFFFFD36B : DOURADO);
			g.drawString(font, ok, bx + (bw - font.width(ok)) / 2, by + 5, 0xFF2B1B13, false);
			areas.add(new Area(bx, by, bw, 18, this::confirmar));
			g.drawString(font, e.nome() + " · Nível " + EscolhaInicial.NIVEL_INICIAL, x + 10, by + 5, CREME, false);
		} else {
			g.drawString(font, "Clique num galeto para escolher", x + 10, by + 5, TAN, false);
		}

		// dica ao passar o mouse: passiva e se ainda não está no jogo
		if (sob != null) {
			final List<FormattedCharSequence> l = new ArrayList<>();
			l.addAll(font.split(Component.literal(sob.codigo() + " " + sob.nome() + " · " + Nomes.raridade(sob.raridade())), 200));
			if (!EscolhaInicial.disponivel(sob))
				l.addAll(font.split(Component.literal("Em breve: o modelo dele ainda está sendo feito."), 200));
			else if (sob.passiva() != null) {
				l.addAll(font.split(Component.literal("◆ " + sob.passiva()), 200));
				if (sob.passivaDescricao() != null)
					l.addAll(font.split(Component.literal(sob.passivaDescricao()), 200));
			}
			g.setTooltipForNextFrame(font, l, mx, my);
		}
	}

	private void etiquetaPequena(GuiGraphics g, String s, int x, int y, int cor, int fundo, float esc) {
		final int w = (int) (font.width(s) * esc) + 6;
		g.fill(x, y, x + w, y + 8, fundo);
		g.pose().pushMatrix();
		g.pose().translate(x + 3, y + 1.5f);
		g.pose().scale(esc, esc);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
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
