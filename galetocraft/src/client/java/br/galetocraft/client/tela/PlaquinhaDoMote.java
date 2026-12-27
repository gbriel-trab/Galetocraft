package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Elemento;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** O ícone de um mote (ferramentas/gerar_motes.py) e a plaquinha dele durante a Rinha. */
final class PlaquinhaDoMote {
	private static final int L = 22, A = 20;

	private PlaquinhaDoMote() {}

	/** Desenha o ícone do mote num quadrado de 16 vezes {@code escala}. O mote do elemento usa o ícone do elemento. */
	static void icone(GuiGraphics g, String mote, Elemento elemento, int x, int y, int escala) {
		final String sp = "elemento".equals(mote) ? LivroAntigo.spriteElemento(elemento) : null;
		final Identifier id = sp != null ? LivroAntigo.sprite(sp) : GaletocraftMod.id("mote/" + mote);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, 16 * escala, 16 * escala);
	}

	/** A regra da noite, embaixo do selo da rodada. Devolve quanto espaço ocupou (0 = Rinha sem mote). */
	static int naRinha(TelaRinha tela, GuiGraphics g, JsonObject estado, int x, int y, int mx, int my) {
		if (!estado.has("desafio") || !estado.getAsJsonObject("desafio").has("mote"))
			return 0;
		final JsonObject m = estado.getAsJsonObject("desafio").getAsJsonObject("mote");
		final String elemento = m.get("elemento").getAsString();
		g.fill(x, y, x + L, y + A, 0xC0F0DFB6);
		g.renderOutline(x, y, L, A, 0xFF9E2A22);
		icone(g, m.get("id").getAsString(), elemento.isEmpty() ? null : Elemento.valueOf(elemento), x + 3, y + 2, 1);
		tela.dica(g, mx, my, x, y, L, A, m.get("nome").getAsString(), m.get("regra").getAsString());
		return A + 2;
	}
}
