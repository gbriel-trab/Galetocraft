package br.galetocraft.client.tela;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import br.galetocraft.texto.Textos;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.GaletocraftClient;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Base das telas do Galetocraft: painel, cores e o modelo 3D de um galeto desenhado na tela. */
public abstract class TelaBase extends Screen {
	// paleta "Terreiro" (a mesma da Rinha): madeira, creme, dourado do bico e vermelho da crista
	static final int COR_FUNDO = 0xEE2B1B13;
	static final int COR_BORDA = 0xFFFFC23D;      // dourado do bico
	static final int COR_BORDA_FRACA = 0xFF6A4A2A;
	static final int COR_CARTAO_SOBRE = 0xFF563721;
	static final int BRANCO = 0xFFFFF4E0, CINZA = 0xFFDCC3A0, CINZA_ESCURO = 0xFF85705C, OURO = 0xFFFFC23D;

	/** O tamanho da janela, em pontos da interface, em que toda tela do mod cabe. */
	private static final int CABE_L = 427, CABE_A = 240;

	/** Um modelo por espécie, criado só para desenhar (não existe no mundo). */
	private static final Map<String, LivingEntity> MODELOS = new HashMap<>();

	/** O que se clica e se alcança pelo teclado nesta tela (vazio nas telas que ainda cuidam disso sozinhas). */
	final Areas toque = new Areas();

	/** Aberta pela tecla do Bando ou do Galetário, ou saída de uma tela que foi: as mesmas teclas fecham. */
	private final boolean fechaComTecla;

	protected TelaBase(Component titulo) {
		super(titulo);
		fechaComTecla = this instanceof TelaEquipe || this instanceof TelaPlantel || this instanceof TelaGaletario
				|| !(this instanceof TelaRinha) && Minecraft.getInstance().screen instanceof TelaBase deOnde && deOnde.fechaComTecla;
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		// quem está escrevendo (busca, apelido) escreve: a letra não fecha a tela
		final boolean escrevendo = getFocused() instanceof EditBox caixa && caixa.canConsumeInput();
		return !escrevendo && fechar(GaletocraftClient.TECLA_EQUIPE.matches(evento) || GaletocraftClient.TECLA_GALETARIO.matches(evento))
				|| !escrevendo && toque.tecla(evento) || super.keyPressed(evento);
	}

	/** Para o teste automático: o meio de uma área de {@link #toque} pelo nome, ou null. */
	public double[] testeToque(String nome) {
		return toque.meio(nome);
	}

	/** Para o teste automático: quem o teclado escolheu, ou "". */
	public String testeTeclado() {
		return toque.escolhida();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		return fechar(GaletocraftClient.TECLA_EQUIPE.matchesMouse(evento) || GaletocraftClient.TECLA_GALETARIO.matchesMouse(evento))
				|| toque.clicar(evento.x(), evento.y()) || super.mouseClicked(evento, duplo);
	}

	private boolean fechar(boolean comATecla) {
		if (comATecla && fechaComTecla)
			Minecraft.getInstance().setScreen(null);
		return comATecla && fechaComTecla;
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
		if (e == null)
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
		andarRelogio(e);
		final float altura = Math.max(1.0f, e.getBbHeight());
		final int escala = (int) Math.max(8, (y2 - y1) * ocupacao / altura);
		final org.joml.Quaternionf camera = new org.joml.Quaternionf().rotateX(inclinacao * net.minecraft.util.Mth.DEG_TO_RAD);
		final org.joml.Quaternionf pose = new org.joml.Quaternionf().rotateZ((float) Math.PI).mul(camera);
		final net.minecraft.client.renderer.entity.state.EntityRenderState estado =
				Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e).createRenderState(e, 1.0f);
		estado.lightCoords = 15728880;
		estado.shadowPieces.clear();
		estado.outlineColor = 0;
		if (estado instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState vivo) {
			vivo.bodyRot = 180.0f + giro;
			vivo.yRot = 0;
			vivo.xRot = 0;
			vivo.boundingBoxWidth /= vivo.scale;
			vivo.boundingBoxHeight /= vivo.scale;
			vivo.scale = 1.0f;
		}
		final org.joml.Vector3f deslocamento = new org.joml.Vector3f(0, estado.boundingBoxHeight / 2.0f + 0.0625f, 0);
		g.submitEntityRenderState(estado, escala, deslocamento, pose, camera, x1, y1, x2, y2);
	}

	/** Ajuste do retrato: ampliação (alturas de caixa por altura do galeto) e deslocamento vertical (fração da altura). */
	public static float RETRATO_ESCALA = 2.6f, RETRATO_Y = 0.24f;

	/** Retrato (busto) do galeto: o modelo ampliado e cortado pela caixa, mostrando cabeça e peito. */
	static void retrato(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null)
			return;
		andarRelogio(e);
		final float altura = Math.max(1.0f, e.getBbHeight());
		final int escala = (int) Math.max(8, (y2 - y1) * RETRATO_ESCALA / altura);
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, escala, altura * RETRATO_Y, mouseX, mouseY, e);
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
