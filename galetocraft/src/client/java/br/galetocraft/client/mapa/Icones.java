package br.galetocraft.client.mapa;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.mapa.Figuras.Marca;
import br.galetocraft.client.mapa.Radar.Grupo;
import br.galetocraft.client.mapa.Radar.Visto;
import br.galetocraft.client.mapa.Vista.Ponto;
import br.galetocraft.mapa.DadosMapa;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * O que vai por cima do chão, igual no mapinha e no mapa grande: os lugares e, em cima deles, os galetos. A pose de quem chama
 * tem de estar no meio do mapa, com 1 unidade = 1 pixel da tela.
 */
public final class Icones {
	private static final Identifier ACIMA = GaletocraftMod.id("mapa/acima"), ABAIXO = GaletocraftMod.id("mapa/abaixo");
	/** De quanto em quanto o anel do Apito cresce e some, em tiques, e até que tamanho. */
	private static final int PULSO = 24;
	private static final float CRESCE = 0.9f;
	/** O anel em volta de um lugar, em pontos: os desenhos têm uns 15. */
	private static final int ANEL = 18;

	/** Os cantos do medalhão, na ordem em que a setinha os prefere. O número de quantos são começa do terceiro. */
	private static final int[][] CANTOS = { { 1, -1 }, { -1, -1 }, { 1, 1 }, { -1, 1 } };

	/** Uma coisa desenhada: onde ficou o meio dela, em pixels a partir do meio do mapa, e o que é (um dos dois). */
	public record Alvo(Ponto onde, @Nullable Grupo grupo, @Nullable Marco marco) {}

	private Icones() {}

	/** Desenha os lugares que o filtro deixa ver, com um anel em volta do que a pessoa segue. O último da lista fica por cima. */
	public static List<Alvo> lugares(GuiGraphics g, List<Marco> marcos, Vista vista, int escala, ToIntFunction<Ponto> opacidade) {
		final Marco rumo = Rumo.lugar();
		if (rumo != null && marcos.stream().anyMatch(Rumo::ehEste)) {
			final Ponto p = vista.ponto(rumo.meio());
			final Figuras anel = new Figuras(g, ANEL * escala);
			anel.marca(Marca.ESCOLHIDO, p.x(), p.y(), 1, 0, ARGB.white(opacidade.applyAsInt(p)));
			anel.desenhar(g);
		}
		final List<Alvo> onde = new ArrayList<>();
		for (Marco m : marcos) {
			final Ponto p = vista.ponto(m.meio());
			final int forca = opacidade.applyAsInt(p);
			if (forca <= 0)
				continue;
			desenho(g, m.desenho(), p.x(), p.y(), escala, forca);
			onde.add(new Alvo(p, null, m));
		}
		return onde;
	}

	/**
	 * Desenha os galetos: o anel por baixo, o medalhão e, em volta, quantos são e se estão em outro andar.
	 *
	 * @param diametro o do medalhão, em pontos da tela
	 */
	public static List<Alvo> galetos(GuiGraphics g, List<Grupo> grupos, Vista vista, int diametro, int escala, float parte, ToIntFunction<Ponto> opacidade) {
		final Minecraft mc = Minecraft.getInstance();
		final Figuras figuras = new Figuras(g, diametro * escala);
		final double meuAndar = mc.player.getY(), andar = DadosMapa.get().andar();
		final List<Alvo> onde = new ArrayList<>();
		// do menos para o mais importante: o último fica por cima
		for (Grupo grupo : grupos.reversed()) {
			final Visto v = grupo.quem();
			final Ponto p = vista.ponto(v.onde(parte));
			final int forca = opacidade.applyAsInt(p) * v.opacidade(parte) / 255;
			if (forca <= 0)
				continue;
			galeto(figuras, v, p, parte, forca);
			onde.add(new Alvo(p, grupo, null));
		}
		figuras.desenhar(g);
		final int longe = diametro / 2 * escala;
		for (Alvo a : onde) {
			final Visto v = a.grupo().quem();
			final int forca = opacidade.applyAsInt(a.onde()) * v.opacidade(parte) / 255;
			final double sobe = v.quem.getY() - meuAndar;
			int ocupado = -1;
			if (Math.abs(sobe) >= andar) {
				ocupado = canto(a.onde(), longe, escala, 0, -1, opacidade);
				noCanto(g, sobe > 0 ? ACIMA : ABAIXO, a.onde(), longe, escala, ocupado, forca);
			}
			if (a.grupo().quantos() > 1)
				noCanto(g, GaletocraftMod.id("mapa/grupo_" + Math.min(10, a.grupo().quantos())), a.onde(), longe, escala, canto(a.onde(), longe, escala, 2, ocupado, opacidade), forca);
		}
		return onde;
	}

	/** O primeiro canto livre, a partir deste, que não passa da beira do mapa. */
	private static int canto(Ponto p, int longe, int escala, int de, int ocupado, ToIntFunction<Ponto> opacidade) {
		for (int i = de; i < de + CANTOS.length; i++)
			if (i % CANTOS.length != ocupado && opacidade.applyAsInt(noCanto(p, longe, escala, i % CANTOS.length)) == 255)
				return i % CANTOS.length;
		return de;
	}

	private static Ponto noCanto(Ponto p, int longe, int escala, int canto) {
		return new Ponto(p.x() + CANTOS[canto][0] * longe, p.y() + CANTOS[canto][1] * (longe - escala));
	}

	private static void noCanto(GuiGraphics g, Identifier qual, Ponto p, int longe, int escala, int canto, int forca) {
		final Ponto onde = noCanto(p, longe, escala, canto);
		desenho(g, qual, onde.x(), onde.y(), escala, forca);
	}

	/** Um galeto com os anéis dele: o do Apito pulsa. */
	static void galeto(Figuras figuras, Visto v, Ponto p, float parte, int forca) {
		final int cor = ARGB.white(forca);
		if (v.destaque) {
			final float t = (v.quem.level().getGameTime() % PULSO + parte) / PULSO;
			figuras.marca(Marca.DESTAQUE, p.x(), p.y(), 1 + CRESCE * t, 0, ARGB.white((int) (forca * (1 - t))));
			figuras.marca(Marca.DESTAQUE, p.x(), p.y(), 1, 0, cor);
		}
		if (Rumo.ehEste(v))
			figuras.marca(Marca.ESCOLHIDO, p.x(), p.y(), v.marca == null ? 1 : 1.2f, 0, cor);
		if (v.marca != null)
			figuras.marca(v.marca, p.x(), p.y(), 1, 0, cor);
		figuras.galeto(v.especie.numero(), v.conhecido, p.x(), p.y(), cor);
	}

	/** Um sprite do mapa no tamanho dele, com o meio neste ponto. */
	public static void desenho(GuiGraphics g, Identifier qual, int x, int y, int escala, int forca) {
		final SpriteContents c = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(qual).contents();
		final int l = c.width() * escala, a = c.height() * escala;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, qual, x - l / 2, y - a / 2, l, a, ARGB.white(forca));
	}
}
