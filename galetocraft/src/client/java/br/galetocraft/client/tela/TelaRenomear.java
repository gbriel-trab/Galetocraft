package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Renomear;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * O nome do galeto: a cara dele, uma caixa para escrever, dois apelidos com a cara da espécie para clicar, um dado que traz outros e
 * "Pronto". Abre já com o cursor na caixa. Quem quer desistir do nome volta ao da espécie com um clique.
 */
public class TelaRenomear extends TelaBase {
	private static final int LARGURA = 236, ALTURA = 146, CARA = 64;

	private final @Nullable Screen pai;
	private final UUID quem;
	private String nome;
	private EditBox caixa;
	/** Os dois apelidos à mostra. */
	private List<String> ideias = List.of();
	private final RandomSource sorte = RandomSource.create();

	public TelaRenomear(@Nullable Screen pai, Guardado galeto) {
		super(Textos.t("renomear.titulo"));
		this.pai = pai;
		this.quem = galeto.id();
		this.nome = galeto.memoria().nomeProprio();
	}

	private @Nullable Guardado galeto() {
		return minecraft == null || minecraft.player == null ? null : EquipeTreinador.de(minecraft.player).achar(quem);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(pai);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	@Override
	protected void init() {
		caixa = new EditBox(font, x0() + 90, y0() + 42, 104, 10, Textos.t("renomear.titulo"));
		caixa.setBordered(false);
		caixa.setTextColor(Terreiro.TEXTO);
		caixa.setMaxLength(Renomear.TAMANHO);
		caixa.setValue(nome);
		caixa.setResponder(t -> nome = t);
		addWidget(caixa);
	}

	@Override
	protected void setInitialFocus() {
		setInitialFocus(caixa);
	}

	/** O dado: um apelido com a cara da espécie na caixa, e mais dois à mostra. Quem já viu todos os dela tira também dos gerais. */
	private void sortear() {
		final Guardado q = galeto();
		if (q == null)
			return;
		final List<String> l = new ArrayList<>(Apelidos.daEspecie(Textos.Lingua.daTela(), q.especie()));
		if (l.size() < 4 || sorte.nextInt(4) == 0)
			for (String s : Textos.s("renomear.ideias").split(","))
				l.add(s.strip());
		l.remove(nome);
		l.removeAll(ideias);
		caixa.setValue(l.remove(sorte.nextInt(l.size())));
		mostrarIdeias(q);
	}

	private void mostrarIdeias(Guardado q) {
		final List<String> l = new ArrayList<>(Apelidos.daEspecie(Textos.Lingua.daTela(), q.especie()));
		l.remove(nome);
		while (l.size() > 2)
			l.remove(sorte.nextInt(l.size()));
		ideias = List.copyOf(l);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final Guardado q = galeto();
		if (q == null) {
			onClose();
			return;
		}
		if (ideias.isEmpty())
			mostrarIdeias(q);
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_DOURADO);
		g.fill(x + 12, y + 20, x + 12 + CARA, y + 20 + CARA, 0xFF1A0E07);
		g.renderOutline(x + 12, y + 20, CARA, CARA, COR_BORDA_FRACA);
		figura(g, q.especie(), x + 14, y + 22, CARA - 4, -1);
		g.drawString(font, Textos.s("renomear.como"), x + 86, y + 22, Terreiro.SUAVE, true);
		g.fill(x + 86, y + 36, x + 198, y + 56, 0xFF1A0E07);
		g.renderOutline(x + 86, y + 36, 112, 20, caixa.isFocused() ? COR_BORDA : COR_BORDA_FRACA);
		caixa.render(g, mx, my, tick);
		// sem nada escrito, ele se chama como a espécie
		if (caixa.getValue().isEmpty())
			g.drawString(font, Apelidos.chamado(q.especie(), ""), x + 90 + (caixa.isFocused() ? 6 : 0), y + 42, 0xFF8A6A48, false);
		final boolean sobreDado = toque.por("sortear", x + 202, y + 36, 22, 20, mx, my, this::sortear);
		Terreiro.botao(g, font, x + 202, y + 36, 22, 20, "", sobreDado, true);
		dado(g, x + 207, y + 40);
		if (sobreDado)
			Terreiro.dica(g, font, Galinheiro.frase(font, 0xFFF4E0, Textos.t("renomear.sortear")), mx, my);
		// um clique põe o apelido na caixa
		for (int i = 0; i < ideias.size(); i++) {
			final String ideia = ideias.get(i);
			botao(g, "ideia" + i, x + 86 + 70 * i, y + 61, 68, 16, font.plainSubstrByWidth(ideia, 64), true, mx, my, () -> caixa.setValue(ideia));
		}
		final String proprio = q.memoria().nomeProprio();
		if (!proprio.isEmpty())
			botao(g, "tirar", x + 86, y + 81, 138, 16, Textos.s("renomear.tirar", Apelidos.chamado(q.especie(), "")), true, mx, my, () -> {
				nome = "";
				confirmar();
			});
		else
			g.drawString(font, Textos.s("renomear.letras", Renomear.TAMANHO), x + 86, y + 84, Terreiro.APAGADO, false);
		botao(g, "pronto", x + 12, y + ALTURA - 30, LARGURA - 24, 20, Textos.s("nome.pronto"), true, mx, my, this::confirmar);
		toque.contorno(g);
	}

	/** Um dado de cinco pintas, de 12 por 12. */
	private static void dado(GuiGraphics g, int x, int y) {
		g.fill(x + 1, y, x + 11, y + 12, 0xFFFFF4E0);
		g.fill(x, y + 1, x + 12, y + 11, 0xFFFFF4E0);
		for (int[] p : new int[][] { { 2, 2 }, { 8, 2 }, { 5, 5 }, { 2, 8 }, { 8, 8 } })
			g.fill(x + p[0], y + p[1], x + p[0] + 2, y + p[1] + 2, 0xFF6E231B);
	}

	private void confirmar() {
		ClientPlayNetworking.send(new Renomear.Pedido(quem, Renomear.limpar(nome)));
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent tecla) {
		if (caixa.isFocused() && tecla.isConfirmation()) {
			confirmar();
			return true;
		}
		return super.keyPressed(tecla);
	}

	/** Para o teste automático: a caixa de escrever. */
	public EditBox testeCaixa() {
		return caixa;
	}
}
