package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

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

import static br.galetocraft.client.tela.RinhaSilhueta.*;

/**
 * A Rinha na tela, por cima do mundo e ocupando pouco dele: o que se vê é a luta.
 * <ul>
 * <li>nos cantos de cima, um cartão pequeno para cada lado: a figura, o nome, o nível, o Vigor e o fôlego;</li>
 * <li>embaixo, só na vez da pessoa, os golpes já à mostra (de 1 a 5), com o que é forte e o que é fraco, e TROCAR, ITENS e FUGIR;</li>
 * <li>enquanto os galetos agem, o painel sai e fica uma faixa com a frase da vez ({@link RegistroDaRinha});</li>
 * <li>a câmera é de quem luta ({@link CamaraDaRinha}): arrastar gira, a roda do mouse aproxima, C troca de ângulo;</li>
 * <li>o que é mais fundo (passiva, efeitos, atributos) mora nos Detalhes (Z).</li>
 * </ul>
 */
public class TelaRinha extends TelaBase implements MostraOMundo {
	/** O livro de Detalhes (tecla Z), em RinhaDetalhes.java. */
	private final RinhaDetalhes detalhes = new RinhaDetalhes(this);
	/** O menu ITENS, em RinhaItens.java. */
	private final RinhaItens itens = new RinhaItens(this);
	/** De onde se vê a luta. */
	private final CamaraDaRinha camara = new CamaraDaRinha();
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
	private Licoes.Alvo alvoRinha, alvoGolpe, alvoItens, alvoPena, alvoTorcida;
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
	private int regiaoSobMouse = -1;
	private boolean aguardando;
	private int golpeSobMouse = -1;
	/** Para o teste automático: mostra os detalhes deste golpe como se o mouse estivesse em cima. */
	private int golpeForcado = -1;
	int inicioAreasJanela;
	final List<Area> areas = new ArrayList<>();

	/** Altura do painel de baixo: o da vez, com duas fileiras de golpes, e o da prateleira de itens. */
	private static final int PAINEL_A = 55, PRATELEIRA_A = 90;
	/** Cartões do alto: a largura, o mínimo numa janela estreita, e o que a Torcida precisa entre eles. */
	private static final int CARTAO_L = 134, CARTAO_MIN = 100, TORCIDA_MIN = 84, TORCIDA_MAX = 116;

	// onde cada coisa ficou neste quadro
	private int yCartoes, cartaoW, xMeu, xAdv, topoDoPainel;
	private static final int CARTAO_A = 33;
	/** HUD do Minecraft (itens, vida, fome) escondido durante a Rinha: o treinador fica invencível. */
	private boolean hudGuardado, hudAntes;

	// animação
	private double hpMeuVisto = -1, hpAdvVisto = -1, rastroMeu = -1, rastroAdv = -1, enVisto = -1;
	private String especieMeuVisto = "";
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
	/** A fita da passiva que acabou de agir, de cada lado (0 = o seu, 1 = o adversário): o nome, a última vista, desde quando e até quando. */
	private final String[] fitaNome = new String[2];
	private final int[] fitaVista = new int[2];
	private final long[] fitaDesde = new long[2], fitaAte = new long[2];
	/** Quanto a fita fica na tela, quanto leva para descer e a altura dela. */
	private static final int FITA_MS = 1900, FITA_DESCE_MS = 170, FITA_A = 14;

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
		if (!reproduzindo)
			aguardando = false;
		if (novo.get("trocaObrigatoria").getAsBoolean())
			menu = "galetos";
		else if (eraReproduzindo && !reproduzindo)
			menu = "principal";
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
				// desde 07/12 o número sai de cima do galeto, no mundo (ArenaTerreiro); aqui fica o tremor do cartão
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
				carimboTexto = im.get("texto").getAsString();
				carimboCor = im.get("cor").getAsInt();
				carimboInicio = System.currentTimeMillis();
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
		penaModo = 0;
		fugirDesde = 0;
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
	private static void tabua(GuiGraphics g, int x, int y, int w, int h, boolean vermelha) {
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
		alvoRinha = alvoGolpe = alvoItens = alvoPena = alvoTorcida = null;
		// cartões nos cantos de cima, o seu à esquerda; no meio, a Torcida: numa janela estreita os cartões cedem
		xMeu = 5;
		cartaoW = Math.max(CARTAO_MIN, Math.min(CARTAO_L, (width - 2 * xMeu - TORCIDA_MIN - 12) / 2));
		xAdv = width - cartaoW - xMeu;
		yCartoes = estado.has("desafio") || temApelido("meu") || temApelido("adv") ? 12 : 5;
		golpeSobMouse = -1;
		regiaoSobMouse = -1;
		final JsonObject meu = estado.getAsJsonObject("meu"), adv = estado.getAsJsonObject("adv");
		animarBarras(meu, adv);

		cartaoGaleto(g, meu, estado.getAsJsonArray("equipe"), false, mx, my);
		cartaoGaleto(g, adv, estado.getAsJsonArray("equipeAdv"), true, mx, my);
		if (!comMira()) {
			final int vaoX = xMeu + cartaoW + 6, vaoW = xAdv - 6 - vaoX, w = Math.min(TORCIDA_MAX, vaoW);
			painelTorcida(g, vaoX + (vaoW - w) / 2, 5, w, mx, my);
		}
		if (aguardando())
			topoDoPainel = height - 5;
		else
			painelInferior(g, mx, my);
		// a frase da vez: embaixo de tudo enquanto eles agem; na vez da pessoa, o que se espera dela
		if (aguardando())
			registro.faixa(g, font, width, height - 6, !sempreAcelerado);
		else if (!licoes.ligadas())
			chamada(g, mx, my);
		nomeDoAngulo(g);
		carimboImpacto(g);
		if (registro.aberto())
			registro.pergaminho(g, font, width, height);
		if (aba != null)
			detalhes.janelaDetalhes(g, mouseX, mouseY);
		if (boasVindas && System.currentTimeMillis() - abertura > 1900)
			cartaoBoasVindas(g, mouseX, mouseY);
		faixaVS(g);
		if (licoes.ligadas() && aba == null && System.currentTimeMillis() - abertura > 1900)
			ensinar(g, mouseX, mouseY);
	}

	/** Onde cada coisa ficou neste quadro, em pontos da interface: "efeitos_meu", "efeitos_adv", "campo", "registro", "golpe0"... (para os testes). */
	private final java.util.Map<String, double[]> lugares = new java.util.HashMap<>();

	private void lugar(String nome, double x, double y, double w, double h) {
		lugares.put(nome, new double[] { x + w / 2, y + h / 2 });
	}

	public double[] testeLugar(String nome) {
		return lugares.get(nome);
	}

	/** Até onde descem os cartões e onde começa o painel (para os testes). */
	public int[] testeVista() {
		return new int[] { yCartoes + CARTAO_A, aguardando() ? height - 34 : topoDoPainel };
	}

	private boolean temApelido(String lado) {
		return estado.getAsJsonObject(lado).has("apelido");
	}

	/** Na vez da pessoa: uma linha curta com o que fazer, e ao lado o pergaminho do que já passou. */
	private void chamada(GuiGraphics g, int mx, int my) {
		if ("itens".equals(menu) || "mira".equals(menu) || "guarda".equals(menu) || registro.aberto() && height < 300 || golpeSobMouse >= 0)
			return;
		final boolean cai = estado.get("trocaObrigatoria").getAsBoolean();
		final String txt = Textos.s(cai ? "rinha.chamada.quem_entra" : "galetos".equals(menu) ? "rinha.chamada.trocar" : penaModo == 1 ? "rinha.chamada.embalo" : "rinha.chamada.golpe");
		final int w = font.width(txt) + 26, x = (width - w) / 2, y = topoDoPainel - 15;
		AjudaNaTela.placa(g, x, y, w, 13);
		g.drawString(font, txt, x + 6, y + 3, penaModo == 1 ? DESTAQUE : TEXTO, true);
		final int px = x + w - 15;
		final boolean s = sobre(mx, my, px, y, 13, 13);
		pergaminhoPequeno(g, px + 1, y + 2, s || registro.aberto());
		lugar("registro", px, y, 13, 13);
		areas.add(new Area(px, y, 13, 13, () -> registro.abrir(!registro.aberto())));
		dica(g, mx, my, px, y, 13, 13, Textos.s("rinha.tela.tecla", Textos.s("rinha.registro"), "L"), Textos.s("rinha.registro.dica"));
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

	@Override
	public Camara camara(float tick) {
		return camara.quadro(estado, tick);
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
		licoes.botaoJaSei(g, font, Math.max(4, (width - LARGURA) / 2), topoDoPainel - 18, mx, my);
		if (licoes.atual() == null)
			return;
		// os balões crescem para a esquerda, por cima do galeto do jogador: nenhum tapa o adversário
		final Licoes.Alvo tela = new Licoes.Alvo(4, 4, width - 8, height - 8);
		switch (licoes.atual()) {
			case GOLPE -> licoes.balao(g, font, tela, alvoGolpe, "estreia.licao.golpe", Licoes.Lugar.ACIMA);
			case TORCIDA -> licoes.balao(g, font, new Licoes.Alvo(4, 4, width / 2 + 9, height - 8), alvoTorcida, "estreia.licao.torcida", Licoes.Lugar.EMBAIXO);
			case PENA -> {
				if (alvoPena == null)
					licoes.balao(g, font, tela, alvoItens, "estreia.licao.pena", Licoes.Lugar.ACIMA);
				else
					licoes.balao(g, font, tela, alvoPena, "estreia.licao.pena.2", Licoes.Lugar.ACIMA);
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
	private void textoImpresso(GuiGraphics g, String s, int x, int y, int cor, int sombra, int contorno, int escala) {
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

	/** O nome completo na flâmula do cartão; se não couber inteiro, só o apelido ("o Teimoso"); sem apelido, o texto de sempre. */
	private String nomeNoCartao(JsonObject lado, String semApelido, int largura) {
		if (!lado.has("apelido"))
			return semApelido;
		final String completo = lado.get("nomeCompleto").getAsString();
		return LivroAntigo.caber(font, font.width(completo) <= largura ? completo : lado.get("apelido").getAsString(), largura);
	}

	/** Quem desafia, na flâmula do cartão; se o nome não couber inteiro ("Espantalho de MariaBonitaDaRua"), o nome curto. */
	private String nomeDoDesafio(JsonObject desafio, int largura) {
		final String nome = desafio.get("nome").getAsString();
		return LivroAntigo.caber(font, font.width(nome) <= largura ? nome : desafio.get("curto").getAsString(), largura);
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
		final int esc = t < 120 ? 3 : 2;
		final int tw = font.width(carimboTexto) * esc, th = 8 * esc;
		final int pw = tw + 20, ph = th + 14;
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height * 0.32f);
		g.pose().rotate((float) Math.toRadians(-5));
		g.fill(-pw / 2 + 3, -ph / 2 + 3, pw / 2 + 3, ph / 2 + 3, comAlfa(0xFF1A0E07, alfa / 2));
		g.fill(-pw / 2, -ph / 2, pw / 2, ph / 2, comAlfa(0xFFF0DFB6, alfa));
		g.renderOutline(-pw / 2, -ph / 2, pw, ph, comAlfa(0xFF1A0E07, alfa));
		g.renderOutline(-pw / 2 + 3, -ph / 2 + 3, pw - 6, ph - 6, comAlfa(0xFF1A0E07, alfa));
		g.pose().popMatrix();
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height * 0.32f);
		g.pose().rotate((float) Math.toRadians(-5));
		g.pose().translate(-tw / 2f, -th / 2f);
		g.pose().scale(esc, esc);
		g.drawString(font, carimboTexto, 1, 1, comAlfa(0xFF000000 | carimboCor, alfa), false);
		g.drawString(font, carimboTexto, 0, 0, comAlfa(0xFF1A0E07, alfa), false);
		g.pose().popMatrix();
	}

	private void animarBarras(JsonObject meu, JsonObject adv) {
		final double hm = meu.get("hp").getAsInt(), ha = adv.get("hp").getAsInt(), en = meu.get("energia").getAsInt();
		if (!meu.get("especie").getAsString().equals(especieMeuVisto) || hpMeuVisto < 0) {
			especieMeuVisto = meu.get("especie").getAsString();
			hpMeuVisto = rastroMeu = hm;
		}
		if (hpAdvVisto < 0)
			hpAdvVisto = rastroAdv = ha;
		if (enVisto < 0)
			enVisto = en;
		hpMeuVisto += (hm - hpMeuVisto) * 0.12;
		hpAdvVisto += (ha - hpAdvVisto) * 0.12;
		enVisto += (en - enVisto) * 0.15;
		// o "rastro" claro desce mais devagar, mostrando quanto foi perdido
		rastroMeu = hm > rastroMeu ? hm : rastroMeu + (hpMeuVisto - rastroMeu) * 0.04;
		rastroAdv = ha > rastroAdv ? ha : rastroAdv + (hpAdvVisto - rastroAdv) * 0.04;
	}

	// ------------------------------------------------------------------ cartões do topo

	/** Um lado da luta num cartão pequeno: a figura, o nome, o nível e o Vigor; no seu, também o fôlego. Embaixo, os sinais e o resto do bando. */
	private void cartaoGaleto(GuiGraphics g, JsonObject lado, JsonArray equipe, boolean adversario, int mx, int my) {
		final int w = cartaoW, h = CARTAO_A, y = yCartoes;
		int x = adversario ? xAdv : xMeu;
		final long agora = System.currentTimeMillis();
		if (agora < (adversario ? tremerAdvAte : tremerMeuAte))
			x += (int) (Math.sin(agora / 18.0) * 2);
		tabua(g, x, y, w, h, adversario);

		// quem desafia, ou o nome de guerra, numa flâmula por cima do cartão
		final String titulo = adversario && estado.has("desafio") ? nomeDoDesafio(estado.getAsJsonObject("desafio"), w - 26) : lado.has("apelido") ? nomeNoCartao(lado, "", w - 26) : "";
		if (!titulo.isEmpty()) {
			final int tl = font.width(titulo) + 10;
			flamula(g, adversario ? x + w - tl - 6 : x + 6, y - 9, tl, 12, adversario ? 0xFF9E2A22 : 0xFF2F6B3A, titulo);
		}

		// a figura numa moldura com a cor do elemento
		final JsonArray els = lado.getAsJsonArray("elementos");
		final Elemento e0 = els.isEmpty() ? null : elemento(els.get(0).getAsString());
		final int ret = h - 8, rx = adversario ? x + w - ret - 4 : x + 4, ry = y + 4;
		g.fill(rx, ry, rx + ret, ry + ret, 0xFF1A0E07);
		g.renderOutline(rx, ry, ret, ret, e0 == null ? DESTAQUE : 0xFF000000 | e0.cor);
		figura(g, lado.get("especie").getAsString(), rx + 2, ry + 2, ret - 4, 0xFFFFFFFF);

		final int tx = adversario ? x + 5 : x + ret + 7, tw = w - ret - 12;
		int cy = y + 5;
		// o elemento, o nome e o nível
		int ex = tx;
		for (JsonElement el : els) {
			final Elemento e = elemento(el.getAsString());
			final String sp = e == null ? null : LivroAntigo.spriteElemento(e);
			if (sp == null)
				continue;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, cy - 1, 10, 10);
			dica(g, mx, my, ex, cy - 1, 10, 10, e.nome(lingua));
			ex += 11;
		}
		final String nv = String.valueOf(lado.get("nivel").getAsInt());
		g.drawString(font, nv, tx + tw - font.width(nv), cy, DESTAQUE, true);
		dica(g, mx, my, tx + tw - font.width(nv) - 2, cy - 1, font.width(nv) + 3, 10, Textos.s("tela.nivel", nv));
		g.drawString(font, LivroAntigo.caber(font, lado.get("nome").getAsString(), tx + tw - font.width(nv) - 3 - ex), ex, cy, TEXTO, true);
		cy += 11;

		// Vigor: a barra grossa, com o número em cima dela
		final int hpMax = Math.max(1, lado.get("hpMax").getAsInt()), hp = lado.get("hp").getAsInt();
		final double visto = adversario ? hpAdvVisto : hpMeuVisto, rastro = adversario ? rastroAdv : rastroMeu;
		final int[] barra = barraGrossa(g, tx, cy, tw, adversario ? 11 : 8, visto / hpMax, Math.max(0, rastro) / hpMax, corHp(visto / hpMax));
		if (lado.has("chefe"))
			doChefe(g, lado.getAsJsonObject("chefe"), barra, cy + 1, x, y + h + 14, w, mx, my);
		final String hpTxt = adversario ? Math.round(100.0 * hp / hpMax) + "%" : hp + "/" + hpMax;
		g.drawString(font, hpTxt, tx + (tw - font.width(hpTxt)) / 2, cy + (adversario ? 2 : 0), 0xFFFFFFFF, true);
		dica(g, mx, my, tx, cy, tw, 9, Textos.s("atributo.hp"), adversario ? Textos.s("rinha.tela.vigor.adversario") : Textos.s("rinha.tela.vigor.meu", hp, hpMax));
		cy += 10;
		if (!adversario) {
			// fôlego: dez pontinhos de 10
			final int cheios = (int) Math.round(enVisto / 10.0), pw = (tw - 9) / 10;
			for (int i = 0; i < 10; i++) {
				final int px = tx + i * (pw + 1);
				g.fill(px, cy, px + pw, cy + 4, 0xFF1A0E07);
				if (i < cheios) {
					g.fill(px, cy, px + pw, cy + 4, ENERGIA);
					g.fill(px, cy, px + pw, cy + 1, 0x60FFFFFF);
				}
			}
			dica(g, mx, my, tx, cy - 1, tw, 6, Textos.s("rinha.tela.folego") + " " + lado.get("energia").getAsInt(), Textos.s("rinha.tela.folego.dica", br.galetocraft.dados.Regras.ENERGIA_CONCENTRACAO));
			final double xp = lado.get("xpFracao").getAsDouble();
			g.fill(x + 4, y + h - 3, x + w - 4, y + h - 2, 0xFF1A100A);
			g.fill(x + 4, y + h - 3, x + 4 + (int) ((w - 8) * Math.max(0, Math.min(1, xp))), y + h - 2, ROXO);
		}
		sinais(g, lado, equipe, adversario, x, y + h + 3, w, mx, my);
		fitaDaPassiva(g, adversario, x, y + h + (lado.has("chefe") && lado.getAsJsonObject("chefe").has("aviso") ? 31 : 0), w);
	}

	/** Embaixo do cartão, só o que há para mostrar: o que ele leva, o estado, os efeitos e as figuras do bando. */
	private void sinais(GuiGraphics g, JsonObject lado, JsonArray equipe, boolean adversario, int x, int y, int w, int mx, int my) {
		int sx = x + 2;
		if (lado.has("agrado")) {
			itens.medalha(g, font, lado, sx - 2, y - 2, mx, my);
			sx += Medalha.LADO;
		}
		final String doenca = lado.get("estado").getAsString();
		if (!doenca.isEmpty()) {
			final String est = Nomes.estadoCurto(lingua, doenca);
			final int sw = font.width(est) + 6;
			g.fill(sx, y, sx + sw, y + 12, 0xD08A1A14);
			g.drawString(font, est, sx + 3, y + 2, 0xFFFFD8C8, true);
			dica(g, mx, my, sx, y, sw, 12, Nomes.estado(lingua, doenca), lado.get("estadoDescricao").getAsString());
			sx += sw + 2;
		}
		final JsonArray efeitos = lado.getAsJsonArray("efeitos");
		if (!efeitos.isEmpty()) {
			g.fill(sx, y, sx + 12, y + 12, 0xA0140A04);
			g.drawString(font, "✦", sx + 3, y + 2, DESTAQUE, true);
			final List<String> ls = new ArrayList<>();
			ls.add(Textos.s("rinha.tela.efeitos"));
			for (JsonElement ef : efeitos)
				ls.add("· " + ef.getAsString());
			dica(g, mx, my, sx, y, 12, 12, ls.toArray(String[]::new));
			lugar(adversario ? "efeitos_adv" : "efeitos_meu", sx, y, 12, 12);
			sx += 14;
		}
		if (equipe.size() > 1)
			for (int i = 0; i < equipe.size() && sx + 13 <= x + w + 4; i++, sx += 14) {
				final JsonObject m = equipe.get(i).getAsJsonObject();
				final boolean caiu = m.get("hp").getAsInt() <= 0;
				g.fill(sx, y, sx + 13, y + 13, 0xA0140A04);
				figura(g, m.get("especie").getAsString(), sx + 1, y + 1, 11, caiu ? 0xFF5A4A40 : 0xFFFFFFFF);
				if (caiu)
					g.drawString(font, "✕", sx + 4, y + 3, VERMELHO, true);
				if (m.get("ativo").getAsBoolean())
					g.renderOutline(sx, y, 13, 13, DESTAQUE);
				if (!adversario && m.has("nome"))
					dica(g, mx, my, sx, y, 13, 13, Textos.s("rinha.tela.nome_nivel", m.get("nome").getAsString(), m.get("nivel").getAsInt()),
							Textos.s("atributo.hp") + " " + m.get("hp").getAsInt() + " / " + m.get("hpMax").getAsInt() + RinhaItens.leva(m));
			}
		if (adversario && estado.has("treino")) {
			// treino com Mestre: o golpe que ele ensina e se a demonstração já valeu
			final JsonObject treino = estado.getAsJsonObject("treino");
			final boolean ok = treino.get("demonstrado").getAsBoolean();
			final String txt = LivroAntigo.caber(font, ok ? "✔ " + treino.get("golpe").getAsString() : Textos.s("rinha.tela.ensina", treino.get("golpe").getAsString()), w - 8);
			final int ty = y + 16, tl = font.width(txt) + 8;
			g.fill(x + w - tl, ty, x + w, ty + 12, 0xA0140A04);
			g.drawString(font, txt, x + w - tl + 4, ty + 2, ok ? 0xFFB8F0A0 : 0xFFFFE2C0, true);
			dica(g, mx, my, x + w - tl, ty, tl, 12, Textos.s("rinha.tela.treino", treino.get("golpe").getAsString()),
					Textos.s("rinha.tela.treino." + (treino.get("ofensivo").getAsBoolean() ? ok ? "ja.levou" : "precisa.levar" : ok ? "ja.viu" : "precisa.ver"),
							treino.get("aprendiz").getAsString()));
		}
	}

	/** A barra do Vigor, com o rastro claro do que acabou de sair. Devolve onde ela começa e quanto mede. */
	private static int[] barraGrossa(GuiGraphics g, int x, int y, int w, int h, double fracao, double rastro, int cor) {
		g.fill(x, y, x + w, y + h, 0xFF1A0E07);
		final int dentro = w - 2;
		if (rastro > 0)
			g.fill(x + 1, y + 1, x + 1 + (int) (dentro * Math.min(1, rastro)), y + h - 1, 0xFFF5E6C8);
		final int f = (int) (dentro * Math.max(0, Math.min(1, fracao)));
		g.fill(x + 1, y + 1, x + 1 + f, y + h - 1, misturar(cor, 0xFF000000, 0.12));
		g.fill(x + 1, y + 1, x + 1 + f, y + 3, misturar(cor, 0xFFFFFFFF, 0.25));
		return new int[] { x + 1, dentro };
	}

	/** A passiva agiu: a fita com o nome dela desce de trás do cartão de quem a tem, espera e volta. */
	private void fitaDaPassiva(GuiGraphics g, boolean adversario, int x, int pe, int w) {
		final String nome = fitaDaPassiva(adversario);
		if (nome == null)
			return;
		final int l = adversario ? 1 : 0;
		final long agora = System.currentTimeMillis();
		final double fora = Math.min(1, Math.min(agora - fitaDesde[l], fitaAte[l] - agora) / (double) FITA_DESCE_MS);
		// pode passar da largura do cartão, mas não do meio da tela, onde começa a do outro
		final String txt = LivroAntigo.caber(font, "◆ " + nome, (adversario ? x + w - width / 2 : width / 2 - x) - 22);
		final int fw = font.width(txt) + 10, fx = adversario ? x + w - fw - 4 : x + 4;
		g.enableScissor(fx, pe, fx + fw, pe + FITA_A);
		flamula(g, fx, pe - FITA_A + (int) Math.round(FITA_A * fora), fw, FITA_A, 0xFF8A5A14, txt);
		g.disableScissor();
	}

	/** Flâmula de pano com o texto em letra inteira. */
	private void flamula(GuiGraphics g, int x, int y, int w, int h, int cor, String txt) {
		final int escura = misturar(cor, 0xFF000000, 0.4);
		Terreiro.plumagem(g, x, y, w, h, cor);
		g.fill(x, y, x + w, y + 1, misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.fill(x, y, x + 1, y + h, escura);
		g.fill(x + w - 1, y, x + w, y + h, escura);
		g.drawString(font, txt, x + 5, y + 2, 0xFFFFF0D8, true);
	}

	/** O que é só de chefe: os riscos que nenhum golpe passa, na barra, e a plaquinha com o que vale agora, pendurada no cartão. */
	private void doChefe(GuiGraphics g, JsonObject chefe, int[] barra, int yBarra, int x, int y, int w, int mx, int my) {
		for (JsonElement r : chefe.getAsJsonArray("riscos")) {
			final int rx = barra[0] + (int) Math.round(barra[1] * r.getAsDouble());
			g.fill(rx - 1, yBarra, rx + 2, yBarra + 9, 0xFF1A0E07);
			g.fill(rx, yBarra, rx + 1, yBarra + 9, 0xFFFFE9A8);
		}
		if (!chefe.has("aviso"))
			return;
		final boolean cuidado = chefe.get("cuidado").getAsBoolean();
		final String txt = LivroAntigo.caber(font, chefe.get("aviso").getAsString(), w - 14);
		final int pw = font.width(txt) + 12, px = x + (w - pw) / 2, py = y + 4;
		for (int cx : new int[] {px + 6, px + pw - 8})
			g.fill(cx, y, cx + 2, py, 0xFF6B4A24);
		g.fill(px - 1, py - 1, px + pw + 1, py + 13, 0xFF1A0E07);
		g.fill(px, py, px + pw, py + 12, cuidado ? 0xFF9E2A22 : 0xFF2F6B3A);
		g.fill(px, py, px + pw, py + 1, 0x50FFFFFF);
		g.drawString(font, txt, px + 6, py + 2, 0xFFFFF0D8, true);
		if (!chefe.getAsJsonArray("riscos").isEmpty())
			dica(g, mx, my, px, py, pw, 12, chefe.get("aviso").getAsString(), Textos.s("rinha.tela.riscos"));
	}

	// ------------------------------------------------------------------ painel de baixo

	private static final int LARGURA = 404;

	private void painelInferior(GuiGraphics g, int mx, int my) {
		if ("itens".equals(menu) || "mira".equals(menu) || "guarda".equals(menu))
			painelLargo(g, mx, my);
		else
			painelDaVez(g, mx, my);
		if (comMira() && "principal".equals(menu))
			rodapeMira(g, (width - Math.min(LARGURA, width - 8)) / 2, topoDoPainel - 28, 12, mx, my, aba == null);
	}

	/** A prateleira de itens (e as telas da Mira): o pergaminho à esquerda, as placas à direita. */
	private void painelLargo(GuiGraphics g, int mx, int my) {
		final int w = Math.min(420, width - 8), h = PRATELEIRA_A, x = (width - w) / 2, y = height - 5 - h;
		topoDoPainel = y;
		tabua(g, x, y, w, h, false);
		final int ix = x + 7, iw = (int) ((w - 14) * 0.42), infoH = h - 14, cx0 = ix + iw + 7, cw = x + w - 6 - cx0, menuH = h - 12, my0 = y + 6;
		switch (menu) {
			case "itens" -> alvoPena = itens.desenhar(g, font, cx0, my0, cw, menuH, mx, my);
			case "mira" -> menuMira(g, cx0, my0, cw, menuH, mx, my);
			default -> menuGuarda(g, cx0, my0, cw, menuH, mx, my);
		}
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), ix - 2, y + 5, iw + 4, infoH + 4);
		if ("itens".equals(menu))
			itens.ficha(g, font, ix + 5, y + 10, iw - 10, infoH - 6);
		else if ("mira".equals(menu))
			infoMira(g, ix + 3, y + 9, iw - 6, infoH - 4, mx, my);
		else
			infoGuarda(g, ix + 3, y + 9, iw - 6, infoH - 4, mx, my);
	}

	/** O painel da vez: os golpes (ou o bando) em placas, e do lado TROCAR, ITENS e FUGIR. */
	private void painelDaVez(GuiGraphics g, int mx, int my) {
		final int w = Math.min(LARGURA, width - 8), h = PAINEL_A, x = (width - w) / 2, y = height - 5 - h, lado = Math.min(68, w / 5);
		topoDoPainel = y;
		tabua(g, x, y, w, h, false);
		final int cx = x + 5, cy = y + 5, ch = h - 10;
		if ("galetos".equals(menu)) {
			menuGaletos(g, cx, cy, w - 10, ch, mx, my);
			return;
		}
		menuGolpes(g, cx, cy, w - 13 - lado, ch, mx, my);
		final int bx = x + w - 5 - lado, bh = 13;
		alvoItens = new Licoes.Alvo(bx, cy + 16, lado, bh);
		botaoLado(g, bx, cy, lado, bh, "rinha.painel.trocar", "galo", AMARELO, "G", estado.getAsJsonArray("equipe").size() > 1, mx, my, "rinha.tela.galetos.dica", this::abrirGaletos);
		botaoLado(g, bx, cy + 16, lado, bh, "rinha.painel.itens", "bolsa", ROXO, "I", !itens.vazio(), mx, my, itens.vazio() ? "rinha.item.nao.aqui" : "rinha.tela.itens.dica", () -> abrirMenu("itens"));
		if (fugindo()) {
			final double resta = 1 - (System.currentTimeMillis() - fugirDesde) / (double) FUGIR_ESPERA;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA_SOBRE, bx, cy + 32, lado, bh);
			g.fill(bx + 1, cy + 33, bx + lado - 1, cy + 31 + bh, 0x90B0281E);
			g.fill(bx + 2, cy + 30 + bh, bx + 2 + (int) ((lado - 4) * resta), cy + 31 + bh, DESTAQUE);
			final String mesmo = LivroAntigo.caber(font, Textos.s("rinha.painel.fugir.mesmo"), lado - 4);
			g.drawString(font, mesmo, bx + (lado - font.width(mesmo)) / 2, cy + 34, 0xFFFFF4C0, true);
			areas.add(new Area(bx, cy + 32, lado, bh, this::fugir));
		} else
			botaoLado(g, bx, cy + 32, lado, bh, "rinha.painel.fugir", "fugir", VERDE, "F", true, mx, my, "rinha.tela.fugir.dica", this::fugir);
	}

	private void abrirGaletos() {
		golpeTroca = -1;
		menu = "galetos";
	}

	/** Um dos três botões do lado: o desenho, a palavra e a tecla na dica. */
	private void botaoLado(GuiGraphics g, int x, int y, int w, int h, String chave, String icone, int cor, String tecla, boolean serve, int mx, int my, String dica, Runnable acao) {
		lugar(chave, x, y, w, h);
		final boolean s = serve && sobre(mx, my, x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !serve ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.fill(x + 1, y + 2, x + 3, y + h - 2, serve ? cor : 0xFF4A3A2E);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + icone), x + 4, y + 1, 11, 11, serve ? 0xFFFFFFFF : 0x70FFFFFF);
		g.drawString(font, LivroAntigo.caber(font, Textos.s(chave), w - 18), x + 17, y + 3, !serve ? APAGADO : s ? 0xFFFFF4C0 : TEXTO, true);
		dica(g, mx, my, x, y, w, h, Textos.s("rinha.tela.tecla", Textos.s(chave), tecla), Textos.s(dica));
		areas.add(new Area(x, y, w, h, serve ? acao : RinhaItens::negar));
	}

	/** Os quatro botõezinhos do fim da fila: ajuda, câmera, pressa e música. */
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
	 * A Torcida entre os dois cartões: a corneta e a barra dourada; cheia, ela vira o botão EMBALO!. No treino, a do Mestre embaixo, em
	 * vermelho. Os ganhos sobem flutuando logo abaixo ("+20 golpe inédito"), e ali também moram o clima e a regra da noite.
	 */
	private void painelTorcida(GuiGraphics g, int x, int y, int w, int mx, int my) {
		final JsonObject t = estado.has("torcida") ? estado.getAsJsonObject("torcida") : null;
		final int valor = t == null ? 0 : t.get("valor").getAsInt(), ponta = t == null ? 100 : t.get("ponta").getAsInt();
		final boolean acesa = t != null && t.get("acesa").getAsBoolean();
		final JsonObject ta = estado.has("torcidaAdv") ? estado.getAsJsonObject("torcidaAdv") : null;
		final int h = ta != null ? 22 : 16;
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
			g.pose().translate(x + 2, y + 2);
			g.pose().scale(0.75f, 0.75f);
			g.renderItem(new ItemStack(Items.GOAT_HORN), 0, 0);
			g.pose().popMatrix();
			final int bx = x + 17, bw = w - 21, by = y + 4;
			g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF1A0E07);
			final int f = (int) (bw * Math.max(0, Math.min(1, valor / (double) ponta)));
			g.fill(bx, by, bx + f, by + 8, pisca || agora - festaTorcida < 700 ? 0xFFFFF0A0 : DESTAQUE);
			g.fill(bx, by, bx + f, by + 2, 0x60FFFFFF);
			dica(g, mx, my, x, y, w, 16, Textos.s("rinha.tela.torcida", valor, ponta), Textos.s("rinha.tela.torcida.pontos"));
		}
		// a torcida do Mestre (treino)
		if (ta != null) {
			final int va = ta.get("valor").getAsInt(), bx = x + 17, bw = w - 21, ay = y + 17;
			g.fill(bx - 1, ay - 1, bx + bw + 1, ay + 4, 0xFF1A0E07);
			g.fill(bx, ay, bx + (int) (bw * Math.min(1, va / (double) ponta)), ay + 3, ta.get("acesa").getAsBoolean() && agora / 250 % 2 == 0 ? 0xFFFFB0A0 : 0xFFC0392B);
			dica(g, mx, my, x, ay - 1, w, 6, estado.has("desafio") ? Textos.s("rinha.tela.torcida.de", estado.getAsJsonObject("desafio").get("nome").getAsString(), va, ponta)
					: Textos.s("rinha.tela.torcida.adversario", va, ponta), Textos.s("rinha.tela.torcida.adversario.dica"));
		}
		final int campo = campoAtivo(g, x + w / 2, y + h + 3, mx, my);
		// os ganhos sobem flutuando logo abaixo, menos com o balão da lição ali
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
			final int fy = y + h + campo + 6 + linha * 10 - (int) (k * 6);
			g.drawString(font, fl.texto(), x + (w - font.width(fl.texto())) / 2, fy, comAlfa(fl.cor(), alfa), true);
			linha++;
		}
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

	/** A regra da noite, o clima e o santuário numa fileira com o meio em {@code meio}: o desenho e as rodadas que faltam. Devolve a altura que ocupou. */
	private int campoAtivo(GuiGraphics g, int meio, int y, int mx, int my) {
		final JsonArray campo = estado.has("campo") ? estado.getAsJsonArray("campo") : new JsonArray();
		final boolean mote = estado.has("desafio") && estado.getAsJsonObject("desafio").has("mote");
		final int n = campo.size() + (mote ? 1 : 0);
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
		final String custo = Textos.s("tela.folego", gp.get("energia").getAsInt());
		final int cw = font.width(custo);
		g.drawString(font, custo, x + w - cw, y, gp.get("pode").getAsBoolean() ? 0xFFA0521A : LivroAntigo.TINTA_VERMELHA, false);
		int nx = x;
		final String sp = LivroAntigo.spriteElemento(e);
		if (sp != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), x, y - 2, 12, 12);
			nx += 14;
		}
		g.drawString(font, LivroAntigo.caber(font, gp.get("nome").getAsString(), x + w - cw - 4 - nx), nx, y, corNome, false);
		final StringBuilder sb = new StringBuilder(categoria(gp.get("categoria").getAsString()));
		if (gp.get("poder").getAsInt() > 0)
			sb.append(" · ").append(Textos.s("tela.poder", gp.get("poder").getAsInt()));
		if (gp.get("chanceEstado").getAsDouble() > 0)
			sb.append(" · ").append(Math.round(gp.get("chanceEstado").getAsDouble() * 100)).append("% ")
					.append(Nomes.estado(lingua, gp.get("estado").getAsString()));
		g.drawString(font, LivroAntigo.caber(font, sb.toString(), w), x, y + 10, LivroAntigo.TINTA_SUAVE, false);
		int yl = y + 21;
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

	/** Os golpes em placas, e no último lugar as ferramentas. Com poucos golpes, as placas crescem. */
	private void menuGolpes(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray golpes = estado.getAsJsonArray("golpes");
		final int n = golpes.size(), colunas = n + 1 <= 2 ? n + 1 : n + 1 <= 4 ? 2 : 3, fileiras = (n + colunas) / colunas, vao = 3;
		final int bw = (w - vao * (colunas - 1)) / colunas, bh = (h - vao * (fileiras - 1)) / fileiras;
		if (golpeForcado >= 0 && golpeForcado < n)
			golpeSobMouse = golpeForcado;
		for (int i = 0; i < n; i++)
			golpe(g, golpes.get(i).getAsJsonObject(), i, x + i % colunas * (bw + vao), y + i / colunas * (bh + vao), bw, bh, mx, my);
		ferramentas(g, x + (colunas - 1) * (bw + vao), y + (fileiras - 1) * (bh + vao), bw, bh, mx, my);
		if (golpeSobMouse >= 0 && golpeSobMouse < n)
			fichaDoGolpe(g, golpes.get(golpeSobMouse).getAsJsonObject(), x + golpeSobMouse % colunas * (bw + vao) + bw / 2);
	}

	/** O que o golpe faz, num papel em cima do painel, só com o mouse nele. */
	private void fichaDoGolpe(GuiGraphics g, JsonObject gp, int meio) {
		final int w = Math.min(196, width - 12), dentro = w - 16;
		int linhas = font.split(Component.literal(gp.get("descricao").getAsString()), dentro).size();
		if (gp.has("motivo"))
			linhas += font.split(Component.literal(gp.get("motivo").getAsString()), dentro).size();
		final int h = 21 + 10 * linhas + 14, x = Math.max(6, Math.min(width - 6 - w, meio - w / 2)), y = Math.max(yCartoes + CARTAO_A + 4, topoDoPainel - h - 3);
		g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x50000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, y, w, h);
		infoGolpe(g, x + 8, y + 8, dentro, h - 14, gp);
	}

	/** Uma placa de golpe: o elemento, o nome, o que ele gasta e, quando faz diferença, se é forte ou fraco contra quem está ali. */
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
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !pode ? PLACA_OFF : clicavel ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
		// fita do elemento à esquerda, com o ícone dentro e a ponta em seta entrando na placa
		final int fx = bx + 2, fy = by + 1, fh = bh - 2, fl = 14;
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
		// na linha de baixo, à direita, o fôlego que ele gasta; à esquerda, forte ou fraco
		final int custo = gp.get("energia").getAsInt(), nx = fx + fl + 4, direita = bx + bw - 3, inteira = direita - nx;
		final String en = custo > 0 ? String.valueOf(custo) : "";
		final int enL = en.isEmpty() ? 0 : font.width(en) + 6, vantagem = gp.has("vantagem") ? gp.get("vantagem").getAsInt() : 0;
		final String nome = gp.get("nome").getAsString();
		List<String> linhas = font.width(nome) <= inteira ? List.of(nome) : LivroAntigo.emDuas(font, nome, inteira, inteira - enL - (vantagem == 0 ? 0 : 9));
		if (linhas == null)
			linhas = List.of(LivroAntigo.caber(font, nome, inteira));
		final int bloco = 18, ty = by + (bh - bloco) / 2;
		for (int l = 0; l < linhas.size(); l++)
			g.drawString(font, linhas.get(l), nx, ty + 9 * l, pode ? clicavel ? 0xFFFFF4C0 : TEXTO : APAGADO, true);
		if (!en.isEmpty()) {
			final int sx = direita - enL, sy = ty + 8;
			g.fill(sx, sy, sx + enL, sy + 10, 0xC0180C06);
			g.fill(sx, sy + 9, sx + enL, sy + 10, pode ? misturar(ENERGIA, 0xFF000000, 0.3) : VERMELHO);
			g.drawString(font, en, sx + 3, sy + 1, pode ? ENERGIA : VERMELHO, true);
		}
		if (vantagem != 0) {
			final int corV = vantagem > 0 ? 0xFF9BE85A : 0xFFFF9A7A;
			if (linhas.size() == 1) {
				seta(g, nx, ty + 10, vantagem > 0, corV);
				g.drawString(font, LivroAntigo.caber(font, Textos.s(vantagem > 0 ? "rinha.golpe.forte" : "rinha.golpe.fraco"), inteira - enL - 10), nx + 9, ty + 9, corV, true);
			} else
				seta(g, direita - enL - 9, ty + 10, vantagem > 0, corV);
		} else if (linhas.size() == 1 && gp.get("poder").getAsInt() == 0)
			g.drawString(font, LivroAntigo.caber(font, Textos.s("cura".equals(gp.get("categoria").getAsString()) ? "rinha.tela.categoria.cura" : "rinha.golpe.ajuda"), inteira - enL - 2), nx, ty + 9, SUAVE, true);
		final boolean ofensivo = gp.get("poder").getAsInt() > 0 && ("fisico".equals(gp.get("categoria").getAsString()) || "magico".equals(gp.get("categoria").getAsString()));
		if (pode)
			areas.add(new Area(bx, by, bw, bh, () -> escolheu(i, ofensivo, gp)));
		else
			areas.add(new Area(bx, by, bw, bh, RinhaItens::negar));
	}

	/** Uma setinha de 7 por 6: para cima, forte; para baixo, fraco. */
	private static void seta(GuiGraphics g, int x, int y, boolean cima, int cor) {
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
		final JsonObject m = equipe.get(i).getAsJsonObject();
		return m.get("hp").getAsInt() > 0 && !m.get("ativo").getAsBoolean()
				&& (estado.get("trocaObrigatoria").getAsBoolean() || !estado.has("trocaBloqueada"));
	}

	private void menuGaletos(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray equipe = estado.getAsJsonArray("equipe");
		final boolean obrigatoria = estado.get("trocaObrigatoria").getAsBoolean();
		// golpe de troca: aqui se escolhe quem entra; Preso: troca voluntária bloqueada
		final boolean viaGolpe = golpeTroca >= 0 && !obrigatoria;
		final boolean cercado = !obrigatoria && estado.has("trocaBloqueada");
		final String motivoBloqueio = cercado ? estado.get("trocaBloqueada").getAsString() : "";
		final int linhas = 2, colunas = equipe.size() > 3 ? 3 : 2, bw = (w - 3 * (colunas - 1)) / colunas, bh = (h - 3 * (linhas - 1)) / linhas;
		for (int i = 0; i < colunas * linhas; i++) {
			final int bx = x + (i % colunas) * (bw + 3), by = y + (i / colunas) * (bh + 3);
			if (i >= equipe.size()) {
				if (!obrigatoria)
					botaoSimples(g, bx, by, bw, bh, Textos.s("rinha.tela.voltar"), true, mx, my, () -> {
						menu = "principal";
						golpeTroca = -1;
					});
				break;
			}
			final JsonObject m = equipe.get(i).getAsJsonObject();
			final boolean vivo = m.get("hp").getAsInt() > 0, ativo = m.get("ativo").getAsBoolean();
			final boolean pode = podeEntrar(i);
			final boolean s = pode && sobre(mx, my, bx, by, bw, bh);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, !vivo ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			if (ativo)
				g.renderOutline(bx, by, bw, bh, 0x90FFC23D);
			final String espM = m.get("especie").getAsString();
			final int li = Math.min(18, bh - 4);
			figura(g, espM, bx + 3, by + (bh - li) / 2, li, vivo ? 0xFFFFFFFF : 0xFF7A6A5C);
			RinhaItens.medalhinha(g, m, bx + 6, by + bh - 7);
			// nome com a largura toda; ✔/✕ no canto e o nível ao lado da barra
			final String status = ativo ? "✔" : !vivo ? "✕" : "";
			final int sw = status.isEmpty() ? 0 : font.width(status) + 4;
			if (!status.isEmpty())
				g.drawString(font, status, bx + bw - sw, by + 3, ativo ? DESTAQUE : VERMELHO, true);
			g.drawString(font, LivroAntigo.caber(font, m.get("nome").getAsString(), bw - 26 - sw), bx + 23, by + 3, vivo ? TEXTO : APAGADO, true);
			final String nvM = Textos.s("tela.nivel", m.get("nivel").getAsInt());
			final int nvW = font.width(nvM);
			g.drawString(font, nvM, bx + bw - nvW - 4, by + bh - 10, SUAVE, true);
			final int hb = bw - 28 - nvW - 4;
			final double fr = m.get("hp").getAsInt() / (double) Math.max(1, m.get("hpMax").getAsInt());
			g.fill(bx + 23, by + bh - 7, bx + 23 + hb, by + bh - 3, 0xFF1A0E07);
			g.fill(bx + 24, by + bh - 6, bx + 24 + (int) ((hb - 2) * fr), by + bh - 4, corHp(fr));
			final String nomeGolpe = viaGolpe && golpeTroca < estado.getAsJsonArray("golpes").size()
					? estado.getAsJsonArray("golpes").get(golpeTroca).getAsJsonObject().get("nome").getAsString() : "";
			dica(g, mx, my, bx, by, bw, bh, Textos.s("rinha.tela.nome_nivel", m.get("nome").getAsString(), m.get("nivel").getAsInt()),
					ativo ? Textos.s("rinha.tela.em_campo") : !vivo ? Textos.s("rinha.tela.derrotado")
							: cercado ? Textos.s("rinha.tela.nao_troca", motivoBloqueio)
							: Textos.s("rinha.tela." + (viaGolpe ? "entra_com" : "gasta_rodada"), m.get("hp").getAsInt(), m.get("hpMax").getAsInt(), nomeGolpe) + RinhaItens.leva(m));
			final int k = i;
			if (pode)
				areas.add(new Area(bx, by, bw, bh, () -> {
					if (viaGolpe)
						enviarGolpeTroca(golpeTroca, k);
					else
						enviar("troca", k);
				}));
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
		if (aba != null || !aguardando())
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
		if (daCamara(k)) {
			dasCamara.add(k);
			moverCamara();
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
					if (!podeEntrar(n))
						return true;
					if (golpeTroca >= 0)
						enviarGolpeTroca(golpeTroca, n);
					else
						enviar("troca", n);
				}
				default -> {
				}
			}
			return true;
		}
		return super.keyPressed(evento);
	}
}
