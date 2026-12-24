package br.galetocraft.client.mapa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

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
	/** De quanto em quanto o anel do Apito cresce e some, em tiques, e até que tamanho. */
	private static final int PULSO = 24;
	private static final float CRESCE = 0.9f;
	/** O anel em volta de um lugar, em pontos: os desenhos têm uns 15. */
	private static final int ANEL = 18;
	/** Uma banca a menos disto da vila ou de outra banca, em pontos, só aparece com o mapa mais perto: senão a cidade vira um borrão. */
	private static final int APERTO = 11;

	/** Os cantos do medalhão, na ordem em que a setinha os prefere. O número de quantos são começa do terceiro. */
	private static final int[][] CANTOS = { { 1, -1 }, { -1, -1 }, { 1, 1 }, { -1, 1 } };

	/** Uma coisa desenhada: onde ficou o meio dela, em pixels a partir do meio do mapa, e o que é (um dos dois). */
	public record Alvo(Ponto onde, @Nullable Grupo grupo, @Nullable Marco marco) {}

	private Icones() {}

	/** Desenha os lugares que o filtro deixa ver. O último da lista fica por cima, e o que a pessoa segue, por cima de todos e com um anel. */
	public static List<Alvo> lugares(GuiGraphics g, List<Marco> marcos, Vista vista, int escala, ToIntFunction<Ponto> opacidade) {
		final List<Alvo> onde = new ArrayList<>();
		for (Marco m : marcos.stream().sorted(Comparator.comparingInt(a -> Rumo.ehEste(a) ? 2 : a.banca() ? 1 : 0)).toList()) {
			final Ponto p = vista.ponto(m.meio());
			final int forca = opacidade.applyAsInt(p);
			if (forca <= 0 || m.banca() && !Rumo.ehEste(m) && onde.stream().anyMatch(a -> (a.marco().banca() || a.marco().tipo().equals("vila"))
					&& Math.hypot(a.onde().x() - p.x(), a.onde().y() - p.y()) < APERTO * escala))
				continue;
			if (Rumo.ehEste(m)) {
				final Figuras anel = new Figuras(g, ANEL * escala);
				anel.marca(Marca.ESCOLHIDO, p.x(), p.y(), 1, 0, ARGB.white(forca));
				anel.desenhar(g);
			}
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
		// do menos para o mais importante: o último fica por cima
		final List<Alvo> onde = grupos.reversed().stream().map(a -> new Alvo(vista.ponto(a.quem().onde(parte)), a, null))
				.filter(a -> opacidade.applyAsInt(a.onde()) * a.grupo().quem().opacidade(parte) >= 255).toList();
		for (Alvo a : onde) {
			final Visto v = a.grupo().quem();
			final Ponto p = a.onde();
			final int forca = opacidade.applyAsInt(p) * v.opacidade(parte) / 255, quantos = a.grupo().quantos();
			galeto(figuras, v, p, parte, forca);
			final double sobe = v.quem.getY() - mc.player.getY();
			Ponto seta = null, placa;
			if (Math.abs(sobe) >= DadosMapa.get().andar() && (seta = canto(a, onde, diametro, escala, 0, null, opacidade)) != null)
				figuras.sinal(sobe > 0 ? Figuras.ACIMA : Figuras.ABAIXO, seta.x(), seta.y(), ARGB.white(forca));
			if (quantos > 1 && (placa = canto(a, onde, diametro, escala, 2, seta, opacidade)) != null)
				figuras.sinal(Math.min(Figuras.MUITOS, quantos), placa.x(), placa.y(), ARGB.white(forca));
		}
		figuras.desenhar(g);
		return onde;
	}

	/** O primeiro canto do medalhão, a partir deste, que cabe no mapa e que nenhum outro galeto cobre; se todos cobrem, o que cabe. */
	private static @Nullable Ponto canto(Alvo a, List<Alvo> todos, int diametro, int escala, int de, @Nullable Ponto ocupado, ToIntFunction<Ponto> opacidade) {
		final int raio = diametro / 2 * escala;
		final List<Ponto> cabem = IntStream.range(de, de + CANTOS.length).mapToObj(i -> CANTOS[i % CANTOS.length])
				.map(c -> new Ponto(a.onde().x() + c[0] * raio, a.onde().y() + c[1] * (raio - escala)))
				.filter(c -> !c.equals(ocupado) && opacidade.applyAsInt(c) == 255).toList();
		return cabem.stream().filter(c -> todos.stream().allMatch(b -> b == a || Math.hypot(b.onde().x() - c.x(), b.onde().y() - c.y()) > raio * 1.8)).findFirst()
				.orElse(cabem.isEmpty() ? null : cabem.getFirst());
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
