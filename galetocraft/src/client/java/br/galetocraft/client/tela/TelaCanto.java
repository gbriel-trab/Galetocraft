package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.evento.Canto;
import br.galetocraft.evento.Canto.Cantor;
import br.galetocraft.evento.Canto.Decisao;
import br.galetocraft.evento.Canto.Fase;
import br.galetocraft.evento.CantoRegras;
import br.galetocraft.evento.CantoRegras.Pedido;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * O concurso de canto. Primeiro, quem canta hoje contra os três da vila; depois, uma faixa no pé da janela, para o largo ficar à vista: o que o
 * povo pediu, a corda em que a nota se equilibra e o placar. A chance de desafinar não aparece em número: a corda afina e balança mais a cada
 * fôlego.
 */
public final class TelaCanto extends TelaBase {
	private static final CantoRegras N = CantoRegras.N;
	/** A inscrição. */
	private static final int LARGURA = 320, ALTURA = 198, CARTA_L = 94, CARTA_A = 58, VAGA = 36;
	/** A faixa do concurso: o pedido à esquerda, a corda no meio, o placar à direita. */
	private static final int FAIXA_L = 392, FAIXA_A = 78, PEDIDO_L = 86, NOTA_L = 47, NOTA_A = 30, BOTAO_A = 18;
	/** Longe disso do caixote a inscrição se fecha, em blocos. */
	private static final double LONGE = 7;
	/** Até aqui de quem julga ninguém da vila aparece durante o concurso, em blocos. */
	private static final double COLADO = 3.5;
	/** Quem vem clicando em "Adiantar" não decide sem querer: na minha vez, os botões só valem depois destes ticks. */
	private static final int CALMA = 12;
	private static final Set<String> BOTOES = Set.of("adiantar", "segurar", "parar", "voltar");
	private static final int CORDA = 0xFFE0BE7A, SOMBRA = 0xFF8A6230, PERIGO = 0xFFD9482E, FALHA = 0xFFFF8A6A;
	/** A grossura da corda até cada nó. */
	private static final int[] GROSSURA = { 5, 4, 3, 2, 1 };

	private final Canto.@Nullable Abrir abrir;
	private Canto.@Nullable Estado agora;
	/** Há quantos ticks o concurso está assim. */
	private int idade;
	private @Nullable UUID quem;
	/** O que quem julga já respondeu a este fôlego. */
	private @Nullable Decisao mandei;
	private boolean saindo, teclado, guardouHud, hudAntes;

	private TelaCanto(Canto.@Nullable Abrir abrir, Canto.@Nullable Estado agora) {
		super(Textos.t("canto.nome"));
		this.abrir = abrir;
		this.agora = agora;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Canto.Abrir.TIPO, (a, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaCanto(a, null));
		});
		ClientPlayNetworking.registerGlobalReceiver(Canto.Estado.TIPO, (e, ctx) -> mostrar(ctx.client(), e));
	}

	private static void mostrar(Minecraft mc, Canto.Estado e) {
		if (mc.screen instanceof TelaCanto t) {
			if (e.fase() == Fase.FORA)
				mc.setScreen(null);
			else
				t.mudou(e);
		} else if (e.fase() != Fase.FORA)
			mc.setScreen(new TelaCanto(null, e));
	}

	/** Quem passa colado em quem julga taparia o palco inteiro: durante o concurso, não aparece. Os que cantam ficam mais longe que isso. */
	public static boolean some(Entity quem) {
		final Minecraft mc = Minecraft.getInstance();
		return mc.screen instanceof TelaCanto t && t.agora != null && mc.player != null && quem.distanceToSqr(mc.player) < COLADO * COLADO;
	}

	private void mudou(Canto.Estado e) {
		agora = e;
		idade = 0;
		mandei = null;
		esconderOJogo();
	}

	/** Só para a prova das telas: a inscrição ou um instante do concurso. */
	public static TelaCanto teste(Canto.@Nullable Abrir abrir, Canto.@Nullable Estado agora) {
		return new TelaCanto(abrir, agora);
	}

	public Canto.@Nullable Estado testeAgora() {
		return agora;
	}

	// ---------------------------------------------------------------- a janela

	@Override
	protected void init() {
		super.init();
		final List<Guardado> bando = bando();
		if (quem == null && !bando.isEmpty())
			quem = bando.getFirst().id();
		esconderOJogo();
	}

	/** Durante o concurso, a barra do jogo, a mira e a conversa saem da frente. */
	private void esconderOJogo() {
		if (agora == null || guardouHud)
			return;
		hudAntes = minecraft.options.hideGui;
		minecraft.options.hideGui = true;
		guardouHud = true;
	}

	@Override
	public void removed() {
		if (guardouHud)
			minecraft.options.hideGui = hudAntes;
		guardouHud = false;
		super.removed();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		if (agora == null)
			super.renderBackground(g, mx, my, tick); // com o concurso andando, nada escurece: o que importa está no largo
	}

	/** Esc no meio do concurso pergunta antes: sair gasta a vez. */
	@Override
	public void onClose() {
		if (agora == null)
			super.onClose();
		else if (agora.fase() == Fase.FIM)
			decidir(Decisao.SAI);
		else
			saindo = !saindo;
	}

	@Override
	public void tick() {
		super.tick();
		idade++;
		if (agora == null && (minecraft.player == null || !minecraft.player.isAlive() || !minecraft.player.position().closerThan(abrir.palco().getBottomCenter(), LONGE)))
			onClose();
	}

	@Override
	public void mouseMoved(double mx, double my) {
		super.mouseMoved(mx, my);
		teclado = false;
	}

	private List<Guardado> bando() {
		return minecraft.player == null ? List.of() : EquipeTreinador.de(minecraft.player).equipe();
	}

	private void decidir(Decisao d) {
		mandei = d;
		ClientPlayNetworking.send(new Canto.Decidir(d));
		if (d == Decisao.SAI)
			super.onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		teclado |= !toque.escolhida().isEmpty();
		if (saindo) // a faixa fica por baixo: o que ela põe se esquece logo em seguida, e só a pergunta se toca
			faixa(g, agora, -1, -1, idade + tick, new ArrayList<>());
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		if (agora == null)
			inscricao(g, mx, my, tick, dica);
		else if (saindo)
			pergunta(g, mx, my);
		else
			faixa(g, agora, mx, my, idade + tick, dica);
		if (BOTOES.contains(toque.escolhida()) && toque.meio(toque.escolhida()) == null)
			toque.mouse(); // o botão sumiu por ora: em vez de a escolha pular para o vizinho, ela espera ele voltar
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void linhas(GuiGraphics g, Component texto, int meio, int y, int largo, int cor) {
		for (FormattedCharSequence l : font.split(texto, largo)) {
			g.drawString(font, l, meio - font.width(l) / 2, y, cor, true);
			y += 10;
		}
	}

	// ---------------------------------------------------------------- a inscrição

	private void inscricao(GuiGraphics g, int mx, int my, float tick, List<FormattedCharSequence> dica) {
		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 5, dentro = LARGURA - 28;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, title.getString(), Terreiro.PANO_VERMELHO);
		for (int i = 0; i < abrir.rivais().size(); i++)
			carta(g, abrir.rivais().get(i), x + 14 + i * (CARTA_L + 5), y + 14);
		corda(g, x + 52, y + 91, 216, null, -1, null, 1, idade + tick);
		linhas(g, Textos.t("canto.tela.regra"), x + LARGURA / 2, y + 113, dentro, Terreiro.SUAVE);
		g.drawString(font, Textos.s("canto.tela.quem"), x + 14, y + 139, Terreiro.DOURADO, true);
		final String nivel = Textos.s("canto.tela.nivel");
		g.drawString(font, nivel, x + LARGURA - 14 - font.width(nivel), y + 139, Terreiro.SUAVE, true);
		final List<Guardado> bando = bando();
		for (int i = 0; i < bando.size(); i++) {
			final Guardado b = bando.get(i);
			final int vx = x + 14 + i * (VAGA + 3), vy = y + 150;
			final boolean sobre = toque.por("galeto" + i, vx, vy, VAGA, VAGA, mx, my, () -> quem = b.id()), ele = b.id().equals(quem);
			g.fill(vx, vy, vx + VAGA, vy + VAGA, sobre ? COR_CARTAO_SOBRE : ele ? 0xFF4A3220 : 0x88140A04);
			figura(g, b.especie(), vx + 3, vy + 3, VAGA - 6, 0xFFFFFFFF);
			g.renderOutline(vx, vy, VAGA, VAGA, ele ? COR_BORDA : COR_BORDA_FRACA);
			if (ele)
				g.renderOutline(vx + 1, vy + 1, VAGA - 2, VAGA - 2, COR_BORDA);
			if (sobre)
				dica.addAll(Galinheiro.dica(font, b));
		}
		botao(g, "cantar", x + LARGURA - 14 - 88, y + 158, 88, 20, Textos.s("canto.tela.cantar"), quem != null, mx, my,
				() -> ClientPlayNetworking.send(new Canto.Inscrever(abrir.palco(), quem)));
	}

	/** Um dos três da vila: o galeto e de quem ele é. */
	private void carta(GuiGraphics g, Cantor c, int x, int y) {
		g.fill(x, y, x + CARTA_L, y + CARTA_A, 0x66140A04);
		g.renderOutline(x, y, CARTA_L, CARTA_A, COR_BORDA_FRACA);
		figura(g, c.especie(), x + (CARTA_L - 34) / 2, y + 2, 34, 0xFFFFFFFF);
		g.drawCenteredString(font, LivroAntigo.caber(font, c.galeto(), CARTA_L - 6), x + CARTA_L / 2, y + 37, Terreiro.TEXTO);
		g.drawCenteredString(font, LivroAntigo.caber(font, c.dono(), CARTA_L - 6), x + CARTA_L / 2, y + 47, Terreiro.SUAVE);
	}

	// ---------------------------------------------------------------- o concurso

	private void faixa(GuiGraphics g, Canto.Estado e, int mx, int my, float t, List<FormattedCharSequence> dica) {
		final int x = (width - FAIXA_L) / 2, y = height - FAIXA_A - 3, esquerda = x + 8 + PEDIDO_L, direita = x + FAIXA_L - 10 - 2 * NOTA_L, meio = (esquerda + direita) / 2;
		Terreiro.tabua(g, x, y, FAIXA_L, FAIXA_A, false);
		for (int d : new int[] { esquerda + 2, direita - 4 }) {
			g.fill(d, y + 8, d + 1, y + FAIXA_A - 8, 0x70000000);
			g.fill(d + 1, y + 8, d + 2, y + FAIXA_A - 8, 0x28FFE8C8);
		}
		if (e.fase() == Fase.FIM)
			quemGanhou(g, e, x + 8, y, meio, direita - esquerda - 12, mx, my, t);
		else {
			pedido(g, e, x + 8, y + 10, mx, my, t, dica);
			if (e.canta() < 0)
				esperaDoPovo(g, e, meio, y, direita - esquerda - 16);
			else
				nota(g, e, esquerda + 12, y, direita - esquerda - 28, t);
			botoes(g, e, meio, y + FAIXA_A - 8 - BOTAO_A, mx, my);
		}
		placar(g, e, direita, y + 9, mx, my, dica);
	}

	/** O que o povo quer ouvir nesta rodada, em desenho, e quantas já foram. */
	private void pedido(GuiGraphics g, Canto.Estado e, int x, int y, int mx, int my, float t, List<FormattedCharSequence> dica) {
		if (e.fase() == Fase.CHEGAM)
			return;
		final boolean novo = e.fase() == Fase.PEDIDO;
		final float pulo = novo ? Math.abs(Mth.sin(t * 0.35f)) * 3 * Math.max(0, 1 - t / 40) : 0;
		g.pose().pushMatrix();
		g.pose().translate(x + PEDIDO_L / 2f - 16, y - pulo);
		g.pose().scale(2, 2);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(e.pedido()), 0, 0, 16, 16);
		g.pose().popMatrix();
		g.drawCenteredString(font, Textos.s("canto.pedido." + e.pedido().id()), x + PEDIDO_L / 2, y + 35, Terreiro.DOURADO);
		g.drawCenteredString(font, Textos.s("canto.tela.rodada", e.rodada() + 1, N.rodadas()), x + PEDIDO_L / 2, y + 48, Terreiro.SUAVE);
		if (toque.ler("pedido", x, y - 2, PEDIDO_L, 47, mx, my))
			dica.addAll(font.split(Textos.t("canto.pedido." + e.pedido().id() + ".regra"), 170));
	}

	private static Identifier sprite(Pedido p) {
		return GaletocraftMod.id("canto/" + p.id());
	}

	/** Ninguém no caixote: o povo ainda diz o que quer. */
	private void esperaDoPovo(GuiGraphics g, Canto.Estado e, int meio, int y, int largo) {
		if (e.fase() == Fase.CHEGAM) {
			linhas(g, title, meio, y + 34, largo, Terreiro.DOURADO);
			return;
		}
		linhas(g, Textos.t("canto.tela.pede"), meio, y + 11, largo, Terreiro.SUAVE);
		linhas(g, Textos.t("canto.pedido." + e.pedido().id() + ".regra"), meio, y + 24, largo, Terreiro.TEXTO);
	}

	/** Quem canta, em cima da corda. */
	private void nota(GuiGraphics g, Canto.Estado e, int x, int y, int largo, float t) {
		final Cantor c = e.cantores().get(e.canta());
		final int n = e.folegos(), feito = c.pontos().isEmpty() ? 0 : c.pontos().getLast();
		// durante o fôlego ele anda até o nó seguinte
		final double onde = e.fase() == Fase.CANTA ? n - 1 + Math.min(1, t / N.tempos().folego()) : n;
		corda(g, x, y + 33, largo, e.pedido(), onde, c.especie(), e.fase() == Fase.DESAFINA ? -t : t, idadeDaCorda(t));
		if (e.fase() == Fase.DESAFINA) {
			final String txt = Textos.s("canto.tela.desafinou") + (feito > 0 ? " +" + feito : "");
			g.drawCenteredString(font, txt, x + largo / 2, y + 57, feito > 0 ? Terreiro.DOURADO : FALHA);
		} else if (e.fase() == Fase.PALMAS)
			g.drawCenteredString(font, "+" + feito, x + largo / 2, y + 57 - Math.round(3 * Mth.sin(Math.min(1, t / 8) * Mth.PI)), Terreiro.DOURADO);
		else if (e.canta() > 0 && n == 0)
			g.drawCenteredString(font, LivroAntigo.caber(font, Textos.s("canto.tela.vez", c.galeto()), largo - 60), x + largo / 2, y + 9, Terreiro.SUAVE);
	}

	/** O balanço da corda não volta ao começo a cada fôlego. */
	private float idadeDaCorda(float t) {
		return minecraft.level == null ? t : minecraft.level.getGameTime() % 24000 + t % 1;
	}

	/**
	 * A corda da nota: um nó por fôlego, com quanto vale parar nele. Ela afina, avermelha e balança mais para o fim.
	 *
	 * @param pedido  null = sem pedido, cada nó vale o mesmo
	 * @param onde    em que fôlego está quem canta; −1 = ninguém na corda
	 * @param faz     há quantos ticks ele está assim; negativo = caiu, há tantos ticks
	 * @param balanca o relógio do balanço
	 */
	private void corda(GuiGraphics g, int x, int y, int largo, @Nullable Pedido pedido, double onde, @Nullable String especie, float faz, float balanca) {
		final int nos = N.folegos(), passo = (largo - 12) / nos, fim = nos * passo;
		for (int px : new int[] { x - 3, x + fim + 1 }) { // as duas estacas
			g.fill(px, y - 4, px + 4, y + 9, 0xFF2A160C);
			g.fill(px + 1, y - 3, px + 3, y + 8, 0xFF9A6838);
		}
		for (int i = 0; i < fim; i++) {
			final double t = i / (double) fim;
			final int grosso = GROSSURA[i / passo], alto = y + altura(t, balanca) - grosso / 2;
			final int cor = LivroAntigo.misturar(CORDA, PERIGO, t * t * 0.75), escura = LivroAntigo.misturar(SOMBRA, 0xFF7A1E14, t * t * 0.75);
			g.fill(x + i, alto - 1, x + i + 1, alto + grosso + 1, 0xFF2A160C);
			g.fill(x + i, alto, x + i + 1, alto + grosso, (i + alto) % 4 == 0 ? escura : cor); // os fios torcidos
			if (i / passo >= 2 && i % 7 == 3) // e os que já se soltaram
				g.fill(x + i, alto + (i % 2 == 0 ? -2 - i / passo % 3 : grosso + 1), x + i + 1, alto + (i % 2 == 0 ? -1 : grosso + 2 + i / passo % 3), cor);
		}
		for (int n = 1; n <= nos; n++) {
			final int nx = x + n * passo, ny = y + altura(n * passo / (double) fim, balanca);
			final boolean passou = onde >= n - 0.01;
			g.fill(nx - 3, ny - 3, nx + 3, ny + 3, 0xFF2A160C);
			g.fill(nx - 2, ny - 2, nx + 2, ny + 2, passou ? Terreiro.DOURADO : 0xFFF2E2BE);
			final String vale = String.valueOf(pedido == null ? n * N.vale() : N.valor(pedido, n));
			g.drawString(font, vale, nx - font.width(vale) / 2, y + 9, passou ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		}
		if (especie == null)
			return;
		final double t = Math.min(1, onde / nos);
		final float cai = faz < 0 ? -faz : 0;
		final float cx = (float) (x + t * fim) + cai * 0.5f, cy = y + altura(t, balanca) - 13 - (float) Math.abs(Math.sin(onde * Math.PI)) * 4 - cai * 1.6f + cai * cai * 0.16f;
		if (cy > y + 24)
			return; // já caiu da faixa
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(cai > 0 ? cai * 0.16f : (float) Math.sin(balanca * 0.23) * 0.09f * (float) (1 + 2 * t));
		figura(g, especie, -12, -12, 24, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	/** Quanto a corda desce ou sobe neste ponto (0 = o começo, 1 = o fim): ela cede no meio e balança mais para a ponta fina. */
	private static int altura(double t, float balanca) {
		return (int) Math.round(3 * Math.sin(Math.PI * t) + Math.sin(balanca * 0.31 + t * 7) * 3.2 * t * t * (1 - t * 0.55));
	}

	/** Segurar ou parar, na sua vez; na dos outros, pular para a sua. */
	private void botoes(GuiGraphics g, Canto.Estado e, int meio, int y, int mx, int my) {
		if (e.canta() == 0) {
			if (e.fase() != Fase.CANTA && e.fase() != Fase.ESPERA)
				return;
			final boolean livre = mandei == null && (e.folegos() > 1 || e.fase() == Fase.ESPERA || idade >= CALMA), mais = e.folegos() < N.folegos();
			final String parar = Textos.s("canto.tela.parar", N.valor(e.pedido(), e.folegos()));
			botao(g, "segurar", meio - 88, y, 80, BOTAO_A, Textos.s("canto.tela.segurar"), livre && mais, mx, my, () -> decidir(Decisao.SEGURA));
			botao(g, "parar", meio - 4, y, 92, BOTAO_A, parar, livre && mais, mx, my, () -> decidir(Decisao.PARA));
			reencontrar("segurar");
		} else if (e.fase() != Fase.CHEGAM && e.fase() != Fase.DESAFINA && e.fase() != Fase.PALMAS) {
			botao(g, "adiantar", meio - 40, y, 80, BOTAO_A, Textos.s("canto.tela.adiantar"), mandei == null, mx, my, () -> decidir(Decisao.ADIANTA));
			reencontrar("adiantar");
		}
	}

	/** Quem joga pelo teclado não procura o botão de novo a cada fôlego. */
	private void reencontrar(String botao) {
		if (teclado && !saindo && toque.escolhida().isEmpty())
			toque.escolher(botao);
	}

	/** Os quatro e a soma de cada um; o de quem julga é o primeiro. */
	private void placar(GuiGraphics g, Canto.Estado e, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		for (int i = 0; i < e.cantores().size(); i++) {
			final Cantor c = e.cantores().get(i);
			final int cx = x + i % 2 * NOTA_L, cy = y + i / 2 * NOTA_A;
			final boolean sobre = toque.ler("cantor" + i, cx, cy, NOTA_L - 1, NOTA_A - 1, mx, my), vez = e.fase() == Fase.FIM ? e.venceram().contains(i) : e.canta() == i;
			g.fill(cx, cy, cx + NOTA_L - 1, cy + NOTA_A - 1, i == 0 ? 0xFF4A3220 : 0x88140A04);
			g.renderOutline(cx, cy, NOTA_L - 1, NOTA_A - 1, vez ? COR_BORDA : COR_BORDA_FRACA);
			figura(g, c.especie(), cx + 2, cy + 3, 23, 0xFFFFFFFF);
			final String soma = String.valueOf(c.total());
			g.drawString(font, soma, cx + NOTA_L - 4 - font.width(soma), cy + 11, vez ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			if (sobre) {
				dica.add(Component.literal(c.galeto()).withStyle(net.minecraft.ChatFormatting.GOLD).getVisualOrderText());
				dica.add(Component.literal(c.dono()).getVisualOrderText());
				if (!c.pontos().isEmpty())
					dica.add(Component.literal(c.pontos().stream().map(String::valueOf).collect(Collectors.joining(" + "))).getVisualOrderText());
			}
		}
	}

	private void quemGanhou(GuiGraphics g, Canto.Estado e, int x, int y, int meio, int largo, int mx, int my, float t) {
		final List<String> nomes = e.venceram().stream().map(i -> e.cantores().get(i).galeto()).toList();
		final Cantor c = e.cantores().get(e.venceram().getFirst());
		figura(g, c.especie(), x + PEDIDO_L / 2 - 26, y + 14 - Math.round(Math.abs(Mth.sin(t * 0.2f)) * 3), 52, 0xFFFFFFFF);
		final Component txt = nomes.size() == 1 ? Textos.t("canto.tela.ganhou", nomes.getFirst()) : Textos.t("canto.tela.empatou", String.join(", ", nomes));
		linhas(g, txt, meio, y + 13, largo, Terreiro.DOURADO);
		if (nomes.size() == 1)
			linhas(g, Component.literal(c.dono()), meio, y + 25, largo, Terreiro.SUAVE);
		botao(g, "voltar", meio - 44, y + FAIXA_A - 8 - BOTAO_A, 88, BOTAO_A, Textos.s("canto.tela.voltar"), true, mx, my, () -> decidir(Decisao.SAI));
	}

	private void pergunta(GuiGraphics g, int mx, int my) {
		final int l = 220, a = 66, x = (width - l) / 2, y = (height - FAIXA_A - a) / 2;
		Terreiro.tabua(g, x, y, l, a, true);
		linhas(g, Textos.t("canto.tela.sair"), x + l / 2, y + 12, l - 24, Terreiro.TEXTO);
		botao(g, "ficar", x + 14, y + a - 28, 92, BOTAO_A, Textos.s("canto.tela.sair.nao"), true, mx, my, () -> saindo = false);
		botao(g, "sair", x + l - 14 - 92, y + a - 28, 92, BOTAO_A, Textos.s("canto.tela.sair.sim"), true, mx, my, () -> decidir(Decisao.SAI));
	}
}
