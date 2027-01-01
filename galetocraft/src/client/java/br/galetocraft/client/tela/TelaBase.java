package br.galetocraft.client.tela;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import br.galetocraft.texto.Textos;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.GaloRenderer;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.PovoEntity;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Base das telas do Galetocraft: painel, cores e o modelo 3D de um galeto desenhado na tela. */
public abstract class TelaBase extends Screen implements TelaDaCasa {
	/** Para as provas: os textos que não couberam no botão deles desde o começo do jogo. */
	public static final java.util.Set<String> TESTE_APERTADOS = new java.util.TreeSet<>();
	// paleta "Terreiro" (a mesma da Rinha): madeira, creme, dourado do bico e vermelho da crista
	static final int COR_FUNDO = 0xEE2B1B13;
	static final int COR_BORDA = 0xFFFFC23D;      // dourado do bico
	static final int COR_BORDA_FRACA = 0xFF6A4A2A;
	static final int COR_CARTAO_SOBRE = 0xFF563721;
	static final int BRANCO = 0xFFFFF4E0, CINZA = 0xFFDCC3A0, CINZA_ESCURO = 0xFF85705C, OURO = 0xFFFFC23D;

	/** A barra de atributo cheia, em toda tela que tem uma: perto do maior que um galeto alcança no nível 100. */
	static final double ATRIBUTO_CHEIO = 300;

	/** O tamanho da janela, em pontos da interface, em que toda tela do mod cabe. */
	private static final int CABE_L = 427, CABE_A = 240;

	/** O nome, entre as coisas que se tocam, do botão de sair do canto; e a largura de janela em que ele traz o nome escrito. */
	public static final String SAIR = "sair_da_pagina";
	private static final int COM_NOME = 480;

	/** Um modelo por espécie, criado só para desenhar (não existe no mundo). */
	private static final Map<String, LivingEntity> MODELOS = new HashMap<>();

	/** Uma tecla que abre uma tela do mod: {@code dela} diz se a tela aberta é a dessa tecla. */
	private record Atalho(KeyMapping tecla, Predicate<TelaBase> dela, Supplier<Screen> abre) {}

	/** As teclas que abrem telas. Numa tela aberta por uma delas, a mesma tecla fecha e as outras trocam de tela. */
	private static final List<Atalho> ATALHOS = List.of(
			new Atalho(GaletocraftClient.TECLA_EQUIPE, t -> t instanceof TelaEquipe || t instanceof TelaCaixa, TelaEquipe::new),
			new Atalho(GaletocraftClient.TECLA_GALETARIO, t -> t instanceof TelaGaletario || t instanceof TelaDoLivro, TelaGaletario::new),
			new Atalho(Mapa.TECLA_MAPA, t -> t instanceof TelaMapa, TelaMapa::new),
			new Atalho(GuiaNaTela.TECLA, t -> false, () -> new TelaGaletario(0)));

	/** O que se clica e se alcança pelo teclado nesta tela (vazio nas telas que ainda cuidam disso sozinhas). */
	final Areas toque = new Areas(this::pagina);
	/** A lista que rola nesta tela, se houver. */
	final Rolagem rolagem = new Rolagem();

	/** O atalho desta tela ou o da tela de onde ela saiu. Sem nenhum (uma conversa, a Rinha), as teclas não mexem nela. */
	private final @Nullable Atalho atalho;
	/** A página anterior: a tela em que se clicou para abrir esta. Null = ela abriu no mundo, e sair dela é voltar ao jogo. */
	private final @Nullable Screen anterior;
	/** Onde o mouse está neste desenho. */
	private int ratoX, ratoY;
	/** Quando esta tela apareceu, e de que lado ela vem: do mundo sobe; de outra página entra pela direita, e quem volta, pela esquerda. */
	private long apareceu;
	private int vemDe;
	/** A página que acabou de fechar para voltar à anterior. */
	private static @Nullable Screen voltandoPara;
	/** O quanto o desenho desta tela está fora do lugar agora: o galeto em 3D não segue o desenho sozinho. */
	private static int desvioX, desvioY;

	protected TelaBase(Component titulo) {
		super(titulo);
		atalho = ATALHOS.stream().filter(a -> a.dela.test(this)).findFirst()
				.orElse(!(this instanceof TelaRinha) && Minecraft.getInstance().screen instanceof TelaBase deOnde ? deOnde.atalho : null);
		anterior = Areas.agindo() ? semRepetir(Minecraft.getInstance().screen) : null;
	}

	/** Se já se passou por uma página igual a esta para chegar aqui, volta-se à que veio antes dela: assim ninguém anda em círculos. */
	private @Nullable Screen semRepetir(@Nullable Screen aberta) {
		for (Screen s = aberta; s instanceof TelaBase t; s = t.anterior)
			if (t.getClass() == getClass())
				return t.anterior;
		return aberta;
	}

	/** Sair daqui, com o Esc ou com o botão do canto, é voltar à página anterior; sem nenhuma, ao jogo. */
	@Override
	public void onClose() {
		voltandoPara = anterior;
		Minecraft.getInstance().setScreen(anterior);
	}

	/** Esta tela desliza ao aparecer? As que se desenham em cima do mundo ficam no lugar. */
	boolean desliza() {
		return true;
	}

	/** De 0 a 1: quanto desta tela já chegou. */
	private float chegada() {
		return !Movimento.ligado() ? 1 : Movimento.macio((Util.getMillis() - apareceu) / (float) (vemDe == 0 ? Movimento.TELA : Movimento.PAGINA));
	}

	/** Chamadas pelo jogo antes e depois do desenho inteiro desta tela (ScreenMixin). */
	public final void chegando(GuiGraphics g) {
		final float falta = desliza() ? 1 - chegada() : 0;
		desvioX = Math.round(falta * 14 * vemDe);
		desvioY = vemDe == 0 ? Math.round(falta * 12) : 0;
		g.pose().pushMatrix();
		g.pose().translate(desvioX, desvioY);
	}

	public final void chegou(GuiGraphics g) {
		g.pose().popMatrix();
		desvioX = desvioY = 0;
	}

	/** O mundo fica macio e escuro atrás da tela, com a luz no meio dela; umas penas caem devagar. */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		if (minecraft.level == null) {
			super.renderBackground(g, mx, my, tick);
			return;
		}
		renderBlurredBackground(g);
		penumbra(g, width, height, vemDe == 0 ? chegada() : 1);
		minecraft.gui.renderDeferredSubtitles();
	}

	/** O escuro quente em volta da tela e as penas que caem nele; as telas de baú usam o mesmo. */
	static void penumbra(GuiGraphics g, int width, int height, float luz) {
		g.fill(0, 0, width, height, (int) (0x58 * luz) << 24 | 0x1A0E06);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.peca("vinheta"), 0, 0, width, height, luz);
		Movimento.penas(g, width, height, luz);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		ratoX = mouseX;
		ratoY = mouseY;
		super.render(g, mouseX, mouseY, tick);
	}

	/** Está aberta uma página de dentro desta tela? Então sair é voltar a ela, mesmo que a tela tenha aberto no mundo. */
	boolean dentro() {
		return false;
	}

	private void pagina(GuiGraphics g) {
		if (shouldCloseOnEsc())
			sair(g, font, toque, width, anterior != null || dentro(), toque.ponteiroX(ratoX), toque.ponteiroY(ratoY), this::onClose);
	}

	/** O botão de sair, sempre no mesmo canto da janela: a seta dourada leva à página anterior; o xis vermelho fecha. */
	static void sair(GuiGraphics g, Font font, Areas toque, int janela, boolean volta, int mx, int my, Runnable acao) {
		final String txt = Textos.s(volta ? "tela.pagina.voltar" : "tela.pagina.fechar");
		final boolean escrito = janela >= COM_NOME;
		final int w = escrito ? font.width(txt) + 26 : 20;
		final boolean s = toque.por(SAIR, 3, 3, w, 20, mx, my, acao);
		Terreiro.placa(g, 3, 3, w, 20, s, true);
		Acoes.desenho(g, volta ? "voltar" : "fechar", 5, 5, -1);
		if (escrito)
			g.drawString(font, txt, 24, 9, s ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
		else if (s)
			Terreiro.dica(g, font, List.of(Component.literal(txt).getVisualOrderText()), mx, my);
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		// quem está escrevendo (busca, apelido) escreve: a letra não fecha a tela. O Tab e as setas de subir e descer saem da caixa
		if (getFocused() instanceof EditBox caixa && caixa.canConsumeInput()) {
			if (!evento.isCycleFocus() && !evento.isUp() && !evento.isDown())
				return super.keyPressed(evento);
			setFocused(null);
			toque.daqui(caixa.getX(), caixa.getY());
		}
		return atalho(t -> t.matches(evento)) || toque.tecla(evento) || rolagem.tecla(evento) || super.keyPressed(evento);
	}

	/** O Minecraft poria o cursor na primeira caixa de uma tela aberta pelo teclado, e as setas ficariam presas nela. A que já abre para escrever pede. */
	@Override
	protected void setInitialFocus() {}

	/** O que a tela quer que se faça nela é verde, um por tela; o que apaga ou desiste é vermelho; o resto é madeira. */
	private static final Set<String> VERDES = Set.of("lutar", "aceitar", "vou", "pronto", "confirmar", "guardar", "treinar", "partir", "encaixar", "entregar", "correr", "subir",
			"abrir", "botar", "cantar", "fechar", "bater", "trocar", "adiantar", "levar0", "levar1", "levar2"), VERMELHOS = Set.of("apagar", "largar", "desistir", "desfazer", "desmanchar");

	/** A cor do botão, pelo nome dele. */
	static Terreiro.Tom tom(String nome) {
		return VERDES.contains(nome) ? Terreiro.Tom.VERDE : VERMELHOS.contains(nome) ? Terreiro.Tom.VERMELHO : Terreiro.Tom.MADEIRA;
	}

	/** Um botão de madeira com o texto no meio. Apagado, ele aparece e não se toca. Devolve se está aceso. */
	final boolean botao(GuiGraphics g, String nome, int x, int y, int w, int h, String txt, boolean ativo, int mx, int my, Runnable acao) {
		final boolean aceso = ativo && toque.por(nome, x, y, w, h, mx, my, acao);
		Terreiro.botao(g, font, x, y, w, h, txt, aceso, ativo, tom(nome));
		return aceso;
	}

	@Override
	public double[] testeToque(String nome) {
		return toque.meio(nome);
	}

	@Override
	public Map<String, int[]> testeToques() {
		return toque.todas();
	}

	@Override
	public String testeTeclado() {
		return toque.escolhida();
	}

	@Override
	public void testeIr(String nome) {
		toque.escolher(nome);
	}

	@Override
	public int @Nullable [] testeDica() {
		return Terreiro.ondeADica;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		// o clique na caixa de escrever é dela: o cursor vai para onde se clicou
		final boolean caixa = getChildAt(evento.x(), evento.y()).isPresent();
		return atalho(t -> t.matchesMouse(evento)) || !caixa && toque.clicar(evento.x(), evento.y(), evento.button()) || super.mouseClicked(evento, duplo);
	}

	@Override
	public void mouseMoved(double mx, double my) {
		toque.mouse();
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		return toque.arrastar(evento.x(), evento.y()) || super.mouseDragged(evento, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		toque.soltar();
		return super.mouseReleased(evento);
	}

	@Override
	public boolean keyReleased(KeyEvent evento) {
		if (evento.isSelection())
			toque.soltar();
		return super.keyReleased(evento);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		return rolagem.roda(dy) || super.mouseScrolled(mx, my, dx, dy);
	}

	private boolean atalho(Predicate<KeyMapping> apertada) {
		final Atalho qual = atalho == null ? null : ATALHOS.stream().filter(a -> apertada.test(a.tecla)).findFirst().orElse(null);
		if (qual != null)
			Areas.agir(() -> Minecraft.getInstance().setScreen(qual == atalho ? null : qual.abre.get()));
		return qual != null;
	}

	/**
	 * Em janela de 16:10 ou quase quadrada, o Minecraft aumenta a interface até sobrar menos do que as telas do mod pedem, e
	 * as mais largas saíam cortadas dos lados. Enquanto uma delas está aberta a interface diminui até caber; ao fechar, volta.
	 */
	static void caberNaJanela() {
		final Window janela = Minecraft.getInstance().getWindow();
		int escala = escalaDoJogador();
		while (escala > 1 && (Math.ceilDiv(janela.getWidth(), escala) < CABE_L || Math.ceilDiv(janela.getHeight(), escala) < CABE_A))
			escala--;
		janela.setGuiScale(escala);
	}

	private static int escalaDoJogador() {
		final Minecraft mc = Minecraft.getInstance();
		return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
	}

	/** A tela fechou: a interface volta ao tamanho que o jogador escolheu. */
	static void largarAJanela() {
		Minecraft.getInstance().getWindow().setGuiScale(escalaDoJogador());
	}

	@Override
	public void added() {
		super.added();
		apareceu = Util.getMillis();
		vemDe = voltandoPara == this ? -1 : anterior != null ? 1 : 0;
		voltandoPara = null;
		Movimento.limpar();
		caberNaJanela();
		toque.soltar();
		Terreiro.linha = null;
	}

	@Override
	public void resize(int largura, int altura) {
		caberNaJanela();
		super.resize(minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
	}

	@Override
	public void removed() {
		super.removed();
		largarAJanela();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Fatos curtos numa linha só: "Fogo · Mágico · poder 40 · 20 Fôl" (os vazios ficam de fora). */
	static String fatos(String... fatos) {
		return Arrays.stream(fatos).filter(f -> !f.isEmpty()).collect(Collectors.joining(" · "));
	}

	/** "poder 40" ou, no jeito simples, "golpe leve"; "" para golpe que não causa dano. */
	static String poder(String golpe, Integer poder) {
		if (Simples.ligado())
			return Simples.forca(golpe, poder);
		return poder == null || poder <= 0 ? "" : Textos.s("tela.poder", poder);
	}

	/** "25 Fôl" ou, no jeito simples, "gasta 3 de fôlego"; {@code gratis} para golpe que não custa fôlego. */
	static String custo(Integer folego, String gratis) {
		if (Simples.ligado() && folego != null && folego > 0)
			return Textos.s("simples.gasta", Simples.tracos(folego));
		return folego == null || folego == 0 ? gratis : Textos.s("tela.folego", folego);
	}

	static void painel(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x + 1, y + 2, x + w + 1, y + h + 2, 0x70000000);
		g.fill(x, y, x + w, y + h, COR_FUNDO);
		g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x30FFE8C8);
		g.renderOutline(x, y, w, h, COR_BORDA);
		g.renderOutline(x + 2, y + 2, w - 4, h - 4, COR_BORDA_FRACA);
	}

	static void barra(GuiGraphics g, int x, int y, int w, int h, double fracao, int cor) {
		g.fill(x, y, x + w, y + h, 0xFF1A100A);
		final int l = Math.round(w * Movimento.barra(x, y, w, h, fracao));
		if (l <= 0)
			return;
		g.fill(x, y, x + l, y + h, cor);
		if (h >= 3) { // a luz em cima e a sombra no pé, como um canudo
			g.fill(x, y, x + l, y + 1, 0x60FFFFFF);
			g.fill(x, y + h - 1, x + l, y + h, 0x40000000);
		}
	}

	/** Modelo do galeto da espécie, centrado na caixa e olhando para o mouse. */
	static void modelo(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
		modelo(g, especie, x1, y1, x2, y2, mouseX, mouseY, 0.82f);
	}

	/** O que o próximo modelo desenhado leva no corpo; vale para um desenho só. */
	private static @Nullable ItemDeRinha veste;

	static void vestindo(@Nullable ItemDeRinha oque) {
		veste = oque;
	}

	private static void vestir(LivingEntity e) {
		if (e instanceof GaloEntity g && g.vestindo() != veste)
			g.vestir(veste);
		veste = null;
	}

	/** Igual, escolhendo quanto da altura da caixa o galeto ocupa. */
	static void modelo(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY, float ocupacao) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null || !cabe(x1, y1, x2, y2))
			return;
		vestir(e);
		final float giro = 20 * (float) Math.atan(((x1 + x2) / 2.0f - mouseX) / 40), inclinacao = 20 * (float) Math.atan(((y1 + y2) / 2.0f - mouseY) / 40);
		final LivingEntityRenderState estado = estado(e, giro);
		estado.yRot = giro;
		estado.xRot = -inclinacao;
		inteiro(g, e, estado, ocupacao, inclinacao, x1, y1, x2, y2);
	}

	/** O galeto inteiro no meio da caixa, com {@code ocupacao} da altura dela. */
	private static void inteiro(GuiGraphics g, LivingEntity e, LivingEntityRenderState estado, float ocupacao, float inclinacao, int x1, int y1, int x2, int y2) {
		final float alto = alto(e), meio = alto > 1 ? alto / 2 : estado.boundingBoxHeight / 2;
		// sem tamanho mínimo: no quadro baixo da página da espécie, o Nidhárok (6 blocos) fica com menos de 6 pontos por bloco
		desenhar(g, estado, (y2 - y1) * ocupacao / alto, new Vector3f(0, meio + 0.0625f, 0), inclinacao, x1, y1, x2, y2);
	}

	/** A altura que tem de caber na caixa: a do desenho, que em quem tem a asa erguida passa da do corpo. */
	private static float alto(LivingEntity e) {
		return Math.max(1.0f, e instanceof GaloEntity g ? g.alturaDoDesenho() : e.getBbHeight());
	}

	/**
	 * Modelo do galeto com giro livre (arrastar no Galetário): {@code giro} gira em torno do eixo vertical (0 = de
	 * frente) e {@code inclinacao} inclina para cima/baixo, em graus. Mesmo desenho do inventário, sem seguir o mouse.
	 */
	static void modeloGirado(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, float giro, float inclinacao, float ocupacao) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null)
			return;
		vestir(e);
		final LivingEntityRenderState estado = estado(e, giro);
		estado.yRot = estado.xRot = 0;
		inteiro(g, e, estado, ocupacao, inclinacao, x1, y1, x2, y2);
	}

	/** Retrato (busto) do galeto: o rosto da espécie no meio da caixa, cortado por ela, olhando para o mouse. */
	static void retrato(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie + ".retrato", chave -> criarModelo(especie));
		if (e == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e) instanceof GaloRenderer<?> desenho))
			return;
		// ciscando ou descendo da nuvem, o rosto sairia do quadro
		if (e instanceof GaloEntity galo)
			galo.soDesenho = true;
		final float giro = 20 * (float) Math.atan(((x1 + x2) / 2.0f - mouseX) / 40), inclinacao = 20 * (float) Math.atan(((y1 + y2) / 2.0f - mouseY) / 40);
		final LivingEntityRenderState estado = estado(e, giro);
		estado.yRot = giro;
		estado.xRot = -inclinacao;
		final GaloRenderer.Rosto rosto = desenho.rosto(estado);
		// um pouco acima do meio: no pé do retrato mora o nível
		final Vector3f centro = new Vector3f(0, rosto.alto() - 0.08f * rosto.quadro(), -rosto.frente()).rotateY(-giro * Mth.DEG_TO_RAD).rotateX(inclinacao * Mth.DEG_TO_RAD);
		desenhar(g, estado, (y2 - y1) / rosto.quadro(), new Vector3f(centro.x, centro.y, 0), inclinacao, x1, y1, x2, y2);
	}

	/** Para os testes: o retrato de uma espécie olhando para a esquerda, como no anúncio da Rinha. */
	public static void testeRetrato(GuiGraphics g, String especie, int x, int y, int lado) {
		retrato(g, especie, x, y, x + lado, y + lado, -400, y + 8);
	}

	/** O galeto pronto para a tela, como no inventário: claro, sem sombra e com o corpo girado {@code giro} graus (0 = de frente). */
	private static LivingEntityRenderState estado(LivingEntity e, float giro) {
		andarRelogio(e);
		final LivingEntityRenderState estado = (LivingEntityRenderState) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e).createRenderState(e, 1.0f);
		estado.lightCoords = 15728880;
		estado.shadowPieces.clear();
		estado.outlineColor = 0;
		estado.bodyRot = 180.0f + giro;
		estado.boundingBoxWidth /= estado.scale;
		estado.boundingBoxHeight /= estado.scale;
		estado.scale = 1.0f;
		return estado;
	}

	/** Numa janela minúscula não sobra lugar para o retrato, e o Minecraft fecha o jogo com uma caixa pelo avesso. */
	static boolean cabe(int x1, int y1, int x2, int y2) {
		return x2 > x1 && y2 > y1;
	}

	/** {@code centro} (em blocos, a partir dos pés) fica no meio da caixa. */
	private static void desenhar(GuiGraphics g, LivingEntityRenderState estado, float escala, Vector3f centro, float inclinacao, int x1, int y1, int x2, int y2) {
		if (!cabe(x1, y1, x2, y2))
			return;
		final Quaternionf camera = new Quaternionf().rotateX(inclinacao * Mth.DEG_TO_RAD);
		vivo(g, estado, escala, centro, new Quaternionf().rotateZ((float) Math.PI).mul(camera), camera, x1, y1, x2, y2);
	}

	/** Alguém em 3D na tela, no lugar em que o desenho dela está agora: enquanto a página desliza, ele desliza junto. */
	static void vivo(GuiGraphics g, EntityRenderState estado, float escala, Vector3f centro, Quaternionf pose, Quaternionf camera, int x1, int y1, int x2, int y2) {
		g.submitEntityRenderState(estado, escala, centro, pose, camera, x1 + desvioX, y1 + desvioY, x2 + desvioX, y2 + desvioY);
	}

	/**
	 * O galeto das telas não vive no mundo: o relógio dele (tickCount) ficava parado e a animação nunca saía da
	 * transição de 5 ticks para o idle. Os modelos novos são feitos ABERTOS (asas e braços em T, Estudo 6) e quem fecha
	 * é o idle; com o relógio parado, as telas mostravam o Cocórak de asas abertas. Agora ele anda com o relógio do
	 * mundo e as telas mostram a pose do jogo (respirando).
	 */
	private static void andarRelogio(LivingEntity e) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level != null)
			e.tickCount = (int) (mc.level.getGameTime() & 0x3FFFFFFF);
	}

	private static LivingEntity criarModelo(String especie) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null)
			return null;
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(GaletocraftMod.id(especie)))
			return null;
		final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie));
		final Entity e = tipo == null ? null : tipo.create(mc.level, EntitySpawnReason.LOAD);
		return e instanceof LivingEntity vivo ? vivo : null;
	}

	/** Esquece os modelos quando o mundo muda. */
	public static void limparModelos() {
		MODELOS.clear();
	}

	/** Lado da textura dos ícones (ferramentas/gerar_icones.py). */
	private static final int ICONE_TEXTURA = 128;
	/** Se a espécie tem ícone oficial (textures/gui/icone/&lt;id&gt;.png), guardado por espécie. */
	private static final Map<String, Boolean> TEM_ICONE = new HashMap<>();

	static Identifier iconeId(String especie) {
		return GaletocraftMod.id("textures/gui/icone/" + especie + ".png");
	}

	/** A espécie tem ícone oficial? (as artes 2D do dono que representam cada galeto, como os ícones do Pokémon). */
	static boolean temIcone(String especie) {
		return TEM_ICONE.computeIfAbsent(especie,
				e -> Minecraft.getInstance().getResourceManager().getResource(iconeId(e)).isPresent());
	}

	/**
	 * Desenha o ícone oficial do galeto num quadrado de {@code lado}. Devolve false (sem desenhar nada) se a
	 * espécie ainda não tem ícone, para a tela usar o modelo 3D no lugar.
	 */
	static boolean icone(GuiGraphics g, String especie, int x, int y, int lado) {
		if (!temIcone(especie))
			return false;
		g.blit(RenderPipelines.GUI_TEXTURED, iconeId(especie), x, y, 0, 0, lado, lado, ICONE_TEXTURA, ICONE_TEXTURA,
				ICONE_TEXTURA, ICONE_TEXTURA);
		return true;
	}

	/** A textura quadrada da {@link #figura}, para quem desenha fora das telas. */
	public static Identifier figuraId(String especie) {
		return temIcone(especie) ? iconeId(especie) : GaletocraftMod.id("textures/gui/retrato/" + especie + ".png");
	}

	/**
	 * A figura do galeto, que toda espécie tem: a arte oficial ou, enquanto ela não chega, o retrato tirado do modelo
	 * (ferramentas/gerar_retratos.py). {@code cor} tinge e apaga: 0xFFFFFFFF = como ela é.
	 */
	static void figura(GuiGraphics g, String especie, int x, int y, int lado, int cor) {
		g.blit(RenderPipelines.GUI_TEXTURED, figuraId(especie),
				x, y, 0, 0, lado, lado, ICONE_TEXTURA, ICONE_TEXTURA, ICONE_TEXTURA, ICONE_TEXTURA, cor);
	}

	/** Alguém das vilas, do chapéu à cintura, olhando para o mouse. */
	final void gente(GuiGraphics g, @Nullable PovoEntity quem, int x, int y, int l, int a, float escala, int mx, int my, float tick) {
		if (quem == null || !(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof PovoRenderer.Estado e))
			return;
		final float lado = (float) Math.atan((x + l / 2f - mx) / 60f), altura = (float) Math.atan((y + 40 - my) / 60f);
		e.paraRetrato();
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14 - (Aprendizes.ehAprendiz(e.quem) && e.quem.endsWith("_0") ? 18 : 0); // o chapéu emprestado tapa os olhos de quem não levanta a cabeça
		// o topo do chapéu fica a uns pixels da moldura, para qualquer altura de pessoa
		final float meio = e.alto - (a / 2f - 6) / escala;
		vivo(g, e, escala, new Vector3f(0, meio, 0), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x, y, x + l, y + a);
	}

	static final int PRESENTE_L = 110, PRESENTE_A = 136;

	/**
	 * Um presente entre alguns: a coisa grande, quantas são, o nome e o botão de levar. Devolve se o ponteiro está nele.
	 *
	 * @param coisa vazia = quem chama desenha a figura
	 */
	final boolean presente(GuiGraphics g, int i, ItemStack coisa, Component nome, int x, int y, int mx, int my, Runnable levar) {
		final boolean sobre = toque.ler("coisa" + i, x, y, PRESENTE_L, PRESENTE_A - 26, mx, my);
		g.fill(x, y, x + PRESENTE_L, y + PRESENTE_A, sobre ? 0x80563721 : 0x66140A04);
		g.renderOutline(x, y, PRESENTE_L, PRESENTE_A, sobre ? Terreiro.DOURADO : COR_BORDA_FRACA);
		if (!coisa.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(x + PRESENTE_L / 2f - 28, y + 10 + (sobre ? Mth.sin(System.currentTimeMillis() % 6283 / 200f) : 0));
			g.pose().scale(3.5f, 3.5f);
			g.renderItem(coisa, 0, 0);
			g.pose().popMatrix();
			g.drawString(font, "× " + coisa.getCount(), x + PRESENTE_L - 8 - font.width("× " + coisa.getCount()), y + 62, Terreiro.DOURADO, true);
		}
		int ly = y + 78;
		for (FormattedCharSequence l : font.split(nome, PRESENTE_L - 10).stream().limit(2).toList()) {
			g.drawString(font, l, x + (PRESENTE_L - font.width(l)) / 2, ly, Terreiro.TEXTO, true);
			ly += 10;
		}
		botao(g, "levar" + i, x + 6, y + PRESENTE_A - 24, PRESENTE_L - 12, 18, Textos.s("velho.tela.levar"), true, mx, my, levar);
		return sobre;
	}
}
