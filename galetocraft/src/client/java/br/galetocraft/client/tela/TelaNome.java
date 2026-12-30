package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.NomeDeGuerra;
import br.galetocraft.captura.NomeDeGuerra.Escolha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.Facanha;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * A Torcida gritou um nome de guerra: uma tábua no pé da tela com o retrato do galeto, o nome, o que ele fez e as quatro
 * respostas (o nome gritado, um apelido com a cara da espécie, escrever outro, sem nome). O mundo continua à vista e nada para.
 * <p>
 * Abre sozinha, então espera a hora ({@link Sossego}). Esc adia: o nome volta depois da próxima Rinha ou quando
 * o jogador entrar de novo (quem guarda isso é o servidor, {@link NomeDeGuerra}).
 */
public class TelaNome extends TelaBase {
	private static final int LARGURA = 306, ALTURA = 98, RETRATO = 60, BOTAO_A = 18, MARGEM = 8, LINHAS = 2;

	/** O nome que chegou do servidor e espera a hora de aparecer. */
	private static NomeDeGuerra.Gritou gritado;

	/** Uma placa do pé da tábua: a chave dela, o que está escrito, o que explica quando está acesa e o que faz (null = apagada). */
	private record Placa(String chave, String texto, @Nullable Component dica, @Nullable Runnable acao) {
		Placa(String chave, @Nullable Component dica, @Nullable Runnable acao) {
			this(chave, Textos.s(chave), dica, acao);
		}
	}

	/** O apelido com a cara da espécie que esta tábua oferece: sempre o mesmo para o mesmo galeto. */
	private final String daEspecie;

	private final EquipeTreinador.Guardado galeto;
	private final Facanha facanha;
	private final boolean podeEscrever;
	private final long abriu = System.currentTimeMillis();
	private List<Placa> placas = List.of();
	private EditBox caixa;
	private boolean escrevendo;
	/** A barra, o chat e a mão somem enquanto a tábua está no lugar deles (como na Rinha). */
	private boolean guardouHud, hudAntes;
	private int vivas;

	public TelaNome(EquipeTreinador.Guardado galeto, Facanha facanha, boolean podeEscrever) {
		super(Textos.t("nome.gritou"));
		this.galeto = galeto;
		this.facanha = facanha;
		this.podeEscrever = podeEscrever;
		this.daEspecie = Apelidos.daEspecie(Textos.Lingua.daTela(), galeto.especie(), galeto.id().hashCode());
	}

	// ------------------------------------------------------------------ a hora de abrir

	/** Chegou um nome do servidor (ou null: saiu do mundo). */
	public static void ouvir(NomeDeGuerra.Gritou novo) {
		gritado = novo;
	}

	/** A cada tick: abre a tábua quando o jogador sossega. */
	public static void esperar(Minecraft mc) {
		if (gritado == null)
			return;
		if (mc.player == null || mc.screen instanceof TelaRinha) { // outra Rinha: o servidor grita de novo quando ela acabar
			gritado = null;
			return;
		}
		if (!Sossego.agora())
			return;
		final EquipeTreinador.Guardado g = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(gritado.galeto());
		final Facanha f = Facanha.de(gritado.facanha());
		if (g != null && f != null)
			mc.setScreen(new TelaNome(g, f, gritado.podeEscrever()));
		gritado = null;
	}

	// ------------------------------------------------------------------ a tábua

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return height - ALTURA - 6;
	}

	private int textoX() {
		return x0() + MARGEM + RETRATO + MARGEM;
	}

	private int textoL() {
		return LARGURA - RETRATO - 3 * MARGEM;
	}

	@Override
	protected void init() {
		final String antes = caixa == null ? "" : caixa.getValue();
		caixa = new EditBox(font, textoX() + 5, y0() + 26, textoL() - 10, 10, Textos.t("nome.caixa"));
		caixa.setBordered(false);
		caixa.setTextColor(Terreiro.TEXTO);
		caixa.setMaxLength(Apelidos.TAMANHO);
		caixa.setValue(antes);
		addWidget(caixa);
		escrever(escrevendo);
		if (!guardouHud) {
			hudAntes = minecraft.options.hideGui;
			minecraft.options.hideGui = true;
			guardouHud = true;
		}
	}

	@Override
	public void removed() {
		if (guardouHud)
			minecraft.options.hideGui = hudAntes;
		guardouHud = false;
		super.removed();
	}

	/** Troca entre as quatro respostas e a caixa de escrever. */
	private void escrever(boolean sim) {
		escrevendo = sim;
		caixa.visible = sim;
		caixa.setFocused(sim);
		setFocused(sim ? caixa : null);
		toque.mouse();
	}

	@Override
	public void tick() {
		// a gritaria: três vozes, uma atrás da outra
		if (vivas < 3)
			tocar(ModSons.VOZ, new float[] { 1.1f, 0.85f, 1.4f }[vivas++], 0.5f);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		// só o pé da tela escurece: o mundo continua à vista
		g.fillGradient(0, y0() - 34, width, height, 0x00000000, 0xC8000000);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final float falta = 1 - Math.min(1, (System.currentTimeMillis() - abriu) / 240f);
		g.pose().pushMatrix();
		g.pose().translate(0, falta * falta * (ALTURA + 20));

		final int x = x0(), y = y0(), tx = textoX(), tl = textoL();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final Especie esp = DadosGaletocraft.get().especie(galeto.especie());
		final String quem = Apelidos.chamado(galeto) + " " + galeto.individuo().sexo().simbolo + " "
				+ Textos.s("bando.nivel", galeto.individuo().nivel());
		Terreiro.flamula(g, font, x + MARGEM, y - 7, font.width(quem) + 10, 12, Terreiro.PANO_VERDE, quem);
		final String esc = Textos.s("nome.esc");
		g.drawString(font, esc, x + LARGURA - 4 - font.width(esc), y - 11, Terreiro.SUAVE, true);

		final int ry = y + MARGEM + 1;
		g.fill(x + MARGEM, ry, x + MARGEM + RETRATO, ry + RETRATO, 0xFF1A0E07);
		g.renderOutline(x + MARGEM, ry, RETRATO, RETRATO, Terreiro.DOURADO);
		// quase de frente: de lado, o bico e a crista de alguns saem da moldura
		retrato(g, galeto.especie(), x + MARGEM + 2, ry + 2, x + MARGEM + RETRATO - 2, ry + RETRATO - 2, x + MARGEM + RETRATO / 2 + 16, ry + 26);

		if (escrevendo)
			caixaDeEscrever(g, mx, my, tick, tx, y, tl);
		else
			grito(g, mx, my, tx, y, tl);
		toque.contorno(g);
		g.pose().popMatrix();
	}

	/** "A Torcida gritou: Teimoso!", o que ele fez e as quatro respostas. Com uma delas acesa, o que ela faz entra no lugar da história. */
	private void grito(GuiGraphics g, int mx, int my, int tx, int y, int tl) {
		g.drawString(font, title, tx, y + 10, Terreiro.SUAVE, true);
		final String nome = Textos.s("nome.grito." + Apelidos.sexo(galeto.individuo()), Apelidos.apelido(galeto.individuo(), facanha.apelido()));
		final int esc = font.width(nome) * 2 <= tl ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(tx, y + 22 + (esc == 2 ? 0 : 4));
		g.pose().scale(esc, esc);
		g.drawString(font, nome, 0, 0, Terreiro.DOURADO, true);
		g.pose().popMatrix();
		final Component inteiro = Apelidos.nome(galeto.especie(), galeto.individuo(), facanha.apelido());
		final List<Placa> l = new ArrayList<>();
		l.add(new Placa("nome.aceitar", Apelidos.apelido(galeto.individuo(), facanha.apelido()).getString(), Textos.t("nome.aceitar.dica", inteiro), () -> responder(Escolha.ACEITAR, "")));
		l.add(new Placa("nome.da_especie", daEspecie, Textos.t("nome.aceitar.dica", Apelidos.nome(galeto.especie(), galeto.individuo(), daEspecie)), () -> responder(Escolha.DA_ESPECIE, daEspecie)));
		if (podeEscrever)
			l.add(new Placa("nome.escrever", Textos.t("nome.escrever.dica", Apelidos.TAMANHO), () -> escrever(true)));
		l.add(new Placa("nome.recusar", Textos.t("nome.recusar.dica"), () -> responder(Escolha.RECUSAR, "")));
		final Component dica = placas(g, mx, my, l);
		linhas(g, dica == null ? facanha.historia() : dica, tx, y + 43, tl, dica == null ? Terreiro.TEXTO : Terreiro.SUAVE);
	}

	/** A caixa de texto, como o nome vai ficar e os dois botões. */
	private void caixaDeEscrever(GuiGraphics g, int mx, int my, float tick, int tx, int y, int tl) {
		g.drawString(font, Textos.t("nome.caixa"), tx, y + 10, Terreiro.SUAVE, true);
		g.fill(tx, y + 21, tx + tl, y + 39, 0xFF1A0E07);
		g.renderOutline(tx, y + 21, tl, 18, Terreiro.DOURADO);
		toque.por("nome.caixa", tx, y + 21, tl, 18, mx, my, () -> setFocused(caixa));
		caixa.render(g, mx, my, tick);
		final String nome = Apelidos.escrito(caixa.getValue());
		linhas(g, nome.isEmpty() ? Textos.t("nome.escrever.dica", Apelidos.TAMANHO)
				: Textos.t("nome.vai_ficar", Apelidos.nome(galeto.especie(), galeto.individuo(), nome)), tx, y + 45, tl, Terreiro.TEXTO);
		placas(g, mx, my, List.of(new Placa("nome.pronto", null, nome.isEmpty() ? null : this::pronto),
				new Placa("nome.voltar", null, () -> escrever(false))));
	}

	/** Texto em até {@link #LINHAS} linhas (a cena de teste confere que nenhum passa disso). */
	private void linhas(GuiGraphics g, Component texto, int x, int y, int largura, int cor) {
		final List<FormattedCharSequence> l = font.split(texto, largura);
		for (int i = 0; i < Math.min(LINHAS, l.size()); i++)
			g.drawString(font, l.get(i), x, y + i * 10, cor, true);
	}

	/** As placas lado a lado no pé da tábua: cada uma tem a largura do seu texto mais uma parte igual do que sobra. Devolve a dica da acesa. */
	private @Nullable Component placas(GuiGraphics g, int mx, int my, List<Placa> lista) {
		placas = lista;
		int sobra = LARGURA - 2 * MARGEM - 4 * (lista.size() - 1);
		for (Placa p : lista)
			sobra -= font.width(p.texto());
		int x = x0() + MARGEM;
		final int y = y0() + ALTURA - BOTAO_A - MARGEM + 1, fim = x0() + LARGURA - MARGEM;
		Component dica = null;
		for (int i = 0; i < lista.size(); i++) {
			final Placa p = lista.get(i);
			final String txt = p.texto();
			final int w = i == lista.size() - 1 ? fim - x : font.width(txt) + sobra / lista.size();
			if (botao(g, p.chave(), x, y, w, BOTAO_A, txt, p.acao() != null, mx, my, p.acao()))
				dica = p.dica();
			x += w + 4;
		}
		return dica;
	}

	// ------------------------------------------------------------------ as respostas

	private void pronto() {
		final String nome = Apelidos.escrito(caixa.getValue());
		if (!nome.isEmpty())
			responder(Escolha.ESCREVER, nome);
	}

	private void responder(Escolha escolha, String texto) {
		ClientPlayNetworking.send(new NomeDeGuerra.Resposta(galeto.id(), escolha, texto));
		minecraft.setScreen(null);
	}

	@Override
	public void onClose() {
		responder(Escolha.ADIAR, "");
	}

	private void tocar(SoundEvent som, float tom, float volume) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(som, tom, volume));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final boolean foi = super.mouseClicked(evento, duplo);
		if (escrevendo) // clicar fora não tira a letra da caixa: é a única coisa para escrever
			setFocused(caixa);
		return foi;
	}

	@Override
	public boolean keyPressed(KeyEvent tecla) {
		if (escrevendo && tecla.isEscape()) {
			escrever(false);
			return true;
		}
		if (escrevendo && caixa.isFocused() && tecla.isConfirmation()) {
			pronto();
			return true;
		}
		return super.keyPressed(tecla);
	}

	// ------------------------------------------------------------------ para o teste automático

	/** O meio do botão {@code i}, na ordem em que aparece. */
	public int[] meioDoBotao(int i) {
		final double[] meio = toque.meio(placas.get(i).chave());
		return new int[] { (int) meio[0], (int) meio[1] };
	}

	public int quantosBotoes() {
		return placas.size();
	}

	public EditBox caixa() {
		return caixa;
	}

	/** Este texto cabe inteiro no espaço da história (o que ele fez, o que cada resposta faz, como o nome vai ficar)? */
	public boolean cabe(Component texto) {
		return font.split(texto, textoL()).size() <= LINHAS;
	}
}
