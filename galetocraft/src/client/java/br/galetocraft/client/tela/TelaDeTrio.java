package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Antes de uma luta em que se sabe quem vem: em cima, o trio do outro lado; embaixo, os galetos de quem joga (Bando e Plantel), para escolher
 * até três, na ordem em que entram. Com um deles aceso, as cartas de cima dizem quem bate forte em quem.
 */
public abstract class TelaDeTrio extends TelaBase {
	static final int LARGURA = 380, ALTURA = 216, CARTA_A = 80, VAGA = 33;
	private static final int CARTA_L = 94, CELULA = 28, COLUNAS = 8, FIGURA = 24;

	private final List<UUID> time = new ArrayList<>();
	private int fila;

	TelaDeTrio(Component titulo) {
		super(titulo);
	}

	EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA : EquipeTreinador.de(minecraft.player);
	}

	/** Quem vai, na ordem em que entra. */
	final List<Guardado> vao() {
		final EquipeTreinador eq = equipe();
		return time.stream().map(eq::achar).filter(java.util.Objects::nonNull).toList();
	}

	@Override
	protected void init() {
		// já vem com os três da frente do Bando: quem não quer pensar só confirma
		if (time.isEmpty())
			equipe().equipe().stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).forEach(g -> time.add(g.id()));
	}

	@Override
	public void tick() {
		final EquipeTreinador eq = equipe();
		time.removeIf(id -> eq.achar(id) == null);
	}

	// ---------------------------------------------------------------- onde fica cada coisa

	final int x0() {
		return (width - LARGURA) / 2;
	}

	final int y0() {
		return (height - altura()) / 2 + 6;
	}

	int altura() {
		return ALTURA;
	}

	/** Um espaço a mais entre as cartas e o time, para quem tem o que escrever ali. */
	int faixa() {
		return 0;
	}

	/** Quantas fileiras de galetos a grade mostra de uma vez. */
	int linhas() {
		return 3;
	}

	private int cartaX(int i) {
		return x0() + 82 + i * (CARTA_L + 2);
	}

	private int baixo() {
		return y0() + 14 + CARTA_A + 8 + faixa();
	}

	final int vagaX(int i) {
		return x0() + 14 + i * (VAGA + 2);
	}

	final int vagaY() {
		return baixo() + 12;
	}

	/** O botão de lutar, embaixo do time: com a grade inteira sobra uma linha entre os dois. */
	final int botaoY() {
		return vagaY() + VAGA + (linhas() < 3 ? 4 : 24);
	}

	private int gradeX() {
		return x0() + LARGURA - 16 - COLUNAS * CELULA;
	}

	private int gradeY() {
		return baixo() + 12;
	}

	/** Para o teste automático: o meio da vaga i do time, da célula i da grade ou do botão de lutar. */
	public int[] testeOnde(String parte, int i) {
		return switch (parte) {
			case "vaga" -> new int[] { vagaX(i) + VAGA / 2, vagaY() + VAGA / 2 };
			case "galeto" -> new int[] { gradeX() + i % COLUNAS * CELULA + CELULA / 2, gradeY() + (i / COLUNAS - fila) * CELULA + CELULA / 2 };
			default -> new int[] { vagaX(1) + VAGA / 2, botaoY() + 10 };
		};
	}

	public List<UUID> testeTime() {
		return List.copyOf(time);
	}

	// ---------------------------------------------------------------- desenho

	/** As cartas do trio, as três vagas e a grade. Devolve o galeto aceso, para a {@link #dica}. */
	final @Nullable Guardado escolha(GuiGraphics g, List<Especie> trio, int mx, int my) {
		final int x = x0(), b = baixo();
		g.fill(x + 12, b - 5, x + LARGURA - 12, b - 4, 0x70000000);
		g.fill(x + 12, b - 4, x + LARGURA - 12, b - 3, 0x28FFE8C8);
		g.drawString(font, Textos.s("noite.tela.seu_time"), x + 14, b + 1, Terreiro.DOURADO, true);
		final String escolha = Textos.s("noite.tela.escolha");
		g.drawString(font, escolha, x + LARGURA - 16 - font.width(escolha), b + 1, Terreiro.SUAVE, true);
		final Guardado noTime = seuTime(g, mx, my), naGrade = grade(g, mx, my), olhado = noTime == null ? naGrade : noTime;
		for (int i = 0; i < trio.size(); i++)
			carta(g, trio.get(i), cartaX(i), y0() + 14, olhado);
		return olhado;
	}

	/** Um dos três do outro lado. Com um galeto seu aceso, a carta diz quem bate forte em quem. */
	private void carta(GuiGraphics g, Especie e, int x, int y, @Nullable Guardado olhado) {
		g.fill(x, y, x + CARTA_L, y + CARTA_A, 0x66140A04);
		g.renderOutline(x, y, CARTA_L, CARTA_A, COR_BORDA_FRACA);
		figura(g, e.id(), x + (CARTA_L - 42) / 2, y + 2, 42, 0xFFFFFFFF);
		g.drawCenteredString(font, e.nome(), x + CARTA_L / 2, y + 46, Terreiro.TEXTO);
		int ly = y + (e.elementos().size() == 1 ? 61 : 57);
		for (Elemento el : e.elementos().subList(0, Math.min(2, e.elementos().size()))) {
			final String nome = el.nome(Lingua.daTela()), sprite = LivroAntigo.spriteElemento(el);
			final int w = font.width(nome) + (sprite == null ? 0 : 14), ex = x + (CARTA_L - w) / 2;
			if (sprite != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sprite), ex, ly - 2, 12, 12);
			g.drawString(font, nome, ex + w - font.width(nome), ly, LivroAntigo.misturar(0xFF000000 | el.cor, 0xFFFFF0D8, 0.35), true);
			ly += 11;
		}
		if (olhado == null)
			return;
		final Especie meu = DadosGaletocraft.get().especie(olhado.especie());
		if (forte(meu, e))
			g.drawString(font, "▲", x + 5, y + 5, 0xFF7DDC5A, true);
		if (forte(e, meu))
			g.drawString(font, "▼", x + CARTA_L - 12, y + 5, 0xFFFF6A4A, true);
	}

	/** Algum elemento de {@code a} bate forte em {@code b}? */
	private static boolean forte(Especie a, Especie b) {
		return a.elementos().stream().anyMatch(e -> Regras.multiplicadorElemental(DadosGaletocraft.get(), e, b) > 1);
	}

	/** Põe na luta ou tira dela. */
	private void alternar(UUID id) {
		if (!time.remove(id) && time.size() < GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
			time.add(id);
	}

	/** As três vagas. Devolve quem está aceso. */
	private @Nullable Guardado seuTime(GuiGraphics g, int mx, int my) {
		final EquipeTreinador eq = equipe();
		Guardado aceso = null;
		for (int i = 0; i < GerenciadorRinhas.TAMANHO_EQUIPE_RINHA; i++) {
			final int vx = vagaX(i), vy = vagaY();
			final Guardado q = i < time.size() ? eq.achar(time.get(i)) : null;
			final boolean sobre = q != null && toque.por("vaga" + i, vx, vy, VAGA, VAGA, mx, my, () -> alternar(q.id()));
			if (sobre)
				aceso = q;
			g.fill(vx, vy, vx + VAGA, vy + VAGA, sobre ? COR_CARTAO_SOBRE : 0x88140A04);
			g.renderOutline(vx, vy, VAGA, VAGA, q == null ? COR_BORDA_FRACA : COR_BORDA);
			if (q != null)
				figura(g, q.especie(), vx + 3, vy + 3, VAGA - 6, 0xFFFFFFFF);
			g.drawString(font, String.valueOf(i + 1), vx + 3, vy + VAGA - 10, q == null ? Terreiro.APAGADO : Terreiro.DOURADO, true);
		}
		return aceso;
	}

	/** O Bando e o Plantel. Devolve quem está aceso. */
	private @Nullable Guardado grade(GuiGraphics g, int mx, int my) {
		final List<Guardado> todos = equipe().todos();
		Guardado aceso = null;
		fila = rolagem.medir((todos.size() + COLUNAS - 1) / COLUNAS, linhas());
		final int gx = gradeX(), gy = gradeY(), bando = equipe().equipe().size();
		g.renderOutline(gx - 1, gy - 1, COLUNAS * CELULA + 2, linhas() * CELULA + 2, 0xFF1A0E08);
		toque.lista(rolagem);
		for (int i = 0; i < COLUNAS * linhas(); i++) {
			final int k = fila * COLUNAS + i, cx = gx + i % COLUNAS * CELULA, cy = gy + i / COLUNAS * CELULA;
			final Guardado q = k < todos.size() ? todos.get(k) : null;
			final int vez = q == null ? -1 : time.indexOf(q.id());
			final boolean sobre = q != null && toque.por("galeto" + k, cx, cy, CELULA, CELULA, mx, my, () -> alternar(q.id()));
			if (sobre)
				aceso = q;
			// os do Bando moram num pano mais claro; o resto é do Plantel
			g.fill(cx, cy, cx + CELULA - 1, cy + CELULA - 1, sobre ? COR_CARTAO_SOBRE : k < bando ? 0xFF4A3220 : 0x77140A04);
			if (q == null)
				continue;
			figura(g, q.especie(), cx + 1, cy + 1, FIGURA + 1, vez >= 0 ? 0xFF9A8A78 : 0xFFFFFFFF);
			if (vez >= 0) {
				g.renderOutline(cx, cy, CELULA - 1, CELULA - 1, COR_BORDA);
				g.fill(cx + CELULA - 11, cy + CELULA - 12, cx + CELULA - 2, cy + CELULA - 2, 0xFFB07A1E);
				g.drawString(font, String.valueOf(vez + 1), cx + CELULA - 9, cy + CELULA - 11, 0xFFFFF4E0, false);
			}
		}
		toque.lista(null);
		if (rolagem.ate() > 0)
			rolagem.espiga(g, toque, gx + COLUNAS * CELULA + 3, gy, linhas() * CELULA);
		return aceso;
	}

	/**
	 * Quem é este galeto, com que golpes ele vai e contra quem é bom ou ruim.
	 *
	 * @param nivel o nível com que ele luta; 0 = o dele
	 */
	final List<FormattedCharSequence> dica(Guardado q, List<Especie> trio, int nivel) {
		final List<FormattedCharSequence> d = new ArrayList<>(Galinheiro.dica(font, q));
		final Especie e = DadosGaletocraft.get().especie(q.especie());
		final Individuo la = q.individuo().copia(); // como ele vai lutar: no nível de lá e com o golpe do compadre
		if (nivel > 0)
			la.definirNivel(nivel);
		final List<Golpe> golpes = Aprendizado.get().equipados(e.numero(), la);
		d.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("noite.tela.golpes",
				golpes.stream().filter(x -> !"concentracao".equals(x.id())).map(x -> x.nome(Lingua.daTela())).collect(Collectors.joining(", ")))));
		final String vence = trio.stream().filter(o -> forte(e, o)).map(Especie::nome).collect(Collectors.joining(", ")),
				teme = trio.stream().filter(o -> forte(o, e)).map(Especie::nome).collect(Collectors.joining(", "));
		if (!vence.isEmpty())
			d.addAll(Galinheiro.frase(font, 0x7DDC5A, Component.literal("▲ ").append(Textos.t("noite.tela.vence", vence))));
		if (!teme.isEmpty())
			d.addAll(Galinheiro.frase(font, 0xFF8A6A, Component.literal("▼ ").append(Textos.t("noite.tela.teme", teme))));
		return d;
	}
}
