package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.foto.Fotos;
import br.galetocraft.client.foto.Revelar;
import br.galetocraft.client.mapa.Rumo;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.meta.Proximo;
import br.galetocraft.meta.Vontade;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * "E agora, compadre?": na primeira página do Galetário, o primeiro galeto do Bando aponta com o bico uma coisa para fazer. Uma só, num
 * quadrinho. Os três carimbos trocam a ideia por uma de outro jeito, e o botão mostra o caminho. Ele só fala quando a pessoa vem perguntar,
 * nada disso vale prêmio, e dá para escondê-lo.
 */
final class Compadre {
	private static final int LARG = Revelar.LARG, TITULO = 13, CARIMBO = 20, VAO = 4, VANTAGENS = 32;
	/** A caixa em que ele se desenha: quanto dela ele ocupa em pé, e para que lado olha, em graus. */
	private static final int CAIXA = 76, LADO = 88;
	private static final float OCUPA = 0.8f, GIRO = -62;
	/** Quantos milissegundos duram o pulinho e a bicada. */
	private static final float PULO = 380, BICADA = 260;
	private static final int BALAO = 0xFFFFF6DE, BORDA = 0xFF3A2413, OURO = 0xFFFFC23D;

	/** O que ela escolheu nos carimbos; null = o próximo passo do jogo. */
	private static @Nullable Vontade vontade;
	private static @Nullable Proximo escolhido;
	/** O que ele apontava no último desenho, e quando deu o último pulo e a última bicada. */
	private static @Nullable Proximo apontava;
	private static long pulou, bicou;

	private Compadre() {}

	static void registrar() {
		AoSair.registrar(Compadre::esquecer);
	}

	/** Volta a apontar o próximo passo do jogo. */
	static void esquecer() {
		vontade = null;
		escolhido = null;
		apontava = null;
	}

	// ---------------------------------------------------------------- qual ideia

	/** A que está na página: a escolhida, enquanto ela ainda serve, ou o próximo passo do jogo. */
	static Proximo qual(Proximo.Caminho c) {
		if (vontade != null && Proximo.ideias(c, vontade).contains(escolhido))
			return escolhido;
		vontade = null;
		return Proximo.de(c);
	}

	/** O toque num carimbo: a primeira ideia de hoje deste jeito ou, se já é dele que se fala, a próxima. */
	private static void carimbar(Proximo.Caminho c, Vontade v, Proximo agora, long dia) {
		final List<Proximo> l = Proximo.ideias(c, v);
		final int i = agora.vontade() == v ? l.indexOf(agora) : -1;
		vontade = v;
		escolhido = l.get(i < 0 ? Proximo.deHoje(l, dia) : (i + 1) % l.size());
	}

	// ---------------------------------------------------------------- a página

	/** @param h daqui até o pé da página */
	static void desenhar(TelaBase tela, GuiGraphics g, Font font, Areas toque, LocalPlayer eu, int x, int y, int w, int h, int mx, int my) {
		final Proximo.Caminho c = Agora.caminho(eu);
		final Proximo qual = qual(c);
		final Ideia ideia = Ideia.de(eu, c, qual);
		if (apontava != qual) {
			if (apontava != null)
				bicou = Util.getMillis();
			apontava = qual;
		}
		final List<Guardado> bando = EquipeTreinador.de(eu).equipe();
		final int px = x + (w - LARG) / 2, qy = y + TITULO, alto = Math.min(Revelar.ALT, h - TITULO - VAO - CARIMBO - VAO - VANTAGENS);
		List<FormattedCharSequence> dica = null;

		g.drawString(font, titulo(font, bando, LARG - 12), px, y, LivroAntigo.TINTA_VERMELHA, false);
		final boolean fechar = toque.por("compadre.esconder", px + LARG - 10, y - 1, 11, 11, mx, my, () -> Opcoes.compadre(false));
		g.drawString(font, "×", px + LARG - 7, y, fechar ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA, false);
		if (fechar)
			dica = font.split(Textos.t("agora.compadre.esconder"), 210);

		final Minecraft mc = Minecraft.getInstance();
		final Runnable vai = ideia.caminho() != null ? () -> ir(eu, ideia.caminho()) : ideia.abre() != null ? () -> mc.setScreen(ideia.abre().get()) : null;
		if (quadrinho(g, font, toque, ideia, vai, bando.isEmpty() ? null : bando.getFirst(), px, qy, alto, mx, my)) {
			dica = new ArrayList<>(font.split(ideia.passo().frase().copy().withStyle(ChatFormatting.GOLD), 210));
			dica.addAll(font.split(ideia.passo().como(), 210));
		}

		final int cy = qy + alto + VAO + 1;
		if (!bando.isEmpty())
			for (Vontade v : Vontade.values()) {
				final boolean aceso = qual.vontade() == v, troca = !aceso || Proximo.ideias(c, v).size() > 1;
				final int cx = px + v.ordinal() * (CARIMBO + 4);
				final String nome = "carimbo_" + v.id();
				final boolean sobre = troca ? toque.por(nome, cx, cy, CARIMBO, CARIMBO, mx, my, () -> carimbar(c, v, qual, dia(eu))) : toque.ler(nome, cx, cy, CARIMBO, CARIMBO, mx, my);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(nome), cx, cy, CARIMBO, CARIMBO,
						aceso ? LivroAntigo.TINTA_VERMELHA : sobre ? LivroAntigo.TINTA : LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.TINTA_SUAVE, 0.6));
				if (sobre) {
					dica = new ArrayList<>(font.split(Textos.t("agora.vontade." + v.id()).withStyle(ChatFormatting.GOLD), 210));
					if (aceso && troca)
						dica.addAll(font.split(Textos.t("agora.vontade.outra"), 210));
				}
			}
		final int bx = px + 3 * (CARIMBO + 4) + 2, bw = LARG - (bx - px);
		if (vai != null)
			tela.botao(g, "caminho", bx, cy, bw, CARIMBO, Textos.s(ideia.caminho() != null ? "agora.caminho.ver" : "agora.caminho.abrir"), true, mx, my, vai);
		else if (ideia.procura())
			tela.botao(g, "caminho", bx, cy, bw, CARIMBO, Textos.s("agora.caminho.procura"), false, mx, my, () -> {});

		final List<FormattedCharSequence> v = vantagens(g, font, toque, x, y + h - 22, w, mx, my);
		if (v != null)
			dica = v;
		if (dica != null)
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** "E agora, Taturico?" */
	private static Component titulo(Font font, List<Guardado> bando, int cabe) {
		if (bando.isEmpty())
			return Textos.t("agora.compadre.ninguem");
		final Component nome = Textos.t("agora.compadre", Apelidos.nome(bando.getFirst()));
		return font.width(nome) <= cabe ? nome : Textos.t("agora.compadre.sem_nome");
	}

	private static long dia(LocalPlayer eu) {
		return eu.level().getDayTime() / 24000;
	}

	// ---------------------------------------------------------------- o quadrinho

	/**
	 * A terra, ele, o que ele aponta e o que ele diz. Devolve se o ponteiro está em cima.
	 *
	 * @param vai o toque no quadrinho faz o mesmo que o botão; null = não há aonde ir
	 */
	private static boolean quadrinho(GuiGraphics g, Font font, Areas toque, Ideia ideia, @Nullable Runnable vai, @Nullable Guardado quem, int x, int y, int alto, int mx, int my) {
		final boolean sobre = vai == null ? toque.ler("quadrinho", x, y, LARG, alto, mx, my) : toque.por("quadrinho", x, y, LARG, alto, mx, my, vai);
		final int chao = y + alto - (Revelar.ALT - Ideia.CHAO);
		Fotos.quadrinho(g, ideia.quadro(), x, y, alto);
		g.enableScissor(x, y, x + LARG, y + alto);
		if (ideia.coisa() != null)
			ideia.coisa().desenhar(g, font, x + Ideia.MEIO, chao);
		if (quem != null) {
			toque.por("compadre", x + 2, chao - 62, 74, 68, mx, my, () -> {
				pulou = Util.getMillis();
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Vozes.som(quem.especie(), Vozes.Som.CHAMADO), Vozes.tom(quem.especie(), Vozes.Som.CHAMADO), 0.5f));
			});
			toque.som(null);
			final int pulo = Math.round(9 * onda(pulou, PULO)), bicada = Math.round(4 * onda(bicou, BICADA)), meio = x + 38;
			Ideia.sombra(g, meio, chao, 18 - pulo / 2);
			// ele fica em pé no meio da caixa: o que sobra embaixo desce até os pés tocarem o chão
			final int pe = chao + Math.round(CAIXA * (1 - OCUPA) / 2) - pulo;
			TelaBase.modeloGirado(g, quem.especie(), meio - LADO / 2 + bicada, pe - CAIXA, meio + LADO / 2 + bicada, pe, GIRO, 0, OCUPA);
			pontinhos(g, x + 68, chao - 38, x + 92, chao - 30);
		}
		g.disableScissor();
		g.renderOutline(x - 1, y - 1, LARG + 2, alto + 2, sobre && vai != null ? OURO : BORDA);
		balao(g, font, fala(ideia.passo()), x + 4, y + 4, quem == null ? -1 : x + 44);
		return sobre;
	}

	/** O começo do jogo se diz inteiro no balão: quem ainda não sabe lutar não vai procurar a dica. */
	private static Component fala(Agora.Passo p) {
		return p.qual() == Proximo.RINHA ? p.como() : p.frase();
	}

	/** De 0 a 1 e de volta, enquanto dura. */
	private static float onda(long desde, float dura) {
		final float t = (Util.getMillis() - desde) / dura;
		return t < 0 || t > 1 ? 0 : Mth.sin(t * Mth.PI);
	}

	/** Do bico dele até o que ele aponta. */
	private static void pontinhos(GuiGraphics g, int x0, int y0, int x1, int y1) {
		for (int i = 0; i < 4; i++) {
			final float t = Mth.frac(Util.getMillis() / 1500f + i / 4f);
			final int x = Math.round(Mth.lerp(t, x0, x1)), y = Math.round(Mth.lerp(t, y0, y1) - 7 * Mth.sin(t * Mth.PI));
			g.fill(x - 1, y - 1, x + 3, y + 3, 0x70301C08);
			g.fill(x, y, x + 2, y + 2, OURO);
		}
	}

	/** @param bico para onde o rabinho desce; −1 = ninguém está falando */
	private static void balao(GuiGraphics g, Font font, Component fala, int x, int y, int bico) {
		final List<FormattedCharSequence> linhas = font.split(fala, LARG - 20);
		final int w = Math.max(54, linhas.stream().mapToInt(font::width).max().orElse(0) + 11), h = 7 + 10 * linhas.size();
		g.fill(x + 1, y, x + w - 1, y + h, BORDA);
		g.fill(x, y + 1, x + w, y + h - 1, BORDA);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BALAO);
		if (bico >= 0)
			for (int i = 0; i < 6; i++) { // cada fileira do rabinho é mais curta que a de cima
				g.fill(bico + i / 2, y + h - 1 + i, bico + 8 - i, y + h + i, BORDA);
				if (i < 5)
					g.fill(bico + i / 2 + 1, y + h - 1 + i, bico + 7 - i, y + h + i, BALAO);
			}
		int ly = y + 4;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, x + 6, ly, LivroAntigo.TINTA, false);
			ly += 10;
		}
	}

	// ---------------------------------------------------------------- o caminho

	/** Fecha o livro, marca o lugar no mapa e solta as penas douradas para lá. */
	private static void ir(LocalPlayer eu, Ideia.Caminho c) {
		final Minecraft mc = Minecraft.getInstance();
		mc.setScreen(null);
		c.seguir().run();
		Rumo.mostrarCaminho(c.onde());
		final BlockPos la = BlockPos.containing(c.onde());
		mc.gui.setOverlayMessage(Textos.t("agora.caminho", c.nome(), br.galetocraft.mundo.Rumo.nome(eu.position(), la), br.galetocraft.mundo.Rumo.longe(eu.position(), la))
				.withStyle(ChatFormatting.GOLD), false);
	}

	// ---------------------------------------------------------------- as vantagens, numa linha só

	/** O dobro com a seta, a metade contra ela e o normal; e, com o selo, o conselho de trocar. Devolve a dica do que está apontado. */
	private static @Nullable List<FormattedCharSequence> vantagens(GuiGraphics g, Font font, Areas toque, int x, int y, int w, int mx, int my) {
		LivroAntigo.ornamento(g, x, y - 6, w);
		final String[] contas = { "→ 2×", "← " + Textos.s("galetario.metade"), "1×" }, dicas = { "na_seta", "contra_seta", "sem_seta" };
		final int[] cores = { LivroAntigo.TINTA_VERDE, LivroAntigo.TINTA_VERMELHA, LivroAntigo.TINTA_SUAVE };
		int soma = 22;
		for (String s : contas)
			soma += Math.round(font.width(s) * 1.5f);
		final int vao = Math.max(6, (w - 4 - soma) / 3);
		int cx = x + 2;
		List<FormattedCharSequence> dica = null;
		for (int i = 0; i < 3; i++) {
			final int larg = Math.round(font.width(contas[i]) * 1.5f);
			if (toque.ler("legenda" + i, cx - 3, y, larg + 6, 22, mx, my))
				dica = font.split(Textos.t("galetario." + dicas[i] + ".dica"), 210);
			g.pose().pushMatrix();
			g.pose().translate(cx, y + 5);
			g.pose().scale(1.5f, 1.5f);
			g.drawString(font, contas[i], 0, 0, cores[i], false);
			g.pose().popMatrix();
			cx += larg + vao;
		}
		final boolean s = toque.ler("troque", x + w - 24, y, 22, 22, mx, my);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("selo"), x + w - 24, y, 22, 22);
		g.drawString(font, "⇄", x + w - 17, y + 7, s ? 0xFFFFE08A : Terreiro.DOURADO, false);
		if (s) {
			dica = new ArrayList<>(font.split(Textos.t("galetario.troque").withStyle(ChatFormatting.GOLD), 210));
			dica.addAll(font.split(Textos.t("galetario.troque.dica"), 210));
		}
		return dica;
	}
}
