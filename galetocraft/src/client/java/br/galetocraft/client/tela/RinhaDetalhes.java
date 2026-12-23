package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Regiao;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O livro de Detalhes da Rinha (tecla D), separado da TelaRinha (21/11): fitas "Seu galeto", "Adversário",
 * "Como jogar" e "Fechar"; a ficha do galeto em campo (prancha, corpo, atributos e golpes) e as dicas.
 */
final class RinhaDetalhes {
	private final TelaRinha t;
	private final Lingua lingua = Lingua.daTela();
	/** "Como jogar": cinco dicas por página. */
	private final List<Dica> dicas = List.of(
			dica("rinha/garras", "atacar", Textos.s("botao.rinha")),
			dica(new ItemStack(Items.WHEAT), "folego", Aprendizado.get().quemAprende("concentracao").get(0).item().nome(lingua), Regras.ENERGIA_CONCENTRACAO),
			dica(new ItemStack(Items.CLOCK), "duracao"),
			dica(new ItemStack(Items.BLAZE_POWDER), "elementos", GaletocraftClient.TECLA_GALETARIO.getTranslatedKeyMessage().getString()),
			dica(new ItemStack(Items.SPIDER_EYE), "estados"),
			dica(new ItemStack(Items.TRIPWIRE_HOOK), "armadilha"),
			dica(new ItemStack(Items.GOAT_HORN), "torcida"),
			dica(new ItemStack(Items.SPYGLASS), "adversario"),
			dica("rinha/galo", "trocar", Textos.s("botao.galetos")),
			dica(new ItemStack(ModItens.PENA_CAPTURA), "capturar", Textos.s("botao.itens"), Textos.s("botao.fugir")));

	/** Uma dica de "Como jogar": ícone, título, uma frase e o texto inteiro ao passar o mouse. */
	private record Dica(Object icone, String titulo, String frase, String texto) {}

	/** As lacunas são os nomes de botão e de golpe, para a dica dizer sempre o mesmo que a tela. */
	private static Dica dica(Object icone, String chave, Object... lacunas) {
		return new Dica(icone, Textos.s("dica." + chave), Textos.s("dica." + chave + ".frase"), Textos.s("dica." + chave + ".texto", lacunas));
	}

	RinhaDetalhes(TelaRinha t) {
		this.t = t;
	}

	// ------------------------------------------------------------------ janela de Detalhes

	void janelaDetalhes(GuiGraphics g, int mx, int my) {
		t.inicioAreasJanela = t.areas.size();
		g.fill(0, 0, t.width, t.height, 0xB0140A05);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, t.fonte(), t.width, t.height, Textos.s("detalhes.livro"));

		// fitas marcadoras: as três abas e fechar
		final String[][] abas = { { "meu", Textos.s("detalhes.meu") }, { "adv", Textos.s("detalhes.adversario") },
				{ "ajuda", Textos.s("detalhes.ajuda") }, { null, Textos.s("tela.fechar") } };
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
		LivroAntigo.numeroPagina(g, t.fonte(), (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, "ajuda".equals(t.aba) ? "1" : Textos.s("detalhes.galeto"));
		LivroAntigo.numeroPagina(g, t.fonte(), (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, "ajuda".equals(t.aba) ? "2" : Textos.s("tela.golpes"));
	}

	/** Seu galeto ou o adversário como página dupla do livro: prancha e corpo à esquerda, atributos e golpes à direita. */
	private void detalhesGaleto(GuiGraphics g, JsonObject lado, boolean meu, int x, int y, int w, int dx, int dw, int h, int mx, int my) {
		final int tinta = LivroAntigo.TINTA, suave = LivroAntigo.TINTA_SUAVE, vermelha = LivroAntigo.TINTA_VERMELHA;
		final Especie esp = DadosGaletocraft.get().especie(lado.get("especie").getAsString());
		// cabeçalho: nível e raridade, nome grande, elementos
		final String nv = Textos.s("tela.nivel", lado.get("nivel").getAsInt());
		g.drawString(t.fonte(), nv, x, y, vermelha, false);
		final String rar = Nomes.raridade(lingua, lado.get("raridade").getAsString());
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
			g.drawString(t.fonte(), e.nome(lingua), ix, cy, LivroAntigo.tinta(e), false);
			ix += t.fonte().width(e.nome(lingua)) + 8;
		}
		cy += 13;

		// rodapé da página: passiva e t.estado
		final int yPassiva = y + h - 10;
		final String passiva = "◆ " + esp.passiva(lingua);
		g.drawString(t.fonte(), LivroAntigo.caber(t.fonte(), passiva, w), x, yPassiva, vermelha, false);
		t.dica(g, mx, my, x, yPassiva - 1, w, 10, passiva, esp.passivaDescricao(lingua));
		final String estado = lado.get("estado").getAsString(), est = Nomes.estado(lingua, estado);
		int baseQuadro = yPassiva - 4;
		if (!est.isEmpty()) {
			g.drawString(t.fonte(), Textos.s("detalhes.estado", est), x, yPassiva - 11, 0xFF9A3A10, false);
			t.dica(g, mx, my, x, yPassiva - 12, w, 10, est, Nomes.estadoTexto(lingua, estado));
			baseQuadro -= 11;
		}

		// prancha com o modelo (metade esquerda) e o corpo com a pressão de cada parte (metade direita)
		final int pw = w - 60;
		LivroAntigo.prancha(g, x, cy, pw, baseQuadro - cy, suave);
		TelaBase.modelo(g, esp.id(), x + 3, cy + 3, x + pw - 3, baseQuadro - 3, x + pw / 2, (cy + baseQuadro) / 2, 0.92f);
		final int cx0 = x + pw + 4;
		// o corpo com a pressão só existe com a Mira ligada (desligada desde 03/12)
		final int[] pres = RinhaSilhueta.pressoes(lado);
		if (t.comMira())
			g.drawString(t.fonte(), Textos.s("detalhes.corpo"), cx0, cy, vermelha, false);
		final int sob = !t.comMira() ? -1
				: RinhaSilhueta.corpo(g, cx0, cy + 11, 2, pres, lado.get("rompida").getAsInt(), -1, -1, mx, my, true);
		if (sob >= 0) {
			final String parte = "detalhes.corpo." + Regiao.values()[sob].name().toLowerCase(Locale.ROOT);
			t.dica(g, mx, my, cx0, cy + 11, 52, 52, Textos.s(parte, pres[sob]),
					Textos.s(parte + (sob == lado.get("rompida").getAsInt() ? ".rompida" : ".exposta")));
		}

		// página da direita
		int ry = y;
		if (meu) {
			g.drawString(t.fonte(), Textos.s("detalhes.atributos"), dx, ry, vermelha, false);
			ry += 11;
			final JsonArray atrs = lado.getAsJsonArray("atributos");
			for (int i = 0; i < atrs.size(); i++) {
				final JsonObject a = atrs.get(i).getAsJsonObject();
				final int valor = a.get("valor").getAsInt();
				g.drawString(t.fonte(), Atributo.values()[i].sigla(lingua), dx, ry, tinta, false);
				final String v = String.valueOf(valor);
				g.drawString(t.fonte(), v, dx + 44 - t.fonte().width(v), ry, tinta, false);
				final int bx = dx + 48, bw = dw - 48;
				g.fill(bx, ry + 2, bx + bw, ry + 6, 0x30A0783C);
				g.renderOutline(bx, ry + 2, bw, 4, 0xFFC8AC80);
				g.fill(bx + 1, ry + 3, bx + 1 + (int) ((bw - 2) * Math.min(1, valor / 150.0)), ry + 5, i == 0 ? LivroAntigo.TINTA_VERDE : 0xFFA0521A);
				ry += 10;
			}
			ry += 4;
			g.drawString(t.fonte(), Textos.s("tela.golpes"), dx, ry, vermelha, false);
			ry += 11;
			listaGolpes(g, t.estado.getAsJsonArray("golpes"), -1, dx, ry, dw, y + h, mx, my);
		} else {
			final JsonArray vistos = lado.has("golpesVistos") ? lado.getAsJsonArray("golpesVistos") : new JsonArray();
			final int total = lado.has("totalGolpes") ? lado.get("totalGolpes").getAsInt() : 5;
			g.drawString(t.fonte(), Textos.s("detalhes.vistos"), dx, ry, vermelha, false);
			final String cont = vistos.size() + "/" + total;
			g.drawString(t.fonte(), cont, dx + dw - t.fonte().width(cont), ry, suave, false);
			ry += 11;
			ry = listaGolpes(g, vistos, total, dx, ry, dw, y + h, mx, my) + 6;
			if (lado.has("habito")) {
				g.drawString(t.fonte(), Textos.s("detalhes.briga"), dx, ry, vermelha, false);
				ry += 11;
				ry = paragrafo(g, lado.get("habito").getAsBoolean() ? esp.habito(lingua) : Textos.s("detalhes.briga.novo"), dx, ry, dw, y + h, tinta) + 6;
			}
			paragrafo(g, Textos.s("detalhes.sem_atributos"), dx, ry, dw, y + h, LivroAntigo.SEPIA);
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
				t.dica(g, mx, my, x, y - 1, w, lh, Textos.s("detalhes.golpe_oculto"), Textos.s("detalhes.golpe_oculto.dica"));
				continue;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final Elemento e = TelaRinha.elemento(gp.get("elemento").getAsString());
			final int cor = e == null ? LivroAntigo.TINTA_SUAVE : LivroAntigo.tinta(e);
			if (s)
				g.fill(x - 2, y - 1, x + w + 2, y + 9, 0x30A0783C);
			g.fill(x, y, x + 2, y + 8, cor);
			final String id = gp.get("id").getAsString(), nome = Textos.dado(lingua, "golpe." + id, gp.get("nome").getAsString());
			final String en = TelaBase.custo(gp.get("energia").getAsInt(), "—");
			g.drawString(t.fonte(), en, x + w - t.fonte().width(en), y, LivroAntigo.TINTA_SUAVE, false);
			g.drawString(t.fonte(), LivroAntigo.caber(t.fonte(), nome, w - 10 - t.fonte().width(en)), x + 6, y, cor, false);
			t.dica(g, mx, my, x, y - 1, w, lh, nome,
					TelaBase.fatos(e == null ? Textos.s("tela.sem_elemento") : e.nome(lingua), Nomes.categoria(lingua, gp.get("categoria").getAsString()),
							TelaBase.poder(gp.get("poder").getAsInt()), en),
					Textos.dado(lingua, "golpe." + id + ".efeito", gp.get("descricao").getAsString()));
		}
		return y;
	}

	/** Como jogar: 5 dicas por página, cada uma com ícone, título e uma frase; o resto ao passar o mouse. */
	private void comoJogar(GuiGraphics g, int x, int y, int w, int h, int inicio, int mx, int my) {
		final int lh = Math.min(34, h / 5);
		for (int k = 0; k < 5 && inicio + k < dicas.size(); k++) {
			final Dica q = dicas.get(inicio + k);
			final int qy = y + k * lh;
			final boolean s = mx >= x && mx < x + w && my >= qy && my < qy + lh - 2;
			if (s)
				g.fill(x - 3, qy - 2, x + w + 3, qy + lh - 3, 0x30A0783C);
			t.icone(g, q.icone(), x, qy + 2, 16);
			g.drawString(t.fonte(), q.titulo(), x + 22, qy + 1, LivroAntigo.TINTA_VERMELHA, false);
			g.drawString(t.fonte(), LivroAntigo.caber(t.fonte(), q.frase(), w - 22), x + 22, qy + 12, LivroAntigo.TINTA, false);
			if (k < 4)
				g.fill(x + 22, qy + lh - 4, x + w, qy + lh - 3, 0x40A0783C);
			if (s)
				t.dica(g, mx, my, x, qy, w, lh - 2, q.titulo(), q.texto());
		}
	}
}
