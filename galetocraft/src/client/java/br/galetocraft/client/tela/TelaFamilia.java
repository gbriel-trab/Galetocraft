package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Familia;
import br.galetocraft.ninho.Familias;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O nome e a cor de uma família: dezesseis nomes prontos, oito cores e, se o mundo deixa, uma caixa para escrever outro. Abre sozinha
 * depois de nascer o primeiro neto (e espera a pessoa sossegar, {@link Sossego}) ou pela fita da {@link TelaLinhagem}.
 */
public class TelaFamilia extends TelaBase {
	private static final int LARGURA = 300, ALTURA = 196, COLUNAS = 4, NOME_L = 67, NOME_A = 15, COR_L = 28, COR_A = 13;

	/** O que chegou do servidor e espera a hora de aparecer. */
	private static Familias.@Nullable Oferecer oferta;

	private final @Nullable Screen pai;
	private final Guardado galeto;
	private final boolean podeEscrever;
	private String nome;
	private int cor;
	private EditBox caixa;

	public TelaFamilia(@Nullable Screen pai, Guardado galeto, boolean podeEscrever) {
		super(Textos.t("familia.titulo"));
		this.pai = pai;
		this.galeto = galeto;
		this.podeEscrever = podeEscrever;
		final Familia tem = galeto.linhagem().familia();
		this.nome = tem.tem() ? tem.nome() : "#" + Familia.PRONTOS.get(Math.floorMod(galeto.id().hashCode(), Familia.PRONTOS.size()));
		this.cor = tem.tem() ? tem.cor() : Math.floorMod(galeto.id().hashCode() / 31, Familia.CORES.length);
	}

	// ---------------------------------------------------------------- a hora de abrir

	/** Chegou do servidor (null = saiu do mundo). Quem pediu pela Linhagem não espera. */
	public static void ouvir(Minecraft mc, Familias.@Nullable Oferecer nova) {
		oferta = nova;
		if (mc.screen instanceof TelaLinhagem)
			abrir(mc, mc.screen);
	}

	public static void esperar(Minecraft mc) {
		if (oferta != null && mc.player != null && Sossego.agora())
			abrir(mc, null);
	}

	private static void abrir(Minecraft mc, @Nullable Screen pai) {
		final Familias.Oferecer esta = oferta;
		oferta = null;
		final Guardado g = esta == null || mc.player == null ? null : mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(esta.galeto());
		if (g != null)
			mc.setScreen(new TelaFamilia(pai, g, esta.podeEscrever()));
	}

	@Override
	public void onClose() {
		minecraft.setScreen(pai);
	}

	@Override
	protected void init() {
		final String antes = caixa != null ? caixa.getValue() : nome.startsWith("#") ? "" : nome;
		caixa = new EditBox(font, x0() + 16, y0() + 141, 150, 10, Textos.t("familia.escreva"));
		caixa.setBordered(false);
		caixa.setTextColor(Terreiro.TEXTO);
		caixa.setMaxLength(Apelidos.TAMANHO);
		caixa.setHint(Textos.t("familia.escreva"));
		caixa.setValue(antes);
		caixa.setResponder(txt -> {
			final String limpo = Apelidos.escrito(txt);
			if (!limpo.isEmpty())
				nome = limpo;
		});
		caixa.visible = podeEscrever;
		if (podeEscrever)
			addWidget(caixa);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private void escolher(String pronto) {
		nome = pronto;
		caixa.setValue("");
		caixa.setFocused(false);
		setFocused(null);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0(), cx = x + LARGURA / 2;
		final Lingua l = Lingua.daTela();
		final Familia esta = new Familia(nome, cor);
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, cx, y - 7, title.getString(), Terreiro.PANO_DOURADO);
		final List<FormattedCharSequence> pergunta = font.split(galeto.linhagem().familia().tem() ? Textos.t("familia.mudar") : Textos.t("familia.pergunta", Apelidos.nome(galeto)),
				LARGURA - 24);
		for (int i = 0; i < Math.min(2, pergunta.size()); i++)
			g.drawCenteredString(font, pergunta.get(i), cx, y + 13 + 10 * i - (pergunta.size() > 1 ? 0 : -5), Terreiro.SUAVE);
		// como vai ficar
		final String completo = esta.completo(l);
		faixa(g, font, cx, y + 36, completo, esta);

		final int gx = x + (LARGURA - COLUNAS * NOME_L - (COLUNAS - 1) * 3) / 2;
		for (int i = 0; i < Familia.PRONTOS.size(); i++) {
			final String este = "#" + Familia.PRONTOS.get(i);
			final int bx = gx + i % COLUNAS * (NOME_L + 3), by = y + 54 + i / COLUNAS * (NOME_A + 3);
			final boolean marcado = este.equals(nome), sobre = toque.por("nome." + Familia.PRONTOS.get(i), bx, by, NOME_L, NOME_A, mx, my, () -> escolher(este));
			Terreiro.botao(g, font, bx, by, NOME_L, NOME_A, new Familia(este, 0).curto(l), sobre || marcado, true);
			if (marcado)
				g.renderOutline(bx, by, NOME_L, NOME_A, COR_BORDA);
		}
		if (podeEscrever) {
			g.fill(x + 10, y + 135, x + 172, y + 153, 0xFF1A0E07);
			g.renderOutline(x + 10, y + 135, 162, 18, caixa.isFocused() || !nome.startsWith("#") ? COR_BORDA : COR_BORDA_FRACA);
			caixa.render(g, mx, my, tick);
		}
		// as cores, em duas filas ao lado da caixa (sem ela, no meio)
		final int px = podeEscrever ? x + LARGURA - 10 - 4 * (COR_L + 2) + 2 : cx - 2 * (COR_L + 2) + 1;
		for (int i = 0; i < Familia.CORES.length; i++) {
			final int qx = px + i % 4 * (COR_L + 2), qy = y + 129 + i / 4 * (COR_A + 2), k = i;
			final boolean sobre = toque.por("cor." + i, qx, qy, COR_L, COR_A, mx, my, () -> cor = k);
			g.fill(qx, qy, qx + COR_L, qy + COR_A, Familia.CORES[i]);
			g.renderOutline(qx, qy, COR_L, COR_A, sobre ? BRANCO : i == cor ? COR_BORDA : 0xFF1A0E08);
			if (i == cor)
				g.drawCenteredString(font, "✔", qx + COR_L / 2, qy + 3, BRANCO);
		}
		final int by = y + ALTURA - 28;
		botao(g, "confirmar", cx - 124, by, 160, 19, Textos.s("familia.confirmar"), true, mx, my, this::confirmar);
		botao(g, "depois", cx + 42, by, 82, 19, Textos.s(pai == null ? "familia.depois" : "tela.voltar"), true, mx, my, this::onClose);
		toque.contorno(g);
	}

	/** A faixa de uma família: o pano na cor dela, com o nome. Serve também à {@link TelaLinhagem}. */
	static int faixa(GuiGraphics g, net.minecraft.client.gui.Font font, int cx, int y, String txt, Familia de) {
		final int w = font.width(txt) + 10;
		Terreiro.flamula(g, font, cx - w / 2, y, w, 12, LivroAntigo.misturar(de.tinta(), 0xFF000000, 0.35), txt);
		return w;
	}

	private void confirmar() {
		ClientPlayNetworking.send(new Familias.Batizar(galeto.id(), nome, cor));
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
