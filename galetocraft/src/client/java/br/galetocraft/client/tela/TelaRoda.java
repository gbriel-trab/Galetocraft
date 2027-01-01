package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.cura.Saude;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.texto.Textos;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A roda de ações: segurando a tecla de lançar, o escolhido aparece no meio e, em volta dele, tudo o que se pode pedir a ele, cada coisa
 * sempre no mesmo lugar. Leva-se o mouse para o lado do botão e solta-se a tecla; soltando no meio, a roda fica aberta para clicar com
 * calma. Embaixo, os cinco do Bando: clique, número, seta ou roda do mouse trocam o escolhido sem sair daqui. O mundo continua à vista.
 */
public class TelaRoda extends TelaBase {
	private static final int BOTAO_L = 98, BOTAO_A = 22, RAIO = 44, MIOLO = 30, CARA = 28;
	/** Quantos milésimos a roda leva para abrir. */
	private static final int ABRE = 140;
	/** Os botões dos lados ficam mais afastados do que os de cima e de baixo: esticando a altura assim, os oito ficam a 45 graus um do outro. */
	private static final double ESTICA = 2.9;
	/** Os oito lugares, do alto e no sentido do relógio: onde fica o meio do botão, a partir do meio da roda. */
	private static final int[][] LUGARES = { { 0, -68 }, { 104, -36 }, { 122, 0 }, { 104, 36 }, { 0, 68 }, { -104, 36 }, { -122, 0 }, { -104, -36 } };

	private final long nasceu = System.currentTimeMillis();
	/** O serviço que estava na mira quando a roda abriu. */
	private final Ajuda.@Nullable Servico servico;
	/** A tecla que abriu a roda ainda está apertada? Quando ela subir, vale o botão para onde o mouse foi levado. */
	private boolean segura;
	private double ratoX, ratoY;
	/** Com a roda aberta, a barra do Minecraft e a mão saem da frente. */
	private boolean semBarra, guardou;

	public TelaRoda(boolean segura) {
		super(Textos.t("roda.titulo"));
		this.segura = segura;
		final LocalPlayer eu = Minecraft.getInstance().player;
		servico = eu == null ? null : Ajuda.daqui(eu);
	}

	@Override
	protected void init() {
		super.init();
		if (!guardou)
			semBarra = minecraft.options.hideGui;
		guardou = true;
		minecraft.options.hideGui = true;
	}

	@Override
	public void removed() {
		minecraft.options.hideGui = semBarra;
		guardou = false;
		segura = false; // na ficha, nos golpes ou no nome a tecla é solta sem a roda ver
		super.removed();
	}

	/** O mundo não embaça: só o meio escurece um pouco, para o que está escrito se ler. */
	/** Ela se desenha em cima do mundo: aparece no lugar, sem deslizar. */
	@Override
	boolean desliza() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		g.fill(0, 0, width, height, (int) (0x58 * abriu()) << 24 | 0x140A04);
	}

	private float abriu() {
		final float t = Math.min(1, (System.currentTimeMillis() - nasceu) / (float) ABRE);
		return 1 - (1 - t) * (1 - t);
	}

	private int cx() {
		return width / 2;
	}

	private int cy() {
		return Math.min(height / 2, height - CARA - 104);
	}

	/** As oito ações deste galeto, na ordem dos {@link #LUGARES}. */
	private Acoes.Acao[] acoes(LocalPlayer eu, Guardado ele) {
		return new Acoes.Acao[] {
				Acoes.lancar(eu, ele),
				Acoes.levar(eu, ele),
				Acoes.de("item", null, () -> abrir(new TelaEquipe(true))),
				Acoes.de("golpes", null, () -> abrir(new TelaGolpes(this, ele))),
				Evolucao.pronto(ele) ? Acoes.de("evoluir", null, () -> EvolucaoNaTela.evoluir(ele)) : Acoes.de("nome", null, () -> abrir(new TelaRenomear(this, ele))),
				Acoes.de("ficha", null, () -> abrir(new TelaGaleto(this, ele))),
				Acoes.ajudar(servico),
				Acoes.de("bando", GaletocraftClient.TECLA_EQUIPE, () -> abrir(new TelaEquipe())),
		};
	}

	private void abrir(TelaBase tela) {
		minecraft.setScreen(tela);
	}

	@Override
	public void tick() {
		if (minecraft.player == null || EquipeTreinador.de(minecraft.player).equipe().isEmpty())
			minecraft.setScreen(null);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		ratoX = mouseX;
		ratoY = mouseY;
		final LocalPlayer eu = minecraft.player;
		final Guardado ele = eu == null ? null : Escolhendo.de(eu);
		if (ele == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), cx = cx(), cy = cy();
		final float abriu = abriu();
		final List<FormattedCharSequence> dica = new ArrayList<>();
		meio(g, eu, ele, cx, cy, abriu, mx, my);
		final Acoes.Acao[] acoes = acoes(eu, ele);
		for (int i = 0; i < acoes.length; i++)
			botao(g, acoes[i], i, cx, cy, abriu, mx, my, dica);
		caras(g, eu, ele, cx, mx, my);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dicaEm(g, font, dica, cx - 12 - dica.stream().mapToInt(font::width).max().orElse(0) / 2, height - CARA - 9);
	}

	/** O escolhido no meio, numa roda de madeira de beirada dourada, com o nome, o nível e o Vigor. */
	private void meio(GuiGraphics g, LocalPlayer eu, Guardado ele, int cx, int cy, float abriu, int mx, int my) {
		final int r = Math.round(RAIO * (0.6f + 0.4f * abriu));
		disco(g, cx, cy, r + 3, 0xC0140A04);
		disco(g, cx, cy, r + 1, Terreiro.DOURADO);
		disco(g, cx, cy, r - 1, 0xFF4A2E1A);
		disco(g, cx, cy, r - 4, 0xFF6B4629);
		vestindo(ele.leva());
		modelo(g, ele.especie(), cx - r + 6, cy - r + 4, cx + r - 6, cy + r - 8, mx, my, 0.8f);
		final int vigor = Saude.agora(eu, ele.id());
		final String nome = Apelidos.chamado(ele), nivel = String.valueOf(ele.individuo().nivel());
		final int w = Math.max(76, font.width(nome) + font.width(nivel) + 16), x = cx - w / 2, ny = cy + r - 13;
		Terreiro.placa(g, x, ny, w, 19, false, true);
		g.drawString(font, nome, x + 5, ny + 3, Terreiro.DOURADO, true);
		g.drawString(font, nivel, x + w - 5 - font.width(nivel), ny + 3, Terreiro.TEXTO, true);
		barra(g, x + 5, ny + 13, w - 10, 3, vigor / 100.0, TimeNaTela.corDoVigor(vigor));
	}

	private static void disco(GuiGraphics g, int cx, int cy, int r, int cor) {
		for (int y = -r; y < r; y++) {
			final int l = (int) Math.round(Math.sqrt(r * r - (y + 0.5) * (y + 0.5)));
			g.fill(cx - l, cy + y, cx + l, cy + y + 1, cor);
		}
	}

	/** Um botão no lugar dele. Para o mouse, ele é toda a fatia da roda daquele lado: basta levar a mão para lá. */
	private void botao(GuiGraphics g, Acoes.Acao a, int i, int cx, int cy, float abriu, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = cx + Math.round(LUGARES[i][0] * (0.7f + 0.3f * abriu)) - BOTAO_L / 2, y = cy + Math.round(LUGARES[i][1] * (0.7f + 0.3f * abriu)) - BOTAO_A / 2;
		final boolean s = toque.por(a.id(), x, y, BOTAO_L, BOTAO_A, mx, my, (px, py) -> qual(px, py) == i, () -> {
			if (a.pode())
				a.faz().run();
		});
		if (!a.pode())
			toque.som(null);
		final int ex = s && a.pode() ? 1 : 0;
		g.fill(x + 2, y + 3, x + BOTAO_L + 2, y + BOTAO_A + 2, 0x50000000);
		Terreiro.placa(g, x - ex, y - ex, BOTAO_L + 2 * ex, BOTAO_A + 2 * ex, s, a.pode());
		if (s && a.pode())
			g.renderOutline(x - 1, y - 1, BOTAO_L + 2, BOTAO_A + 2, Terreiro.DOURADO);
		a.desenho(g, x + 4, y + 3);
		g.drawString(font, a.nome(), x + 24, y + 7, !a.pode() ? Terreiro.APAGADO : s ? Terreiro.TEXTO_SOBRE : a.id().equals("evoluir") || a.id().equals("rinha") ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		if (a.tecla() != null && !a.tecla().isUnbound())
			TimeNaTela.tecla(g, font, a.tecla(), x + BOTAO_L - 5 - Math.max(13, font.width(a.tecla().getTranslatedKeyMessage()) + 5), y + 4);
		if (s)
			dica.addAll(font.split(a.dica().copy().withColor(a.pode() ? 0xFFF4E0 : 0xFFB59A), width - 40));
	}

	/** O botão deste ponto: o que está embaixo dele ou, fora dos botões, o daquele lado da roda. -1 = no meio, nas caras ou no canto de voltar. */
	private int qual(double mx, double my) {
		final double dx = mx - cx(), dy = my - cy();
		for (int i = 0; i < LUGARES.length; i++)
			if (Math.abs(dx - LUGARES[i][0]) <= BOTAO_L / 2.0 && Math.abs(dy - LUGARES[i][1]) <= BOTAO_A / 2.0)
				return i;
		return Math.hypot(dx, dy) < MIOLO || my > height - CARA - 8 || mx < 26 && my < 26 ? -1 : Math.floorMod((int) Math.round(Math.atan2(dx, -dy * ESTICA) / (Math.PI / 4)), 8);
	}

	/** Os cinco embaixo: o escolhido em ouro e maior. */
	private void caras(GuiGraphics g, LocalPlayer eu, Guardado ele, int cx, int mx, int my) {
		final List<Guardado> bando = EquipeTreinador.de(eu).equipe();
		int x = cx - (bando.size() * (CARA + 4) - 4) / 2;
		final int y = height - CARA - 6;
		for (int i = 0; i < bando.size(); i++) {
			final Guardado q = bando.get(i);
			final boolean meu = q == ele, s = toque.por("cara" + i, x, y, CARA, CARA, mx, my, () -> Escolhendo.escolher(eu, q));
			toque.som(null); // a troca tem o som dela
			final int vigor = Saude.agora(eu, q.id());
			AjudaNaTela.placa(g, x, y, CARA, CARA);
			if (meu || s)
				g.renderOutline(x - (meu ? 1 : 0), y - (meu ? 1 : 0), CARA + (meu ? 2 : 0), CARA + (meu ? 2 : 0), Terreiro.DOURADO);
			figura(g, q.especie(), x + 2, y + 1, CARA - 4, Saude.dorme(eu, q.id()) ? 0xFF6A5A50 : meu || s ? -1 : 0xFFC8B8A8);
			barra(g, x + 2, y + CARA - 3, CARA - 4, 2, vigor / 100.0, TimeNaTela.corDoVigor(vigor));
			g.drawString(font, String.valueOf(i + 1), x + 2, y + 2, meu ? Terreiro.DOURADO : Terreiro.SUAVE, true);
			x += CARA + 4;
		}
	}

	// ---------------------------------------------------------------- teclas

	/** A tecla que segurava a roda subiu: vale o botão em que o mouse está; no meio, a roda fica aberta. */
	private void soltou() {
		segura = false;
		if (qual(ratoX, ratoY) >= 0)
			toque.clicar(ratoX, ratoY);
	}

	@Override
	public boolean keyReleased(KeyEvent evento) {
		if (segura && GaletocraftClient.TECLA_LANCAR.matches(evento)) {
			soltou();
			return true;
		}
		return super.keyReleased(evento);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		if (segura && GaletocraftClient.TECLA_LANCAR.matchesMouse(evento)) {
			soltou();
			return true;
		}
		return super.mouseReleased(evento);
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		final LocalPlayer eu = minecraft.player;
		final Guardado ele = eu == null ? null : Escolhendo.de(eu);
		if (ele == null)
			return super.keyPressed(evento);
		if (GaletocraftClient.TECLA_LANCAR.matches(evento)) {
			if (!segura) // segurada, ela só se repete
				onClose();
			return true;
		}
		final List<Guardado> bando = EquipeTreinador.de(eu).equipe();
		final int n = TelaRinha.numero(evento.key());
		if (n >= 0 && n < bando.size()) {
			Escolhendo.escolher(eu, bando.get(n));
			return true;
		}
		// quem anda pelos botões com o Tab usa as setas para isso
		if (toque.escolhida().isEmpty() && (Escolhendo.ANTES.matches(evento) || Escolhendo.DEPOIS.matches(evento))) {
			Escolhendo.passar(eu, Escolhendo.ANTES.matches(evento) ? -1 : 1);
			return true;
		}
		for (Acoes.Acao a : acoes(eu, ele))
			if (casa(a.tecla(), evento)) {
				if (a.pode()) {
					minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
					Areas.agir(a.faz());
				}
				return true;
			}
		return super.keyPressed(evento);
	}

	private static boolean casa(@Nullable KeyMapping tecla, KeyEvent evento) {
		return tecla != null && tecla.matches(evento);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (dy == 0 || minecraft.player == null)
			return false;
		Escolhendo.passar(minecraft.player, -Mth.sign(dy));
		return true;
	}
}
