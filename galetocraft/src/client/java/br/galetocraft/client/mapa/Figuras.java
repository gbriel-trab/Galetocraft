package br.galetocraft.client.mapa;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;

import br.galetocraft.GaletocraftMod;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/**
 * As figurinhas do mapa: os galetos em medalhão, os vultos de quem nunca foi encontrado, os anéis e as setas. Saem todas da
 * mesma folha (ferramentas/gerar_icones_mapa.py), no tamanho exato em pixels da tela, e quantas forem custam uma chamada de
 * desenho, na ordem em que foram postas. A pose de quem cria tem de estar no meio do mapa, com 1 unidade = 1 pixel.
 */
public final class Figuras implements GuiElementRenderState {
	/** A linha dos anéis e das setas, na ordem da folha. O do chefe não coube nela: está na última casa de todas. */
	public enum Marca { RIVAL, VENCIDO, ENCANTADO, LENDA, DESTAQUE, ESCOLHIDO, EU, PONTA, CHEFE }

	/** Os sinais ao lado do medalhão, na ordem da folha: está mais acima, mais abaixo e, de 2 a 10, quantos são. */
	public static final int ACIMA = 0, ABAIXO = 1, MUITOS = 10;
	/** O diâmetro do medalhão, em pixels, de cada folha que existe. */
	private static final int[] FOLHAS = { 14, 18, 28, 36, 42, 54, 56, 72, 84 };
	/** VULTOS é também quantas linhas de galetos cabem na folha: espécie que passar de CABEM pede mais uma, aqui e em quem a desenha. */
	private static final int COLUNAS = 8, VULTOS = 7, MARCAS = 2 * VULTOS, SINAIS = MARCAS + 1, LINHAS = SINAIS + 2;
	static final int CABEM = COLUNAS * VULTOS;

	private final Matrix3x2f pose;
	private final @Nullable ScreenRectangle corte;
	private @Nullable ScreenRectangle limites;
	private final TextureSetup textura;
	private final float lado;
	private final FloatArrayList pontos = new FloatArrayList();
	private final IntArrayList cores = new IntArrayList();
	private float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;

	/** @param pedido o diâmetro ideal do medalhão, em pixels: vale a folha mais parecida, sem esticar enquanto dá */
	public Figuras(GuiGraphics g, int pedido) {
		final int d = folha(pedido);
		pose = new Matrix3x2f(g.pose());
		corte = g.scissorStack.peek();
		lado = (2 * Math.ceilDiv(d * 10, 14) + 2) * aumento(pedido);
		final AbstractTexture folha = Minecraft.getInstance().getTextureManager().getTexture(GaletocraftMod.id("textures/gui/mapa/galetos_" + d + ".png"));
		textura = TextureSetup.singleTexture(folha.getTextureView(), folha.getSampler());
	}

	/** A folha mais parecida com este diâmetro. */
	static int folha(int pedido) {
		int d = FOLHAS[0];
		for (int f : FOLHAS)
			if (Math.abs(f - pedido) < Math.abs(d - pedido))
				d = f;
		return d;
	}

	/**
	 * Quanto a folha cresce. Até um terço menor do que o pedido, ela fica do tamanho dela: nítida vale mais do que exata. Numa tela 4K nem a
	 * maior chega lá, e a figura encolheria até o anel de um lugar sumir embaixo do desenho dele.
	 */
	static float aumento(int pedido) {
		final float falta = (float) pedido / folha(pedido);
		return falta > 1.34f ? falta : 1;
	}

	/** O galeto deste número, ou só o vulto dele. */
	public void galeto(int numero, boolean conhecido, int x, int y, int cor) {
		por((numero - 1) % COLUNAS, (numero - 1) / COLUNAS + (conhecido ? 0 : VULTOS), x, y, 1, 0, cor);
	}

	/** @param giro em radianos, no sentido do relógio */
	public void marca(Marca m, float x, float y, float tamanho, float giro, int cor) {
		final boolean coube = m != Marca.CHEFE;
		por(coube ? m.ordinal() : COLUNAS - 1, coube ? MARCAS : LINHAS - 1, x, y, tamanho, giro, cor);
	}

	public void sinal(int qual, int x, int y, int cor) {
		por(qual % COLUNAS, SINAIS + qual / COLUNAS, x, y, 1, 0, cor);
	}

	private void por(int coluna, int linha, float x, float y, float tamanho, float giro, int cor) {
		final float m = lado / 2f * tamanho, c = Mth.cos(giro) * m, s = Mth.sin(giro) * m;
		canto(x - c + s, y - s - c, coluna, linha);
		canto(x - c - s, y - s + c, coluna, linha + 1);
		canto(x + c - s, y + s + c, coluna + 1, linha + 1);
		canto(x + c + s, y + s - c, coluna + 1, linha);
		cores.add(cor);
	}

	private void canto(float x, float y, int coluna, int linha) {
		pontos.add(x);
		pontos.add(y);
		pontos.add((float) coluna / COLUNAS);
		pontos.add((float) linha / LINHAS);
		x0 = Math.min(x0, x);
		y0 = Math.min(y0, y);
		x1 = Math.max(x1, x);
		y1 = Math.max(y1, y);
	}

	/** Manda para a tela. Depois disto, não ponha mais nada aqui. */
	public void desenhar(GuiGraphics g) {
		if (cores.isEmpty())
			return;
		final ScreenRectangle caixa = new ScreenRectangle(Mth.floor(x0), Mth.floor(y0), Mth.ceil(x1) - Mth.floor(x0), Mth.ceil(y1) - Mth.floor(y0)).transformMaxBounds(pose);
		limites = corte == null ? caixa : corte.intersection(caixa);
		g.guiRenderState.submitGuiElement(this);
	}

	@Override
	public void buildVertices(VertexConsumer b) {
		for (int i = 0; i < pontos.size(); i += 4)
			b.addVertexWith2DPose(pose, pontos.getFloat(i), pontos.getFloat(i + 1)).setUv(pontos.getFloat(i + 2), pontos.getFloat(i + 3)).setColor(cores.getInt(i / 16));
	}

	@Override
	public RenderPipeline pipeline() {
		return RenderPipelines.GUI_TEXTURED;
	}

	@Override
	public TextureSetup textureSetup() {
		return textura;
	}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return corte;
	}

	@Override
	public @Nullable ScreenRectangle bounds() {
		return limites;
	}
}
