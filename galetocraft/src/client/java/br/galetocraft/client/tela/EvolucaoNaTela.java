package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.golpe.Evoluindo;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * O que a tela mostra da evolução, que acontece toda no mundo ({@link Evoluindo}): o botão "Evoluir" fecha a tela e manda começar; depois do
 * estouro, uma faixa no alto diz em quem ele virou, a raridade nova e os golpes que aprendeu. O jogo não para, e nada precisa ser fechado.
 */
public final class EvolucaoNaTela {
	/** Quanto a faixa espera depois do estouro, quanto fica e quanto leva para entrar e sair, em milésimos. */
	private static final int ESPERA = 350, FICA = 6500, PASSA = 300;
	private static Evolucao.@Nullable Virou faixa;
	private static long quando;

	private EvolucaoNaTela() {}

	public static void registrar() {
		Evoluindo.registrar();
		ClientPlayNetworking.registerGlobalReceiver(Evolucao.Comecou.TIPO, (c, ctx) -> Evoluindo.comecou(ctx.client(), c));
		ClientPlayNetworking.registerGlobalReceiver(Evolucao.Virou.TIPO, (v, ctx) -> {
			Evoluindo.virou(ctx.client(), v);
			if (v.nome().isEmpty())
				return;
			faixa = v;
			quando = System.currentTimeMillis() + ESPERA;
		});
		AoSair.registrar(() -> faixa = null);
		HudElementRegistry.addLast(GaletocraftMod.id("evolucao"), EvolucaoNaTela::desenhar);
	}

	/** O botão de toda tela: fecha e deixa a pessoa ver. */
	static void evoluir(Guardado g) {
		Minecraft.getInstance().setScreen(null);
		ClientPlayNetworking.send(new Evolucao.Evoluir(g.id()));
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		final Evolucao.Virou v = faixa;
		if (v == null || mc.player == null || mc.options.hideGui)
			return;
		final long t = System.currentTimeMillis() - quando;
		if (t < 0)
			return;
		final Especie para = DadosGaletocraft.get().especie(v.para());
		if (t > FICA || para == null) {
			faixa = null;
			return;
		}
		final float vista = Mth.clamp(Math.min(t, FICA - t) / (float) PASSA, 0, 1), desce = 1 - (1 - vista) * (1 - vista);
		final Font font = mc.font;
		final int cx = g.guiWidth() / 2, y = Math.round(Mth.lerp(desce, -44, 26));
		Terreiro.faixaTitulo(g, font, cx, y, Textos.s("evolucao.virou.tela", v.nome(), para.nome()), Terreiro.PANO_DOURADO);
		linha(g, font, cx, y + 20, Nomes.raridade(Textos.Lingua.daTela(), para.raridade()), Terreiro.DOURADO);
		final List<String> golpes = Aprendizado.get().porNivel(para.numero()).stream().filter(i -> v.golpes().contains(i.id())).map(Aprendizado.Item::nome).toList();
		if (!golpes.isEmpty())
			linha(g, font, cx, y + 34, LivroAntigo.caber(font, Textos.s(golpes.size() == 1 ? "evolucao.golpe" : "evolucao.golpes", String.join(" · ", golpes)), g.guiWidth() - 40), Terreiro.TEXTO);
	}

	private static void linha(GuiGraphics g, Font font, int cx, int y, String txt, int cor) {
		final int w = font.width(txt) + 10;
		g.fill(cx - w / 2, y - 2, cx + w / 2, y + 10, 0xC0140A04);
		g.drawCenteredString(font, txt, cx, y, cor);
	}

	/** O sinal de quem está pronto: a seta de evoluir, dourada, subindo e descendo no canto da cara dele. */
	static void sinal(GuiGraphics g, int x, int y) {
		final int pulo = Math.round(1.5f * Mth.sin(System.currentTimeMillis() % 6283 / 250f));
		Acoes.desenho(g, "evoluir", x, y + pulo, -1);
	}

	/** A faixa está no alto da tela? Os outros avisos do mod esperam. */
	static boolean mostrando() {
		return faixa != null;
	}

	/** Para as provas: o que a faixa diz agora (null = não está na tela). */
	public static Evolucao.@Nullable Virou testeFaixa() {
		return faixa;
	}
}
