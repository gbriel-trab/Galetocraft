package br.galetocraft.client.tela;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.rinha.Regiao;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Silhueta do galo da Mira anatômica (separada da TelaRinha, 21/11): o mapa das 4 regiões, as cores da pressão e o
 * desenho da silhueta com a região em destaque e o escudo da Guarda.
 */
final class RinhaSilhueta {
	private static final int VERMELHO = 0xFFE8413A, DESTAQUE = 0xFFFFC23D;

	private RinhaSilhueta() {}

	// ------------------------------------------------------------------ Mira anatômica: silhueta

	/** Mapa da silhueta (26×26): c = cabeça, a = asas, t = tronco, p = pernas. Igual aos sprites corpo_*.png. */
	static final String[] MAPA_CORPO = {
			"..........................",
			"..........................",
			"................c.c.......",
			"...............ccccc......",
			"..............ccccccc.....",
			"..............cccccccc....",
			".............cccccccccc...",
			".............ccccccccc....",
			".............ccccccc......",
			"..tt.........tttcccc......",
			".ttt........ttttt.cc......",
			".tttt.....tttttttt........",
			"..tttt..ttttttttttt.......",
			"..ttttttaaaaaaatttt.......",
			"...tttttaaaaaaaattt.......",
			"...ttttaaaaaaaaaatt.......",
			"....tttaaaaaaaaaatt.......",
			"....ttttaaaaaaaatt........",
			".....tttttaaaaattt........",
			"......ttttttttttt.........",
			"........ttttttt...........",
			".........p...p............",
			".........p...p............",
			"........pp..pp............",
			".......ppp.ppp............",
			".........................." };
	/** Centro de cada região na silhueta (para o escudo da Guarda). */
	static final int[][] CENTRO_REGIAO = { { 17, 5 }, { 12, 15 }, { 5, 12 }, { 11, 22 } };

	static String cap(String s) {
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	static int regiaoNoPixel(int px, int py) {
		if (py < 0 || py >= MAPA_CORPO.length || px < 0 || px >= MAPA_CORPO[py].length())
			return -1;
		return switch (MAPA_CORPO[py].charAt(px)) {
			case 'c' -> 0;
			case 'a' -> 1;
			case 't' -> 2;
			case 'p' -> 3;
			default -> -1;
		};
	}

	/** Cinza (0) → amarelo (49) → laranja (exposta, 50+) → vermelho (rompida). */
	static int corPressao(int p, boolean rompida) {
		return corPressao(p, rompida, -1);
	}

	/** Tons de base levemente diferentes por região, para as partes do corpo se distinguirem mesmo sem pressão. */
	static final int[] BASE_REGIAO = { 0xFFE6C9A0, 0xFFCDA67A, 0xFFB48A5E, 0xFFDDBE94 };

	static int corPressao(int p, boolean rompida, int regiao) {
		if (rompida)
			return VERMELHO;
		if (p >= Regiao.EXPOSTA)
			return misturar(0xFFF28C38, 0xFFEA4F2A, (p - 50) / 50.0);
		return misturar(regiao >= 0 ? BASE_REGIAO[regiao] : 0xFFB89A78, 0xFFF2C14E, p / 50.0);
	}

	static int misturar(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		final int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		final int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		final int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | (r << 16) | (gg << 8) | bb;
	}

	static int clarear(int cor, double t) {
		return misturar(cor, 0xFFFFFFFF, t);
	}

	static int[] pressoes(JsonObject lado) {
		final JsonArray a = lado.getAsJsonArray("pressao");
		final int[] v = new int[a.size()];
		for (int i = 0; i < v.length; i++)
			v[i] = a.get(i).getAsInt();
		return v;
	}

	/**
	 * Desenha a silhueta do galo com as 4 regiões coloridas pela pressão. {@code destaque} acende uma região;
	 * {@code protegida} pinta a região da Guarda de ciano com um escudo. Devolve a região sob o mouse (ou −1).
	 */
	static int corpo(GuiGraphics g, int x, int y, int esc, int[] pres, int rompida, int destaque, int protegida, int mx, int my,
			boolean interativo) {
		final int lado = 26 * esc;
		int sob = -1;
		if (interativo && mx >= x && mx < x + lado && my >= y && my < y + lado)
			sob = regiaoNoPixel((mx - x) / esc, (my - y) / esc);
		final long agora = System.currentTimeMillis();
		for (Regiao r : Regiao.values()) {
			final int i = r.ordinal();
			int cor = corPressao(pres[i], i == rompida, i);
			if (i == protegida)
				cor = DESTAQUE;
			if (i == destaque || i == sob)
				cor = clarear(cor, 0.35 + 0.15 * Math.sin(agora / 160.0));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + r.sprite),
					x, y, lado, lado, cor);
		}
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
				x, y, lado, lado, 0xFF1A0F08);
		if (protegida >= 0) {
			final int[] c = CENTRO_REGIAO[protegida];
			g.pose().pushMatrix();
			g.pose().translate(x + c[0] * esc - 4, y + c[1] * esc - 4);
			g.pose().scale(0.5f, 0.5f);
			g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
			g.pose().popMatrix();
		}
		return sob;
	}
}
