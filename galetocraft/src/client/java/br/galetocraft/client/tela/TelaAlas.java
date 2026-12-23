package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.captura.QuadrosDasAlas.Ala;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;

/**
 * Os quadros das alas no Galetário: à esquerda as oito alas, com quantos da turma já foram capturados; à direita a ala
 * escolhida, com o quadro (só o pano em branco enquanto ele não é do jogador) e quem falta na turma.
 */
public class TelaAlas extends TelaDoLivro {
	private static final int GANHO = 0xFFFFFFFF, SOMBRA = 0xE02A140A, SOMBRA_FRACA = 0x48000000;
	private static final int MADEIRA_ESCURA = 0xFF2B170D, MADEIRA = 0xFF7A4D2A, FILETE = 0xFFD9A441, PANO = 0xFFE6D3A4;

	/** A ala escolhida, lembrada enquanto o jogo está aberto. */
	private static int lembrada = 0;

	private record Area(int x, int y, int w, int h, Runnable acao) {
		boolean tem(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final List<Area> areas = new ArrayList<>();

	public TelaAlas() {
		super(Textos.t("alas.titulo"), Marcadores.Orelha.ALAS);
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		areas.clear();
		final boolean noMundo = minecraft != null && minecraft.player != null;
		final Descobertas sabe = noMundo ? Descobertas.de(minecraft.player) : Descobertas.VAZIA;
		final List<String> meus = noMundo ? QuadrosDasAlas.recebidos(minecraft.player) : List.of();
		final List<Ala> alas = QuadrosDasAlas.alas();
		lembrada = Math.min(lembrada, alas.size() - 1);
		lista(g, alas, sabe, meus, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 14, mx, my);
		final Ala ala = alas.get(lembrada);
		ficha(g, ala, sabe, meus.contains(ala.slug()), lv.meio() + 9, lv.py() + 7, lv.pd() - lv.meio() - 17, lv.ph() - 14, mx, my);
	}

	// ---------------------------------------------------------------- as oito alas

	private void lista(GuiGraphics g, List<Ala> alas, Descobertas sabe, List<String> meus, int x, int y, int w, int h, int mx, int my) {
		centro(g, title.getString(), x + w / 2, y, LivroAntigo.TINTA_VERMELHA);
		LivroAntigo.ornamento(g, x, y + 12, w);
		final int y0 = y + 18, alto = (h - 18) / alas.size();
		for (int i = 0; i < alas.size(); i++) {
			final Ala a = alas.get(i);
			final int k = i, ly = y0 + i * alto, meio = ly + (alto - 2) / 2;
			final Area area = new Area(x, ly, w, alto - 2, () -> lembrada = k);
			areas.add(area);
			final boolean escolhida = i == lembrada, sobre = area.tem(mx, my), ganho = meus.contains(a.slug());
			if (escolhida || sobre)
				g.fill(x, ly, x + w, ly + alto - 2, escolhida ? 0x38A0783C : 0x1CA0783C);
			if (escolhida)
				g.renderOutline(x, ly, w, alto - 2, LivroAntigo.TINTA_VERMELHA);
			quadro(g, a, ganho, x + 3, meio - 6, 18, 12, 1);
			g.drawString(font, a.nome(), x + 25, meio - 4, LivroAntigo.TINTA, false);
			// um grão por galeto da turma: cheio = capturado, vazado = falta
			final int tem = a.capturados(sabe), n = a.turma().size();
			final String quantos = tem + "/" + n;
			g.drawString(font, quantos, x + w - 4 - font.width(quantos), meio - 4, tem == n ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_SUAVE, false);
			for (int j = 0; j < n; j++) {
				final int gx = x + w - 27 - (n - j) * 5;
				g.fill(gx, meio - 2, gx + 4, meio + 2, LivroAntigo.SEPIA);
				g.fill(gx + 1, meio - 1, gx + 3, meio + 1, j < tem ? 0xFFF2B632 : LivroAntigo.PERGAMINHO);
			}
		}
	}

	// ---------------------------------------------------------------- a ala escolhida

	private void ficha(GuiGraphics g, Ala ala, Descobertas sabe, boolean ganho, int x, int y, int w, int h, int mx, int my) {
		centro(g, ala.nome().getString(), x + w / 2, y, LivroAntigo.TINTA_VERMELHA);
		final int n = ala.turma().size(), linhas = (n + 1) / 2;
		final int alto = n > 6 ? 18 : n > 4 ? 22 : 26;
		final PaintingVariant pintura = pintura(ala);
		final int bl = pintura == null ? 3 : pintura.width(), ba = pintura == null ? 2 : pintura.height();

		// de baixo para cima: o prêmio, a turma; o quadro fica com o que sobra
		final List<FormattedCharSequence> premio = font.split(ganho ? Textos.t("alas.pendurar", bl, ba) : Textos.t("alas.premio"), w);
		int py = y + h - premio.size() * 10;
		for (FormattedCharSequence l : premio) {
			g.drawString(font, l, x + (w - font.width(l)) / 2, py, ganho ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_SUAVE, false);
			py += 10;
		}
		final int yTurma = y + h - premio.size() * 10 - 3 - linhas * alto;
		final int sobra = yTurma - (y + 12) - 4;
		final int qa = Math.min(sobra, Math.min(w * ba / bl, 96)), ql = qa * bl / ba;
		quadro(g, ala, ganho, x + (w - ql) / 2, y + 12 + (sobra - qa) / 2, ql, qa, 3);

		List<FormattedCharSequence> dica = null;
		for (int i = 0; i < n; i++) {
			final Especie e = ala.turma().get(i);
			final int cw = w / 2, cx = x + i % 2 * cw, cy = yTurma + i / 2 * alto, lado = alto - 2;
			final Conhecimento con = sabe.conhecimento(e.id());
			final boolean conhecido = con != Conhecimento.DESCONHECIDA, capturado = con == Conhecimento.CAPTURADA;
			final Area area = new Area(cx, cy, cw - 2, alto - 1, () -> {
				if (conhecido && minecraft != null)
					minecraft.setScreen(new TelaEspecie(this, e));
			});
			areas.add(area);
			if (area.tem(mx, my)) {
				g.fill(cx, cy, cx + cw - 2, cy + alto - 1, 0x28A0783C);
				dica = new ArrayList<>(font.split(Component.literal(conhecido ? e.nome() : "???"), 200));
				dica.addAll(font.split(Textos.t(capturado ? "galetario.capturado" : conhecido ? "galetario.encontrado" : "galetario.nao_encontrado")
						.withColor(capturado ? 0xFFC23D : 0xDCC3A0), 200));
				if (conhecido)
					dica.addAll(font.split(Textos.t("galetario.ver_especie").withColor(0xDCC3A0), 200));
				dica.addAll(DicaPista.linhas(font, sabe, e));
			}
			figura(g, e.id(), cx + 1, cy, lado, capturado ? GANHO : conhecido ? SOMBRA : SOMBRA_FRACA);
			g.drawString(font, conhecido ? e.nome() : "???", cx + lado + 4, cy + (lado - 8) / 2,
					capturado ? LivroAntigo.TINTA : conhecido ? LivroAntigo.SEPIA : LivroAntigo.SEPIA_CLARA, false);
		}
		if (dica != null)
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** A pintura da ala ou, antes de ganhar, a moldura com o pano em branco. */
	private void quadro(GuiGraphics g, Ala ala, boolean ganho, int x, int y, int w, int h, int moldura) {
		if (ganho) {
			g.fill(x + 1, y + 1, x + w + 1, y + h + 1, 0x60000000);
			final Identifier desenho = GaletocraftMod.id("textures/painting/" + ala.pintura().identifier().getPath() + ".png");
			g.blit(RenderPipelines.GUI_TEXTURED, desenho, x, y, 0, 0, w, h, 1, 1, 1, 1);
			return;
		}
		g.fill(x, y, x + w, y + h, MADEIRA_ESCURA);
		if (moldura > 1) {
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, MADEIRA);
			g.fill(x + moldura - 1, y + moldura - 1, x + w - moldura + 1, y + h - moldura + 1, FILETE);
		}
		g.fill(x + moldura, y + moldura, x + w - moldura, y + h - moldura, PANO);
		if (moldura > 1) {
			final int lado = Math.min(h - 14, 40);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("rinha/corpo_contorno"), x + (w - lado) / 2, y + (h - lado) / 2, lado, lado, 0x70A0783C);
		}
	}

	private PaintingVariant pintura(Ala ala) {
		return minecraft == null || minecraft.level == null ? null
				: minecraft.level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).get(ala.pintura()).map(r -> r.value()).orElse(null);
	}

	private void centro(GuiGraphics g, String s, int cx, int y, int cor) {
		g.drawString(font, s, cx - font.width(s) / 2, y, cor, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (super.mouseClicked(evento, duplo))
			return true;
		for (Area a : List.copyOf(areas))
			if (a.tem(evento.x(), evento.y())) {
				a.acao().run();
				return true;
			}
		return false;
	}

	/** Para as cenas: abre direto nesta ala. */
	public static void testeEscolher(int ala) {
		lembrada = ala;
	}

	public static int testeEscolhida() {
		return lembrada;
	}
}
