package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O Bando (tecla G), no terreiro (pedido do dono, 21/11): uma tábua grande com a faixa de pano do título e um
 * cartão de pergaminho por galeto (até 5), com o modelo 3D, os elementos, nome, sexo, nível e a XP a tinta. Vagas
 * vazias ficam rebaixadas na madeira. Clicar num galeto abre a ficha ({@link TelaGaleto}); a placa "Golpes" do
 * cartão abre a escolha dos golpes. No pé, as placas do Galetário, do Plantel e a de dividir a XP da vitória. Menos texto: o
 * detalhe aparece ao passar o mouse.
 */
public class TelaEquipe extends TelaBase {
	private static final int CARTAO_L = 66, CARTAO_A = 112, ESPACO = 6, MARGEM = 12;
	/** "Quetzalcocó," tem de caber. */
	private static final int NOME_L = CARTAO_L - 2;
	private static final int LARGURA = MARGEM * 2 + CARTAO_L * EquipeTreinador.VAGAS_EQUIPE + ESPACO * (EquipeTreinador.VAGAS_EQUIPE - 1);
	private static final int ALTURA = 166;

	/** Um grão por vaga do bando, na placa de dividir a XP. */
	private static final int GRAOS = EquipeTreinador.VAGAS_EQUIPE;

	private int x0, y0;
	/** Placa do pé com o mouse em cima: a dica dela sai em baixo, sem tapar o que ela mostra (null = ao lado do mouse). */
	private int[] ancora;

	public TelaEquipe() {
		super(Textos.t("bando.titulo"));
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
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		ancora = null;
		final EquipeTreinador eq = equipe();
		final List<EquipeTreinador.Guardado> lista = eq.equipe();
		Terreiro.tabua(g, x0, y0, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 7,
				Textos.s("bando.titulo") + "  " + lista.size() + "/" + EquipeTreinador.VAGAS_EQUIPE, Terreiro.PANO_VERDE);

		final List<FormattedCharSequence> dica = new ArrayList<>();
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final int x = cartaoX(i), y = cartaoY();
			if (i >= lista.size()) {
				vaga(g, x, y);
				continue;
			}
			cartao(g, lista.get(i), i, x, y, mx, my, dica);
		}

		// escolher o inicial: no meio, sem galetos; por cima dos cartões, para quem capturou um antes de escolher
		if (!eq.escolheuInicial()) {
			final String txt = Textos.s("bando.inicial");
			final int bw = font.width(txt) + 24, bx = x0 + (LARGURA - bw) / 2, by = lista.isEmpty() ? cartaoY() + CARTAO_A / 2 - 10 : y0 - 32;
			Terreiro.botao(g, font, bx, by, bw, 20, txt, toque.por("inicial", bx, by, bw, 20, mx, my, () -> abrir(new TelaInicial())), true);
		}
		pe(g, eq, mx, my, dica);
		if (lista.isEmpty() && eq.escolheuInicial()) {
			final String t = Textos.s("bando.capture");
			g.drawString(font, t, x0 + (LARGURA - font.width(t)) / 2, cartaoY() + CARTAO_A / 2 - 4, Terreiro.SUAVE, true);
		}
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, ancora == null ? mx : ancora[0], ancora == null ? my : ancora[1]);
	}

	/** Para o teste automático: o meio do botão de levar no braço (ou montar) deste cartão. */
	public double[] testeLevar(int i) {
		return new double[] { cartaoX(i) + CARTAO_L - 2 - BotaoLevar.LADO / 2.0, cartaoY() + 1 + BotaoLevar.LADO / 2.0 };
	}

	private void abrir(Screen tela) {
		if (minecraft != null)
			minecraft.setScreen(tela);
	}

	/** Placas do pé: o Galetário à esquerda, a XP dividida no meio e o Plantel à direita. */
	private void pe(GuiGraphics g, EquipeTreinador eq, int mx, int my, List<FormattedCharSequence> dica) {
		final int y = y0 + ALTURA - 24, h = 16;
		final String gal = Textos.s("bando.galetario");
		final int gw = font.width(gal) + 27, gx = x0 + MARGEM;
		final boolean sGal = placa(g, "galetario", gx, y, gw, h, gal, 19, mx, my, () -> abrir(new TelaGaletario()));
		item(g, new ItemStack(Items.BOOK), gx + 4, y + 2);
		if (sGal)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.galetario.dica", GaletocraftClient.TECLA_GALETARIO.getTranslatedKeyMessage())));

		// quem está guardado: daqui só se vê quantos são. A placa mostra como se faz a Caixa, que é por onde se mexe neles
		final String pl = Textos.s("bando.caixa", eq.reservas().size());
		final int pw = font.width(pl) + 14, px = x0 + LARGURA - MARGEM - pw;
		if (placa(g, "plantel", px, y, pw, h, pl, 7, mx, my, () -> abrir(new TelaGuia(Passo.GUARDAR))))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.plantel.dica")));

		// quem aprende na vitória: cinco grãos cheios (o bando inteiro) ou um só (quem lutou)
		final boolean divide = minecraft != null && minecraft.player != null && Preferencias.de(minecraft.player, Preferencias.DIVIDIR_XP);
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
		if (eq.recebeuPena() && minecraft != null && minecraft.player != null
				&& !minecraft.player.getInventory().contains((ItemStack i) -> i.is(ModItens.PENA_CAPTURA))) {
			final int nx = x0 + LARGURA - 26, ny = y0 - 5;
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
		g.drawString(font, txt, x + recuo, y + (h - 8) / 2, s ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		if (s)
			ancora = new int[] { x - 8, y + h + 17 };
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

	/** Vaga vazia: madeira rebaixada com a silhueta apagada de um galo. */
	private void vaga(GuiGraphics g, int x, int y) {
		g.fill(x, y, x + CARTAO_L, y + CARTAO_A, 0x60140A04);
		g.renderOutline(x, y, CARTAO_L, CARTAO_A, 0x60000000);
		g.fill(x + 1, y + CARTAO_A - 1, x + CARTAO_L - 1, y + CARTAO_A, 0x30FFE8C8);
		final int lado = 30;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), x + (CARTAO_L - lado) / 2, y + (CARTAO_A - lado) / 2 - 6, lado,
				lado, 0x50FFE8C8);
		final String t = Textos.s("bando.vaga");
		g.drawString(font, t, x + (CARTAO_L - font.width(t)) / 2, y + CARTAO_A / 2 + 14, 0x80E0C8A0, false);
	}

	/** Cartão de pergaminho: elementos no canto, modelo 3D, nome a tinta, sexo e nível, XP e a placa de golpes. */
	private void cartao(GuiGraphics g, EquipeTreinador.Guardado gd, int i, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Especie esp = DadosGaletocraft.get().especie(gd.especie());
		final Individuo ind = gd.individuo();
		final boolean s = toque.por("galeto" + i, x, y - 2, CARTAO_L, CARTAO_A + 2, mx, my, () -> abrir(new TelaGaleto(this, gd)));
		final int yy = s ? y - 2 : y;
		g.fill(x + 2, yy + 3, x + CARTAO_L + 2, yy + CARTAO_A + 3, 0x60000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, yy, CARTAO_L, CARTAO_A);
		if (s) {
			g.renderOutline(x - 1, yy - 1, CARTAO_L + 2, CARTAO_A + 2, Terreiro.DOURADO);
		}
		// com apelido o nome ocupa duas linhas, e o modelo cede uma
		final List<String> nome = nome(gd, esp);
		final int yNome = yy + CARTAO_A - 43 - (nome.size() - 1) * 10;
		modelo(g, gd.especie(), x + 3, yy + 4, x + CARTAO_L - 3, yNome - 3, mx, my);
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
		final int ultima = nome.size() - 1, daPena = ind.penaDourada() ? Galinheiro.PENA + 1 : 0;
		// a peninha vai no fim do nome; num nome que enche o cartão, no fim da linha do nível
		final boolean penaNoNome = daPena > 0 && font.width(nome.get(ultima)) + daPena <= NOME_L;
		for (int l = 0; l < nome.size(); l++) {
			final int larg = font.width(nome.get(l)), nx = x + (CARTAO_L - larg - (penaNoNome && l == ultima ? daPena : 0)) / 2;
			g.drawString(font, nome.get(l), nx, yNome + l * 10, LivroAntigo.TINTA, false);
			if (penaNoNome && l == ultima)
				Galinheiro.pena(g, gd, nx + larg + 1, yNome + l * 10 - 2);
		}
		final boolean macho = ind.sexo() == Individuo.Sexo.MACHO;
		final String nv = Textos.s("bando.nivel", ind.nivel());
		final int lw = font.width(ind.sexo().simbolo) + 4 + font.width(nv), lx = x + (CARTAO_L - lw - (penaNoNome ? 0 : daPena)) / 2;
		if (!penaNoNome)
			Galinheiro.pena(g, gd, lx + lw + 1, yy + CARTAO_A - 35);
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
		g.fill(bx, by, bx + (int) (bw * Math.max(0, Math.min(1, fr))), by + 3, 0xFFC27A12);
		// placa "Golpes"
		final String gl = Textos.s("bando.golpes");
		final int pw = CARTAO_L - 10, px = x + 5, py = yy + CARTAO_A - 16, ph = 12;
		// quem está pronto para evoluir troca a placa: o que ele mais quer agora é isso (os golpes continuam na página dele)
		final boolean pronto = Evolucao.pronto(gd);
		final boolean sp = toque.por(pronto ? "evoluir" + i : "golpes" + i, px, py, pw, ph, mx, my, () -> abrir(pronto ? new TelaEvolucao(this, gd) : new TelaGolpes(this, gd)));
		// levar no braço ou montar, no canto de cima
		final int lx2 = x + CARTAO_L - BotaoLevar.LADO - 2, ly2 = yy + 3;
		final List<FormattedCharSequence> dicaLevar = new ArrayList<>();
		final boolean sl = BotaoLevar.desenhar(g, font, toque, "levar" + i, gd, lx2, ly2, BotaoLevar.LADO, mx, my, dicaLevar);
		Terreiro.placa(g, px, py, pw, ph, sp, true);
		if (pronto)
			g.renderOutline(px, py, pw, ph, 90 + (int) (70 * Math.sin(System.currentTimeMillis() % 6283 / 300.0)) << 24 | 0xFFC23D);
		g.drawCenteredString(font, pronto ? Textos.s("evolucao.botao") : gl, px + pw / 2, py + 2, sp ? Terreiro.TEXTO_SOBRE : pronto ? Terreiro.DOURADO : Terreiro.TEXTO);
		if (i == 0) {
			// a chapinha do primeiro, pregada na beira do cartão
			final String um = Textos.s("plantel.1");
			final int uw = font.width(um) + 7, ux = x + (CARTAO_L - uw) / 2;
			Terreiro.placa(g, ux, yy - 7, uw, 13, s, true);
			g.drawString(font, um, ux + 4, yy - 4, Terreiro.DOURADO, true);
		}
		if (i == 0 && s && my < yy + 6)
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t("bando.primeiro", GaletocraftClient.TECLA_LANCAR.getTranslatedKeyMessage())));
		else if (sl)
			dica.addAll(dicaLevar);
		else if (sp)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(pronto ? "evolucao.dica" : "bando.golpes.dica")));
		else if (s && my >= by - 2)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("bando.xp.dica")));
		else if (s && (my >= yNome - 1 || toque.escolhida("galeto" + i)))
			dica.addAll(Galinheiro.dicaComPena(font, gd));
	}

	/** O nome dele e, se ele tem apelido, o resto do nome na linha de baixo: "Taturico," / "o Teimoso". Inteiro, só na dica. */
	private List<String> nome(EquipeTreinador.Guardado gd, Especie esp) {
		final String inteiro = Apelidos.nome(gd).getString();
		final int corte = inteiro.indexOf(' ', Apelidos.chamado(gd).length());
		if (corte < 0)
			return List.of(LivroAntigo.caber(font, inteiro, NOME_L));
		final List<String> l = List.of(inteiro.substring(0, corte), inteiro.substring(corte + 1));
		if (l.stream().allMatch(s -> font.width(s) <= NOME_L))
			return l;
		final List<String> outras = LivroAntigo.emDuas(font, inteiro, NOME_L, NOME_L);
		return outras != null ? outras : l.stream().map(s -> LivroAntigo.caber(font, s, NOME_L)).toList();
	}
}
