package br.galetocraft.client.tela;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.spawn.HabitatGaletos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * O lugar de onde o galeto vem, atrás dele nas telas: três camadas pintadas (ferramentas/gerar_cenarios.py) que andam um pouco com o
 * mouse, a hora do mundo na cor do céu e o que voa por lá (pétalas, neve, vaga-lumes, brasas). Quem muda de galeto muda de paisagem.
 */
final class Cenario {
	private static final int L = 192, A = 128, MEIO = 96;
	/** Onde o galeto pisa na pintura: no meio da clareira. */
	private static final int PISA = 109;
	/** O azul e o rosa dos sinais de macho e fêmea em cima da paisagem. */
	static final int MACHO = 0xFF9ED0FF, FEMEA = 0xFFFFB0DA;

	/**
	 * O que voa num lugar. Velocidades em pontos por segundo; quem {@code cai} com número negativo sobe.
	 *
	 * @param tamanho o lado do pontinho; 0 = uma pétala, que é mais larga do que alta e vira
	 * @param pisca   acende e apaga
	 */
	private record Ar(int quantos, float cai, float vento, float danca, int tamanho, boolean pisca, int... cores) {}

	private static final Map<String, Ar> ARES = Map.ofEntries(
			Map.entry("campina", new Ar(8, -3, 5, 6, 1, false, 0xFFFFFF, 0xFFF6C8)), Map.entry("bosque", new Ar(13, 11, 5, 7, 0, false, 0xFFD0E2, 0xF59CC2, 0xFFFFFF)),
			Map.entry("mata_escura", new Ar(11, -2, 2, 9, 1, true, 0xFFF08A, 0xD8FF8A)), Map.entry("brejo", new Ar(9, -2, 2, 8, 1, true, 0xE8FFA0, 0xFFF6B0)),
			Map.entry("taiga", new Ar(8, 9, 6, 6, 0, false, 0xD89A4A, 0xB8C25A)), Map.entry("neve", new Ar(20, 15, 4, 5, 1, false, 0xFFFFFF, 0xE4F2FF)),
			Map.entry("picos", new Ar(13, 13, 16, 4, 1, false, 0xFFFFFF, 0xD4E6F4)), Map.entry("savana", new Ar(9, -2, 11, 4, 1, false, 0xFFE6A8, 0xFFF4D0)),
			Map.entry("terras_secas", new Ar(10, 1, 19, 3, 1, false, 0xF4C888, 0xFFE2B0)), Map.entry("selva", new Ar(9, 8, 3, 8, 0, false, 0x8ED85A, 0xC8F07A, 0xFFD24A)),
			Map.entry("mar_quente", new Ar(8, -2, 7, 5, 1, true, 0xFFFFFF, 0xFFF4B8)), Map.entry("mar_frio", new Ar(12, 17, -9, 3, 1, false, 0xDCEAF4, 0xFFFFFF)),
			Map.entry("cavernas", new Ar(10, -2, 1, 7, 1, true, 0xC79AFF, 0xFFD88A, 0x8AF4EC)), Map.entry("nether", new Ar(15, -16, 3, 6, 1, true, 0xFFB040, 0xFF7A2A, 0xFFF0A0)),
			Map.entry("fim", new Ar(12, -3, 2, 6, 1, true, 0xE4C8FF, 0xB486F0, 0xFFFFFF)));
	/** Debaixo da terra, no Nether, no Fim e na mata fechada não há dia nem noite. */
	private static final List<String> SEM_SOL = List.of("cavernas", "nether", "fim", "mata_escura");

	private static final Map<String, String> DE_QUEM = new HashMap<>();

	private Cenario() {}

	/** O lugar desta espécie; quem anda por muitos fica com o primeiro, a forma pequena com o da grande, e quem não tem nenhum, com a campina. */
	static String de(String especie) {
		return DE_QUEM.computeIfAbsent(especie, e -> {
			final Especie adulta = Evolucao.adulta(DadosGaletocraft.get().especie(e));
			return Stream.of(e, adulta == null ? e : adulta.id()).flatMap(q -> HabitatGaletos.regioes(q).stream()).findFirst().map(Regioes.Regiao::id).orElse("campina");
		});
	}

	/** A região onde a pessoa está agora: atrás de quem conversa com ela fica o lugar da conversa. */
	static String aqui() {
		final var p = Minecraft.getInstance().player;
		final Regioes.Regiao r = p == null ? null : Regioes.daqui(p.level().getBiome(p.blockPosition()));
		return r == null ? "campina" : r.id();
	}

	/** O quadro de quem aparece da cintura para cima, com o chão logo abaixo da beira. */
	static void retrato(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		lugar(g, aqui(), x, y, w, h, y + h + 8, mx, my);
		moldura(g, x, y, w, h);
	}

	/** O quadro com a paisagem dele; o galeto se desenha depois, com os pés em {@code pes}. */
	static void quadro(GuiGraphics g, String especie, int x, int y, int w, int h, int pes, int mx, int my) {
		lugar(g, de(especie), x, y, w, h, pes, mx, my);
		sombra(g, x + w / 2, pes, Math.min(w * 2 / 5, h / 2));
		moldura(g, x, y, w, h);
	}

	/** O quadro com o galeto dentro, olhando para o mouse. */
	static void vitrine(GuiGraphics g, String especie, int x, int y, int w, int h, int mx, int my, float ocupacao) {
		quadro(g, especie, x, y, w, h, pes(y, y + h, ocupacao), mx, my);
		TelaBase.modelo(g, especie, x + 1, y + 1, x + w - 1, y + h - 1, mx, my, ocupacao);
	}

	/** Onde ficam os pés de quem ocupa esta parte da altura da caixa. */
	static int pes(int y1, int y2, float ocupacao) {
		return Math.round((y1 + y2) / 2f + (y2 - y1) * ocupacao / 2);
	}

	/** Umas letras em cima da paisagem: claras, numa plaquinha escura. Devolve a largura da plaquinha. */
	static int letreiro(GuiGraphics g, Font font, String txt, int x, int y, int cor) {
		final int w = font.width(txt) + 6;
		g.fill(x + 1, y, x + w - 1, y + 12, 0xB81A0E06);
		g.fill(x, y + 1, x + w, y + 11, 0xB81A0E06);
		g.drawString(font, txt, x + 3, y + 2, cor, true);
		return w;
	}

	/** Só a paisagem, sem moldura. */
	static void lugar(GuiGraphics g, String lugar, int x, int y, int w, int h, int pes, int mx, int my) {
		if (w <= 0 || h <= 0)
			return;
		final boolean anda = Movimento.ligado();
		final float lado = anda ? Mth.clamp((mx - x - w / 2f) / 140f, -1, 1) : 0, alto = anda ? Mth.clamp((my - y - h / 2f) / 140f, -1, 1) : 0;
		final int cor = luz(lugar);
		pes = Math.max(pes, y + h + 3 - A + PISA); // num quadro alto, a pintura desce até a beira de baixo
		g.enableScissor(x, y, x + w, y + h);
		for (int k = 0; k < 3; k++) {
			final float anda2 = -(1 + 2 * k) * lado, desce = -(k + 1) * 0.5f * alto;
			final int px = Math.round(x + w / 2f - MEIO + anda2);
			// o céu nunca começa abaixo do alto do quadro
			final int py = k == 0 ? Math.min(y, pes - PISA + Math.round(desce)) : pes - PISA + Math.round(desce);
			camada(g, lugar, k, px, py, x, w, cor);
		}
		ar(g, lugar, x, y, w, h);
		g.disableScissor();
	}

	/** A estrada de quem viaja: as camadas correm para trás, o chão mais depressa do que o morro, e o morro mais do que o céu. */
	static void estrada(GuiGraphics g, String lugar, int x, int y, int w, int h, int pes) {
		final int cor = luz(lugar);
		final double t = Movimento.ligado() ? Movimento.segundos() : 0;
		g.enableScissor(x, y, x + w, y + h);
		for (int k = 0; k < 3; k++) {
			final int py = k == 0 ? Math.min(y, pes - PISA) : pes - PISA, andou = (int) (t * (k == 0 ? 2 : k == 1 ? 7 : 26));
			for (int i = Math.floorDiv(andou, L); i * L - andou < w; i++) // cada pedaço é o espelho do anterior: a emenda não aparece
				pedaco(g, pintura(lugar, k), x + i * L - andou, py, Math.floorMod(i, 2) == 1, cor);
		}
		ar(g, lugar, x, y, w, h);
		g.disableScissor();
	}

	private static Identifier pintura(String lugar, int k) {
		return GaletocraftMod.id("textures/gui/cenario/" + lugar + "_" + (k == 0 ? "ceu" : k == 1 ? "meio" : "chao") + ".png");
	}

	private static void pedaco(GuiGraphics g, Identifier id, int x, int y, boolean espelho, int cor) {
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, espelho ? L : 0, 0, L, A, espelho ? -L : L, A, L, A, cor);
	}

	/** Uma camada; num quadro mais largo do que ela, a pintura continua espelhada nas beiras. */
	private static void camada(GuiGraphics g, String lugar, int k, int px, int py, int x, int w, int cor) {
		final Identifier id = pintura(lugar, k);
		pedaco(g, id, px, py, false, cor);
		if (px > x)
			pedaco(g, id, px - L, py, true, cor);
		if (px + L < x + w)
			pedaco(g, id, px + L, py, true, cor);
	}

	/** A cor da hora do mundo: branca de dia, laranja no nascer e no pôr do sol, azulada de noite. */
	private static int luz(String lugar) {
		final var mundo = Minecraft.getInstance().level;
		if (mundo == null || SEM_SOL.contains(lugar))
			return -1;
		final int hora = (int) (mundo.getDayTime() % 24000);
		final int dia = 0xFFFFFFFF, tarde = 0xFFFFC79E, noite = 0xFF7484C4;
		if (hora < 1000)
			return LivroAntigo.misturar(tarde, dia, hora / 1000.0);
		if (hora < 11000)
			return dia;
		if (hora < 12800)
			return LivroAntigo.misturar(dia, tarde, (hora - 11000) / 1800.0);
		if (hora < 14000)
			return LivroAntigo.misturar(tarde, noite, (hora - 12800) / 1200.0);
		if (hora < 22300)
			return noite;
		return LivroAntigo.misturar(noite, tarde, (hora - 22300) / 1700.0);
	}

	/** O que voa: cada pontinho tem o seu caminho, e o caminho depende só do relógio. */
	private static void ar(GuiGraphics g, String lugar, int x, int y, int w, int h) {
		final Ar ar = ARES.get(lugar);
		if (ar == null || !Movimento.ligado())
			return;
		final float t = Movimento.segundos();
		final int quantos = Math.max(3, Math.round(ar.quantos * Math.min(1, w * h / 9000f)));
		for (int i = 0; i < quantos; i++) {
			final float ritmo = 0.7f + (i * 37 % 60) / 100f, fase = i * 2.4f;
			final float py = Mth.positiveModulo(i * 61 % h + ar.cai * ritmo * t, h + 6) - 3;
			final float px = Mth.positiveModulo(i * 97 % w + ar.vento * ritmo * t + ar.danca * Mth.sin(t * 0.8f * ritmo + fase), w + 6) - 3;
			final float brilho = ar.pisca ? 0.5f + 0.5f * Mth.sin(t * 2.1f * ritmo + fase * 3) : 0.85f;
			final int cor = ar.cores[i % ar.cores.length], ix = x + Math.round(px), iy = y + Math.round(py), alfa = (int) (235 * brilho);
			if (ar.tamanho == 0) { // a pétala vira no ar: ora deitada, ora em pé
				final boolean deitada = Mth.sin(t * 2.4f * ritmo + fase) > 0;
				g.fill(ix, iy, ix + (deitada ? 2 : 1), iy + (deitada ? 1 : 2), alfa << 24 | cor);
			} else {
				if (ar.pisca && brilho > 0.55f) // o halo de quem acende
					g.fill(ix - 1, iy - 1, ix + 2, iy + 2, (int) (70 * brilho) << 24 | cor);
				g.fill(ix, iy, ix + 1, iy + 1, alfa << 24 | cor);
			}
		}
	}

	/** A sombra debaixo dos pés. */
	private static void sombra(GuiGraphics g, int cx, int pes, int larga) {
		final int alta = Math.max(4, larga / 5);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("ficha/sombra"), cx - larga / 2, pes - alta / 2 - 1, larga, alta, 0xB0FFFFFF);
	}

	/** Madeira escura, filete claro e a sombra da moldura sobre a pintura. */
	static void moldura(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + 1, 0x60180A04);
		g.fill(x, y + 1, x + w, y + 2, 0x28180A04);
		g.fill(x, y, x + 1, y + h, 0x48180A04);
		g.renderOutline(x - 1, y - 1, w + 2, h + 2, 0xFF2A160A);
		g.renderOutline(x - 2, y - 2, w + 4, h + 4, 0xFFB07A34);
		g.renderOutline(x - 3, y - 3, w + 6, h + 6, 0xFF4A2A14);
		for (int i = 0; i < 4; i++) { // um preguinho de ouro em cada canto
			final int cx = i % 2 == 0 ? x - 3 : x + w + 1, cy = i < 2 ? y - 3 : y + h + 1;
			g.fill(cx, cy, cx + 2, cy + 2, 0xFFFFC23D);
			g.fill(cx + 1, cy + 1, cx + 2, cy + 2, 0xFF9A6418);
		}
	}
}
