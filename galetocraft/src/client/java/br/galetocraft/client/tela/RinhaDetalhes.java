package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Nomes;
import br.galetocraft.rinha.Regiao;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O livro de Detalhes da Rinha (tecla D), separado da TelaRinha (21/11): fitas "Seu galeto", "Adversário",
 * "Como jogar" e "Fechar"; a ficha do galeto em campo (prancha, corpo, atributos e golpes) e as dicas.
 */
final class RinhaDetalhes {
	private final TelaRinha t;

	RinhaDetalhes(TelaRinha t) {
		this.t = t;
	}

	// ------------------------------------------------------------------ janela de Detalhes

	void janelaDetalhes(GuiGraphics g, int mx, int my) {
		t.inicioAreasJanela = t.areas.size();
		g.fill(0, 0, t.width, t.height, 0xB0140A05);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, t.fonte(), t.width, t.height, "Rinha");

		// fitas marcadoras: as três abas e fechar
		final String[][] abas = { { "meu", "Seu galeto" }, { "adv", "Adversário" }, { "ajuda", "Como jogar" }, { null, "Fechar ✕" } };
		final int[] cores = { LivroAntigo.FITA_VERDE, LivroAntigo.FITA_VERMELHA, LivroAntigo.FITA_DOURADA, Terreiro.PANO_MARROM };
		int fx = lv.pd() - 6;
		for (int i = abas.length - 1; i >= 0; i--) {
			final int fw = t.fonte().width(abas[i][1]) + 12;
			fx -= fw;
			final boolean ativa = abas[i][0] != null && abas[i][0].equals(t.aba);
			final boolean s = mx >= fx && mx < fx + fw && my >= lv.y() + 2 && my < lv.y() + 22;
			LivroAntigo.fita(g, t.fonte(), fx, lv.y() + 2, fw, ativa ? 17 : s ? 15 : 13, cores[i], abas[i][1], ativa || s);
			final String id = abas[i][0];
			t.areas.add(new TelaRinha.Area(fx, lv.y() + 2, fw, 20, () -> t.aba = id));
			fx -= 4;
		}

		final int ex = lv.pe() + 8, ey = lv.py() + 7, ew = lv.meio() - lv.pe() - 16, eh = lv.ph() - 22;
		final int dx = lv.meio() + 8, dw = lv.pd() - lv.meio() - 16;
		switch (t.aba) {
			case "ajuda" -> {
				comoJogar(g, ex, ey, ew, eh, 0, mx, my);
				comoJogar(g, dx, ey, dw, eh, 5, mx, my);
			}
			case "adv" -> detalhesGaleto(g, t.estado.getAsJsonObject("adv"), false, ex, ey, ew, dx, dw, eh, mx, my);
			default -> detalhesGaleto(g, t.estado.getAsJsonObject("meu"), true, ex, ey, ew, dx, dw, eh, mx, my);
		}
		LivroAntigo.numeroPagina(g, t.fonte(), (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, "ajuda".equals(t.aba) ? "1" : "Galeto");
		LivroAntigo.numeroPagina(g, t.fonte(), (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, "ajuda".equals(t.aba) ? "2" : "Golpes");
	}

	/** Seu galeto ou o adversário como página dupla do livro: prancha e corpo à esquerda, atributos e golpes à direita. */
	private void detalhesGaleto(GuiGraphics g, JsonObject lado, boolean meu, int x, int y, int w, int dx, int dw, int h, int mx, int my) {
		final int tinta = LivroAntigo.TINTA, suave = LivroAntigo.TINTA_SUAVE, vermelha = LivroAntigo.TINTA_VERMELHA;
		// cabeçalho: nível e raridade, nome grande, elementos
		final String nv = "Nv " + lado.get("nivel").getAsInt();
		g.drawString(t.fonte(), nv, x, y, vermelha, false);
		final String rar = Nomes.raridade(lado.get("raridade").getAsString());
		g.drawString(t.fonte(), rar, x + w - t.fonte().width(rar), y, suave, false);
		final String nome = lado.get("nome").getAsString();
		final int esc = t.fonte().width(nome) * 2 <= w - 12 ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(esc, esc);
		g.drawString(t.fonte(), nome, 0, 0, tinta, false);
		g.pose().popMatrix();
		final String sexo = lado.has("sexo") ? lado.get("sexo").getAsString() : "";
		g.drawString(t.fonte(), sexo, x + t.fonte().width(nome) * esc + 4, y + 12 + 9 * esc - 9, "♂".equals(sexo) ? LivroAntigo.TINTA_AZUL : LivroAntigo.TINTA_ROSA, false);
		int cy = y + 12 + 9 * esc + 4;
		int ix = x;
		for (JsonElement el : lado.getAsJsonArray("elementos")) {
			final Elemento e = TelaRinha.elemento(el.getAsString());
			if (e == null)
				continue;
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ix, cy - 2, 12, 12);
				ix += 14;
			}
			g.drawString(t.fonte(), e.nome, ix, cy, LivroAntigo.tinta(e), false);
			ix += t.fonte().width(e.nome) + 8;
		}
		cy += 13;

		// rodapé da página: passiva e t.estado
		final int yPassiva = y + h - 10;
		final String passiva = "◆ " + lado.get("passiva").getAsString();
		g.drawString(t.fonte(), LivroAntigo.caber(t.fonte(), passiva, w), x, yPassiva, vermelha, false);
		t.dica(g, mx, my, x, yPassiva - 1, w, 10, passiva, lado.get("passivaDescricao").getAsString());
		final String est = Nomes.estado(lado.get("estado").getAsString());
		int baseQuadro = yPassiva - 4;
		if (!est.isEmpty()) {
			g.drawString(t.fonte(), "Estado: " + est, x, yPassiva - 11, 0xFF9A3A10, false);
			t.dica(g, mx, my, x, yPassiva - 12, w, 10, est, lado.get("estadoDescricao").getAsString());
			baseQuadro -= 11;
		}

		// prancha com o modelo (metade esquerda) e o corpo com a pressão de cada parte (metade direita)
		final int pw = w - 60;
		LivroAntigo.prancha(g, x, cy, pw, baseQuadro - cy, suave);
		TelaBase.modelo(g, lado.get("especie").getAsString(), x + 3, cy + 3, x + pw - 3, baseQuadro - 3, x + pw / 2, (cy + baseQuadro) / 2, 0.92f);
		final int cx0 = x + pw + 4;
		// o corpo com a pressão só existe com a Mira ligada (desligada desde 03/12)
		final int[] pres = RinhaSilhueta.pressoes(lado);
		if (t.comMira())
			g.drawString(t.fonte(), "Corpo", cx0, cy, vermelha, false);
		final int sob = !t.comMira() ? -1
				: RinhaSilhueta.corpo(g, cx0, cy + 11, 2, pres, lado.get("rompida").getAsInt(), -1, -1, mx, my, true);
		if (sob >= 0) {
			final Regiao r = Regiao.values()[sob];
			t.dica(g, mx, my, cx0, cy + 11, 52, 52, r.nome + " · pressão " + pres[sob] + "/100",
					sob == lado.get("rompida").getAsInt() ? RinhaSilhueta.cap(r.rompida()) + ": " + r.textoRuptura() + "." : "Com 50 fica exposta (+15% de dano); com 100 rompe: " + r.textoRupturaCurto() + ".");
		}

		// página da direita
		int ry = y;
		if (meu) {
			g.drawString(t.fonte(), "Atributos", dx, ry, vermelha, false);
			ry += 11;
			final JsonArray atrs = lado.getAsJsonArray("atributos");
			for (int i = 0; i < atrs.size(); i++) {
				final JsonObject a = atrs.get(i).getAsJsonObject();
				final int valor = a.get("valor").getAsInt();
				g.drawString(t.fonte(), a.get("sigla").getAsString(), dx, ry, tinta, false);
				final String v = String.valueOf(valor);
				g.drawString(t.fonte(), v, dx + 44 - t.fonte().width(v), ry, tinta, false);
				final int bx = dx + 48, bw = dw - 48;
				g.fill(bx, ry + 2, bx + bw, ry + 6, 0x30A0783C);
				g.renderOutline(bx, ry + 2, bw, 4, 0xFFC8AC80);
				g.fill(bx + 1, ry + 3, bx + 1 + (int) ((bw - 2) * Math.min(1, valor / 150.0)), ry + 5, i == 0 ? LivroAntigo.TINTA_VERDE : 0xFFA0521A);
				ry += 10;
			}
			ry += 4;
			g.drawString(t.fonte(), "Golpes", dx, ry, vermelha, false);
			ry += 11;
			listaGolpes(g, t.estado.getAsJsonArray("golpes"), -1, dx, ry, dw, y + h, mx, my);
		} else {
			final JsonArray vistos = lado.has("golpesVistos") ? lado.getAsJsonArray("golpesVistos") : new JsonArray();
			final int total = lado.has("totalGolpes") ? lado.get("totalGolpes").getAsInt() : 5;
			g.drawString(t.fonte(), "Golpes vistos", dx, ry, vermelha, false);
			final String cont = vistos.size() + "/" + total;
			g.drawString(t.fonte(), cont, dx + dw - t.fonte().width(cont), ry, suave, false);
			ry += 11;
			ry = listaGolpes(g, vistos, total, dx, ry, dw, y + h, mx, my) + 6;
			if (lado.has("habito")) {
				g.drawString(t.fonte(), "Jeito de brigar", dx, ry, vermelha, false);
				ry += 11;
				ry = paragrafo(g, lado.get("habito").getAsString(), dx, ry, dw, y + h, tinta) + 6;
			}
			paragrafo(g, "Os atributos só aparecem depois da captura.", dx, ry, dw, y + h, LivroAntigo.SEPIA);
		}
	}

	/** Texto corrido até {@code limite}; o que não couber inteiro não aparece. Devolve o y logo abaixo. */
	private int paragrafo(GuiGraphics g, String texto, int x, int y, int w, int limite, int cor) {
		final var linhas = t.fonte().split(Component.literal(texto), w);
		if (y + 10 * linhas.size() - 1 > limite)
			return y;
		for (FormattedCharSequence l : linhas) {
			g.drawString(t.fonte(), l, x, y, cor, false);
			y += 10;
		}
		return y;
	}

	/**
	 * Golpes escritos a tinta, um por linha: filete na cor do elemento, nome e fôlego. Com {@code total} maior que a
	 * lista, completa com "????". Detalhe ao passar o mouse. Devolve o y logo abaixo.
	 */
	private int listaGolpes(GuiGraphics g, JsonArray golpes, int total, int x, int y, int w, int limite, int mx, int my) {
		final int n = Math.max(golpes.size(), total), lh = 12;
		for (int i = 0; i < n && y + 10 <= limite; i++, y += lh) {
			final boolean s = mx >= x && mx < x + w && my >= y - 1 && my < y + lh - 1;
			if (i >= golpes.size()) {
				g.fill(x, y, x + 2, y + 8, LivroAntigo.SEPIA_CLARA);
				g.drawString(t.fonte(), "????", x + 6, y, LivroAntigo.SEPIA, false);
				t.dica(g, mx, my, x, y - 1, w, lh, "Golpe desconhecido", "Ele ainda não usou este golpe nesta Rinha.");
				continue;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final Elemento e = TelaRinha.elemento(gp.get("elemento").getAsString());
			final int cor = e == null ? LivroAntigo.TINTA_SUAVE : LivroAntigo.tinta(e);
			if (s)
				g.fill(x - 2, y - 1, x + w + 2, y + 9, 0x30A0783C);
			g.fill(x, y, x + 2, y + 8, cor);
			final String en = gp.get("energia").getAsInt() > 0 ? gp.get("energia").getAsInt() + " " + Nomes.SIGLA_FOLEGO : "—";
			g.drawString(t.fonte(), en, x + w - t.fonte().width(en), y, LivroAntigo.TINTA_SUAVE, false);
			g.drawString(t.fonte(), LivroAntigo.caber(t.fonte(), gp.get("nome").getAsString(), w - 10 - t.fonte().width(en)), x + 6, y, cor, false);
			t.dica(g, mx, my, x, y - 1, w, lh, gp.get("nome").getAsString(),
					(e == null ? "Sem elemento" : e.nome) + " · " + TelaRinha.categoria(gp.get("categoria").getAsString())
							+ (gp.get("poder").getAsInt() > 0 ? " · poder " + gp.get("poder").getAsInt() : "") + " · " + en,
					gp.get("descricao").getAsString());
		}
		return y;
	}

	private static final String CONCENTRA = "+" + br.galetocraft.dados.Regras.ENERGIA_CONCENTRACAO + " de fôlego";
	private static final Object[][] DICAS_RINHA = {
			{ "rinha/garras", "Atacar", "Escolha um golpe", "Toque em RINHA (tecla 1). Passe o mouse num golpe para ler o que ele faz. Golpes fortes gastam mais fôlego." },
			{ new ItemStack(Items.WHEAT), Nomes.FOLEGO, "+20 por rodada", "Todo galeto entra em campo com 100 de fôlego e recupera 20 por rodada. A Concentração não gasta nada, dá " + CONCENTRA + " e tem 50% de chance de tirar um estado negativo." },
			{ new ItemStack(Items.CLOCK), "Duração", "Ataques, golpes ou rodadas", "\"2 próximos ataques\" conta quando ele ataca. \"2 próximos golpes recebidos\" conta quando ele apanha. \"2 rodadas\" conta no fim de cada rodada, a partir da próxima." },
			{ new ItemStack(Items.BLAZE_POWDER), "Elementos", "Vantagem dobra o dano", "Cada elemento vence dois e teme dois (roda no Galetário, tecla H). Vantagem: dano ×2. Desvantagem: metade. Em desvantagem, troque." },
			{ new ItemStack(Items.SPIDER_EYE), "Estados", "Um de cada vez", "Chamusca: −10% do Vigor por rodada e −25% de dano. Veneno: 10%, 20%, 30%. Afogamento: perde fôlego. Tontura: 25% de errar. Choque: 25% de perder a vez." },
			{ new ItemStack(Items.TRIPWIRE_HOOK), "Armadilha e Preso", "Cuidado com o terreiro", "Armadilha pega quem atacar ou entrar naquele lado e gasta 1 carga. Galeto Preso não troca nem esquiva até soltar, mas usa os golpes normalmente." },
			{ new ItemStack(Items.GOAT_HORN), "Torcida e Embalo", "Encha e solte", "Golpe que o bando ainda não usou nesta Rinha: +20. Perder um galeto: +50. Super eficaz, golpe forte, esquiva, estado e nocaute: +10. Cheia, ligue EMBALO e ataque: age primeiro, +50% de dano e sem esquiva. Ela passa de uma Rinha para outra." },
			{ new ItemStack(Items.SPYGLASS), "Ler o adversário", "Cada um tem um jeito", "A aba Adversário conta como a espécie briga: descubra o ponto fraco e aproveite. Mestre em desvantagem de elemento troca de galeto. Cada vitória dá Têmpera a quem lutou." },
			{ "rinha/galo", "Trocar", "Gasta a rodada", "Toque em GALETOS (tecla 2). Trocar gasta a rodada; quem entra começa com 100 de fôlego." },
			{ new ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), "Capturar e fugir", "Só contra indomados", "ITENS (tecla 3): use a Pena de Captura; a chance aumenta com o Vigor do indomado baixo ou se ele estiver em Choque. FUGIR (tecla 4) sempre funciona." } };

	/** Como jogar: 5 dicas por página, cada uma com ícone, título e uma frase; o resto ao passar o mouse. */
	private void comoJogar(GuiGraphics g, int x, int y, int w, int h, int inicio, int mx, int my) {
		final int lh = Math.min(34, h / 5);
		for (int k = 0; k < 5 && inicio + k < DICAS_RINHA.length; k++) {
			final Object[] q = DICAS_RINHA[inicio + k];
			final int qy = y + k * lh;
			final boolean s = mx >= x && mx < x + w && my >= qy && my < qy + lh - 2;
			if (s)
				g.fill(x - 3, qy - 2, x + w + 3, qy + lh - 3, 0x30A0783C);
			t.icone(g, q[0], x, qy + 2, 16);
			g.drawString(t.fonte(), (String) q[1], x + 22, qy + 1, LivroAntigo.TINTA_VERMELHA, false);
			g.drawString(t.fonte(), LivroAntigo.caber(t.fonte(), (String) q[2], w - 22), x + 22, qy + 12, LivroAntigo.TINTA, false);
			if (k < 4)
				g.fill(x + 22, qy + lh - 4, x + w, qy + lh - 3, 0x40A0783C);
			if (s)
				t.dica(g, mx, my, x, qy, w, lh - 2, (String) q[1], (String) q[3]);
		}
	}
}
