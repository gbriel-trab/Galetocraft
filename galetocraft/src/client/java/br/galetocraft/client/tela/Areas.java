package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * O que se toca numa tela. A cada desenho a tela diz de novo onde está cada coisa ({@link #comecar}, {@link #por}); daqui saem
 * o clique com som, o Tab e as setas que andam de uma para outra, o Enter e o espaço que acionam, e o contorno dourado em
 * quem foi escolhido pelo teclado. {@link TelaBase} já entrega o mouse e as teclas.
 */
final class Areas {
	private record Area(String nome, int x, int y, int w, int h, Runnable acao) {
		boolean dentro(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final List<Area> areas = new ArrayList<>();
	/** O nome de quem o teclado escolheu; null enquanto a pessoa usa o mouse. */
	private @Nullable String escolhida;

	/** No começo de cada desenho. */
	void comecar() {
		areas.clear();
	}

	/** Mais uma coisa de tocar. O nome não muda de um desenho para o outro. Devolve se ela está acesa agora (mouse ou teclado). */
	boolean por(String nome, int x, int y, int w, int h, int mx, int my, Runnable acao) {
		final Area a = new Area(nome, x, y, w, h, acao);
		areas.add(a);
		return escolhida == null ? a.dentro(mx, my) : nome.equals(escolhida);
	}

	/** O contorno de quem está escolhido pelo teclado: chame depois de desenhar tudo e antes da dica. */
	void contorno(GuiGraphics g) {
		final Area a = achar(escolhida);
		if (a != null)
			g.renderOutline(a.x - 1, a.y - 1, a.w + 2, a.h + 2, TelaBase.OURO);
	}

	/** Esta coisa está escolhida pelo teclado? (para mostrar a dica dela sem o mouse) */
	boolean escolhida(String nome) {
		return nome.equals(escolhida);
	}

	/** A pessoa está escolhendo pelo teclado (e não pelo mouse)? */
	boolean peloTeclado() {
		return escolhida != null;
	}

	private @Nullable Area achar(@Nullable String nome) {
		return areas.stream().filter(a -> a.nome.equals(nome)).findFirst().orElse(null);
	}

	private static boolean acionar(@Nullable Area a) {
		if (a == null)
			return false;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
		a.acao.run();
		return true;
	}

	/** A de cima é a que vale (a última desenhada). */
	boolean clicar(double mx, double my) {
		escolhida = null;
		return acionar(areas.stream().filter(a -> a.dentro(mx, my)).reduce((antes, depois) -> depois).orElse(null));
	}

	boolean tecla(KeyEvent e) {
		if (areas.isEmpty())
			return false;
		final Area aqui = achar(escolhida);
		if (e.isConfirmation() || e.isSelection())
			return acionar(aqui);
		final Area vai;
		if (e.isCycleFocus()) {
			final int passo = e.hasShiftDown() ? -1 : 1;
			vai = areas.get(aqui == null ? passo > 0 ? 0 : areas.size() - 1 : Math.floorMod(areas.indexOf(aqui) + passo, areas.size()));
		} else if (e.isUp() || e.isDown() || e.isLeft() || e.isRight())
			vai = aqui == null ? areas.getFirst() : vizinha(aqui, e.isRight() ? 1 : e.isLeft() ? -1 : 0, e.isDown() ? 1 : e.isUp() ? -1 : 0);
		else
			return false;
		if (vai != null)
			escolhida = vai.nome;
		return true;
	}

	/** A mais perto naquela direção; andar de lado custa mais do que ir reto. Null se não há nenhuma. */
	private @Nullable Area vizinha(Area de, int dx, int dy) {
		return areas.stream().filter(a -> a != de && reto(de, a, dx, dy) > 0).min(Comparator.comparingInt(a -> reto(de, a, dx, dy) + 3 * lado(de, a, dx))).orElse(null);
	}

	private static int reto(Area de, Area a, int dx, int dy) {
		return dx * (2 * a.x + a.w - 2 * de.x - de.w) + dy * (2 * a.y + a.h - 2 * de.y - de.h);
	}

	private static int lado(Area de, Area a, int dx) {
		return dx != 0 ? Math.abs(2 * a.y + a.h - 2 * de.y - de.h) : Math.abs(2 * a.x + a.w - 2 * de.x - de.w);
	}

	/** Para o teste automático: o meio de uma área pelo nome, ou null se ela não está na tela. */
	double @Nullable [] meio(String nome) {
		final Area a = achar(nome);
		return a == null ? null : new double[] { a.x + a.w / 2.0, a.y + a.h / 2.0 };
	}
}
