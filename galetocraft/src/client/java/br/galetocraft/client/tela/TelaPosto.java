package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.area.AreaNaTela;
import br.galetocraft.trabalho.base.Cocho;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostoDaBase;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.PostoMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Um posto da base por dentro. À esquerda, quem trabalha nele e a barrinha do próximo serviço; à direita, a amostra e os nove espaços ou,
 * nos que não guardam nada, o que ele serve em volta; embaixo, por que está parado e a bolsa do jogador. O cocho usa a mesma tela.
 */
public final class TelaPosto extends AbstractContainerScreen<PostoMenu> implements TelaDaCasa {
	/** O quadro de quem trabalha aqui, o interruptor, a barrinha e a faixa do recado, a partir do canto da tela. */
	private static final int QUADRO = 42, QUADRO_X = 9, QUADRO_Y = 16, LADO_X = 57, BARRA_Y = 64, FAIXA_Y = 88, FAIXA_A = 20;
	static final int CHAVE_L = 20, CHAVE_A = 11;
	/** O que ele serve em volta: o canto, e quantos desenhos cabem por fila. */
	private static final int SERVE_X = 82, SERVE_Y = 18, POR_FILA = 4;
	private static final int FUNDO = 0xFF1A0E08, SOMBRA = 0x70140A04;

	private int ratoX, ratoY;
	private final Areas toque = new Areas(this::sair);
	private final List<FormattedCharSequence> dica = new ArrayList<>();

	public TelaPosto(PostoMenu menu, Inventory bolsa, Component titulo) {
		super(menu, bolsa, titulo);
		imageWidth = 176;
		imageHeight = PostoMenu.BOLSA_Y + 83;
	}

	@Override
	protected void init() {
		super.init();
		topPos += 4; // a faixa do título passa do alto da tábua
	}

	// ---------------------------------------------------------------- desenho

	/** O mesmo fundo das outras telas da casa: o mundo macio e escuro atrás da tábua. */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		renderBlurredBackground(g);
		TelaBase.penumbra(g, width, height, 1);
		renderBg(g, tick, mx, my);
		minecraft.gui.renderDeferredSubtitles();
	}

	@Override
	protected void renderBg(GuiGraphics g, float tick, int mouseX, int mouseY) {
		toque.comecar();
		ratoX = mouseX;
		ratoY = mouseY;
		dica.clear();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		Terreiro.tabua(g, leftPos, topPos, imageWidth, imageHeight, false);
		Terreiro.faixaTitulo(g, font, leftPos + imageWidth / 2, topPos - 7, title.getString(), Terreiro.PANO_VERDE);
		for (Slot s : menu.slots)
			Terreiro.espaco(g, leftPos + s.x - 1, topPos + s.y - 1);
		if (menu.bloco() instanceof PostoMemoria p) {
			quem(g, p, tick, mx, my);
			if (menu.amostra)
				amostra(g, p.talento());
			if (menu.espacos == 0 && p instanceof PostoDaBase s)
				servidos(g, s, mx, my);
			if (p instanceof Estaca e)
				area(g, e, mx, my);
			faixa(g, p, mx, my);
		} else if (menu.bloco() instanceof Cocho c) {
			cocho(g, c, mx, my);
		}
		toque.contorno(g);
	}

	/** O botão de fechar, no mesmo canto das outras telas. */
	private void sair(GuiGraphics g) {
		TelaBase.sair(g, font, toque, width, false, toque.ponteiroX(ratoX), toque.ponteiroY(ratoY), this::onClose);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		if (hoveredSlot != null && hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
			final ItemStack oque = hoveredSlot.getItem();
			g.setTooltipForNextFrame(font, getTooltipFromContainerItem(oque), oque.getTooltipImage(), mouseX, mouseY, Terreiro.DICA);
		} else if (!dica.isEmpty()) {
			Terreiro.dica(g, font, dica, toque.ponteiroX(mouseX), toque.ponteiroY(mouseY));
		}
	}

	/** O título já está na faixa de pano, e a bolsa não precisa de letreiro. */
	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {}

	private static void sprite(GuiGraphics g, String nome, int x, int y, int lado) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("trabalho/" + nome), x, y, lado, lado);
	}

	private void ler(Component frase, int cor) {
		dica.addAll(Galinheiro.frase(font, cor, frase));
	}

	/** Com alguém, a paisagem de onde a base fica; sem ninguém, um nicho vazio na madeira. */
	private static void moldura(GuiGraphics g, int x, int y, boolean tem, int mx, int my) {
		if (!tem) {
			Terreiro.nicho(g, x - 1, y - 1, QUADRO + 2, QUADRO + 2, false);
			return;
		}
		Cenario.lugar(g, Cenario.aqui(), x + 1, y + 1, QUADRO - 2, QUADRO - 2, y + QUADRO - 6, mx, my);
		Cenario.moldura(g, x + 1, y + 1, QUADRO - 2, QUADRO - 2);
	}

	/** Quem trabalha aqui, o trabalho, o quanto ele sabe, o interruptor e a barrinha. */
	private void quem(GuiGraphics g, PostoMemoria p, float tick, int mx, int my) {
		final int x = leftPos + QUADRO_X, y = topPos + QUADRO_Y, lado = leftPos + LADO_X;
		final PostoMemoria.Escalado e = p.turma().isEmpty() ? null : p.turma().getFirst();
		final boolean dorme = p.porQueParou() == Parado.DORMINDO;
		moldura(g, x, y, e != null, mx, my);
		if (dorme)
			g.fill(x + 1, y + 1, x + QUADRO - 1, y + QUADRO - 1, 0x90101838);
		if (e == null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), x + 9, y + 9, 24, 24, 0x90FFF4E0);
		else
			TelaBase.figura(g, e.especie(), x + 1, y + 1, QUADRO - 2, dorme ? 0xFF8088B0 : 0xFFFFFFFF);
		if (dorme)
			sprite(g, "lua", x + QUADRO - 12, y + 3, 9);
		if (toque.ler("quem", x, y, QUADRO, QUADRO, mx, my)) {
			ler(e == null ? Textos.t("posto.vazio") : nome(minecraft.player, e), 0xFFF4E0);
			if (e != null)
				ler(Textos.t("posto.nivel", p.talento().nome(), e.nivel()), Galinheiro.DICA_SUAVE);
		}

		final Talento t = p.talento();
		g.blitSprite(RenderPipelines.GUI_TEXTURED, t.desenho(), lado, y, 16, 16);
		for (int i = 0; i < 3; i++)
			sprite(g, e != null && i < e.nivel() ? "ponto" : "ponto_vazio", lado + 6 * i, y + 19, 5);
		if (toque.ler("trabalho", lado - 1, y - 1, 20, 26, mx, my)) {
			ler(t.nome(), 0xFFF4E0);
			ler(t.frase(), Galinheiro.DICA_SUAVE);
		}

		final boolean meu = p.ehDe(minecraft.player);
		final boolean acesa = meu ? toque.por("ligar", lado - 1, y + 30, CHAVE_L, CHAVE_A, mx, my, this::ligar) : toque.ler("ligar", lado - 1, y + 30, CHAVE_L, CHAVE_A, mx, my);
		chave(g, lado - 1, y + 30, p.ligado(), acesa && meu);
		if (acesa) {
			ler(Textos.t(p.ligado() ? "posto.ligado" : "posto.desligado"), 0xFFF4E0);
			ler(meu ? Textos.t(p.ligado() ? "posto.desligar" : "posto.ligar") : Textos.t("posto.do_dono", p.nomeDoDono()), Galinheiro.DICA_SUAVE);
		}

		if (p instanceof Estaca a && a.total() > 0)
			TelaBase.barra(g, x - 1, topPos + BARRA_Y, LADO_X - QUADRO_X + CHAVE_L, 5, a.feitas() / (double) a.total(), a.area().faina().cor());
		else
			TelaBase.barra(g, x - 1, topPos + BARRA_Y, LADO_X - QUADRO_X + CHAVE_L, 5, p.trabalhando() ? p.barra(tick) : p.andamento(), p.trabalhando() ? TelaBase.OURO : TelaBase.CINZA_ESCURO);
	}

	/** O nome de quem está escalado: o apelido, para o dono; para quem está de visita, a espécie. */
	static Component nome(Player quem, PostoMemoria.Escalado e) {
		final EquipeTreinador.Guardado g = quem.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(e.galeto());
		if (g != null)
			return Apelidos.nome(g);
		final Especie esp = DadosGaletocraft.get().especie(e.especie());
		return Component.literal(esp == null ? e.especie() : esp.nome());
	}

	/** O interruptor: o pano verde de quem está ligado, a madeira de quem descansa. */
	static void chave(GuiGraphics g, int x, int y, boolean ligada, boolean acesa) {
		g.fill(x, y, x + CHAVE_L, y + CHAVE_A, FUNDO);
		g.fill(x + 1, y + 1, x + CHAVE_L - 1, y + CHAVE_A - 1, ligada ? Terreiro.PANO_VERDE : 0xFF4A3828);
		final int bx = ligada ? x + CHAVE_L - 10 : x + 1;
		g.fill(bx, y + 1, bx + 9, y + CHAVE_A - 1, acesa ? Terreiro.DOURADO : ligada ? 0xFFE8D0A0 : 0xFFA08A70);
		g.fill(bx + 1, y + CHAVE_A - 2, bx + 9, y + CHAVE_A - 1, 0x50000000);
	}

	private void ligar() {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, PostoMenu.LIGAR);
	}

	/** O espaço da amostra, com a sombra do que se espera nele, e a setinha até os nove espaços. */
	private void amostra(GuiGraphics g, Talento t) {
		final Slot s = menu.slots.get(menu.espacos);
		final int x = leftPos + s.x, y = topPos + s.y;
		g.renderOutline(x - 2, y - 2, 20, 20, Terreiro.DOURADO);
		if (!s.hasItem()) {
			g.renderItem(new ItemStack(t == Talento.LENHA ? Items.OAK_SAPLING : Items.COBBLESTONE), x, y);
			g.fill(x, y, x + 16, y + 16, 0xB02B1B13);
			if (hoveredSlot == s && menu.getCarried().isEmpty())
				ler(Textos.t(t == Talento.LENHA ? "posto.muda" : "posto.amostra"), 0xFFF4E0);
		}
		for (int i = 0; i < 3; i++)
			g.fill(x + 19 + i, y + 5 + i, x + 20 + i, y + 11 - i, Terreiro.DOURADO);
	}

	/** O tamanho da área e, no lugar da amostra dos outros postos, o botão de marcar outra. */
	private void area(GuiGraphics g, Estaca e, int mx, int my) {
		if (e.area() == null)
			return;
		g.drawString(font, AreaNaTela.tamanho(e.area()), leftPos + SERVE_X, topPos + SERVE_Y, Terreiro.TEXTO, true);
		if (!e.ehDe(minecraft.player))
			return;
		final int x = leftPos + PostoMenu.AMOSTRA_X - 2, y = topPos + PostoMenu.AMOSTRA_Y - 2;
		final boolean acesa = toque.por("mudar_area", x, y, 20, 20, mx, my, () -> minecraft.setScreen(new TelaArea(e.getBlockPos())));
		Terreiro.placa(g, x, y, 20, 20, acesa, true);
		sprite(g, "area", x + 2, y + 2, 16);
		if (acesa)
			ler(Textos.t("area.mudar"), 0xFFF4E0);
	}

	/** O que os postos sem espaços servem em volta deles. */
	private void servidos(GuiGraphics g, PostoDaBase p, int mx, int my) {
		final String qual = BuiltInRegistries.BLOCK.getKey(p.getBlockState().getBlock()).getPath();
		final int x = leftPos + SERVE_X, y = topPos + SERVE_Y;
		final List<PostoDaBase.Servido> l = p.servidos();
		g.drawString(font, Textos.s("posto.serve." + qual), x, y, Terreiro.TEXTO, true);
		if (l.isEmpty()) {
			int linha = y + 14;
			for (FormattedCharSequence f : font.split(Textos.t("posto.nada." + qual), imageWidth - SERVE_X - 8)) {
				g.drawString(font, f, x, linha, Terreiro.SUAVE, true);
				linha += 10;
			}
		}
		for (int i = 0; i < Math.min(l.size(), 2 * POR_FILA); i++) {
			final PostoDaBase.Servido s = l.get(i);
			final int px = x + i % POR_FILA * 21, py = y + 14 + i / POR_FILA * 24;
			final ItemStack oque = new ItemStack(s.oque(), s.quantos());
			g.renderItem(oque, px, py);
			g.renderItemDecorations(font, oque, px, py);
			if (toque.ler("serve" + i, px - 1, py - 1, 19, 19, mx, my))
				ler(Component.literal(s.quantos() + " × ").append(oque.getHoverName()), 0xFFF4E0);
		}
	}

	/** Embaixo de tudo: por que está parado e o que fazer ou, trabalhando, quem é e quanto falta. */
	private void faixa(GuiGraphics g, PostoMemoria p, int mx, int my) {
		final Parado porque = p.porQueParou();
		if (porque != null) {
			recado(g, porque.desenho(), porque == Parado.DORMINDO || porque == Parado.ESPERANDO || porque == Parado.DESLIGADO ? Terreiro.SUAVE : Terreiro.DOURADO, porque.frase());
		} else if (!p.turma().isEmpty()) {
			recado(g, null, Terreiro.TEXTO, nome(minecraft.player, p.turma().getFirst()), p instanceof Estaca a ? andamento(a) : Textos.t("posto.falta", p.faltam()));
		}
	}

	private static Component andamento(Estaca a) {
		return a.total() > 0 ? Textos.t("area.feitas", a.feitas(), a.total()) : Textos.t("area.sempre");
	}

	private void recado(GuiGraphics g, @Nullable Identifier desenho, int cor, Component... frases) {
		final int x = leftPos + 8, y = topPos + FAIXA_Y;
		g.fill(x, y, x + imageWidth - 16, y + FAIXA_A, SOMBRA);
		if (desenho != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, desenho, x + 2, y + 2, 16, 16);
		final int tx = x + (desenho == null ? 5 : 22);
		final List<FormattedCharSequence> linhas = Arrays.stream(frases).flatMap(f -> font.split(f, leftPos + imageWidth - 10 - tx).stream()).toList();
		for (int i = 0; i < Math.min(2, linhas.size()); i++)
			g.drawString(font, linhas.get(i), tx, y + (linhas.size() == 1 ? 6 : 1 + 10 * i), cor, true);
	}

	/** O cocho: quantas porções, quantas bocas, e se hoje já comeram. */
	private void cocho(GuiGraphics g, Cocho c, int mx, int my) {
		final int x = leftPos + QUADRO_X, y = topPos + QUADRO_Y;
		final int porcoes = c.porcoes(), bocas = c.bocas();
		moldura(g, x, y, porcoes > 0, mx, my);
		sprite(g, "cocho", x + 5, y + 5, 32);
		if (toque.ler("cocho", x, y, QUADRO, QUADRO, mx, my))
			ler(Textos.t("cocho.para_que"), 0xFFF4E0);
		for (int i = 0; i < 2; i++)
			g.drawString(font, Integer.toString(i == 0 ? porcoes : bocas), leftPos + LADO_X + 15, y + 5 + 20 * i, Terreiro.TEXTO, true);
		g.renderItem(new ItemStack(Items.WHEAT_SEEDS), leftPos + LADO_X - 3, y);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("galo"), leftPos + LADO_X - 3, y + 21, 16, 16);
		if (toque.ler("porcoes", leftPos + LADO_X - 3, y, 36, 17, mx, my))
			ler(Textos.conta("cocho.porcoes", porcoes), 0xFFF4E0);
		if (toque.ler("bocas", leftPos + LADO_X - 3, y + 20, 36, 17, mx, my))
			ler(Textos.conta("cocho.bocas", bocas), 0xFFF4E0);
		TelaBase.barra(g, x - 1, topPos + BARRA_Y, LADO_X - QUADRO_X + CHAVE_L, 5, bocas == 0 ? 0 : porcoes / (double) bocas, porcoes >= bocas ? TelaBase.OURO : TelaBase.CINZA_ESCURO);
		recado(g, null, c.comeram() || porcoes >= bocas ? Terreiro.TEXTO : Terreiro.SUAVE, c.comeram() ? Textos.t("cocho.comeram")
				: bocas == 0 ? Textos.t("cocho.sem_bocas") : porcoes >= bocas ? Textos.t("cocho.pronto") : Textos.conta("cocho.faltam", bocas - porcoes));
	}

	// ---------------------------------------------------------------- mouse, teclado e janela

	@Override
	public boolean keyPressed(KeyEvent evento) {
		return toque.tecla(evento) || super.keyPressed(evento);
	}

	@Override
	public boolean keyReleased(KeyEvent evento) {
		if (evento.isSelection())
			toque.soltar();
		return super.keyReleased(evento);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		return toque.clicar(evento.x(), evento.y(), evento.button()) || super.mouseClicked(evento, duplo);
	}

	@Override
	public void mouseMoved(double mx, double my) {
		toque.mouse();
	}

	@Override
	protected void setInitialFocus() {}

	@Override
	public void added() {
		super.added();
		TelaBase.caberNaJanela();
		Terreiro.linha = null;
	}

	@Override
	public void resize(int largura, int altura) {
		TelaBase.caberNaJanela();
		super.resize(minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
	}

	@Override
	public void removed() {
		super.removed();
		TelaBase.largarAJanela();
	}

	// ---------------------------------------------------------------- para o teste

	@Override
	public double[] testeToque(String nome) {
		return toque.meio(nome);
	}

	@Override
	public Map<String, int[]> testeToques() {
		return toque.todas();
	}

	@Override
	public String testeTeclado() {
		return toque.escolhida();
	}

	@Override
	public void testeIr(String nome) {
		toque.escolher(nome);
	}

	@Override
	public int @Nullable [] testeDica() {
		return Terreiro.ondeADica;
	}
}
