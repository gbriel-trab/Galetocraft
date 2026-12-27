package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Fita;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.Estandarte;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * O estandarte do terreiro no Galetário: à esquerda, ele como fica na arena da Rinha, com as plumas, a fita e o nome; à direita, o
 * pano, o desenho e o nome para escolher. A última fileira de desenhos é a das fitas da escada: apagado, o que ainda falta ganhar. A seta ao
 * lado do título vira para as folhas dos troféus ({@link Trofeus}). Cada escolha vale na hora: o servidor confere e guarda ({@link Estandarte}).
 */
public class TelaEstandarte extends TelaDoLivro {
	/** Quantas escolhas por linha, e o tamanho de cada uma. */
	private static final int POR_LINHA = 6, PANO_L = 25, PANO_A = 14, DESENHO_L = 27, FIGURA = 24, SETA = 14, CAIXA_A = 16;
	/** Quantos troféus cabem numa folha: as três fileiras dos desenhos. */
	private static final int TROFEUS = 3 * POR_LINHA;
	/** Pontos de tela por bloco da arena na prévia: o leque sai no dobro do tamanho em que foi desenhado. */
	private static final int LEQUE = 160, NO_X = 80, NO_Y = 124, PANO_LARG = 44, PANO_COMP = 62;
	/** Quantos ticks sem escrever até o nome ser guardado, e quanto esperar o servidor antes de voltar ao que está valendo. */
	private static final int PAROU = 10, RESPOSTA = 40;

	private Estandarte seu = Estandarte.PADRAO, mandado = Estandarte.PADRAO;
	private EditBox caixa;
	/** O que o servidor contou: se dá para escrever o nome e o recorde na escada do galinheiro. */
	private boolean podeEscrever = true;
	private int recorde;
	/** Ticks até guardar o que está sendo escrito (0 = nada esperando) e ticks desde a última escolha mandada. */
	private int guardarEm, desdeMandado = RESPOSTA;
	/** 0 = os desenhos de sempre e os das fitas; daí em diante, os troféus. */
	private int folha;
	/** A caixa está mudando porque o nome mudou (e não o contrário). */
	private boolean espelhando;

	public TelaEstandarte() {
		super(Textos.t("estandarte.titulo"), Marcadores.Orelha.ESTANDARTE);
		if (minecraft().player != null)
			seu = mandado = Estandarte.de(minecraft().player);
		final int trofeu = Trofeus.TODOS.indexOf(seu.desenho());
		folha = trofeu < 0 ? 0 : 1 + trofeu / TROFEUS;
		if (ClientPlayNetworking.canSend(Estandarte.Abrir.TIPO))
			ClientPlayNetworking.send(new Estandarte.Abrir());
	}

	private static net.minecraft.client.Minecraft minecraft() {
		return net.minecraft.client.Minecraft.getInstance();
	}

	public static void ouvir() {
		ClientPlayNetworking.registerGlobalReceiver(Estandarte.Aberto.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen instanceof TelaEstandarte t) {
				t.podeEscrever = pacote.podeEscrever();
				t.recorde = pacote.recorde();
				t.caixa.setEditable(t.podeEscrever);
			}
		});
	}

	// ------------------------------------------------------------------ escolher e guardar

	@Override
	protected void init() {
		caixa = new EditBox(font, 0, 0, 100, 10, Textos.t("estandarte.nome"));
		caixa.setBordered(false);
		caixa.setTextColor(Terreiro.TEXTO);
		caixa.setMaxLength(Apelidos.TAMANHO);
		caixa.setHint(Textos.t("estandarte.sem_nome").withColor(Terreiro.APAGADO));
		caixa.setEditable(podeEscrever);
		espelharNome();
		caixa.setResponder(texto -> {
			if (espelhando)
				return;
			seu = seu.comNome(Apelidos.limpar(texto));
			guardarEm = PAROU;
		});
		addWidget(caixa);
	}

	private void espelharNome() {
		espelhando = true;
		caixa.setValue(Estandarte.dizeres(seu.nome()).getString());
		caixa.moveCursorToStart(false);
		espelhando = false;
	}

	private void escolher(Estandarte novo) {
		final boolean outroNome = !novo.nome().equals(seu.nome());
		seu = novo;
		if (outroNome)
			espelharNome();
		mandar();
	}

	private void mandar() {
		guardarEm = 0;
		if (seu.equals(mandado) || !ClientPlayNetworking.canSend(Estandarte.Escolher.TIPO))
			return;
		mandado = seu;
		desdeMandado = 0;
		ClientPlayNetworking.send(new Estandarte.Escolher(seu));
	}

	@Override
	public void tick() {
		super.tick();
		if (guardarEm > 0 && --guardarEm == 0)
			mandar();
		// o servidor não aceitou (a regra dos nomes prontos, por exemplo): a página volta ao que está valendo
		if (guardarEm == 0 && ++desdeMandado > RESPOSTA && minecraft.player != null && !seu.equals(Estandarte.de(minecraft.player))) {
			seu = mandado = Estandarte.de(minecraft.player);
			espelharNome();
		}
	}

	@Override
	public void removed() {
		mandar();
		super.removed();
	}

	/** O nome pronto antes ou depois deste; passando da ponta, sem nome. */
	private void virarNome(int passo) {
		final List<String> l = Estandarte.NOMES;
		final int i = Estandarte.pronto(seu.nome()) ? l.indexOf(seu.nome().substring(1)) + 1 : 0, novo = Math.floorMod(i + passo, l.size() + 1);
		setFocused(null);
		escolher(seu.comNome(novo == 0 ? "" : "#" + l.get(novo - 1)));
	}

	/** As espécies que ele já teve, na ordem do Galetário. */
	private List<String> galetos() {
		final Descobertas sabe = Descobertas.de(minecraft.player);
		final List<String> l = new ArrayList<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			if (e != null && sabe.conhecimento(e.id()) == Descobertas.Conhecimento.CAPTURADA)
				l.add(e.id());
		}
		return l;
	}

	/** A silhueta que o quadrinho oferece: a escolhida, ou a do primeiro do Bando. Vazio se ele ainda não teve nenhum. */
	private String silhueta(List<String> galetos) {
		if (galetos.contains(seu.especie()))
			return seu.especie();
		final List<EquipeTreinador.Guardado> bando = EquipeTreinador.de(minecraft.player).equipe();
		return !bando.isEmpty() && galetos.contains(bando.get(0).especie()) ? bando.get(0).especie() : galetos.isEmpty() ? "" : galetos.get(0);
	}

	private void virarGaleto(int passo) {
		final List<String> l = galetos();
		escolher(seu.comDesenho(Estandarte.GALETO, l.get(Math.floorMod(l.indexOf(seu.especie()) + passo, l.size()))));
	}

	// ------------------------------------------------------------------ as páginas

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		if (minecraft.player == null)
			return;
		final String titulo = title.getString();
		g.drawString(font, titulo, (lv.pe() + lv.meio() - font.width(titulo)) / 2, lv.py() + 8, LivroAntigo.TINTA_VERMELHA, false);
		previa(g, (lv.pe() + lv.meio()) / 2, lv.py() + 18 + NO_Y - 40, lv.py() + lv.ph() - 6);

		final int x = lv.meio() + 9, w = POR_LINHA * DESENHO_L;
		int y = lv.py() + 8;
		Component dica = null;

		g.drawString(font, Textos.s("estandarte.pano"), x, y, LivroAntigo.TINTA_VERMELHA, false);
		y += 10;
		for (int i = 0; i < Estandarte.CORES.size(); i++) {
			final String cor = Estandarte.CORES.get(i);
			final int px = x + i % POR_LINHA * DESENHO_L, py = y + i / POR_LINHA * (PANO_A + 3);
			final boolean sobre = pano("pano." + cor, px, py, PANO_L, PANO_A, mx, my, () -> escolher(seu.comCor(cor)));
			moldura(g, px, py, PANO_L, PANO_A, cor.equals(seu.cor()), sobre);
			tecido(g, seu.comCor(cor).pano(), px + 1, py + 1, PANO_L - 2, PANO_A - 2);
			if (cor.equals(seu.cor())) // um visto, além da moldura: cor não é a única diferença
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("icon/checkmark"), px + PANO_L / 2 - 4, py + PANO_A / 2 - 4, 9, 8);
			if (sobre)
				dica = Component.literal(Textos.maiuscula(Component.translatable("color.minecraft." + cor).getString()));
		}
		y += 2 * (PANO_A + 3) + 2;

		final int noTitulo = y;
		final String desenhos = Textos.s("estandarte.desenho"), trofeus = Textos.s("estandarte.trofeus");
		g.drawString(font, folha == 0 ? desenhos : trofeus, x, y + 2, LivroAntigo.TINTA_VERMELHA, false);
		final int setas = x + 2 * DESENHO_L + 1; // em cima da terceira coluna: no mesmo lugar em todas as folhas, e a tecla para cima chega nela
		if (folha > 0)
			seta(g, "folha", setas, y - 1, -1, mx, my, () -> folha--);
		if (folha * TROFEUS < Trofeus.TODOS.size())
			seta(g, "folha", folha == 0 ? setas : setas + SETA + 1, y - 1, 1, mx, my, () -> folha++);
		y += SETA;
		final List<String> galetos = galetos();
		for (int i = 0; folha > 0 && i < TROFEUS && (folha - 1) * TROFEUS + i < Trofeus.TODOS.size(); i++) {
			final Component d = trofeu(g, Trofeus.TODOS.get((folha - 1) * TROFEUS + i), x + i % POR_LINHA * DESENHO_L, y + i / POR_LINHA * DESENHO_L, mx, my);
			if (d != null)
				dica = d;
		}
		for (int i = 0; folha == 0 && i < Estandarte.DESENHOS.size(); i++) {
			final String desenho = Estandarte.DESENHOS.get(i);
			final boolean galeto = desenho.equals(Estandarte.GALETO), este = desenho.equals(seu.desenho());
			final String deQuem = galeto ? silhueta(galetos) : "";
			if (galeto && deQuem.isEmpty())
				continue;
			final int px = x + i % POR_LINHA * DESENHO_L, py = y + i / POR_LINHA * DESENHO_L;
			final boolean sobre = pano("desenho." + desenho, px, py, DESENHO_L - 1, DESENHO_L - 1, mx, my, () -> escolher(seu.comDesenho(desenho, deQuem)));
			moldura(g, px, py, DESENHO_L - 1, DESENHO_L - 1, este, sobre);
			g.fill(px + 1, py + 1, px + DESENHO_L - 2, py + DESENHO_L - 2, este ? 0xFF6B4226 : sobre ? 0xFF7A5232 : 0xFF8A6A48);
			figura(g, seu.comDesenho(desenho, deQuem), px + 1, py + 1, FIGURA);
			if (sobre)
				dica = Textos.t(galeto ? "estandarte.galeto" : "estandarte.desenho." + desenho);
		}
		y += 2 * DESENHO_L;
		for (int i = 0; folha == 0 && i < Estandarte.PRENDAS.size(); i++) {
			final Component d = prenda(g, Estandarte.PRENDAS.get(i), x + i * DESENHO_L, y, mx, my);
			if (d != null)
				dica = d;
		}
		y += DESENHO_L + 4;
		if (folha == 0 && seu.desenho().equals(Estandarte.GALETO) && galetos.size() > 1) { // na linha do título, para sobrar lugar embaixo
			final Especie e = DadosGaletocraft.get().especie(seu.especie());
			final String quem = e == null ? "" : e.nome();
			final int meio = 62; // cabe o nome mais comprido, e sobra um vão até a seta das folhas
			seta(g, "galeto", x + w - 1 - 2 * SETA - meio, noTitulo - 1, -1, mx, my, () -> virarGaleto(-1));
			seta(g, "galeto", x + w - 1 - SETA, noTitulo - 1, 1, mx, my, () -> virarGaleto(1));
			g.drawString(font, quem, x + w - 1 - SETA - meio + (meio - font.width(quem)) / 2, noTitulo + 2, LivroAntigo.TINTA, false);
		}

		g.drawString(font, Textos.s("estandarte.nome"), x, y, LivroAntigo.TINTA_VERMELHA, false);
		y += 10;
		final int cx = x + SETA + 2, cw = w - 1 - 2 * (SETA + 2);
		seta(g, "nome", x, y + 1, -1, mx, my, () -> virarNome(-1));
		seta(g, "nome", x + w - 1 - SETA, y + 1, 1, mx, my, () -> virarNome(1));
		final int escrito = seu.nome().isEmpty() ? cw : cw - 13;
		if (podeEscrever)
			toque.por("caixa", cx, y, escrito, CAIXA_A, mx, my, () -> setFocused(caixa));
		else if (toque.ler("caixa", cx, y, escrito, CAIXA_A, mx, my))
			dica = Textos.t("estandarte.so_prontos");
		g.fill(cx, y, cx + cw, y + CAIXA_A, 0xFF1A0E07);
		g.renderOutline(cx, y, cw, CAIXA_A, caixa.isFocused() ? Terreiro.DOURADO : COR_BORDA_FRACA);
		caixa.setPosition(cx + 4, y + 4);
		caixa.setWidth(cw - 8 - (seu.nome().isEmpty() ? 0 : 10));
		caixa.render(g, mx, my, tick);
		if (!seu.nome().isEmpty()) {
			final boolean sobre = toque.por("nome.tirar", cx + cw - 13, y, 13, CAIXA_A, mx, my, () -> escolher(seu.comNome("")));
			g.drawString(font, "×", cx + cw - 9, y + 4, sobre ? Terreiro.DOURADO : Terreiro.SUAVE, false);
			if (sobre)
				dica = Textos.t("estandarte.tirar");
		}
		if (dica != null)
			Terreiro.dica(g, font, font.split(dica, 180), mx, my);
	}

	/** O desenho que vem com uma fita da escada. Quem ainda não chegou lá vê a sombra dele, a fita e, com o mouse, o degrau. */
	private @Nullable Component prenda(GuiGraphics g, String desenho, int x, int y, int mx, int my) {
		final Fita fita = Fita.daPrenda(desenho);
		final boolean tem = Estandarte.liberada(desenho, recorde);
		final Component dica = ganho(g, desenho, tem, Textos.t("estandarte.da_fita", fita.degrau()), x, y, mx, my);
		if (!tem)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("desafio/fitinha_" + fita.id()), x + DESENHO_L - 12, y + DESENHO_L - 10, 10, 8);
		return dica;
	}

	/** O desenho que só tem quem venceu um chefe, ganhou um concurso... Quem ainda não tem vê a sombra dele e, com o mouse, como se ganha. */
	private @Nullable Component trofeu(GuiGraphics g, String desenho, int x, int y, int mx, int my) {
		return ganho(g, desenho, Trofeus.tem(minecraft.player, desenho), Textos.t("estandarte.como." + desenho), x, y, mx, my);
	}

	/** Um desenho que se ganha. Devolve a dica, se o mouse está em cima. */
	private @Nullable Component ganho(GuiGraphics g, String desenho, boolean tem, MutableComponent como, int x, int y, int mx, int my) {
		final int lado = DESENHO_L - 1;
		final boolean este = desenho.equals(seu.desenho());
		final boolean sobre = tem ? pano("desenho." + desenho, x, y, lado, lado, mx, my, () -> escolher(seu.comDesenho(desenho, ""))) : toque.ler("falta." + desenho, x, y, lado, lado, mx, my);
		moldura(g, x, y, lado, lado, este, sobre && tem);
		g.fill(x + 1, y + 1, x + lado - 1, y + lado - 1, este ? 0xFF6B4226 : sobre && tem ? 0xFF7A5232 : tem ? 0xFF8A6A48 : 0xFFB39A78);
		figura(g, seu.comDesenho(desenho, ""), x + 1, y + 1, FIGURA, tem ? -1 : 0x66503820);
		if (!sobre)
			return null;
		final Component nome = Textos.t("estandarte.desenho." + desenho);
		return tem ? nome : nome.copy().append(CommonComponents.NEW_LINE).append(como.withStyle(ChatFormatting.GRAY));
	}

	/** Uma escolha de pano ou de desenho: soa como pano estendido. Devolve se está acesa. */
	private boolean pano(String nome, int x, int y, int w, int h, int mx, int my, Runnable acao) {
		final boolean aceso = toque.por(nome, x, y, w, h, mx, my, acao);
		toque.som(SoundEvents.WOOL_PLACE);
		return aceso;
	}

	private void moldura(GuiGraphics g, int x, int y, int w, int h, boolean escolhido, boolean sobre) {
		g.fill(x, y, x + w, y + h, escolhido ? 0xFF3A1E0C : sobre ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA);
		if (escolhido)
			g.renderOutline(x - 1, y - 1, w + 2, h + 2, 0xFF8A1414);
	}

	private void seta(GuiGraphics g, String oQue, int x, int y, int para, int mx, int my, Runnable acao) {
		final boolean sobre = toque.por(oQue + (para < 0 ? ".antes" : ".depois"), x, y, SETA, SETA, mx, my, acao);
		Terreiro.placa(g, x, y, SETA, SETA, sobre, true);
		for (int i = 0; i < 4; i++) // um triângulo, sem depender da letra
			g.fill(para < 0 ? x + 5 + i : x + 8 - i, y + 7 - i - 1, para < 0 ? x + 6 + i : x + 9 - i, y + 7 + i, Terreiro.TEXTO);
	}

	// ------------------------------------------------------------------ a prévia

	private static Identifier bloco(String nome) {
		return Identifier.withDefaultNamespace("textures/block/" + nome + ".png");
	}

	/** Um pedaço de bloco (16×16), repetido no dobro do tamanho. */
	private static void tecido(GuiGraphics g, String bloco, int x, int y, int w, int h) {
		for (int dy = 0; dy < h; dy += 32)
			for (int dx = 0; dx < w; dx += 32) {
				final int l = Math.min(32, w - dx), a = Math.min(32, h - dy);
				g.blit(RenderPipelines.GUI_TEXTURED, bloco(bloco), x + dx, y + dy, 0, 0, l, a, Math.max(1, l / 2), Math.max(1, a / 2), 16, 16);
			}
	}

	private static void figura(GuiGraphics g, Estandarte e, int x, int y, int lado) {
		figura(g, e, x, y, lado, -1);
	}

	private static void figura(GuiGraphics g, Estandarte e, int x, int y, int lado, int cor) {
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "textures/item/estandarte/" + e.figura() + ".png"), x, y, 0, 0,
				lado, lado, 32, 32, 32, 32, cor);
	}

	private void leque(GuiGraphics g, String nome, int x, int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "textures/item/plumas/" + nome + ".png"), x, y, 0, 0, LEQUE, LEQUE, 80, 80, 80, 80);
	}

	/** O estandarte como na arena, com o nó do leque em (cx, no): mastro, leque, travessa, lanterna, fita, pano, desenho e a tábua do nome. */
	private void previa(GuiGraphics g, int cx, int no, int chao) {
		tecido(g, "oak_log", cx - 7, no - 2, 14, chao - no + 2);
		g.fill(cx - 7, no, cx - 6, chao, 0x50000000);
		g.fill(cx + 6, no, cx + 7, chao, 0x50000000);
		final int topo = no + 5, pe = cx - PANO_LARG / 2;
		tecido(g, seu.pano(), pe, topo, PANO_LARG, PANO_COMP);
		for (int i = 0; i < PANO_LARG / 2; i++) // a ponta em losango
			g.blit(RenderPipelines.GUI_TEXTURED, bloco(seu.pano()), pe + i, topo + PANO_COMP + i, i / 2f, (PANO_COMP + i) / 2 % 16, PANO_LARG - 2 * i, 1, (PANO_LARG - 2 * i) / 2, 1, 16, 16);
		g.fill(pe, topo, pe + 1, topo + PANO_COMP, 0x40000000);
		g.fill(pe + PANO_LARG - 1, topo, pe + PANO_LARG, topo + PANO_COMP, 0x40000000);
		g.fill(pe, topo + 3, pe + PANO_LARG, topo + 6, 0xFFF2BE4A);
		g.fill(pe, topo + 6, pe + PANO_LARG, topo + 7, 0xFFA8741A);
		figura(g, seu, cx - 16, topo + 11, 32);

		// a lanterna pendurada de um lado e a fita do recorde na escada do outro
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/item/lantern.png"), cx + 31, topo, 0, 0, 24, 24, 16, 16, 16, 16);
		if (recorde > 0)
			fita(g, cx - 60, topo + 2, Fita.de(recorde));
		tecido(g, "dark_oak_planks", cx - 48, no, 96, 5);
		g.fill(cx - 48, no + 4, cx + 48, no + 5, 0x60000000);

		final List<String> vencidos = Plumas.de(minecraft.player);
		for (int i = 0; i < Plumas.MESTRES.size(); i++)
			leque(g, vencidos.contains(Plumas.MESTRES.get(i)) ? Plumas.MESTRES.get(i) : "palha_" + i, cx - NO_X, no - NO_Y);
		leque(g, "no", cx - NO_X, no - NO_Y);

		// com a regra dos nomes prontos, o que foi escrito antes dela não aparece na arena: aqui também não
		if (!seu.nome().isEmpty() && (podeEscrever || Estandarte.pronto(seu.nome()))) {
			final Component nome = Estandarte.dizeres(seu.nome());
			final int l = font.width(nome) + 10, px = cx - l / 2, py = topo + 47;
			g.fill(px - 1, py - 1, px + l + 1, py + 15, 0xFF5C3A0C);
			g.fill(px, py, px + l, py + 14, 0xFFF2BE4A);
			tecido(g, "dark_oak_planks", px + 1, py + 1, l - 2, 12);
			g.drawString(font, nome, px + 5, py + 3, 0xFFFFF1CF, true);
		}
	}

	private static void fita(GuiGraphics g, int x, int y, Fita fita) {
		final int cor = 0xFF000000 | fita.cor, escura = LivroAntigo.misturar(cor, 0xFF000000, 0.3);
		tecido(g, "dark_oak_planks", x, y, 30, 40);
		g.renderOutline(x, y, 30, 40, 0x60000000);
		for (int lado : new int[] { -1, 1 }) {
			for (int i = 0; i < 9; i++) { // a alça, mais alta na ponta
				final int px = x + 15 + lado * (3 + i) - (lado < 0 ? 1 : 0), alto = 4 + i / 2;
				g.fill(px, y + 11 - alto / 2 - i / 3, px + 1, y + 11 + alto / 2 - i / 3, i > 6 ? escura : cor);
			}
			for (int i = 0; i < (lado < 0 ? 20 : 16); i++) { // a ponta que cai
				final int px = x + 15 + lado * (2 + i / 5) - 2;
				g.fill(px, y + 14 + i, px + 4, y + 15 + i, i > 13 ? escura : cor);
			}
		}
		g.fill(x + 12, y + 7, x + 18, y + 15, escura);
		g.fill(x + 13, y + 8, x + 17, y + 14, cor);
	}

	// ------------------------------------------------------------------ para a cena de teste

	/** O que a página mostra agora. */
	public Estandarte testeSeu() {
		return seu;
	}

	/** O recorde na escada que o servidor contou: é o que solta os desenhos das fitas. */
	public int testeRecorde() {
		return recorde;
	}

	/** O meio de cada coisa clicável, na ordem em que aparecem: panos, desenhos, os das fitas que ele tem, setas do galeto (se houver), setas do nome e tirar o nome. */
	public List<int[]> testeAreas() {
		return toque.todas().entrySet().stream().filter(a -> List.of("pano", "desenho", "galeto", "nome").contains(a.getKey().split("\\.")[0])).map(Map.Entry::getValue)
				.map(a -> new int[] { a[0] + a[2] / 2, a[1] + a[3] / 2 }).toList();
	}

	/** O meio da área clicável com este nome, ou null se ela não está na página. */
	public int @Nullable [] testeArea(String nome) {
		final int[] a = toque.todas().get(nome);
		return a == null ? null : new int[] { a[0] + a[2] / 2, a[1] + a[3] / 2 };
	}

	public EditBox testeCaixa() {
		return caixa;
	}
}
