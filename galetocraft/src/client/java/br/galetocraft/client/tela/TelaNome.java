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
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * A Torcida gritou um nome de guerra: uma tábua no pé da tela com o retrato do galeto, o nome, o que ele fez e as três
 * respostas (aceitar, escrever outro, agora não). O mundo continua à vista e nada para.
 * <p>
 * Abre sozinha, então espera a hora: sem outra tela aberta e com o jogador parado. Esc fecha sem responder, e o nome volta
 * depois da próxima Rinha ou quando o jogador entrar de novo (quem guarda isso é o servidor, {@link NomeDeGuerra}).
 */
public class TelaNome extends TelaBase {
	private static final int LARGURA = 270, ALTURA = 98, RETRATO = 60, BOTAO_A = 18, MARGEM = 8, LINHAS = 2;
	/** Quantos ticks o jogador fica parado, sem outra tela, antes de a tábua subir. */
	private static final int PARADO = 10;

	/** O nome que chegou do servidor e espera a hora de aparecer. */
	private static NomeDeGuerra.Gritou gritado;
	private static int parado;

	/** Uma placa do pé da tábua: a chave do texto, o que explica com o mouse em cima (ou null) e o que faz (null = apagada). */
	private record Placa(String chave, Component dica, Runnable acao) {}

	private record Botao(int x, int y, int w, Placa placa) {}

	private final EquipeTreinador.Guardado galeto;
	private final Facanha facanha;
	private final boolean podeEscrever;
	private final long abriu = System.currentTimeMillis();
	private final List<Botao> botoes = new ArrayList<>();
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
	}

	// ------------------------------------------------------------------ a hora de abrir

	/** Chegou um nome do servidor (ou null: saiu do mundo). */
	public static void ouvir(NomeDeGuerra.Gritou novo) {
		gritado = novo;
		parado = 0;
	}

	/** A cada tick: abre a tábua quando o jogador está parado e sem outra tela. */
	public static void esperar(Minecraft mc) {
		if (gritado == null)
			return;
		if (mc.player == null || mc.screen instanceof TelaRinha) { // outra Rinha: o servidor grita de novo quando ela acabar
			gritado = null;
			return;
		}
		parado = mc.screen == null && mc.player.isAlive() && !mexendo(mc.options) ? parado + 1 : 0;
		if (parado < PARADO)
			return;
		final EquipeTreinador.Guardado g = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(gritado.galeto());
		final Facanha f = Facanha.de(gritado.facanha());
		if (g != null && f != null)
			mc.setScreen(new TelaNome(g, f, gritado.podeEscrever()));
		gritado = null;
	}

	private static boolean mexendo(Options o) {
		return o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown()
				|| o.keyAttack.isDown() || o.keyUse.isDown();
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

	/** Troca entre as três respostas e a caixa de escrever. */
	private void escrever(boolean sim) {
		escrevendo = sim;
		caixa.visible = sim;
		caixa.setFocused(sim);
		setFocused(sim ? caixa : null);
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
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		botoes.clear();
		final float falta = 1 - Math.min(1, (System.currentTimeMillis() - abriu) / 240f);
		g.pose().pushMatrix();
		g.pose().translate(0, falta * falta * (ALTURA + 20));

		final int x = x0(), y = y0(), tx = textoX(), tl = textoL();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final Especie esp = DadosGaletocraft.get().especie(galeto.especie());
		final String quem = (esp == null ? galeto.especie() : esp.nome()) + " " + galeto.individuo().sexo().simbolo + " "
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
		g.pose().popMatrix();
	}

	/** "A Torcida gritou: Teimoso!", o que ele fez e as três respostas. Com o mouse numa delas, o que ela faz entra no lugar da história. */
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
		l.add(new Placa("nome.aceitar", Textos.t("nome.aceitar.dica", inteiro), () -> responder(Escolha.ACEITAR, "")));
		if (podeEscrever)
			l.add(new Placa("nome.escrever", Textos.t("nome.escrever.dica", Apelidos.TAMANHO), () -> escrever(true)));
		l.add(new Placa("nome.recusar", Textos.t("nome.recusar.dica"), () -> responder(Escolha.RECUSAR, "")));
		placas(g, mx, my, l);
		Component dica = null;
		for (Botao b : botoes)
			if (sobre(b, mx, my))
				dica = b.placa().dica();
		linhas(g, dica == null ? facanha.historia() : dica, tx, y + 43, tl, dica == null ? Terreiro.TEXTO : Terreiro.SUAVE);
	}

	/** A caixa de texto, como o nome vai ficar e os dois botões. */
	private void caixaDeEscrever(GuiGraphics g, int mx, int my, float tick, int tx, int y, int tl) {
		g.drawString(font, Textos.t("nome.caixa"), tx, y + 10, Terreiro.SUAVE, true);
		g.fill(tx, y + 21, tx + tl, y + 39, 0xFF1A0E07);
		g.renderOutline(tx, y + 21, tl, 18, Terreiro.DOURADO);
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

	/** As placas lado a lado no pé da tábua: cada uma tem a largura do seu texto mais uma parte igual do que sobra. */
	private void placas(GuiGraphics g, int mx, int my, List<Placa> lista) {
		int sobra = LARGURA - 2 * MARGEM - 4 * (lista.size() - 1);
		for (Placa p : lista)
			sobra -= font.width(Textos.s(p.chave()));
		int x = x0() + MARGEM;
		final int y = y0() + ALTURA - BOTAO_A - MARGEM + 1, fim = x0() + LARGURA - MARGEM;
		for (int i = 0; i < lista.size(); i++) {
			final String txt = Textos.s(lista.get(i).chave());
			final int w = i == lista.size() - 1 ? fim - x : font.width(txt) + sobra / lista.size();
			final Botao b = new Botao(x, y, w, lista.get(i));
			botoes.add(b);
			final boolean ativo = b.placa().acao() != null;
			Terreiro.botao(g, font, x, y, w, BOTAO_A, txt, ativo && sobre(b, mx, my), ativo);
			x += w + 4;
		}
	}

	private static boolean sobre(Botao b, double mx, double my) {
		return mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + BOTAO_A;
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

	private void tocar(SoundEvent som, float tom, float volume) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(som, tom, volume));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (Botao b : botoes)
			if (sobre(b, evento.x(), evento.y())) {
				if (b.placa().acao() != null) {
					tocar(SoundEvents.UI_BUTTON_CLICK.value(), 1, 0.25f);
					b.placa().acao().run();
				}
				return true;
			}
		final boolean nada = super.mouseClicked(evento, duplo);
		if (escrevendo) // clicar fora não tira a letra da caixa: é a única coisa para escrever
			setFocused(caixa);
		return nada;
	}

	@Override
	public boolean keyPressed(KeyEvent tecla) {
		if (escrevendo && tecla.isEscape()) {
			escrever(false);
			return true;
		}
		if (escrevendo && (tecla.key() == InputConstants.KEY_RETURN || tecla.key() == InputConstants.KEY_NUMPADENTER)) {
			pronto();
			return true;
		}
		return super.keyPressed(tecla);
	}

	// ------------------------------------------------------------------ para o teste automático

	/** O meio do botão {@code i}, na ordem em que aparece. */
	public int[] meioDoBotao(int i) {
		final Botao b = botoes.get(i);
		return new int[] { b.x() + b.w() / 2, b.y() + BOTAO_A / 2 };
	}

	public int quantosBotoes() {
		return botoes.size();
	}

	public EditBox caixa() {
		return caixa;
	}

	/** Este texto cabe inteiro no espaço da história (o que ele fez, o que cada resposta faz, como o nome vai ficar)? */
	public boolean cabe(Component texto) {
		return font.split(texto, textoL()).size() <= LINHAS;
	}
}
