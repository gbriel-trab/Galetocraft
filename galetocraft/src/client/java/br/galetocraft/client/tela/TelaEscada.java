package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Ficha;
import br.galetocraft.desafio.Fita;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Escada do galinheiro: à esquerda, a escada com a fita do jogador no degrau em que ela está; à direita, quem guarda o próximo
 * degrau e os recordes dos amigos. Se a fita mudou de lugar desde a última vez, ela sobe (ou desce) na frente do jogador.
 */
public class TelaEscada extends TelaBase {
	private static final int LARGURA = 366, ALTURA = 206, MARGEM = 10;
	private static final int CENA_L = 128, CENA_A = ALTURA - 22, COLUNA_L = LARGURA - 3 * MARGEM - CENA_L;
	/** Medidas dos desenhos (ferramentas/gerar_sprites_desafios.py). */
	private static final int ESCADA_L = 96, PASSO = 15, CASA_A = 50, CHAO_A = 20;
	private static final int FICHA_L = (COLUNA_L - 8) / 3, FICHA_A = 58, BOTAO_A = 20;
	/** Longe disso a conversa com a escada acaba. */
	private static final double LONGE = 8;

	/** Onde a fita estava na última vez que este jogador olhou (−1 = ainda não olhou neste mundo). */
	private static int vista = -1;

	private final Escada.Abrir escada;
	private final int de;
	private final long abriu = Util.getMillis();
	private int mouseX = -1, mouseY = -1;
	private boolean andou;

	public TelaEscada(Escada.Abrir escada) {
		super(Textos.t("escada.titulo"));
		this.escada = escada;
		this.de = vista < 0 ? escada.degrau() : vista;
		vista = escada.degrau();
	}

	/** O mundo mudou: a próxima fita aparece já no lugar dela. */
	public static void esquecer() {
		vista = -1;
	}

	static Identifier sprite(String nome) {
		return GaletocraftMod.id("desafio/" + nome);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private int colunaX() {
		return x0() + 2 * MARGEM + CENA_L;
	}

	private int botaoY() {
		return y0() + ALTURA - MARGEM - 2 - BOTAO_A;
	}

	private boolean noBotao(double mx, double my) {
		return Galinheiro.sobre(mx, my, colunaX(), botaoY(), COLUNA_L, BOTAO_A);
	}

	/** O meio do botão Subir, para o teste automático clicar nele. */
	public double[] testeBotao() {
		return new double[] { colunaX() + COLUNA_L / 2.0, botaoY() + BOTAO_A / 2.0 };
	}

	@Override
	public void tick() {
		if (minecraft.player == null || minecraft.player.position().distanceToSqr(escada.onde().getCenter()) > LONGE * LONGE)
			onClose();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (!noBotao(evento.x(), evento.y()))
			return super.mouseClicked(evento, duplo);
		ClientPlayNetworking.send(new Escada.Subir(escada.onde()));
		onClose();
		return true;
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		andou |= mouseX >= 0 && (mx != mouseX || my != mouseY);
		mouseX = mx;
		mouseY = my;
		final int x = x0(), y = y0();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		cena(g, x + MARGEM, y + 12, mx, my);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);

		final int cx = colunaX();
		int cy = y + 14;
		final Fita fita = Fita.de(escada.degrau());
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("fita_" + fita.id()), cx, cy, 21, 17);
		g.drawString(font, escada.degrau() == 0 ? Textos.s("escada.chao") : Textos.s("escada.degrau", escada.degrau()), cx + 26, cy + 5, Terreiro.TEXTO, true);
		final String recorde = Textos.s("escada.tela.recorde", escada.recorde());
		final int rx = cx + COLUNA_L - font.width(recorde);
		g.drawString(font, recorde, rx, cy + 5, Terreiro.DOURADO, true);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("ovo"), rx - 13, cy + 3, 10, 11);
		if (Galinheiro.sobre(mx, my, cx, cy, COLUNA_L, 17))
			dica(g, mx, my, Textos.t("escada.tela.dica.cores"));

		cy += 21;
		g.drawString(font, Textos.s("escada.tela.guarda", escada.degrau() + 1), cx, cy, Terreiro.SUAVE, true);
		cy += 11;
		for (int i = 0; i < escada.proximo().size(); i++)
			guarda(g, escada.proximo().get(i), cx + i * (FICHA_L + 4), cy);
		if (Galinheiro.sobre(mx, my, cx, cy, COLUNA_L, FICHA_A))
			dica(g, mx, my, Textos.t("escada.tela.dica.trio"));

		cy += FICHA_A + 6;
		amigos(g, cx, cy);
		final boolean sobre = noBotao(mx, my);
		Terreiro.botao(g, font, cx, botaoY(), COLUNA_L, BOTAO_A, Textos.s("escada.tela.subir"), sobre, true);
		if (sobre)
			dica(g, mx, my, Textos.t("escada.tela.dica.subir"), Textos.t("escada.tela.dica.premio"));
	}

	private void dica(GuiGraphics g, int mx, int my, Component... linhas) {
		// a tela abre com o mouse no meio dela: a dica só aparece depois que ele anda
		if (!andou)
			return;
		final List<FormattedCharSequence> l = new ArrayList<>();
		for (Component c : linhas)
			l.addAll(font.split(c, 190));
		g.setTooltipForNextFrame(font, l, mx, my, Terreiro.DICA);
	}

	/** Um dos três que esperam: a figura, o nível e os elementos, para o jogador se preparar. */
	private void guarda(GuiGraphics g, Ficha f, int x, int y) {
		g.fill(x, y, x + FICHA_L, y + FICHA_A, 0x66140A04);
		g.renderOutline(x, y, FICHA_L, FICHA_A, COR_BORDA_FRACA);
		figura(g, f.especie(), x + (FICHA_L - 34) / 2, y + 2, 34, 0xFFFFFFFF);
		final Especie e = DadosGaletocraft.get().especie(f.especie());
		final String nome = LivroAntigo.caber(font, e == null ? f.especie() : e.nome(), FICHA_L - 4), nivel = Textos.s("espantalho.placa.nivel", f.nivel());
		g.drawString(font, nome, x + (FICHA_L - font.width(nome)) / 2, y + 36, Terreiro.TEXTO, true);
		final int n = e == null ? 0 : e.elementos().size(), l = font.width(nivel) + n * 11;
		g.drawString(font, nivel, x + (FICHA_L - l) / 2, y + 47, Terreiro.SUAVE, true);
		for (int i = 0; i < n; i++) {
			final Elemento el = e.elementos().get(i);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(el)), x + (FICHA_L - l) / 2 + font.width(nivel) + 2 + i * 11, y + 46, 9, 9);
		}
	}

	private void amigos(GuiGraphics g, int x, int y) {
		g.drawString(font, Textos.s("escada.tela.melhores"), x, y, Terreiro.SUAVE, true);
		g.fill(x + font.width(Textos.s("escada.tela.melhores")) + 5, y + 4, x + COLUNA_L, y + 5, COR_BORDA_FRACA);
		if (escada.amigos().isEmpty())
			g.drawString(font, Textos.s("escada.tela.ninguem"), x, y + 13, Terreiro.APAGADO, true);
		final String eu = minecraft.player == null ? "" : minecraft.player.getGameProfile().name();
		for (int i = 0; i < escada.amigos().size(); i++) {
			final Escada.Recorde r = escada.amigos().get(i);
			final int ly = y + 11 + i * 10, cor = r.nome().equals(eu) ? Terreiro.DOURADO : Terreiro.TEXTO;
			final String degrau = Textos.s("escada.degrau", r.degrau());
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("fitinha_" + Fita.de(r.degrau()).id()), x, ly - 1, 10, 8);
			g.drawString(font, r.nome(), x + 14, ly, cor, true);
			g.drawString(font, degrau, x + COLUNA_L - font.width(degrau), ly, cor, true);
		}
	}

	/** A escada, vista de frente. A janela acompanha a fita: ela fica no terço de baixo, com o próximo degrau à vista. */
	private void cena(GuiGraphics g, int x, int y, int mx, int my) {
		final float t = Mth.clamp((Util.getMillis() - abriu - 350) / 700f, 0, 1), suave = t * t * (3 - 2 * t);
		final float onde = Mth.lerp(suave, de, escada.degrau());
		final int baixo = y + CENA_A;
		// quantos degraus já ficaram para baixo da janela
		final float desce = Math.max(0, onde - 3);
		Terreiro.plumagem(g, x, y, CENA_L, CENA_A, 0xFF33563B);
		g.enableScissor(x, y, x + CENA_L, y + CENA_A);
		final int ex = x + (CENA_L - ESCADA_L) / 2, pe = baixo - CHAO_A + 4 + Math.round(desce * PASSO);
		for (int n = Math.max(1, (int) desce - 1); topo(pe, n) > y + CASA_A - 6; n++)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("degrau_" + (n % 3 + 1)), ex, topo(pe, n), ESCADA_L, PASSO);
		if (pe - 8 < baixo)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("chao"), x, pe - 4, 128, CHAO_A);
		for (int n = Math.max(1, (int) desce); topo(pe, n) > y + CASA_A - 6; n++) {
			final String num = Integer.toString(n);
			final boolean meta = n == escada.degrau() + 1;
			g.drawString(font, num, ex + 3 - font.width(num) - 2, topo(pe, n) + 2, meta ? Terreiro.DOURADO : n % Fita.A_CADA == 0 ? 0xFF000000 | Fita.de(n).cor : Terreiro.SUAVE, true);
		}
		// os recordes: os dos amigos na ponta esquerda da travessa, o seu com o ovo dourado
		for (Escada.Recorde r : escada.amigos().reversed())
			if (r.degrau() >= desce && topo(pe, r.degrau()) > y + CASA_A - 8 && !eu(r))
				g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("fitinha_" + Fita.de(r.degrau()).id()), ex + 8, topo(pe, r.degrau()) + 3, 10, 8);
		if (escada.recorde() > 0 && topo(pe, escada.recorde()) > y + CASA_A - 8)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("ovo"), ex + ESCADA_L / 2 - 5, topo(pe, escada.recorde()) - 1, 10, 11);
		g.fill(x, y, x + CENA_L, y + 4, 0x40000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("casinha"), ex, y + 6, ESCADA_L, CASA_A);
		// a fita, com um pulinho enquanto muda de degrau
		final int pulo = t > 0 && t < 1 ? Math.round(Mth.sin(t * Mth.PI) * 5) : 0;
		final int fy = onde < 1 ? Math.round(Mth.lerp(onde, pe - 16, topo(pe, 1) + 1)) : Math.round(pe - onde * PASSO) + 1;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("fita_" + Fita.de(Math.round(onde)).id()), ex + ESCADA_L - 26 + pulo, fy - pulo / 2, 21, 17);
		g.disableScissor();
		g.renderOutline(x - 1, y - 1, CENA_L + 2, CENA_A + 2, COR_BORDA_FRACA);
		if (Galinheiro.sobre(mx, my, x, y + CASA_A, CENA_L, CENA_A - CASA_A))
			quemEsta(g, mx, my, (pe - my + PASSO - 1) / PASSO);
	}

	private static int topo(int pe, int n) {
		return pe - n * PASSO;
	}

	private boolean eu(Escada.Recorde r) {
		return minecraft.player != null && r.nome().equals(minecraft.player.getGameProfile().name());
	}

	/** Com o mouse num degrau marcado, o nome de quem chegou até ali. */
	private void quemEsta(GuiGraphics g, int mx, int my, int degrau) {
		final List<Component> l = new ArrayList<>();
		if (degrau > 0 && degrau == escada.degrau())
			l.add(Textos.t("escada.tela.sua_fita"));
		escada.amigos().stream().filter(r -> r.degrau() == degrau).forEach(r -> l.add(Component.literal(r.nome()).append(" · ").append(Textos.t("escada.tela.recorde", r.degrau()))));
		if (!l.isEmpty())
			dica(g, mx, my, l.toArray(Component[]::new));
	}
}
