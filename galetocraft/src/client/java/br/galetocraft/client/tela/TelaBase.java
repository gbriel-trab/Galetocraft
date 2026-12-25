package br.galetocraft.client.tela;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import br.galetocraft.texto.Textos;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.GaloRenderer;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.entidade.GaloEntity;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Base das telas do Galetocraft: painel, cores e o modelo 3D de um galeto desenhado na tela. */
public abstract class TelaBase extends Screen {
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

	/** Um modelo por espécie, criado só para desenhar (não existe no mundo). */
	private static final Map<String, LivingEntity> MODELOS = new HashMap<>();

	/** Uma tecla que abre uma tela do mod: {@code dela} diz se a tela aberta é a dessa tecla. */
	private record Atalho(KeyMapping tecla, Predicate<TelaBase> dela, Supplier<Screen> abre) {}

	/** As teclas que abrem telas. Numa tela aberta por uma delas, a mesma tecla fecha e as outras trocam de tela. */
	private static final List<Atalho> ATALHOS = List.of(
			new Atalho(GaletocraftClient.TECLA_EQUIPE, t -> t instanceof TelaEquipe || t instanceof TelaPlantel, TelaEquipe::new),
			new Atalho(GaletocraftClient.TECLA_GALETARIO, t -> t instanceof TelaGaletario || t instanceof TelaDoLivro, TelaGaletario::new),
			new Atalho(Mapa.TECLA_MAPA, t -> t instanceof TelaMapa, TelaMapa::new));

	/** O que se clica e se alcança pelo teclado nesta tela (vazio nas telas que ainda cuidam disso sozinhas). */
	final Areas toque = new Areas();
	/** A lista que rola nesta tela, se houver. */
	final Rolagem rolagem = new Rolagem();

	/** O atalho desta tela ou o da tela de onde ela saiu. Sem nenhum (uma conversa, a Rinha), as teclas não mexem nela. */
	private final @Nullable Atalho atalho;

	protected TelaBase(Component titulo) {
		super(titulo);
		atalho = ATALHOS.stream().filter(a -> a.dela.test(this)).findFirst()
				.orElse(!(this instanceof TelaRinha) && Minecraft.getInstance().screen instanceof TelaBase deOnde ? deOnde.atalho : null);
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

	/** Um botão de madeira com o texto no meio. Apagado, ele aparece e não se toca. Devolve se está aceso. */
	final boolean botao(GuiGraphics g, String nome, int x, int y, int w, int h, String txt, boolean ativo, int mx, int my, Runnable acao) {
		final boolean aceso = ativo && toque.por(nome, x, y, w, h, mx, my, acao);
		Terreiro.botao(g, font, x, y, w, h, txt, aceso, ativo);
		return aceso;
	}

	/** Para o teste automático: o meio de uma área de {@link #toque} pelo nome, ou null. */
	public double[] testeToque(String nome) {
		return toque.meio(nome);
	}

	/** Para o teste automático: tudo o que se toca agora, cada coisa com {x, y, largura, altura}. */
	public Map<String, int[]> testeToques() {
		return toque.todas();
	}

	/** Para o teste automático: quem o teclado escolheu, ou "". */
	public String testeTeclado() {
		return toque.escolhida();
	}

	/** Para o teste automático: o teclado vai direto para esta coisa. */
	public void testeIr(String nome) {
		toque.escolher(nome);
	}

	/** Para o teste automático: onde está a dica, com a moldura {x, y, largura, altura}, ou null. */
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
			Minecraft.getInstance().setScreen(qual == atalho ? null : qual.abre.get());
		return qual != null;
	}

	/**
	 * Em janela de 16:10 ou quase quadrada, o Minecraft aumenta a interface até sobrar menos do que as telas do mod pedem, e
	 * as mais largas saíam cortadas dos lados. Enquanto uma delas está aberta a interface diminui até caber; ao fechar, volta.
	 */
	private void caberNaJanela() {
		final Window janela = minecraft.getWindow();
		int escala = escalaDoJogador();
		while (escala > 1 && (Math.ceilDiv(janela.getWidth(), escala) < CABE_L || Math.ceilDiv(janela.getHeight(), escala) < CABE_A))
			escala--;
		janela.setGuiScale(escala);
	}

	private int escalaDoJogador() {
		return minecraft.getWindow().calculateScale(minecraft.options.guiScale().get(), minecraft.isEnforceUnicode());
	}

	@Override
	public void added() {
		super.added();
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
		minecraft.getWindow().setGuiScale(escalaDoJogador());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Fatos curtos numa linha só: "Fogo · Mágico · poder 40 · 20 Fôl" (os vazios ficam de fora). */
	static String fatos(String... fatos) {
		return Arrays.stream(fatos).filter(f -> !f.isEmpty()).collect(Collectors.joining(" · "));
	}

	/** "poder 40", ou "" para golpe que não causa dano. */
	static String poder(Integer poder) {
		return poder == null || poder <= 0 ? "" : Textos.s("tela.poder", poder);
	}

	/** "25 Fôl", ou {@code gratis} para golpe que não custa fôlego. */
	static String custo(Integer folego, String gratis) {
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
		g.fill(x, y, x + (int) Math.round(w * Math.max(0, Math.min(1, fracao))), y + h, cor);
	}

	/** Modelo do galeto da espécie, centrado na caixa e olhando para o mouse. */
	static void modelo(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
		modelo(g, especie, x1, y1, x2, y2, mouseX, mouseY, 0.82f);
	}

	/** Igual, escolhendo quanto da altura da caixa o galeto ocupa. */
	static void modelo(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY, float ocupacao) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null || !cabe(x1, y1, x2, y2))
			return;
		andarRelogio(e);
		final float altura = Math.max(1.0f, e.getBbHeight());
		final int escala = (int) Math.max(8, (y2 - y1) * ocupacao / altura);
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, escala, 0.0625f, mouseX, mouseY, e);
	}

	/**
	 * Modelo do galeto com giro livre (arrastar no Galetário): {@code giro} gira em torno do eixo vertical (0 = de
	 * frente) e {@code inclinacao} inclina para cima/baixo, em graus. Mesmo desenho do inventário, sem seguir o mouse.
	 */
	static void modeloGirado(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, float giro, float inclinacao, float ocupacao) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null)
			return;
		final LivingEntityRenderState estado = estado(e, giro);
		estado.yRot = estado.xRot = 0;
		final int escala = (int) Math.max(8, (y2 - y1) * ocupacao / Math.max(1.0f, e.getBbHeight()));
		desenhar(g, estado, escala, new Vector3f(0, estado.boundingBoxHeight / 2.0f + 0.0625f, 0), inclinacao, x1, y1, x2, y2);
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
		g.submitEntityRenderState(estado, escala, centro, new Quaternionf().rotateZ((float) Math.PI).mul(camera), camera, x1, y1, x2, y2);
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
}
