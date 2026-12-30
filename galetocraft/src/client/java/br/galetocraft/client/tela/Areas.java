package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * O que se toca numa tela. A cada desenho a tela diz de novo onde está cada coisa ({@link #comecar}, {@link #por}); daqui saem
 * o clique com som, o Tab e as setas que andam de uma para outra, o Enter e o espaço que acionam (com Shift, valem o botão
 * direito), e o contorno dourado em quem foi escolhido pelo teclado. {@link TelaBase} já entrega o mouse e as teclas.
 * <p>
 * Quem anda pelo teclado vê os mesmos brilhos e as mesmas dicas de quem usa o mouse: a tela desenha com o ponteiro em
 * {@link #ponteiroX} e {@link #ponteiroY}.
 */
final class Areas {
	/** O que se arrasta com o mouse apertado: recebe onde ele está ao apertar e a cada passo. */
	interface Puxar {
		void ate(double mx, double my);
	}

	/** O que não é um retângulo (uma pluma do leque): diz se este ponto está nela. */
	interface Forma {
		boolean tem(double mx, double my);
	}

	/**
	 * @param direito o que o botão direito faz, se for outra coisa
	 * @param puxar   a coisa se arrasta, e o teclado não para nela
	 * @param segura  o botão que só vale segurando, com o mouse ou com o Enter
	 * @param som     null = quem aciona cuida do som
	 * @param lista   a lista em que ela é uma linha
	 * @param forma   null = o retângulo; senão ele é só onde o teclado mostra a escolha
	 */
	private record Area(String nome, int x, int y, int w, int h, @Nullable Runnable acao, @Nullable Runnable direito, @Nullable Puxar puxar,
			@Nullable Segurar segura, @Nullable SoundEvent som, @Nullable Rolagem lista, @Nullable Forma forma) {
		boolean dentro(double mx, double my) {
			return forma == null ? mx >= x && mx < x + w && my >= y && my < y + h : forma.tem(mx, my);
		}

		boolean acionar(Runnable qual) {
			if (som != null)
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(som, 1));
			agir(qual);
			return true;
		}
	}

	private final List<Area> areas = new ArrayList<>();
	private final Set<String> soltas = new HashSet<>();
	/** O nome de quem o teclado escolheu; null enquanto a pessoa usa o mouse. */
	private @Nullable String escolhida;
	/** O meio da escolhida, como estava no desenho anterior. Sem escolhida (a lista acabou de rolar), ela vai ser quem estiver ali. */
	private int @Nullable [] ponto;
	private @Nullable Rolagem lista;
	private @Nullable Area puxada;
	/** O Enter está embaixo: enquanto ele não solta, as repetições dele não contam. */
	private boolean enter;
	/** O que toda tela tem, posto e desenhado depois do resto ({@link TelaBase} diz o quê). */
	private final Moldura moldura;
	/** Uma ação está rodando agora: a tela que nascer dela saiu desta página. */
	private static boolean agindo;

	interface Moldura {
		void por(GuiGraphics g);
	}

	Areas(Moldura moldura) {
		this.moldura = moldura;
	}

	/** Uma tela que nasce agora foi aberta por um clique ou por uma tecla da tela de antes? */
	static boolean agindo() {
		return agindo;
	}

	/** Roda isto como o clique de um botão desta página: a tela que nascer daí sabe voltar para cá. */
	static void agir(Runnable qual) {
		final boolean antes = agindo;
		agindo = true;
		try {
			qual.run();
		} finally {
			agindo = antes;
		}
	}

	/** No começo de cada desenho. */
	void comecar() {
		final Area a = achar(escolhida);
		if (a != null)
			ponto = new int[] { a.x + a.w / 2, a.y + a.h / 2 };
		else if (escolhida != null)
			mouse();
		areas.clear();
		soltas.clear();
		lista = null;
		Terreiro.ondeADica = Terreiro.linha = null;
	}

	/** O que vem daqui até {@code lista(null)} são linhas desta lista: na beira dela, a seta do teclado rola em vez de sair. */
	void lista(@Nullable Rolagem qual) {
		lista = qual;
	}

	/** Mais uma coisa de tocar. O nome não muda de um desenho para o outro. Devolve se ela está acesa agora (mouse ou teclado). */
	boolean por(String nome, int x, int y, int w, int h, int mx, int my, Runnable acao) {
		return por(nome, x, y, w, h, mx, my, acao, null);
	}

	/** Igual, com outra ação no botão direito do mouse. */
	boolean por(String nome, int x, int y, int w, int h, int mx, int my, Runnable acao, @Nullable Runnable direito) {
		return por(new Area(nome, x, y, w, h, acao, direito, null, null, SoundEvents.UI_BUTTON_CLICK.value(), lista, null), mx, my);
	}

	/** Uma coisa que não é um retângulo: o mouse vale em toda a forma, e o teclado mostra a escolha no retângulo. */
	boolean por(String nome, int x, int y, int w, int h, int mx, int my, Forma forma, Runnable acao) {
		return por(new Area(nome, x, y, w, h, acao, null, null, null, SoundEvents.UI_BUTTON_CLICK.value(), lista, forma), mx, my);
	}

	/** Um botão de segurar. */
	boolean por(String nome, int x, int y, int w, int h, int mx, int my, Segurar segura) {
		return por(new Area(nome, x, y, w, h, null, null, null, segura, null, lista, null), mx, my);
	}

	/** Uma coisa que só se lê: não faz nada nem barulho, mas o teclado para nela e a dica dela aparece. */
	boolean ler(String nome, int x, int y, int w, int h, int mx, int my) {
		return por(new Area(nome, x, y, w, h, () -> {}, null, null, null, null, lista, null), mx, my);
	}

	/** Igual a {@link #ler}, para o que está espalhado e não em linhas, como os pontos de um mapa: dali a seta do teclado vai ao mais perto. */
	boolean solta(String nome, int x, int y, int w, int h, int mx, int my) {
		soltas.add(nome);
		return ler(nome, x, y, w, h, mx, my);
	}

	private boolean por(Area a, int mx, int my) {
		areas.add(a);
		final boolean acesa = acesa(a, mx, my);
		if (acesa)
			Terreiro.linha = a.w > 2 * a.h ? new int[] { a.y, a.y + a.h } : null;
		return acesa;
	}

	/** Esta coisa, já posta, está acesa? */
	boolean acesa(String nome, int mx, int my) {
		final Area a = achar(nome);
		return a != null && acesa(a, mx, my);
	}

	private boolean acesa(Area a, int mx, int my) {
		return escolhida == null ? a.dentro(mx, my) : a.nome.equals(escolhida);
	}

	/** Uma coisa que se arrasta: a espiga da rolagem, o galeto que gira. */
	void puxavel(String nome, int x, int y, int w, int h, Puxar puxar) {
		areas.add(new Area(nome, x, y, w, h, null, null, puxar, null, null, null, null));
	}

	/** O som da última coisa posta, no lugar do clique. */
	void som(@Nullable SoundEvent som) {
		final Area a = areas.removeLast();
		areas.add(new Area(a.nome, a.x, a.y, a.w, a.h, a.acao, a.direito, a.puxar, a.segura, som, a.lista, a.forma));
	}

	/** A última coisa posta é papel: soa como folha virando. */
	void folha() {
		som(SoundEvents.BOOK_PAGE_TURN);
	}

	/** Onde a tela desenha o ponteiro: o mouse ou, andando pelo teclado, o meio da escolhida. Depois de {@link #comecar}. */
	int ponteiroX(int mx) {
		return ponto == null ? mx : ponto[0];
	}

	int ponteiroY(int my) {
		return ponto == null ? my : ponto[1];
	}

	/**
	 * O contorno de quem está escolhido pelo teclado: chame depois de desenhar tudo e antes da dica. Se a escolhida sumiu (a
	 * lista rolou, a página virou), passa a ser a mais perto de onde ela estava.
	 */
	void contorno(GuiGraphics g) {
		moldura.por(g);
		final Area a = aqui();
		if (a == null)
			return;
		escolhida = a.nome;
		g.renderOutline(a.x - 1, a.y - 1, a.w + 2, a.h + 2, TelaBase.OURO);
	}

	/** A escolhida ou, se ela sumiu, a mais perto de onde ela estava. */
	private @Nullable Area aqui() {
		final Area a = achar(escolhida);
		return a != null || ponto == null ? a
				: areas.stream().filter(b -> b.puxar == null).min(Comparator.comparingDouble(b -> Math.hypot(b.x + b.w / 2 - ponto[0], b.y + b.h / 2 - ponto[1]))).orElse(null);
	}

	/** Esta coisa está escolhida pelo teclado? (para mostrar a dica dela sem o mouse) */
	boolean escolhida(String nome) {
		return nome.equals(escolhida);
	}

	private @Nullable Area achar(@Nullable String nome) {
		return areas.stream().filter(a -> a.nome.equals(nome)).findFirst().orElse(null);
	}

	/** O mouse andou: quem manda é ele. */
	void mouse() {
		escolhida = null;
		ponto = null;
	}

	/** O teclado parte do que está neste ponto: quem sai da caixa de escrever segue para a coisa seguinte. */
	void daqui(double mx, double my) {
		areas.reversed().stream().filter(a -> a.dentro(mx, my)).findFirst().ifPresent(a -> escolhida = a.nome);
	}

	/** A de cima é a que vale (a última desenhada). */
	boolean clicar(double mx, double my) {
		return clicar(mx, my, 0);
	}

	/** Igual; o botão direito só muda alguma coisa onde há ação para ele. */
	boolean clicar(double mx, double my, int botao) {
		mouse();
		final List<Area> aqui = areas.reversed().stream().filter(a -> a.dentro(mx, my)).toList();
		for (Area a : aqui)
			if (botao == 1 && a.direito != null)
				return a.acionar(a.direito);
		if (aqui.isEmpty())
			return false;
		final Area a = aqui.getFirst();
		if (a.puxar == null)
			return apertar(a, mx, my);
		puxada = a;
		return arrastar(mx, my);
	}

	private static boolean apertar(Area a, double mx, double my) {
		return a.segura != null ? a.segura.clicar(mx, my) : a.acionar(a.acao);
	}

	/** O mouse andou com o botão apertado. */
	boolean arrastar(double mx, double my) {
		if (puxada != null)
			puxada.puxar.ate(mx, my);
		return puxada != null;
	}

	/** O botão do mouse, ou o Enter, subiu. */
	void soltar() {
		puxada = null;
		enter = false;
		for (Area a : areas)
			if (a.segura != null)
				a.segura.soltar();
	}

	/** Esta coisa está sendo arrastada agora? */
	boolean puxando(String nome) {
		return puxada != null && puxada.nome.equals(nome);
	}

	boolean tecla(KeyEvent e) {
		final List<Area> anda = areas.stream().filter(a -> a.puxar == null).toList();
		if (anda.isEmpty())
			return false;
		if (e.isSelection()) {
			final Area a = achar(escolhida);
			final boolean repetida = enter;
			enter = a != null;
			if (a == null || repetida)
				return a != null;
			return e.hasShiftDown() && a.direito != null ? a.acionar(a.direito) : apertar(a, a.x + a.w / 2.0, a.y + a.h / 2.0);
		}
		final Area aqui = aqui();
		final Area vai;
		if (e.isCycleFocus()) {
			final int passo = e.hasShiftDown() ? -1 : 1;
			vai = anda.get(aqui == null ? passo > 0 ? 0 : anda.size() - 1 : Math.floorMod(anda.indexOf(aqui) + passo, anda.size()));
		} else if (e.isUp() || e.isDown() || e.isLeft() || e.isRight()) {
			final int desce = e.isDown() ? 1 : e.isUp() ? -1 : 0;
			if (desce != 0 && aqui != null && aqui.lista != null && anda.stream().noneMatch(a -> a.lista == aqui.lista && desce * (a.y - aqui.y) > 0) && aqui.lista.anda(desce)) {
				escolhida = null; // quem ficar no lugar dela, no próximo desenho
				return true;
			}
			vai = aqui == null ? anda.getFirst() : vizinha(anda, aqui, e.isRight() ? 1 : e.isLeft() ? -1 : 0, desce);
		} else
			return false;
		if (vai != null)
			escolhida = vai.nome;
		return true;
	}

	/** A mais perto naquela direção; andar de lado custa mais do que ir reto. Null se não há nenhuma. */
	private @Nullable Area vizinha(List<Area> anda, Area de, int dx, int dy) {
		final List<Area> la = anda.stream().filter(a -> a != de && reto(de, a, dx, dy) > 0).toList();
		final Optional<Area> perto = !soltas.contains(de.nome) ? Optional.empty()
				: la.stream().filter(a -> lado(de, a, dx) <= reto(de, a, dx, dy)).min(Comparator.comparingDouble(a -> Math.hypot(reto(de, a, dx, dy), lado(de, a, dx))));
		return perto.or(() -> la.stream().min(Comparator.comparingInt(a -> reto(de, a, dx, dy) + 3 * lado(de, a, dx)))).orElse(null);
	}

	private static int reto(Area de, Area a, int dx, int dy) {
		return dx * (2 * a.x + a.w - 2 * de.x - de.w) + dy * (2 * a.y + a.h - 2 * de.y - de.h);
	}

	private static int lado(Area de, Area a, int dx) {
		return dx != 0 ? Math.abs(2 * a.y + a.h - 2 * de.y - de.h) : Math.abs(2 * a.x + a.w - 2 * de.x - de.w);
	}

	/** Para a tela que usa o Enter fora das áreas: ele desceu agora? As repetições não contam, nem para a área que se escolher no meio delas. */
	boolean enter() {
		final boolean agora = !enter;
		enter = true;
		return agora;
	}

	/** Quem o teclado escolheu, ou "". */
	String escolhida() {
		return escolhida == null ? "" : escolhida;
	}

	/** O teclado escolhe esta coisa, que já foi posta neste desenho. */
	void escolher(String nome) {
		escolhida = nome;
	}

	/** Para o teste automático: o meio de uma área pelo nome, ou null se ela não está na tela. */
	double @Nullable [] meio(String nome) {
		final Area a = achar(nome);
		return a == null ? null : new double[] { a.x + a.w / 2.0, a.y + a.h / 2.0 };
	}

	/** Para o teste automático: o que se toca agora, cada coisa com x, y, largura e altura. */
	Map<String, int[]> todas() {
		final Map<String, int[]> m = new LinkedHashMap<>();
		areas.stream().filter(a -> a.puxar == null).forEach(a -> m.put(a.nome, new int[] { a.x, a.y, a.w, a.h }));
		return m;
	}
}
