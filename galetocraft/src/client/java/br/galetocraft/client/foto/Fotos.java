package br.galetocraft.client.foto;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.foto.Album.Moldura;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.Pose;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * As fotos na tela. Cada uma é revelada na primeira vez que alguém a olha, fora da linha do jogo e já no tamanho certo; enquanto isso, o papel
 * fica em branco. As últimas ficam guardadas.
 */
public final class Fotos {
	/** Quantas imagens prontas ficam na memória, e depois de quantos ticks sem ninguém pedir uma os desenhos de que elas são feitas saem dela. */
	private static final int GUARDA = 72, ESQUECE = 400;
	/** Em quantos milissegundos a imagem aparece no papel. */
	private static final float APARECE = 300;
	private static final int PAPEL = 0xFFE4D3A8;
	/** Quanto a moldura passa da foto, de cada lado: a grande e a pequena. */
	public static final int BEIRA = 6, BEIRINHA = 3;

	private record Pedido(Object oQue, int larg, int alt) {}

	private record Figura(String especie, Pose pose) {}

	private static final class Pronta {
		private final Identifier id = GaletocraftMod.id("foto/" + numero++);
		/** Quando ela chegou, em milissegundos; 0 = ainda está no quarto escuro. */
		private long desde;
	}

	private static final Map<Pedido, Pronta> PRONTAS = new LinkedHashMap<>(32, 0.75f, true);
	private static int numero, semUso;
	private static @Nullable Arquivos arquivos;

	private Fotos() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (arquivos != null && ++semUso > ESQUECE)
				arquivos = null;
		});
		AoSair.registrar(() -> {
			PRONTAS.values().forEach(p -> Minecraft.getInstance().getTextureManager().release(p.id));
			PRONTAS.clear();
			arquivos = null;
		});
	}

	/** Como se chama quem saiu na foto; a espécie que quem joga ainda não encontrou continua sem nome. */
	public static Component quem(Foto f) {
		return f.nome().isEmpty() ? NivelNaMira.nome(f.especie()) : Component.literal(f.nome());
	}

	// ---------------------------------------------------------------- na tela

	/** A foto neste lugar. */
	public static void foto(GuiGraphics g, Foto f, int x, int y, int l, int a) {
		// a imagem tem um ponto para cada ponto da tela, ou para cada dois, três: nunca um e meio
		final int noVidro = l * Minecraft.getInstance().getWindow().getGuiScale(), larg = noVidro / Math.ceilDiv(noVidro, Revelar.LARG), alt = larg * Revelar.ALT / Revelar.LARG;
		g.fill(x, y, x + l, y + a, PAPEL);
		por(g, new Pedido(f, larg, alt), q -> {
			final int[] foto = Revelar.foto(f, q);
			return larg == Revelar.LARG ? foto : Revelar.menor(foto, larg, alt);
		}, x, y, l, a, 0xFFFFFFFF);
	}

	/** A foto com a moldura do álbum em volta; x, y, l e a são os da foto. */
	public static void emoldurada(GuiGraphics g, Foto f, Moldura m, int x, int y, int l, int a) {
		foto(g, f, x, y, l, a);
		moldura(g, m, x, y, l, a);
	}

	/** Só a moldura, em volta deste quadro: a pequena, se ele é pequeno. */
	public static void moldura(GuiGraphics g, Moldura m, int x, int y, int l, int a) {
		final boolean grande = l > 90;
		final int b = grande ? BEIRA : BEIRINHA;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("foto/moldura_" + m.id() + (grande ? "" : "_mini")), x - b, y - b, l + 2 * b, a + 2 * b);
	}

	/** Os {@code a} pontos de baixo de um quadrinho, que tem {@link Revelar#LARG} de largura: um ponto do desenho para cada ponto da tela. */
	public static void quadrinho(GuiGraphics g, Quadrinho q, int x, int y, int a) {
		g.fill(x, y, x + Revelar.LARG, y + a, PAPEL);
		por(g, new Pedido(q, Revelar.LARG, a), acervo -> Revelar.quadrinho(q, a, acervo), x, y, Revelar.LARG, a, 0xFFFFFFFF);
	}

	/** O galeto nesta pose, inteiro, com os pés no pé do quadro. */
	public static void pose(GuiGraphics g, String especie, Pose pose, int x, int y, int l, int a, int cor) {
		final int escala = Minecraft.getInstance().getWindow().getGuiScale();
		por(g, new Pedido(new Figura(especie, pose), l * escala, a * escala), q -> Revelar.figura(especie, pose, l * escala, a * escala, q), x, y, l, a, cor);
	}

	private static void por(GuiGraphics g, Pedido p, Function<Arquivos, int[]> faz, int x, int y, int l, int a, int cor) {
		semUso = 0;
		final Pronta pronta = PRONTAS.computeIfAbsent(p, q -> new Pronta());
		if (pronta.desde == 0) {
			if (!FAZENDO.containsKey(p))
				fazer(p, pronta, faz);
			return;
		}
		final float k = Math.min(1, (Util.getMillis() - pronta.desde) / APARECE);
		g.blit(RenderPipelines.GUI_TEXTURED, pronta.id, x, y, 0, 0, l, a, p.larg, p.alt, p.larg, p.alt, ARGB.multiplyAlpha(cor, k));
	}

	// ---------------------------------------------------------------- o quarto escuro

	/** O que está sendo revelado agora. */
	private static final Map<Pedido, Pronta> FAZENDO = new java.util.HashMap<>();

	private static void fazer(Pedido p, Pronta pronta, Function<Arquivos, int[]> faz) {
		if (arquivos == null)
			arquivos = new Arquivos();
		final Arquivos daqui = arquivos;
		FAZENDO.put(p, pronta);
		CompletableFuture.supplyAsync(() -> faz.apply(daqui), Util.backgroundExecutor()).whenCompleteAsync((cores, erro) -> {
			FAZENDO.remove(p);
			if (erro != null)
				GaletocraftMod.LOGGER.error("Uma foto não pôde ser revelada: {}", p, erro);
			if (PRONTAS.get(p) != pronta)
				return; // a pessoa saiu do mundo no meio
			gravar(pronta.id, erro == null ? cores : new int[p.larg * p.alt], p.larg, p.alt);
			pronta.desde = Util.getMillis();
			for (Iterator<Pronta> i = PRONTAS.values().iterator(); PRONTAS.size() > GUARDA && i.hasNext();) {
				final Pronta velha = i.next();
				if (velha.desde == 0)
					continue;
				Minecraft.getInstance().getTextureManager().release(velha.id);
				i.remove();
			}
		}, Minecraft.getInstance());
	}

	private static void gravar(Identifier id, int[] cores, int larg, int alt) {
		final NativeImage n = new NativeImage(larg, alt, true);
		for (int i = 0; i < cores.length; i++)
			n.setPixel(i % larg, i / larg, cores[i]);
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, n));
	}

	// ---------------------------------------------------------------- para as provas

	/** Quantas fotos ainda estão no quarto escuro. */
	public static int testeFaltam() {
		return FAZENDO.size();
	}

	public static int testeProntas() {
		return PRONTAS.size();
	}
}
