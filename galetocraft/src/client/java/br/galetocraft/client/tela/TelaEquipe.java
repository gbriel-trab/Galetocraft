package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * O Bando (tecla G), no terreiro (pedido do dono, 21/11): uma tábua grande com a faixa de pano do título e um
 * cartão de pergaminho por galeto (até 5), com o modelo 3D, os elementos, nome, sexo, nível e a XP a tinta. Vagas
 * vazias ficam rebaixadas na madeira. Clicar num galeto abre a ficha ({@link TelaGaleto}); a placa "Golpes" do
 * cartão abre a escolha dos golpes. Menos texto: o detalhe aparece ao passar o mouse.
 */
public class TelaEquipe extends TelaBase {
	private static final int CARTAO_L = 66, CARTAO_A = 112, ESPACO = 6, MARGEM = 12;
	private static final int LARGURA = MARGEM * 2 + CARTAO_L * EquipeTreinador.VAGAS_EQUIPE + ESPACO * (EquipeTreinador.VAGAS_EQUIPE - 1);
	private static final int ALTURA = 166;

	private int x0, y0;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaEquipe() {
		super(Component.literal(Nomes.BANDO));
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	@Override
	protected void init() {
		x0 = (width - LARGURA) / 2;
		y0 = (height - ALTURA) / 2 + 4;
	}

	private int cartaoX(int i) {
		return x0 + MARGEM + i * (CARTAO_L + ESPACO);
	}

	private int cartaoY() {
		return y0 + 18;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final EquipeTreinador eq = equipe();
		final List<EquipeTreinador.Guardado> lista = eq.equipe();
		Terreiro.tabua(g, x0, y0, LARGURA, ALTURA, false);
		Terreiro.varal(g, x0 + 6, x0 + LARGURA - 6, y0 + 2, 3);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 7,
				Nomes.BANDO + "  " + lista.size() + "/" + EquipeTreinador.VAGAS_EQUIPE, Terreiro.PANO_VERDE);

		final List<FormattedCharSequence> dica = new ArrayList<>();
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final int x = cartaoX(i), y = cartaoY();
			if (i >= lista.size()) {
				vaga(g, x, y);
				continue;
			}
			cartao(g, lista.get(i), x, y, mx, my, dica);
		}

		// escolher o inicial (primeira vez, sem galetos)
		if (lista.isEmpty() && !eq.escolheuInicial()) {
			final String txt = "Escolher meu inicial";
			final int bw = font.width(txt) + 24, bx = x0 + (LARGURA - bw) / 2, by = cartaoY() + CARTAO_A / 2 - 10;
			final boolean s = sobre(mx, my, bx, by, bw, 20);
			Terreiro.botao(g, font, bx, by, bw, 20, txt, s, true);
			areas.add(new Area(bx, by, bw, 20, () -> {
				if (minecraft != null)
					minecraft.setScreen(new TelaInicial());
			}));
		}

		// rodapé: placa do Galetário à esquerda e o Plantel à direita
		final int fy = y0 + ALTURA - 24, fh = 16;
		final String gal = "Galetário";
		final int gw = font.width(gal) + 30, gx = x0 + MARGEM;
		final boolean sGal = sobre(mx, my, gx, fy, gw, fh);
		Terreiro.placa(g, gx, fy, gw, fh, sGal, true);
		g.pose().pushMatrix();
		g.pose().translate(gx + 4, fy + 2);
		g.pose().scale(0.75f, 0.75f);
		g.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK), 0, 0);
		g.pose().popMatrix();
		g.drawString(font, gal, gx + 19, fy + 4, sGal ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		areas.add(new Area(gx, fy, gw, fh, () -> {
			if (minecraft != null)
				minecraft.setScreen(new TelaGaletario());
		}));
		if (sGal)
			dica.addAll(font.split(Component.literal("Galetário (tecla H): as espécies que você já encontrou."), 200));
		// placa do Plantel (sempre): organizar quem anda no bando e quem fica guardado
		final String r = Nomes.PLANTEL + " " + eq.reservas().size();
		final int rw = font.width(r) + 14, rx = x0 + LARGURA - MARGEM - rw;
		final boolean sPl = sobre(mx, my, rx, fy, rw, fh);
		Terreiro.placa(g, rx, fy, rw, fh, sPl, true);
		g.drawString(font, r, rx + 7, fy + 4, sPl ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		areas.add(new Area(rx, fy, rw, fh, () -> {
			if (minecraft != null)
				minecraft.setScreen(new TelaPlantel(this));
		}));
		if (sPl)
			dica.addAll(font.split(Component.literal("Trocar quem anda no bando e quem fica guardado."), 200));
		if (lista.isEmpty() && eq.escolheuInicial()) {
			final String t = "Capture galetos com a Pena de Captura";
			g.drawString(font, t, x0 + (LARGURA - font.width(t)) / 2, cartaoY() + CARTAO_A / 2 - 4, Terreiro.SUAVE, true);
		}
		if (!dica.isEmpty())
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	/** Vaga vazia: madeira rebaixada com a silhueta apagada de um galo. */
	private void vaga(GuiGraphics g, int x, int y) {
		g.fill(x, y, x + CARTAO_L, y + CARTAO_A, 0x60140A04);
		g.renderOutline(x, y, CARTAO_L, CARTAO_A, 0x60000000);
		g.fill(x + 1, y + CARTAO_A - 1, x + CARTAO_L - 1, y + CARTAO_A, 0x30FFE8C8);
		final int lado = 30;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
				x + (CARTAO_L - lado) / 2, y + (CARTAO_A - lado) / 2 - 6, lado, lado, 0x50FFE8C8);
		final String t = "vaga";
		g.drawString(font, t, x + (CARTAO_L - font.width(t)) / 2, y + CARTAO_A / 2 + 14, 0x80E0C8A0, false);
	}

	/** Cartão de pergaminho: elementos no canto, modelo 3D, nome a tinta, sexo e nível, XP e a placa de golpes. */
	private void cartao(GuiGraphics g, EquipeTreinador.Guardado gd, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Especie esp = DadosGaletocraft.get().especie(gd.especie());
		final Individuo ind = gd.individuo();
		final boolean s = sobre(mx, my, x, y, CARTAO_L, CARTAO_A);
		final int yy = s ? y - 2 : y;
		g.fill(x + 2, yy + 3, x + CARTAO_L + 2, yy + CARTAO_A + 3, 0x60000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, yy, CARTAO_L, CARTAO_A);
		if (s) {
			g.renderOutline(x - 1, yy - 1, CARTAO_L + 2, CARTAO_A + 2, Terreiro.DOURADO);
		}
		// modelo 3D
		modelo(g, gd.especie(), x + 3, yy + 4, x + CARTAO_L - 3, yy + CARTAO_A - 46, mx, my);
		// elementos no canto de cima
		if (esp != null) {
			int ex = x + 4;
			for (Elemento e : esp.elementos()) {
				final String sp = LivroAntigo.spriteElemento(e);
				if (sp == null)
					continue;
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, yy + 4, 10, 10);
				ex += 11;
			}
		}
		// nome, sexo e nível a tinta
		final String nome = LivroAntigo.caber(font, esp == null ? gd.especie() : esp.nome(), CARTAO_L - 6);
		g.drawString(font, nome, x + (CARTAO_L - font.width(nome)) / 2, yy + CARTAO_A - 43, LivroAntigo.TINTA, false);
		final boolean macho = ind.sexo() == Individuo.Sexo.MACHO;
		final String nv = "Nv " + ind.nivel();
		final int lw = font.width(ind.sexo().simbolo) + 4 + font.width(nv), lx = x + (CARTAO_L - lw) / 2;
		g.drawString(font, ind.sexo().simbolo, lx, yy + CARTAO_A - 33, macho ? LivroAntigo.TINTA_AZUL : LivroAntigo.TINTA_ROSA, false);
		g.drawString(font, nv, lx + font.width(ind.sexo().simbolo) + 4, yy + CARTAO_A - 33, LivroAntigo.TINTA_SUAVE, false);
		// XP: trilho fino a tinta
		final DadosGaletocraft d = DadosGaletocraft.get();
		double fr = 1;
		if (ind.nivel() < Regras.NIVEL_MAXIMO) {
			final long ini = d.xpTotal(ind.nivel()), fim = d.xpTotal(ind.nivel() + 1);
			fr = (ind.xp() - ini) / (double) Math.max(1, fim - ini);
		}
		final int bx = x + 6, bw = CARTAO_L - 12, by = yy + CARTAO_A - 22;
		g.fill(bx, by, bx + bw, by + 3, 0x40A0783C);
		g.fill(bx, by, bx + (int) (bw * Math.max(0, Math.min(1, fr))), by + 3, 0xFF7A3AA0);
		// placa "Golpes"
		final String gl = "Golpes";
		final int pw = CARTAO_L - 10, px = x + 5, py = yy + CARTAO_A - 16, ph = 12;
		final boolean sp = sobre(mx, my, px, py, pw, ph);
		Terreiro.placa(g, px, py, pw, ph, sp, true);
		g.drawCenteredString(font, gl, px + pw / 2, py + 2, sp ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO);
		areas.add(new Area(px, py, pw, ph, () -> {
			if (minecraft != null)
				minecraft.setScreen(new TelaGolpes(this, gd));
		}));
		areas.add(new Area(x, y - 2, CARTAO_L, CARTAO_A + 2, () -> {
			if (minecraft != null)
				minecraft.setScreen(new TelaGaleto(this, gd));
		}));
		if (sp)
			dica.addAll(font.split(Component.literal("Escolher os golpes que ele leva para a Rinha."), 200));
		else if (s && my >= by - 2 && my < by + 5)
			dica.addAll(font.split(Component.literal("Experiência até o próximo nível."), 200));
	}

	private static boolean sobre(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (Area a : areas)
			if (sobre(evento.x(), evento.y(), a.x(), a.y(), a.w(), a.h())) {
				a.acao().run();
				return true;
			}
		return super.mouseClicked(evento, duplo);
	}
}
