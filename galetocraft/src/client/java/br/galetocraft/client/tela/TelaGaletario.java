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
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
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
 * <li><b>Espécies</b> (páginas 3–4): as 24 pranchas numeradas. Só o que já foi capturado mostra o ícone e o
 * nome (status só depois de obter o galeto, pedido do dono); o resto é silhueta em sépia.</li>
 * <li><b>Galolpeteca</b> (páginas 5–6): os golpes.</li>
 * <li><b>Plumas</b> (páginas 7–8): o estandarte com as sete plumas dos Mestres e o lugar onde cada um acampa.</li>
 * </ul>
 * Pouco texto: o detalhe aparece ao passar o mouse.
 */
public class TelaGaletario extends TelaBase {
	private static final int PERGAMINHO = LivroAntigo.PERGAMINHO, TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE,
			TINTA_VERMELHA = LivroAntigo.TINTA_VERMELHA, TINTA_VERDE = LivroAntigo.TINTA_VERDE, SEPIA = LivroAntigo.SEPIA,
			SEPIA_CLARA = LivroAntigo.SEPIA_CLARA, CREME = 0xFFFFF4E0, DOURADO = 0xFFFFC23D, VERDE = 0xFF7BCB45;
	/** Os 6 elementos da matriz (o Nexo é exclusivo do #023 e não entra na introdução). */
	private static final Elemento[] ELEMENTOS = { Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO };

	/** Aba lembrada enquanto o jogo está aberto: 0 = Começo, 1 = Espécies, 2 = Galolpeteca, 3 = Plumas. */
	private static int abaLembrada = 0;
	private int aba;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaGaletario() {
		this(abaLembrada);
	}

	/** Abre numa aba específica (0 = Começo, 1 = Espécies, 2 = Galolpeteca, 3 = Plumas). */
	public TelaGaletario(int aba) {
		super(Component.literal("Galetário"));
		this.aba = aba;
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	/** O que o jogador já descobriu (encontros, capturas, níveis). */
	private br.galetocraft.captura.Descobertas descobertas() {
		return minecraft == null || minecraft.player == null ? br.galetocraft.captura.Descobertas.VAZIA
				: br.galetocraft.captura.Descobertas.de(minecraft.player);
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
		return LivroAntigo.sprite(nome);
	}

	// ---------------------------------------------------------------- o livro

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, "Galetário");
		final int y = lv.y(), py = lv.py(), ph = lv.ph(), meio = lv.meio(), pe = lv.pe(), pd = lv.pd();

		final int total = DadosGaletocraft.get().totalEspecies();
		if (aba == 0) {
			comecoEsquerda(g, pe + 6, py + 4, meio - pe - 14, ph - 22, mx, my);
			comecoDireita(g, meio + 8, py + 8, pd - meio - 16, ph - 22, mx, my);
		} else if (aba == 1)
			especies(g, pe, meio, pd, py, ph, mx, my);
		else if (aba == 3)
			plumas().desenhar(g, vencidos(), pe, meio, pd, py, ph, mx, my);
		else
			galolpeteca().desenhar(g, descobertas(), pe, meio, pd, py, ph, mx, my);
		final int pag = aba * 2 + 1;
		LivroAntigo.numeroPagina(g, font, (pe + meio) / 2, py + ph - 11, String.valueOf(pag));
		LivroAntigo.numeroPagina(g, font, (meio + pd) / 2, py + ph - 11, String.valueOf(pag + 1));

		// fitas marcadoras (abas) penduradas na faixa de couro do topo
		final String[] nomes = { "Começo", "Espécies " + descobertas().encontradas() + "/" + total, "Galolpeteca",
				Textos.s("plumas.fita", vencidos().size(), Plumas.MESTRES.size()) };
		final int[] cores = { LivroAntigo.FITA_VERMELHA, LivroAntigo.FITA_VERDE, LivroAntigo.FITA_DOURADA, 0xFF8A4A1E };
		int fx = pd - 6;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int fw = font.width(nomes[i]) + 8;
			fx -= fw;
			final boolean ativa = i == aba, s = mx >= fx && mx < fx + fw && my >= y + 2 && my < y + 22;
			LivroAntigo.fita(g, font, fx, y + 2, fw, ativa ? 17 : s ? 15 : 13, cores[i], nomes[i], ativa);
			final int k = i;
			areas.add(new Area(fx, y + 2, fw, 20, () -> {
				aba = k;
				abaLembrada = k;
			}));
			fx -= 3;
		}
		// a fita pequena abre os sons do terreiro
		fx -= 16;
		final boolean s = mx >= fx && mx < fx + 16 && my >= y + 2 && my < y + 22;
		LivroAntigo.fita(g, font, fx, y + 2, 16, s ? 15 : 13, Terreiro.PANO_MARROM, "♪", false);
		if (s)
			g.setTooltipForNextFrame(font, font.split(Textos.t("sons.titulo"), 210), mx, my, Terreiro.DICA);
		areas.add(new Area(fx, y + 2, 16, 20, () -> {
			if (minecraft != null)
				minecraft.setScreen(new TelaSons(this));
		}));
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
		return LivroAntigo.tinta(e);
	}

	private static int misturar(int a, int b, double t) {
		return LivroAntigo.misturar(a, b, t);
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
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(spriteElemento(e)), px + 6, py + 3, 24, 24, apagado ? 0x80FFFFFF : 0xFFFFFFFF);
			// nome em faixa escura logo abaixo do ícone, em letra inteira
			final int nw = font.width(e.nome) + 6, nx = px + 18 - nw / 2;
			g.fill(nx, py + 26, nx + nw, py + 37, apagado ? 0xC0806040 : 0xF0241408);
			g.drawString(font, e.nome, nx + 3, py + 28, apagado ? 0xFFE8D8B8 : CREME, false);
		}
		if (sob >= 0) {
			final Elemento e = RODA[sob];
			final List<FormattedCharSequence> dica = new ArrayList<>();
			dica.addAll(font.split(Component.literal(e.nome).withColor(e.cor), 210));
			dica.addAll(font.split(Component.literal("▲ Golpes de " + e.nome + " tiram o dobro de " + lista(vence(e)) + ".").withColor(VERDE & 0xFFFFFF), 210));
			dica.addAll(font.split(Component.literal("▼ Galetos de " + e.nome + " levam o dobro de " + lista(teme(e)) + ".").withColor(0xFF8A80), 210));
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
		}
	}

	/** Página 2: título, legenda das setas e a lição (com selo de cera). */
	private void comecoDireita(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		List<FormattedCharSequence> dica = null;
		int ly = y;
		g.drawString(font, "Vantagens elementais", x, ly, TINTA_VERMELHA, false);
		ly += 11;
		for (FormattedCharSequence l : font.split(Component.literal("Siga as setas de cada elemento."), w)) {
			pequenoSeq(g, l, x, ly, TINTA_SUAVE);
			ly += 10;
		}
		ly += 3;
		ornamento(g, x, ly, w);
		ly += 8;

		final String[][] legenda = { { "2×", "na direção da seta" }, { "0,5×", "no sentido inverso" },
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
			for (FormattedCharSequence l : font.split(Component.literal(legenda[i][1]), w - 40)) {
				pequenoSeq(g, l, tx, ty, TINTA);
				ty += 10;
			}
			ly = Math.max(ly + 18, ty + 5);
			if (mx >= x && mx < x + w && my >= top && my < ly)
				dica = font.split(Component.literal(dicas[i]), 210);
		}

		// a lição, com selo de cera
		ornamento(g, x, ly + 1, w);
		final int sy = Math.max(ly + 8, y + h - 26);
		// nota: só se couber entre a legenda e o selo
		final List<FormattedCharSequence> nota = font.split(Component.literal("Passe o mouse num elemento para ver os detalhes."), w);
		if (ly + 8 + nota.size() * 10 <= sy - 3) {
			int ny = ly + 8;
			for (FormattedCharSequence l : nota) {
				pequenoSeq(g, l, x, ny, TINTA_SUAVE);
				ny += 10;
			}
		}
		final boolean s = mx >= x && mx < x + w && my >= sy - 2 && my < sy + 26;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("selo"), x, sy, 22, 22);
		g.drawString(font, "⇄", x + 7, sy + 7, s ? 0xFFFFE08A : DOURADO, false);
		g.drawString(font, "Em desvantagem?", x + 28, sy + 2, TINTA, false);
		g.drawString(font, Component.literal("Troque!").withStyle(ChatFormatting.BOLD), x + 28, sy + 12, TINTA_VERMELHA, false);
		if (s)
			dica = font.split(Component.literal("Se o rival vence o seu elemento, abra GALETOS na Rinha e chame um companheiro que resista a ele."), 210);
		if (dica != null)
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	private static void ornamento(GuiGraphics g, int x, int y, int w) {
		LivroAntigo.ornamento(g, x, y, w);
	}

	// ---------------------------------------------------------------- Espécies (páginas 3 e 4)

	/** 12 pranchas em cada página (3 colunas × 4 linhas). */
	private void especies(GuiGraphics g, int pe, int meio, int pd, int py, int ph, int mx, int my) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int total = d.totalEspecies();
		final br.galetocraft.captura.Descobertas desc = descobertas();
		final int colunas = 3, linhas = 4, porPagina = colunas * linhas, esp = 3;
		List<FormattedCharSequence> dica = null;
		for (int n = 1; n <= total; n++) {
			final Especie e = d.especie(n);
			if (e == null)
				continue;
			final int i = (n - 1) % porPagina;
			final boolean direita = n > porPagina;
			final int x0 = direita ? meio + 5 : pe + 4, x1 = direita ? pd - 4 : meio - 5;
			final int y0 = py + 5, y1 = py + ph - 14;
			final int cw = (x1 - x0 - (colunas - 1) * esp) / colunas, ch = (y1 - y0 - (linhas - 1) * esp) / linhas;
			final int cx = x0 + (i % colunas) * (cw + esp), cy = y0 + (i / colunas) * (ch + esp);
			final br.galetocraft.captura.Descobertas.Conhecimento con = desc.conhecimento(e.id());
			final boolean capturada = con == br.galetocraft.captura.Descobertas.Conhecimento.CAPTURADA;
			final boolean conhecida = con != br.galetocraft.captura.Descobertas.Conhecimento.DESCONHECIDA, noJogo = EscolhaInicial.disponivel(e);
			final boolean s = mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;

			// prancha: moldura fina a tinta com fundo levemente mais escuro
			g.fill(cx, cy, cx + cw, cy + ch, conhecida && s ? 0x30A0783C : 0x18A0783C);
			g.renderOutline(cx, cy, cw, ch, conhecida ? (s ? TINTA : capturada ? TINTA_SUAVE : SEPIA) : SEPIA_CLARA);
			if (conhecida) {
				final int lado = Math.min(cw - 22, ch - 13);
				if (!icone(g, e.id(), cx + (cw - lado) / 2 + 3, cy + 2, lado))
					modelo(g, e.id(), cx + 2, cy + 2, cx + cw - 2, cy + ch - 11, mx, my);
				pequeno(g, e.nome(), cx + cw / 2f, cy + ch - 10, capturada ? TINTA : TINTA_SUAVE, true);
				// capturado: a Pena de Captura no canto da prancha
				if (capturada) {
					g.pose().pushMatrix();
					g.pose().translate(cx + cw - 11, cy + 2);
					g.pose().scale(0.5625f, 0.5625f);
					g.renderItem(new net.minecraft.world.item.ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), 0, 0);
					g.pose().popMatrix();
				}
			} else {
				final int lado = Math.min(cw - 22, ch - 13);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						cx + (cw - lado) / 2 + 3, cy + 2, lado, lado, noJogo ? SEPIA_CLARA : 0xFFD2BC92);
				pequeno(g, "???", cx + cw / 2f, cy + ch - 10, noJogo ? SEPIA : SEPIA_CLARA, true);
			}
			pequeno(g, String.format("%03d", n), cx + 2, cy + 2, capturada ? TINTA_VERMELHA : conhecida ? TINTA_SUAVE : SEPIA, false);
			if (s) {
				dica = new ArrayList<>();
				if (conhecida) {
					final Elemento el = e.elementos().isEmpty() ? null : e.elementos().get(0);
					dica.addAll(font.split(Component.literal(e.codigo() + " " + e.nome()), 200));
					final StringBuilder els = new StringBuilder();
					for (Elemento x2 : e.elementos())
						els.append(els.length() == 0 ? "" : " · ").append(x2.nome);
					dica.addAll(font.split(Component.literal(els.toString()).withColor(el == null ? 0xFFC23D : el.cor), 200));
					dica.addAll(font.split(Component.literal(capturada ? "Capturado" : "Encontrado · ainda não capturado")
							.withColor(capturada ? 0xFFC23D : 0xDCC3A0), 200));
					dica.addAll(font.split(Component.literal("Clique para ver a espécie").withColor(0xDCC3A0), 200));
					areas.add(new Area(cx, cy, cw, ch, () -> {
						if (minecraft != null)
							minecraft.setScreen(new TelaEspecie(this, e));
					}));
				} else
					dica.addAll(font.split(Component.literal(noJogo ? "Ainda não encontrado" : "Em breve no jogo"), 200));
				dica.addAll(DicaPista.linhas(font, desc, e));
			}
		}
		if (dica != null)
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	// ---------------------------------------------------------------- texto

	/**
	 * Texto em tamanho inteiro (escala fracionada borra a fonte em pixel; pedido do dono: letras bem visíveis),
	 * centrado em cx quando {@code centro}, senão a partir de cx.
	 */
	private void pequeno(GuiGraphics g, String s, float cx, float y, int cor, boolean centro) {
		g.drawString(font, s, Math.round(centro ? cx - font.width(s) / 2f : cx), Math.round(y), cor, false);
	}

	/** Uma linha já quebrada, em tamanho inteiro. */
	private void pequenoSeq(GuiGraphics g, FormattedCharSequence s, int x, int y, int cor) {
		g.drawString(font, s, x, y, cor, false);
	}

	private Galolpeteca galolpeteca;

	private Galolpeteca galolpeteca() {
		if (galolpeteca == null)
			galolpeteca = new Galolpeteca(font);
		return galolpeteca;
	}

	private PaginaPlumas plumas;

	private PaginaPlumas plumas() {
		if (plumas == null)
			plumas = new PaginaPlumas(font);
		return plumas;
	}

	/** Os Mestres que este jogador já venceu. */
	private List<String> vencidos() {
		return minecraft == null || minecraft.player == null ? List.of() : Plumas.de(minecraft.player);
	}

	/** Para o teste automático: o ponto da tela onde fica a pluma {@code i} e o que a página da direita está mostrando (-1 = nenhuma). */
	public int[] testePontoDaPluma(int i) {
		return plumas().ponto(i);
	}

	/** Para o teste automático: o meio do botão "Chamar os sete". */
	public int[] testeBotaoDosSete() {
		return plumas().botao();
	}

	public static int testePlumaTocada() {
		return PaginaPlumas.tocada();
	}

	public static String testeDizeresDaPluma(String slug, boolean vencido) {
		return PaginaPlumas.Dizeres.de(slug, vencido).toString();
	}

	/** Para o teste automático: abre a Galolpeteca na página do golpe. */
	public void selecionarGolpe(String id) {
		aba = 2;
		abaLembrada = 2;
		Galolpeteca.selecionar(id);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (aba == 2) {
			galolpeteca().rolar(sy);
			return true;
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (aba == 3 && plumas != null && plumas.clicar(evento.x(), evento.y()))
			return true;
		if (aba == 2 && galolpeteca != null)
			for (Galolpeteca.Area a : galolpeteca.areas)
				if (evento.x() >= a.x() && evento.x() < a.x() + a.w() && evento.y() >= a.y() && evento.y() < a.y() + a.h()) {
					a.acao().run();
					return true;
				}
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
