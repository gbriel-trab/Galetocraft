package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.cura.Saude;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Vantagem;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.galo.Individuo;
import br.galetocraft.guia.Passo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.itens.Trato;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * O Bando (tecla G), numa página só: à esquerda os cinco, e um clique escolhe; no meio o escolhido, de corpo inteiro; à direita o que
 * importa saber dele, em desenho: contra quem vai bem, com quem tomar cuidado, como ele é e os golpes; embaixo, os botões do que se pode
 * fazer com ele agora. "Dar item" abre ali mesmo o que há na mochila que serve para ele.
 */
public class TelaEquipe extends TelaBase {
	private static final int LARGURA = 400, ALTURA = 216, MARGEM = 9, TOPO = 13;
	private static final int LISTA_L = 100, VAGA_A = 27, MEIO_L = 126, PAINEL_A = 142, ACAO_A = 33;
	/** Um grão por vaga do bando, na placa de dividir a XP. */
	private static final int GRAOS = EquipeTreinador.VAGAS_EQUIPE;
	private static final int CASA = 20, COLUNAS = 6, POR_FOLHA = COLUNAS * 4;

	private final GiroModelo giro = new GiroModelo();
	private int x0, y0;
	/** Está aberto o quadro de dar um item? E, com a Ração de Treino escolhida, em que lugar da mochila ela está (-1 = nenhuma). */
	private boolean dando;
	private int racao = -1;
	/** A folha à vista dos itens da mochila, e quantas são. */
	private int folha, folhas = 1;
	/** De quem é o que está à vista: trocando de galeto, o modelo volta a olhar de frente. */
	private @Nullable UUID aVista;
	/** O lugar da lista em que o mouse apertou (-1 = nenhum), onde ele apertou, e se já andou o bastante para levar o galeto junto. */
	private int pegou = -1;
	private double pegouX, pegouY;
	private boolean levando;
	/** A troca que acabou de ser pedida: a lista já a mostra enquanto o servidor não responde. */
	private OrganizarBando.@Nullable Pedido pedida;
	private @Nullable EquipeTreinador daAntiga;
	private int esperaAte;
	/** Onde a dica sai, para não tapar o que ela explica (null = ao lado do mouse). */
	private int @Nullable [] ancora;

	public TelaEquipe() {
		this(false);
	}

	/** @param dando já com o quadro de dar um item aberto */
	public TelaEquipe(boolean dando) {
		super(Textos.t("bando.titulo"));
		this.dando = dando;
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA : EquipeTreinador.de(minecraft.player);
	}

	@Override
	protected void init() {
		x0 = (width - LARGURA) / 2;
		y0 = (height - ALTURA) / 2 + 5;
	}

	private void abrir(Screen tela) {
		if (minecraft != null)
			minecraft.setScreen(tela);
	}

	/** O quadro de dar item é uma página de dentro: Esc e Voltar o fecham primeiro. */
	@Override
	boolean dentro() {
		return dando;
	}

	@Override
	public void onClose() {
		if (racao >= 0)
			racao = -1;
		else if (dando)
			dando = false;
		else
			super.onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		ancora = null;
		final EquipeTreinador eq = equipe();
		final LocalPlayer eu = minecraft.player;
		if (eu == null)
			return;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		Terreiro.tabua(g, x0, y0, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 8, Textos.s("bando.titulo") + "  " + eq.equipe().size() + "/" + EquipeTreinador.VAGAS_EQUIPE, Terreiro.PANO_VERDE);
		final Guardado ele = Escolhendo.de(eu);
		lista(g, eu, naOrdem(eu, eq), ele, mx, my, dica);
		if (ele == null)
			vazio(g, eq, mx, my);
		else {
			if (!eq.escolheuInicial())
				faltaInicial(g, mx, my);
			if (!ele.id().equals(aVista)) {
				aVista = ele.id();
				giro.definir(-18, 0);
				racao = -1;
			}
			final int px = x0 + MARGEM + LISTA_L + 6, py = y0 + TOPO, dx = px + MEIO_L + 5, dw = x0 + LARGURA - MARGEM - dx;
			corpo(g, eu, ele, px, py, mx, my, dica);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), dx, py, dw, PAINEL_A);
			if (dando)
				daMochila(g, eu, ele, dx + 7, py + 6, dw - 14, mx, my, dica);
			else
				sobre(g, ele, dx + 7, py + 6, dw - 14, mx, my, dica);
			acoes(g, eu, ele, px, py + PAINEL_A + 4, x0 + LARGURA - MARGEM - px, mx, my, dica);
		}
		pe(g, eq, mx, my, dica);
		toque.contorno(g);
		if (levando && pegou < eq.equipe().size()) {
			dica.clear();
			final Guardado q = eq.equipe().get(pegou);
			g.nextStratum();
			TimeNaTela.vaga(g, font, eu, q, x0 + MARGEM + (int) Mth.clamp(mouseX - pegouX, -8, 8), mouseY - VAGA_A / 2, LISTA_L, VAGA_A, q == ele, Acoes.fora(eu, q));
		}
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, ancora == null ? mx : ancora[0], ancora == null ? my : ancora[1]);
	}

	/** O time na ordem em que ele vai ficar. */
	private List<Guardado> naOrdem(LocalPlayer eu, EquipeTreinador eq) {
		if (pedida != null && eu.tickCount < esperaAte && eu.getAttached(EquipeTreinador.TIPO) == daAntiga && OrganizarBando.aplicar(eq, pedida) instanceof EquipeTreinador depois)
			return depois.equipe();
		pedida = null;
		return eq.equipe();
	}

	/** Os galetos destes dois lugares da lista trocam entre si. */
	private void trocar(int a, int b) {
		final LocalPlayer eu = minecraft.player;
		final List<Guardado> bando = eu == null ? List.of() : equipe().equipe();
		if (eu == null || pedida != null || a == b || Math.min(a, b) < 0 || Math.max(a, b) >= bando.size())
			return;
		final OrganizarBando.Pedido p = new OrganizarBando.Pedido("trocar", bando.get(a).id(), bando.get(b).id());
		final EquipeTreinador antes = eu.getAttached(EquipeTreinador.TIPO);
		ClientPlayNetworking.send(p);
		pedida = p;
		daAntiga = antes;
		esperaAte = eu.tickCount + 20;
	}

	/** Em que lugar da lista está esta altura, contando só os que têm alguém. */
	private int lugar(double my) {
		return Mth.clamp((int) Math.floor((my - y0 - TOPO) / (VAGA_A + 2)), 0, Math.max(0, equipe().equipe().size() - 1));
	}

	/** Os cinco lugares, em pé. Clicar escolhe; arrastar troca dois de lugar. */
	private void lista(GuiGraphics g, LocalPlayer eu, List<Guardado> bando, @Nullable Guardado ele, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = x0 + MARGEM;
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final int y = y0 + TOPO + i * (VAGA_A + 2);
			if (i >= bando.size()) {
				g.fill(x, y, x + LISTA_L, y + VAGA_A, 0x60140A04);
				g.renderOutline(x, y, LISTA_L, VAGA_A, 0x60000000);
				g.drawCenteredString(font, Textos.s("bando.vaga"), x + LISTA_L / 2, y + 10, 0x80E0C8A0);
				continue;
			}
			final Guardado q = bando.get(i);
			final boolean s = toque.por("galeto" + i, x, y, LISTA_L, VAGA_A, mx, my, () -> Escolhendo.escolher(eu, q)) && !levando;
			toque.som(null); // a troca tem o som dela
			if (levando && i == pegou) { // o lugar dele fica vazio enquanto ele vai com o mouse
				g.fill(x, y, x + LISTA_L, y + VAGA_A, 0x60140A04);
				g.renderOutline(x, y, LISTA_L, VAGA_A, 0x90FFC23D);
				continue;
			}
			TimeNaTela.vaga(g, font, eu, q, x, y, LISTA_L, VAGA_A, q == ele, Acoes.fora(eu, q));
			if (s)
				g.renderOutline(x, y, LISTA_L, VAGA_A, 0xFFFFE8B0);
			if (s && Saude.dorme(eu, q.id()))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("cura.dorme")));
			else if (s && bando.size() > 1)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.arraste")));
			if (levando && i == lugar(my))
				g.renderOutline(x - 1, y - 1, LISTA_L + 2, VAGA_A + 2, 0xFFFFE8B0);
		}
	}

	private void vazio(GuiGraphics g, EquipeTreinador eq, int mx, int my) {
		final int cx = x0 + MARGEM + LISTA_L + (LARGURA - MARGEM - LISTA_L) / 2, y = y0 + 80;
		if (!eq.escolheuInicial()) {
			final String txt = Textos.s("bando.inicial");
			botao(g, "inicial", cx - font.width(txt) / 2 - 12, y, font.width(txt) + 24, 24, txt, true, mx, my, () -> abrir(new TelaInicial()));
		} else
			g.drawCenteredString(font, Textos.s("bando.capture"), cx, y + 6, Terreiro.SUAVE);
	}

	/** Quem capturou um do mato antes de escolher o inicial ainda pode escolhê-lo: o botão fica embaixo da lista. */
	private void faltaInicial(GuiGraphics g, int mx, int my) {
		final int x = x0 + MARGEM, y = y0 + TOPO + PAINEL_A + 4;
		final boolean s = toque.por("inicial", x, y, LISTA_L, ACAO_A, mx, my, () -> abrir(new TelaInicial()));
		Terreiro.placa(g, x, y, LISTA_L, ACAO_A, s, true);
		g.renderOutline(x, y, LISTA_L, ACAO_A, 110 + (int) (70 * Math.sin(System.currentTimeMillis() % 6283 / 300.0)) << 24 | 0xFFC23D);
		final List<FormattedCharSequence> linhas = font.split(Textos.t("bando.inicial"), LISTA_L - 12);
		for (int i = 0; i < linhas.size(); i++)
			g.drawCenteredString(font, linhas.get(i), x + LISTA_L / 2, y + (ACAO_A - linhas.size() * 10) / 2 + 1 + i * 10, 0xFFFFE8B0);
	}

	/** O escolhido no lugar de onde ele vem: nome, elementos, o corpo que gira, o item que leva, a raridade, o Vigor e a XP. */
	private void corpo(GuiGraphics g, LocalPlayer eu, Guardado ele, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Individuo ind = ele.individuo();
		final Especie esp = DadosGaletocraft.get().especie(ele.especie());
		final int w = MEIO_L, fim = y + PAINEL_A;
		vestindo(ele.leva());
		// o corpo fica entre o nome, em cima, e as barras, embaixo
		giro.desenhar(g, font, toque, ele.especie(), x + 3, y + 3, x + w - 3, fim + 3, fim - 3, (PAINEL_A - 64) / (float) PAINEL_A, 0, mx, my, new ArrayList<>(), Terreiro.TEXTO);
		g.fillGradient(x + 3, y + 3, x + w - 3, y + 38, 0xC8140A04, 0x00140A04);
		g.fillGradient(x + 3, fim - 40, x + w - 3, fim - 3, 0x00140A04, 0xD0140A04);
		// o nome, e o lápis que o muda
		final String nome = LivroAntigo.caber(font, Apelidos.chamado(ele), w - 34);
		final int nl = font.width(nome), nx = x + (w - nl - 12) / 2;
		final boolean lapis = toque.por("nome", nx - 3, y + 4, nl + 18, 12, mx, my, () -> abrir(new TelaRenomear(this, ele)));
		g.drawString(font, nome, nx, y + 7, lapis ? Terreiro.TEXTO_SOBRE : Terreiro.DOURADO, true);
		TelaGaleto.lapis(g, nx + nl + 4, y + 6, lapis ? Terreiro.TEXTO_SOBRE : Terreiro.SUAVE);
		if (lapis)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("renomear.dica")));
		// sexo, nível e elementos numa linha
		final String nv = Textos.s("bando.nivel", ind.nivel());
		final List<Elemento> els = esp == null ? List.of() : esp.elementos().stream().filter(e -> LivroAntigo.spriteElemento(e) != null).toList();
		final int sl = font.width(ind.sexo().simbolo), pena = ind.penaDourada() ? Galinheiro.PENA + 2 : 0;
		int lx = x + (w - sl - 4 - font.width(nv) - 4 - els.size() * 14 - pena) / 2;
		g.drawString(font, ind.sexo().simbolo, lx, y + 19, ind.sexo() == Individuo.Sexo.MACHO ? Cenario.MACHO : Cenario.FEMEA, true);
		g.drawString(font, nv, lx + sl + 4, y + 19, Terreiro.TEXTO, true);
		lx += sl + font.width(nv) + 8;
		for (Elemento e : els) {
			elemento(g, e, lx, y + 17);
			if (toque.ler("elemento_" + e.name(), lx, y + 17, 12, 12, mx, my))
				dica.addAll(Galinheiro.frase(font, e.cor, Component.literal(e.nome(Lingua.daTela()))));
			lx += 14;
		}
		if (pena > 0) {
			Galinheiro.pena(g, ele, lx, y + 16);
			if (toque.ler("pena", lx, y + 16, Galinheiro.PENA, Galinheiro.PENA, mx, my))
				dica.addAll(Galinheiro.dicaDaPena(font));
		}
		// a medalha do que ele leva: clicar nela é dar ou trocar
		final int ml = Medalha.LADO, tx = x + 11, ty = y + 34;
		final boolean medalha = toque.por("medalha", tx, ty, ml, ml, mx, my, () -> {
			dando = !dando;
			racao = -1;
		});
		Medalha.desenhar(g, ele.leva(), tx + ml / 2f, ty + ml / 2f, medalha ? 1.1f : 1, true);
		if (ele.leva() == null)
			g.drawCenteredString(font, "+", tx + ml / 2, ty + ml / 2 - 4, COR_BORDA);
		if (medalha)
			dica.addAll(ele.leva() == null ? Galinheiro.frase(font, 0xFFF4E0, Textos.t("acao.item.dica")) : dicaDoItem(new ItemStack(ele.leva().item())));
		// Vigor e XP
		if (esp != null)
			PainelDoGaleto.raridade(g, font, esp, x + 8, fim - 36);
		final int vigor = Saude.agora(eu, ele.id()), bx = x + 9, bw = w - 18;
		moldura(g, bx, fim - 21, bw, 6, vigor / 100.0, TimeNaTela.corDoVigor(vigor));
		moldura(g, bx, fim - 12, bw, 4, TimeNaTela.xp(ele), 0xFFC27A12);
		if (toque.ler("vigor", bx, fim - 22, bw, 8, mx, my))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Saude.dorme(eu, ele.id()) ? Textos.t("cura.dorme") : Textos.t("cura.vigor", vigor)));
		if (toque.ler("xp", bx, fim - 13, bw, 6, mx, my))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.xp.dica")));
	}

	private static void moldura(GuiGraphics g, int x, int y, int w, int h, double cheia, int cor) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, LivroAntigo.TINTA);
		barra(g, x, y, w, h, cheia, cor);
		g.fill(x, y, x + (int) Math.round(w * Mth.clamp(cheia, 0, 1)), y + 1, 0x50FFFFFF);
	}

	private static void elemento(GuiGraphics g, Elemento e, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(e)), x, y, 12, 12);
	}

	/** O que importa saber dele, de cima para baixo: vantagens, o jeito, a passiva e os golpes que leva. */
	private void sobre(GuiGraphics g, Guardado ele, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final Especie esp = DadosGaletocraft.get().especie(ele.especie());
		if (esp == null)
			return;
		contra(g, "bom", Vantagem.bomContra(esp), LivroAntigo.TINTA_VERDE, x, y, w, mx, my, dica);
		contra(g, "cuidado", Vantagem.cuidadoCom(esp), LivroAntigo.TINTA_VERMELHA, x, y + 14, w, mx, my, dica);
		LivroAntigo.ornamento(g, x + 10, y + 30, w - 20);
		int ly = y + 34;
		for (Simples.Jeito j : Simples.Jeito.values()) {
			Simples.linha(g, font, j, j.estrelas(esp), x, ly, w);
			ly += 10;
		}
		LivroAntigo.ornamento(g, x + 10, ly + 1, w - 20);
		ly += 5;
		final Lingua lingua = Lingua.daTela();
		if (esp.passiva() != null) {
			final boolean s = toque.ler("passiva", x - 1, ly - 1, w + 2, 10, mx, my);
			g.drawString(font, LivroAntigo.caber(font, "◆ " + esp.passiva(lingua), w), x, ly, s ? LivroAntigo.TINTA : LivroAntigo.TINTA_VERMELHA, false);
			if (s) {
				dica.addAll(Galinheiro.frase(font, 0xFFC23D, Component.literal("◆ " + esp.passiva(lingua))));
				dica.addAll(font.split(Component.literal(esp.passivaDescricao(lingua)), Galinheiro.DICA_L));
			}
		}
		ly += 11;
		final List<Golpe> golpes = Aprendizado.get().equipados(esp.numero(), ele.individuo());
		for (int i = 0; i < golpes.size() && ly + 9 <= y + PAINEL_A - 9; i++, ly += 9) {
			final Golpe gp = golpes.get(i);
			final int tinta = LivroAntigo.tinta(gp.elemento());
			final boolean s = toque.por("golpe" + i, x - 1, ly, w + 2, 9, mx, my, () -> abrir(new TelaGolpes(this, ele)));
			if (s)
				g.fill(x - 1, ly, x + w + 1, ly + 9, 0x30A0783C);
			g.fill(x, ly + 1, x + 3, ly + 8, tinta);
			final int gasta = Simples.larguraDoFolego(gp.energia() == null ? 0 : gp.energia());
			g.drawString(font, LivroAntigo.caber(font, gp.nome(lingua), w - 9 - gasta), x + 6, ly + 1, tinta, false);
			Simples.folego(g, x + w - gasta, ly + 1, gp.energia() == null ? 0 : gp.energia(), true);
			if (s)
				dica.addAll(dicaDoGolpe(gp, lingua));
		}
	}

	private List<FormattedCharSequence> dicaDoGolpe(Golpe gp, Lingua lingua) {
		final List<FormattedCharSequence> l = new ArrayList<>(Galinheiro.frase(font, gp.elemento() == null || gp.elemento() == Elemento.NEUTRO ? 0xFFF4E0 : gp.elemento().cor, Component.literal(gp.nome(lingua))));
		final String fatos = fatos(gp.causaDano() ? poder(gp.id(), gp.poder()) : "", custo(gp.energia(), ""));
		if (!fatos.isEmpty())
			l.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Component.literal(fatos)));
		if (!gp.descricao(lingua).isEmpty())
			l.addAll(Galinheiro.frase(font, 0xFFF4E0, Component.literal(gp.descricao(lingua))));
		return l;
	}

	/** "Bom contra" ou "Cuidado com": o rótulo e os elementos em desenho, encostados na direita. */
	private void contra(GuiGraphics g, String qual, List<Elemento> els, int tinta, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		g.drawString(font, Textos.s("bando." + qual), x, y + 2, tinta, false);
		if (els.isEmpty())
			g.drawString(font, "—", x + w - 8, y + 2, LivroAntigo.SEPIA, false);
		int ex = x + w - els.size() * 13 + 1;
		for (Elemento e : els) {
			if (LivroAntigo.spriteElemento(e) != null)
				elemento(g, e, ex, y);
			ex += 13;
		}
		if (toque.ler(qual, x - 1, y - 1, w + 2, 14, mx, my)) {
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando." + qual + (els.isEmpty() ? ".nenhum" : ".dica"))));
			for (Elemento e : els)
				dica.addAll(Galinheiro.frase(font, e.cor, Component.literal(e.nome(Lingua.daTela()))));
		}
	}

	// ---------------------------------------------------------------- dar um item

	/** O que há na mochila que serve para ele, uma casa por item; e, com a Ração de Treino ou o Banho de Folhas, em qual atributo. */
	private void daMochila(GuiGraphics g, LocalPlayer eu, Guardado ele, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final Inventory bolsa = eu.getInventory();
		Trato trato = racao < 0 ? null : Trato.de(bolsa.getItem(racao));
		if (trato == null || !trato.escolheAtributo() || !trato.serve(ele)) {
			trato = null;
			racao = -1;
		}
		g.drawString(font, Textos.s(trato == null ? "bando.da_mochila" : trato == Trato.BANHO_DE_FOLHAS ? "agrado.titulo.tirar" : "agrado.titulo.atributo"), x, y + 1, LivroAntigo.TINTA_VERMELHA, false);
		LivroAntigo.ornamento(g, x + 10, y + 13, w - 20);
		if (trato != null) {
			atributos(g, trato, ele, x, y + 20, w, mx, my, dica);
			return;
		}
		int n = 0;
		final List<ItemStack> vistos = new ArrayList<>();
		for (int i = 0; i < bolsa.getContainerSize(); i++) {
			final ItemStack pilha = bolsa.getItem(i);
			final int lugar = i;
			if (!serve(ele, pilha) || vistos.stream().anyMatch(v -> ItemStack.isSameItem(v, pilha)))
				continue;
			vistos.add(pilha);
			if (n++ / POR_FOLHA != folha)
				continue;
			final int c = (n - 1) % POR_FOLHA, cx = x + (w - COLUNAS * CASA) / 2 + c % COLUNAS * CASA, cy = y + 19 + c / COLUNAS * CASA;
			final boolean treino = Trato.de(pilha) instanceof Trato t && t.escolheAtributo();
			final boolean s = toque.por("item" + (n - 1), cx, cy, CASA - 2, CASA - 2, mx, my, () -> {
				if (treino)
					racao = lugar;
				else
					ClientPlayNetworking.send(new Itens.DarDaMochila(ele.id(), lugar, 0));
			});
			casa(g, pilha, cx, cy, s);
			if (s)
				dica.addAll(dicaDoItem(pilha));
		}
		folhas = Math.max(1, (n + POR_FOLHA - 1) / POR_FOLHA);
		folha = Math.min(folha, folhas - 1);
		if (folhas > 1) {
			LivroAntigo.seta(g, toque, "itens_antes", x + w - 27, y - 2, 12, -1, mx, my, () -> folhear(-1));
			LivroAntigo.seta(g, toque, "itens_depois", x + w - 13, y - 2, 12, 1, mx, my, () -> folhear(1));
		}
		if (n == 0)
			for (FormattedCharSequence l : font.split(Textos.t("bando.sem_itens"), w)) {
				g.drawString(font, l, x, y + 22 + n * 10, LivroAntigo.TINTA_SUAVE, false);
				n++;
			}
		if (ele.leva() instanceof ItemDeRinha leva) {
			final int ty = y + PAINEL_A - 32;
			casa(g, new ItemStack(leva.item()), x, ty, false);
			final String tirar = Textos.s("agrado.tirar");
			if (botao(g, "tirar", x + CASA + 2, ty, Math.max(50, font.width(tirar) + 14), CASA - 2, tirar, true, mx, my, () -> ClientPlayNetworking.send(new Itens.Tirar(ele.id()))))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("agrado.volta", leva.nome(Lingua.daTela()))));
		}
	}

	private void folhear(int para) {
		folha = Math.floorMod(folha + para, folhas);
	}

	/** Isto se dá a este galeto, e ele ainda não está com um igual? */
	private static boolean serve(Guardado ele, ItemStack pilha) {
		if (Trato.de(pilha) instanceof Trato t)
			return t.serve(ele);
		final ItemDeRinha i = ItemDeRinha.de(pilha);
		return i != null && i.agrado() && i != ele.leva() && i.serve(ele);
	}

	private void casa(GuiGraphics g, ItemStack pilha, int x, int y, boolean acesa) {
		final int l = CASA - 2;
		g.fill(x, y, x + l, y + l, acesa ? 0x70FFD98A : 0x30A0783C);
		g.renderOutline(x, y, l, l, acesa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA);
		g.renderItem(pilha, x + 1, y + 1);
		g.renderItemDecorations(font, pilha, x + 1, y + 1);
	}

	private List<FormattedCharSequence> dicaDoItem(ItemStack pilha) {
		final List<FormattedCharSequence> l = new ArrayList<>(Galinheiro.frase(font, 0xFFC23D, pilha.getHoverName()));
		l.addAll(Galinheiro.frase(font, 0xFFF4E0, Component.translatable(pilha.getItem().getDescriptionId() + ".dica")));
		return l;
	}

	/** Um botão por atributo, com a barrinha de quanto dele já foi treinado. */
	private void atributos(GuiGraphics g, Trato trato, Guardado ele, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		int ly = y;
		for (Atributo a : Atributo.values()) {
			final int tem = ele.individuo().tempera(a);
			final boolean pode = trato.serve(ele, a);
			botao(g, "treinar" + a.ordinal(), x, ly, w - 38, 16, a.nome(Lingua.daTela()), pode, mx, my, () -> {
				if (racao >= 0)
					ClientPlayNetworking.send(new Itens.DarDaMochila(ele.id(), racao, a.ordinal()));
			});
			moldura(g, x + w - 33, ly + 6, 32, 4, tem / (double) Individuo.TEMPERA_MAXIMA, 0xFF7BCB45);
			ly += 18;
		}
	}

	// ---------------------------------------------------------------- os botões

	/** O que se pode fazer com ele agora: desenho em cima, nome embaixo. O que ele mais quer fazer sai em ouro. */
	private void acoes(GuiGraphics g, LocalPlayer eu, Guardado ele, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Acoes.Acao> l = new ArrayList<>(List.of(Acoes.lancar(eu, ele), Acoes.levar(eu, ele),
				Acoes.de("item", null, () -> {
					dando = !dando;
					racao = -1;
				}),
				Acoes.de("golpes", null, () -> abrir(new TelaGolpes(this, ele))),
				Acoes.de("ficha", null, () -> abrir(new TelaGaleto(this, ele)))));
		if (Evolucao.pronto(ele))
			l.addFirst(Acoes.de("evoluir", null, () -> EvolucaoNaTela.evoluir(ele)));
		final int vao = l.size() > 5 ? 2 : 3, bw = (w - vao * (l.size() - 1)) / l.size();
		for (int i = 0; i < l.size(); i++) {
			final Acoes.Acao a = l.get(i);
			final int bx = x + i * (bw + vao);
			final boolean ouro = a.id().equals("evoluir") || a.id().equals("rinha"), s = toque.por(a.id(), bx, y, bw, ACAO_A, mx, my, a.faz()), aberto = dando && a.id().equals("item");
			Terreiro.placa(g, bx, y, bw, ACAO_A, s || aberto, true);
			if (ouro)
				g.renderOutline(bx, y, bw, ACAO_A, 110 + (int) (70 * Math.sin(System.currentTimeMillis() % 6283 / 300.0)) << 24 | 0xFFC23D);
			a.desenho(g, bx + (bw - Acoes.DESENHO) / 2, y + 4);
			if (font.width(a.nome()) > bw - 4)
				TESTE_APERTADOS.add(a.nome() + " (" + font.width(a.nome()) + " > " + bw + ")");
			g.drawCenteredString(font, a.nome(), bx + bw / 2, y + 21, s ? Terreiro.TEXTO_SOBRE : ouro ? Terreiro.DOURADO : Terreiro.TEXTO);
			if (a.tecla() != null && !a.tecla().isUnbound() && font.width(a.tecla().getTranslatedKeyMessage()) <= 8)
				TimeNaTela.tecla(g, font, a.tecla(), bx + bw - 14, y + 2);
			if (s && !aberto) // com a mochila já aberta, a frase só taparia o que se vai escolher
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, a.dica()));
		}
	}

	/** Placas do pé: o Galetário à esquerda, a XP dividida no meio e a Caixa à direita. */
	private void pe(GuiGraphics g, EquipeTreinador eq, int mx, int my, List<FormattedCharSequence> dica) {
		final int y = y0 + ALTURA - 21, h = 15;
		final String gal = Textos.s("bando.galetario");
		final int gw = LISTA_L, gx = x0 + MARGEM;
		final boolean sGal = placa(g, "galetario", gx, y, gw, h, gal, 19, mx, my, () -> abrir(new TelaGaletario()));
		item(g, new ItemStack(Items.BOOK), gx + 4, y + 1);
		if (sGal)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.galetario.dica", GaletocraftClient.TECLA_GALETARIO.getTranslatedKeyMessage())));

		// quem está guardado: daqui só se vê quantos são. A placa mostra como se faz a Caixa, que é por onde se mexe neles
		final String pl = Textos.s("bando.caixa", eq.reservas().size());
		final int pw = font.width(pl) + 14, px = x0 + LARGURA - MARGEM - pw;
		if (placa(g, "plantel", px, y, pw, h, pl, 7, mx, my, () -> abrir(TelaGaletario.noPasso(Passo.GUARDAR))))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.plantel.dica")));

		// quem aprende na vitória: cinco grãos cheios (o bando inteiro) ou um só (quem lutou)
		final boolean divide = minecraft.player != null && Preferencias.de(minecraft.player, Preferencias.DIVIDIR_XP);
		final String dv = Textos.s("bando.dividir");
		final int dw = font.width(dv) + 14 + GRAOS * 7, dx = gx + gw + (px - gx - gw - dw) / 2;
		final boolean mostra = !Simples.ligado() || !divide; // quem já mudou precisa achar o botão para voltar atrás
		final boolean sDv = mostra && placa(g, "dividir", dx, y, dw, h, dv, 6, mx, my,
				() -> ClientPlayNetworking.send(new Preferencias.Mudar(Preferencias.DIVIDIR_XP, !divide)));
		for (int i = 0; mostra && i < GRAOS; i++)
			Galinheiro.sprite(g, divide || i == 0 ? "grao" : "grao_vazio", dx + dw - 5 - (GRAOS - i) * 7, y + 4, 6, 7);
		if (sDv)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(divide ? "bando.dividir.sim" : "bando.dividir.nao")));

		// sem a Pena: como ela volta
		if (eq.recebeuPena() && minecraft.player != null && !minecraft.player.getInventory().contains((ItemStack i) -> i.is(ModItens.PENA_CAPTURA))) {
			final int nx = x0 + LARGURA - 24, ny = y0 - 9;
			final boolean s = toque.ler("sem_pena", nx, ny, 18, 18, mx, my);
			Terreiro.placa(g, nx, ny, 18, 18, s, false);
			item(g, new ItemStack(ModItens.PENA_CAPTURA), nx + 3, ny + 3);
			g.drawString(font, "?", nx + 12, ny + 9, Terreiro.DOURADO, true);
			if (s)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.sem_pena")));
		}
	}

	/** Uma placa do pé, com o texto a partir de {@code recuo}. Devolve se o mouse está nela. */
	private boolean placa(GuiGraphics g, String nome, int x, int y, int w, int h, String txt, int recuo, int mx, int my, Runnable acao) {
		final boolean s = toque.por(nome, x, y, w, h, mx, my, acao);
		Terreiro.placa(g, x, y, w, h, s, true);
		g.drawString(font, txt, x + recuo, y + (h - 8) / 2 + 1, s ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		return s;
	}

	/** Um item em 12 pontos. */
	private static void item(GuiGraphics g, ItemStack item, int x, int y) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.75f, 0.75f);
		g.renderItem(item, 0, 0);
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- mouse e teclas

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final double dy = evento.y() - y0 - TOPO;
		pegou = evento.button() == 0 && evento.x() >= x0 + MARGEM && evento.x() < x0 + MARGEM + LISTA_L && dy >= 0 && dy < equipe().equipe().size() * (VAGA_A + 2) ? lugar(evento.y()) : -1;
		pegouX = evento.x();
		pegouY = evento.y();
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		if (pegou >= 0 && pedida == null && equipe().equipe().size() > 1 && Math.abs(evento.y() - pegouY) > 4)
			levando = true;
		return levando || super.mouseDragged(evento, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		if (levando)
			trocar(pegou, lugar(evento.y()));
		levando = false;
		pegou = -1;
		return super.mouseReleased(evento);
	}

	/** De 1 a 5 e as setas da barra trocam o escolhido também aqui; Shift com a seta o leva para cima ou para baixo; as de lançar e levar fazem o que os botões dizem. */
	@Override
	public boolean keyPressed(KeyEvent evento) {
		final LocalPlayer eu = minecraft.player;
		final Guardado ele = eu == null ? null : Escolhendo.de(eu);
		if (ele != null) {
			final List<Guardado> bando = equipe().equipe();
			if (evento.hasShiftDown() && (evento.isUp() || evento.isDown())) {
				final int i = bando.indexOf(ele);
				trocar(i, i + (evento.isUp() ? -1 : 1));
				return true;
			}
			final int n = TelaRinha.numero(evento.key());
			if (n >= 0 && n < bando.size()) {
				Escolhendo.escolher(eu, bando.get(n));
				return true;
			}
			for (Acoes.Acao a : Arrays.asList(Acoes.lancar(eu, ele), Acoes.levar(eu, ele)))
				if (a.tecla() != null && a.tecla().matches(evento)) {
					a.faz().run();
					return true;
				}
		}
		return super.keyPressed(evento);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (dando && folhas > 1 && dy != 0 && mx > x0 + MARGEM + LISTA_L + MEIO_L) {
			folhear(-Mth.sign(dy));
			return true;
		}
		if (dy == 0 || minecraft.player == null || mx > x0 + MARGEM + LISTA_L)
			return super.mouseScrolled(mx, my, dx, dy);
		Escolhendo.passar(minecraft.player, -Mth.sign(dy));
		return true;
	}

	/** Para o teste automático: está aberto o quadro de dar um item? */
	public boolean testeDando() {
		return dando;
	}
}
