package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.mapa.Chao;
import br.galetocraft.client.mapa.Figuras;
import br.galetocraft.client.mapa.Figuras.Marca;
import br.galetocraft.client.mapa.Filtro;
import br.galetocraft.client.mapa.Icones;
import br.galetocraft.client.mapa.Icones.Alvo;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Marco;
import br.galetocraft.client.mapa.Radar;
import br.galetocraft.client.mapa.Radar.Grupo;
import br.galetocraft.client.mapa.Radar.Visto;
import br.galetocraft.client.mapa.Rumo;
import br.galetocraft.client.mapa.Vista;
import br.galetocraft.client.mapa.Vista.Ponto;
import br.galetocraft.client.mapa.Zoom;
import br.galetocraft.client.rasgado.PapelNoMapa;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * O mapa grande (tecla M e a orelha "Mapa" do Galetário): o chão que o jogador já viu, os galetos por perto e os lugares.
 * Arrasta com o mouse, aproxima com a roda e, clicando numa coisa, mostra o caminho ou segue até chegar.
 */
public class TelaMapa extends TelaBase {
	/** Em pontos da tela: o medalhão no mapa, a figura do cartão, a coluna de botões, a faixa de baixo e a largura do cartão. */
	private static final int MEDALHAO = 18, FIGURA = 28, COLUNA = 22, FAIXA = 24, CARTAO = 140;
	/** O papel do mapa, dentro da tábua. */
	private static final int X0 = 11, Y0 = 21;
	/** Do meio de um desenho da beira até o fim do papel; o lado da rosa dos ventos e o maior comprimento da régua. */
	private static final int BEIRA = 20, ROSA = 33, REGUA = 70;
	/** Quantas folhas de 256 blocos cabem na tela, no máximo: mais longe que isto pesaria na memória. */
	private static final int FOLHAS = 200;
	/** De quão longe o mouse pega um desenho, e a mira do teclado também, em pontos: com passos deste tamanho, tudo fica a até 17 pontos dela. */
	private static final int MOUSE = MEDALHAO / 2 + 1, MIRA = 18, PASSO = 24, PASSO_DO_PAPEL = 8;
	/** Na primeira vez, a altura do mapa mostra uns tantos blocos: o círculo dos galetos cabe inteiro. */
	private static final int COMECO = 290;

	/** O último zoom fica para a próxima vez. */
	private static @Nullable Zoom guardado;

	/** O que a pessoa clicou: um galeto, um lugar ou um ponto vazio do chão. */
	private record Escolha(@Nullable Visto galeto, @Nullable Marco marco, @Nullable BlockPos chao) {
		Vec3 onde() {
			return galeto != null ? galeto.onde(1) : marco != null ? marco.meio() : Vec3.atBottomCenterOf(chao);
		}
	}

	private final @Nullable Screen anterior = Minecraft.getInstance().screen;
	private Zoom zoom = new Zoom(1, 1);
	/** O meio do mapa, em blocos; anda com o jogador até a pessoa arrastar. */
	private double meioX, meioZ;
	private boolean solto;
	private @Nullable Escolha escolha;
	/** O dedo desceu no papel; e quanto já andou, em pontos, desde então (pouco = foi um clique). */
	private boolean segurando;
	private double andou;
	/** A pessoa anda pelo mapa com o teclado: o meio do papel tem uma mira, e o Enter abre o que está nela. */
	private boolean mira;
	/** O cartão acabou de abrir pelo teclado: ele continua nos botões do cartão. */
	private boolean noTeclado;
	private List<Alvo> alvos = List.of();
	/** O mapa rasgado por cima deste, se a pessoa o pôs aqui; e se ele deve aparecer assim que o mapa abrir. */
	private @Nullable PapelNoMapa papel;
	private boolean porOPapel;
	/** O cartão aberto, {x, y, w, h}: o mouse em cima dele não mexe no mapa. */
	private int @Nullable [] cartao;

	public TelaMapa() {
		super(Textos.t("mapa.titulo"));
	}

	/** Abre com este lugar no meio. */
	TelaMapa(BlockPos onde) {
		this();
		irAte(Vec3.atBottomCenterOf(onde));
	}

	/** Abre com o mapa rasgado por cima. */
	public static TelaMapa comPapel() {
		final TelaMapa t = new TelaMapa();
		t.porOPapel = true;
		return t;
	}

	// ------------------------------------------------------------------ onde fica cada coisa

	private int x1() {
		return width - X0 - COLUNA - 4;
	}

	private int y1() {
		return height - X0 - FAIXA - 3;
	}

	private int escala() {
		return minecraft.getWindow().getGuiScale();
	}

	/** O meio do papel, inteiro em pontos: os pixels do chão caem certos na tela. */
	private int cx() {
		return (X0 + x1()) / 2;
	}

	private int cy() {
		return (Y0 + y1()) / 2;
	}

	private boolean noPapel(double x, double y) {
		return x >= X0 && x < x1() && y >= Y0 && y < y1();
	}

	private boolean noCartao(double x, double y) {
		return cartao != null && x >= cartao[0] && x < cartao[0] + cartao[2] && y >= cartao[1] && y < cartao[1] + cartao[3];
	}

	private Vista vista() {
		return Vista.de(meioX, meioZ, zoom, 0);
	}

	/** Cabe na memória tudo o que este zoom mostra? */
	private boolean cabe(Zoom z) {
		final double folha = 256 * z.vezes() / escala();
		return ((x1() - X0) / folha + 1) * ((y1() - Y0) / folha + 1) <= FOLHAS;
	}

	@Override
	protected void init() {
		zoom = guardado != null ? guardado : Zoom.perto((double) (y1() - Y0) * escala() / COMECO);
		while (!cabe(zoom) && !zoom.passo(1).equals(zoom))
			zoom = zoom.passo(1);
		if (!solto)
			centrar();
		if (porOPapel)
			papel = PapelNoMapa.de(minecraft.player, meioX, meioZ);
		porOPapel = false;
	}

	/** O botão do mapa rasgado: sem os quatro pedaços, abre a mesa; com eles, põe o papel aqui em cima ou o guarda. */
	private void mapaRasgado() {
		if (!Rasgado.mesa(minecraft.player).fechada())
			minecraft.setScreen(new TelaMesa(-1));
		else if (papel != null)
			papel = null;
		else {
			papel = PapelNoMapa.de(minecraft.player, meioX, meioZ);
			if (papel != null && papel.encaixou())
				irAte(Vec3.atBottomCenterOf(Rasgado.xis(minecraft.player)));
		}
	}

	private void centrar() {
		solto = false;
		if (minecraft.player != null) {
			meioX = minecraft.player.getX();
			meioZ = minecraft.player.getZ();
		}
	}

	/** Um passo de zoom que deixa parado o ponto do mundo embaixo deste lugar da tela. */
	private void aproximar(int d, double x, double y) {
		final Zoom novo = zoom.passo(d);
		if (novo.equals(zoom) || !cabe(novo))
			return;
		final double px = (x - cx()) * escala(), pz = (y - cy()) * escala();
		final Vista antes = vista();
		final double blocoX = antes.blocoX(px), blocoZ = antes.blocoZ(pz);
		zoom = guardado = novo;
		if (solto || Math.abs(px) + Math.abs(pz) > 0) {
			meioX = blocoX - px / novo.vezes();
			meioZ = blocoZ - pz / novo.vezes();
			solto = true;
		}
	}

	private void arrastar(double dx, double dy) {
		solto = true;
		meioX = Math.clamp(meioX - dx * escala() / zoom.vezes(), -3e7, 3e7);
		meioZ = Math.clamp(meioZ - dy * escala() / zoom.vezes(), -3e7, 3e7);
	}

	// ------------------------------------------------------------------ desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final LocalPlayer eu = minecraft.player;
		if (eu == null)
			return;
		final float parte = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		toque.comecar();
		if (!solto) {
			final Vec3 p = eu.getPosition(parte);
			meioX = p.x;
			meioZ = p.z;
		}
		Terreiro.tabua(g, 4, 10, width - 8, height - 14, false);
		if (papel != null && !papel.vale())
			papel = null;
		papel(g, eu, parte);
		if (papel != null)
			dizer(g, papel.fala(mira));
		Terreiro.faixaTitulo(g, font, cx(), 3, title.getString(), Terreiro.PANO_VERDE);
		coluna(g, mx, my);
		porPerto(g, eu, mx, my);
		conferirEscolha();
		cartao = null;
		if (escolha != null)
			cartao = desenharCartao(g, eu, escolha, vista().ponto(escolha.onde()), mx, my, true);
		if (noTeclado && escolha != null)
			botoes(escolha).stream().findFirst().ifPresent(b -> toque.escolher("cartao." + b.nome()));
		noTeclado = false;
		toque.contorno(g);
		final boolean mirando = mira && escolha == null && toque.escolhida().isEmpty() && !comAMao();
		if (mirando)
			mira(g);
		final Alvo sobre = mirando ? embaixo(cx(), cy(), MIRA) : !mira && noPapel(mx, my) && !noCartao(mx, my) && !segurando && !comAMao() ? embaixo(mx, my, MOUSE) : null;
		if (sobre != null && !mesma(sobre))
			desenharCartao(g, eu, escolha(sobre), sobre.onde(), mx, my, false);
	}

	/** O chão, os lugares, os galetos e o jogador, dentro da beira do papel. */
	private void papel(GuiGraphics g, LocalPlayer eu, float parte) {
		final int escala = escala();
		final Vista vista = vista();
		g.enableScissor(X0, Y0, x1(), y1());
		noMeio(g, escala);
		final float e = (X0 - cx()) * escala, c = (Y0 - cy()) * escala, d = (x1() - cx()) * escala, b = (y1() - cy()) * escala;
		Chao.desenhar(g, new float[] { e, c, e, b, d, b, d, c }, vista, escala, Mapa.luz());
		g.pose().popMatrix();
		if (papel != null) {
			noMeio(g, escala);
			papel.desenhar(g, vista, escala);
			g.pose().popMatrix();
		}
		// estão impressos no papel: o que aparece no mapa passa por cima
		sprite(g, "rosa", X0 + 9, Y0 + 9, ROSA, ROSA);
		regua(g);
		noMeio(g, escala);
		final Ponto aqui = vista.ponto(eu.getPosition(parte));
		if (Mapa.galetosPodem() && Filtro.GALETOS.ligado())
			ateOnde(g, aqui, (int) (DadosMapa.get().alcance() * zoom.vezes()), escala);
		final ToIntFunction<Ponto> dentro = p -> Math.abs(p.x()) < d + MEDALHAO / 2 * escala && Math.abs(p.y()) < b + MEDALHAO / 2 * escala ? 255 : 0;
		final List<Alvo> beira = Icones.naBeira(vista, escala, List.of(), p -> beira(p, escala));
		final List<Alvo> todos = Icones.lugares(g, Mapa.marcos().stream().filter(m -> beira.stream().noneMatch(a -> a.marco() == m)).toList(), vista, escala, dentro);
		todos.addAll(Icones.galetos(g, Radar.juntar(Mapa.radar().vistos(), zoom.vezes(), MEDALHAO * escala), vista, MEDALHAO, escala, parte, dentro));
		final Figuras setas = new Figuras(g, MEDALHAO * escala);
		for (Alvo a : beira) {
			// o lado é visto de meio caminho: assim a ponta não treme quando o lugar está quase embaixo do desenho
			final Ponto na = a.onde(), p = vista.ponto(a.marco().meio()), lado = new Ponto(p.x() - na.x() / 2, p.y() - na.y() / 2), ponta = lado.a(12 * escala);
			Icones.desenho(g, a.marco().desenho(), na.x(), na.y(), escala, 255);
			setas.marca(Marca.PONTA, na.x() + ponta.x(), na.y() + ponta.y(), 1, lado.rumo(), -1);
		}
		todos.addAll(beira);
		alvos = todos;
		setas.marca(Marca.EU, aqui.x(), aqui.y(), 1, (float) Math.toRadians(eu.getViewYRot(parte) + 180), -1);
		setas.desenhar(g);
		g.pose().popMatrix();
		g.disableScissor();
		sprite(g, "quadro", X0 - 2, Y0 - 2, x1() - X0 + 4, y1() - Y0 + 4);
	}

	/** O papel solto está por cima do mapa: é ele que o dedo leva e que o Enter larga. */
	private boolean comAMao() {
		return papel != null && !papel.encaixou();
	}

	/** Uma fala no alto do papel. */
	private void dizer(GuiGraphics g, Component texto) {
		final List<FormattedCharSequence> l = font.split(texto, x1() - X0 - 90);
		final int w = l.stream().mapToInt(font::width).max().orElse(0) + 12, y = Y0 + 8;
		g.fill(cx() - w / 2, y, cx() + w / 2, y + 5 + 10 * l.size(), 0xD024140A);
		g.renderOutline(cx() - w / 2, y, w, 5 + 10 * l.size(), COR_BORDA_FRACA);
		for (int i = 0; i < l.size(); i++)
			g.drawString(font, l.get(i), cx() - font.width(l.get(i)) / 2, y + 3 + 10 * i, Terreiro.TEXTO, true);
	}

	/** Uma cruz vazada no meio do papel: é ali que o Enter age. */
	private void mira(GuiGraphics g) {
		final int x = cx(), y = cy();
		for (int d : new int[] { -8, 5 }) {
			g.fill(x + d - 1, y - 1, x + d + 5, y + 2, 0xFF24140A);
			g.fill(x + d, y, x + d + 4, y + 1, 0xFFFFF0D8);
			g.fill(x - 1, y + d - 1, x + 2, y + d + 5, 0xFF24140A);
			g.fill(x, y + d, x + 1, y + d + 4, 0xFFFFF0D8);
		}
	}

	/** Daqui até o popMatrix, o zero é o meio do papel e 1 é um pixel da tela. */
	private void noMeio(GuiGraphics g, int escala) {
		g.pose().pushMatrix();
		g.pose().translate(cx(), cy());
		g.pose().scale(1f / escala);
	}

	/**
	 * Para onde vai, na beira do papel, o que está neste ponto; null se ele já cabe. Os cantos da esquerda têm dono: o desenho passa ao
	 * lado da rosa dos ventos e da régua.
	 */
	private @Nullable Ponto beira(Ponto p, int escala) {
		final double l = ((x1() - X0) / 2.0 - BEIRA) * escala, a = ((y1() - Y0) / 2.0 - BEIRA) * escala;
		final double k = Math.min(l / Math.max(1, Math.abs(p.x())), a / Math.max(1, Math.abs(p.y())));
		if (k >= 1)
			return null;
		final boolean emCima = p.y() < 0;
		final int x = (int) (p.x() * k), y = (int) (p.y() * k);
		final int cantoX = (X0 + 21 + (emCima ? ROSA : REGUA) - cx()) * escala, cantoY = (emCima ? Y0 + 21 + ROSA - cy() : y1() - 32 - cy()) * escala;
		if (x >= cantoX || (emCima ? y >= cantoY : y <= cantoY))
			return new Ponto(x, y);
		return Math.abs(p.x()) * k > l - 1 ? new Ponto(x, cantoY) : new Ponto(cantoX, y);
	}

	/** O círculo pontilhado em volta do jogador: é até ali que os galetos aparecem. */
	private void ateOnde(GuiGraphics g, Ponto aqui, int raio, int escala) {
		final int pontos = Math.clamp(raio / escala / 2, 24, 96), l = (width + height) * escala;
		if (aqui.longe() - raio > l)
			return;
		for (int i = 0; i < pontos; i++) {
			final int x = aqui.x() + Math.round(raio * Mth.sin(Mth.TWO_PI * i / pontos)), y = aqui.y() + Math.round(raio * Mth.cos(Mth.TWO_PI * i / pontos));
			if (noPapel(cx() + (double) x / escala, cy() + (double) y / escala))
				g.fill(x - escala, y - escala, x + escala, y + escala, 0xB0FFF0D8);
		}
	}

	/** Quanto mede um pedaço do mapa, como nos mapas de papel. */
	private void regua(GuiGraphics g) {
		int blocos = 8;
		while (blocos * 2 * zoom.vezes() / escala() <= REGUA)
			blocos *= 2;
		final int l = (int) Math.round(blocos * zoom.vezes() / escala()), x = X0 + 12, y = y1() - 12;
		final Component texto = Textos.t("mapa.blocos", blocos);
		plaquinha(g, texto, x, y - 9);
		g.fill(x - 1, y + 1, x + l + 1, y + 6, 0xFF24140A);
		for (int i = 0; i < 4; i++)
			g.fill(x + l * i / 4, y + 2, x + l * (i + 1) / 4, y + 5, i % 2 == 0 ? 0xFFFFF0D8 : 0xFF9A6B35);
	}

	private void plaquinha(GuiGraphics g, Component texto, int x, int y) {
		g.fill(x - 1, y - 1, x + font.width(texto) + 5, y + 9, 0xC024140A);
		g.drawString(font, texto, x + 2, y, Terreiro.TEXTO, false);
	}

	private static void sprite(GuiGraphics g, String nome, int x, int y, int w, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("mapa/" + nome), x, y, w, h);
	}

	/** Os botões da direita: o que aparece no mapa e, embaixo, zoom, voltar para o jogador e opções. */
	private void coluna(GuiGraphics g, int mx, int my) {
		int y = Y0 - 2;
		for (Filtro f : Filtro.values()) {
			final boolean liga = f.ligado();
			if (botao(g, "filtro." + f.nome(), y, liga, mx, my, f::mudar)) {
				final List<FormattedCharSequence> l = new ArrayList<>(font.split(Textos.t("mapa.filtro." + f.nome()).withColor(OURO), 190));
				l.addAll(font.split(Textos.t(liga ? "mapa.filtro.aparece" : "mapa.filtro.escondido").withColor(liga ? BRANCO : CINZA), 190));
				dica(g, "filtro." + f.nome(), l, x1(), y + 14, mx, my);
			}
			desenhoDoFiltro(g, f, x1() + 4 + COLUNA / 2, y + 10, liga);
			y += 22;
		}
		if (Rasgado.rascunho(minecraft.player) != null) {
			if (botao(g, "rasgado", y, papel != null, mx, my, this::mapaRasgado)) {
				final List<FormattedCharSequence> l = new ArrayList<>(font.split(Textos.t("rasgado.titulo").withColor(OURO), 190));
				l.addAll(font.split(Textos.t(!Rasgado.mesa(minecraft.player).fechada() ? "rasgado.botao.mesa" : papel != null ? "rasgado.botao.guardar" : "rasgado.botao.por").withColor(BRANCO), 190));
				dica(g, "rasgado", l, x1(), y + 14, mx, my);
			}
			sprite(g, "lugar_xis", x1() + 4 + COLUNA / 2 - 7, y + 3, 15, 15);
		}
		y = height - X0 + 1 - 4 * 20;
		final int meio = y;
		for (int i = 0; i < 4; i++) {
			final String nome = List.of("mais", "menos", "centro", "opcoes").get(i);
			final Runnable acao = List.<Runnable>of(() -> aproximar(1, cx(), cy()), () -> aproximar(-1, cx(), cy()), this::centrar,
					() -> minecraft.setScreen(new TelaSons(this, TelaSons.Parte.MAPA))).get(i);
			if (botao(g, "mapa." + nome, meio + i * 20, i != 2 || solto, mx, my, acao))
				dica(g, "mapa." + nome, font.split(Textos.t("mapa.botao." + nome), 190), x1(), meio + i * 20 + 14, mx, my);
			sprite(g, "botao_" + nome, x1() + 4 + COLUNA / 2 - (i < 2 ? 3 : 4), meio + i * 20 + (i < 2 ? 6 : 5), i < 2 ? 7 : 9, i < 2 ? 7 : 9);
		}
	}

	private boolean botao(GuiGraphics g, String nome, int y, boolean ativo, int mx, int my, Runnable acao) {
		final boolean sobre = toque.por(nome, x1() + 4, y, COLUNA, 20, mx, my, acao);
		Terreiro.placa(g, x1() + 4, y, COLUNA, 20, sobre, ativo || sobre);
		return sobre;
	}

	/** A dica do que está aceso: junto do mouse ou, se foi o teclado que escolheu, neste lugar. */
	private void dica(GuiGraphics g, String nome, List<FormattedCharSequence> linhas, int x, int y, int mx, int my) {
		final boolean teclado = toque.escolhida(nome);
		Terreiro.dica(g, font, linhas, teclado ? x : mx, teclado ? y : my);
	}

	/** O desenho de um filtro, com o meio neste ponto; apagado, se ele esconde. */
	static void desenhoDoFiltro(GuiGraphics g, Filtro f, int cx, int cy, boolean liga) {
		final int cor = liga ? 0xFFFFFFFF : 0x60FFFFFF;
		if (f == Filtro.GALETOS)
			figura(g, cx, cy, 14, null, 1, cor);
		else
			g.blitSprite(RenderPipelines.GUI_TEXTURED, switch (f) {
				case GENTE -> GaletocraftMod.id("mapa/lugar_mestre");
				case VILAS -> GaletocraftMod.id("mapa/lugar_vila");
				case CASA -> GaletocraftMod.id("mapa/lugar_poleiro");
				default -> Marco.desenhoDaNota(0);
			}, cx - 7, cy - 7, 15, 15, cor);
	}

	/** Um medalhão solto fora do papel, com o meio neste ponto e quantos são; sem {@code v}, o primeiro galeto do Galetário. */
	private static void figura(GuiGraphics g, int x, int y, int diametro, @Nullable Visto v, int quantos, int cor) {
		final int escala = Minecraft.getInstance().getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(1f / escala);
		final Figuras f = new Figuras(g, diametro * escala);
		if (v != null && v.marca != null)
			f.marca(v.marca, 0, 0, 1, 0, cor);
		f.galeto(v == null ? 1 : v.especie.numero(), v == null || v.conhecido, 0, 0, cor);
		if (quantos > 1)
			f.sinal(Math.min(Figuras.MUITOS, quantos), diametro * escala / 2, diametro * escala * 2 / 5, cor);
		f.desenhar(g);
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ a faixa "por perto"

	/** Uma figura por espécie, da mais perto para a mais longe: clicar leva o mapa até ela. Se não cabem todas, ficam as mais importantes. */
	private void porPerto(GuiGraphics g, LocalPlayer eu, int mx, int my) {
		final int y = height - X0 - FAIXA + 1, largura = x1() - X0 + 4;
		g.fill(X0 - 2, y, X0 - 2 + largura, y + FAIXA, 0xFF24140A);
		g.fillGradient(X0 - 1, y + 1, X0 - 3 + largura, y + FAIXA - 1, 0xFF4A2C18, 0xFF3A2212);
		final Component titulo = Textos.t("mapa.perto");
		g.drawString(font, titulo, X0 + 5, y + 8, Terreiro.SUAVE, true);
		final int inicio = X0 + 12 + font.width(titulo);
		final List<Grupo> todas = especies();
		if (todas.isEmpty()) {
			final String aviso = !Mapa.galetosPodem() ? "mapa.perto.regra" : !Filtro.GALETOS.ligado() ? "mapa.perto.filtro" : "mapa.perto.ninguem";
			g.drawString(font, Textos.t(aviso), inicio, y + 8, Terreiro.APAGADO, false);
			return;
		}
		final int cabem = (X0 + largura - 6 - inicio) / 28, mostra = todas.size() > cabem ? Math.max(0, cabem - 1) : todas.size();
		if (mostra < todas.size())
			g.drawString(font, "+" + (todas.size() - mostra), inicio + mostra * 28 + 4, y + 8, Terreiro.SUAVE, true);
		final List<Grupo> especies = todas.stream().limit(mostra).sorted(Comparator.comparingDouble(e -> e.quem().longe())).toList();
		for (int i = 0; i < mostra; i++) {
			final Grupo e = especies.get(i);
			final Visto v = e.quem();
			final int x = inicio + i * 28;
			final boolean sobre = toque.por("perto." + v.especie.id(), x, y + 1, 26, FAIXA - 2, mx, my, () -> {
				irAte(v.onde(1));
				escolha = new Escolha(v, null, null);
			});
			if (sobre)
				g.fill(x, y + 1, x + 26, y + FAIXA - 1, 0x40FFF0A0);
			figura(g, x + 12, y + FAIXA / 2, MEDALHAO, v, e.quantos(), -1);
			if (sobre && (escolha == null || escolha.galeto() != v)) {
				final List<FormattedCharSequence> l = new ArrayList<>(font.split(nome(v).copy().withColor(OURO), 190));
				l.addAll(font.split(e.quantos() > 1 ? Textos.t("mapa.perto.varios", e.quantos(), Textos.conta("mapa.longe", (int) v.longe())) : Textos.conta("mapa.longe", (int) v.longe()), 190));
				dica(g, "perto." + v.especie.id(), l, x - 8, y - 14, mx, my);
			}
		}
	}

	/** O mais perto de cada espécie e quantos dela há, das espécies mais importantes para as menos. */
	private static List<Grupo> especies() {
		final List<Grupo> l = new ArrayList<>();
		for (Visto v : Mapa.radar().vistos()) {
			int i = 0;
			while (i < l.size() && l.get(i).quem().especie != v.especie)
				i++;
			if (i == l.size())
				l.add(new Grupo(v, 1));
			else
				l.set(i, new Grupo(v.longe() < l.get(i).quem().longe() ? v : l.get(i).quem(), l.get(i).quantos() + 1));
		}
		return l;
	}

	private void irAte(Vec3 onde) {
		meioX = onde.x;
		meioZ = onde.z;
		solto = true;
	}

	// ------------------------------------------------------------------ o cartão

	private static Component nome(Visto v) {
		final Component chefe = br.galetocraft.chefe.ChefesNoMundo.nome(v.quem);
		return chefe != null ? chefe : v.quem.hasCustomName() ? v.quem.getCustomName() : v.conhecido ? v.quem.getType().getDescription() : Textos.t("mira.desconhecida");
	}

	/** O que há para dizer de uma coisa do mapa, linha a linha: o nome em dourado e os fatos embaixo. */
	private List<FormattedCharSequence> linhas(LocalPlayer eu, Escolha e, int largura) {
		final List<FormattedCharSequence> l = new ArrayList<>();
		final Vec3 onde = e.onde();
		final int longe = (int) Math.round(Math.hypot(onde.x - eu.getX(), onde.z - eu.getZ()));
		if (e.galeto() != null) {
			final Visto v = e.galeto();
			l.addAll(font.split(nome(v).copy().withColor(OURO), largura));
			// de perto, o nível: o mesmo alcance da mira
			final String nivel = v.quem.distanceTo(eu) <= GerenciadorRinhas.ALCANCE_ARREMESSO ? Textos.s("tela.nivel", v.quem.nivelVisto()) : "";
			final String quem = v.quem.papel() == Papel.RIVAL ? Textos.s("mapa.rival")
					: v.quem.papel() == Papel.RIVAL_VENCIDO ? Textos.s("mapa.rival.vencido") : v.marca == Marca.CHEFE ? Textos.s("mapa.chefe") : v.marca == null ? "" : Textos.s(v.marca == Marca.LENDA ? "raridade.lendario" : "raridade.mitico");
			if (!nivel.isEmpty() || !quem.isEmpty())
				l.addAll(font.split(Component.literal(fatos(nivel, quem)).withColor(BRANCO), largura));
			if (!v.conhecido)
				l.addAll(font.split(Textos.t("mapa.novo").withColor(BRANCO), largura));
		} else
			l.addAll(font.split((e.marco() != null ? e.marco().nome().copy() : Textos.t("mapa.aqui")).withColor(OURO), largura));
		l.addAll(font.split((e.chao() != null && Mapa.cheio(eu) ? Textos.t("mapa.nota.cheio", DadosMapa.get().notas()) : Textos.conta("mapa.longe", longe)).withColor(CINZA), largura));
		final int sobe = (int) Math.round(onde.y - eu.getY());
		if (e.galeto() != null && Math.abs(sobe) >= DadosMapa.get().andar())
			l.addAll(font.split(Textos.t(sobe > 0 ? "mapa.acima" : "mapa.abaixo", Math.abs(sobe)).withColor(CINZA), largura));
		return l;
	}

	/** Desenha o cartão ao lado da coisa, sem sair do papel. Com {@code botoes}, é o que a pessoa abriu. Devolve {x, y, w, h}. */
	private int[] desenharCartao(GuiGraphics g, LocalPlayer eu, Escolha e, Ponto p, int mx, int my, boolean botoes) {
		final int figura = e.chao() != null ? 0 : e.galeto() != null ? FIGURA + 8 : Math.max(22, Icones.largura(e.marco().desenho()) + 7);
		final List<FormattedCharSequence> l = linhas(eu, e, CARTAO - 12 - figura);
		final List<Botao> lista = botoes ? botoes(e) : List.of();
		final int w = botoes ? CARTAO : Math.min(CARTAO, 12 + figura + l.stream().mapToInt(font::width).max().orElse(0));
		final int texto = Math.max(l.size() * 10, e.galeto() != null ? FIGURA + 4 : 14), h = texto + 10 + lista.size() * 18;
		final int tx = cx() + p.x() / escala(), ty = cy() + p.y() / escala();
		final int lado = tx + 14 + w <= x1() - 2 ? tx + 14 : tx - 14 - w;
		// Mth, e não Math: numa janela menor do que o cartão, o de Java derruba o jogo
		final int x = Mth.clamp(lado, X0 + 2, x1() - 2 - w), y = Mth.clamp(ty - texto / 2 - 5, Y0 + 2, y1() - 2 - h);
		g.nextStratum();
		Terreiro.tabua(g, x, y, w, h, false);
		if (e.galeto() != null)
			figura(g, x + 6 + figura / 2 - 2, y + 5 + texto / 2, FIGURA, e.galeto(), 1, -1);
		else if (e.marco() != null)
			Icones.desenho(g, e.marco().desenho(), x + 4 + figura / 2, y + 5 + texto / 2, 1, 255);
		for (int i = 0; i < l.size(); i++)
			g.drawString(font, l.get(i), x + 6 + figura, y + 6 + (texto - l.size() * 10) / 2 + i * 10, -1, true);
		for (int i = 0; i < lista.size(); i++) {
			final Botao b = lista.get(i);
			final int by = y + texto + 7 + i * 18;
			final boolean sobre = toque.por("cartao." + b.nome(), x + 5, by, w - 10, 16, mx, my, b.acao());
			Terreiro.botao(g, font, x + 5, by, w - 10, 16, Textos.s("mapa." + b.nome()), sobre, true);
		}
		return new int[] { x, y, w, h };
	}

	private record Botao(String nome, Runnable acao) {}

	private List<Botao> botoes(Escolha e) {
		final List<Botao> l = new ArrayList<>();
		if (e.chao() != null) {
			if (!Mapa.cheio(minecraft.player))
				l.add(new Botao("marcar", () -> minecraft.setScreen(new TelaNota(this, Mapa.nota(minecraft.player, e.chao()), false))));
			return l;
		}
		l.add(new Botao("caminho", () -> {
			Rumo.mostrarCaminho(e.onde());
			minecraft.setScreen(null);
		}));
		if (e.galeto() != null ? Rumo.ehEste(e.galeto()) : Rumo.ehEste(e.marco()))
			l.add(new Botao("parar", Rumo::parar));
		else
			l.add(new Botao("seguir", () -> {
				if (e.galeto() != null)
					Rumo.seguir(e.galeto());
				else
					Rumo.seguir(e.marco());
			}));
		if (e.marco() != null && e.marco().nota() != null)
			l.add(new Botao("mudar", () -> minecraft.setScreen(new TelaNota(this, e.marco().nota(), true))));
		return l;
	}

	/** O galeto foi embora ou o lugar saiu da lista: o cartão fecha. A marca que mudou de nome continua. */
	private void conferirEscolha() {
		if (escolha == null || escolha.chao() != null)
			return;
		if (escolha.galeto() != null) {
			if (!Mapa.radar().vistos().contains(escolha.galeto()))
				escolha = null;
			return;
		}
		final Marco antes = escolha.marco();
		escolha = Mapa.marcos().stream().filter(antes::mesmo).findFirst().map(m -> new Escolha(null, m, null)).orElse(null);
	}

	private boolean mesma(Alvo a) {
		return escolha != null && (a.grupo() != null ? a.grupo().quem() == escolha.galeto() : a.marco().mesmo(escolha.marco()));
	}

	private static Escolha escolha(Alvo a) {
		return new Escolha(a.grupo() == null ? null : a.grupo().quem(), a.marco(), null);
	}

	/** A coisa mais perto do mouse, ou da mira, entre as que ele alcança. */
	private @Nullable Alvo embaixo(double mx, double my, int alcance) {
		final double px = (mx - cx()) * escala(), py = (my - cy()) * escala();
		Alvo melhor = null;
		double perto = alcance * escala();
		for (Alvo a : alvos) {
			final double d = Math.hypot(a.onde().x() - px, a.onde().y() - py);
			if (d <= perto) {
				melhor = a;
				perto = d;
			}
		}
		return melhor;
	}

	// ------------------------------------------------------------------ mouse e teclado

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (super.mouseClicked(evento, duplo))
			return true;
		mira = false;
		segurando = noPapel(evento.x(), evento.y()) && !noCartao(evento.x(), evento.y());
		andou = 0;
		if (segurando && comAMao() && papel.embaixo(vista().blocoX((evento.x() - cx()) * escala()), vista().blocoZ((evento.y() - cy()) * escala())))
			papel.pegar();
		return segurando;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		if (!segurando)
			return super.mouseDragged(evento, dx, dy);
		andou += Math.abs(dx) + Math.abs(dy);
		if (papel != null && papel.segurando())
			papel.arrastar(dx * escala() / zoom.vezes(), dy * escala() / zoom.vezes());
		else if (andou > 3)
			arrastar(dx, dy);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		if (papel != null && papel.segurando())
			papel.soltar(zoom.vezes(), escala());
		else if (segurando && andou <= 3)
			clicar(evento.x(), evento.y(), MOUSE);
		segurando = false;
		return super.mouseReleased(evento);
	}

	private void clicar(double x, double y, int alcance) {
		final Alvo a = embaixo(x, y, alcance);
		if (a != null) {
			escolha = escolha(a);
			final double[] la = naTela(escolha.onde().x, escolha.onde().z);
			if (!noPapel(la[0], la[1]))
				irAte(escolha.onde());
		} else if (escolha != null)
			escolha = null;
		else {
			final Vista v = vista();
			final int bx = Mth.floor(v.blocoX((x - cx()) * escala())), bz = Mth.floor(v.blocoZ((y - cy()) * escala()));
			final boolean carregado = Mapa.carregado(minecraft.level, bx, bz) && !minecraft.level.dimensionType().hasCeiling();
			escolha = new Escolha(null, null, new BlockPos(bx, carregado ? minecraft.level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) : minecraft.player.getBlockY(), bz));
		}
	}

	@Override
	public void mouseMoved(double mx, double my) {
		super.mouseMoved(mx, my);
		mira = false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double lado, double roda) {
		if (roda != 0 && noPapel(x, y))
			aproximar(roda > 0 ? 1 : -1, x, y);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.isEscape() && escolha != null) {
			escolha = null;
			if (mira)
				toque.mouse(); // de volta ao papel
			return true;
		}
		final boolean noPapel = toque.escolhida().isEmpty();
		final int dx = noPapel && e.isLeft() || e.key() == GLFW.GLFW_KEY_A ? 1 : noPapel && e.isRight() || e.key() == GLFW.GLFW_KEY_D ? -1 : 0;
		final int dy = noPapel && e.isUp() || e.key() == GLFW.GLFW_KEY_W ? 1 : noPapel && e.isDown() || e.key() == GLFW.GLFW_KEY_S ? -1 : 0;
		if (dx != 0 || dy != 0) {
			toque.mouse(); // as letras tiram dos botões quem passou por eles com o Tab
			mira = true;
			final int passo = comAMao() ? PASSO_DO_PAPEL : PASSO;
			arrastar(dx * passo, dy * passo);
			if (comAMao()) // com o teclado o papel fica no meio, e é o mapa que escorrega embaixo dele
				papel.noMeio(meioX, meioZ);
			return true;
		}
		if (noPapel && e.key() == GLFW.GLFW_KEY_SPACE) {
			centrar();
			return true;
		}
		if (noPapel && e.isSelection() && comAMao()) {
			papel.soltar(zoom.vezes(), escala());
			return true;
		}
		if (noPapel && e.isSelection()) {
			if (toque.enter()) {
				mira = noTeclado = true;
				if (escolha == null)
					clicar(cx(), cy(), MIRA);
			}
			return true;
		}
		if (e.key() == GLFW.GLFW_KEY_EQUAL || e.key() == GLFW.GLFW_KEY_KP_ADD) {
			aproximar(1, cx(), cy());
			return true;
		}
		if (e.key() == GLFW.GLFW_KEY_MINUS || e.key() == GLFW.GLFW_KEY_KP_SUBTRACT) {
			aproximar(-1, cx(), cy());
			return true;
		}
		return super.keyPressed(e);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(anterior);
	}

	// ------------------------------------------------------------------ para o teste automático

	public List<Alvo> alvos() {
		return alvos;
	}

	public @Nullable PapelNoMapa testePapel() {
		return papel;
	}

	public Zoom zoom() {
		return zoom;
	}

	/** O bloco que está no meio do papel, sem a altura. */
	public List<Integer> meio() {
		return List.of(Mth.floor(meioX), Mth.floor(meioZ));
	}

	/** Onde este ponto do mundo está na tela agora, em pontos. */
	public double[] naTela(double x, double z) {
		return naTela(vista().ponto(x, z));
	}

	public double[] naTela(Ponto p) {
		return new double[] { cx() + (double) p.x() / escala(), cy() + (double) p.y() / escala() };
	}
}
