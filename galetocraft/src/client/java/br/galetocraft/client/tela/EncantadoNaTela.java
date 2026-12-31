package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.golpe.EncantadoNoMundo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.evento.encantado.EncantadosRegras;
import br.galetocraft.evento.encantado.Quadro;
import br.galetocraft.evento.encantado.Quadro.Fase;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * O que a tela mostra do evento de um Encantado: quando ele abre, uma faixa com a cara dele e para que lado fica; no lugar, a tarefa numa
 * frase e uma bolinha para cada passo. Nada disto precisa ser fechado.
 */
public final class EncantadoNaTela {
	/** Quanto a faixa fica e quanto leva para entrar e sair, em milésimos. */
	private static final int FICA = 9000, CHEGOU = 4000, PASSA = 350, CARA = 24;
	private static Quadro.@Nullable Aviso aviso;
	private static long quando;
	private static int feitos;
	private static long acertou;

	private EncantadoNaTela() {}

	public static void registrar() {
		EncantadoNoMundo.registrar();
		ClientPlayNetworking.registerGlobalReceiver(Quadro.Aviso.TIPO, (a, ctx) -> {
			aviso = a;
			quando = System.currentTimeMillis();
		});
		AoSair.registrar(() -> aviso = null);
		HudElementRegistry.addLast(GaletocraftMod.id("encantado"), EncantadoNaTela::desenhar);
	}

	/** O alto da tela está ocupado? */
	static boolean mostrando() {
		return aviso != null || tarefa() != null || System.currentTimeMillis() - EncantadoNoMundo.veioEm() < CHEGOU;
	}

	/** A tarefa que está valendo onde a pessoa está; null = nenhuma. */
	private static @Nullable Quadro tarefa() {
		final Minecraft mc = Minecraft.getInstance();
		final Quadro q = EncantadoNoMundo.agora();
		return q == null || mc.player == null || q.fase() != Fase.TAREFA && q.fase() != Fase.VEM || mc.player.position().distanceTo(q.meio()) > EncantadosRegras.N.contaA() + 6 ? null : q;
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || br.galetocraft.client.banda.Bandinha.naRinha() || EvolucaoNaTela.mostrando())
			return;
		final Quadro q = tarefa();
		if (q != null) {
			aviso = null;
			passos(g, mc.font, q);
			return;
		}
		feitos = 0;
		final long veio = System.currentTimeMillis() - EncantadoNoMundo.veioEm();
		if (veio < CHEGOU) { // o nome dele, e só
			final Quadro aqui = EncantadoNoMundo.agora();
			if (aqui != null)
				faixa(g, mc.font, aqui.especie(), Component.literal(DadosGaletocraft.get().especie(aqui.especie()).nome()), null, veio, CHEGOU);
			return;
		}
		if (aviso == null)
			return;
		final long t = System.currentTimeMillis() - quando;
		if (t > FICA) {
			aviso = null;
			return;
		}
		faixa(g, mc.font, aviso.especie(), Textos.t("encantado.lugar." + aviso.especie()),
				Textos.t("encantado.onde", Rumo.longe(mc.player.position(), aviso.onde()), Rumo.nome(mc.player.position(), aviso.onde()), Component.keybind("key.galetocraft.mapa")), t, FICA);
	}

	/** Uma faixa que desce do alto com a cara dele, um nome e, às vezes, uma linha embaixo. */
	private static void faixa(GuiGraphics g, Font font, String especie, Component nome, @Nullable Component embaixo, long t, int fica) {
		final float vista = Mth.clamp(Math.min(t, fica - t) / (float) PASSA, 0, 1), desce = 1 - (1 - vista) * (1 - vista);
		final int cx = g.guiWidth() / 2, y = Math.round(Mth.lerp(desce, -54, 24));
		Terreiro.faixaTitulo(g, font, cx, y, nome.getString(), Terreiro.PANO_DOURADO);
		int metade = font.width(nome) / 2 + 16;
		if (embaixo != null) {
			linha(g, font, cx, y + 21, embaixo.getString(), Terreiro.TEXTO);
			metade = Math.max(metade, font.width(embaixo) / 2 + 5);
		}
		AjudaNaTela.cara(g, especie, cx - metade - CARA / 2 - 6, y + (embaixo == null ? 8 : 14), CARA + 10, -1);
	}

	private static void passos(GuiGraphics g, Font font, Quadro q) {
		final boolean vem = q.fase() == Fase.VEM;
		final String txt = vem ? Textos.s("encantado.vem", DadosGaletocraft.get().especie(q.especie()).nome()) : Textos.s("encantado.tarefa." + q.especie());
		final int bolas = q.total() * 10, w = Math.max(font.width(txt), bolas) + CARA + 22, h = 30, x = (g.guiWidth() - w) / 2, y = 22, meio = x + CARA + 10 + (w - CARA - 14) / 2;
		AjudaNaTela.placa(g, x, y, w, h);
		AjudaNaTela.cara(g, q.especie(), x + 4 + CARA / 2, y + h / 2, CARA, -1);
		g.drawCenteredString(font, txt, meio, y + 5, vem ? Terreiro.DOURADO : 0xFFFFF4DC);
		if (q.feitos() != feitos) {
			acertou = q.feitos() > feitos ? System.currentTimeMillis() : 0;
			feitos = q.feitos();
		}
		final long desde = System.currentTimeMillis() - acertou;
		for (int i = 0; i < q.total(); i++) {
			final boolean cheia = i < q.feitos() || vem;
			final int cresce = i == q.feitos() - 1 && desde < 250 ? 1 : 0, bx = meio - bolas / 2 + i * 10 + 1, by = y + 17;
			g.fill(bx + 1 - cresce, by - cresce, bx + 7 + cresce, by + 8 + cresce, 0xFF1A0E07);
			g.fill(bx - cresce, by + 1 - cresce, bx + 8 + cresce, by + 7 + cresce, 0xFF1A0E07);
			g.fill(bx + 1 - cresce, by + 1 - cresce, bx + 7 + cresce, by + 7 + cresce, cheia ? 0xFFFFC23D : 0xFF6B4A2C);
			if (cheia)
				g.fill(bx + 2, by + 2, bx + 4, by + 4, 0xFFFFF0B0);
		}
	}

	private static void linha(GuiGraphics g, Font font, int cx, int y, String txt, int cor) {
		final int w = font.width(txt) + 10;
		g.fill(cx - w / 2, y - 2, cx + w / 2, y + 10, 0xC0140A04);
		g.drawCenteredString(font, txt, cx, y, cor);
	}
}
