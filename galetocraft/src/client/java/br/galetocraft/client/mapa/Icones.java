package br.galetocraft.client.mapa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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
	/** A menos disto um do outro, em pontos, dois desenhos se tapam. */
	private static final int APERTO = 16;
	/** Quantos lugares, no máximo, esperam na beira de um mapa. */
	private static final int NA_BEIRA = 6;

	/** Os cantos do medalhão, na ordem em que a setinha os prefere. O número de quantos são começa do terceiro. */
	private static final int[][] CANTOS = { { 1, -1 }, { -1, -1 }, { 1, 1 }, { -1, 1 } };

	/** Uma coisa desenhada: onde ficou o meio dela, em pixels a partir do meio do mapa, e o que é (um dos dois). */
	public record Alvo(Ponto onde, @Nullable Grupo grupo, @Nullable Marco marco) {}

	private Icones() {}

	/**
	 * Desenha estes lugares; o que a pessoa segue fica por cima de todos e com um anel. A banca que taparia a vila ou outra banca só
	 * aparece com o mapa mais perto: senão a cidade vira um borrão.
	 */
	public static List<Alvo> lugares(GuiGraphics g, List<Marco> marcos, Vista vista, int escala, ToIntFunction<Ponto> opacidade) {
		final List<Alvo> onde = new ArrayList<>();
		for (Marco m : marcos.stream().sorted(Comparator.comparingInt(a -> Rumo.ehEste(a) ? 2 : a.banca() ? 1 : 0)).toList()) {
			final Ponto p = vista.ponto(m.meio());
			final int forca = opacidade.applyAsInt(p);
			if (forca <= 0 || m.banca() && !Rumo.ehEste(m) && onde.stream().anyMatch(a -> (a.marco().banca() || a.marco().vila()) && tapa(a.onde(), p, escala)))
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
	 * Os lugares que não cabem no mapa e que a pessoa quer achar, cada um no ponto da beira que fica para o lado dele: o que ela
	 * segue, os Mestres, a vila mais perto e as marcas mais perto.
	 *
	 * @param ocupados o que já está na beira
	 * @param beira    para onde vai o que está neste ponto, ou null se ele cabe no mapa
	 */
	public static List<Alvo> naBeira(Vista vista, int escala, List<Ponto> ocupados, Function<Ponto, @Nullable Ponto> beira) {
		final List<Alvo> onde = new ArrayList<>();
		for (Marco m : Mapa.marcos().stream().filter(m -> m.vez() < Marco.NAO_ESPERA)
				.sorted(Comparator.comparingInt(Marco::vez).thenComparingDouble(m -> vista.ponto(m.meio()).longe())).toList()) {
			final Ponto na = beira.apply(vista.ponto(m.meio()));
			if (na == null || onde.size() == NA_BEIRA)
				continue;
			if (m.vez() > 0 && (m.vila() && onde.stream().anyMatch(a -> a.marco().vila())
					|| Stream.concat(ocupados.stream(), onde.stream().map(Alvo::onde)).anyMatch(o -> tapa(o, na, escala))))
				continue;
			onde.add(new Alvo(na, null, m));
		}
		return onde;
	}

	static boolean tapa(Ponto a, Ponto b, int escala) {
		return Math.hypot(a.x() - b.x(), a.y() - b.y()) < APERTO * escala;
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

	/** O primeiro canto do medalhão, a partir deste, que cabe no mapa e que nenhum outro galeto cobre; null se não há: um sinal pela metade só suja. */
	private static @Nullable Ponto canto(Alvo a, List<Alvo> todos, int diametro, int escala, int de, @Nullable Ponto ocupado, ToIntFunction<Ponto> opacidade) {
		final int raio = diametro / 2 * escala;
		return IntStream.range(de, de + CANTOS.length).mapToObj(i -> CANTOS[i % CANTOS.length])
				.map(c -> new Ponto(a.onde().x() + c[0] * raio, a.onde().y() + c[1] * (raio - escala)))
				.filter(c -> !c.equals(ocupado) && opacidade.applyAsInt(c) == 255 && todos.stream().allMatch(b -> b == a || Math.hypot(b.onde().x() - c.x(), b.onde().y() - c.y()) > raio * 1.8))
				.findFirst().orElse(null);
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

	private static SpriteContents sprite(Identifier qual) {
		return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(qual).contents();
	}

	/** A largura de um sprite do mapa, em pixels: quase todos têm 15, e a fileira da revoada é comprida. */
	public static int largura(Identifier qual) {
		return sprite(qual).width();
	}

	/** Um sprite do mapa no tamanho dele, com o meio neste ponto. */
	public static void desenho(GuiGraphics g, Identifier qual, int x, int y, int escala, int forca) {
		final SpriteContents c = sprite(qual);
		final int l = c.width() * escala, a = c.height() * escala;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, qual, x - l / 2, y - a / 2, l, a, ARGB.white(forca));
	}
}
