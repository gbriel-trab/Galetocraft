package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Plantel (21/11): organizar quem anda no bando (até 5) e quem fica guardado. No terreiro: a fileira do bando em
 * cima, o plantel em baixo, em páginas. Clique num galeto para escolher e depois no lugar para onde ele vai (outro
 * galeto troca de lugar com ele; uma vaga vazia do bando recebe quem vem do plantel). As placas do pé fazem o resto:
 * pôr na frente (é quem entra primeiro na Rinha), guardar no plantel e levar ao bando.
 */
public class TelaPlantel extends TelaBase {
	private static final int CL = 60, CA = 62, ESP = 5, POR_LINHA = 6, LINHAS = 2;

	private final Screen pai;
	/** Galeto escolhido e de que lado ele está. */
	private UUID escolhido;
	private boolean escolhidoNoBando;
	private int pagina;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaPlantel(Screen pai) {
		super(Component.literal(Nomes.PLANTEL));
		this.pai = pai;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	/** Manda o pedido ao servidor (a equipe volta sincronizada) e limpa a escolha. */
	public void pedir(String acao, UUID a, UUID b) {
		final OrganizarBando.Pedido p = new OrganizarBando.Pedido(acao, a, b == null ? a : b);
		if (OrganizarBando.aplicar(equipe(), p) != null)
			ClientPlayNetworking.send(p);
		escolhido = null;
	}

	private void clicarGaleto(EquipeTreinador.Guardado g, boolean noBando) {
		if (escolhido == null || escolhidoNoBando == noBando) {
			escolhido = g.id().equals(escolhido) ? null : g.id();
			escolhidoNoBando = noBando;
			return;
		}
		// lados diferentes: trocam de lugar
		if (escolhidoNoBando)
			pedir("trocar", escolhido, g.id());
		else
			pedir("trocar", g.id(), escolhido);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final EquipeTreinador eq = equipe();
		final int w = POR_LINHA * CL + (POR_LINHA - 1) * ESP + 24, h = Math.min(height - 16, 236);
		final int x = (width - w) / 2, y = (height - h) / 2 + 4;
		Terreiro.tabua(g, x, y, w, h, false);
		Terreiro.varal(g, x + 6, x + w - 6, y + 2, 3);
		Terreiro.faixaTitulo(g, font, x + w / 2, y - 7, Nomes.PLANTEL, Terreiro.PANO_DOURADO);
		final List<FormattedCharSequence> dica = new ArrayList<>();

		// o bando, em cima
		final int ix = x + 12;
		int ly = y + 14;
		g.drawString(font, Nomes.BANDO + " " + eq.equipe().size() + "/" + EquipeTreinador.VAGAS_EQUIPE, ix, ly, Terreiro.DOURADO, true);
		ly += 11;
		final int bandoX = x + (w - (EquipeTreinador.VAGAS_EQUIPE * CL + (EquipeTreinador.VAGAS_EQUIPE - 1) * ESP)) / 2;
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final int cx = bandoX + i * (CL + ESP);
			if (i < eq.equipe().size()) {
				final EquipeTreinador.Guardado gd = eq.equipe().get(i);
				cartao(g, gd, cx, ly, mx, my, true, i == 0, dica);
			} else {
				vaga(g, cx, ly);
				if (escolhido != null && !escolhidoNoBando) {
					final boolean s = sobre(mx, my, cx, ly, CL, CA);
					g.renderOutline(cx, ly, CL, CA, s ? Terreiro.DOURADO : 0x80FFC23D);
					final UUID e = escolhido;
					areas.add(new Area(cx, ly, CL, CA, () -> pedir("levar", e, null)));
				}
			}
		}
		ly += CA + 8;

		// o plantel, em baixo, em páginas
		final List<EquipeTreinador.Guardado> pl = eq.reservas();
		final int porPagina = POR_LINHA * LINHAS, paginas = Math.max(1, (pl.size() + porPagina - 1) / porPagina);
		pagina = Math.min(pagina, paginas - 1);
		g.fill(ix, ly - 4, x + w - 12, ly - 3, 0x60000000);
		g.fill(ix, ly - 3, x + w - 12, ly - 2, 0x30FFE8C8);
		g.drawString(font, Nomes.PLANTEL + " " + pl.size(), ix, ly + 1, Terreiro.DOURADO, true);
		if (paginas > 1) {
			final String pg = (pagina + 1) + "/" + paginas;
			final int px = x + w - 12 - font.width(pg) - 30;
			seta(g, "‹", px, ly, pagina > 0, mx, my, () -> pagina--);
			g.drawString(font, pg, px + 12, ly + 1, Terreiro.SUAVE, true);
			seta(g, "›", px + 16 + font.width(pg), ly, pagina < paginas - 1, mx, my, () -> pagina++);
		}
		ly += 12;
		if (pl.isEmpty()) {
			final String t = "Ninguém guardado. Capturas com o bando cheio vêm para cá.";
			for (FormattedCharSequence l : font.split(Component.literal(t), w - 40)) {
				g.drawString(font, l, x + (w - font.width(l)) / 2, ly + 20, Terreiro.SUAVE, true);
				ly += 10;
			}
		}
		for (int k = pagina * porPagina; k < Math.min(pl.size(), (pagina + 1) * porPagina); k++) {
			final int i = k - pagina * porPagina;
			cartao(g, pl.get(k), ix + (i % POR_LINHA) * (CL + ESP), ly + (i / POR_LINHA) * (CA + ESP), mx, my, false, false, dica);
		}

		// placas do pé: dependem de quem está escolhido
		final int fy = y + h - 22, fh = 16;
		int fx = x + w - 12;
		final EquipeTreinador.Guardado sel = acharEscolhido(eq);
		if (sel != null) {
			final UUID id = sel.id();
			if (escolhidoNoBando) {
				fx = placa(g, fx, fy, fh, "Guardar no " + Nomes.PLANTEL, eq.equipe().size() > 1, mx, my, () -> pedir("guardar", id, null));
				fx = placa(g, fx, fy, fh, "Pôr na frente", eq.equipe().indexOf(sel) > 0, mx, my, () -> pedir("frente", id, null));
			} else
				fx = placa(g, fx, fy, fh, "Levar ao " + Nomes.BANDO, eq.equipe().size() < EquipeTreinador.VAGAS_EQUIPE, mx, my,
						() -> pedir("levar", id, null));
		}
		final String hint = sel == null ? "Escolha um galeto." : "Agora clique onde ele vai.";
		g.drawString(font, hint, ix, fy + 4, Terreiro.SUAVE, true);
		if (!dica.isEmpty())
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	private EquipeTreinador.Guardado acharEscolhido(EquipeTreinador eq) {
		if (escolhido == null)
			return null;
		for (EquipeTreinador.Guardado g : escolhidoNoBando ? eq.equipe() : eq.reservas())
			if (g.id().equals(escolhido))
				return g;
		escolhido = null;
		return null;
	}

	/** Placa de ação alinhada pela direita; devolve o x onde a próxima termina. */
	private int placa(GuiGraphics g, int direita, int y, int h, String txt, boolean ativa, int mx, int my, Runnable acao) {
		final int w = font.width(txt) + 14, x = direita - w;
		final boolean s = ativa && sobre(mx, my, x, y, w, h);
		Terreiro.botao(g, font, x, y, w, h, txt, s, ativa);
		if (ativa)
			areas.add(new Area(x, y, w, h, acao));
		return x - 4;
	}

	private void seta(GuiGraphics g, String s, int x, int y, boolean ativa, int mx, int my, Runnable acao) {
		final boolean sb = ativa && sobre(mx, my, x - 3, y - 2, 12, 12);
		g.drawString(font, s, x, y + 1, !ativa ? Terreiro.APAGADO : sb ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		if (ativa)
			areas.add(new Area(x - 3, y - 2, 12, 12, acao));
	}

	private void vaga(GuiGraphics g, int x, int y) {
		g.fill(x, y, x + CL, y + CA, 0x60140A04);
		g.renderOutline(x, y, CL, CA, 0x60000000);
		final String t = "vaga";
		g.drawString(font, t, x + (CL - font.width(t)) / 2, y + CA / 2 - 4, 0x80E0C8A0, false);
	}

	/** Cartão pequeno de pergaminho: ícone (ou modelo), nome, sexo e nível. */
	private void cartao(GuiGraphics g, EquipeTreinador.Guardado gd, int x, int y, int mx, int my, boolean noBando, boolean primeiro,
			List<FormattedCharSequence> dica) {
		final Especie esp = DadosGaletocraft.get().especie(gd.especie());
		final Individuo ind = gd.individuo();
		final boolean s = sobre(mx, my, x, y, CL, CA), sel = gd.id().equals(escolhido);
		final int yy = s || sel ? y - 2 : y;
		g.fill(x + 2, yy + 3, x + CL + 2, yy + CA + 3, 0x60000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, yy, CL, CA);
		if (sel) {
			g.renderOutline(x - 1, yy - 1, CL + 2, CA + 2, Terreiro.DOURADO);
			g.renderOutline(x - 2, yy - 2, CL + 4, CA + 4, 0x80FFC23D);
		} else if (s)
			g.renderOutline(x - 1, yy - 1, CL + 2, CA + 2, 0xC0FFE8C8);
		final int lado = 32;
		if (!icone(g, gd.especie(), x + (CL - lado) / 2, yy + 4, lado))
			modelo(g, gd.especie(), x + 3, yy + 3, x + CL - 3, yy + 38, mx, my);
		if (primeiro)
			g.drawString(font, "1º", x + 3, yy + 3, LivroAntigo.TINTA_VERMELHA, false);
		final String nome = LivroAntigo.caber(font, esp == null ? gd.especie() : esp.nome(), CL - 4);
		g.drawString(font, nome, x + (CL - font.width(nome)) / 2, yy + CA - 22, LivroAntigo.TINTA, false);
		final boolean macho = ind.sexo() == Individuo.Sexo.MACHO;
		final String nv = "Nv " + ind.nivel();
		final int lw = font.width(ind.sexo().simbolo) + 3 + font.width(nv), lx = x + (CL - lw) / 2;
		g.drawString(font, ind.sexo().simbolo, lx, yy + CA - 12, macho ? LivroAntigo.TINTA_AZUL : LivroAntigo.TINTA_ROSA, false);
		g.drawString(font, nv, lx + font.width(ind.sexo().simbolo) + 3, yy + CA - 12, LivroAntigo.TINTA_SUAVE, false);
		areas.add(new Area(x, y - 2, CL, CA + 2, () -> clicarGaleto(gd, noBando)));
		if (s && esp != null) {
			final Elemento el = esp.elementos().isEmpty() ? null : esp.elementos().get(0);
			dica.addAll(font.split(Component.literal(esp.nome() + " " + ind.sexo().simbolo + " · Nv " + ind.nivel())
					.withColor(el == null ? 0xFFF4E0 : el.cor), 200));
			if (primeiro)
				dica.addAll(font.split(Component.literal("Primeiro do bando: entra primeiro na Rinha.").withColor(0xDCC3A0), 200));
		}
	}

	private static boolean sobre(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			final Area a = areas.get(i);
			if (sobre(evento.x(), evento.y(), a.x(), a.y(), a.w(), a.h())) {
				a.acao().run();
				return true;
			}
		}
		return super.mouseClicked(evento, duplo);
	}
}
