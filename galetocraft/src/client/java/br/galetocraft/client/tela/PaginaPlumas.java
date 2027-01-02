package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Elemento;
import br.galetocraft.mestre.Acampamento;
import br.galetocraft.mestre.Historia;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;

/**
 * As páginas das plumas no Galetário (ideia 19). À esquerda, o estandarte do jogador com as nove plumas; à direita, a
 * gravura do lugar onde acampa o Mestre da pluma tocada. Enquanto falta vencê-lo a página não diz quem ele é: só o lugar. A folha
 * que ele contou da história fica presa no canto da gravura.
 */
final class PaginaPlumas {
	/** Medidas dos desenhos de ferramentas/gerar_plumas.py (o leque nasce no nó) e ferramentas/gerar_lugares.py. */
	private static final int LARG = 168, ALT = 172, LEQUE = 92, NO_X = 84, NO_Y = 91, LUGAR_L = 156, LUGAR_A = 100,
			MEIO = Plumas.MESTRES.size() / 2, PASSO = 19;
	/** A folha da história, em miniatura. */
	private static final int FOLHA_L = 52, FOLHA_A = 33;
	/** A pluma tocada, lembrada enquanto o jogo está aberto (-1 = nenhuma: a página conta o que elas são). */
	private static int tocada = -1;

	private final Font font;
	private final Areas toque;
	/** Canto do estandarte na última vez em que foi desenhado. */
	private int ex = -1000, ey = -1000;

	PaginaPlumas(Font font, Areas toque) {
		this.font = font;
		this.toque = toque;
	}

	/** O que a página da direita diz de uma pluma: de quem falta, nada que entregue o nome. */
	record Dizeres(String titulo, String embaixo, String pe) {
		static Dizeres de(String slug, boolean vencido) {
			final Aprendizado.Mestre m = Aprendizado.get().mestre(slug);
			if (!vencido || m == null)
				return new Dizeres(Textos.s("plumas.sem_cor"), Textos.s("plumas.quem"), Textos.s("plumas.procure"));
			final Lingua l = Lingua.daTela();
			return new Dizeres(m.nome(l), (m.elementoBase() == null ? Elemento.NEUTRO : m.elementoBase()).nome(l), Textos.s("plumas.volta"));
		}
	}

	static void tocar(int i) {
		tocada = i == tocada ? -1 : i;
	}

	/** Abre a página já nesta pluma (−1 = na apresentação). */
	static void mostrar(int i) {
		tocada = i;
	}

	static int tocada() {
		return tocada;
	}

	void desenhar(GuiGraphics g, List<String> vencidos, int pe, int meio, int pd, int py, int ph, int mx, int my) {
		ex = (pe + meio - LARG) / 2;
		ey = py + 4 + (ph - 22 - ALT) / 2;
		int sob = -1;
		for (int i = 0; i < Plumas.MESTRES.size(); i++) {
			final String slug = Plumas.MESTRES.get(i);
			final int k = i;
			final int[] p = ponto(i);
			if (toque.por("pluma" + i, p[0] - 11, p[1] - 11, 22, 22, mx, my, (x, y) -> pluma(x, y) == k, () -> tocar(k)))
				sob = i;
			toque.folha();
			imagem(g, vencidos.contains(slug) ? slug : "palha_" + i, ex, ey, LARG, LEQUE);
		}
		if (tocada >= 0)
			imagem(g, "fio_" + tocada, ex, ey, LARG, LEQUE);
		if (sob >= 0 && sob != tocada)
			imagem(g, "fio_" + sob, ex, ey, LARG, LEQUE);
		imagem(g, "estandarte", ex, ey, LARG, ALT);

		final List<FormattedCharSequence> dica = new ArrayList<>();
		if (sob >= 0 && sob != tocada) {
			final String slug = Plumas.MESTRES.get(sob);
			dica.addAll(font.split(Component.literal(Dizeres.de(slug, vencidos.contains(slug)).titulo()), 200));
			dica.addAll(font.split(Textos.t("plumas.toque").withColor(0xDCC3A0), 200));
		}
		final int x = meio + 8, y = py + 7, w = pd - meio - 16;
		bx = by = -1000;
		if (tocada < 0)
			apresentacao(g, vencidos, x, y, w, mx, my, dica);
		else
			lugar(g, Plumas.MESTRES.get(tocada), vencidos.contains(Plumas.MESTRES.get(tocada)), x, y, w, mx, my, dica);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Página da direita sem pluma tocada: o que elas são e como achar um Mestre. */
	private void apresentacao(GuiGraphics g, List<String> vencidos, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		g.drawString(font, Textos.s("plumas.titulo"), x, y, LivroAntigo.TINTA_VERMELHA, false);
		int ly = linhas(g, Textos.t(vencidos.containsAll(Plumas.MESTRES) ? convite(situacao()) : "plumas.regra"), x, y + 12, w, LivroAntigo.TINTA_SUAVE);
		LivroAntigo.ornamento(g, x, ly + 3, w);
		ly += 10;
		if (vencidos.containsAll(Plumas.MESTRES)) {
			chamado(g, x, ly, w, mx, my, dica);
			return;
		}
		imagem(g, "lugar_fumaca", x + (w - LUGAR_L) / 2, ly, LUGAR_L, LUGAR_A);
		linhas(g, Textos.t("plumas.fumaca", Acampamento.regras().dias()), x, ly + LUGAR_A + 5, w, LivroAntigo.TINTA_SUAVE);
	}

	// ---------------------------------------------------------------- a Noite dos Mestres

	private static final int BOTAO_L = 124, BOTAO_A = 20;
	/** Canto do botão "Chamar os nove" na última vez em que foi desenhado (fora da tela = não apareceu). */
	private int bx = -1000, by = -1000;

	/** Com o estandarte completo, a página é o convite: a roda dos Mestres e o botão de chamar. */
	private void chamado(GuiGraphics g, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final NoiteDosMestres.Situacao s = situacao();
		imagem(g, "lugar_noite", x + (w - LUGAR_L) / 2, y, LUGAR_L, LUGAR_A);
		folha(g, Historia.FIM, x + (w + LUGAR_L) / 2, y + LUGAR_A, mx, my, dica);
		bx = x + (w - BOTAO_L) / 2;
		by = y + LUGAR_A + 4;
		final boolean pode = s == NoiteDosMestres.Situacao.LIVRE, sobre = pode && toque.por("noite", bx, by, BOTAO_L, BOTAO_A, mx, my, () -> {
			// a tela fecha: é hora de achar um bom lugar e esperar os Mestres
			ClientPlayNetworking.send(new NoiteDosMestres.Chamar());
			Minecraft.getInstance().setScreen(null);
		});
		Terreiro.botao(g, font, bx, by, BOTAO_L, BOTAO_A, Textos.s("noite.botao"), sobre, pode);
		if (sobre)
			dica.addAll(font.split(Textos.t("noite.botao.dica"), 200));
	}

	/** O que a página diz em cima da gravura: o convite, o combinado de hoje ou que a vez já foi. */
	private static String convite(NoiteDosMestres.Situacao s) {
		return switch (s) {
			case MARCADA -> "noite.botao.marcada";
			case JA_FOI -> "noite.botao.ja_foi";
			default -> "noite.pagina";
		};
	}

	private static NoiteDosMestres.Situacao situacao() {
		final var jogador = Minecraft.getInstance().player;
		return jogador == null ? NoiteDosMestres.Situacao.FALTA : NoiteDosMestres.situacao(jogador);
	}

	/** O meio do botão "Chamar os nove" (para o teste automático). */
	int[] botao() {
		return new int[] { bx + BOTAO_L / 2, by + BOTAO_A / 2 };
	}

	/** Página da direita de uma pluma: de quem é (se já foi vencido) e a gravura do lugar. */
	private void lugar(GuiGraphics g, String slug, boolean vencido, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final Aprendizado.Mestre m = Aprendizado.get().mestre(slug);
		if (m == null)
			return;
		final Elemento e = m.elementoBase();
		final Dizeres d = Dizeres.de(slug, vencido);
		// o símbolo num medalhão, como na roda dos elementos
		final int tinta = vencido ? LivroAntigo.tinta(e) : LivroAntigo.SEPIA;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("disco"), x, y, 36, 36,
				vencido ? LivroAntigo.misturar(LivroAntigo.TINTA, 0xFF000000 | (e == null ? 0xE8D8B8 : e.cor), 0.5) : 0xFFE6D0A0);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("anel"), x, y, 36, 36, tinta);
		if (vencido)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(e == null ? "terreiro" : LivroAntigo.spriteElemento(e)), x + 6, y + 6, 24, 24);
		else {
			g.pose().pushMatrix();
			g.pose().translate(x + 13, y + 10);
			g.pose().scale(2, 2);
			g.drawString(font, "?", 0, 0, LivroAntigo.SEPIA, false);
			g.pose().popMatrix();
		}
		g.drawString(font, LivroAntigo.caber(font, d.titulo(), w - 42), x + 42, y + 9, LivroAntigo.TINTA, false);
		g.drawString(font, d.embaixo(), x + 42, y + 20, tinta, false);
		final int ix = x + (w - LUGAR_L) / 2, iy = y + 42;
		imagem(g, "lugar_" + slug, ix, iy, LUGAR_L, LUGAR_A);
		linhas(g, Component.literal(d.pe()), x, iy + LUGAR_A + 5, w, LivroAntigo.TINTA_SUAVE);
		final boolean noLugar = toque.ler("lugar", ix, iy, LUGAR_L, LUGAR_A, mx, my);
		if (!folha(g, slug, ix + LUGAR_L, iy + LUGAR_A, mx, my, dica) && noLugar)
			dica.addAll(font.split(Textos.t("plumas.lugares", String.join(", ", biomas(m.biomas()))), 200));
	}

	/** A folha da história no canto da gravura, se a pessoa já a tem: um toque a abre. Devolve se está acesa. */
	private boolean folha(GuiGraphics g, String qual, int direita, int embaixo, int mx, int my, List<FormattedCharSequence> dica) {
		final var jogador = Minecraft.getInstance().player;
		if (jogador == null || !Historia.sabe(jogador, qual))
			return false;
		final int x = direita - FOLHA_L, y = embaixo - FOLHA_A - 5;
		final boolean sobre = toque.por("folha", x - 3, y - 3, FOLHA_L + 6, FOLHA_A + 6, mx, my,
				() -> Minecraft.getInstance().setScreen(TelaFolha.reler(qual, Minecraft.getInstance().screen)));
		toque.folha();
		g.fill(x - 1, y - 1, x + FOLHA_L + 5, y + FOLHA_A + 5, 0x60000000);
		g.fill(x - 3, y - 3, x + FOLHA_L + 3, y + FOLHA_A + 3, sobre ? 0xFFFFF6DC : 0xFFF7EACB);
		g.renderOutline(x - 3, y - 3, FOLHA_L + 6, FOLHA_A + 6, sobre ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/gui/historia/livro_" + qual + ".png"), x, y, 0, 0, FOLHA_L, FOLHA_A, LUGAR_L, LUGAR_A, LUGAR_L, LUGAR_A);
		if (sobre)
			dica.addAll(font.split(Textos.t(Historia.FIM.equals(qual) ? "historia.reler.final" : "historia.reler"), 200));
		return sobre;
	}

	private int linhas(GuiGraphics g, Component texto, int x, int y, int w, int cor) {
		for (FormattedCharSequence l : font.split(texto, w)) {
			g.drawString(font, l, x, y, cor, false);
			y += 10;
		}
		return y;
	}

	private static void imagem(GuiGraphics g, String nome, int x, int y, int w, int h) {
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "textures/gui/plumas/" + nome + ".png"), x, y, 0, 0, w, h, w, h);
	}

	/** Os nomes dos biomas de uma lista de dados ("plains", "#is_forest"), na língua do jogo e sem repetir. */
	static List<String> biomas(List<String> chaves) {
		final Set<String> nomes = new LinkedHashSet<>();
		final var mundo = Minecraft.getInstance().level;
		for (String c : chaves)
			if (!c.startsWith("#"))
				nomes.add(bioma(Identifier.parse(c)));
			else if (mundo != null)
				mundo.registryAccess().lookupOrThrow(Registries.BIOME).getTagOrEmpty(TagKey.create(Registries.BIOME, Identifier.parse(c.substring(1))))
						.forEach(b -> b.unwrapKey().ifPresent(k -> nomes.add(bioma(k.identifier()))));
		return List.copyOf(nomes);
	}

	private static String bioma(Identifier id) {
		return Component.translatable(id.toLanguageKey("biome")).getString();
	}

	/** A pluma neste ponto da tela, ou -1: o ângulo a partir do nó diz qual, e a distância, se é nela mesmo. */
	private int pluma(double mx, double my) {
		final double dx = mx - ex - NO_X, dy = ey + NO_Y - my, longe = Math.hypot(dx, dy);
		if (longe < 18 || longe > 87)
			return -1;
		final double passos = Math.toDegrees(Math.atan2(dx, dy)) / PASSO;
		final int i = (int) Math.round(passos);
		// a pluma tem uns 11 px para cada lado da haste
		return Math.abs(i) > MEIO || Math.abs(Math.toRadians((passos - i) * PASSO)) * longe > 11 ? -1 : i + MEIO;
	}

	/** Onde clicar na pluma {@code i} (para o teste automático): bem no símbolo dela. */
	int[] ponto(int i) {
		final double a = Math.toRadians((i - MEIO) * PASSO);
		return new int[] { (int) Math.round(ex + NO_X + Math.sin(a) * 66), (int) Math.round(ey + NO_Y - Math.cos(a) * 66) };
	}
}
