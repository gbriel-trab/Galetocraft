package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Elemento;
import br.galetocraft.rinha.RedeRinha;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Interface da Rinha (referência do dono: modelos/referencias_jogo/interface_rinha_dono.png).
 * Desenhada por cima do mundo; o treinador fica parado até o fim. Painel "SEU GALETO" (HP, EN, EXP e equipe),
 * painel "ADVERSÁRIO" (HP e equipe) e o painel de baixo com RINHA / GALETOS / ITENS / FUGIR,
 * a caixa da Mira anatômica (Guarda e Pena de Ritmo) e as mensagens do turno.
 */
public class TelaRinha extends TelaBase {
	private static final int NEON = 0xFF2FD4F5, NEON_ESCURO = 0xFF146A86, FUNDO = 0xE80B1820, FUNDO_BOTAO = 0xF0122A36,
			FUNDO_BOTAO_SOBRE = 0xF01C4050, DESATIVADO = 0xFF5A6A72, CIANO = 0xFF52E8FF;
	private static final int VERDE = 0xFF3CE05A, AZUL_EN = 0xFF2FD4F5, ROXO = 0xFFA05CF0;

	private JsonObject estado;
	private String menu = "principal";
	private boolean usarPena;
	private boolean aguardando;
	private final List<Area> areas = new ArrayList<>();

	/** Uma área clicável desenhada neste quadro. */
	private record Area(int x, int y, int w, int h, Runnable acao) {
		boolean contem(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	public TelaRinha(JsonObject estado) {
		super(Component.literal("Rinha"));
		atualizar(estado);
	}

	public void atualizar(JsonObject novo) {
		this.estado = novo;
		this.aguardando = false;
		this.usarPena = false;
		this.menu = novo.get("trocaObrigatoria").getAsBoolean() ? "galetos" : "principal";
	}

	/** Envia a escolha do turno ao servidor (também usado pelo teste automático). */
	public void enviar(String tipo, int indice) {
		if (aguardando)
			return;
		aguardando = true;
		ClientPlayNetworking.send(new RedeRinha.Acao(tipo, indice, usarPena));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		if (evento.key() == 256) { // Esc volta ao menu principal (não sai da Rinha)
			if (!"principal".equals(menu) && !estado.get("trocaObrigatoria").getAsBoolean())
				menu = "principal";
			return true;
		}
		return super.keyPressed(evento);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		// sem escurecer nem desfocar: a Rinha acontece no próprio mundo
	}

	// ------------------------------------------------------------------ desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final JsonObject meu = estado.getAsJsonObject("meu"), adv = estado.getAsJsonObject("adv");
		painelSuperior(g, meu, estado.getAsJsonArray("equipe"), false, mx, my);
		painelSuperior(g, adv, estado.getAsJsonArray("equipeAdv"), true, mx, my);
		painelInferior(g, mx, my);
	}

	private void moldura(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, FUNDO);
		g.renderOutline(x, y, w, h, NEON);
		g.renderOutline(x + 2, y + 2, w - 4, h - 4, NEON_ESCURO);
	}

	private void texto(GuiGraphics g, String s, float x, float y, int cor, float escala) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala, escala);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	private static Elemento elemento(String nome) {
		try {
			return nome == null || nome.isEmpty() ? null : Elemento.valueOf(nome);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private void painelSuperior(GuiGraphics g, JsonObject lado, JsonArray equipe, boolean adversario, int mx, int my) {
		final int corpoL = 178, corpoA = adversario ? 40 : 52, retrato = 40;
		final int xCorpo = adversario ? width - 6 - retrato + 12 - corpoL : 6 + retrato - 12;
		final int yCorpo = 14;
		final int xRetrato = adversario ? width - 6 - retrato : 6;

		// aba do título
		final String aba = adversario ? "ADVERSÁRIO" : "SEU GALETO";
		final int abaL = font.width(aba) + 14;
		final int xAba = adversario ? xCorpo + corpoL - abaL - 22 : xCorpo + 22;
		moldura(g, xAba, 3, abaL, 13);
		g.drawString(font, aba, xAba + 7, 6, BRANCO, false);

		moldura(g, xCorpo, yCorpo, corpoL, corpoA);
		final int xt = adversario ? xCorpo + 8 : xCorpo + 16;
		final int dir = adversario ? xCorpo + corpoL - 16 : xCorpo + corpoL - 8;

		// linha 1: nome, nível, elemento
		g.drawString(font, lado.get("nome").getAsString(), xt, yCorpo + 6, BRANCO, false);
		final String nv = "Nv. " + lado.get("nivel").getAsInt();
		final JsonArray els = lado.getAsJsonArray("elementos");
		final Elemento e0 = els.isEmpty() ? null : elemento(els.get(0).getAsString());
		final String el = e0 == null ? "" : e0.nome + (els.size() > 1 ? "+" : "");
		g.drawString(font, el, dir - font.width(el), yCorpo + 6, e0 == null ? CINZA : 0xFF000000 | e0.cor, false);
		g.drawString(font, nv, dir - font.width(el) - 8 - font.width(nv), yCorpo + 6, BRANCO, false);

		// linha 2: passiva e efeito ativo
		texto(g, "◉ " + lado.get("passiva").getAsString(), xt, yCorpo + 17, 0xFFCFE8F0, 0.7f);
		texto(g, "Sem efeitos ativos", dir - font.width("Sem efeitos ativos") * 0.7f, yCorpo + 17, DESATIVADO, 0.7f);

		// barras
		final int hp = lado.get("hp").getAsInt(), hpMax = lado.get("hpMax").getAsInt();
		int yb = yCorpo + 26;
		barraRotulo(g, "HP", xt, yb, dir, hp / (double) Math.max(1, hpMax), VERDE,
				Math.round(100f * hp / Math.max(1, hpMax)) + "%");
		if (!adversario) {
			yb += 8;
			final int en = lado.get("energia").getAsInt();
			barraRotulo(g, "EN", xt, yb, dir, en / 100.0, AZUL_EN, en + "/100");
			yb += 8;
			barraRotulo(g, "EXP", xt, yb, dir, lado.get("xpFracao").getAsDouble(), ROXO, "");
		}

		// retrato hexagonal (por cima do corpo)
		g.fill(xRetrato + 4, 6, xRetrato + retrato - 4, 6 + retrato, FUNDO);
		g.fill(xRetrato, 10, xRetrato + retrato, 6 + retrato - 4, FUNDO);
		g.renderOutline(xRetrato + 4, 6, retrato - 8, retrato, NEON);
		g.renderOutline(xRetrato, 10, retrato, retrato - 8, NEON);
		g.fill(xRetrato + 1, 11, xRetrato + retrato - 1, 6 + retrato - 5, 0xFF16303C);
		g.fill(xRetrato + 5, 7, xRetrato + retrato - 5, 6 + retrato - 1, 0xFF16303C);
		retrato(g, lado.get("especie").getAsString(), xRetrato + 3, 9, xRetrato + retrato - 3, 6 + retrato - 3,
				adversario ? -200 : width + 200, 0);

		// ícones da equipe
		final int yIcones = yCorpo + corpoA + 1;
		final int n = Math.max(3, equipe.size());
		final int icL = n * 18 + 8;
		final int xIc = adversario ? xCorpo + corpoL - icL - 20 : xCorpo + 20;
		moldura(g, xIc, yIcones, icL, 20);
		for (int i = 0; i < n; i++) {
			final int x = xIc + 5 + i * 18, y = yIcones + 2;
			if (i >= equipe.size()) {
				g.fill(x + 4, y + 6, x + 12, y + 10, 0xFF26404C);
				continue;
			}
			final JsonObject m = equipe.get(i).getAsJsonObject();
			final var item = BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(m.get("especie").getAsString() + "_spawn_egg"));
			g.renderItem(new ItemStack(item), x, y);
			if (m.get("hp").getAsInt() <= 0)
				g.fill(x, y, x + 16, y + 16, 0xB0000000);
			if (m.has("ativo") && m.get("ativo").getAsBoolean())
				g.renderOutline(x - 1, y - 1, 18, 18, CIANO);
		}
	}

	private void barraRotulo(GuiGraphics g, String rotulo, int x, int y, int dir, double fracao, int cor, String valor) {
		texto(g, rotulo, x, y, BRANCO, 0.7f);
		final int xb = x + 16, xf = dir - (valor.isEmpty() ? 0 : 34);
		barra(g, xb, y + 1, xf - xb, 4, fracao, cor);
		if (!valor.isEmpty())
			texto(g, valor, dir - font.width(valor) * 0.7f, y, BRANCO, 0.7f);
	}

	private void painelInferior(GuiGraphics g, int mx, int my) {
		final int x = 8, w = width - 16, h = 58, y = height - 40 - h;
		moldura(g, x, y, w, h);
		final int esqL = (int) (w * 0.46), meioL = (int) (w * 0.27);
		final int xMeio = x + esqL + 4, xDir = xMeio + meioL + 4;
		g.fill(xMeio - 2, y + 4, xMeio - 1, y + h - 4, NEON_ESCURO);
		g.fill(xDir - 2, y + 4, xDir - 1, y + h - 4, NEON_ESCURO);

		switch (menu) {
			case "golpes" -> menuGolpes(g, x + 5, y + 5, esqL - 8, h - 10, mx, my);
			case "galetos" -> menuGaletos(g, x + 5, y + 5, esqL - 8, h - 10, mx, my);
			case "itens" -> menuItens(g, x + 5, y + 5, esqL - 8, h - 10, mx, my);
			default -> menuPrincipal(g, x + 5, y + 5, esqL - 8, h - 10, mx, my);
		}

		// Mira anatômica
		g.drawString(font, "Mira anatômica", xMeio + 4, y + 6, BRANCO, false);
		g.fill(xMeio + 4, y + 16, xMeio + meioL - 6, y + 17, NEON_ESCURO);
		g.pose().pushMatrix();
		g.pose().translate(xMeio + 4, y + 20);
		g.pose().scale(0.75f, 0.75f);
		g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
		g.pose().popMatrix();
		g.drawString(font, "Guarda neutra", xMeio + 20, y + 23, BRANCO, false);
		final int pena = estado.get("penaRitmo").getAsInt();
		final boolean podeUsarPena = pena > 0 && "golpes".equals(menu);
		g.pose().pushMatrix();
		g.pose().translate(xMeio + 4, y + 35);
		g.pose().scale(0.75f, 0.75f);
		g.renderItem(new ItemStack(Items.FEATHER), 0, 0);
		g.pose().popMatrix();
		final String txtPena = "Pena de Ritmo  " + pena + "/1" + (podeUsarPena ? (usarPena ? "  [usar ✔]" : "  [usar]") : "");
		final int yPena = y + 38;
		final boolean sobrePena = podeUsarPena && mx >= xMeio + 20 && mx < xMeio + meioL && my >= yPena - 2 && my < yPena + 10;
		g.drawString(font, txtPena, xMeio + 20, yPena, usarPena ? CIANO : sobrePena ? 0xFFFFFFA0 : BRANCO, false);
		if (podeUsarPena)
			areas.add(new Area(xMeio + 20, yPena - 2, meioL - 22, 12, () -> usarPena = !usarPena));

		// mensagens
		g.drawString(font, "Turno " + estado.get("turno").getAsInt(), xDir + 4, y + 6, CIANO, false);
		final JsonArray log = estado.getAsJsonArray("log");
		final List<FormattedCharSequence> linhas = new ArrayList<>();
		for (JsonElement l : log)
			linhas.addAll(font.split(Component.literal(l.getAsString()), (x + w - 6 - xDir - 4)));
		final int max = 4;
		int yl = y + 18;
		for (int i = Math.max(0, linhas.size() - max); i < linhas.size(); i++) {
			g.drawString(font, linhas.get(i), xDir + 4, yl, i == linhas.size() - 1 ? BRANCO : 0xFFB8C8D0, false);
			yl += 9;
		}
		if (aguardando)
			texto(g, "...", x + w - 14, y + h - 10, CINZA, 1f);
	}

	private void botao(GuiGraphics g, int x, int y, int w, int h, String rotulo, String icone, int corRiscos, boolean ativo,
			int mx, int my, Runnable acao) {
		final boolean sobre = ativo && !aguardando && mx >= x && mx < x + w && my >= y && my < y + h;
		g.fill(x, y, x + w, y + h, sobre ? FUNDO_BOTAO_SOBRE : FUNDO_BOTAO);
		g.renderOutline(x, y, w, h, sobre ? CIANO : NEON);
		int xt = x + 5;
		if (icone != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + icone),
					x + 3, y + (h - 16) / 2, 16, 16);
			xt = x + 22;
		}
		g.drawString(font, rotulo, xt, y + (h - 8) / 2, ativo ? BRANCO : DESATIVADO, false);
		if (corRiscos != 0)
			for (int i = 0; i < 3; i++) {
				final int rx = x + w - 18 + i * 4;
				for (int k = 0; k < 6; k++)
					g.fill(rx + (5 - k) / 2, y + h - 9 + k, rx + (5 - k) / 2 + 2, y + h - 8 + k, corRiscos);
			}
		if (ativo)
			areas.add(new Area(x, y, w, h, acao));
	}

	private void menuPrincipal(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bw = (w - 4) / 2, bh = (h - 4) / 2;
		botao(g, x, y, bw, bh, "RINHA", "garras", 0xFFE03030, true, mx, my, () -> menu = "golpes");
		botao(g, x + bw + 4, y, bw, bh, "GALETOS", "galo", 0xFFF0C030, true, mx, my, () -> menu = "galetos");
		botao(g, x, y + bh + 4, bw, bh, "ITENS", "bolsa", 0xFFA05CF0, true, mx, my, () -> menu = "itens");
		botao(g, x + bw + 4, y + bh + 4, bw, bh, "FUGIR", "fugir", 0xFF3CE05A, true, mx, my, () -> enviar("fugir", 0));
	}

	private void menuGolpes(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray golpes = estado.getAsJsonArray("golpes");
		final int bw = (w - 4) / 2, bh = (h - 8) / 3;
		for (int i = 0; i < 6; i++) {
			final int bx = x + (i % 2) * (bw + 4), by = y + (i / 2) * (bh + 4);
			if (i == 5 || i >= golpes.size()) {
				botao(g, bx, by, bw, bh, "Voltar", null, 0, true, mx, my, () -> menu = "principal");
				break;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final boolean pode = gp.get("pode").getAsBoolean();
			final int k = i;
			botao(g, bx, by, bw, bh, "", null, 0, pode, mx, my, () -> enviar("golpe", k));
			final Elemento e = elemento(gp.get("elemento").getAsString());
			String nome = gp.get("nome").getAsString();
			final String en = gp.get("energia").getAsInt() + " En";
			final int maxNome = bw - 10 - (int) (font.width(en) * 0.7f);
			while (font.width(nome) > maxNome && nome.length() > 3)
				nome = nome.substring(0, nome.length() - 2) + "…";
			g.drawString(font, nome, bx + 4, by + (bh - 8) / 2, !pode ? DESATIVADO : e == null ? BRANCO : 0xFF000000 | e.cor, false);
			texto(g, en, bx + bw - 4 - font.width(en) * 0.7f, by + (bh - 6) / 2f, pode ? 0xFFB8C8D0 : DESATIVADO, 0.7f);
		}
	}

	private void menuGaletos(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray equipe = estado.getAsJsonArray("equipe");
		final boolean obrigatoria = estado.get("trocaObrigatoria").getAsBoolean();
		final int bw = (w - 4) / 2, bh = (h - 4) / 2;
		for (int i = 0; i < 4; i++) {
			final int bx = x + (i % 2) * (bw + 4), by = y + (i / 2) * (bh + 4);
			if (i >= equipe.size()) {
				if (!obrigatoria)
					botao(g, bx, by, bw, bh, "Voltar", null, 0, true, mx, my, () -> menu = "principal");
				break;
			}
			final JsonObject m = equipe.get(i).getAsJsonObject();
			final boolean vivo = m.get("hp").getAsInt() > 0, ativo = m.get("ativo").getAsBoolean();
			final int k = i;
			botao(g, bx, by, bw, bh, "", null, 0, vivo && !ativo, mx, my, () -> enviar("troca", k));
			final var item = BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(m.get("especie").getAsString() + "_spawn_egg"));
			g.renderItem(new ItemStack(item), bx + 2, by + (bh - 16) / 2);
			g.drawString(font, m.get("nome").getAsString(), bx + 20, by + 3, vivo ? BRANCO : DESATIVADO, false);
			final String info = (ativo ? "em campo · " : "") + "Nv. " + m.get("nivel").getAsInt() + " · HP " + m.get("hp").getAsInt()
					+ "/" + m.get("hpMax").getAsInt();
			texto(g, info, bx + 20, by + bh - 9, vivo ? 0xFFB8C8D0 : DESATIVADO, 0.7f);
		}
	}

	private void menuItens(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bw = w, bh = (h - 4) / 2;
		final boolean tem = estado.get("temPenaCaptura").getAsBoolean() && estado.get("selvagem").getAsBoolean();
		final String rotulo = tem ? "Pena de Captura (Nv. " + estado.get("nivelPenaCaptura").getAsInt() + ")" : "Sem itens";
		botao(g, x, y, bw, bh, rotulo, null, 0, tem, mx, my, () -> enviar("captura", 0));
		botao(g, x, y + bh + 4, bw, bh, "Voltar", null, 0, true, mx, my, () -> menu = "principal");
	}

	// ------------------------------------------------------------------ cliques

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (aguardando)
			return true;
		for (int i = areas.size() - 1; i >= 0; i--)
			if (areas.get(i).contem(evento.x(), evento.y())) {
				areas.get(i).acao().run();
				return true;
			}
		return true;
	}

	public JsonObject estado() {
		return estado;
	}

	public boolean aguardando() {
		return aguardando;
	}

	/** Para o teste automático: abrir um submenu. */
	public void abrirMenu(String nome) {
		this.menu = nome;
	}
}
