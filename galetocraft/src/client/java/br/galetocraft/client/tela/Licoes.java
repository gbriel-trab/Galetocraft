package br.galetocraft.client.tela;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.estreia.Estreia;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * O que a Rinha da estreia ensina (ideia 1): uma coisa por vez, na hora em que serve, num balão que aponta para o lugar da
 * tela. O balão some quando o jogador faz aquilo ou toca nele, e não prende nada: a tela inteira continua funcionando.
 */
final class Licoes {
	enum Licao {
		/** Na primeira vez que é a vez dele: RINHA e, lá dentro, o golpe de ataque. */
		GOLPE,
		/** No primeiro ponto que a torcida ganha. */
		TORCIDA,
		/** Quando o Caipira fica cansado: ITENS e, lá dentro, a Pena. */
		PENA
	}

	/** Um pedaço da tela para onde o balão aponta. */
	record Alvo(int x, int y, int w, int h) {}

	private static final int LARGURA = 176, MARGEM = 5, PONTA = 5, CREME = 0xFFF6E7C4, TINTA = 0xFF2B1B13;
	/** A lição da torcida chega no meio das mensagens: fica pelo menos isto antes de dar lugar à da Pena. */
	private static final long LEITURA = 4000;

	private final Set<Licao> feitas = EnumSet.noneOf(Licao.class);
	private Licao atual;
	private long desde;
	private boolean ligadas;
	private Alvo balao, jaSei;

	/** Esta Rinha é a da estreia, e o jogador ainda não disse que já sabe. */
	void ligar() {
		if (!dispensadas)
			ligadas = true;
	}

	private boolean dispensadas;

	boolean ligadas() {
		return ligadas;
	}

	/** A lição na tela agora, ou null. */
	Licao atual() {
		return ligadas ? atual : null;
	}

	/**
	 * Escolhe o que mostrar.
	 *
	 * @param suaVez  é a hora de o jogador escolher
	 * @param animada a torcida já ganhou ponto nesta Rinha
	 * @param cansado o Caipira já está no ponto de ser pego, e há Pena
	 */
	void olhar(boolean suaVez, boolean animada, boolean cansado) {
		final long agora = System.currentTimeMillis();
		if (atual == Licao.TORCIDA && suaVez && cansado && agora - desde > LEITURA)
			feita(Licao.TORCIDA);
		if (atual != null)
			return;
		final Licao nova = suaVez && !feitas.contains(Licao.GOLPE) ? Licao.GOLPE
				: animada && !feitas.contains(Licao.TORCIDA) ? Licao.TORCIDA
				: suaVez && cansado && !feitas.contains(Licao.PENA) ? Licao.PENA : null;
		if (nova != null) {
			atual = nova;
			desde = agora;
		}
	}

	/** O jogador fez isto (ou tocou no balão). */
	void feita(Licao l) {
		feitas.add(l);
		if (atual == l)
			atual = null;
	}

	/** O jogador escolheu o que fazer nesta rodada: a lição que estava na tela já serviu. */
	void agiu(String tipo) {
		if ("golpe".equals(tipo))
			feita(Licao.GOLPE);
		if ("captura".equals(tipo))
			feita(Licao.PENA);
		if (atual == Licao.TORCIDA)
			feita(Licao.TORCIDA);
	}

	void dispensar() {
		dispensadas = true;
		ligadas = false;
		ClientPlayNetworking.send(new Estreia.Resposta(false));
	}

	/** De que lado do alvo o balão fica. AO_PE: embaixo e à esquerda, com a ponta comprida subindo até ele; AO_LADO: à esquerda, com a ponta deitada. */
	enum Lugar { ACIMA, EMBAIXO, AO_PE, AO_LADO }

	/** O balão da lição de agora, dentro de {@code area} e apontando para {@code alvo} (null = o alvo não está na tela). */
	void balao(GuiGraphics g, Font font, Alvo area, Alvo alvo, String chave, Lugar lugar) {
		balao = null;
		if (alvo == null)
			return;
		if (lugar == Lugar.AO_LADO) {
			aoLado(g, font, area, alvo, Textos.t(chave));
			return;
		}
		final boolean sobe = lugar != Lugar.ACIMA, aoPe = lugar == Lugar.AO_PE;
		final int meio = alvo.x() + alvo.w() / 2, pe = alvo.y() + alvo.h();
		// em cima dos botões ele divide a linha com o "Já sei jogar": começa depois dele e, se preciso, quebra a frase mais cedo
		final int esquerda = sobe ? area.x() : Math.max(area.x(), jaSei.x() + jaSei.w() + 3);
		final int cabe = Math.min(LARGURA, sobe ? area.w() : Math.max(110, meio + PONTA + 8 - esquerda));
		final List<FormattedCharSequence> linhas = font.split(Textos.t(chave), cabe - 2 * MARGEM);
		int w = 0;
		for (FormattedCharSequence l : linhas)
			w = Math.max(w, font.width(l));
		w += 2 * MARGEM;
		final int h = linhas.size() * 10 + 2 * MARGEM - 2;
		// a ponta balança de leve, para o olho achar
		final int balanco = (int) Math.round(Math.sin(System.currentTimeMillis() / 220.0) * 1.5);
		// em cima dos botões ele cresce para a esquerda, por cima do galeto do jogador: à direita está o adversário, que é quem se quer ver
		final int x = Math.max(esquerda, Math.min(area.x() + area.w() - w, switch (lugar) {
			case ACIMA -> meio + PONTA + 8 - w;
			case EMBAIXO -> meio - w / 2;
			default -> alvo.x() - 8 - w;
		}));
		final int y = aoPe ? Math.min(area.y() + area.h() - h, Math.max(area.y(), alvo.y() + 12)) : (sobe ? pe + PONTA + 3 : alvo.y() - h - PONTA - 3) + balanco;
		contorno(g, alvo);
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, TINTA);
		g.fill(x, y, x + w, y + h, CREME);
		g.fill(x, y, x + w, y + 2, Terreiro.DOURADO);
		final int base = aoPe ? x + w - 8 : meio, fim = aoPe ? alvo.x() - 3 : meio, alto = aoPe ? y - Math.min(pe - 5, y - PONTA) : PONTA;
		for (int i = 0; i <= alto; i++) {
			final int yp = sobe ? y - 1 - i : y + h + i, l = PONTA * (alto - i) / alto, cx = base + (fim - base) * i / alto;
			g.fill(cx - l - 1, yp, cx + l + 1, yp + 1, TINTA);
			if (l > 0)
				g.fill(cx - l, yp, cx + l, yp + 1, sobe ? Terreiro.DOURADO : CREME);
		}
		int yl = y + MARGEM;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, x + MARGEM, yl, TINTA, false);
			yl += 10;
		}
		balao = new Alvo(x, y, w, h);
	}

	/** O balão no vão entre {@code area.x} e o alvo, na altura do meio dele. */
	private void aoLado(GuiGraphics g, Font font, Alvo area, Alvo alvo, Component texto) {
		final int direita = alvo.x() - PONTA - 4, cabe = Math.min(LARGURA, direita - area.x());
		final List<FormattedCharSequence> linhas = font.split(texto, cabe - 2 * MARGEM);
		final int w = linhas.stream().mapToInt(font::width).max().orElse(0) + 2 * MARGEM, h = linhas.size() * 10 + 2 * MARGEM - 2;
		final int balanco = (int) Math.round(Math.sin(System.currentTimeMillis() / 220.0) * 1.5);
		final int x = direita - w + balanco, meio = alvo.y() + alvo.h() / 2, y = Math.clamp(meio - h / 2, area.y(), Math.max(area.y(), area.y() + area.h() - h));
		contorno(g, alvo);
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, TINTA);
		g.fill(x, y, x + w, y + h, CREME);
		g.fill(x, y, x + w, y + 2, Terreiro.DOURADO);
		for (int i = 0; i <= PONTA; i++) {
			final int l = PONTA - i;
			g.fill(x + w + i, meio - l - 1, x + w + i + 1, meio + l + 1, TINTA);
			if (l > 0)
				g.fill(x + w + i, meio - l, x + w + i + 1, meio + l, CREME);
		}
		for (int i = 0; i < linhas.size(); i++)
			g.drawString(font, linhas.get(i), x + MARGEM, y + MARGEM + i * 10, TINTA, false);
		balao = new Alvo(x, y, w, h);
	}

	/** Onde está o balão agora, ou null (para os testes). */
	Alvo balao() {
		return balao;
	}

	/** Quantas linhas este texto ocupa num balão. */
	static int linhas(Font font, String texto) {
		return font.split(net.minecraft.network.chat.Component.literal(texto), LARGURA - 2 * MARGEM).size();
	}

	/** Moldura dourada que pulsa em volta do que o balão mostra. */
	private static void contorno(GuiGraphics g, Alvo a) {
		final int alfa = 150 + (int) (105 * Math.abs(Math.sin(System.currentTimeMillis() / 300.0)));
		final int cor = alfa << 24 | 0xFFE07A;
		g.fill(a.x() - 2, a.y() - 2, a.x() + a.w() + 2, a.y(), cor);
		g.fill(a.x() - 2, a.y() + a.h(), a.x() + a.w() + 2, a.y() + a.h() + 2, cor);
		g.fill(a.x() - 2, a.y(), a.x(), a.y() + a.h(), cor);
		g.fill(a.x() + a.w(), a.y(), a.x() + a.w() + 2, a.y() + a.h(), cor);
	}

	/** O botão "Já sei jogar", sempre à vista. */
	void botaoJaSei(GuiGraphics g, Font font, int x, int y, int mx, int my) {
		final String txt = Textos.s("estreia.ja_sei");
		jaSei = new Alvo(x, y, font.width(txt) + 14, 15);
		Terreiro.botao(g, font, x, y, jaSei.w(), jaSei.h(), txt, dentro(jaSei, mx, my), true);
	}

	/** O jogador clicou no balão ou no botão? */
	boolean clicou(double mx, double my) {
		if (!ligadas)
			return false;
		if (dentro(jaSei, mx, my)) {
			dispensar();
			return true;
		}
		if (atual == null || !dentro(balao, mx, my))
			return false;
		feita(atual);
		return true;
	}

	/** Onde está o botão "Já sei jogar" (para os testes). */
	Alvo jaSei() {
		return jaSei;
	}

	/** O meio do botão "Já sei jogar" (para os testes). */
	double[] centroDoJaSei() {
		return new double[] { jaSei.x() + jaSei.w() / 2.0, jaSei.y() + jaSei.h() / 2.0 };
	}

	private static boolean dentro(Alvo a, double mx, double my) {
		return a != null && mx >= a.x() && mx < a.x() + a.w() && my >= a.y() && my < a.y() + a.h();
	}
}
