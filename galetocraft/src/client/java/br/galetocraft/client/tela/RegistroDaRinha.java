package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O registro da Rinha, para qualquer um acompanhar: uma frase por vez, numa faixa com a cara de quem ela fala, o nome do seu galeto em
 * verde, o do outro em vermelho e o número do golpe bem grande. Tudo o que já passou fica num pergaminho, por rodada.
 */
final class RegistroDaRinha {
	/** De quem a frase fala: do seu, do outro, ou de nenhum dos dois. */
	private enum Lado { MEU, DELE, NENHUM }

	/** Um nome e de que lado ele está. */
	private record Nome(String nome, Lado lado, String especie) {}

	/**
	 * Uma frase.
	 *
	 * @param numero quanto Vigor saiu ou voltou (0 = nada)
	 */
	private record Linha(int rodada, String texto, List<Nome> nomes, int numero, boolean cura) {
		/** Quem aparece primeiro na frase. */
		@Nullable Nome quem() {
			Nome melhor = null;
			int onde = Integer.MAX_VALUE;
			for (Nome n : nomes) {
				final int i = texto.indexOf(n.nome);
				if (i >= 0 && i < onde) {
					onde = i;
					melhor = n;
				}
			}
			return melhor;
		}
	}

	private static final int GUARDA = 80, FAIXA = 28, CARA = 20;
	private static final int VERDE = 0xFF9BE27A, VERMELHO = 0xFFFF9A8A, DOURADO = 0xFFFFD86A;

	private final List<Linha> linhas = new ArrayList<>();
	private String ultima = "";
	private int ultimoEvento = -1;
	private long desde;
	private boolean aberto;
	/** Quantas linhas do pergaminho ficaram para baixo. */
	private int rolagem;

	/** Chegou um estado novo do servidor. */
	void ouvir(JsonObject estado) {
		final JsonArray log = estado.getAsJsonArray("log");
		final String agora = log.isEmpty() ? "" : log.get(log.size() - 1).getAsString();
		if (agora.equals(ultima) || agora.isEmpty())
			return;
		// um estado pode trazer mais de uma frase nova: entram todas, na ordem
		int de = log.size() - 1;
		while (de > 0 && !log.get(de - 1).getAsString().equals(ultima))
			de--;
		if (ultima.isEmpty() || de == 0 && linhas.isEmpty())
			de = Math.min(de, log.size() - 1);
		int numero = 0;
		boolean cura = false;
		if (estado.has("evento") && estado.getAsJsonObject("evento").get("id").getAsInt() != ultimoEvento) {
			final JsonObject e = estado.getAsJsonObject("evento");
			ultimoEvento = e.get("id").getAsInt();
			numero = e.get("valor").getAsInt();
			cura = "cura".equals(e.get("tipo").getAsString());
		}
		final List<Nome> nomes = nomes(estado);
		for (int i = de; i < log.size(); i++)
			linhas.add(new Linha(estado.get("turno").getAsInt(), log.get(i).getAsString(), nomes, i == log.size() - 1 ? numero : 0, cura));
		while (linhas.size() > GUARDA)
			linhas.removeFirst();
		ultima = agora;
		desde = System.currentTimeMillis();
	}

	private static List<Nome> nomes(JsonObject estado) {
		final List<Nome> l = new ArrayList<>();
		final JsonObject meu = estado.getAsJsonObject("meu"), dele = estado.getAsJsonObject("adv");
		por(l, meu, Lado.MEU);
		por(l, dele, Lado.DELE);
		for (JsonElement e : estado.getAsJsonArray("equipe"))
			por(l, e.getAsJsonObject(), Lado.MEU);
		if (estado.has("desafio")) {
			final JsonObject d = estado.getAsJsonObject("desafio");
			l.add(new Nome(d.get("nome").getAsString(), Lado.DELE, ""));
			l.add(new Nome(d.get("curto").getAsString(), Lado.DELE, ""));
		}
		return l;
	}

	/** Dois com o mesmo nome (dois Taturicos): a cor mentiria, e nenhum dos dois ganha uma. */
	private static void por(List<Nome> l, JsonObject g, Lado lado) {
		for (String campo : new String[] { "nomeCompleto", "nome" }) {
			final String nome = g.has(campo) ? g.get(campo).getAsString() : "";
			if (nome.isEmpty())
				continue;
			final String especie = g.get("especie").getAsString();
			final int i = achar(l, nome);
			if (i < 0)
				l.add(new Nome(nome, lado, especie));
			else if (l.get(i).lado != lado)
				l.set(i, new Nome(nome, Lado.NENHUM, especie));
		}
	}

	private static int achar(List<Nome> l, String nome) {
		for (int i = 0; i < l.size(); i++)
			if (l.get(i).nome.equals(nome))
				return i;
		return -1;
	}

	/** A frase com os nomes e os números na cor deles, até a letra {@code ate}. */
	private static MutableComponent pintar(Linha l, int ate, int meu, int dele, int numero) {
		final MutableComponent c = Component.empty();
		final String s = l.texto.substring(0, Math.min(ate, l.texto.length()));
		int i = 0, comum = 0;
		while (i < s.length()) {
			int fim = i, cor = 0;
			for (Nome n : l.nomes)
				if (n.lado != Lado.NENHUM && n.nome.length() > fim - i && (s.startsWith(n.nome, i) || i + n.nome.length() > s.length() && l.texto.startsWith(n.nome, i))) {
					fim = Math.min(s.length(), i + n.nome.length());
					cor = n.lado == Lado.MEU ? meu : dele;
				}
			if (fim == i && Character.isDigit(s.charAt(i))) {
				while (fim < s.length() && (Character.isDigit(s.charAt(fim)) || s.charAt(fim) == '%'))
					fim++;
				cor = numero;
			}
			if (fim == i) {
				i++;
				continue;
			}
			c.append(s.substring(comum, i)).append(Component.literal(s.substring(i, fim)).withColor(cor & 0xFFFFFF));
			i = comum = fim;
		}
		return c.append(s.substring(comum));
	}

	/** O clique mostra a frase inteira já. */
	void inteira() {
		desde = 0;
	}

	boolean aberto() {
		return aberto;
	}

	void abrir(boolean sim) {
		aberto = sim;
		rolagem = 0;
	}

	void rodar(double passos) {
		rolagem = Math.max(0, rolagem + (int) Math.round(passos * 2));
	}

	/** Quantas frases o pergaminho guarda (para os testes). */
	int quantas() {
		return linhas.size();
	}

	/** A última frase (para os testes). */
	String ultima() {
		return ultima;
	}

	/** A conta do golpe ("(Ensolarado +25%, defesa −50%)") só interessa a quem quer estudar a luta: ela fica no pergaminho, e não na faixa. */
	private static final java.util.regex.Pattern CONTA = java.util.regex.Pattern.compile(" ?\\([^()]*[+−-]\\d+%[^()]*\\)");

	private static Linha semConta(Linha l) {
		return l.numero == 0 ? l : new Linha(l.rodada, CONTA.matcher(l.texto).replaceAll(""), l.nomes, l.numero, l.cura);
	}

	/** A faixa com a frase de agora, com o pé em {@code pe}. */
	void faixa(GuiGraphics g, Font font, int largura, int pe, boolean acelera) {
		if (linhas.isEmpty())
			return;
		final Linha l = semConta(linhas.getLast());
		final Nome quem = l.quem();
		final boolean cara = quem != null && !quem.especie.isEmpty();
		final int w = Math.min(330, largura - 12), x = (largura - w) / 2, y = pe - FAIXA;
		AjudaNaTela.placa(g, x, y, w, FAIXA);
		g.fill(x, y, x + 2, y + FAIXA, quem == null || quem.lado == Lado.NENHUM ? Terreiro.DOURADO : quem.lado == Lado.MEU ? 0xFF4F9E3A : 0xFFB0281E);
		if (cara)
			TelaBase.figura(g, quem.especie, x + 6, y + (FAIXA - CARA) / 2, CARA, -1);
		int direita = x + w - 6;
		if (l.numero > 0) {
			final String n = (l.cura ? "+" : "−") + l.numero;
			direita -= font.width(n) * 2;
			g.pose().pushMatrix();
			g.pose().translate(direita, y + 7);
			g.pose().scale(2, 2);
			g.drawString(font, n, 0, 0, l.cura ? 0xFF8BE05A : 0xFFFF5A48, true);
			g.pose().popMatrix();
			direita -= 6;
		} else if (acelera && System.currentTimeMillis() / 400 % 2 == 0) {
			direita -= font.width("▶▶");
			g.drawString(font, "▶▶", direita, y + 10, 0xFFB89870, true);
			direita -= 4;
		}
		final int tx = x + (cara ? 12 + CARA : 8), tw = direita - tx, letras = (int) Math.min(l.texto.length(), (System.currentTimeMillis() - desde) / 14);
		// a quebra é a da frase inteira: as palavras não pulam de linha enquanto ela aparece
		final List<FormattedCharSequence> todas = font.split(Component.literal(l.texto), tw), visiveis = font.split(pintar(l, letras, VERDE, VERMELHO, DOURADO), tw);
		final int altura = Math.min(2, todas.size()) * 10;
		for (int i = 0; i < Math.min(2, visiveis.size()); i++)
			g.drawString(font, visiveis.get(i), tx, y + (FAIXA - altura) / 2 + 1 + i * 10, Terreiro.TEXTO, true);
	}

	/** O pergaminho com tudo o que já aconteceu, a rodada nova embaixo. */
	void pergaminho(GuiGraphics g, Font font, int largura, int altura) {
		final int w = Math.min(280, largura - 20), h = Math.min(180, altura - 84), x = (largura - w) / 2, y = 40, dentro = w - 24;
		g.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x60000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, y, w, h);
		final String titulo = Textos.s("rinha.registro");
		g.drawString(font, titulo, x + (w - font.width(titulo)) / 2, y + 8, LivroAntigo.TINTA_VERMELHA, false);
		final List<Object[]> tudo = new ArrayList<>(); // a linha, a cor, o recuo
		int rodada = -1;
		for (Linha l : linhas) {
			if (l.rodada != rodada && l.rodada > 0) {
				rodada = l.rodada;
				tudo.add(new Object[] { Textos.t("rinha.registro.rodada", rodada).getVisualOrderText(), LivroAntigo.SEPIA, 0 });
			}
			for (FormattedCharSequence f : font.split(pintar(l, Integer.MAX_VALUE, LivroAntigo.TINTA_VERDE, LivroAntigo.TINTA_VERMELHA, 0x9A3A10), dentro - 8))
				tudo.add(new Object[] { f, LivroAntigo.TINTA, 8 });
		}
		final int cabem = (h - 32) / 10;
		rolagem = Math.max(0, Math.min(rolagem, tudo.size() - cabem));
		final int fim = tudo.size() - rolagem, de = Math.max(0, fim - cabem);
		for (int i = de; i < fim; i++) {
			final Object[] t = tudo.get(i);
			g.drawString(font, (FormattedCharSequence) t[0], x + 12 + (int) t[2], y + 21 + (i - de) * 10, (int) t[1], false);
		}
		if (tudo.size() > cabem) {
			final int trilho = h - 34, b = Math.max(10, trilho * cabem / tudo.size()), by = y + 21 + (trilho - b) * de / Math.max(1, tudo.size() - cabem);
			g.fill(x + w - 9, y + 21, x + w - 7, y + 21 + trilho, 0x40603A1A);
			g.fill(x + w - 9, by, x + w - 7, by + b, 0xFF8A5A2A);
		}
	}
}
