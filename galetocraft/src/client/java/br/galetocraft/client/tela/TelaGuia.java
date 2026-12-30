package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.cura.CuradorBlock;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.CaixaBlock;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.PostosDaBase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * "Como se joga" (tecla do guia): à esquerda, o que se aprende no começo, com o que já foi feito marcado; à direita, uma figura grande e
 * uma ou duas frases sobre o passo tocado. Serve de lembrete para sempre: quem esqueceu uma tecla volta aqui.
 */
public final class TelaGuia extends TelaBase {
	private static final int LINHA = 12, LISTA = 142;
	/** Quem faz o papel do galeto do mato nas figuras: um Caipira, que qualquer um encontra. */
	private static final String DO_MATO = "taturico";

	private Passo visto;
	/** Quantos pontos sobram entre a explicação e o presente. */
	private int folga;

	public TelaGuia() {
		this(null);
	}

	public TelaGuia(@Nullable Passo abre) {
		super(Textos.t("guia.titulo"));
		final LocalPlayer eu = Minecraft.getInstance().player;
		final Passo daVez = eu == null ? null : Guia.de(eu).daVez();
		this.visto = abre != null ? abre : daVez != null ? daVez : Passo.LUTAR;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final LocalPlayer eu = minecraft.player;
		if (eu == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final int w = Math.min(width - 16, 408), h = Passo.values().length * LINHA + 44, x = (width - w) / 2, y = Math.max(8, (height - h) / 2 + 3);
		Terreiro.tabua(g, x, y, w, h, false);
		Terreiro.faixaTitulo(g, font, x + w / 2, y - 7, Textos.s("guia.titulo"), Terreiro.PANO_VERDE);
		final Guia.Estado e = Guia.de(eu);
		final Passo daVez = e.daVez();
		int ly = y + 12;
		for (Passo p : Passo.values()) {
			final boolean acesa = toque.por(p.id(), x + 8, ly, LISTA, LINHA - 1, mx, my, () -> visto = p), aberta = p == visto, feito = e.fez(p);
			if (aberta || acesa)
				g.fill(x + 8, ly, x + 8 + LISTA, ly + LINHA - 1, aberta ? 0xB0FFC23D : 0x40FFE8C8);
			// a caixinha do certo
			g.fill(x + 11, ly, x + 22, ly + 11, 0xFF24140A);
			g.fill(x + 12, ly + 1, x + 21, ly + 10, feito ? 0xFF2F6B3A : p == daVez ? 0xFFFFF0D8 : 0xFF5B3820);
			if (feito)
				GuiaNaTela.certo(g, x + 13, ly + 3, 1, 0xFFB8F58A);
			else if (p == daVez && eu.tickCount / 10 % 2 == 0)
				g.fill(x + 15, ly + 4, x + 18, ly + 7, 0xFFC0392B);
			g.drawString(font, LivroAntigo.caber(font, GuiaNaTela.titulo(p).getString(), LISTA - 20), x + 26, ly + 2, aberta ? 0xFF24140A : feito ? Terreiro.SUAVE : Terreiro.TEXTO, !aberta);
			ly += LINHA;
		}
		folha(g, eu, x + LISTA + 16, y + 12, w - LISTA - 26, Passo.values().length * LINHA - 1);

		// embaixo: pular o passo, esconder o cartão e a roda dos elementos
		final int by = y + h - 25;
		int bx = x + 8;
		if (daVez != null && daVez == visto && daVez != Passo.ESCOLHER)
			bx += botao(g, "pular", bx, by, Textos.s("guia.pular"), mx, my, () -> ClientPlayNetworking.send(new Guia.Pedido(daVez.id(), true)));
		if (daVez == null) // aprendeu tudo: quem diz o que fazer agora é o galeto dele
			bx += botao(g, "agora", bx, by, Textos.s("guia.agora"), mx, my, () -> minecraft.setScreen(new TelaGaletario(0)));
		bx += botao(g, "esconder", bx, by, Textos.s(Opcoes.guia() ? "guia.esconder" : "guia.mostrar"), mx, my, () -> Opcoes.guia(!Opcoes.guia()));
		final String roda = Textos.s("guia.elementos");
		botao(g, "elementos", x + w - 8 - font.width(roda) - 14, by, roda, mx, my, () -> minecraft.setScreen(new TelaGaletario(0)));
		toque.contorno(g);
	}

	private int botao(GuiGraphics g, String nome, int x, int y, String texto, int mx, int my, Runnable acao) {
		final int w = font.width(texto) + 14;
		botao(g, nome, x, y, w, 18, texto, true, mx, my, acao);
		return w + 5;
	}

	/** A folha do passo: a figura, a explicação e o presente. */
	private void folha(GuiGraphics g, LocalPlayer eu, int x, int y, int w, int h) {
		g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x60000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, y, w, h);
		final Component nome = GuiaNaTela.titulo(visto);
		g.drawString(font, nome, x + (w - font.width(nome)) / 2, y + 7, LivroAntigo.TINTA_VERMELHA, false);
		final int qx = x + 10, qy = y + 20, qw = w - 20, qh = 78;
		quadro(g, eu, qx, qy, qw, qh);
		int ly = qy + qh + 8;
		for (FormattedCharSequence l : font.split(explica(eu), w - 22)) {
			g.drawString(font, l, x + 11, ly, LivroAntigo.TINTA, false);
			ly += 10;
		}
		final List<ItemStack> premio = visto.premio();
		folga = y + h - (premio.isEmpty() ? 6 : 24) - ly;
		if (premio.isEmpty())
			return;
		final boolean ja = Guia.de(eu).fez(visto);
		final String diz = Textos.s(ja ? "guia.ganhou" : "guia.ganha");
		final int pw = font.width(diz) + 6 + premio.size() * 20, px = x + (w - pw) / 2, py = y + h - 23;
		g.drawString(font, diz, px, py + 5, ja ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_SUAVE, false);
		int ix = px + font.width(diz) + 6;
		for (ItemStack pilha : premio) {
			g.renderItem(pilha, ix, py);
			g.renderItemDecorations(font, pilha, ix, py);
			ix += 20;
		}
	}

	private Component explica(LocalPlayer eu) {
		final String chave = "guia." + visto.id() + ".explica";
		return switch (visto) {
			case LUTAR, SOLTAR -> Textos.t(chave, Component.keybind("key.galetocraft.lancar"));
			case TROCAR -> Textos.t(chave, Component.keybind("key.galetocraft.antes"), Component.keybind("key.galetocraft.depois"), Component.keybind("key.galetocraft.lancar"));
			case AJUDAR -> Textos.t(chave, Component.keybind("key.galetocraft.ajuda"));
			case MAPA -> Textos.t(chave, Component.keybind("key.galetocraft.mapa"));
			case CRESCER -> Textos.t(chave, Evolucao.NIVEL);
			default -> Textos.t(chave);
		};
	}

	// ---------------------------------------------------------------- as figuras

	/** A mesa de trabalho com a receita e, do outro lado da seta, o que sai dela. */
	private void receita(GuiGraphics g, int x, int y, int w, int h, ItemStack sai, Item... nove) {
		g.fillGradient(x, y, x + w, y + h, 0xFFB98A56, 0xFF9A6C3E);
		for (int ty = y + 9; ty < y + h; ty += 10)
			g.fill(x, ty, x + w, ty + 1, 0x40331A08);
		final int gx = x + w / 2 - 70, gy = y + (h - 56) / 2;
		g.fill(gx - 2, gy - 2, gx + 58, gy + 58, 0xFF4A2C16);
		for (int i = 0; i < 9; i++) {
			final int cx = gx + i % 3 * 19, cy = gy + i / 3 * 19;
			g.fill(cx, cy, cx + 18, cy + 18, 0xFFD9C09A);
			g.renderItem(new ItemStack(nove[i]), cx + 1, cy + 1);
		}
		final int sx = gx + 66, sy = y + h / 2;
		g.fill(sx, sy - 2, sx + 12, sy + 2, 0xFF3A2010);
		for (int i = 0; i < 6; i++)
			g.fill(sx + 12 + i, sy - 6 + i, sx + 13 + i, sy + 6 - i, 0xFF3A2010);
		g.fill(sx + 24, sy - 27, sx + 78, sy + 27, 0xFF4A2C16);
		g.fill(sx + 26, sy - 25, sx + 76, sy + 25, 0xFFF0DDB8);
		coisa(g, sai, sx + 27, sy - 24, 3);
	}

	/** Um pedacinho de campo com o que o passo ensina: galetos, coisas e teclas, grandes. */
	private void quadro(GuiGraphics g, LocalPlayer eu, int x, int y, int w, int h) {
		final int chao = y + h - 16, meio = x + w / 2, t = eu.tickCount;
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, LivroAntigo.SEPIA);
		g.fillGradient(x, y, x + w, chao, 0xFF9CCBE0, 0xFFE4EFD8);
		g.fill(x, chao, x + w, y + h, 0xFF6FA045);
		g.fill(x, chao, x + w, chao + 2, 0xFF8BBF58);
		for (int i = 0; i < w; i += 11)
			g.fill(x + i, chao + 5 + i * 7 % 8, Math.min(x + w, x + i + 4), chao + 6 + i * 7 % 8, 0xFF5C8A38);
		g.enableScissor(x, y, x + w, y + h);
		final String meu = GuiaNaTela.parceiro(eu);
		final int pula = t / 6 % 2;
		switch (visto) {
			case ESCOLHER -> {
				figura(g, "marulino", meio - 74, chao - 40, 46, -1);
				figura(g, "cinerim", meio - 23, chao - 42 - pula, 46, -1);
				figura(g, "oleana", meio + 28, chao - 40, 46, -1);
			}
			case LUTAR -> {
				figura(g, meu, meio - 74 + pula * 3, chao - 46, 52, -1);
				figura(g, DO_MATO, meio + 26 - pula * 3, chao - 40, 46, -1);
				tecla(g, meio, y + 10, GaletocraftClient.TECLA_LANCAR);
			}
			case SOLTAR -> {
				figura(g, meu, meio + 6, chao - 46 - pula, 52, -1);
				tecla(g, meio - 36, y + 26, GaletocraftClient.TECLA_LANCAR);
			}
			case CAPTURAR -> {
				final int anda = t % 40 * 2;
				coisa(g, new ItemStack(ModItens.PENA_CAPTURA), meio - 62 + Math.min(anda, 56), y + 24 - (int) (10 * Math.sin(Math.min(anda, 56) / 56.0 * Math.PI)), 2);
				figura(g, DO_MATO, meio + 24, chao - 44, 50, -1);
				g.pose().pushMatrix();
				g.pose().translate(x + 8, y + 8);
				g.pose().scale(2);
				AjudaNaTela.rato(g, 0, 0, true);
				g.pose().popMatrix();
			}
			case TROCAR -> { // a barra do time em ponto grande: o dourado passa de um para o outro
				final List<String> bando = EquipeTreinador.de(eu).equipe().stream().map(EquipeTreinador.Guardado::especie).toList();
				final int deles = Math.max(2, Math.min(3, bando.size())), vez = t / 16 % deles;
				int ly = y + (h - 26 * deles + 4) / 2;
				for (int i = 0; i < deles; i++, ly += 26) {
					final boolean ouro = i == vez;
					final int l = ouro ? 86 : 64;
					AjudaNaTela.placa(g, meio - 22, ly, l, 22);
					if (ouro)
						g.renderOutline(meio - 22, ly, l, 22, Terreiro.DOURADO);
					figura(g, i < bando.size() ? bando.get(i) : DO_MATO, meio - 19, ly + 1, 20, -1);
					TelaBase.barra(g, meio + 6, ly + 9, l - 34, 4, 0.9 - i * 0.25, TimeNaTela.corDoVigor(90 - i * 25));
				}
				g.pose().pushMatrix();
				g.pose().translate(meio - 66, y + h / 2f - 30);
				g.pose().scale(2);
				TimeNaTela.tecla(g, font, Escolhendo.ANTES, 0, 0);
				TimeNaTela.tecla(g, font, Escolhendo.DEPOIS, 0, 16);
				g.pose().popMatrix();
			}
			case CURAR -> receita(g, x, y, w, h, new ItemStack(CuradorBlock.CURADOR), ModItens.GRAOS, ModItens.GRAOS, ModItens.GRAOS, Items.OAK_PLANKS, Items.IRON_INGOT, Items.OAK_PLANKS, Items.OAK_PLANKS,
					Items.OAK_PLANKS, Items.OAK_PLANKS);
			case GUARDAR -> receita(g, x, y, w, h, new ItemStack(CaixaBlock.CAIXA), Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.CHEST, Items.OAK_PLANKS, Items.OAK_PLANKS,
					Items.IRON_INGOT, Items.OAK_PLANKS);
			case AJUDAR -> {
				figura(g, meu, meio - 60 + pula * 4, chao - 46, 52, -1);
				coisa(g, new ItemStack(Items.OAK_LOG), meio + 26, chao - 60, 2);
				coisa(g, new ItemStack(Items.OAK_LOG), meio + 26, chao - 32, 2);
				tecla(g, x + 22, y + 10, Ajuda.TECLA);
			}
			case AREA -> {
				coisa(g, new ItemStack(PostosDaBase.ESTACA), meio - 76, chao - 44, 3);
				// a corda com as bandeirinhas, da estaca ao outro canto
				final int de = meio - 48, ate = meio + 72;
				for (int cx = de; cx < ate; cx++) {
					final double onde = (cx - de) / (double) (ate - de);
					final int cy = chao - 40 + (int) (8 * 4 * onde * (1 - onde));
					g.fill(cx, cy, cx + 1, cy + 1, 0xFFF4E6C8);
					if ((cx - de) % 15 == 5)
						for (int i = 0; i < 5; i++)
							g.fill(cx + i / 2, cy + 1 + i, cx + 6 - i / 2, cy + 2 + i, (cx - de) / 15 % 2 == 0 ? 0xFF3E9AE0 : 0xFFF4E6C8);
				}
				g.fill(ate, chao - 42, ate + 3, chao + 4, 0xFF7A4B26);
				// o buraco que ele vai abrindo
				g.fill(meio + 12, chao, meio + 66, chao + 9, 0xFF6B4A2E);
				g.fill(meio + 12, chao, meio + 66, chao + 2, 0xFF4A2F1A);
				figura(g, meu, meio - 32 + pula * 2, chao - 34, 42, -1);
				coisa(g, new ItemStack(Items.COBBLESTONE), meio + 22, chao - 12 - t % 20 / 2, 1);
				coisa(g, new ItemStack(Items.DIRT), meio + 42, chao - 8 - (t + 10) % 20 / 2, 1);
			}
			case MAPA -> {
				coisa(g, new ItemStack(Items.FILLED_MAP), meio - 6, y + 8, 3);
				tecla(g, meio - 36, y + 26, Mapa.TECLA_MAPA);
			}
			case TRES -> {
				final List<String> bando = EquipeTreinador.de(eu).equipe().stream().map(EquipeTreinador.Guardado::especie).toList();
				for (int i = 0; i < 3; i++)
					figura(g, i < bando.size() ? bando.get(i) : DO_MATO, meio - 74 + i * 51, chao - 42 - (i == t / 8 % 3 ? 2 : 0), 46, i < bando.size() ? -1 : 0xA0302010);
			}
			case POLEIRO -> {
				coisa(g, new ItemStack(PoleiroBlock.POLEIRO), meio - 58, chao - 44, 3);
				figura(g, meu, meio + 6, chao - 44, 50, -1);
			}
			case TERRA -> {
				final String dono = Guia.de(eu).dono().isEmpty() ? DO_MATO : Guia.de(eu).dono();
				figura(g, dono, meio - 20, chao - 58, 72, -1);
				figura(g, meu, meio - 66, chao - 22, 30, -1);
			}
			case VILA -> {
				coisa(g, new ItemStack(Items.BELL), meio - 60, chao - 42, 3);
				coisa(g, new ItemStack(ModItens.GRAOS), meio - 4, chao - 24, 2);
				coisa(g, new ItemStack(ModItens.PAO_DE_QUEIJO), meio + 34, chao - 26, 2);
			}
			case CRESCER -> {
				final var adulta = Evolucao.adulta(DadosGaletocraft.get().especie(meu));
				figura(g, adulta == null ? "cinerim" : meu, meio - 70, chao - 36, 40, -1);
				figura(g, adulta == null ? "pirococo" : adulta.id(), meio + 10, chao - 60, 66, -1);
				final String n = String.valueOf(Evolucao.NIVEL);
				g.fill(meio - 24, chao - 26, meio + 6, chao - 22, 0xFF24140A);
				for (int i = 0; i < 6; i++)
					g.fill(meio + 6 + i, chao - 30 + i, meio + 7 + i, chao - 18 - i, 0xFF24140A);
				g.drawString(font, n, meio - 9 - font.width(n) / 2, chao - 38, 0xFF8A1414, false);
			}
		}
		g.disableScissor();
	}

	/** Um item, bem maior que na mochila. */
	private static void coisa(GuiGraphics g, ItemStack pilha, int x, int y, int escala) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala);
		g.renderItem(pilha, 0, 0);
		g.pose().popMatrix();
	}

	/** A tecla em tamanho dobrado, com o meio aqui. */
	private void tecla(GuiGraphics g, int cx, int y, KeyMapping qual) {
		final String nome = qual.getTranslatedKeyMessage().getString();
		final int w = font.width(nome) + 5;
		g.pose().pushMatrix();
		g.pose().translate(cx - w, y);
		g.pose().scale(2);
		AjudaNaTela.tecla(g, font, nome, 0, 0, w);
		g.pose().popMatrix();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Para as cenas: negativo quando a explicação passa por cima do presente. */
	public int testeFolga() {
		return folga;
	}

	/** Para as cenas: abre este passo. */
	public void testeVer(Passo passo) {
		visto = passo;
	}
}
