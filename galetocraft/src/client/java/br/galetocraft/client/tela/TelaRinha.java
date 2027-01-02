package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.client.golpe.EfeitosDosGolpes;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Opcoes;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Nomes;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.rinha.Regiao;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import static br.galetocraft.client.tela.RinhaSilhueta.*;

/**
 * A Rinha na tela, por cima do mundo e só nos cantos dele: o que se vê é a luta.
 * <ul>
 * <li>em cima de cada galeto flutua uma plaquinha de madeira com a cara, o nome e a vida ({@link RinhaPlacas});</li>
 * <li>no canto de baixo à direita, só na vez da pessoa, a lista dos golpes (de 1 a 5), com o que é forte e o que é fraco; o bando e os itens
 * abrem no mesmo canto;</li>
 * <li>no canto de baixo à esquerda, o caderno com o que está acontecendo ({@link RegistroDaRinha}) e, na vez da pessoa, GALETOS, ITENS e
 * FUGIR; com o mouse num golpe, o caderno conta o que ele faz;</li>
 * <li>enquanto os galetos agem, a lista e os botões saem de cena;</li>
 * <li>a câmera é de quem luta ({@link CamaraDaRinha}): arrastar gira, a roda do mouse aproxima, C troca de ângulo;</li>
 * <li>o que é mais fundo (passiva, efeitos, atributos) mora nos Detalhes (Z).</li>
 * </ul>
 */
public class TelaRinha extends TelaBase implements MostraOMundo {
	/** O livro de Detalhes (tecla Z), em RinhaDetalhes.java. */
	private final RinhaDetalhes detalhes = new RinhaDetalhes(this);
	/** O menu ITENS, em RinhaItens.java. */
	final RinhaItens itens = new RinhaItens(this);
	/** De onde se vê a luta. */
	final CamaraDaRinha camara = new CamaraDaRinha();
	/** A vida em cima de cada galeto. */
	private final RinhaPlacas placas = new RinhaPlacas(this);
	/** As frases, a de agora e as que já passaram. */
	final RegistroDaRinha registro = new RegistroDaRinha();
	/** As teclas da câmera que estão embaixo, e o botão do mouse que começou fora de qualquer botão da tela. */
	private final java.util.Set<Integer> dasCamara = new java.util.HashSet<>();
	private boolean arrastando;
	private double arrastou;
	/** Primeiro toque em FUGIR: sai de verdade com outro entre um instante e o fim da espera. */
	private long fugirDesde;
	private static final long FUGIR_ESPERA = 3000, FUGIR_ANTES = 300;
	/** A tecla que está embaixo. O computador a repete enquanto ela não solta, e isso não é apertar de novo. */
	private int embaixo;

	net.minecraft.client.gui.Font fonte() {
		return font;
	}

	// paleta "Terreiro": madeira do galinheiro, creme de casca de ovo, dourado do bico, vermelho da crista,
	// rubi da Pena de Captura e verde do capim
	static final int DESTAQUE = 0xFFFFC23D, TEXTO = 0xFFFFF4E0, SUAVE = 0xFFDCC3A0, APAGADO = 0xFF85705C;
	static final int VERMELHO = 0xFFE8413A, AMARELO = 0xFFF2C14E, ROXO = 0xFFE0115F, VERDE = 0xFF7BCB45;
	/** Energia: laranja de milho (o dourado fica para os destaques). */
	static final int ENERGIA = 0xFFFF9F2E;

	private final Lingua lingua = Lingua.daTela();
	JsonObject estado;
	private String menu = "principal";
	/** Cartão de boas-vindas da primeira Rinha (aparece uma vez; lembrado em config/galetocraft_boas_vindas.txt). */
	private boolean boasVindas = !jaViuBoasVindas();
	/** A Rinha da estreia ensina com balões, um de cada vez, e as boas-vindas não aparecem mais. */
	final Licoes licoes = new Licoes();
	/** Onde os botões que as lições mostram estão desenhados agora. */
	private Licoes.Alvo alvoGolpe, alvoItens, alvoPena, alvoTorcida;
	private int torcidaNoComeco = -1;
	/** Opção do jogador: toda Rinha acelerada (fica no computador dele; o servidor é avisado ao abrir a tela). */
	private boolean sempreAcelerado = java.nio.file.Files.exists(arquivoAcelerado());
	private boolean ritmoEnviado;
	String aba; // null = sem a janela de Detalhes; "meu", "adv" ou "ajuda"
	/** Pena de Ritmo nesta rodada: 0 = não usar, 1 = no ataque (+12%), 2 = na Guarda (+15 EN se acertar). */
	private int penaModo;
	/** Guarda escolhida (−1 = neutra) e região mirada; ficam escolhidas de um turno para o outro. */
	private int guarda = -1, mira = Regiao.TRONCO.ordinal();
	/** Golpe escolhido esperando a mira. */
	private int golpeEscolhido = -1;
	/** Golpe de troca (Maré de Retirada...) esperando a escolha de quem entra. */
	private int golpeTroca = -1;
	/** O item que vai para alguém do banco (Sais de Cheiro, Sopa de Pedra), enquanto se escolhe quem; null = nenhum. */
	private JsonObject itemDoBanco;
	private int regiaoSobMouse = -1;
	private boolean aguardando;
	/** F1, como no resto do jogo: some tudo da frente enquanto os golpes acontecem. Na hora de escolher, a tela volta sozinha. */
	private static boolean soLuta;
	/** Para os filmes: não volta nem na hora de escolher. */
	public static boolean filmando;
	private int golpeSobMouse = -1;
	/** Para o teste automático: mostra os detalhes deste golpe como se o mouse estivesse em cima. */
	private int golpeForcado = -1;
	int inicioAreasJanela;
	final List<Area> areas = new ArrayList<>();

	/** Altura da prateleira de itens, de uma linha de golpe, de um botão do canto e do caderno. */
	private static final int PRATELEIRA_A = 90, LINHA_A = 18, BOTAO_A = 17, CADERNO_A = 38, BANDO_A = 23;
	private static final int BORDA = 5, VAO = 2;

	// onde cada coisa fica neste quadro
	private RinhaPlacas.Caixa lista, botoes, caderno, torcida, cantinho;
	private int topoDoPainel;
	/** 1 na vez da pessoa, 0 enquanto os galetos agem: a lista e os botões entram e saem deslizando. */
	private double abre;
	private long quadroAntes;
	/** HUD do Minecraft (itens, vida, fome) escondido durante a Rinha: o treinador fica invencível. */
	private boolean hudGuardado, hudAntes;

	// animação
	private int ultimoEvento;
	private long tremerMeuAte, tremerAdvAte;

	record Area(int x, int y, int w, int h, Runnable acao) {
		boolean contem(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	/** A Rinha abriu agora: faixa "VS" de apresentação (07/12). */
	private final long abertura = System.currentTimeMillis();
	/** Carimbo de impacto na tela, em estilo de cordel (xilogravura em duas cores). */
	private String carimboTexto;
	private int carimboCor, ultimoCarimbo;
	private long carimboInicio;
	/** Por quantos milésimos de segundo o carimbo aparece grande, ao chegar. */
	private static final int CARIMBO_ENTRA = 120;
	/** A fita da passiva que acabou de agir, de cada lado (0 = o seu, 1 = o adversário): o nome, a última vista, desde quando e até quando. */
	private final String[] fitaNome = new String[2];
	private final int[] fitaVista = new int[2];
	private final long[] fitaDesde = new long[2], fitaAte = new long[2];
	/** Quanto a fita fica na tela. */
	private static final int FITA_MS = 1900;

	/** Ganho da Torcida subindo da barra ("+20 golpe inédito"). */
	private record FlutTorcida(String texto, int cor, long inicio) {}

	private final List<FlutTorcida> flutTorcida = new ArrayList<>();
	private int ultimoTorcida;
	/** A torcida acabou de encher: a barra pisca forte por um instante. */
	private long festaTorcida;
	private boolean torcidaAcesaAntes;

	public TelaRinha(JsonObject estado) {
		super(Component.literal("Rinha"));
		atualizar(estado);
	}

	public void atualizar(JsonObject novo) {
		final boolean eraReproduzindo = estado != null && estado.get("reproduzindo").getAsBoolean();
		this.estado = novo;
		final boolean reproduzindo = novo.get("reproduzindo").getAsBoolean();
		// a vez voltou: acabou a rodada que se via, ou (acelerada) ela passou inteira entre um recado do servidor e o outro
		final boolean voltouAVez = !reproduzindo && (eraReproduzindo || aguardando);
		if (!reproduzindo)
			aguardando = false;
		if (novo.get("trocaObrigatoria").getAsBoolean())
			menu = "galetos";
		else if (eraReproduzindo && !reproduzindo)
			menu = "principal";
		// Torcida cheia: o próximo golpe já sai embalado, sem ninguém precisar saber disso. Quem quer guardar para depois desliga (E)
		if (voltouAVez && !comMira() && torcidaAcesa())
			penaModo = 1;
		if (!reproduzindo)
			penaModo = comMira() ? Math.min(penaModo, novo.get("penaRitmo").getAsInt() > 0 ? 2 : 0)
					: torcidaAcesa() ? Math.min(penaModo, 1) : 0;
		// número flutuante de dano/cura
		if (novo.has("evento")) {
			final JsonObject ev = novo.getAsJsonObject("evento");
			final int id = ev.get("id").getAsInt();
			if (id != ultimoEvento) {
				ultimoEvento = id;
				final boolean meu = "meu".equals(ev.get("lado").getAsString());
				final boolean cura = "cura".equals(ev.get("tipo").getAsString());
				placas.numero(!meu, (cura ? "+" : "−") + ev.get("valor").getAsInt(), cura ? 0xFF8BE05A : 0xFFFF5A48);
				if (!cura) {
					if (meu)
						tremerMeuAte = System.currentTimeMillis() + 280;
					else
						tremerAdvAte = System.currentTimeMillis() + 280;
				}
			}
		}
		// carimbo de impacto ("SUPER EFICAZ!", "NOCAUTE!", "EMBALO!", "VITÓRIA!")
		if (novo.has("impacto")) {
			final JsonObject im = novo.getAsJsonObject("impacto");
			final int id = im.get("id").getAsInt();
			if (id > ultimoCarimbo) {
				ultimoCarimbo = id;
				// acelerada, "2º acerto!", "3º acerto!"... vêm colados: o papel troca de palavra sem crescer de novo, senão a tela pisca
				carimboInicio = System.currentTimeMillis() - (sempreAcelerado && carimboTexto != null ? CARIMBO_ENTRA : 0);
				carimboTexto = im.get("texto").getAsString();
				carimboCor = im.get("cor").getAsInt();
			}
		}
		passivaAgiu(novo, "passivaMinha", 0);
		passivaAgiu(novo, "passivaDele", 1);
		// Torcida: cada ganho sobe flutuando da barra ("+20 golpe inédito"); ao encher, a barra faz festa
		if (novo.has("torcidaEventos")) {
			long quando = System.currentTimeMillis();
			for (JsonElement el : novo.getAsJsonArray("torcidaEventos")) {
				final JsonObject ev = el.getAsJsonObject();
				final int id = ev.get("id").getAsInt();
				if (id <= ultimoTorcida)
					continue;
				ultimoTorcida = id;
				final int pts = ev.get("pontos").getAsInt();
				final boolean meu = ev.get("meu").getAsBoolean();
				final String txt = (pts > 0 ? "+" : "−") + Math.abs(pts) + " " + ev.get("motivo").getAsString();
				flutTorcida.add(new FlutTorcida(meu ? txt : novo.getAsJsonObject("desafio").get("curto").getAsString() + " " + txt, pts < 0 ? APAGADO : meu ? 0xFFFFE07A : 0xFFFF8A7A, quando));
				quando += 260;
			}
		}
		if (novo.has("estreia") && torcidaNoComeco < 0) {
			licoes.ligar();
			fecharBoasVindas();
		}
		if (torcidaNoComeco < 0 && novo.has("torcida"))
			torcidaNoComeco = novo.getAsJsonObject("torcida").get("valor").getAsInt();
		if (novo.has("torcida")) {
			final boolean acesa = novo.getAsJsonObject("torcida").get("acesa").getAsBoolean();
			if (acesa && !torcidaAcesaAntes)
				festaTorcida = System.currentTimeMillis();
			torcidaAcesaAntes = acesa;
		}
		registro.ouvir(novo);
	}

	/** Chegou a notícia de que a passiva deste lado agiu: a fita desce ou, se ainda está à vista, fica mais um pouco. */
	private void passivaAgiu(JsonObject novo, String campo, int lado) {
		if (!novo.has(campo))
			return;
		final JsonObject p = novo.getAsJsonObject(campo);
		final int id = p.get("id").getAsInt();
		if (id <= fitaVista[lado])
			return;
		fitaVista[lado] = id;
		final long agora = System.currentTimeMillis();
		final String nome = p.get("nome").getAsString();
		if (agora >= fitaAte[lado] || !nome.equals(fitaNome[lado]))
			fitaDesde[lado] = agora;
		fitaNome[lado] = nome;
		fitaAte[lado] = agora + FITA_MS;
	}

	/** O nome que está na fita deste lado agora, ou null (também usado pelo teste automático). */
	public String fitaDaPassiva(boolean adversario) {
		final int l = adversario ? 1 : 0;
		return System.currentTimeMillis() < fitaAte[l] ? fitaNome[l] : null;
	}

	/** Há quanto tempo a fita apareceu ou quanto falta para ela sumir, o que for menor. */
	long fitaMeio(boolean adversario) {
		final int l = adversario ? 1 : 0;
		final long agora = System.currentTimeMillis();
		return Math.min(agora - fitaDesde[l], fitaAte[l] - agora);
	}

	/** Até quando a plaquinha deste lado treme do golpe que levou. */
	long tremeAte(boolean adversario) {
		return adversario ? tremerAdvAte : tremerMeuAte;
	}

	public JsonObject estado() {
		return estado;
	}

	public boolean aguardando() {
		return aguardando || estado.get("reproduzindo").getAsBoolean();
	}

	/** Envia a escolha do turno ao servidor (também usado pelo teste automático). */
	public void enviar(String tipo, int indice) {
		if (aguardando())
			return;
		aguardando = true;
		licoes.agiu(tipo);
		ClientPlayNetworking.send(new RedeRinha.Acao(tipo, indice, penaModo, mira, guarda));
		menu = "principal";
		golpeEscolhido = -1;
		golpeTroca = -1;
		itemDoBanco = null;
		penaModo = 0;
		fugirDesde = 0;
	}

	/** Um item para quem está no banco: abre o bando, e só quem pode receber fica aceso. */
	void escolherNoBanco(JsonObject item) {
		itemDoBanco = item;
		golpeTroca = -1;
		menu = "galetos";
	}

	/** O galeto {@code k} foi escolhido no bando: recebe o item, entra com o golpe de troca ou só entra. */
	private void escolherGaleto(int k) {
		if (itemDoBanco != null) {
			usarNoBanco(itemDoBanco.get("indice").getAsInt(), k);
		} else if (golpeTroca >= 0 && !estado.get("trocaObrigatoria").getAsBoolean())
			enviarGolpeTroca(golpeTroca, k);
		else
			enviar("troca", k);
	}

	/** Manda o item e, no campo da região, o galeto do banco que recebe (também usado pelo teste). */
	public void usarNoBanco(int item, int quem) {
		if (aguardando())
			return;
		aguardando = true;
		licoes.agiu("item");
		ClientPlayNetworking.send(new RedeRinha.Acao("item", item, 0, quem, guarda));
		menu = "principal";
		itemDoBanco = null;
		penaModo = 0;
	}

	/** Para o teste automático: abre a escolha de quem entra com um golpe de troca. */
	public void prepararGolpeTroca(int golpe) {
		golpeTroca = golpe;
		menu = "galetos";
	}

	/** Golpe de troca: manda o golpe e, no campo da região, o aliado da reserva que entra (também usado pelo teste). */
	public void enviarGolpeTroca(int golpe, int reserva) {
		if (aguardando())
			return;
		aguardando = true;
		licoes.agiu("golpe");
		ClientPlayNetworking.send(new RedeRinha.Acao("golpe", golpe, penaModo, reserva, guarda));
		menu = "principal";
		golpeEscolhido = -1;
		golpeTroca = -1;
		penaModo = 0;
	}

	/** Para o teste automático: abrir um submenu ou a janela de Detalhes ("meu", "adv", "ajuda" ou null). */
	public void abrirMenu(String nome) {
		if ("itens".equals(nome)) {
			if (itens.vazio()) {
				RinhaItens.negar();
				return;
			}
			itens.abrir();
		}
		this.menu = "golpes".equals(nome) ? "principal" : nome; // os golpes moram no painel de sempre
		fugirDesde = 0;
	}

	public void abrirDetalhes(String aba) {
		this.aba = aba;
	}

	public void destacarGolpe(int i) {
		this.golpeForcado = i;
	}

	/** Para o teste automático: liga o botão EMBALO (como clicar nele com a torcida cheia). */
	public void ligarEmbalo() {
		penaModo = 1;
	}

	/** Para o teste automático: escolher a guarda e a mira. */
	public void definirGuardaEMira(int guarda, int mira) {
		this.guarda = guarda;
		this.mira = mira;
	}

	/** Para o teste automático: abrir a tela de mira para um golpe. */
	public void escolherGolpe(int i) {
		this.golpeEscolhido = i;
		this.menu = "mira";
	}

	/** Para o teste automático: quantos golpes o galeto em campo tem equipados. */
	public int quantosGolpes() {
		return estado.getAsJsonArray("golpes").size();
	}

	@Override
	protected void init() {
		super.init();
		if (sempreAcelerado && !ritmoEnviado)
			ClientPlayNetworking.send(new RedeRinha.Acao("ritmo", 1, 0, 0, -1));
		ritmoEnviado = true;
		if (!hudGuardado && minecraft != null) {
			hudAntes = minecraft.options.hideGui;
			minecraft.options.hideGui = true;
			hudGuardado = true;
		}
	}

	/** O treinador fica parado (o servidor confere): sem isto ele afundaria na água e seria puxado de volta a cada instante. */
	@Override
	public void tick() {
		super.tick();
		final var p = minecraft == null ? null : minecraft.player;
		if (p != null && !p.isPassenger())
			p.setDeltaMovement(0, p.isInLiquid() || p.onClimbable() ? 0 : Math.min(p.getDeltaMovement().y, 0), 0);
	}

	@Override
	public void removed() {
		if (hudGuardado && minecraft != null)
			minecraft.options.hideGui = hudAntes;
		hudGuardado = false;
		super.removed();
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	/** Ela se desenha em cima do mundo: aparece no lugar, sem deslizar. */
	@Override
	boolean desliza() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		// sem escurecer nem desfocar: a Rinha acontece no próprio mundo
	}

	// ================================================================== desenho básico

	/** Retângulo com cantos arredondados (raio 2), sem sobrepor pixels (a transparência fica uniforme). */
	private static void caixa(GuiGraphics g, int x, int y, int w, int h, int cor) {
		if (w < 4 || h < 4) {
			g.fill(x, y, x + w, y + h, cor);
			return;
		}
		g.fill(x + 2, y, x + w - 2, y + 1, cor);
		g.fill(x + 1, y + 1, x + w - 1, y + 2, cor);
		g.fill(x, y + 2, x + w, y + h - 2, cor);
		g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, cor);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, cor);
	}

	private static void contorno(GuiGraphics g, int x, int y, int w, int h, int cor) {
		g.fill(x + 2, y, x + w - 2, y + 1, cor);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, cor);
		g.fill(x, y + 2, x + 1, y + h - 2, cor);
		g.fill(x + w - 1, y + 2, x + w, y + h - 2, cor);
		g.fill(x + 1, y + 1, x + 2, y + 2, cor);
		g.fill(x + w - 2, y + 1, x + w - 1, y + 2, cor);
		g.fill(x + 1, y + h - 2, x + 2, y + h - 1, cor);
		g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, cor);
	}

	/** Painéis da Rinha são tábuas de madeira com pregos (terreiro), como no Galetário o papel é pergaminho. */
	private static void cartao(GuiGraphics g, int x, int y, int w, int h, int fundo, int borda) {
		tabua(g, x, y, w, h, false);
	}

	static final Identifier TABUA = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/tabua"),
			TABUA_VERMELHA = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/tabua_vermelha"),
			PLACA = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/placa"),
			PLACA_SOBRE = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/placa_sobre"),
			PLACA_OFF = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/placa_off");

	/** Tábua com sombra: natural (seu lado, painéis) ou pintada de vermelho (adversário). */
	static void tabua(GuiGraphics g, int x, int y, int w, int h, boolean vermelha) {
		g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x60000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, vermelha ? TABUA_VERMELHA : TABUA, x, y, w, h);
	}

	private void texto(GuiGraphics g, String s, float x, float y, int cor, float escala) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala, escala);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	private static int comAlfa(int cor, int alfa) {
		return (alfa << 24) | (cor & 0xFFFFFF);
	}

	static Elemento elemento(String nome) {
		try {
			return nome == null || nome.isEmpty() ? null : Elemento.valueOf(nome);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	static int corHp(double fracao) {
		return fracao > 0.5 ? VERDE : fracao > 0.2 ? AMARELO : VERMELHO;
	}

	private List<FormattedCharSequence> quebrar(String s, int largura) {
		return font.split(Component.literal(s), largura);
	}

	void dica(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String... linhas) {
		if (mx < x || mx >= x + w || my < y || my >= y + h)
			return;
		final List<FormattedCharSequence> l = new ArrayList<>();
		for (String s : linhas)
			l.addAll(quebrar(s, 180));
		Terreiro.dica(g, font, l, mx, my);
	}

	// ================================================================== quadro

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		// com a ficha ou o cartão de boas-vindas por cima, o que ficou atrás não reage ao mouse
		final boolean coberta = aba != null || boasVindas;
		final int mx = coberta ? -999 : mouseX, my = coberta ? -999 : mouseY;
		areas.clear();
		if (filmando || soLuta && aguardando() && !boasVindas && aba == null)
			return;
		alvoGolpe = alvoItens = alvoPena = alvoTorcida = null;
		golpeSobMouse = -1;
		regiaoSobMouse = -1;
		medir();

		final List<RinhaPlacas.Caixa> pe = new ArrayList<>(List.of(caderno));
		if (!aguardando()) {
			pe.add(botoes);
			pe.add(temChamada() ? new RinhaPlacas.Caixa(lista.x(), lista.y() - 15, lista.w(), lista.h() + 15) : lista);
		}
		final List<RinhaPlacas.Caixa> alto = new ArrayList<>(List.of(torcida));
		if (!comMira() && quantosNoCampo() > 0)
			alto.add(caixaDoCampo(torcida));
		alto.add(cantinho);
		final RinhaPlacas.Caixa ganhos = comMira() ? null : caixaDosGanhos();
		if (ganhos != null)
			alto.add(ganhos);
		if (camara.corte() != 1) { // enquanto a câmera mostra só quem faz um golpe especial, as placas saem da frente dele
			placas.desenhar(g, font, alto, pe, mx, my);
			if (!comMira())
				painelTorcida(g, torcida.x(), torcida.y(), torcida.w(), mx, my);
			ferramentas(g, cantinho.x(), cantinho.y(), cantinho.w(), cantinho.h(), mx, my);
			doLado(g, mx, my);
		}
		doCaderno(g, mx, my);
		nomeDoAngulo(g);
		carimboImpacto(g);
		if (estado.has("pular") && aba == null) { // o último já caiu: quem não quer ler o resto sai daqui
			final int y = height - 26, meio = caderno.x() + caderno.w() + 6 + 40 > width / 2 ? caderno.x() + caderno.w() + 46 : width / 2;
			final int[] c = PularFesta.desenhar(g, font, meio, y, false, my >= y && my < y + 18 && Math.abs(mx - meio) < 40);
			areas.add(new Area(c[0], c[1], c[2], c[3], TelaRinha::pular));
		}
		if (registro.aberto())
			registro.pergaminho(g, font, width, height, !aguardando() ? lista.x() - 8 : width);
		if (aba != null)
			detalhes.janelaDetalhes(g, mouseX, mouseY);
		if (boasVindas && System.currentTimeMillis() - abertura > 1900)
			cartaoBoasVindas(g, mouseX, mouseY);
		faixaVS(g);
		if (licoes.ligadas() && aba == null && System.currentTimeMillis() - abertura > 1900)
			ensinar(g, mouseX, mouseY);
		golpeAceso = golpeSobMouse;
	}

	/** Onde cada coisa ficou neste quadro, em pontos da interface: "efeitos_meu", "efeitos_adv", "campo", "registro", "golpe0"... (para os testes). */
	private final java.util.Map<String, double[]> lugares = new java.util.HashMap<>();

	void lugar(String nome, double x, double y, double w, double h) {
		lugares.put(nome, new double[] { x + w / 2, y + h / 2 });
	}

	public double[] testeLugar(String nome) {
		return lugares.get(nome);
	}

	/** A plaquinha de um dos dois, {x, y, largura, altura}, e onde o galeto dela está na tela, {x, y} (para os testes). */
	public double[] testePlaca(boolean adversario) {
		final RinhaPlacas.Caixa c = placas.caixa(adversario);
		final double[] a = placas.ancora(adversario);
		return new double[] { c.x(), c.y(), c.w(), c.h(), a[0], a[1] };
	}

	/** Onde estão a lista, os botões e o caderno, {x, y, largura, altura} de cada um (para os testes). */
	public int[][] testeCantos() {
		return java.util.stream.Stream.of(lista, botoes, caderno, torcida, cantinho).map(c -> new int[] { c.x(), c.y(), c.w(), c.h() }).toArray(int[][]::new);
	}

	// ------------------------------------------------------------------ os cantos

	/** Onde cada coisa fica neste quadro. */
	private void medir() {
		final long agora = System.nanoTime();
		final double dt = quadroAntes == 0 ? 0 : Math.min(0.1, (agora - quadroAntes) / 1e9), quer = aguardando() ? 0 : 1;
		quadroAntes = agora;
		abre = Math.abs(quer - abre) < 0.02 ? quer : abre + (quer - abre) * (1 - Math.exp(-16 * dt));

		final int w, h;
		switch (menu) {
			case "itens" -> {
				w = Math.clamp(width * 54 / 100, 178, 230);
				h = PRATELEIRA_A;
			}
			case "galetos" -> {
				final int n = estado.getAsJsonArray("equipe").size();
				w = Math.clamp(width * 38 / 100, 138, 172);
				h = n * (BANDO_A + VAO) - VAO + (estado.get("trocaObrigatoria").getAsBoolean() ? 0 : VAO + 14);
			}
			default -> {
				w = larguraDosGolpes();
				h = Math.max(1, estado.getAsJsonArray("golpes").size()) * (LINHA_A + VAO) - VAO;
			}
		}
		lista = new RinhaPlacas.Caixa(width - BORDA - w, height - BORDA - h, w, h);
		final int esquerda = Math.min(196, lista.x() - BORDA - 8);
		botoes = new RinhaPlacas.Caixa(BORDA, height - BORDA - BOTAO_A, esquerda, BOTAO_A);
		final int ca = "itens".equals(menu) ? PRATELEIRA_A - BOTAO_A - 3 : golpeAceso() == null ? CADERNO_A : alturaDoGolpe(golpeAceso(), esquerda);
		caderno = new RinhaPlacas.Caixa(BORDA, height - BORDA - ca - (int) Math.round((BOTAO_A + 3) * abre), esquerda, ca);
		final int tw = Math.min(104, width / 3);
		torcida = new RinhaPlacas.Caixa((width - tw) / 2, 4, tw, estado.has("torcidaAdv") ? 21 : 15);
		cantinho = new RinhaPlacas.Caixa(width - BORDA - 70, 4, 70, 13);
	}

	private int larguraDosGolpes() {
		int w = 0;
		for (JsonElement e : estado.getAsJsonArray("golpes")) {
			final JsonObject gp = e.getAsJsonObject();
			w = Math.max(w, 26 + font.width(gp.get("nome").getAsString()) + direitaDoGolpe(gp));
		}
		return Math.clamp(w, 122, Math.max(122, Math.min(196, width * 43 / 100)));
	}

	/** O que vai à direita do nome do golpe: se ele ataca ou ajuda, a seta de forte ou fraco e o fôlego que ele gasta. */
	private int direitaDoGolpe(JsonObject gp) {
		final int custo = gp.get("energia").getAsInt();
		return Simples.MARCA + (vantagem(gp) == 0 ? 0 : 10) + (custo > 0 ? (Simples.ligado() ? Simples.larguraDoFolego(custo) + 4 : font.width(String.valueOf(custo)) + 6) + 2 : 0) + 3;
	}

	private static int vantagem(JsonObject gp) {
		return gp.has("vantagem") ? gp.get("vantagem").getAsInt() : 0;
	}

	/** O que aparece no canto direito, na vez da pessoa: os golpes, o bando ou os itens; e à esquerda os três botões. */
	private void doLado(GuiGraphics g, int mx, int my) {
		topoDoPainel = lista.y();
		if (abre < 0.02)
			return;
		if ("mira".equals(menu) || "guarda".equals(menu)) {
			painelLargo(g, mx, my);
			return;
		}
		final int antes = areas.size();
		g.pose().pushMatrix();
		g.pose().translate(Math.round((1 - abre) * (lista.w() + BORDA + 4)), 0);
		switch (menu) {
			case "itens" -> {
				tabua(g, lista.x(), lista.y(), lista.w(), lista.h(), false);
				alvoPena = itens.desenhar(g, font, lista.x() + 6, lista.y() + 6, lista.w() - 12, lista.h() - 12, mx, my);
			}
			case "galetos" -> menuGaletos(g, lista.x(), lista.y(), lista.w(), mx, my);
			default -> menuGolpes(g, mx, my);
		}
		if (temChamada())
			chamada(g);
		g.pose().popMatrix();
		g.pose().pushMatrix();
		g.pose().translate(0, Math.round((1 - abre) * (BOTAO_A + BORDA + 4)));
		osTresBotoes(g, mx, my);
		g.pose().popMatrix();
		if (aguardando()) { // está saindo: já não é botão
			areas.subList(antes, areas.size()).clear();
			alvoGolpe = alvoItens = alvoPena = null;
			golpeSobMouse = -1;
		}
		if (comMira() && "principal".equals(menu))
			rodapeMira(g, BORDA, caderno.y() - 16, 12, mx, my, aba == null);
	}

	private boolean temChamada() {
		return !licoes.ligadas() && !"itens".equals(menu) && !"mira".equals(menu) && !"guarda".equals(menu);
	}

	/** Na vez da pessoa, em cima da lista: uma linha curta com o que fazer. */
	private void chamada(GuiGraphics g) {
		final boolean cai = estado.get("trocaObrigatoria").getAsBoolean(), embalo = penaModo == 1;
		final String txt = Textos.s(cai ? "rinha.chamada.quem_entra" : "galetos".equals(menu) ? itemDoBanco != null ? "rinha.chamada.quem_recebe" : "rinha.chamada.trocar" : embalo ? "rinha.chamada.embalo" : "rinha.chamada.golpe");
		final int w = font.width(txt) + 10;
		flamula(g, width - BORDA - w, lista.y() - 14, w, 12, cai ? 0xFF9E2A22 : embalo ? 0xFF8A5A14 : 0xFF2F6B3A, txt);
	}

	/** O caderno: o que está acontecendo; com o mouse num golpe, o que ele faz; com os itens abertos, o item aceso. */
	private void doCaderno(GuiGraphics g, int mx, int my) {
		// na lição da Pena o balão que aponta para ITENS fica aqui
		if ("mira".equals(menu) || "guarda".equals(menu) || licoes.atual() == Licoes.Licao.PENA && !aguardando() && !"itens".equals(menu))
			return;
		final int x = caderno.x(), y = caderno.y(), w = caderno.w(), h = caderno.h();
		g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x50000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, y, w, h);
		final JsonObject golpe = golpeAceso();
		if ("itens".equals(menu) && !aguardando())
			itens.ficha(g, font, x + 8, y + 8, w - 16, h - 14);
		else if (golpe != null)
			infoGolpe(g, x + 8, y + 8, w - 16, h - 14, golpe);
		else {
			registro.caderno(g, font, x + 8, y + 5, w - 16 - 18, CADERNO_A - 8);
			// o selo de cera com a rodada
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("selo"), x + w - 21, y - 3, 22, 22);
			final String t = String.valueOf(estado.get("turno").getAsInt());
			g.drawString(font, t, x + w - 10 - font.width(t) / 2, y + 4, 0xFFFFD86A, false);
			final boolean s = aba == null && mx >= x && mx < x + w && my >= y && my < y + h;
			pergaminhoPequeno(g, x + w - 16, y + h - 14, s || registro.aberto());
			lugar("registro", x, y, w, h);
			areas.add(new Area(x, y, w, h, () -> registro.abrir(!registro.aberto())));
			dica(g, mx, my, x + w - 21, y - 3, 22, 22, Textos.s("rinha.tela.turno", t));
			dica(g, mx, my, x + w - 18, y + h - 16, 16, 14, Textos.s("rinha.tela.tecla", Textos.s("rinha.registro"), "L"), Textos.s("rinha.registro.dica"));
		}
	}

	/** O golpe que o mouse aponta (o do quadro anterior: o caderno se mede antes da lista), ou null. */
	private JsonObject golpeAceso() {
		final JsonArray gs = estado.getAsJsonArray("golpes");
		return golpeAceso >= 0 && golpeAceso < gs.size() && !aguardando() && "principal".equals(menu) ? gs.get(golpeAceso).getAsJsonObject() : null;
	}

	private int golpeAceso = -1;

	private int alturaDoGolpe(JsonObject gp, int w) {
		int linhas = font.split(Component.literal(gp.get("descricao").getAsString()), w - 16).size() + (vantagem(gp) == 0 ? 0 : 1);
		if (gp.has("motivo"))
			linhas += font.split(Component.literal(gp.get("motivo").getAsString()), w - 16).size();
		return Math.max(CADERNO_A, 21 + 10 * linhas + 14);
	}

	/** Um rolo de papel de 11 por 9. */
	private static void pergaminhoPequeno(GuiGraphics g, int x, int y, boolean aceso) {
		g.fill(x, y, x + 11, y + 9, 0xFF24140A);
		g.fill(x + 1, y + 1, x + 10, y + 8, aceso ? 0xFFFFF6D8 : 0xFFE4CFA0);
		for (int i = 0; i < 3; i++)
			g.fill(x + 2, y + 2 + i * 2, x + (i == 2 ? 6 : 9), y + 3 + i * 2, 0xFF7A5A34);
	}

	/** O nome do ângulo, por um instante, quando ele muda. */
	private void nomeDoAngulo(GuiGraphics g) {
		if (camara.mudouFaz() > 1200)
			return;
		final String txt = Textos.s("rinha.camera." + camara.angulo().name().toLowerCase(java.util.Locale.ROOT));
		final int w = font.width(txt) + 12, x = (width - w) / 2, y = height / 2 + 24;
		AjudaNaTela.placa(g, x, y, w, 14);
		g.drawString(font, txt, x + 6, y + 3, DESTAQUE, true);
	}

	/** Começou um golpe que só uma espécie sabe: se esta é a luta dele, a câmera chega perto. */
	public static void especial(String qual, br.galetocraft.entidade.GaloEntity de, br.galetocraft.entidade.GaloEntity em, int ticks) {
		if (net.minecraft.client.Minecraft.getInstance().screen instanceof TelaRinha t && t.estado.has("corpoMeu")
				&& java.util.stream.Stream.of("corpoMeu", "corpoDele").anyMatch(k -> t.estado.get(k).getAsInt() == de.getId()))
			t.camara.golpe(qual, de, em, ticks);
	}

	/** O golpe especial ainda tem outra pancada, daqui a tantos tiques: a câmera espera por ela. */
	public static void especialSegue(br.galetocraft.entidade.GaloEntity de, int ticks) {
		if (net.minecraft.client.Minecraft.getInstance().screen instanceof TelaRinha t)
			t.camara.segue(de, ticks);
	}

	/** Em que corte de um golpe especial a câmera está: 0 = nenhum, 1 = quem faz, 2 = o impacto (para os testes). */
	public int testeCorte() {
		return camara.corte();
	}

	@Override
	public Camara camara(float tick) {
		final Camara c = camara.quadro(estado, tick);
		return c == null ? null : new Camara(c.onde().add(EfeitosDosGolpes.tremor(tick)), c.giro(), c.desce(), c.deFora());
	}

	@Override
	public boolean tapa(net.minecraft.world.entity.Entity quem) {
		return camara.tapa(quem, estado);
	}

	/** Em que ângulo está a câmera: CINEMA, DE_TRAS, DO_ALTO, DA_FRENTE ou LIVRE (para os testes). */
	public String testeAngulo() {
		return camara.angulo().name();
	}

	void testeCinema() {
		camara.ir(CamaraDaRinha.Angulo.CINEMA);
	}

	/** As frases guardadas e se o pergaminho está aberto (para os testes). */
	public int testeFrases() {
		return registro.quantas();
	}

	public boolean testeRegistroAberto() {
		return registro.aberto();
	}

	/** Estreia: escolhe a lição da hora e aponta para o lugar dela. */
	private void ensinar(GuiGraphics g, int mx, int my) {
		final JsonObject adv = estado.getAsJsonObject("adv");
		final double vigor = adv.get("hp").getAsDouble() / adv.get("hpMax").getAsDouble();
		licoes.olhar(!aguardando() && !estado.get("trocaObrigatoria").getAsBoolean(),
				estado.getAsJsonObject("torcida").get("valor").getAsInt() >= Math.min(torcidaNoComeco + 1, br.galetocraft.rinha.Torcida.PONTA),
				vigor > 0 && vigor <= br.galetocraft.estreia.Elenco.get().cansado() && estado.get("temPenaCaptura").getAsBoolean());
		licoes.botaoJaSei(g, font, BORDA, 4, mx, my);
		if (licoes.atual() == null)
			return;
		// o balão dos golpes fica no vão entre o caderno e a lista: não tapa nenhum dos dois galetos
		final Licoes.Alvo tela = new Licoes.Alvo(4, 4, width - 8, height - 8), vao = new Licoes.Alvo(caderno.x() + caderno.w() + 6, 4, width, height - 8);
		switch (licoes.atual()) {
			case GOLPE -> licoes.balao(g, font, vao, aguardando() || !"principal".equals(menu) ? null : new Licoes.Alvo(lista.x(), lista.y(), lista.w(), lista.h()), "estreia.licao.golpe", Licoes.Lugar.AO_LADO);
			case TORCIDA -> licoes.balao(g, font, new Licoes.Alvo(4, 4, width / 2 + 9, height - 8), alvoTorcida, "estreia.licao.torcida", Licoes.Lugar.EMBAIXO);
			case PENA -> {
				if (alvoPena == null)
					licoes.balao(g, font, tela, alvoItens, "estreia.licao.pena", Licoes.Lugar.ACIMA);
				else
					licoes.balao(g, font, new Licoes.Alvo(4, 4, alvoPena.x() + alvoPena.w() + 2, height - 8), alvoPena, "estreia.licao.pena.2", Licoes.Lugar.ACIMA);
			}
		}
	}

	/** O nome da lição que está na tela, ou "" (para os testes). */
	public String licao() {
		return licoes.atual() == null ? "" : licoes.atual().name();
	}

	/** Quantas linhas um texto de lição ocupa no balão (para os testes). */
	public static int linhasDaLicao(String texto) {
		return Licoes.linhas(net.minecraft.client.Minecraft.getInstance().font, texto);
	}

	/** O meio do botão "Já sei jogar", {x, y}, ou null fora da estreia (para os testes). */
	public double[] botaoJaSei() {
		return licoes.ligadas() ? licoes.centroDoJaSei() : null;
	}

	/** O meio do botão ITENS do menu principal, {x, y} (para os testes). */
	public double[] botaoItens() {
		return new double[] { alvoItens.x() + alvoItens.w() / 2.0, alvoItens.y() + alvoItens.h() / 2.0 };
	}

	/** Para os testes: o menu aberto, o item aceso na prateleira e se o golpe desta rodada vai embalado. */
	public String testeMenu() {
		return menu;
	}

	public int testeItem() {
		return itens.teste();
	}

	public boolean testeEmbalo() {
		return penaModo == 1;
	}

	/** O meio do botão da bandinha, {x, y} (para os testes). */
	public double[] botaoBandinha() {
		return bandinhaNaTela;
	}

	/** Texto em letra inteira com contorno escuro (cordel): escala inteira para continuar nítido. */
	void textoImpresso(GuiGraphics g, String s, int x, int y, int cor, int sombra, int contorno, int escala) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala, escala);
		for (int[] d : new int[][] { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } })
			g.drawString(font, s, d[0], d[1], contorno, false);
		if (sombra != 0)
			g.drawString(font, s, 1, 1, sombra, false);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	/**
	 * Faixa de apresentação "VS" na abertura da Rinha (como nos jogos de luta): uma faixa de cordel atravessa a tela, o
	 * seu galeto entra pela esquerda e o adversário pela direita, com os retratos e os nomes; some em ~2 s.
	 */
	private void faixaVS(GuiGraphics g) {
		final long t = System.currentTimeMillis() - abertura;
		if (t > 1900 || estado == null || !estado.has("meu") || !estado.has("adv"))
			return;
		final float entra = Math.min(1f, t / 280f);
		final float sai = t > 1550 ? Math.max(0f, 1 - (t - 1550) / 350f) : 1f;
		final int alfa = (int) (240 * sai);
		g.fill(0, 0, width, height, comAlfa(0xFF140A05, (int) (120 * sai)));
		final int h = 80, y = height / 2 - h / 2 - 16, meio = width / 2;
		final int desl = (int) ((1 - entra) * (meio + 20));
		// a faixa: tinta escura do seu lado, vermelho-crista do lado do adversário, filetes creme duplos (capa de cordel)
		g.fill(-desl, y, meio - desl, y + h, comAlfa(0xFF2B1B13, alfa));
		g.fill(meio + desl, y, width + desl, y + h, comAlfa(0xFF6E1A14, alfa));
		for (int k : new int[] { 2, 5, h - 6, h - 3 })
			g.fill(0, y + k, width, y + k + 1, comAlfa(0xFFF0DFB6, alfa));
		if (sai < 0.6f)
			return;
		final JsonObject meu = estado.getAsJsonObject("meu"), adv = estado.getAsJsonObject("adv");
		final int r = h - 18, ry = y + 9;
		final int xm = meio - 34 - r - desl, xa = meio + 34 + desl;
		for (int[] q : new int[][] { { xm, 0 }, { xa, 1 } }) {
			g.fill(q[0] - 2, ry - 2, q[0] + r + 2, ry + r + 2, 0xFFF0DFB6);
			g.fill(q[0], ry, q[0] + r, ry + r, 0xFF1A0E07);
		}
		retrato(g, meu.get("especie").getAsString(), xm + 2, ry + 2, xm + r - 2, ry + r - 2, width + 400, ry + 10);
		retrato(g, adv.get("especie").getAsString(), xa + 2, ry + 2, xa + r - 2, ry + r - 2, -400, ry + 10);
		// os dois nomes na mesma letra: dupla, se os dois couberem inteiros entre o retrato e a borda da tela
		final int largura = xm + desl - 8;
		final int letra = Math.max(font.width(meu.get("nome").getAsString()), font.width(adv.get("nome").getAsString())) * 2 <= largura ? 2 : 1;
		nomeNaFaixa(g, meu, xm - 6, y + h / 2, largura, letra, true);
		nomeNaFaixa(g, adv, xa + r + 6, y + h / 2, largura, letra, false);
		// "VS" no meio, em dourado com sombra vermelha deslocada (impressão em duas cores)
		final int esc = t < 380 ? 5 : 4;
		textoImpresso(g, "VS", meio - font.width("VS") * esc / 2, y + h / 2 - 4 * esc, 0xFFFFD54A, 0xFFB0281E, 0xFF1A0E07, esc);
	}

	/** Um nome da faixa "VS", com o nome de guerra ("o Teimoso") embaixo, na letra comum. */
	private void nomeNaFaixa(GuiGraphics g, JsonObject lado, int x, int meio, int largura, int esc, boolean aDireita) {
		final String nome = lado.get("nome").getAsString();
		final var embaixo = lado.has("apelido") ? font.split(net.minecraft.network.chat.Component.literal(lado.get("apelido").getAsString()), largura)
				: java.util.List.<net.minecraft.util.FormattedCharSequence>of();
		int y = meio - (8 * esc + (embaixo.isEmpty() ? 0 : 3 + 10 * embaixo.size())) / 2;
		textoImpresso(g, nome, aDireita ? x - font.width(nome) * esc : x, y, 0xFFF0DFB6, 0, 0xFF1A0E07, esc);
		y += 8 * esc + 3;
		for (var linha : embaixo) {
			g.drawString(font, linha, aDireita ? x - font.width(linha) : x, y, DESTAQUE, true);
			y += 10;
		}
	}

	/**
	 * Carimbo de impacto ("SUPER EFICAZ!", "NOCAUTE!", "EMBALO!", "VITÓRIA!"): um papel creme carimbado torto sobre a
	 * luta, com a palavra em tinta escura e a cor do momento deslocada por baixo (xilogravura de cordel em duas cores),
	 * que entra grande, assenta e some em ~1 s.
	 */
	private void carimboImpacto(GuiGraphics g) {
		if (carimboTexto == null)
			return;
		final long t = System.currentTimeMillis() - carimboInicio;
		if (t > 1100) {
			carimboTexto = null;
			return;
		}
		final int alfa = t > 850 ? (int) (255 * Math.max(0, 1 - (t - 850) / 250f)) : 255;
		if (alfa < 10)
			return;
		final int esc = t < CARIMBO_ENTRA ? 3 : 2;
		final int tw = font.width(carimboTexto) * esc, th = 8 * esc;
		final int pw = tw + 20, ph = th + 14;
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height * 0.6f);
		g.pose().rotate((float) Math.toRadians(-5));
		g.fill(-pw / 2 + 3, -ph / 2 + 3, pw / 2 + 3, ph / 2 + 3, comAlfa(0xFF1A0E07, alfa / 2));
		g.fill(-pw / 2, -ph / 2, pw / 2, ph / 2, comAlfa(0xFFF0DFB6, alfa));
		g.renderOutline(-pw / 2, -ph / 2, pw, ph, comAlfa(0xFF1A0E07, alfa));
		g.renderOutline(-pw / 2 + 3, -ph / 2 + 3, pw - 6, ph - 6, comAlfa(0xFF1A0E07, alfa));
		g.pose().popMatrix();
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height * 0.6f);
		g.pose().rotate((float) Math.toRadians(-5));
		g.pose().translate(-tw / 2f, -th / 2f);
		g.pose().scale(esc, esc);
		g.drawString(font, carimboTexto, 1, 1, comAlfa(0xFF000000 | carimboCor, alfa), false);
		g.drawString(font, carimboTexto, 0, 0, comAlfa(0xFF1A0E07, alfa), false);
		g.pose().popMatrix();
	}

	/** Flâmula de pano com o texto em letra inteira. */
	void flamula(GuiGraphics g, int x, int y, int w, int h, int cor, String txt) {
		final int escura = misturar(cor, 0xFF000000, 0.4);
		Terreiro.plumagem(g, x, y, w, h, cor);
		g.fill(x, y, x + w, y + 1, misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.fill(x, y, x + 1, y + h, escura);
		g.fill(x + w - 1, y, x + w, y + h, escura);
		g.drawString(font, txt, x + 5, y + 2, 0xFFFFF0D8, true);
	}

	// ------------------------------------------------------------------ painel de baixo

	/** As telas da Mira (desligada): o pergaminho à esquerda, as placas à direita. */
	private void painelLargo(GuiGraphics g, int mx, int my) {
		final int w = Math.min(420, width - 8), h = PRATELEIRA_A, x = (width - w) / 2, y = height - 5 - h;
		topoDoPainel = y;
		tabua(g, x, y, w, h, false);
		final int ix = x + 7, iw = (int) ((w - 14) * 0.42), infoH = h - 14, cx0 = ix + iw + 7, cw = x + w - 6 - cx0, menuH = h - 12, my0 = y + 6;
		switch (menu) {
			case "mira" -> menuMira(g, cx0, my0, cw, menuH, mx, my);
			default -> menuGuarda(g, cx0, my0, cw, menuH, mx, my);
		}
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), ix - 2, y + 5, iw + 4, infoH + 4);
		if ("mira".equals(menu))
			infoMira(g, ix + 3, y + 9, iw - 6, infoH - 4, mx, my);
		else
			infoGuarda(g, ix + 3, y + 9, iw - 6, infoH - 4, mx, my);
	}

	/** GALETOS, ITENS e FUGIR, no canto de baixo à esquerda. */
	private void osTresBotoes(GuiGraphics g, int mx, int my) {
		final int x = botoes.x(), y = botoes.y(), h = BOTAO_A;
		final String[] nomes = { "rinha.tela.galetos", "rinha.tela.itens", "rinha.tela.fugir" };
		// cada um com o tamanho do nome, e a sobra dividida
		int soma = 2 * VAO;
		for (String n : nomes)
			soma += 21 + font.width(Textos.s(n));
		final int sobra = (botoes.w() - soma) / 3;
		final int w0 = 21 + font.width(Textos.s(nomes[0])) + sobra, w1 = 21 + font.width(Textos.s(nomes[1])) + sobra, x1 = x + w0 + VAO, x2 = x1 + w1 + VAO, w2 = x + botoes.w() - x2;
		alvoItens = new Licoes.Alvo(x1, y, w1, h);
		botaoLado(g, x, y, w0, h, nomes[0], "galo", AMARELO, "G", estado.getAsJsonArray("equipe").size() > 1 && !estado.get("trocaObrigatoria").getAsBoolean(), "galetos".equals(menu) && itemDoBanco == null, mx, my,
				"rinha.tela.galetos.dica", () -> {
					if ("galetos".equals(menu))
						menu = "principal";
					else
						abrirGaletos();
				});
		botaoLado(g, x1, y, w1, h, nomes[1], "bolsa", ROXO, "I", !itens.vazio() && !estado.get("trocaObrigatoria").getAsBoolean(), "itens".equals(menu) || itemDoBanco != null, mx, my,
				itens.vazio() ? "rinha.item.nao.aqui" : "rinha.tela.itens.dica", () -> abrirMenu("itens".equals(menu) ? "principal" : "itens"));
		if (fugindo()) {
			final double resta = 1 - (System.currentTimeMillis() - fugirDesde) / (double) FUGIR_ESPERA;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA_SOBRE, x2, y, w2, h);
			g.fill(x2 + 1, y + 1, x2 + w2 - 1, y + h - 1, 0x90B0281E);
			g.fill(x2 + 2, y + h - 2, x2 + 2 + (int) ((w2 - 4) * resta), y + h - 1, DESTAQUE);
			final String mesmo = LivroAntigo.caber(font, Textos.s("rinha.painel.fugir.mesmo"), w2 - 4);
			g.drawString(font, mesmo, x2 + (w2 - font.width(mesmo)) / 2, y + 4, 0xFFFFF4C0, true);
			areas.add(new Area(x2, y, w2, h, this::fugir));
		} else
			botaoLado(g, x2, y, w2, h, nomes[2], "fugir", VERDE, "F", !estado.get("trocaObrigatoria").getAsBoolean(), false, mx, my, "rinha.tela.fugir.dica", this::fugir);
	}

	private void abrirGaletos() {
		golpeTroca = -1;
		itemDoBanco = null;
		menu = "galetos";
	}

	/** Um dos três botões do canto: o desenho e o nome, e a tecla na dica. */
	private void botaoLado(GuiGraphics g, int x, int y, int w, int h, String chave, String icone, int cor, String tecla, boolean serve, boolean aberto, int mx, int my, String dica, Runnable acao) {
		lugar(chave, x, y, w, h);
		final boolean s = serve && (aberto || sobre(mx, my, x, y, w, h));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !serve ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.fill(x + 2, y + 2, x + 4, y + h - 2, serve ? cor : 0xFF4A3A2E);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + icone), x + 4, y + (h - 13) / 2, 13, 13, serve ? 0xFFFFFFFF : 0x70FFFFFF);
		g.drawString(font, LivroAntigo.caber(font, Textos.s(chave), w - 20), x + 18, y + (h - 8) / 2, !serve ? APAGADO : s ? 0xFFFFF4C0 : TEXTO, true);
		dica(g, mx, my, x, y, w, h, Textos.s("rinha.tela.tecla", Textos.s(chave), tecla), Textos.s(dica));
		areas.add(new Area(x, y, w, h, serve ? acao : RinhaItens::negar));
	}

	/** Os quatro botõezinhos do canto de cima: ajuda, câmera, pressa e música. */
	private void ferramentas(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bw = (w - 6) / 4;
		for (int i = 0; i < 4; i++) {
			final int bx = x + i * (bw + 2);
			lugar("ferramenta" + i, bx, y, bw, h);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sobre(mx, my, bx, y, bw, h) ? PLACA_SOBRE : PLACA, bx, y, bw, h);
			final int cx = bx + bw / 2, cy = y + h / 2;
			switch (i) {
				case 0 -> {
					g.drawString(font, "?", cx - font.width("?") / 2, cy - 4, DESTAQUE, true);
					areas.add(new Area(bx, y, bw, h, () -> aba = "meu"));
					dica(g, mx, my, bx, y, bw, h, Textos.s("rinha.tela.detalhes"), Textos.s("rinha.tela.detalhes.dica"));
				}
				case 1 -> {
					g.fill(cx - 6, cy - 3, cx + 6, cy + 5, 0xFF24140A);
					g.fill(cx - 3, cy - 5, cx + 3, cy - 3, 0xFF24140A);
					g.fill(cx - 5, cy - 2, cx + 5, cy + 4, 0xFFFFF0D8);
					g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFF24140A);
					g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF6FC7E8);
					areas.add(new Area(bx, y, bw, h, camara::proximo));
					dica(g, mx, my, bx, y, bw, h, Textos.s("rinha.tela.tecla", Textos.s("rinha.camera"), "C"), Textos.s("rinha.camera.dica"));
				}
				case 2 -> {
					g.drawString(font, "▶▶", cx - font.width("▶▶") / 2, cy - 4, sempreAcelerado ? DESTAQUE : SUAVE, true);
					areas.add(new Area(bx, y, bw, h, () -> acelerarSempre(!sempreAcelerado)));
					dica(g, mx, my, bx, y, bw, h, Textos.s("rinha.tela.acelerada." + (sempreAcelerado ? "ligada" : "desligada")), Textos.s("rinha.tela.acelerada." + (sempreAcelerado ? "ligada.dica" : "desligada.dica")));
				}
				default -> {
					final boolean toca = Opcoes.musica() > 0;
					g.drawString(font, "♪", cx - font.width("♪") / 2, cy - 4, toca ? DESTAQUE : APAGADO, true);
					if (!toca) // riscado: a cor sozinha não diz
						g.fill(cx - 5, cy, cx + 5, cy + 1, VERMELHO);
					areas.add(new Area(bx, y, bw, h, Opcoes::calarOuTocarMusica));
					bandinhaNaTela = new double[] { bx + bw / 2.0, y + h / 2.0 };
					dica(g, mx, my, bx, y, bw, h, Textos.s(toca ? "banda.toca" : "banda.muda"), Textos.s(toca ? "banda.calar" : "banda.tocar"));
				}
			}
		}
	}

	private double[] bandinhaNaTela;

	/** A Mira está ligada no servidor? (Desligada desde 03/12: a Torcida entrou no lugar.) */
	boolean comMira() {
		return estado == null || !estado.has("mira") || estado.get("mira").getAsBoolean();
	}

	private boolean torcidaAcesa() {
		return estado != null && estado.has("torcida") && estado.getAsJsonObject("torcida").get("acesa").getAsBoolean();
	}

	/**
	 * A Torcida, fininha no meio do alto da tela: a corneta e a barra dourada; cheia, ela vira o botão EMBALO!. No treino, a do Mestre embaixo, em
	 * vermelho. Os ganhos sobem flutuando logo abaixo ("+20 golpe inédito"), e ali também moram o clima e a regra da noite.
	 */
	private void painelTorcida(GuiGraphics g, int x, int y, int w, int mx, int my) {
		final JsonObject t = estado.has("torcida") ? estado.getAsJsonObject("torcida") : null;
		final int valor = t == null ? 0 : t.get("valor").getAsInt(), ponta = t == null ? 100 : t.get("ponta").getAsInt();
		final boolean acesa = t != null && t.get("acesa").getAsBoolean();
		final JsonObject ta = estado.has("torcidaAdv") ? estado.getAsJsonObject("torcidaAdv") : null;
		final int h = ta != null ? 21 : 15;
		alvoTorcida = new Licoes.Alvo(x, y, w, h);
		final long agora = System.currentTimeMillis();
		final boolean pisca = acesa && agora / 250 % 2 == 0, livre = !aguardando() && aba == null;
		if (acesa && !aguardando()) {
			final String txt = penaModo == 1 ? "EMBALO ✔" : "EMBALO!";
			final boolean sobre = sobre(mx, my, x, y, w, 16);
			g.fill(x - 1, y - 1, x + w + 1, y + 17, pisca ? 0xFFFFE07A : 0xFF8A6A10);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sobre || penaModo == 1 || pisca ? PLACA_SOBRE : PLACA, x, y, w, 16);
			g.drawString(font, txt, x + (w - font.width(txt)) / 2, y + 4, penaModo == 1 ? 0xFFFFF0A0 : DESTAQUE, true);
			g.drawString(font, "E", x + w - 10, y + 4, 0xFFF0D8A8, true);
			if (livre)
				areas.add(new Area(x, y, w, 16, this::embalar));
			dica(g, mx, my, x, y, w, 16, Textos.s("rinha.tela.tecla", "Embalo", "E"), Textos.s("rinha.tela.embalo.cheia"));
		} else {
			AjudaNaTela.placa(g, x, y, w, h);
			g.pose().pushMatrix();
			g.pose().translate(x + 2, y + 2.5f);
			g.pose().scale(0.625f, 0.625f);
			g.renderItem(new ItemStack(Items.GOAT_HORN), 0, 0);
			g.pose().popMatrix();
			final int bx = x + 15, bw = w - 18, by = y + 3;
			g.fill(bx - 1, by - 1, bx + bw + 1, by + 10, 0xFF1A0E07);
			final int f = (int) (bw * Math.max(0, Math.min(1, valor / (double) ponta)));
			g.fill(bx, by, bx + f, by + 9, pisca || agora - festaTorcida < 700 ? 0xFFFFF0A0 : DESTAQUE);
			g.fill(bx, by, bx + f, by + 2, 0x60FFFFFF);
			final String nome = Textos.s("rinha.torcida");
			g.drawString(font, nome, bx + (bw - font.width(nome)) / 2, by + 1, TEXTO, true);
			dica(g, mx, my, x, y, w, 15, Textos.s("rinha.tela.torcida", valor, ponta), Textos.s("rinha.tela.torcida.pontos"));
		}
		// a torcida do Mestre (treino)
		if (ta != null) {
			final int va = ta.get("valor").getAsInt(), bx = x + 15, bw = w - 19, ay = y + 15;
			g.fill(bx - 1, ay - 1, bx + bw + 1, ay + 4, 0xFF1A0E07);
			g.fill(bx, ay, bx + (int) (bw * Math.min(1, va / (double) ponta)), ay + 3, ta.get("acesa").getAsBoolean() && agora / 250 % 2 == 0 ? 0xFFFFB0A0 : 0xFFC0392B);
			dica(g, mx, my, x, ay - 1, w, 6, estado.has("desafio") ? Textos.s("rinha.tela.torcida.de", estado.getAsJsonObject("desafio").get("nome").getAsString(), va, ponta)
					: Textos.s("rinha.tela.torcida.adversario", va, ponta), Textos.s("rinha.tela.torcida.adversario.dica"));
		}
		campoAtivo(g, x + w / 2, y + alturaDaTorcida() + 3, mx, my);
		// os ganhos aparecem à esquerda da barra (embaixo dela ficam as plaquinhas dos dois), menos com o balão da lição ali
		flutTorcida.removeIf(fl -> agora - fl.inicio() > 1600 || licoes.atual() == Licoes.Licao.TORCIDA);
		int linha = 0;
		for (FlutTorcida fl : flutTorcida) {
			final long d = agora - fl.inicio();
			if (d < 0)
				continue;
			final float k = d / 1600f;
			final int alfa = (int) (255 * Math.min(1, 2.5 * (1 - k)));
			if (alfa < 8)
				continue;
			final String txt = LivroAntigo.caber(font, fl.texto(), x - BORDA - 6);
			g.drawString(font, txt, x - 6 - font.width(txt) - (int) (6 * Math.max(0, 1 - 6 * k)), y + 4 + linha * 11, comAlfa(fl.cor(), alfa), true);
			linha++;
		}
	}

	/** Onde os ganhos da Torcida estão escritos agora, para a plaquinha de ninguém ficar embaixo deles; null = nenhum. */
	private RinhaPlacas.@Nullable Caixa caixaDosGanhos() {
		final long agora = System.currentTimeMillis();
		int largura = 0, linhas = 0;
		for (FlutTorcida fl : flutTorcida)
			if (agora >= fl.inicio() && agora - fl.inicio() < 1500) {
				largura = Math.max(largura, Math.min(font.width(fl.texto()), torcida.x() - BORDA - 6));
				linhas++;
			}
		return linhas == 0 ? null : new RinhaPlacas.Caixa(torcida.x() - 8 - largura, 4, largura + 8, 4 + linhas * 11);
	}

	/** Rodapé antigo, com a Mira ligada: Guarda e Pena de Ritmo. */
	private void rodapeMira(GuiGraphics g, int fx, int fy, int fh, int mx, int my, boolean livreParaClicar) {
		final String txtGuarda = guarda < 0 ? Textos.s("rinha.tela.neutra") : Regiao.values()[guarda].curto(lingua);
		final int gw = font.width(txtGuarda) + 18;
		final boolean sobreG = livreParaClicar && mx >= fx && mx < fx + gw && my >= fy && my < fy + fh;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sobreG ? PLACA_SOBRE : PLACA, fx, fy, gw, fh);
		g.pose().pushMatrix();
		g.pose().translate(fx + 2, fy + 1);
		g.pose().scale(0.625f, 0.625f);
		g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
		g.pose().popMatrix();
		g.drawString(font, txtGuarda, fx + 14, fy + 2, guarda >= 0 ? DESTAQUE : TEXTO, true);
		if (livreParaClicar)
			areas.add(new Area(fx, fy, gw, fh, () -> menu = "guarda"));
		dica(g, mx, my, fx, fy, gw, fh, Textos.s("rinha.tela.guarda"), Textos.s("rinha.tela.guarda.dica"));
		fx += gw + 3;

		final int pena = estado.get("penaRitmo").getAsInt();
		final boolean podeUsar = pena > 0 && livreParaClicar;
		final String txtPena = penaModo == 1 ? Textos.s("rinha.tela.ataque") : penaModo == 2 ? Textos.s("rinha.tela.guarda") : pena + "/1";
		final int pw = font.width(txtPena) + 18;
		final boolean sobreP = podeUsar && mx >= fx && mx < fx + pw && my >= fy && my < fy + fh;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !podeUsar ? PLACA_OFF : sobreP || penaModo > 0 ? PLACA_SOBRE : PLACA, fx, fy, pw, fh);
		g.pose().pushMatrix();
		g.pose().translate(fx + 2, fy + 1);
		g.pose().scale(0.625f, 0.625f);
		g.renderItem(new ItemStack(Items.FEATHER), 0, 0);
		g.pose().popMatrix();
		g.drawString(font, txtPena, fx + 14, fy + 2, penaModo > 0 ? DESTAQUE : pena > 0 ? 0xFFFFE08A : APAGADO, true);
		if (podeUsar)
			areas.add(new Area(fx, fy, pw, fh, () -> penaModo = (penaModo + 1) % 3));
		dica(g, mx, my, fx, fy, pw, fh, Textos.s("rinha.tela.pena_ritmo"), Textos.s("rinha.tela.pena_ritmo.dica"));
	}

	/** A barra da Torcida, com a do Mestre no treino, ou o botão EMBALO! */
	private int alturaDaTorcida() {
		final JsonObject t = estado.has("torcida") ? estado.getAsJsonObject("torcida") : null;
		return Math.max(estado.has("torcidaAdv") ? 21 : 15, t != null && t.get("acesa").getAsBoolean() && !aguardando() ? 17 : 0);
	}

	private boolean temMote() {
		return estado.has("desafio") && estado.getAsJsonObject("desafio").has("mote");
	}

	private int quantosNoCampo() {
		return (estado.has("campo") ? estado.getAsJsonArray("campo").size() : 0) + (temMote() ? 1 : 0);
	}

	/** Onde o clima e a regra da noite vão ficar: as plaquinhas dos dois descem para não cobrir. */
	private RinhaPlacas.Caixa caixaDoCampo(RinhaPlacas.Caixa torcida) {
		final int w = quantosNoCampo() * 25 - 3;
		return new RinhaPlacas.Caixa(torcida.x() + torcida.w() / 2 - w / 2, torcida.y() + alturaDaTorcida() + 3, w, temMote() ? 22 : 13);
	}

	/** A regra da noite, o clima e o santuário numa fileira com o meio em {@code meio}: o desenho e as rodadas que faltam. Devolve a altura que ocupou. */
	private int campoAtivo(GuiGraphics g, int meio, int y, int mx, int my) {
		final JsonArray campo = estado.has("campo") ? estado.getAsJsonArray("campo") : new JsonArray();
		final boolean mote = temMote();
		final int n = quantosNoCampo();
		if (n == 0)
			return 0;
		int x = meio - (n * 25 - 3) / 2;
		if (mote) {
			PlaquinhaDoMote.naRinha(this, g, estado, x, y, mx, my);
			x += 25;
		}
		for (JsonElement el : campo) {
			final JsonObject c = el.getAsJsonObject();
			final String sp = LivroAntigo.spriteElemento(elemento(c.get("elemento").getAsString()));
			g.fill(x, y, x + 22, y + 13, 0xD0F0DFB6);
			g.renderOutline(x, y, 22, 13, 0x8024140A);
			if (sp != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), x + 1, y + 1, 11, 11);
			final int r = c.get("rodadas").getAsInt();
			final boolean semFim = r >= 900; // Ventania do Quetzalcocó: só sai se outro clima chegar
			final String rt = semFim ? "∞" : String.valueOf(r);
			g.drawString(font, rt, x + 21 - font.width(rt), y + 3, LivroAntigo.TINTA, false);
			lugar("campo", x, y, 22, 13);
			dica(g, mx, my, x, y, 22, 13, Textos.s("rinha.tela.campo." + (semFim ? "sem_fim" : r == 1 ? "rodada" : "rodadas"), c.get("nome").getAsString(), r),
					c.get("descricao").getAsString());
			x += 25;
		}
		return mote ? 24 : 16;
	}

	void linha(GuiGraphics g, FormattedCharSequence l, int x, int y, int cor, float esc) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(esc, esc);
		g.drawString(font, l, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	private void infoGolpe(GuiGraphics g, int x, int y, int w, int h, JsonObject gp) {
		final Elemento e = elemento(gp.get("elemento").getAsString());
		final int corNome = e == null ? LivroAntigo.TINTA : LivroAntigo.tinta(e);
		final int gasta = gp.get("energia").getAsInt();
		final String custo = Textos.s("tela.folego", gasta);
		final int cw = Simples.ligado() ? Simples.larguraDoFolego(gasta) : font.width(custo);
		if (Simples.ligado())
			Simples.folego(g, x + w - cw, y, gasta, gp.get("pode").getAsBoolean());
		else
			g.drawString(font, custo, x + w - cw, y, gp.get("pode").getAsBoolean() ? 0xFFA0521A : LivroAntigo.TINTA_VERMELHA, false);
		int nx = x;
		final String sp = LivroAntigo.spriteElemento(e);
		if (sp != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), x, y - 2, 12, 12);
			nx += 14;
		}
		g.drawString(font, LivroAntigo.caber(font, gp.get("nome").getAsString(), x + w - cw - 4 - nx), nx, y, corNome, false);
		final int poder = gp.get("poder").getAsInt();
		final StringBuilder sb = new StringBuilder(Simples.ligado() && poder > 0 ? Simples.forca(gp.get("id").getAsString(), poder) : categoria(gp.get("categoria").getAsString()));
		if (poder > 0 && !Simples.ligado())
			sb.append(" · ").append(Textos.s("tela.poder", poder));
		if (!Simples.ligado() && gp.get("chanceEstado").getAsDouble() > 0)
			sb.append(" · ").append(Math.round(gp.get("chanceEstado").getAsDouble() * 100)).append("% ")
					.append(Nomes.estado(lingua, gp.get("estado").getAsString()));
		g.drawString(font, LivroAntigo.caber(font, sb.toString(), w), x, y + 10, LivroAntigo.TINTA_SUAVE, false);
		int yl = y + 21;
		final int vantagem = vantagem(gp);
		if (vantagem != 0) {
			final int cor = vantagem > 0 ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_VERMELHA;
			seta(g, x, yl + 1, vantagem > 0, cor);
			g.drawString(font, LivroAntigo.caber(font, Textos.s(vantagem > 0 ? "rinha.golpe.forte.contra" : "rinha.golpe.fraco.contra", estado.getAsJsonObject("adv").get("nome").getAsString()), w - 10), x + 10, yl, cor, false);
			yl += 10;
		}
		// golpe que não dá para usar agora: o motivo em vermelho ("precisa de Ensolarado")
		if (gp.has("motivo")) {
			for (FormattedCharSequence l : font.split(Component.literal(gp.get("motivo").getAsString()), w)) {
				g.drawString(font, l, x, yl, LivroAntigo.TINTA_VERMELHA, false);
				yl += 10;
			}
		}
		for (FormattedCharSequence l : font.split(Component.literal(gp.get("descricao").getAsString()), w)) {
			if (yl + 8 > y + h + 2)
				break;
			g.drawString(font, l, x, yl, LivroAntigo.TINTA, false);
			yl += 10;
		}
		// golpe de apoio também protege quem usa
		if (Simples.degrau(gp.get("id").getAsString(), poder) == 0 && !"concentracao".equals(gp.get("id").getAsString()))
			for (FormattedCharSequence l : font.split(Component.literal(Textos.s("rinha.golpe.resguardo")), w)) {
				if (yl + 8 > y + h + 2)
					break;
				g.drawString(font, l, x, yl, LivroAntigo.TINTA_SUAVE, false);
				yl += 10;
			}
	}

	static String categoria(String c) {
		return switch (c) {
			case "fisico", "magico" -> Textos.s("categoria." + c);
			case "cura" -> Textos.s("rinha.tela.categoria.cura");
			case "contra-ataque" -> Textos.s("rinha.tela.categoria.contra_ataque");
			default -> Textos.s("categoria.suporte");
		};
	}

	// ------------------------------------------------------------------ botões e menus

	private boolean sobre(int mx, int my, int x, int y, int w, int h) {
		return !aguardando() && aba == null && mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void botaoSimples(GuiGraphics g, int x, int y, int w, int h, String rotulo, boolean ativo, int mx, int my,
			Runnable acao) {
		final boolean s = ativo && sobre(mx, my, x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !ativo ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.drawCenteredString(font, rotulo, x + w / 2, y + (h - 8) / 2, ativo ? (s ? 0xFFFFF4C0 : SUAVE) : APAGADO);
		if (ativo)
			areas.add(new Area(x, y, w, h, acao));
	}

	private boolean fugindo() {
		return System.currentTimeMillis() - fugirDesde < FUGIR_ESPERA;
	}

	/** Fugir pede dois toques: o primeiro avisa, o segundo sai. Dois cliques colados contam como um só. */
	private void fugir() {
		final long agora = System.currentTimeMillis();
		if (!fugindo())
			fugirDesde = agora;
		else if (agora - fugirDesde >= FUGIR_ANTES) {
			fugirDesde = 0;
			enviar("fugir", 0);
		}
	}

	/** Liga ou desliga o golpe embalado (o botão EMBALO ou a tecla E). Sem a torcida cheia, só o som de "agora não". */
	private void embalar() {
		if (torcidaAcesa() && !comMira())
			penaModo = penaModo == 1 ? 0 : 1;
		else
			RinhaItens.negar();
	}

	/** Os golpes, um embaixo do outro, no canto da direita. */
	private void menuGolpes(GuiGraphics g, int mx, int my) {
		final JsonArray golpes = estado.getAsJsonArray("golpes");
		final int n = golpes.size();
		for (int i = 0; i < n; i++)
			golpe(g, golpes.get(i).getAsJsonObject(), i, lista.x(), lista.y() + i * (LINHA_A + VAO), lista.w(), LINHA_A, mx, my);
		if (golpeForcado >= 0 && golpeForcado < n)
			golpeSobMouse = golpeForcado;
	}

	/** Uma placa de golpe: o elemento, o nome, se ele ataca (e o quanto bate) ou ajuda, a seta de forte ou fraco contra quem está ali e o fôlego que ele gasta. */
	private void golpe(GuiGraphics g, JsonObject gp, int i, int bx, int by, int bw, int bh, int mx, int my) {
		lugar("golpe" + i, bx, by, bw, bh);
		final boolean pode = gp.get("pode").getAsBoolean();
		final Elemento e = elemento(gp.get("elemento").getAsString());
		final int cor = e == null ? 0xFFD8C4A8 : 0xFF000000 | e.cor;
		if (mx >= bx && mx < bx + bw && my >= by && my < by + bh && aba == null)
			golpeSobMouse = i;
		if (alvoGolpe == null && pode && gp.get("poder").getAsInt() > 0)
			alvoGolpe = new Licoes.Alvo(bx, by, bw, bh);
		final boolean clicavel = pode && sobre(mx, my, bx, by, bw, bh);
		g.fill(bx + 1, by + 2, bx + bw + 1, by + bh + 1, 0x50000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !pode ? PLACA_OFF : clicavel ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
		// fita do elemento à esquerda, com o ícone dentro e a ponta em seta entrando na placa
		final int fx = bx + 2, fy = by + 1, fh = bh - 2, fl = 15;
		final int corFita = !pode ? 0xFF4A3A2E : e == null ? Terreiro.PANO_DOURADO : misturar(cor, 0xFF000000, 0.2);
		g.fill(fx, fy, fx + fl, fy + fh, corFita);
		g.fill(fx, fy, fx + fl, fy + 1, misturar(corFita, 0xFFFFFFFF, 0.3));
		for (int p = 0; p < 3 && fh - 2 * p > 0; p++)
			g.fill(fx + fl + p, fy + p, fx + fl + p + 1, fy + fh - p, corFita);
		final String sp = LivroAntigo.spriteElemento(e);
		if (sp != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), fx + 2, fy + (fh - 12) / 2, 12, 12, pode ? 0xFFFFFFFF : 0x90FFFFFF);
		else {
			// sem elemento: losango creme
			final int cx = fx + fl / 2 + 1, cy = fy + fh / 2;
			g.fill(cx - 1, cy - 3, cx + 1, cy + 3, 0xFFF0DFB6);
			g.fill(cx - 3, cy - 1, cx + 3, cy + 1, 0xFFF0DFB6);
			g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFF0DFB6);
		}
		final int nx = fx + fl + 6, ty = by + (bh - 8) / 2, custo = gp.get("energia").getAsInt(), vantagem = vantagem(gp);
		g.drawString(font, LivroAntigo.caber(font, gp.get("nome").getAsString(), bx + bw - direitaDoGolpe(gp) - nx), nx, ty, pode ? clicavel ? 0xFFFFF4C0 : TEXTO : APAGADO, true);
		int direita = bx + bw - 3;
		if (custo > 0) {
			final String en = String.valueOf(custo);
			final int l = Simples.ligado() ? Simples.larguraDoFolego(custo) + 4 : font.width(en) + 6;
			direita -= l;
			g.fill(direita, ty - 2, direita + l, ty + 9, 0xC0180C06);
			g.fill(direita, ty + 9, direita + l, ty + 10, pode ? misturar(ENERGIA, 0xFF000000, 0.3) : VERMELHO);
			if (Simples.ligado())
				Simples.folego(g, direita + 2, ty, custo, pode);
			else
				g.drawString(font, en, direita + 3, ty, pode ? ENERGIA : VERMELHO, true);
			direita -= 2;
		}
		if (vantagem != 0)
			seta(g, direita - 8, ty + 1, vantagem > 0, vantagem > 0 ? 0xFF9BE85A : 0xFFFF9A7A);
		if (!"concentracao".equals(gp.get("id").getAsString()))
			Simples.marca(g, direita - (vantagem != 0 ? 10 : 0) - Simples.MARCA + 2, ty, Simples.degrau(gp.get("id").getAsString(), gp.get("poder").getAsInt()),
					"cura".equals(gp.get("categoria").getAsString()), pode);
		final boolean ofensivo = gp.get("poder").getAsInt() > 0 && ("fisico".equals(gp.get("categoria").getAsString()) || "magico".equals(gp.get("categoria").getAsString()));
		if (pode)
			areas.add(new Area(bx, by, bw, bh, () -> escolheu(i, ofensivo, gp)));
		else
			areas.add(new Area(bx, by, bw, bh, RinhaItens::negar));
	}

	/** Uma setinha de 7 por 6: para cima, forte; para baixo, fraco. */
	static void seta(GuiGraphics g, int x, int y, boolean cima, int cor) {
		for (int i = 0; i < 4; i++) {
			final int yl = cima ? y + i : y + 5 - i;
			g.fill(x + 3 - i, yl, x + 4 + i, yl + 1, cor);
		}
		g.fill(x + 2, cima ? y + 4 : y, x + 5, cima ? y + 6 : y + 2, cor);
	}

	private void escolheu(int i, boolean ofensivo, JsonObject gp) {
		if (ofensivo && comMira()) {
			golpeEscolhido = i;
			menu = "mira";
		} else if (gp.has("troca") && gp.get("troca").getAsBoolean()) {
			golpeTroca = i;
			menu = "galetos";
		} else
			enviar("golpe", i);
	}

	/** O galeto {@code i} do bando pode entrar agora? Está de pé, na reserva, e nada segura quem está em campo. */
	private boolean podeEntrar(int i) {
		final JsonArray equipe = estado.getAsJsonArray("equipe");
		if (i >= equipe.size())
			return false;
		if (itemDoBanco != null)
			return itemDoBanco.getAsJsonArray("banco").contains(new com.google.gson.JsonPrimitive(i));
		final JsonObject m = equipe.get(i).getAsJsonObject();
		return m.get("hp").getAsInt() > 0 && !m.get("ativo").getAsBoolean()
				&& (estado.get("trocaObrigatoria").getAsBoolean() || !estado.has("trocaBloqueada"));
	}

	/** O bando, um embaixo do outro, no canto da direita, e Voltar no fim. */
	private void menuGaletos(GuiGraphics g, int x, int y, int w, int mx, int my) {
		final JsonArray equipe = estado.getAsJsonArray("equipe");
		final boolean obrigatoria = estado.get("trocaObrigatoria").getAsBoolean();
		// golpe de troca: aqui se escolhe quem entra; Preso: troca voluntária bloqueada
		final boolean viaGolpe = golpeTroca >= 0 && !obrigatoria;
		final boolean cercado = !obrigatoria && itemDoBanco == null && estado.has("trocaBloqueada");
		final String motivoBloqueio = cercado ? estado.get("trocaBloqueada").getAsString() : "";
		final int bx = x, bw = w, bh = BANDO_A;
		if (!obrigatoria)
			botaoSimples(g, x, y + equipe.size() * (BANDO_A + VAO), w, 14, Textos.s("rinha.tela.voltar"), true, mx, my, () -> {
				menu = itemDoBanco == null ? "principal" : "itens";
				golpeTroca = -1;
				itemDoBanco = null;
			});
		for (int i = 0; i < equipe.size(); i++) {
			final int by = y + i * (BANDO_A + VAO);
			lugar("galeto" + i, bx, by, bw, bh);
			final JsonObject m = equipe.get(i).getAsJsonObject();
			final boolean vivo = m.get("hp").getAsInt() > 0, ativo = m.get("ativo").getAsBoolean();
			final boolean pode = podeEntrar(i);
			// com um item na mão, aceso é quem pode receber, mesmo caído; sem item, quem está de pé
			final boolean comItem = itemDoBanco != null, aceso = comItem ? pode : vivo;
			final boolean s = pode && sobre(mx, my, bx, by, bw, bh);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, !aceso ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			if (comItem ? pode : ativo)
				g.renderOutline(bx, by, bw, bh, 0x90FFC23D);
			final String espM = m.get("especie").getAsString();
			final int li = bh - 5;
			figura(g, espM, bx + 3, by + (bh - li) / 2, li, aceso ? 0xFFFFFFFF : 0xFF7A6A5C);
			RinhaItens.medalhinha(g, m, bx + 6, by + bh - 7);
			// nome com a largura toda; ✔/✕ no canto e o nível ao lado da barra
			final String status = comItem ? "" : ativo ? "✔" : !vivo ? "✕" : "";
			final int sw = status.isEmpty() ? 0 : font.width(status) + 4;
			if (!status.isEmpty())
				g.drawString(font, status, bx + bw - sw, by + 3, ativo ? DESTAQUE : VERMELHO, true);
			g.drawString(font, LivroAntigo.caber(font, m.get("nome").getAsString(), bw - 26 - (comItem && pode ? 16 : sw)), bx + 23, by + 3, aceso ? TEXTO : APAGADO, true);
			final String nvM = Textos.s("tela.nivel", m.get("nivel").getAsInt());
			final int nvW = font.width(nvM);
			g.drawString(font, nvM, bx + bw - nvW - 4, by + bh - 10, SUAVE, true);
			final int hb = bw - 28 - nvW - 4;
			final double fr = m.get("hp").getAsInt() / (double) Math.max(1, m.get("hpMax").getAsInt());
			g.fill(bx + 23, by + bh - 7, bx + 23 + hb, by + bh - 3, 0xFF1A0E07);
			g.fill(bx + 24, by + bh - 6, bx + 24 + (int) ((hb - 2) * fr), by + bh - 4, corHp(fr));
			final boolean livre = m.has("trocaLivre") && !viaGolpe && !obrigatoria;
			if (comItem && pode) // quem pode receber, com o item na mão
				icone(g, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(itemDoBanco.get("id").getAsString()))), bx + bw - 14, by - 1, 14);
			final String nomeGolpe = viaGolpe && golpeTroca < estado.getAsJsonArray("golpes").size()
					? estado.getAsJsonArray("golpes").get(golpeTroca).getAsJsonObject().get("nome").getAsString() : "";
			dica(g, mx, my, bx, by, bw, bh, Textos.s("rinha.tela.nome_nivel", m.get("nome").getAsString(), m.get("nivel").getAsInt()),
					comItem ? Textos.s(pode ? "rinha.tela.recebe" : "rinha.tela.nao_recebe") : ativo ? Textos.s("rinha.tela.em_campo") : !vivo ? Textos.s("rinha.tela.derrotado")
							: cercado ? Textos.s("rinha.tela.nao_troca", motivoBloqueio)
							: Textos.s("rinha.tela." + (viaGolpe ? "entra_com" : livre ? "graca".equals(m.get("trocaLivre").getAsString()) ? "troca_de_graca" : "troca_livre" : "gasta_rodada"), m.get("hp").getAsInt(), m.get("hpMax").getAsInt(), nomeGolpe) + RinhaItens.leva(m));
			final int k = i;
			if (pode)
				areas.add(new Area(bx, by, bw, bh, () -> escolherGaleto(k)));
		}
	}

	// ------------------------------------------------------------------ Mira anatômica: menus

	private void menuMira(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonObject adv = estado.getAsJsonObject("adv");
		final int[] pres = pressoes(adv);
		final int rompida = adv.get("rompida").getAsInt();
		final int bw = (w - 3) / 2, bh = (h - 3) / 2;
		for (Regiao r : Regiao.values()) {
			final int i = r.ordinal();
			final int bx = x + (i % 2) * (bw + 3), by = y + (i / 2) * (bh + 3);
			final boolean s = sobre(mx, my, bx, by, bw, bh);
			if (s)
				regiaoSobMouse = i;
			final boolean sel = i == mira;
			final int cor = corPressao(pres[i], i == rompida);
			final int mini = Math.min(16, bh - 4);
			final int corMini = pres[i] == 0 && i != rompida ? (s || sel ? 0xFFFFFFFF : 0xFFFFF0D8) : clarear(cor, s ? 0.3 : 0);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, s || sel ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + r.sprite),
					bx + 3, by + (bh - mini) / 2, mini, mini, corMini);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
					bx + 3, by + (bh - mini) / 2, mini, mini, 0xFF2A1A10);
			final int tx = bx + mini + 5, tw = bw - mini - 8;
			final String prec = Math.round(r.precisao * 100) + "%";
			final int pw = font.width(prec);
			g.drawString(font, prec, bx + bw - pw - 4, by + 3, r.precisao >= 1 ? VERDE : r.precisao >= 0.88 ? AMARELO : 0xFFFFA070, true);
			g.drawString(font, LivroAntigo.caber(font, r.curto, tw - pw - 4), tx, by + 3, s ? 0xFFFFF4C0 : TEXTO, true);
			// pressão: trilho fino no pé da placa, com a marca dos 50
			g.fill(tx, by + bh - 6, tx + tw, by + bh - 3, 0xFF1A0E07);
			g.fill(tx, by + bh - 6, tx + (int) (tw * pres[i] / 100.0), by + bh - 3, cor);
			g.fill(tx + tw / 2, by + bh - 7, tx + tw / 2 + 1, by + bh - 2, 0xC0FFEBCC);
			final int k = i;
			areas.add(new Area(bx, by, bw, bh, () -> {
				mira = k;
				enviar("golpe", golpeEscolhido);
			}));
		}
	}

	private void infoMira(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray golpes = estado.getAsJsonArray("golpes");
		final String nomeGolpe = golpeEscolhido >= 0 && golpeEscolhido < golpes.size()
				? golpes.get(golpeEscolhido).getAsJsonObject().get("nome").getAsString() : "";
		// título e voltar
		final String volta = Textos.s("rinha.tela.volta_golpes");
		final int vw = font.width(volta) + 8, vx = x + w - vw;
		final boolean sv = !aguardando() && aba == null && mx >= vx && mx < vx + vw && my >= y - 2 && my < y + 10;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sv ? PLACA_SOBRE : PLACA, vx, y - 2, vw, 12);
		g.drawString(font, volta, vx + 4, y, sv ? 0xFFFFF4C0 : SUAVE, true);
		areas.add(new Area(vx, y - 2, vw, 12, () -> menu = "principal"));
		g.drawString(font, Textos.s("rinha.tela.mirar"), x, y, LivroAntigo.TINTA_VERMELHA, false);
		final int tw0 = font.width(Textos.s("rinha.tela.mirar") + " ");
		g.drawString(font, LivroAntigo.caber(font, nomeGolpe, vx - x - tw0 - 4), x + tw0, y, LivroAntigo.TINTA_SUAVE, false);

		final JsonObject adv = estado.getAsJsonObject("adv");
		final int[] pres = pressoes(adv);
		final int rompida = adv.get("rompida").getAsInt();
		final int sy = y + 12;
		final int sob = corpo(g, x, sy, 2, pres, rompida, regiaoSobMouse >= 0 ? regiaoSobMouse : mira, -1, mx, my,
				!aguardando() && aba == null);
		if (sob >= 0) {
			regiaoSobMouse = sob;
			final int k = sob;
			areas.add(new Area(x, sy, 52, 52, () -> {
				mira = k;
				enviar("golpe", golpeEscolhido);
			}));
		}
		final Regiao r = Regiao.values()[regiaoSobMouse >= 0 ? regiaoSobMouse : mira];
		final int i = r.ordinal();
		final int cor = corPressao(pres[i], i == rompida);
		final int tx = x + 58, tw = w - 58;
		int cy = sy + 1;
		g.drawString(font, r.nome(lingua), tx, cy, LivroAntigo.TINTA, false);
		cy += 11;
		final int corAcerto = r.precisao >= 1 ? LivroAntigo.TINTA_VERDE : r.precisao >= 0.88 ? 0xFF8A6A10 : 0xFF9A3A10;
		g.drawString(font, Textos.s("rinha.tela.acerta", Math.round(r.precisao * 100)), tx, cy, corAcerto, false);
		cy += 10;
		g.drawString(font, LivroAntigo.caber(font, Textos.s("rinha.tela.rompe", r.textoRupturaCurto(lingua)), tw), tx, cy, LivroAntigo.TINTA_VERMELHA, false);
		dica(g, mx, my, tx, cy - 1, tw, 10, Textos.s("rinha.tela.se_romper"), Textos.s("rinha.tela.se_romper.dica", r.textoRuptura(lingua)));
		cy += 11;
		g.fill(tx, cy, tx + tw, cy + 5, 0x30A0783C);
		g.renderOutline(tx, cy, tw, 5, 0xFFC8AC80);
		g.fill(tx + 1, cy + 1, tx + 1 + (int) ((tw - 2) * pres[i] / 100.0), cy + 4, cor);
		g.fill(tx + tw / 2, cy - 1, tx + tw / 2 + 1, cy + 6, LivroAntigo.TINTA_SUAVE);
		dica(g, mx, my, tx, cy - 1, tw, 7, Textos.s("rinha.tela.pressao", pres[i]), Textos.s("rinha.tela.pressao.regra"));
		cy += 8;
		final String situacao = i == rompida ? (adv.get("finalizador").getAsBoolean() ? Textos.s("rinha.tela.golpe_final", cap(r.rompida(lingua))) : cap(r.rompida(lingua)))
				: pres[i] >= Regiao.EXPOSTA ? Textos.s("rinha.tela.exposta", cap(r.exposta(lingua))) : Textos.s("rinha.tela.pressao", pres[i]);
		if (cy + 8 <= y + h + 2)
			g.drawString(font, LivroAntigo.caber(font, situacao, tw), tx, cy, i == rompida ? LivroAntigo.TINTA_VERMELHA : pres[i] >= 50 ? 0xFF9A3A10 : LivroAntigo.SEPIA, false);
	}

	private void menuGuarda(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bw = (w - 3) / 2, bh = (h - 6) / 3;
		for (int i = -1; i <= Regiao.values().length; i++) {
			final int c = i + 1;
			final int bx = x + (c % 2) * (bw + 3), by = y + (c / 2) * (bh + 3);
			if (i == Regiao.values().length) {
				botaoSimples(g, bx, by, bw, bh, Textos.s("rinha.tela.voltar"), true, mx, my, () -> menu = "principal");
				break;
			}
			final boolean s = sobre(mx, my, bx, by, bw, bh);
			if (s)
				regiaoSobMouse = i;
			final boolean sel = i == guarda;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, s || sel ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			final int lado = Math.min(14, bh - 2);
			if (i < 0) {
				g.pose().pushMatrix();
				g.pose().translate(bx + 3, by + (bh - 10) / 2f);
				g.pose().scale(0.625f, 0.625f);
				g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
				g.pose().popMatrix();
			} else {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID,
						"rinha/" + Regiao.values()[i].sprite), bx + 3, by + (bh - lado) / 2, lado, lado, sel ? DESTAQUE : 0xFFFFF0D8);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						bx + 3, by + (bh - lado) / 2, lado, lado, 0xFF2A1A10);
			}
			g.drawString(font, i < 0 ? Textos.s("rinha.tela.neutra") : Regiao.values()[i].curto(lingua), bx + 20, by + (bh - 8) / 2, sel ? 0xFFFFF4C0 : TEXTO, true);
			if (sel)
				g.drawString(font, "✔", bx + bw - 10, by + (bh - 8) / 2, DESTAQUE, true);
			final int k = i;
			areas.add(new Area(bx, by, bw, bh, () -> {
				guarda = k;
				menu = "principal";
			}));
		}
	}

	private void infoGuarda(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		g.drawString(font, Textos.s("rinha.tela.proteger.qual"), x, y, LivroAntigo.TINTA_VERMELHA, false);
		final JsonObject meu = estado.getAsJsonObject("meu");
		final int[] pres = pressoes(meu);
		final int mostrar = regiaoSobMouse != -1 ? regiaoSobMouse : guarda;
		corpo(g, x, y + 12, 2, pres, meu.get("rompida").getAsInt(), -1, mostrar, mx, my, false);
		final int tx = x + 58, tw = w - 58;
		int cy = y + 13;
		if (mostrar < 0) {
			g.drawString(font, Textos.s("rinha.tela.guarda.neutra"), tx, cy, LivroAntigo.TINTA, false);
			cy += 11;
			g.drawString(font, Textos.s("rinha.tela.guarda.sem_risco"), tx, cy, LivroAntigo.TINTA_VERDE, false);
			cy += 10;
			g.drawString(font, LivroAntigo.caber(font, Textos.s("rinha.tela.guarda.comecar"), tw), tx, cy, LivroAntigo.SEPIA, false);
			return;
		}
		final Regiao r = Regiao.values()[mostrar];
		g.drawString(font, Textos.s("rinha.tela.proteger", r.curto(lingua)), tx, cy, LivroAntigo.TINTA, false);
		cy += 11;
		g.drawString(font, LivroAntigo.caber(font, Textos.s("rinha.tela.guarda.acertou"), tw), tx, cy, LivroAntigo.TINTA_VERDE, false);
		cy += 10;
		g.drawString(font, LivroAntigo.caber(font, Textos.s("rinha.tela.guarda.errou"), tw), tx, cy, LivroAntigo.TINTA_VERMELHA, false);
		cy += 10;
		if (cy + 8 <= y + h + 2)
			g.drawString(font, LivroAntigo.caber(font, Textos.s("rinha.tela.guarda.so_nesta"), tw), tx, cy, LivroAntigo.SEPIA, false);
		dica(g, mx, my, tx, y + 12, tw, cy - y, Textos.s("rinha.tela.guarda"), Textos.s("rinha.tela.guarda.regra"));
	}

	/** Desenha um ícone: nome de sprite ("rinha/garras"), "corpo" (silhueta do galo) ou um item. */
	void icone(GuiGraphics g, Object ic, int x, int y, int tam) {
		if (ic instanceof ItemStack st) {
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(tam / 16f, tam / 16f);
			g.renderItem(st, 0, 0);
			g.pose().popMatrix();
		} else if ("corpo".equals(ic)) {
			corpo(g, x + (tam - 26) / 2, y + (tam - 26) / 2, 1, new int[] { 0, 60, 20, 0 }, -1, -1, -1, 0, 0, false);
		} else {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, (String) ic), x, y, tam, tam);
		}
	}

	/** Quadro ilustrado numa placa de madeira: faixa de cor, ícone grande, título e uma frase curta (letra inteira). */
	private void ladrilho(GuiGraphics g, int x, int y, int w, int h, Object ic, String titulo, String frase, int cor, int mx, int my,
			String... dicaLinhas) {
		final boolean s = mx >= x && mx < x + w && my >= y && my < y + h;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, s ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.fill(x + 3, y + 2, x + w - 3, y + 4, cor);
		final int tam = Math.max(16, Math.min(24, h / 3));
		icone(g, ic, x + (w - tam) / 2, y + 8, tam);
		g.drawCenteredString(font, titulo, x + w / 2, y + 12 + tam, TEXTO);
		g.drawCenteredString(font, LivroAntigo.caber(font, frase, w - 6), x + w / 2, y + 24 + tam, SUAVE);
		if (dicaLinhas.length > 0)
			dica(g, mx, my, x, y, w, h, dicaLinhas);
	}

	private static java.nio.file.Path arquivoBoasVindas() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("galetocraft_boas_vindas.txt");
	}

	private static boolean jaViuBoasVindas() {
		try {
			return java.nio.file.Files.exists(arquivoBoasVindas());
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** Fecha as boas-vindas e lembra que o jogador já viu (também usado pelo teste automático). */
	public void fecharBoasVindas() {
		boasVindas = false;
		lembrarBoasVindas();
	}

	/** As boas-vindas não aparecem mais neste computador (também para quem disse que já sabe jogar). */
	static void lembrarBoasVindas() {
		try {
			java.nio.file.Files.writeString(arquivoBoasVindas(), "visto");
		} catch (java.io.IOException | RuntimeException e) {
			// sem problema: só mostraria de novo na próxima Rinha
		}
	}

	private static java.nio.file.Path arquivoAcelerado() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("galetocraft_rinha_acelerada.txt");
	}

	/** O jogador escolheu ver toda Rinha acelerada. */
	public boolean acelerada() {
		return sempreAcelerado;
	}

	/** Liga ou desliga a Rinha sempre acelerada, avisa o servidor e guarda a escolha (também usado pelo teste automático). */
	public void acelerarSempre(boolean liga) {
		sempreAcelerado = liga;
		ClientPlayNetworking.send(new RedeRinha.Acao("ritmo", liga ? 1 : 0, 0, 0, -1));
		try {
			if (liga)
				java.nio.file.Files.writeString(arquivoAcelerado(), "ligada");
			else
				java.nio.file.Files.deleteIfExists(arquivoAcelerado());
		} catch (java.io.IOException | RuntimeException e) {
			// sem problema: a escolha vale só até fechar a Rinha
		}
	}

	private int inicioAreasBoasVindas;

	private void cartaoBoasVindas(GuiGraphics g, int mx, int my) {
		inicioAreasBoasVindas = areas.size();
		g.fill(0, 0, width, height, 0x90140A05);
		final int w = Math.min(width - 30, 330), h = 132, x = (width - w) / 2, y = (height - h) / 2 - 10;
		cartao(g, x, y, w, h, 0xF52B1B13, DESTAQUE);
		// título numa faixa de pano com o galo
		flamula(g, x + 8, y + 7, w - 16, 18, 0xFF9E2A22, "");
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 12, y + 8, 16, 16);
		g.drawString(font, Textos.s("rinha.tela.boas_vindas"), x + 32, y + 12, 0xFFFFF0D8, true);
		// três passos em quadros
		final Object[][] passos = { { "rinha/garras", Textos.s("rinha.tela.passo1"), Textos.s("rinha.tela.passo1.como"), VERMELHO },
				comMira() ? new Object[] { "corpo", Textos.s("rinha.tela.passo2.mira"), Textos.s("rinha.tela.passo2.mira.como"), DESTAQUE }
						: new Object[] { new ItemStack(Items.GOAT_HORN), Textos.s("rinha.tela.passo2"), Textos.s("rinha.tela.passo2.como"), DESTAQUE },
				{ "rinha/galo", Textos.s("rinha.tela.passo3"), Textos.s("rinha.tela.passo3.como"), VERDE } };
		final int esp = 6, qw = (w - 20 - 2 * esp) / 3, qh = 62;
		for (int i = 0; i < passos.length; i++) {
			final Object[] p = passos[i];
			ladrilho(g, x + 10 + i * (qw + esp), y + 32, qw, qh, p[0], (String) p[1], (String) p[2], (Integer) p[3], mx, my);
		}
		g.drawString(font, Textos.s("rinha.tela.ajuda_tecla"), x + 10, y + h - 17, SUAVE, true);
		final String ok = Textos.s("rinha.tela.vamos_la");
		final int bw = font.width(ok) + 20, bx = x + w - bw - 10, by = y + h - 22;
		final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + 16;
		caixa(g, bx, by, bw, 16, s ? 0xFFFFD36B : DESTAQUE);
		g.drawString(font, ok, bx + (bw - font.width(ok)) / 2, by + 4, 0xFF2B1B13, false);
		areas.add(new Area(bx, by, bw, 16, this::fecharBoasVindas));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (aba == null && licoes.clicou(evento.x(), evento.y()))
			return true;
		if (boasVindas) {
			for (int i = areas.size() - 1; i >= inicioAreasBoasVindas; i--)
				if (areas.get(i).contem(evento.x(), evento.y()))
					areas.get(i).acao().run();
			return true;
		}
		final int minimo = aba != null ? inicioAreasJanela : 0;
		// enquanto os galetos agem, só o caderno e as ferramentas estão aqui
		for (int i = areas.size() - 1; i >= minimo; i--) {
			final Area a = areas.get(i);
			if (!a.contem(evento.x(), evento.y()))
				continue;
			a.acao().run();
			return true;
		}
		if (aba != null)
			return true;
		// fora dos botões, o mouse é da câmera
		arrastando = true;
		arrastou = 0;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		if (!arrastando)
			return super.mouseDragged(evento, dx, dy);
		arrastou += Math.abs(dx) + Math.abs(dy);
		if (arrastou > 3)
			camara.arrastou(dx, dy);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		if (arrastando && arrastou <= 3) {
			// um toque só: fecha o registro, ou acelera as mensagens
			if (registro.aberto())
				registro.abrir(false);
			else if (estado.get("reproduzindo").getAsBoolean()) {
				ClientPlayNetworking.send(new RedeRinha.Acao("acelerar", 0, 0, 0, -1));
				registro.inteira();
			}
		}
		arrastando = false;
		return super.mouseReleased(evento);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double lado, double passos) {
		if (aba != null || boasVindas)
			return super.mouseScrolled(mx, my, lado, passos);
		if (registro.aberto())
			registro.rodar(passos);
		else
			camara.rodou(passos);
		return true;
	}

	/** Acabou a luta: as mensagens que faltam, a festa e a espera da Pena não se esperam. */
	private static void pular() {
		ClientPlayNetworking.send(new RedeRinha.Lancar());
	}

	/** W, A, S e D (e as setas, fora da prateleira) são da câmera. */
	private boolean daCamara(int k) {
		return k == 87 || k == 65 || k == 83 || k == 68 || k >= 262 && k <= 265 && !"itens".equals(menu);
	}

	private void moverCamara() {
		final java.util.function.IntPredicate t = dasCamara::contains;
		camara.teclas((t.test(68) || t.test(262) ? 1 : 0) - (t.test(65) || t.test(263) ? 1 : 0), (t.test(265) ? 1 : 0) - (t.test(264) ? 1 : 0), (t.test(87) ? 1 : 0) - (t.test(83) ? 1 : 0));
	}

	/** 1 a 9 de cima do teclado ou do teclado numérico: 0 a 8. Outra tecla: −1. */
	static int numero(int tecla) {
		return tecla >= 49 && tecla <= 57 ? tecla - 49 : tecla >= 321 && tecla <= 329 ? tecla - 321 : -1;
	}

	@Override
	public boolean keyReleased(KeyEvent evento) {
		if (evento.key() == embaixo)
			embaixo = 0;
		if (dasCamara.remove(evento.key()))
			moverCamara();
		return super.keyReleased(evento);
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		final int k = evento.key();
		final boolean repetida = k == embaixo;
		embaixo = k;
		if (repetida && (k < 262 || k > 267)) // só as setas e Page Up/Down, que andam na prateleira, valem repetidas
			return true;
		if (boasVindas) {
			if (k == 257 || k == 335 || k == 256 || k == 32) // Enter, Enter do teclado numérico, Esc, Espaço
				fecharBoasVindas();
			return true;
		}
		if (k == 256 || k == 259) { // Esc / Backspace
			if (aba != null)
				aba = null;
			else if (registro.aberto())
				registro.abrir(false);
			else if ("mira".equals(menu))
				menu = "principal";
			else if (!"principal".equals(menu) && !estado.get("trocaObrigatoria").getAsBoolean())
				menu = "principal";
			return true;
		}
		if (k == 90) { // Z, a tecla da ajuda também no mundo
			aba = aba == null ? "meu" : null;
			return true;
		}
		if (aba != null)
			return true;
		if (estado.has("pular") && br.galetocraft.client.GaletocraftClient.TECLA_LANCAR.matches(evento)) {
			pular();
			return true;
		}
		if (daCamara(k)) {
			dasCamara.add(k);
			moverCamara();
			return true;
		}
		if (k == 290) { // F1
			soLuta = !soLuta;
			return true;
		}
		if (k == 67) { // C
			camara.proximo();
			return true;
		}
		if (k == 76) { // L
			registro.abrir(!registro.aberto());
			return true;
		}
		if (aguardando())
			return true;
		if (k == 69) { // E
			embalar();
			return true;
		}
		if ("itens".equals(menu) && itens.tecla(k))
			return true;
		if (!estado.get("trocaObrigatoria").getAsBoolean())
			switch (k) {
				case 71 -> { // G
					if (estado.getAsJsonArray("equipe").size() < 2)
						RinhaItens.negar();
					else if ("galetos".equals(menu))
						menu = "principal";
					else
						abrirGaletos();
					return true;
				}
				case 73 -> { // I
					abrirMenu("itens".equals(menu) ? "principal" : "itens");
					return true;
				}
				case 70 -> { // F
					menu = "principal";
					fugir();
					return true;
				}
				default -> {
				}
			}
		final int n = numero(k);
		if (n >= 0) {
			switch (menu) {
				case "principal" -> {
					final JsonArray gs = estado.getAsJsonArray("golpes");
					if (n >= gs.size())
						return true;
					final JsonObject gp = gs.get(n).getAsJsonObject();
					if (gp.get("pode").getAsBoolean())
						escolheu(n, gp.get("poder").getAsInt() > 0 && !"suporte".equals(gp.get("categoria").getAsString()) && !"cura".equals(gp.get("categoria").getAsString()), gp);
					else
						RinhaItens.negar();
				}
				case "mira" -> {
					if (n < Regiao.values().length) {
						mira = n;
						enviar("golpe", golpeEscolhido);
					}
				}
				case "guarda" -> {
					if (n <= Regiao.values().length) {
						guarda = n - 1;
						menu = "principal";
					}
				}
				case "galetos" -> {
					if (podeEntrar(n))
						escolherGaleto(n);
				}
				default -> {
				}
			}
			return true;
		}
		return super.keyPressed(evento);
	}
}
