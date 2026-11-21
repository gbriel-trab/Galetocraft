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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Galetário (tecla H): o "livro" dos galetos. Primeira versão (21/11) com duas abas:
 * <ul>
 * <li><b>Começo</b> (introdução): a roda dos elementos desenhada na paleta Terreiro (setas = ×2, modelo do dono), a legenda e a lição
 * principal da Rinha: com vantagem de elemento um golpe forte decide a luta, então em desvantagem se troca de
 * galeto (decisão do dono, 21/11). Abre sozinha depois da escolha do inicial.</li>
 * <li><b>Espécies</b>: as 23 vagas numeradas. Só o que já foi capturado mostra modelo e nome (status só depois
 * de obter o galeto, pedido do dono); o resto é silhueta.</li>
 * </ul>
 * Paleta Terreiro, pouco texto: o detalhe aparece ao passar o mouse.
 */
public class TelaGaletario extends TelaBase {
	private static final int DOURADO = 0xFFFFC23D, CREME = 0xFFFFF4E0, TAN = 0xFFDCC3A0, APAGADO = 0xFF85705C,
			CARTAO = 0xF03A2518, CARTAO_SOBRE = 0xF0563721, VERDE = 0xFF7BCB45, MADEIRA = 0xFF2B1B13;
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

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		final int w = Math.min(width - 20, 360), h = Math.min(height - 16, 236);
		final int x = (width - w) / 2, y = (height - h) / 2;
		painel(g, x, y, w, h);

		// título e abas
		g.fill(x + 6, y + 6, x + w - 6, y + 24, 0xE07A5410);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 10, y + 7, 16, 16);
		g.drawString(font, "Galetário", x + 30, y + 11, 0xFFFFF0C0, true);
		final int total = DadosGaletocraft.get().totalEspecies();
		final String[] nomes = { "Começo", "Espécies " + capturadas().size() + "/" + total };
		int ax = x + w - 10;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int aw = font.width(nomes[i]) + 14;
			ax -= aw;
			final boolean ativa = i == aba, s = mx >= ax && mx < ax + aw && my >= y + 8 && my < y + 22;
			g.fill(ax, y + 8, ax + aw, y + 22, ativa ? DOURADO : s ? 0xF0563721 : 0xF03A2518);
			g.drawString(font, nomes[i], ax + 7, y + 11, ativa ? MADEIRA : s ? CREME : TAN, false);
			final int k = i;
			areas.add(new Area(ax, y + 8, aw, 14, () -> {
				aba = k;
				abaLembrada = k;
			}));
			ax -= 4;
		}

		if (aba == 0)
			comeco(g, x, y, w, h, mx, my);
		else
			especies(g, x, y, w, h, mx, my);
	}

	// ---------------------------------------------------------------- aba Começo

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

	/** Ordem dos elementos ao redor do círculo, começando no topo e seguindo no sentido horário. */
	private static final Elemento[] RODA = { Elemento.FOGO, Elemento.AR, Elemento.PLANTA, Elemento.ELETRICO, Elemento.AGUA,
			Elemento.TERRA };
	/** Raio dos círculos de elemento (sprites de 36 px). */
	private static final int R_ELEM = 18;

	private static Identifier sprite(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "galetario/" + nome);
	}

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

	/**
	 * Seta de {@code de} para {@code para}: reta entre vizinhos e no triângulo interno; curva por fora (passando
	 * pelo lado do elemento pulado) no outro triângulo, como no esquema do dono.
	 */
	private void seta(GuiGraphics g, float[][] pos, int de, int para, float cx, float cy, float bojo, int cor, int esp) {
		final float x0 = pos[de][0], y0 = pos[de][1], x2 = pos[para][0], y2 = pos[para][1];
		float qx = (x0 + x2) / 2, qy = (y0 + y2) / 2;
		final int dif = (para - de + 6) % 6;
		if ((dif == 2 || dif == 4) && de % 2 == 1) {
			// curva: o controle fica além do elemento do meio, para a curva contornar o círculo dele
			final int meio = dif == 2 ? (de + 1) % 6 : (de + 5) % 6;
			final float ux = pos[meio][0] - cx, uy = pos[meio][1] - cy, n = (float) Math.sqrt(ux * ux + uy * uy);
			final float px = cx + ux / n * bojo, py = cy + uy / n * bojo;
			qx = 2 * px - (x0 + x2) / 2;
			qy = 2 * py - (y0 + y2) / 2;
		}
		final int passos = 28;
		float ax = Float.NaN, ay = 0, ux = 0, uy = 0, ultX = 0, ultY = 0, penX = 0, penY = 0;
		for (int i = 0; i <= passos; i++) {
			final float t = i / (float) passos, a = (1 - t) * (1 - t), b = 2 * (1 - t) * t, c = t * t;
			final float x = a * x0 + b * qx + c * x2, y = a * y0 + b * qy + c * y2;
			final boolean fora = dist(x, y, x0, y0) > R_ELEM + 2 && dist(x, y, x2, y2) > R_ELEM + 3;
			if (!fora)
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
		// ponta da seta encostada no círculo de destino
		ux = ultX - penX;
		uy = ultY - penY;
		g.pose().pushMatrix();
		g.pose().translate(ultX, ultY);
		g.pose().rotate((float) Math.atan2(uy, ux));
		g.pose().translate(-4.5f, -3.5f);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("seta"), 0, 0, 7, 7, cor);
		g.pose().popMatrix();
	}

	private static float dist(float x1, float y1, float x2, float y2) {
		return (float) Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2));
	}

	private void comeco(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		List<FormattedCharSequence> dica = null;

		// área do esquema: cartão de madeira à esquerda
		final int ga = h - 37, gl = Math.min(ga, w - 16 - 112), gx = x + 8, gy = y + 29;
		g.fill(gx, gy, gx + gl, gy + ga, CARTAO);
		g.renderOutline(gx, gy, gl, ga, 0x40FFEBCC);

		// geometria: R = raio da roda; as curvas de fora vão até "bojo"
		final float R = Math.max(40, Math.min((ga - 10) / 2.5f, (gl - 12) / 2.2f));
		final float bojo = R + R_ELEM + 5;
		final float altura = bojo + R + R_ELEM;
		final float cx = gx + gl / 2f, cy = gy + (ga - altura) / 2f + bojo;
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

		// setas: todas visíveis; com o mouse num elemento, só as dele acendem
		final int fundo = CARTAO & 0xFFFFFF | 0xFF000000;
		for (int i = 0; i < 6; i++)
			for (Elemento alvo : vence(RODA[i])) {
				int j = 0;
				while (RODA[j] != alvo)
					j++;
				final boolean dele = sob == i || sob == j;
				final int base = 0xFF000000 | RODA[i].cor;
				final int cor = sob < 0 ? misturar(fundo, base, 0.8) : dele ? base : misturar(fundo, base, 0.22);
				seta(g, pos, i, j, cx, cy, bojo, cor, dele && sob >= 0 ? 2 : 1);
			}

		// centro: o galo do Galetocraft num disco creme
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("disco"), Math.round(cx) - 18, Math.round(cy) - 18, 36, 36, 0xFFFFF0D8);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("anel"), Math.round(cx) - 18, Math.round(cy) - 18, 36, 36, DOURADO);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"),
				Math.round(cx) - 10, Math.round(cy) - 10, 20, 20);

		// círculos dos elementos: disco escuro na cor do elemento, anel claro, ícone e nome
		for (int i = 0; i < 6; i++) {
			final Elemento e = RODA[i];
			final int px = Math.round(pos[i][0]) - 18, py = Math.round(pos[i][1]) - 18;
			final int cor = 0xFF000000 | e.cor;
			final boolean apagado = sob >= 0 && sob != i && !vence(RODA[sob]).contains(e) && !teme(RODA[sob]).contains(e);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("disco"), px, py, 36, 36, misturar(0xFF2B1B13, cor, apagado ? 0.18 : 0.38));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("anel"), px, py, 36, 36, sob == i ? DOURADO : apagado ? misturar(fundo, cor, 0.4) : cor);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(spriteElemento(e)), px + 12, py + 6, 12, 12, apagado ? 0xFF8A7A6A : 0xFFFFFFFF);
			pequeno(g, e.nome, px + 18, py + 21, apagado ? APAGADO : CREME, true);
		}
		if (sob >= 0) {
			final Elemento e = RODA[sob];
			dica = new ArrayList<>();
			dica.addAll(font.split(Component.literal(e.nome).withColor(e.cor), 210));
			dica.addAll(font.split(Component.literal("▲ Golpes de " + e.nome + " tiram o dobro de " + lista(vence(e)) + ".").withColor(VERDE & 0xFFFFFF), 210));
			dica.addAll(font.split(Component.literal("▼ Galetos de " + e.nome + " levam o dobro de " + lista(teme(e)) + ".").withColor(0xFF8A80), 210));
		}

		// legenda à direita
		final int lx = gx + gl + 8, lw = x + w - 8 - lx;
		int ly = y + 31;
		for (FormattedCharSequence l : font.split(Component.literal("Vantagens elementais"), lw)) {
			g.drawString(font, l, lx, ly, DOURADO, true);
			ly += 10;
		}
		pequeno(g, "Siga as setas", lx, ly + 1, TAN, false);
		ly += 14;
		final String[][] legenda = { { "2×", "na direção da seta" }, { "0,5×", "no sentido inverso" }, { "1×", "iguais ou sem ligação" } };
		final int[] cores = { VERDE, 0xFFE8735A, TAN };
		final String[] dicas = { "A seta aponta para quem leva o dobro: um golpe forte assim pode decidir a Rinha de uma vez.",
				"Atacar contra a seta tira só metade. Melhor usar outro golpe ou outro galeto.",
				"Mesmo elemento ou sem seta entre eles: dano normal." };
		for (int i = 0; i < legenda.length; i++) {
			final int top = ly;
			g.pose().pushMatrix();
			g.pose().translate(lx, ly);
			g.pose().scale(1.5f, 1.5f);
			g.drawString(font, legenda[i][0], 0, 0, cores[i], true);
			g.pose().popMatrix();
			ly += 14;
			for (FormattedCharSequence l : font.split(Component.literal(legenda[i][1]), Math.max(20, (int) (lw / 0.75f)))) {
				pequenoSeq(g, l, lx, ly, CREME);
				ly += 8;
			}
			ly += 5;
			if (mx >= lx && mx < lx + lw && my >= top && my < ly)
				dica = font.split(Component.literal(dicas[i]), 210);
		}

		// a lição: em desvantagem, troque
		final int qy = Math.max(ly + 2, y + h - 8 - 40), qh = y + h - 8 - qy;
		final boolean s = mx >= lx && mx < lx + lw && my >= qy && my < qy + qh;
		g.fill(lx, qy, lx + lw, qy + qh, s ? 0xF07A5A1E : 0xF06A4A1A);
		g.renderOutline(lx, qy, lw, qh, DOURADO);
		g.pose().pushMatrix();
		g.pose().translate(lx + 5, qy + (qh - 16) / 2f);
		g.pose().scale(2f, 2f);
		g.drawString(font, "⇄", 0, 0, DOURADO, true);
		g.pose().popMatrix();
		final List<FormattedCharSequence> linhas = font.split(Component.literal("Em desvantagem? Troque!"), Math.max(20, lw - 26));
		int ty = qy + (qh - linhas.size() * 10) / 2 + 1;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, lx + 23, ty, 0xFFFFF0C0, false);
			ty += 10;
		}
		if (s)
			dica = font.split(Component.literal("Se o rival vence o seu elemento, abra GALETOS na Rinha e chame um companheiro que resista a ele."), 210);
		if (dica != null)
			g.setTooltipForNextFrame(font, dica, mx, my);
	}

	/** Uma linha já quebrada em 75%. */
	private void pequenoSeq(GuiGraphics g, FormattedCharSequence s, int x, int y, int cor) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.75f, 0.75f);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- aba Espécies

	private void especies(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int total = d.totalEspecies();
		final Set<String> tem = capturadas();
		final int colunas = 6, linhas = (total + colunas - 1) / colunas, esp = 4;
		final int topo = y + 30, cw = (w - 16 - (colunas - 1) * esp) / colunas, ch = (y + h - 10 - topo - (linhas - 1) * esp) / linhas;
		List<FormattedCharSequence> dica = null;
		for (int n = 1; n <= total; n++) {
			final Especie e = d.especie(n);
			if (e == null)
				continue;
			final int i = n - 1, cx = x + 8 + (i % colunas) * (cw + esp), cy = topo + (i / colunas) * (ch + esp);
			final boolean capturada = tem.contains(e.id()), noJogo = EscolhaInicial.disponivel(e);
			final boolean s = mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;
			final Elemento el = e.elementos().isEmpty() ? null : e.elementos().get(0);
			final int corEl = el == null ? DOURADO : 0xFF000000 | el.cor;
			g.fill(cx, cy, cx + cw, cy + ch, capturada && s ? CARTAO_SOBRE : CARTAO);
			g.renderOutline(cx, cy, cw, ch, capturada ? (s ? DOURADO : corEl) : 0x30FFEBCC);
			if (capturada) {
				final int lado = Math.min(cw - 8, ch - 14);
				if (!icone(g, e.id(), cx + (cw - lado) / 2, cy + 2, lado))
					modelo(g, e.id(), cx + 2, cy + 2, cx + cw - 2, cy + ch - 11, mx, my);
				final String nome = font.width(e.nome()) * 0.75f > cw - 4 ? e.nome().substring(0, Math.min(6, e.nome().length())) + "." : e.nome();
				pequeno(g, nome, cx + cw / 2f, cy + ch - 9, CREME, true);
			} else {
				final int lado = Math.min(cw - 14, ch - 16);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						cx + (cw - lado) / 2, cy + 4, lado, lado, noJogo ? 0xFF6A4A2A : 0xFF3E2A1C);
				pequeno(g, "???", cx + cw / 2f, cy + ch - 9, noJogo ? TAN : APAGADO, true);
			}
			pequeno(g, String.format("#%03d", n), cx + 3, cy + 3, capturada ? DOURADO : APAGADO, false);
			if (s) {
				dica = new ArrayList<>();
				if (capturada) {
					dica.addAll(font.split(Component.literal(e.codigo() + " " + e.nome()), 200));
					final StringBuilder els = new StringBuilder();
					for (Elemento x2 : e.elementos())
						els.append(els.length() == 0 ? "" : " · ").append(x2.nome);
					dica.addAll(font.split(Component.literal(els.toString()).withColor(corEl & 0xFFFFFF), 200));
					dica.addAll(font.split(Component.literal("Clique para ver a ficha").withColor(TAN & 0xFFFFFF), 200));
				} else
					dica.addAll(font.split(Component.literal(noJogo ? "Ainda não capturado" : "Em breve no jogo"), 200));
				if (capturada) {
					final String id = e.id();
					areas.add(new Area(cx, cy, cw, ch, () -> {
						final EquipeTreinador.Guardado gd = primeiroDa(id);
						if (gd != null && minecraft != null)
							minecraft.setScreen(new TelaGaleto(this, gd));
					}));
				}
			}
		}
		if (dica != null)
			g.setTooltipForNextFrame(font, dica, mx, my);
	}

	/** Texto em 75%: centrado em cx quando {@code centro}, senão a partir de cx. */
	private void pequeno(GuiGraphics g, String s, float cx, float y, int cor, boolean centro) {
		final float esc = 0.75f;
		g.pose().pushMatrix();
		g.pose().translate(centro ? cx - font.width(s) * esc / 2f : cx, y);
		g.pose().scale(esc, esc);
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
