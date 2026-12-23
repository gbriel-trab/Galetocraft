package br.galetocraft.teste.cena;

import java.util.function.Consumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.meta.Caderneta.Meta;

/** O mouse em pontos da tela, trocar a língua e o tamanho da janela, e perguntar da caderneta: o que as cenas dos laços repetem. */
@SuppressWarnings("UnstableApiUsage")
final class Ponteiro {
	private Ponteiro() {}

	static void mover(Palco palco, double... onde) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth());
		palco.contexto.getInput().setCursorPos(onde[0] * e + 0.5, onde[1] * e + 0.5);
		palco.esperar(1);
	}

	static void clicar(Palco palco, double... onde) {
		mover(palco, onde);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(2);
	}

	/** Segura o botão do mouse ali por estes ticks. */
	static void segurar(Palco palco, int ticks, double... onde) {
		mover(palco, onde);
		palco.contexto.getInput().holdMouseFor(0, ticks);
		palco.esperar(1);
	}

	static int[] tela(Palco palco) {
		return palco.noCliente(mc -> new int[] { mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight() });
	}

	/** Roda as fotos numa janela de 1920×1080 e volta para a de antes. */
	static void telaGrande(Palco palco, Runnable fotos) {
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(3);
		fotos.run();
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(3);
	}

	/** Roda com o jogo em inglês e volta. */
	static void emIngles(Palco palco, Consumer<Palco> oQue) {
		final String antes = lingua(palco, "en_us");
		oQue.accept(palco);
		lingua(palco, antes);
	}

	private static String lingua(Palco palco, String nova) {
		final String antes = palco.noCliente(mc -> mc.options.languageCode);
		final var recarga = palco.noCliente(mc -> {
			mc.options.languageCode = nova;
			mc.getLanguageManager().setSelected(nova);
			return mc.reloadResourcePacks();
		});
		palco.contexto.waitFor(mc -> recarga.isDone() && mc.getOverlay() == null, 2400);
		return antes;
	}

	static boolean feita(Palco palco, Meta m) {
		return palco.noServidor(p -> p.getAdvancements().getOrStartProgress(
				p.level().getServer().getAdvancements().get(GaletocraftMod.id("caderneta/" + m.id()))).isDone());
	}
}
