package br.galetocraft.client.rasgado;

import java.io.IOException;
import java.io.InputStream;
import java.util.Random;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.rasgado.Mesa;
import br.galetocraft.rasgado.Rascunho;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * O papel do mapa rasgado na tela: a folha inteira, com as emendas, e os quatro pedaços, cada um com a sua beira torta. O cartógrafo desenha uma
 * vez por mapa, na primeira vez que alguém olha.
 */
public final class Papel {
	/** De lado a lado, um quarto do papel, e o quadro em que ele é desenhado: em volta sobra lugar para a beira rasgada. */
	public static final int FOLHA = Cartografo.FOLHA, QUARTO = FOLHA / 2, SOBRA = 6, QUADRO = QUARTO + 2 * SOBRA;
	private static final int FIAPO = 0xFFF8ECCB, SOMBRA = 0xFF8A6A3E;
	private static final Identifier INTEIRA = GaletocraftMod.id("rasgado/folha");
	private static final Identifier[] PEDACO = new Identifier[Mesa.PEDACOS];
	/** De que mapa são os desenhos que estão na memória. */
	private static @Nullable Long feito;

	static {
		for (int i = 0; i < PEDACO.length; i++)
			PEDACO[i] = GaletocraftMod.id("rasgado/pedaco_" + i);
	}

	private Papel() {}

	/** Deixa prontos os desenhos deste mapa. */
	public static void aprontar(Rascunho r) {
		final long qual = r.semente() * 31 + r.xisNoMundo().hashCode();
		if (feito != null && feito == qual)
			return;
		final Minecraft mc = Minecraft.getInstance();
		final int[] folha;
		try (NativeImage sinais = ler("textures/gui/rasgado/sinais.png"); NativeImage norte = ler("textures/gui/sprites/mapa/norte.png")) {
			folha = Cartografo.desenhar(new Cartografo.Chao(r.altura(), r.agua(), r.jeito(), r.xis().getX(), r.xis().getZ(), r.casa().map(c -> new int[] { c.getX(), c.getZ() }).orElse(null), r.semente()),
					cores(sinais), sinais.getWidth(), cores(norte));
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		final int[][] pedacos = rasgar(folha, r.semente());
		for (int i = 0; i < PEDACO.length; i++)
			gravar(mc, PEDACO[i], pedacos[i], QUADRO);
		gravar(mc, INTEIRA, pedacos[PEDACO.length], FOLHA);
		feito = qual;
	}

	private static NativeImage ler(String caminho) throws IOException {
		try (InputStream s = Minecraft.getInstance().getResourceManager().open(GaletocraftMod.id(caminho))) {
			return NativeImage.read(s);
		}
	}

	private static int[] cores(NativeImage n) {
		final int[] c = new int[n.getWidth() * n.getHeight()];
		for (int i = 0; i < c.length; i++)
			c[i] = n.getPixel(i % n.getWidth(), i / n.getWidth());
		return c;
	}

	private static void gravar(Minecraft mc, Identifier id, int[] cor, int lado) {
		final NativeImage n = new NativeImage(lado, lado, true);
		for (int i = 0; i < cor.length; i++)
			n.setPixel(i % lado, i / lado, cor[i]);
		mc.getTextureManager().register(id, new DynamicTexture(id::toString, n));
	}

	/** Quanto o rasgo sai da linha reta, ponto a ponto: vai de lado aos poucos e às vezes dá um pulo. */
	private static int[] rasgo(Random sorte) {
		final int[] l = new int[FOLHA];
		double onde = sorte.nextInt(5) - 2;
		for (int i = 0; i < FOLHA; i++) {
			onde += sorte.nextGaussian() * 0.55 - onde * 0.03;
			if (sorte.nextInt(15) == 0)
				onde += sorte.nextInt(5) - 2;
			onde = Math.clamp(onde, 2 - SOBRA, SOBRA - 2);
			l[i] = (int) Math.round(onde);
		}
		return l;
	}

	/** Os quatro pedaços, cada um no seu quadro, e a folha emendada. */
	static int[][] rasgar(int[] folha, long semente) {
		final Random sorte = new Random(semente * 0x5DEECE66DL + 11);
		final int[] emPe = rasgo(sorte), deitado = rasgo(sorte);
		final int[] dono = new int[FOLHA * FOLHA];
		for (int y = 0; y < FOLHA; y++)
			for (int x = 0; x < FOLHA; x++)
				dono[y * FOLHA + x] = (x >= QUARTO + emPe[y] ? 1 : 0) + (y >= QUARTO + deitado[x] ? 2 : 0);
		final int[][] saida = new int[Mesa.PEDACOS + 1][];
		for (int i = 0; i < Mesa.PEDACOS; i++)
			saida[i] = new int[QUADRO * QUADRO];
		saida[Mesa.PEDACOS] = folha.clone();
		for (int y = 0; y < FOLHA; y++)
			for (int x = 0; x < FOLHA; x++) {
				final int i = y * FOLHA + x, d = dono[i], cor = folha[i];
				final boolean beira = outro(dono, x, y, 1, d);
				// na beira rasgada aparece o miolo claro do papel, com um fiapo aqui e outro ali
				final int solto = beira ? FIAPO : outro(dono, x, y, 2, d) && sorte.nextInt(5) < 3 ? misturar(cor, FIAPO, 0.7f) : cor;
				saida[d][(y - (d >> 1) * QUARTO + SOBRA) * QUADRO + x - (d & 1) * QUARTO + SOBRA] = solto;
				if (beira)
					saida[Mesa.PEDACOS][i] = d == 0 || d == 3 ? misturar(cor, FIAPO, 0.45f) : misturar(cor, SOMBRA, 0.4f);
			}
		return saida;
	}

	/** Há ponto de outro pedaço a esta distância? */
	private static boolean outro(int[] dono, int x, int y, int longe, int eu) {
		for (int[] p : new int[][] { { x - longe, y }, { x + longe, y }, { x, y - longe }, { x, y + longe } })
			if (p[0] >= 0 && p[1] >= 0 && p[0] < FOLHA && p[1] < FOLHA && dono[p[1] * FOLHA + p[0]] != eu)
				return true;
		return false;
	}

	private static int misturar(int a, int b, float k) {
		int cor = 0xFF;
		for (int s = 16; s >= 0; s -= 8)
			cor = cor << 8 | Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k);
		return cor;
	}

	/** A folha inteira, com o canto do noroeste neste ponto. */
	public static void folha(GuiGraphics g, float x, float y, float escala, int cor) {
		g.pose().pushMatrix();
		g.pose().translate(x, y).scale(escala, escala);
		g.blit(RenderPipelines.GUI_TEXTURED, INTEIRA, 0, 0, 0, 0, FOLHA, FOLHA, FOLHA, FOLHA, cor);
		g.pose().popMatrix();
	}

	/** Um pedaço solto, com o meio neste ponto, girado no sentido do relógio; embaixo dele, a sombra, tanto maior quanto mais alto ele está. */
	public static void pedaco(GuiGraphics g, int qual, float cx, float cy, float graus, float alto) {
		for (int passo = 0; passo < 2; passo++) {
			final boolean sombra = passo == 0;
			g.pose().pushMatrix();
			g.pose().translate(cx + (sombra ? 1 + 2 * alto : 0), cy + (sombra ? 2 + 4 * alto : -alto)).rotate((float) Math.toRadians(graus)).scale(1 + 0.04f * alto, 1 + 0.04f * alto);
			g.blit(RenderPipelines.GUI_TEXTURED, PEDACO[qual], -QUADRO / 2, -QUADRO / 2, 0, 0, QUADRO, QUADRO, QUADRO, QUADRO, sombra ? 0x58000000 : -1);
			g.pose().popMatrix();
		}
	}
}
