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
 * Interface da Rinha, versão moderna e amigável (adaptada da referência do dono:
 * modelos/referencias_jogo/interface_rinha_dono.png). Desenhada por cima do mundo; o treinador fica parado.
 * <ul>
 * <li>cartões "SEU GALETO" e "ADVERSÁRIO": retrato, nome, nível, elementos, passiva, estado, HP/EN/EXP animados
 * e a equipe;</li>
 * <li>RINHA / GALETOS / ITENS / FUGIR em botões grandes com explicação curta (atalhos 1–4, também no teclado numérico; E liga
 * o Embalo e fugir pede dois toques);</li>
 * <li>caixa de mensagens com texto aparecendo aos poucos; passar o mouse num golpe mostra a descrição;</li>
 * <li>Mira anatômica (Guarda e Pena de Ritmo) e o botão Detalhes (D), com a ficha completa e "Como jogar".</li>
 * </ul>
 */
public class TelaRinha extends TelaBase {
	/** O livro de Detalhes (tecla D), em RinhaDetalhes.java. */
	private final RinhaDetalhes detalhes = new RinhaDetalhes(this);
	/** O menu ITENS, em RinhaItens.java. */
	private final RinhaItens itens = new RinhaItens(this);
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
	/** O pergaminho, da última linha da mensagem inteira para baixo. */
	private Licoes.Alvo vagoNoPergaminho;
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

	/** Altura do painel de baixo: três fileiras de golpes, cada nome em até duas linhas. */
	private static final int PAINEL_A = 90;
	/** Cartões do alto: largura inteira, o mínimo numa janela estreita, e a fila de ícones do bando ao lado de cada um. */
	private static final int CARTAO_L = 158, CARTAO_MIN = 140, BANDO_L = 20, TORCIDA_MIN = 84;

	// layout em coluna à direita (calculado a cada quadro)
	private int colX, colW, yAdv, hAdv = 50, yMeu, hMeu = 50, cartaoW, xMeu, xAdv;
	/** HUD do Minecraft (itens, vida, fome) escondido durante a Rinha: o treinador fica invencível. */
	private boolean hudGuardado, hudAntes;

	// animação
	private double hpMeuVisto = -1, hpAdvVisto = -1, rastroMeu = -1, rastroAdv = -1, enVisto = -1;
	private String especieMeuVisto = "";
	private int ultimoEvento;
	private long inicioMensagem;
	private String mensagemAtual = "";
	private final List<Flutuante> flutuantes = new ArrayList<>();
	private long tremerMeuAte, tremerAdvAte;

	record Area(int x, int y, int w, int h, Runnable acao) {
		boolean contem(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record Flutuante(String texto, int cor, boolean meu, long inicio) {}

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
	/** A barra grande da Torcida cabe entre os dois cartões (senão fica no rodapé). */
	private boolean torcidaNoTopo;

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
		final JsonArray log = novo.getAsJsonArray("log");
		final String ultima = log.isEmpty() ? "" : log.get(log.size() - 1).getAsString();
		if (!ultima.equals(mensagemAtual)) {
			mensagemAtual = ultima;
			inicioMensagem = System.currentTimeMillis();
		}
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
		this.menu = nome;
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
		colW = Math.min(200, (int) (width * 0.47));
		colX = width - colW - 6;
		// cartões nos cantos de cima: o seu à esquerda, o adversário à direita (bando no lado de dentro)
		xMeu = 6;
		cartaoW = Math.min(CARTAO_L, (width - 52) / 2);
		// a Torcida no alto, entre os dois bandos, quando couber: numa janela estreita os cartões cedem um pouco
		final int comTorcida = (width - 2 * (xMeu + BANDO_L) - TORCIDA_MIN) / 2;
		torcidaNoTopo = !comMira() && comTorcida >= CARTAO_MIN;
		if (torcidaNoTopo)
			cartaoW = Math.min(cartaoW, comTorcida);
		xAdv = width - cartaoW - 6;
		yAdv = yMeu = 13;
		golpeSobMouse = -1;
		regiaoSobMouse = -1;
		final JsonObject meu = estado.getAsJsonObject("meu"), adv = estado.getAsJsonObject("adv");
		animarBarras(meu, adv);

		cartaoGaleto(g, meu, estado.getAsJsonArray("equipe"), false, mx, my);
		cartaoGaleto(g, adv, estado.getAsJsonArray("equipeAdv"), true, mx, my);
		final int vaoX = xMeu + cartaoW + BANDO_L, vaoW = xAdv - BANDO_L - vaoX;
		if (torcidaNoTopo)
			painelTorcida(g, vaoX + Math.max(0, (vaoW - 128) / 2), yMeu, Math.min(128, vaoW), mx, my);
		painelInferior(g, mx, my);
		desenharFlutuantes(g);
		carimboImpacto(g);
		if (aba != null)
			detalhes.janelaDetalhes(g, mouseX, mouseY);
		if (boasVindas && System.currentTimeMillis() - abertura > 1900)
			cartaoBoasVindas(g, mouseX, mouseY);
		faixaVS(g);
		if (licoes.ligadas() && aba == null && System.currentTimeMillis() - abertura > 1900)
			ensinar(g, mouseX, mouseY);
	}

	/** Estreia: escolhe a lição da hora e aponta para o lugar dela. */
	private void ensinar(GuiGraphics g, int mx, int my) {
		final JsonObject adv = estado.getAsJsonObject("adv");
		final double vigor = adv.get("hp").getAsDouble() / adv.get("hpMax").getAsDouble();
		licoes.olhar(!aguardando() && !estado.get("trocaObrigatoria").getAsBoolean(),
				estado.getAsJsonObject("torcida").get("valor").getAsInt() >= Math.min(torcidaNoComeco + 1, br.galetocraft.rinha.Torcida.PONTA),
				vigor > 0 && vigor <= br.galetocraft.estreia.Elenco.get().cansado() && estado.get("temPenaCaptura").getAsBoolean());
		licoes.botaoJaSei(g, font, (width - Math.min(420, width - 12)) / 2, height - 6 - PAINEL_A - 18, mx, my);
		if (licoes.atual() == null)
			return;
		// os botões da esquerda têm o balão no pergaminho, debaixo da narração; o da Torcida vai para a esquerda: nenhum tapa o adversário
		final Licoes.Alvo tela = new Licoes.Alvo(4, 4, width - 8, height - 8);
		switch (licoes.atual()) {
			case GOLPE -> {
				if (alvoGolpe == null)
					licoes.balao(g, font, vagoNoPergaminho, alvoRinha, "estreia.licao.golpe", Licoes.Lugar.AO_PE);
				else
					licoes.balao(g, font, tela, alvoGolpe, "estreia.licao.golpe.2", alvoGolpe.x() > width / 2 && estado.getAsJsonArray("golpes").size() < 3 ? Licoes.Lugar.EMBAIXO : Licoes.Lugar.ACIMA);
			}
			case TORCIDA -> licoes.balao(g, font, torcidaNoTopo ? new Licoes.Alvo(4, 4, width / 2 + 9, height - 8) : tela, alvoTorcida, "estreia.licao.torcida",
					torcidaNoTopo ? Licoes.Lugar.EMBAIXO : Licoes.Lugar.ACIMA);
			case PENA -> {
				if (alvoPena == null)
					licoes.balao(g, font, vagoNoPergaminho, alvoItens, "estreia.licao.pena", Licoes.Lugar.AO_PE);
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
		final int esc = t < 120 ? 4 : 3;
		final int tw = font.width(carimboTexto) * esc, th = 8 * esc;
		final int pw = tw + 20, ph = th + 14;
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height * 0.37f);
		g.pose().rotate((float) Math.toRadians(-5));
		g.fill(-pw / 2 + 3, -ph / 2 + 3, pw / 2 + 3, ph / 2 + 3, comAlfa(0xFF1A0E07, alfa / 2));
		g.fill(-pw / 2, -ph / 2, pw / 2, ph / 2, comAlfa(0xFFF0DFB6, alfa));
		g.renderOutline(-pw / 2, -ph / 2, pw, ph, comAlfa(0xFF1A0E07, alfa));
		g.renderOutline(-pw / 2 + 3, -ph / 2 + 3, pw - 6, ph - 6, comAlfa(0xFF1A0E07, alfa));
		g.pose().popMatrix();
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height * 0.37f);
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

	private void cartaoGaleto(GuiGraphics g, JsonObject lado, JsonArray equipe, boolean adversario, int mx, int my) {
		final int w = cartaoW, h = adversario ? hAdv : hMeu, ret = h - 8;
		int x = adversario ? xAdv : xMeu;
		final int y = adversario ? yAdv : yMeu;
		final long agora = System.currentTimeMillis();
		if (agora < (adversario ? tremerAdvAte : tremerMeuAte))
			x += (int) (Math.sin(agora / 18.0) * 2);

		// flâmula com o lado: vermelha para o adversário, verde-capim para o seu
		final JsonObject treino = estado.has("treino") ? estado.getAsJsonObject("treino") : null;
		final int medalha = lado.has("agrado") ? Medalha.LADO - 6 : 0; // o que ele leva, na ponta da flâmula
		final int pano = w - 26 - medalha;
		final String titulo = adversario && estado.has("desafio") ? nomeDoDesafio(estado.getAsJsonObject("desafio"), pano)
				: nomeNoCartao(lado, Textos.s(adversario ? "detalhes.adversario" : "detalhes.meu"), pano);
		final int tl = font.width(titulo) + 10;
		final int tX = adversario ? x + w - tl - 8 : x + 8 + medalha;
		fitaDaPassiva(g, adversario, x, y + h + (lado.has("chefe") && lado.getAsJsonObject("chefe").has("aviso") ? 18 : 0), w);
		tabua(g, x, y, w, h, adversario);
		flamula(g, tX, y - 7, tl, 12, adversario ? 0xFF9E2A22 : 0xFF2F6B3A, titulo);

		// retrato 3D numa moldura escura com filete na cor do elemento
		final JsonArray els = lado.getAsJsonArray("elementos");
		final Elemento e0 = els.isEmpty() ? null : elemento(els.get(0).getAsString());
		final int corEl = e0 == null ? DESTAQUE : 0xFF000000 | e0.cor;
		final int rx = adversario ? x + w - ret - 4 : x + 4, ry = y + 4;
		g.fill(rx, ry, rx + ret, ry + ret, 0xFF1A0E07);
		g.renderOutline(rx, ry, ret, ret, corEl);
		g.renderOutline(rx + 1, ry + 1, ret - 2, ret - 2, 0x60000000);
		retrato(g, lado.get("especie").getAsString(), rx + 2, ry + 2, rx + ret - 2, ry + ret - 2,
				adversario ? -400 : width + 400, ry + 10);
		if (medalha > 0)
			itens.medalha(g, font, lado, x - 2, y - 11, mx, my);

		final int tx = adversario ? x + 7 : x + ret + 9;
		final int tw = w - ret - 16;
		int cy = y + 5;

		// nome, sexo e nível (no pé do retrato, quando a linha não comporta o nome e ele)
		final String nome = LivroAntigo.caber(font, lado.get("nome").getAsString(), tw + 3);
		g.drawString(font, nome, tx, cy, TEXTO, true);
		final String sexo = lado.has("sexo") ? lado.get("sexo").getAsString() : "";
		final int corSexo = "♂".equals(sexo) ? 0xFF8FD4FF : 0xFFFFA0E0;
		final String nv = Textos.s("tela.nivel", lado.get("nivel").getAsInt());
		final int nvL = font.width(nv) + 6;
		final boolean nivelNoRetrato = w < CARTAO_L || font.width(nome) + 3 > tw - nvL;
		// nome comprido (Quetzalcocó): o sexo desce para a linha dos ícones, para não ficar debaixo do nível
		final boolean sexoCabe = font.width(nome) + 3 + font.width(sexo) + 1 <= (nivelNoRetrato ? tw : tw - nvL);
		if (sexoCabe)
			g.drawString(font, sexo, tx + font.width(nome) + 3, cy, corSexo, true);
		final int nvX = !nivelNoRetrato ? tx + tw - nvL : adversario ? rx + 2 : rx + ret - 2 - nvL, nvY = nivelNoRetrato ? ry + ret - 11 : cy;
		g.fill(nvX, nvY - 2, nvX + nvL, nvY + 9, nivelNoRetrato ? 0xC0140A04 : 0x70000000);
		g.drawString(font, nv, nvX + 3, nvY, DESTAQUE, false);
		cy += 11;

		// ícones: elementos, passiva, estado, regiões expostas/rompidas e efeitos (detalhe ao passar o mouse)
		int ex = tx;
		for (JsonElement el : els) {
			final Elemento e = elemento(el.getAsString());
			if (e == null)
				continue;
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, cy, 12, 12);
			else
				g.drawString(font, e.nome(lingua).substring(0, 1), ex + 3, cy + 2, 0xFF000000 | e.cor, true);
			dica(g, mx, my, ex, cy, 12, 12, e.nome(lingua));
			ex += 14;
		}
		// a etiqueta do estado para antes do retrato: na linha apertada usa o nome curto e, se preciso, fica com o lugar da passiva
		final JsonArray efeitos = lado.getAsJsonArray("efeitos");
		final String doenca = lado.get("estado").getAsString(), inteiro = Nomes.estado(lingua, doenca);
		final int cabe = tx + tw + 3 - ex - (sexoCabe ? 0 : font.width(sexo) + 4) - 6;
		final String est = inteiro.isEmpty() || font.width(inteiro) <= cabe - 13 - (efeitos.isEmpty() ? 0 : 11) ? inteiro
				: LivroAntigo.caber(font, Nomes.estadoCurto(lingua, doenca), cabe);
		final String passiva = lado.get("passiva").getAsString();
		if (!passiva.isEmpty() && (est.isEmpty() || font.width(est) <= cabe - 13)) {
			g.drawString(font, "◆", ex + 2, cy + 2, 0xFFFFD54A, true);
			dica(g, mx, my, ex, cy, 12, 12, "◆ " + passiva, lado.get("passivaDescricao").getAsString());
			ex += 13;
		}
		if (!sexoCabe) {
			g.drawString(font, sexo, ex + 1, cy + 2, corSexo, true);
			ex += font.width(sexo) + 4;
		}
		if (!est.isEmpty()) {
			final int sw = font.width(est) + 6;
			g.fill(ex, cy, ex + sw, cy + 12, 0xC08A1A14);
			g.drawString(font, est, ex + 3, cy + 2, 0xFFFFD8C8, false);
			dica(g, mx, my, ex, cy, sw, 12, inteiro, lado.get("estadoDescricao").getAsString());
			ex += sw + 2;
		}
		final JsonArray pr = lado.getAsJsonArray("pressao");
		final int rompida = lado.get("rompida").getAsInt();
		for (int i = 0; i < pr.size(); i++) {
			final Regiao r = Regiao.values()[i];
			final boolean rompeu = i == rompida, exposta = pr.get(i).getAsInt() >= Regiao.EXPOSTA;
			if (!rompeu && !exposta || ex + 12 > tx + tw)
				continue;
			g.fill(ex, cy, ex + 12, cy + 12, 0xC0F0DFB6);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + r.sprite),
					ex, cy, 12, 12, rompeu ? 0xFFD0201A : 0xFFF08A20);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
					ex, cy, 12, 12, 0xFF24140A);
			dica(g, mx, my, ex, cy, 12, 12, r.nome(lingua) + " " + (rompeu ? r.rompida(lingua) : r.exposta(lingua)),
					rompeu ? Textos.s("rinha.tela.rompida", r.textoRuptura(lingua), lado.get("rupturaRestante").getAsInt())
							+ (lado.get("finalizador").getAsBoolean() ? " " + Textos.s("rinha.tela.rompida.final") : "")
							: Textos.s("rinha.tela.pressao.dica", pr.get(i).getAsInt(), r.textoRuptura(lingua)));
			ex += 14;
		}
		if (!efeitos.isEmpty() && ex + 12 <= tx + tw + 3) {
			g.drawString(font, "✦", ex + 2, cy + 2, DESTAQUE, true);
			final List<String> ls = new ArrayList<>();
			ls.add(Textos.s("rinha.tela.efeitos"));
			for (JsonElement ef : efeitos)
				ls.add("· " + ef.getAsString());
			dica(g, mx, my, ex, cy, 12, 12, ls.toArray(String[]::new));
		}
		cy += 13;

		// Vigor: sigla, trilho e valor na mesma linha
		final int hpMax = Math.max(1, lado.get("hpMax").getAsInt()), hp = lado.get("hp").getAsInt();
		final double visto = adversario ? hpAdvVisto : hpMeuVisto, rastro = adversario ? rastroAdv : rastroMeu;
		final String hpTxt = adversario ? Math.round(100.0 * hp / hpMax) + "%" : hp + "/" + hpMax;
		final int[] barra = trilho(g, tx, cy, tw, br.galetocraft.dados.Atributo.HP.sigla(lingua), hpTxt, visto / hpMax, Math.max(0, rastro) / hpMax, corHp(visto / hpMax));
		if (lado.has("chefe"))
			doChefe(g, lado.getAsJsonObject("chefe"), barra, cy, x, y + h, w, mx, my);
		dica(g, mx, my, tx, cy - 1, tw, 10, Textos.s("atributo.hp"), adversario ? Textos.s("rinha.tela.vigor.adversario") : Textos.s("rinha.tela.vigor.meu", hp, hpMax));
		cy += 10;

		if (adversario && treino != null) {
			// treino com Mestre: o golpe que ele ensina e se a demonstração já valeu
			final boolean ok = treino.get("demonstrado").getAsBoolean();
			final String txt = ok ? "✔ " + treino.get("golpe").getAsString() : Textos.s("rinha.tela.ensina", treino.get("golpe").getAsString());
			g.drawString(font, LivroAntigo.caber(font, txt, tw), tx, cy, ok ? 0xFFB8F0A0 : 0xFFFFE2C0, true);
			dica(g, mx, my, tx, cy - 1, tw, 10, Textos.s("rinha.tela.treino", treino.get("golpe").getAsString()),
					Textos.s("rinha.tela.treino." + (treino.get("ofensivo").getAsBoolean() ? ok ? "ja.levou" : "precisa.levar" : ok ? "ja.viu" : "precisa.ver"),
							treino.get("aprendiz").getAsString()));
		} else if (adversario) {
			// último golpe que ele usou: ícone do elemento e o nome, descrição ao passar o mouse
			if (lado.has("ultimoGolpe")) {
				final JsonObject ug = lado.getAsJsonObject("ultimoGolpe");
				final Elemento eg = elemento(ug.get("elemento").getAsString());
				final String spg = LivroAntigo.spriteElemento(eg);
				int gx = tx;
				if (spg != null) {
					g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(spg), gx, cy - 1, 10, 10);
					gx += 12;
				}
				final String nomeG = ug.get("nome").getAsString();
				g.drawString(font, LivroAntigo.caber(font, nomeG, tx + tw - gx), gx, cy, 0xFFFFE2C0, true);
				dica(g, mx, my, tx, cy - 1, tw, 10, Textos.s("rinha.tela.ultimo_golpe", nomeG), ug.get("descricao").getAsString());
			} else
				g.drawString(font, Textos.s("rinha.tela.nao_atacou"), tx, cy, 0xFFC08878, true);
		}

		if (!adversario) {
			final int en = lado.get("energia").getAsInt();
			trilho(g, tx, cy, tw, Textos.s("rinha.tela.folego.sigla"), String.valueOf(en), enVisto / 100.0, -1, ENERGIA);
			dica(g, mx, my, tx, cy - 1, tw, 10, Textos.s("rinha.tela.folego"), Textos.s("rinha.tela.folego.dica", br.galetocraft.dados.Regras.ENERGIA_CONCENTRACAO));
			cy += 9;
			// XP: um filete roxo no pé do cartão
			final double xp = lado.get("xpFracao").getAsDouble();
			g.fill(tx, cy, tx + tw, cy + 2, 0xFF1A100A);
			g.fill(tx, cy, tx + (int) (tw * Math.max(0, Math.min(1, xp))), cy + 2, ROXO);
			dica(g, mx, my, tx, cy - 1, tw, 4, Textos.s("rinha.tela.xp"), Textos.s("rinha.tela.xp.dica"));
		}

		// bando: a figura de cada galeto pendurada ao lado do cartão; num bando de cinco, as duas últimas passam do pé dele
		final int n = equipe.size();
		for (int i = 0; i < n; i++) {
			final int ix = adversario ? x - 16 : x + w + 3, iy = y + 1 + i * 15;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA, ix - 1, iy - 1, 15, 15);
			if (i >= equipe.size())
				continue;
			final JsonObject m = equipe.get(i).getAsJsonObject();
			figura(g, m.get("especie").getAsString(), ix, iy, 13, 0xFFFFFFFF);
			if (m.get("hp").getAsInt() <= 0) {
				g.fill(ix - 1, iy - 1, ix + 14, iy + 14, 0xB0000000);
				g.drawString(font, "✕", ix + 3, iy + 3, VERMELHO, false);
			}
			if (m.get("ativo").getAsBoolean())
				g.renderOutline(ix - 1, iy - 1, 15, 15, DESTAQUE);
			if (!adversario && m.has("nome"))
				dica(g, mx, my, ix, iy, 13, 13, Textos.s("rinha.tela.nome_nivel", m.get("nome").getAsString(), m.get("nivel").getAsInt()),
						Textos.s("atributo.hp") + " " + m.get("hp").getAsInt() + " / " + m.get("hpMax").getAsInt() + RinhaItens.leva(m));
		}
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
		final int fw = font.width(txt) + 10, fx = adversario ? x + w - fw - 8 : x + 8;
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

	/** Barra num trilho de madeira com ponteiras de latão: sigla, trilho e valor na mesma linha. Devolve onde a barra começa e quanto ela mede. */
	private int[] trilho(GuiGraphics g, int x, int y, int w, String sigla, String valor, double fracao, double rastro, int cor) {
		g.drawString(font, sigla, x, y, SUAVE, true);
		final int vw = font.width(valor);
		g.drawString(font, valor, x + w - vw, y, TEXTO, true);
		final int bx = x + font.width(sigla) + 4, bw = w - (bx - x) - vw - 5, by = y + 1;
		g.fill(bx, by, bx + bw, by + 7, 0xFF1A0E07);
		g.fill(bx, by, bx + 1, by + 7, 0xFFC9A048);
		g.fill(bx + bw - 1, by, bx + bw, by + 7, 0xFFC9A048);
		final int dentro = bw - 4;
		if (rastro > 0)
			g.fill(bx + 2, by + 2, bx + 2 + (int) (dentro * Math.min(1, rastro)), by + 5, 0xFFF5E6C8);
		final int f = (int) (dentro * Math.max(0, Math.min(1, fracao)));
		g.fill(bx + 2, by + 2, bx + 2 + f, by + 5, cor);
		g.fill(bx + 2, by + 2, bx + 2 + f, by + 3, 0x50FFFFFF);
		return new int[] {bx + 2, dentro};
	}

	// ------------------------------------------------------------------ painel de baixo

	private void painelInferior(GuiGraphics g, int mx, int my) {
		final boolean anatomia = "mira".equals(menu) || "guarda".equals(menu);
		// faixa baixa e centralizada no pé da tela: pergaminho à esquerda, ações à direita
		final int w = Math.min(420, width - 12), h = PAINEL_A;
		final int x = (width - w) / 2, y = height - 6 - h;
		tabua(g, x, y, w, h, false);
		final int ix = x + 7, iw = (int) ((w - 14) * 0.42), infoH = h - 14;
		final int cx0 = ix + iw + 7, cw = x + w - 6 - cx0;
		final int rodape = anatomia ? 0 : 15;
		final int menuH = h - 12 - rodape;
		final int my0 = y + 6;

		if (golpeSobMouse < 0 && golpeForcado >= 0 && "golpes".equals(menu))
			golpeSobMouse = golpeForcado;
		switch (menu) {
			case "golpes" -> menuGolpes(g, cx0, my0, cw, menuH, mx, my);
			case "galetos" -> menuGaletos(g, cx0, my0, cw, menuH, mx, my);
			case "itens" -> alvoPena = itens.desenhar(g, font, cx0, my0, cw, menuH, mx, my);
			case "mira" -> menuMira(g, cx0, my0, cw, menuH, mx, my);
			case "guarda" -> menuGuarda(g, cx0, my0, cw, menuH, mx, my);
			default -> menuPrincipal(g, cx0, my0, cw, menuH, mx, my);
		}
		if (aguardando() && aba == null)
			g.fill(cx0 - 1, my0 - 1, cx0 + cw + 1, my0 + menuH + 1, 0x80140A04);
		final boolean prateleira = "itens".equals(menu);
		final boolean narracao = !anatomia && !prateleira && !(golpeSobMouse >= 0 && golpeSobMouse < estado.getAsJsonArray("golpes").size());
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), ix - 2, y + 5, iw + 4, infoH + 4);
		if (narracao) {
			mensagens(g, ix + 3, y + 9, iw - 24, infoH - 4);
			seloTurno(g, ix + iw - 20, y + 3, mx, my);
			campoAtivo(g, ix + iw - 21, y + 27 + PlaquinhaDoMote.naRinha(this, g, estado, ix + iw - 21, y + 27, mx, my), mx, my);
		} else if (prateleira)
			itens.ficha(g, font, ix + 5, y + 10, iw - 10, infoH - 6);
		else if ("mira".equals(menu))
			infoMira(g, ix + 3, y + 9, iw - 6, infoH - 4, mx, my);
		else if ("guarda".equals(menu))
			infoGuarda(g, ix + 3, y + 9, iw - 6, infoH - 4, mx, my);
		else
			infoGolpe(g, ix + 3, y + 9, iw - 6, infoH - 4, estado.getAsJsonArray("golpes").get(golpeSobMouse).getAsJsonObject());
		if (anatomia)
			return;

		// rodapé: Guarda, Pena de Ritmo e Ajuda, em letra inteira
		final int fy = y + h - 15, fh = 12;
		int fx = cx0;
		final boolean livreParaClicar = !aguardando() && aba == null;
		if (!comMira()) {
			if (!torcidaNoTopo)
				rodapeTorcida(g, fx, fy, fh, mx, my, livreParaClicar);
		} else
			rodapeMira(g, fx, fy, fh, mx, my, livreParaClicar);

		final String det = Textos.s("rinha.tela.ajuda");
		final int dw = font.width(det) + 8, dx = cx0 + cw - dw;
		final boolean sobreDet = mx >= dx && mx < dx + dw && my >= fy && my < fy + fh;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sobreDet ? PLACA_SOBRE : PLACA, dx, fy, dw, fh);
		g.drawString(font, det, dx + 4, fy + 2, DESTAQUE, true);
		areas.add(new Area(dx, fy, dw, fh, () -> aba = "meu"));
		dica(g, mx, my, dx, fy, dw, fh, Textos.s("rinha.tela.detalhes"), Textos.s("rinha.tela.detalhes.dica"));

		// Rinha sempre acelerada: liga e desliga aqui, e o jogo lembra
		final String vel = "▶▶";
		final int vw = font.width(vel) + 8, vx = dx - vw - 3;
		final boolean sobreVel = mx >= vx && mx < vx + vw && my >= fy && my < fy + fh;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sobreVel ? PLACA_SOBRE : PLACA, vx, fy, vw, fh);
		g.drawString(font, vel, vx + 4, fy + 2, sempreAcelerado ? DESTAQUE : SUAVE, true);
		areas.add(new Area(vx, fy, vw, fh, () -> acelerarSempre(!sempreAcelerado)));
		if (torcidaNoTopo || comMira())
			botaoBandinha(g, vx - 3, fy, fh, mx, my);
		dica(g, mx, my, vx, fy, vw, fh, Textos.s("rinha.tela.acelerada." + (sempreAcelerado ? "ligada" : "desligada")),
				Textos.s("rinha.tela.acelerada." + (sempreAcelerado ? "ligada.dica" : "desligada.dica")));
	}

	private double[] bandinhaNaTela;

	/** O mudo da bandinha ao alcance da mão, encostado em {@code direita}; o volume fica na tela de sons do Galetário. */
	private void botaoBandinha(GuiGraphics g, int direita, int y, int h, int mx, int my) {
		final boolean toca = Opcoes.musica() > 0;
		final int w = font.width("♪") + 8, x = direita - w;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sobre(mx, my, x, y, w, h) ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.drawString(font, "♪", x + 4, y + 2, toca ? DESTAQUE : APAGADO, true);
		if (!toca) // riscado: a cor sozinha não diz
			g.fill(x + 3, y + h / 2, x + w - 3, y + h / 2 + 1, VERMELHO);
		areas.add(new Area(x, y, w, h, Opcoes::calarOuTocarMusica));
		bandinhaNaTela = new double[] { x + w / 2.0, y + h / 2.0 };
		dica(g, mx, my, x, y, w, h, Textos.s(toca ? "banda.toca" : "banda.muda"), Textos.s(toca ? "banda.calar" : "banda.tocar"));
	}

	/** A Mira está ligada no servidor? (Desligada desde 03/12: a Torcida entrou no lugar.) */
	boolean comMira() {
		return estado == null || !estado.has("mira") || estado.get("mira").getAsBoolean();
	}

	private boolean torcidaAcesa() {
		return estado != null && estado.has("torcida") && estado.getAsJsonObject("torcida").get("acesa").getAsBoolean();
	}

	/**
	 * Rodapé da Torcida do Terreiro: a barra da torcida (corneta e barra dourada, que pisca quando cheia) e o botão
	 * EMBALO, que só acende com a torcida cheia; ligado, o próximo golpe de ataque escolhido sai embalado.
	 */
	private void rodapeTorcida(GuiGraphics g, int fx, int fy, int fh, int mx, int my, boolean livreParaClicar) {
		final JsonObject t = estado.has("torcida") ? estado.getAsJsonObject("torcida") : null;
		final int valor = t == null ? 0 : t.get("valor").getAsInt(), ponta = t == null ? 100 : t.get("ponta").getAsInt();
		final boolean acesa = t != null && t.get("acesa").getAsBoolean();
		final int bw = 74;
		alvoTorcida = new Licoes.Alvo(fx, fy, bw, fh);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA, fx, fy, bw, fh);
		g.pose().pushMatrix();
		g.pose().translate(fx + 2, fy + 1);
		g.pose().scale(0.625f, 0.625f);
		g.renderItem(new ItemStack(Items.GOAT_HORN), 0, 0);
		g.pose().popMatrix();
		final int tx = fx + 14, tw = bw - 18, ty = fy + 3;
		g.fill(tx, ty, tx + tw, ty + 6, 0xFF1A0E07);
		final int f = (int) (tw * Math.max(0, Math.min(1, valor / (double) ponta)));
		final boolean pisca = acesa && (System.currentTimeMillis() / 250) % 2 == 0;
		g.fill(tx, ty, tx + f, ty + 6, pisca ? 0xFFFFF0A0 : DESTAQUE);
		g.fill(tx, ty, tx + f, ty + 2, 0x50FFFFFF);
		dica(g, mx, my, fx, fy, bw, fh, Textos.s("rinha.tela.torcida", valor, ponta),
				Textos.s("rinha.tela.torcida.dica"));
		fx += bw + 3;

		final String txt = penaModo == 1 ? "EMBALO ✔" : "EMBALO";
		final int ew = font.width(txt) + 8;
		final boolean podeLigar = acesa && livreParaClicar;
		final boolean sobre = podeLigar && mx >= fx && mx < fx + ew && my >= fy && my < fy + fh;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !acesa ? PLACA_OFF : sobre || penaModo == 1 ? PLACA_SOBRE : PLACA, fx, fy, ew, fh);
		g.drawString(font, txt, fx + 4, fy + 2, !acesa ? APAGADO : penaModo == 1 ? 0xFFFFF0A0 : DESTAQUE, true);
		if (podeLigar)
			areas.add(new Area(fx, fy, ew, fh, this::embalar));
		dica(g, mx, my, fx, fy, ew, fh, Textos.s("rinha.tela.tecla", "Embalo", Textos.s("rinha.tela.embalo.tecla")),
				acesa ? Textos.s("rinha.tela.embalo.cheia")
						: Textos.s("rinha.tela.embalo.vazia"));
	}

	/**
	 * A Torcida do Terreiro em destaque, no alto entre os dois cartões: tábua com a flâmula TORCIDA, a corneta, a barra
	 * dourada com o valor e, quando cheia, o botão EMBALO! piscando (ligado, o próximo golpe de ataque sai embalado). No
	 * treino, a barra do Mestre embaixo, em vermelho. Os ganhos sobem flutuando logo abaixo ("+20 golpe inédito").
	 */
	private void painelTorcida(GuiGraphics g, int x, int y, int w, int mx, int my) {
		final JsonObject t = estado.has("torcida") ? estado.getAsJsonObject("torcida") : null;
		final int valor = t == null ? 0 : t.get("valor").getAsInt(), ponta = t == null ? 100 : t.get("ponta").getAsInt();
		final boolean acesa = t != null && t.get("acesa").getAsBoolean();
		final JsonObject ta = estado.has("torcidaAdv") ? estado.getAsJsonObject("torcidaAdv") : null;
		final int h = ta != null ? 50 : 40;
		alvoTorcida = new Licoes.Alvo(x, y, w, h);
		final long agora = System.currentTimeMillis();
		tabua(g, x, y, w, h, false);
		final String titulo = Textos.s("rinha.tela.torcida.titulo");
		final int tl = font.width(titulo) + 10;
		flamula(g, x + (w - tl) / 2, y - 7, tl, 12, 0xFF8A6A10, titulo);
		// a festa: quando enche, a tábua brilha por um instante
		if (agora - festaTorcida < 700)
			g.fill(x + 2, y + 2, x + w - 2, y + h - 2, comAlfa(0xFFFFF0A0, (int) (150 * (1 - (agora - festaTorcida) / 700.0))));
		g.pose().pushMatrix();
		g.pose().translate(x + 5, y + 6);
		g.renderItem(new ItemStack(Items.GOAT_HORN), 0, 0);
		g.pose().popMatrix();
		final int bx = x + 24, bw = w - 30, by = y + 8;
		g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF1A0E07);
		final int f = (int) (bw * Math.max(0, Math.min(1, valor / (double) ponta)));
		final boolean pisca = acesa && (agora / 250) % 2 == 0;
		g.fill(bx, by, bx + f, by + 8, pisca ? 0xFFFFF0A0 : DESTAQUE);
		g.fill(bx, by, bx + f, by + 2, 0x60FFFFFF);
		dica(g, mx, my, x, y, w, 22, Textos.s("rinha.tela.torcida", valor, ponta),
				Textos.s("rinha.tela.torcida.pontos"));
		// embaixo da barra: quanto falta, ou o botão EMBALO! quando cheia
		final int ly = y + 21;
		if (!acesa) {
			final String falta = Textos.s("rinha.tela.faltam", ponta - valor);
			g.drawString(font, falta, bx + (bw - font.width(falta)) / 2, ly + 2, SUAVE, true);
		} else {
			final boolean livre = !aguardando() && aba == null;
			final String txt = penaModo == 1 ? "EMBALO ✔" : "EMBALO!";
			final int ew = w - 10, ex = x + 5, eh = 13;
			final boolean sobre = livre && mx >= ex && mx < ex + ew && my >= ly && my < ly + eh;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sobre || penaModo == 1 || pisca ? PLACA_SOBRE : PLACA, ex, ly, ew, eh);
			g.drawString(font, txt, ex + (ew - font.width(txt)) / 2, ly + 3, penaModo == 1 ? 0xFFFFF0A0 : DESTAQUE, true);
			g.drawString(font, Textos.s("rinha.tela.embalo.tecla"), ex + ew - 10, ly + 3, sobre ? DESTAQUE : 0xFFF0D8A8, true);
			if (livre)
				areas.add(new Area(ex, ly, ew, eh, this::embalar));
			dica(g, mx, my, ex, ly, ew, eh, Textos.s("rinha.tela.tecla", "Embalo", Textos.s("rinha.tela.embalo.tecla")),
					Textos.s("rinha.tela.embalo.cheia"));
		}
		// a torcida do Mestre (treino)
		if (ta != null) {
			final int va = ta.get("valor").getAsInt();
			final int ay = y + h - 11;
			g.fill(bx - 1, ay - 1, bx + bw + 1, ay + 5, 0xFF1A0E07);
			g.fill(bx, ay, bx + (int) (bw * Math.min(1, va / (double) ponta)), ay + 4,
					ta.get("acesa").getAsBoolean() && (agora / 250) % 2 == 0 ? 0xFFFFB0A0 : 0xFFC0392B);
			dica(g, mx, my, x, ay - 2, w, 8, estado.has("desafio") ? Textos.s("rinha.tela.torcida.de", estado.getAsJsonObject("desafio").get("nome").getAsString(), va, ponta)
					: Textos.s("rinha.tela.torcida.adversario", va, ponta), Textos.s("rinha.tela.torcida.adversario.dica"));
		}
		// os ganhos sobem flutuando logo abaixo da tábua, menos com o balão da lição ali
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
			final int fy = y + h + 6 + linha * 10 - (int) (k * 10);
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

	/** A narração da Rinha escrita a tinta no pergaminho: turno, mensagem anterior apagada e a atual aparecendo. */
	private void mensagens(GuiGraphics g, int x, int y, int w, int h) {
		final int tinta = LivroAntigo.TINTA, suave = LivroAntigo.SEPIA;
		final int linhaA = 10;
		final JsonArray log = estado.getAsJsonArray("log");
		final List<String> todas = new ArrayList<>();
		for (JsonElement l : log)
			todas.add(l.getAsString());
		final boolean reproduzindo = estado.get("reproduzindo").getAsBoolean();
		// dica de cima à direita: acelerar ou o que fazer agora
		String dicaTopo = null;
		if (reproduzindo) {
			if ((System.currentTimeMillis() / 300) % 2 == 0)
				dicaTopo = sempreAcelerado ? null : Textos.s("rinha.tela.acelerar");
		} else if (estado.get("trocaObrigatoria").getAsBoolean())
			dicaTopo = Textos.s("rinha.tela.quem_entra");
		final int maxLinhas = Math.max(1, h / linhaA);
		final long passou = System.currentTimeMillis() - inicioMensagem;
		final int letras = (int) Math.min(mensagemAtual.length(), passou / 18);
		final List<FormattedCharSequence> atual = font.split(Component.literal(mensagemAtual), w);
		final List<FormattedCharSequence> anterior = todas.size() >= 2 ? font.split(Component.literal(todas.get(todas.size() - 2)), w)
				: List.of();
		final List<FormattedCharSequence> visiveis = font.split(Component.literal(mensagemAtual.substring(0, letras)), w);
		int yl = y;
		// com uma lição na tela, o balão dela precisa de três linhas aqui embaixo
		if (atual.size() + anterior.size() + (licoes.atual() == null ? 0 : 3) <= maxLinhas)
			for (FormattedCharSequence l : anterior) {
				g.drawString(font, l, x, yl, suave, false);
				yl += linhaA;
			}
		final int fim = yl + Math.min(atual.size(), maxLinhas) * linhaA;
		vagoNoPergaminho = new Licoes.Alvo(x, fim + 2, w + 21, y + h - fim);
		for (int i = 0; i < Math.min(visiveis.size(), maxLinhas); i++) {
			g.drawString(font, visiveis.get(i), x, yl, tinta, false);
			yl += linhaA;
		}
		// dica embaixo, se sobrar uma linha
		if (dicaTopo != null && yl + linhaA <= y + h + 2)
			g.drawString(font, dicaTopo, x + w - font.width(dicaTopo), y + h - 8, suave, false);
	}

	/** O número do turno num selo de cera, no canto do pergaminho. */
	private void seloTurno(GuiGraphics g, int x, int y, int mx, int my) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("selo"), x, y, 22, 22);
		final String t = String.valueOf(estado.get("turno").getAsInt());
		g.drawString(font, t, x + 11 - font.width(t) / 2, y + 7, 0xFFFFD86A, false);
		dica(g, mx, my, x, y, 22, 22, Textos.s("rinha.tela.turno", t));
	}

	/** Clima e santuário ativos embaixo do selo: ícone do elemento e as rodadas que faltam (detalhe na dica). */
	private void campoAtivo(GuiGraphics g, int x, int y, int mx, int my) {
		if (!estado.has("campo"))
			return;
		for (JsonElement el : estado.getAsJsonArray("campo")) {
			final JsonObject c = el.getAsJsonObject();
			final String sp = LivroAntigo.spriteElemento(elemento(c.get("elemento").getAsString()));
			g.fill(x, y, x + 22, y + 13, 0xC0F0DFB6);
			g.renderOutline(x, y, 22, 13, 0x8024140A);
			if (sp != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), x + 1, y + 1, 11, 11);
			final int r = c.get("rodadas").getAsInt();
			final boolean semFim = r >= 900; // Ventania do Quetzalcocó: só sai se outro clima chegar
			final String rt = semFim ? "∞" : String.valueOf(r);
			g.drawString(font, rt, x + 21 - font.width(rt), y + 3, LivroAntigo.TINTA, false);
			dica(g, mx, my, x, y, 22, 13, Textos.s("rinha.tela.campo." + (semFim ? "sem_fim" : r == 1 ? "rodada" : "rodadas"), c.get("nome").getAsString(), r),
					c.get("descricao").getAsString());
			y += 15;
		}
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

	/** Botão grande do menu principal: placa de madeira, filete colorido, ícone, nome e atalho (explicação na dica). */
	private void botaoAcao(GuiGraphics g, int x, int y, int w, int h, String rotulo, String sub, String icone, int cor,
			int atalho, int mx, int my, Runnable acao) {
		final boolean s = sobre(mx, my, x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, s ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.fill(x + 2, y + 3, x + 4, y + h - 3, cor);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + icone),
				x + 7, y + (h - 16) / 2, 16, 16);
		g.drawString(font, rotulo, x + 27, y + (h - 8) / 2, s ? 0xFFFFF4C0 : TEXTO, true);
		final String k = String.valueOf(atalho);
		g.drawString(font, k, x + w - font.width(k) - 5, y + (h - 8) / 2, s ? DESTAQUE : 0xFFB89870, false);
		dica(g, mx, my, x, y, w, h, rotulo, Textos.s("rinha.tela.tecla", sub, atalho));
		areas.add(new Area(x, y, w, h, acao));
	}

	private void botaoSimples(GuiGraphics g, int x, int y, int w, int h, String rotulo, boolean ativo, int mx, int my,
			Runnable acao) {
		final boolean s = ativo && sobre(mx, my, x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !ativo ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, x, y, w, h);
		g.drawCenteredString(font, rotulo, x + w / 2, y + (h - 8) / 2, ativo ? (s ? 0xFFFFF4C0 : SUAVE) : APAGADO);
		if (ativo)
			areas.add(new Area(x, y, w, h, acao));
	}

	private void menuPrincipal(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bw = (w - 4) / 2, bh = (h - 4) / 2;
		alvoRinha = new Licoes.Alvo(x, y, bw, bh);
		alvoItens = new Licoes.Alvo(x, y + bh + 4, bw, bh);
		botaoAcao(g, x, y, bw, bh, Textos.s("rinha.tela.golpes"), Textos.s("rinha.tela.golpes.dica"), "garras", VERMELHO, 1, mx, my, () -> menu = "golpes");
		botaoAcao(g, x + bw + 4, y, bw, bh, Textos.s("rinha.tela.galetos"), Textos.s("rinha.tela.galetos.dica"), "galo", AMARELO, 2, mx, my, () -> {
			golpeTroca = -1;
			menu = "galetos";
		});
		if (itens.vazio())
			semItens(g, x, y + bh + 4, bw, bh, mx, my);
		else
			botaoAcao(g, x, y + bh + 4, bw, bh, Textos.s("rinha.tela.itens"), Textos.s("rinha.tela.itens.dica"), "bolsa", ROXO, 3, mx, my, () -> abrirMenu("itens"));
		if (fugindo())
			fugirDeNovo(g, x + bw + 4, y + bh + 4, bw, bh, mx, my);
		else
			botaoAcao(g, x + bw + 4, y + bh + 4, bw, bh, Textos.s("rinha.tela.fugir"), Textos.s("rinha.tela.fugir.dica"), "fugir", VERDE, 4, mx, my, this::fugir);
	}

	/** Rinha de galeto contra galeto (escada, espantalho, Noite): o botão ITENS apagado, com o motivo na dica. */
	private void semItens(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA_OFF, x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/bolsa"), x + 7, y + (h - 16) / 2, 16, 16, 0x70FFFFFF);
		g.drawString(font, Textos.s("rinha.tela.itens"), x + 27, y + (h - 8) / 2, APAGADO, true);
		dica(g, mx, my, x, y, w, h, Textos.s("rinha.item.nao.aqui"));
		areas.add(new Area(x, y, w, h, () -> abrirMenu("itens")));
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

	/** O botão FUGIR esperando o segundo toque, com o tempo se esgotando embaixo. */
	private void fugirDeNovo(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA_SOBRE, x, y, w, h);
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x70B0281E);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/fugir"), x + 7, y + (h - 16) / 2, 16, 16);
		final List<FormattedCharSequence> linhas = quebrar(Textos.s("rinha.tela.fugir.de_novo"), w - 31);
		for (int i = 0; i < linhas.size(); i++)
			g.drawString(font, linhas.get(i), x + 27, y + (h - 10 * linhas.size()) / 2 + 1 + 10 * i, 0xFFFFF4C0, true);
		final double resta = 1 - (System.currentTimeMillis() - fugirDesde) / (double) FUGIR_ESPERA;
		g.fill(x + 3, y + h - 4, x + 3 + (int) ((w - 6) * resta), y + h - 2, DESTAQUE);
		dica(g, mx, my, x, y, w, h, Textos.s("rinha.tela.tecla", Textos.s("rinha.tela.fugir.dica"), 4));
		areas.add(new Area(x, y, w, h, this::fugir));
	}

	/** Liga ou desliga o golpe embalado (o botão EMBALO ou a tecla E). Sem a torcida cheia, só o som de "agora não". */
	private void embalar() {
		if (torcidaAcesa() && !comMira())
			penaModo = penaModo == 1 ? 0 : 1;
		else
			RinhaItens.negar();
	}

	private void menuGolpes(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray golpes = estado.getAsJsonArray("golpes");
		final int bw = (w - 3) / 2, bh = (h - 6) / 3;
		for (int i = 0; i < 6; i++) {
			final int bx = x + (i % 2) * (bw + 3), by = y + (i / 2) * (bh + 3);
			if (i == 5 || i >= golpes.size()) {
				botaoSimples(g, bx, by, bw, bh, Textos.s("rinha.tela.voltar"), true, mx, my, () -> menu = "principal");
				break;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final boolean pode = gp.get("pode").getAsBoolean();
			final Elemento e = elemento(gp.get("elemento").getAsString());
			final int cor = e == null ? 0xFFD8C4A8 : 0xFF000000 | e.cor;
			final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + bh && aba == null;
			if (s)
				golpeSobMouse = i;
			if (alvoGolpe == null && pode && gp.get("poder").getAsInt() > 0)
				alvoGolpe = new Licoes.Alvo(bx, by, bw, bh);
			final boolean clicavel = pode && sobre(mx, my, bx, by, bw, bh);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, !pode ? PLACA_OFF : clicavel ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			// fita do elemento à esquerda (07/12), com o ícone dentro e a ponta em seta entrando na placa
			final int fx = bx + 2, fy = by + 1, fh = bh - 2, fl = Math.min(14, fh + 2);
			final int corFita = !pode ? 0xFF4A3A2E : e == null ? Terreiro.PANO_DOURADO : misturar(cor, 0xFF000000, 0.2);
			g.fill(fx, fy, fx + fl, fy + fh, corFita);
			g.fill(fx, fy, fx + fl, fy + 1, misturar(corFita, 0xFFFFFFFF, 0.3));
			for (int p = 0; p < 3 && fh - 2 * p > 0; p++)
				g.fill(fx + fl + p, fy + p, fx + fl + p + 1, fy + fh - p, corFita);
			final String sp = LivroAntigo.spriteElemento(e);
			final int lado = Math.max(6, Math.min(12, fh - 2));
			if (sp != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), fx + (fl - lado) / 2 + 1, fy + (fh - lado) / 2, lado,
						lado, pode ? 0xFFFFFFFF : 0x90FFFFFF);
			else {
				// sem elemento: losango creme
				final int cx = fx + fl / 2 + 1, cy = fy + fh / 2;
				g.fill(cx - 1, cy - 3, cx + 1, cy + 3, 0xFFF0DFB6);
				g.fill(cx - 3, cy - 1, cx + 3, cy + 1, 0xFFF0DFB6);
				g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFF0DFB6);
			}
			// o nome inteiro, numa linha ou em duas; o custo de fôlego fica na linha que tem lugar para ele
			final String en = gp.get("energia").getAsInt() > 0 ? String.valueOf(gp.get("energia").getAsInt()) : "";
			final int enL = en.isEmpty() ? 0 : font.width(en) + 6;
			final int nx = fx + fl + 4, inteira = bx + bw - 3 - nx, comSelo = enL == 0 ? inteira : inteira - enL - 1;
			final String nome = gp.get("nome").getAsString();
			final boolean umaSo = font.width(nome) <= comSelo;
			List<String> linhas = umaSo ? List.of(nome) : LivroAntigo.emDuas(font, nome, comSelo, inteira);
			final boolean seloEmbaixo = linhas == null;
			if (linhas == null)
				linhas = LivroAntigo.emDuas(font, nome, inteira, comSelo);
			if (linhas == null)
				linhas = List.of(LivroAntigo.caber(font, nome, comSelo));
			// selinho escuro à direita (só o número; "Fôl" aparece no detalhe)
			if (!en.isEmpty()) {
				final int sx = bx + bw - enL - 3, sy = linhas.size() == 1 ? by + (bh - 10) / 2 : seloEmbaixo ? by + bh - 11 : by + 1;
				g.fill(sx, sy, sx + enL, sy + 10, 0xC0180C06);
				g.fill(sx, sy + 9, sx + enL, sy + 10, pode ? misturar(ENERGIA, 0xFF000000, 0.3) : VERMELHO);
				g.drawString(font, en, sx + 3, sy + 1, pode ? ENERGIA : VERMELHO, true);
			}
			for (int l = 0; l < linhas.size(); l++)
				g.drawString(font, linhas.get(l), nx, by + (linhas.size() == 1 ? (bh - 8) / 2 : (bh - 15) / 2 + 8 * l), pode ? clicavel ? 0xFFFFF4C0 : TEXTO : APAGADO, true);
			final int k = i;
			final boolean ofensivo = gp.get("poder").getAsInt() > 0
					&& ("fisico".equals(gp.get("categoria").getAsString()) || "magico".equals(gp.get("categoria").getAsString()));
			final boolean troca = gp.has("troca") && gp.get("troca").getAsBoolean();
			if (pode)
				areas.add(new Area(bx, by, bw, bh, () -> {
					if (ofensivo && comMira()) {
						golpeEscolhido = k;
						menu = "mira";
					} else if (troca) {
						golpeTroca = k;
						menu = "galetos";
					} else {
						enviar("golpe", k);
					}
				}));
		}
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
		final int linhas = equipe.size() > 3 ? 3 : 2, bw = (w - 3) / 2, bh = (h - 3 * (linhas - 1)) / linhas;
		for (int i = 0; i < 2 * linhas; i++) {
			final int bx = x + (i % 2) * (bw + 3), by = y + (i / 2) * (bh + 3);
			if (i >= equipe.size()) {
				if (!obrigatoria)
					botaoSimples(g, bx, by, bw, bh, Textos.s("rinha.tela.voltar"), true, mx, my, () -> {
						menu = golpeTroca >= 0 ? "golpes" : "principal";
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
		areas.add(new Area(vx, y - 2, vw, 12, () -> menu = "golpes"));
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

	// ------------------------------------------------------------------ números flutuantes

	private void desenharFlutuantes(GuiGraphics g) {
		final long agora = System.currentTimeMillis();
		flutuantes.removeIf(f -> agora - f.inicio() > 1100);
		for (Flutuante f : flutuantes) {
			final float t = (agora - f.inicio()) / 1100f;
			final int alfa = (int) (255 * Math.min(1, 2 * (1 - t)));
			if (alfa < 8)
				continue;
			// o número sobe logo abaixo do cartão de quem levou o golpe
			final float fx = (f.meu() ? xMeu : xAdv) + cartaoW / 2f - font.width(f.texto()) * 0.75f;
			final float fy = (f.meu() ? yMeu + hMeu : yAdv + hAdv) + 16 - t * 12;
			g.pose().pushMatrix();
			g.pose().translate(fx, fy);
			g.pose().scale(1.5f, 1.5f);
			g.drawString(font, f.texto(), 0, 0, comAlfa(f.cor(), alfa), true);
			g.pose().popMatrix();
		}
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
		if (aba == null && estado.get("reproduzindo").getAsBoolean()) {
			// clicar durante as mensagens acelera o turno
			ClientPlayNetworking.send(new RedeRinha.Acao("acelerar", 0, 0, 0, -1));
			inicioMensagem = 0;
			return true;
		}
		final int minimo = aba != null ? inicioAreasJanela : 0;
		for (int i = areas.size() - 1; i >= minimo; i--) {
			final Area a = areas.get(i);
			if (!a.contem(evento.x(), evento.y()))
				continue;
			a.acao().run();
			return true;
		}
		// clicar na caixa de mensagens mostra a mensagem inteira
		inicioMensagem = 0;
		return true;
	}

	/** 1 a 9 de cima do teclado ou do teclado numérico: 0 a 8. Outra tecla: −1. */
	static int numero(int tecla) {
		return tecla >= 49 && tecla <= 57 ? tecla - 49 : tecla >= 321 && tecla <= 329 ? tecla - 321 : -1;
	}

	@Override
	public boolean keyReleased(KeyEvent evento) {
		if (evento.key() == embaixo)
			embaixo = 0;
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
			else if ("mira".equals(menu))
				menu = "golpes";
			else if (!"principal".equals(menu) && !estado.get("trocaObrigatoria").getAsBoolean())
				menu = "principal";
			return true;
		}
		if (k == 68) { // D
			aba = aba == null ? "meu" : null;
			return true;
		}
		if (aba != null || aguardando())
			return true;
		if (k == 69) { // E
			embalar();
			return true;
		}
		if ("itens".equals(menu) && itens.tecla(k))
			return true;
		final int n = numero(k);
		if (n >= 0) {
			switch (menu) {
				case "principal" -> {
					switch (n) {
						case 0 -> menu = "golpes";
						case 1 -> {
							golpeTroca = -1;
							menu = "galetos";
						}
						case 2 -> abrirMenu("itens");
						case 3 -> fugir();
						default -> {
						}
					}
				}
				case "golpes" -> {
					final JsonArray gs = estado.getAsJsonArray("golpes");
					if (n < gs.size() && gs.get(n).getAsJsonObject().get("pode").getAsBoolean()) {
						final JsonObject gp = gs.get(n).getAsJsonObject();
						if (comMira() && gp.get("poder").getAsInt() > 0 && !"suporte".equals(gp.get("categoria").getAsString())
								&& !"cura".equals(gp.get("categoria").getAsString())) {
							golpeEscolhido = n;
							menu = "mira";
						} else if (gp.has("troca") && gp.get("troca").getAsBoolean()) {
							golpeTroca = n;
							menu = "galetos";
						} else {
							enviar("golpe", n);
						}
					}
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
