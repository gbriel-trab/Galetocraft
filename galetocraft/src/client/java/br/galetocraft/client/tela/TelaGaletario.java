package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Galetário (tecla H): o livro dos galetos, com estética de livro antigo (pedido do dono, 21/11): capa de couro
 * com cantoneiras douradas, duas páginas de pergaminho com lombada, fitas marcadoras como abas e texto em tinta.
 * <ul>
 * <li><b>Começo</b> (páginas 1–2, introdução): a roda dos elementos (setas = ×2, modelo do dono) e, na página da
 * direita, a legenda e a lição da Rinha: com vantagem de elemento um golpe forte decide a luta, então em
 * desvantagem se troca de galeto (decisão do dono, 21/11). Abre sozinha depois da escolha do inicial.</li>
 * <li><b>Espécies</b> (páginas 3–4): as 23 pranchas numeradas. Só o que já foi capturado mostra o ícone e o
 * nome (status só depois de obter o galeto, pedido do dono); o resto é silhueta em sépia.</li>
 * </ul>
 * Pouco texto: o detalhe aparece ao passar o mouse.
 */
public class TelaGaletario extends TelaBase {
	// tinta e papel
	private static final int PERGAMINHO = 0xFFF0DFB6, TINTA = 0xFF3B2414, TINTA_SUAVE = 0xFF6B4A2C, TINTA_VERMELHA = 0xFF8B1E1E,
			TINTA_VERDE = 0xFF2E6B1E, SEPIA = 0xFFB0946A, SEPIA_CLARA = 0xFFCDB68A, CREME = 0xFFFFF4E0, DOURADO = 0xFFFFC23D,
			VERDE = 0xFF7BCB45;
	/** Os 6 elementos da matriz (o Nexo é exclusivo do #023 e não entra na introdução). */
	private static final Elemento[] ELEMENTOS = { Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO };

	/** Aba lembrada enquanto o jogo está aberto: 0 = Começo, 1 = Espécies. */
	private static int abaLembrada = 0;
	private int aba;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaGaletario() {
		this(abaLembrada);
	}

	/** Abre numa aba específica (0 = Começo, 1 = Espécies). */
	public TelaGaletario(int aba) {
		super(Component.literal("Galetário"));
		this.aba = aba;
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	/** Espécies que o jogador tem (equipe + reservas), na ordem em que aparecem. */
	private Set<String> capturadas() {
		final Set<String> s = new LinkedHashSet<>();
		final EquipeTreinador eq = equipe();
		eq.equipe().forEach(g -> s.add(g.especie()));
		eq.reservas().forEach(g -> s.add(g.especie()));
		return s;
	}

	private EquipeTreinador.Guardado primeiroDa(String especie) {
		final EquipeTreinador eq = equipe();
		for (EquipeTreinador.Guardado g : eq.equipe())
			if (g.especie().equals(especie))
				return g;
		for (EquipeTreinador.Guardado g : eq.reservas())
			if (g.especie().equals(especie))
				return g;
		return null;
	}

	private static Identifier sprite(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "galetario/" + nome);
	}

	// ---------------------------------------------------------------- o livro

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final int w = Math.min(width - 16, 380), h = Math.min(height - 12, 240);
		final int x = (width - w) / 2, y = (height - h) / 2;

		// sombra e capa de couro
		g.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x80000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_capa"), x, y, w, h);

		// título gravado na capa (relevo: sombra escura em cima e ouro)
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 10, y + 5, 14, 14);
		g.drawString(font, "Galetário", x + 28, y + 10, 0xFF2A140A, false);
		g.drawString(font, "Galetário", x + 28, y + 9, 0xFFE8B850, false);

		// páginas de pergaminho e lombada
		final int py = y + 24, ph = h - 31, meio = x + w / 2;
		final int pe = x + 7, pd = x + w - 7;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_pagina"), pe, py, meio - pe, ph);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_pagina"), meio, py, pd - meio, ph);
		lombada(g, meio, py, ph);

		final int total = DadosGaletocraft.get().totalEspecies();
		if (aba == 0) {
			comecoEsquerda(g, pe + 6, py + 6, meio - pe - 14, ph - 18, mx, my);
			comecoDireita(g, meio + 8, py + 8, pd - meio - 16, ph - 22, mx, my);
		} else
			especies(g, pe, meio, pd, py, ph, mx, my);
		final int pag = aba == 0 ? 1 : 3;
		numeroPagina(g, (pe + meio) / 2, py + ph - 11, pag);
		numeroPagina(g, (meio + pd) / 2, py + ph - 11, pag + 1);

		// fitas marcadoras (abas) penduradas na faixa de couro do topo
		final String[] nomes = { "Começo", "Espécies " + capturadas().size() + "/" + total };
		final int[] cores = { 0xFF9E2A22, 0xFF2F6B3A };
		int fx = pd - 6;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int fw = font.width(nomes[i]) + 12;
			fx -= fw;
			final boolean ativa = i == aba, s = mx >= fx && mx < fx + fw && my >= y + 2 && my < y + 22;
			fita(g, fx, y + 2, fw, ativa ? 17 : s ? 15 : 13, cores[i], nomes[i], ativa);
			final int k = i;
			areas.add(new Area(fx, y + 2, fw, 20, () -> {
				aba = k;
				abaLembrada = k;
			}));
			fx -= 4;
		}
	}

	/** Sombra da dobra no meio do livro, mais escura no centro. */
	private static void lombada(GuiGraphics g, int meio, int y, int h) {
		final int[] sombra = { 0x10000000, 0x1C000000, 0x2A000000, 0x3C000000, 0x55000000 };
		for (int i = 0; i < sombra.length; i++) {
			g.fill(meio - sombra.length + i, y + 2, meio - sombra.length + i + 1, y + h - 2, sombra[i]);
			g.fill(meio + sombra.length - 1 - i, y + 2, meio + sombra.length - i, y + h - 2, sombra[i]);
		}
		g.fill(meio, y, meio + 1, y + h, 0xFF8A6A40);
	}

	/** Fita marcadora: tecido colorido com a ponta em "V". */
	private void fita(GuiGraphics g, int x, int y, int w, int comp, int cor, String txt, boolean ativa) {
		final int escura = misturar(cor, 0xFF000000, 0.35);
		g.fill(x, y, x + w, y + comp, cor);
		g.fill(x, y, x + 1, y + comp, escura);
		g.fill(x + w - 1, y, x + w, y + comp, escura);
		// ponta em V
		for (int k = 0; k < 4; k++) {
			g.fill(x, y + comp + k, x + w / 2 - k - 1, y + comp + k + 1, cor);
			g.fill(x + w / 2 + k + 1, y + comp + k, x + w, y + comp + k + 1, cor);
		}
		g.drawString(font, txt, x + 6, y + comp - 10, ativa ? 0xFFFFF0C8 : 0xFFE6CFA8, false);
	}

	private void numeroPagina(GuiGraphics g, int cx, int y, int n) {
		final String s = "— " + n + " —";
		pequeno(g, s, cx, y, SEPIA, true);
	}

	// ---------------------------------------------------------------- Começo (páginas 1 e 2)

	/** Elementos que este ataca com ×2 (forte) ou que atacam este com ×2 (medo). */
	private static List<Elemento> vence(Elemento e) {
		final List<Elemento> l = new ArrayList<>();
		for (Elemento o : ELEMENTOS)
			if (DadosGaletocraft.get().multiplicador(e, o) >= 2)
				l.add(o);
		return l;
	}

	private static List<Elemento> teme(Elemento e) {
		final List<Elemento> l = new ArrayList<>();
		for (Elemento o : ELEMENTOS)
			if (DadosGaletocraft.get().multiplicador(o, e) >= 2)
				l.add(o);
		return l;
	}

	private static String lista(List<Elemento> l) {
		final StringBuilder sb = new StringBuilder();
		for (int i = 0; i < l.size(); i++)
			sb.append(i == 0 ? "" : i == l.size() - 1 ? " e " : ", ").append(l.get(i).nome);
		return sb.toString();
	}

	/** Ordem dos elementos ao redor da roda, começando no topo e seguindo no sentido horário. */
	private static final Elemento[] RODA = { Elemento.FOGO, Elemento.AR, Elemento.PLANTA, Elemento.ELETRICO, Elemento.AGUA,
			Elemento.TERRA };
	/** Raio dos círculos de elemento (sprites de 36 px). */
	private static final int R_ELEM = 18;

	private static String spriteElemento(Elemento e) {
		return switch (e) {
			case FOGO -> "fogo";
			case AGUA -> "agua";
			case PLANTA -> "planta";
			case TERRA -> "terra";
			case AR -> "ar";
			default -> "eletrico";
		};
	}

	/** Cor do elemento escurecida como tinta, para ler bem no pergaminho. */
	private static int tintaDe(Elemento e) {
		return misturar(0xFF000000 | e.cor, TINTA, 0.35);
	}

	/** Mistura duas cores opacas (t = 0 → a, 1 → b). */
	private static int misturar(int a, int b, double t) {
		final int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		final int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		final int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | gg << 8 | bb;
	}

	/** Um traço reto (rotacionado) de espessura {@code esp}. */
	private static void traco(GuiGraphics g, float x1, float y1, float x2, float y2, int cor, int esp) {
		final float dx = x2 - x1, dy = y2 - y1;
		final int len = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy)) + 1;
		g.pose().pushMatrix();
		g.pose().translate(x1, y1);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.pose().translate(0, -esp / 2f);
		g.fill(0, 0, len, esp, cor);
		g.pose().popMatrix();
	}

	private static float dist(float x1, float y1, float x2, float y2) {
		return (float) Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2));
	}

	/**
	 * Seta de {@code de} para {@code para}: reta entre vizinhos e no triângulo Fogo–Planta–Água; curva por fora
	 * (contornando o elemento pulado) no triângulo Ar–Elétrico–Terra, como no esquema do dono.
	 */
	private void seta(GuiGraphics g, float[][] pos, int de, int para, float cx, float cy, float bojo, int cor, int esp) {
		final float x0 = pos[de][0], y0 = pos[de][1], x2 = pos[para][0], y2 = pos[para][1];
		float qx = (x0 + x2) / 2, qy = (y0 + y2) / 2;
		final int dif = (para - de + 6) % 6;
		if ((dif == 2 || dif == 4) && de % 2 == 1) {
			final int meio = dif == 2 ? (de + 1) % 6 : (de + 5) % 6;
			final float ux = pos[meio][0] - cx, uy = pos[meio][1] - cy, n = (float) Math.sqrt(ux * ux + uy * uy);
			final float px = cx + ux / n * bojo, py = cy + uy / n * bojo;
			qx = 2 * px - (x0 + x2) / 2;
			qy = 2 * py - (y0 + y2) / 2;
		}
		final int passos = 28;
		float ax = Float.NaN, ay = 0, ultX = 0, ultY = 0, penX = 0, penY = 0;
		for (int i = 0; i <= passos; i++) {
			final float t = i / (float) passos, a = (1 - t) * (1 - t), b = 2 * (1 - t) * t, c = t * t;
			final float x = a * x0 + b * qx + c * x2, y = a * y0 + b * qy + c * y2;
			if (dist(x, y, x0, y0) <= R_ELEM + 2 || dist(x, y, x2, y2) <= R_ELEM + 3)
				continue;
			if (!Float.isNaN(ax))
				traco(g, ax, ay, x, y, cor, esp);
			penX = ultX;
			penY = ultY;
			ultX = x;
			ultY = y;
			ax = x;
			ay = y;
		}
		if (Float.isNaN(ax))
			return;
		g.pose().pushMatrix();
		g.pose().translate(ultX, ultY);
		g.pose().rotate((float) Math.atan2(ultY - penY, ultX - penX));
		g.pose().translate(-4.5f, -3.5f);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("seta"), 0, 0, 7, 7, cor);
		g.pose().popMatrix();
	}

	/** Página 1: a roda dos elementos desenhada a tinta no pergaminho. */
	private void comecoEsquerda(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final float R = Math.max(40, Math.min((h - 8) / 2.5f, (w - 10) / 2.2f));
		final float bojo = R + R_ELEM + 5;
		final float altura = bojo + R + R_ELEM;
		final float cx = x + w / 2f, cy = y + (h - altura) / 2f + bojo;
		final float[][] pos = new float[6][2];
		for (int i = 0; i < 6; i++) {
			final double ang = Math.toRadians(-90 + 60 * i);
			pos[i][0] = cx + (float) (R * Math.cos(ang));
			pos[i][1] = cy + (float) (R * Math.sin(ang));
		}
		int sob = -1;
		for (int i = 0; i < 6; i++)
			if (dist(mx, my, pos[i][0], pos[i][1]) <= R_ELEM)
				sob = i;

		// setas a tinta; com o mouse num elemento, só as dele ficam fortes
		for (int i = 0; i < 6; i++)
			for (Elemento alvo : vence(RODA[i])) {
				int j = 0;
				while (RODA[j] != alvo)
					j++;
				final boolean dele = sob == i || sob == j;
				final int base = tintaDe(RODA[i]);
				final int cor = sob < 0 ? misturar(PERGAMINHO, base, 0.85) : dele ? base : misturar(PERGAMINHO, base, 0.2);
				seta(g, pos, i, j, cx, cy, bojo, cor, dele && sob >= 0 ? 2 : 1);
			}

		// centro: o galo num medalhão de pergaminho
		final int mcx = Math.round(cx) - 18, mcy = Math.round(cy) - 18;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("disco"), mcx, mcy, 36, 36, 0xFFE6D0A0);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("anel"), mcx, mcy, 36, 36, TINTA_SUAVE);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), mcx + 8, mcy + 8, 20, 20);

		// círculos dos elementos
		for (int i = 0; i < 6; i++) {
			final Elemento e = RODA[i];
			final int px = Math.round(pos[i][0]) - 18, py = Math.round(pos[i][1]) - 18;
			final int cor = 0xFF000000 | e.cor;
			final boolean apagado = sob >= 0 && sob != i && !vence(RODA[sob]).contains(e) && !teme(RODA[sob]).contains(e);
			final int disco = misturar(TINTA, cor, 0.5);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("disco"), px, py, 36, 36, apagado ? misturar(PERGAMINHO, disco, 0.35) : disco);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("anel"), px, py, 36, 36,
					sob == i ? 0xFFD49A1E : apagado ? misturar(PERGAMINHO, tintaDe(e), 0.35) : tintaDe(e));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(spriteElemento(e)), px + 12, py + 6, 12, 12, apagado ? 0x80FFFFFF : 0xFFFFFFFF);
			pequeno(g, e.nome, px + 18, py + 21, apagado ? 0xFFE8D8B8 : CREME, true);
		}
		if (sob >= 0) {
			final Elemento e = RODA[sob];
			final List<FormattedCharSequence> dica = new ArrayList<>();
			dica.addAll(font.split(Component.literal(e.nome).withColor(e.cor), 210));
			dica.addAll(font.split(Component.literal("▲ Golpes de " + e.nome + " tiram o dobro de " + lista(vence(e)) + ".").withColor(VERDE & 0xFFFFFF), 210));
			dica.addAll(font.split(Component.literal("▼ Galetos de " + e.nome + " levam o dobro de " + lista(teme(e)) + ".").withColor(0xFF8A80), 210));
			g.setTooltipForNextFrame(font, dica, mx, my);
		}
	}

	/** Página 2: título, legenda das setas e a lição (com selo de cera). */
	private void comecoDireita(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		List<FormattedCharSequence> dica = null;
		int ly = y;
		g.drawString(font, "Vantagens elementais", x, ly, TINTA_VERMELHA, false);
		ly += 11;
		for (FormattedCharSequence l : font.split(Component.literal("Siga as setas de cada elemento.").withStyle(ChatFormatting.ITALIC),
				(int) (w / 0.75f))) {
			pequenoSeq(g, l, x, ly, TINTA_SUAVE);
			ly += 8;
		}
		ly += 3;
		ornamento(g, x, ly, w);
		ly += 8;

		final String[][] legenda = { { "2×", "na direção da seta: o dano dobra" }, { "0,5×", "no sentido inverso: metade" },
				{ "1×", "iguais ou sem ligação" } };
		final int[] cores = { TINTA_VERDE, TINTA_VERMELHA, TINTA_SUAVE };
		final String[] dicas = { "A seta aponta para quem leva o dobro: um golpe forte assim pode decidir a Rinha de uma vez.",
				"Atacar contra a seta tira só metade. Melhor usar outro golpe ou outro galeto.",
				"Mesmo elemento ou sem seta entre eles: dano normal." };
		for (int i = 0; i < legenda.length; i++) {
			final int top = ly;
			g.pose().pushMatrix();
			g.pose().translate(x, ly);
			g.pose().scale(1.5f, 1.5f);
			g.drawString(font, legenda[i][0], 0, 0, cores[i], false);
			g.pose().popMatrix();
			final int tx = x + 40;
			int ty = ly + 2;
			for (FormattedCharSequence l : font.split(Component.literal(legenda[i][1]), (int) ((w - 40) / 0.75f))) {
				pequenoSeq(g, l, tx, ty, TINTA);
				ty += 8;
			}
			ly = Math.max(ly + 22, ty + 8);
			if (mx >= x && mx < x + w && my >= top && my < ly)
				dica = font.split(Component.literal(dicas[i]), 210);
		}

		// a lição, com selo de cera
		ornamento(g, x, ly + 1, w);
		int ny = ly + 10;
		for (FormattedCharSequence l : font.split(Component.literal("Passe o mouse num elemento da roda para ver contra quem ele vence.")
				.withStyle(ChatFormatting.ITALIC), (int) (w / 0.75f))) {
			pequenoSeq(g, l, x, ny, TINTA_SUAVE);
			ny += 8;
		}
		ly = ny;
		final int sy = Math.max(ly + 8, y + h - 30);
		final boolean s = mx >= x && mx < x + w && my >= sy - 2 && my < sy + 26;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("selo"), x, sy, 22, 22);
		g.drawString(font, "⇄", x + 7, sy + 7, s ? 0xFFFFE08A : DOURADO, false);
		g.drawString(font, "Em desvantagem?", x + 28, sy + 2, TINTA, false);
		g.drawString(font, Component.literal("Troque!").withStyle(ChatFormatting.BOLD), x + 28, sy + 12, TINTA_VERMELHA, false);
		if (s)
			dica = font.split(Component.literal("Se o rival vence o seu elemento, abra GALETOS na Rinha e chame um companheiro que resista a ele."), 210);
		if (dica != null)
			g.setTooltipForNextFrame(font, dica, mx, my);
	}

	/** Linha ornamental de tinta: ─── ◆ ─── */
	private static void ornamento(GuiGraphics g, int x, int y, int w) {
		final int c = x + w / 2;
		g.fill(x + 4, y, c - 4, y + 1, SEPIA);
		g.fill(c + 4, y, x + w - 4, y + 1, SEPIA);
		g.fill(c - 1, y - 2, c + 1, y + 3, SEPIA);
		g.fill(c - 2, y - 1, c + 2, y + 2, SEPIA);
	}

	// ---------------------------------------------------------------- Espécies (páginas 3 e 4)

	/** 12 pranchas na página da esquerda e 11 na da direita (3 colunas × 4 linhas). */
	private void especies(GuiGraphics g, int pe, int meio, int pd, int py, int ph, int mx, int my) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int total = d.totalEspecies();
		final Set<String> tem = capturadas();
		final int colunas = 3, linhas = 4, porPagina = colunas * linhas, esp = 4;
		List<FormattedCharSequence> dica = null;
		for (int n = 1; n <= total; n++) {
			final Especie e = d.especie(n);
			if (e == null)
				continue;
			final int i = (n - 1) % porPagina;
			final boolean direita = n > porPagina;
			final int x0 = direita ? meio + 8 : pe + 7, x1 = direita ? pd - 7 : meio - 8;
			final int y0 = py + 7, y1 = py + ph - 14;
			final int cw = (x1 - x0 - (colunas - 1) * esp) / colunas, ch = (y1 - y0 - (linhas - 1) * esp) / linhas;
			final int cx = x0 + (i % colunas) * (cw + esp), cy = y0 + (i / colunas) * (ch + esp);
			final boolean capturada = tem.contains(e.id()), noJogo = EscolhaInicial.disponivel(e);
			final boolean s = mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;

			// prancha: moldura fina a tinta com fundo levemente mais escuro
			g.fill(cx, cy, cx + cw, cy + ch, capturada && s ? 0x30A0783C : 0x18A0783C);
			g.renderOutline(cx, cy, cw, ch, capturada ? (s ? TINTA : TINTA_SUAVE) : SEPIA_CLARA);
			if (capturada) {
				final int lado = Math.min(cw - 10, ch - 20);
				if (!icone(g, e.id(), cx + (cw - lado) / 2, cy + 9, lado))
					modelo(g, e.id(), cx + 2, cy + 2, cx + cw - 2, cy + ch - 11, mx, my);
				final String nome = font.width(e.nome()) * 0.75f > cw - 4 ? e.nome().substring(0, Math.min(6, e.nome().length())) + "." : e.nome();
				pequeno(g, nome, cx + cw / 2f, cy + ch - 9, TINTA, true);
			} else {
				final int lado = Math.min(cw - 16, ch - 20);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						cx + (cw - lado) / 2, cy + 9, lado, lado, noJogo ? SEPIA : SEPIA_CLARA);
				pequeno(g, "???", cx + cw / 2f, cy + ch - 9, noJogo ? SEPIA : SEPIA_CLARA, true);
			}
			pequeno(g, "Nº " + String.format("%03d", n), cx + 2, cy + 2, capturada ? TINTA_VERMELHA : SEPIA, false);
			if (s) {
				dica = new ArrayList<>();
				if (capturada) {
					final Elemento el = e.elementos().isEmpty() ? null : e.elementos().get(0);
					dica.addAll(font.split(Component.literal(e.codigo() + " " + e.nome()), 200));
					final StringBuilder els = new StringBuilder();
					for (Elemento x2 : e.elementos())
						els.append(els.length() == 0 ? "" : " · ").append(x2.nome);
					dica.addAll(font.split(Component.literal(els.toString()).withColor(el == null ? 0xFFC23D : el.cor), 200));
					dica.addAll(font.split(Component.literal("Clique para ver a ficha").withColor(0xDCC3A0), 200));
					final String id = e.id();
					areas.add(new Area(cx, cy, cw, ch, () -> {
						final EquipeTreinador.Guardado gd = primeiroDa(id);
						if (gd != null && minecraft != null)
							minecraft.setScreen(new TelaGaleto(this, gd));
					}));
				} else
					dica.addAll(font.split(Component.literal(noJogo ? "Ainda não capturado" : "Em breve no jogo"), 200));
			}
		}
		if (dica != null)
			g.setTooltipForNextFrame(font, dica, mx, my);
	}

	// ---------------------------------------------------------------- texto

	/** Texto em 75%: centrado em cx quando {@code centro}, senão a partir de cx. */
	private void pequeno(GuiGraphics g, String s, float cx, float y, int cor, boolean centro) {
		final float esc = 0.75f;
		g.pose().pushMatrix();
		g.pose().translate(centro ? cx - font.width(s) * esc / 2f : cx, y);
		g.pose().scale(esc, esc);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	/** Uma linha já quebrada em 75%. */
	private void pequenoSeq(GuiGraphics g, FormattedCharSequence s, int x, int y, int cor) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.75f, 0.75f);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			final Area a = areas.get(i);
			if (evento.x() >= a.x() && evento.x() < a.x() + a.w() && evento.y() >= a.y() && evento.y() < a.y() + a.h()) {
				a.acao().run();
				return true;
			}
		}
		return super.mouseClicked(evento, duplo);
	}
}
