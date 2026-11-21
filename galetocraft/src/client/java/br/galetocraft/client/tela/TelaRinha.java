package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Nomes;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.rinha.Regiao;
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

/**
 * Interface da Rinha, versão moderna e amigável (adaptada da referência do dono:
 * modelos/referencias_jogo/interface_rinha_dono.png). Desenhada por cima do mundo; o treinador fica parado.
 * <ul>
 * <li>cartões "SEU GALETO" e "ADVERSÁRIO": retrato, nome, nível, elementos, passiva, estado, HP/EN/EXP animados
 * e a equipe;</li>
 * <li>RINHA / GALETOS / ITENS / FUGIR em botões grandes com explicação curta (atalhos 1–4);</li>
 * <li>caixa de mensagens com texto aparecendo aos poucos; passar o mouse num golpe mostra a descrição;</li>
 * <li>Mira anatômica (Guarda e Pena de Ritmo) e o botão Detalhes (D), com a ficha completa e "Como jogar".</li>
 * </ul>
 */
public class TelaRinha extends TelaBase {
	// paleta "Terreiro": madeira do galinheiro, creme de casca de ovo, dourado do bico, vermelho da crista,
	// rubi da Pena de Captura e verde do capim
	private static final int PAINEL = 0xE82B1B13, PAINEL_2 = 0xF03A2518, PAINEL_SOBRE = 0xF0563721, BORDA = 0x55F3D6A4,
			DESTAQUE = 0xFFFFC23D, TEXTO = 0xFFFFF4E0, SUAVE = 0xFFDCC3A0, APAGADO = 0xFF85705C, SOMBRA = 0x70000000;
	private static final int VERMELHO = 0xFFE8413A, AMARELO = 0xFFF2C14E, ROXO = 0xFFE0115F, VERDE = 0xFF7BCB45;
	/** Energia: laranja de milho (o dourado fica para os destaques). */
	private static final int ENERGIA = 0xFFFF9F2E;
	/** Brilho quente no alto dos cartões. */
	private static final int BRILHO = 0x30FFE8C8;
	private static final int[] CORES_ACOES = { VERMELHO, AMARELO, ROXO, VERDE };

	private JsonObject estado;
	private String menu = "principal";
	/** Cartão de boas-vindas da primeira Rinha (aparece uma vez; lembrado em config/galetocraft_boas_vindas.txt). */
	private boolean boasVindas = !jaViuBoasVindas();
	private String aba; // null = sem a janela de Detalhes; "meu", "adv" ou "ajuda"
	/** Pena de Ritmo nesta rodada: 0 = não usar, 1 = no ataque (+12%), 2 = na Guarda (+15 EN se acertar). */
	private int penaModo;
	/** Guarda escolhida (−1 = neutra) e região mirada; ficam escolhidas de um turno para o outro. */
	private int guarda = -1, mira = Regiao.TRONCO.ordinal();
	/** Golpe escolhido esperando a mira. */
	private int golpeEscolhido = -1;
	private int regiaoSobMouse = -1;
	private boolean aguardando;
	private int golpeSobMouse = -1;
	/** Para o teste automático: mostra os detalhes deste golpe como se o mouse estivesse em cima. */
	private int golpeForcado = -1;
	private int inicioAreasJanela;
	private final List<Area> areas = new ArrayList<>();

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

	private record Area(int x, int y, int w, int h, Runnable acao) {
		boolean contem(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record Flutuante(String texto, int cor, boolean meu, long inicio) {}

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
			penaModo = Math.min(penaModo, novo.get("penaRitmo").getAsInt() > 0 ? 2 : 0);
		// número flutuante de dano/cura
		if (novo.has("evento")) {
			final JsonObject ev = novo.getAsJsonObject("evento");
			final int id = ev.get("id").getAsInt();
			if (id != ultimoEvento) {
				ultimoEvento = id;
				final boolean meu = "meu".equals(ev.get("lado").getAsString());
				final boolean cura = "cura".equals(ev.get("tipo").getAsString());
				flutuantes.add(new Flutuante((cura ? "+" : "−") + ev.get("valor").getAsInt(), cura ? VERDE : VERMELHO, meu,
						System.currentTimeMillis()));
				if (!cura) {
					if (meu)
						tremerMeuAte = System.currentTimeMillis() + 280;
					else
						tremerAdvAte = System.currentTimeMillis() + 280;
				}
			}
		}
		final JsonArray log = novo.getAsJsonArray("log");
		final String ultima = log.isEmpty() ? "" : log.get(log.size() - 1).getAsString();
		if (!ultima.equals(mensagemAtual)) {
			mensagemAtual = ultima;
			inicioMensagem = System.currentTimeMillis();
		}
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
		ClientPlayNetworking.send(new RedeRinha.Acao(tipo, indice, penaModo, mira, guarda));
		menu = "principal";
		golpeEscolhido = -1;
		penaModo = 0;
	}

	/** Para o teste automático: abrir um submenu ou a janela de Detalhes ("meu", "adv", "ajuda" ou null). */
	public void abrirMenu(String nome) {
		this.menu = nome;
	}

	public void abrirDetalhes(String aba) {
		this.aba = aba;
	}

	public void destacarGolpe(int i) {
		this.golpeForcado = i;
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
		if (!hudGuardado && minecraft != null) {
			hudAntes = minecraft.options.hideGui;
			minecraft.options.hideGui = true;
			hudGuardado = true;
		}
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

	private static final Identifier TABUA = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/tabua"),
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

	private int larguraTexto(String s, float escala) {
		return Math.round(font.width(s) * escala);
	}

	private static int comAlfa(int cor, int alfa) {
		return (alfa << 24) | (cor & 0xFFFFFF);
	}

	private static Elemento elemento(String nome) {
		try {
			return nome == null || nome.isEmpty() ? null : Elemento.valueOf(nome);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static int corHp(double fracao) {
		return fracao > 0.5 ? VERDE : fracao > 0.2 ? AMARELO : VERMELHO;
	}

	private List<FormattedCharSequence> quebrar(String s, int largura) {
		return font.split(Component.literal(s), largura);
	}

	private void dica(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String... linhas) {
		if (mx < x || mx >= x + w || my < y || my >= y + h)
			return;
		final List<FormattedCharSequence> l = new ArrayList<>();
		for (String s : linhas)
			l.addAll(quebrar(s, 180));
		g.setTooltipForNextFrame(font, l, mx, my);
	}

	// ================================================================== quadro

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		colW = Math.min(200, (int) (width * 0.47));
		colX = width - colW - 6;
		// cartões nos cantos de cima: o seu à esquerda, o adversário à direita (bando no lado de dentro)
		cartaoW = Math.min(158, (width - 52) / 2);
		xMeu = 6;
		xAdv = width - cartaoW - 6;
		yAdv = yMeu = 13;
		golpeSobMouse = -1;
		regiaoSobMouse = -1;
		final JsonObject meu = estado.getAsJsonObject("meu"), adv = estado.getAsJsonObject("adv");
		animarBarras(meu, adv);

		cartaoGaleto(g, meu, estado.getAsJsonArray("equipe"), false, mx, my);
		cartaoGaleto(g, adv, estado.getAsJsonArray("equipeAdv"), true, mx, my);
		painelInferior(g, mx, my);
		desenharFlutuantes(g);
		if (aba != null)
			janelaDetalhes(g, mx, my);
		if (boasVindas)
			cartaoBoasVindas(g, mx, my);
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
		final String titulo = adversario ? "Adversário" : "Seu galeto";
		final int tl = font.width(titulo) + 10;
		final int tX = adversario ? x + w - tl - 8 : x + 8;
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

		final int tx = adversario ? x + 7 : x + ret + 9;
		final int tw = w - ret - 16;
		int cy = y + 5;

		// nome, sexo e nível
		final String nome = lado.get("nome").getAsString();
		g.drawString(font, nome, tx, cy, TEXTO, true);
		final String sexo = lado.has("sexo") ? lado.get("sexo").getAsString() : "";
		g.drawString(font, sexo, tx + font.width(nome) + 3, cy, "♂".equals(sexo) ? 0xFF8FD4FF : 0xFFFFA0E0, true);
		final String nv = "Nv " + lado.get("nivel").getAsInt();
		final int nvL = font.width(nv) + 6;
		g.fill(tx + tw - nvL, cy - 2, tx + tw, cy + 9, 0x70000000);
		g.drawString(font, nv, tx + tw - nvL + 3, cy, DESTAQUE, false);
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
				g.drawString(font, e.nome.substring(0, 1), ex + 3, cy + 2, 0xFF000000 | e.cor, true);
			dica(g, mx, my, ex, cy, 12, 12, e.nome);
			ex += 14;
		}
		final String passiva = lado.get("passiva").getAsString();
		if (!passiva.isEmpty()) {
			g.drawString(font, "◆", ex + 2, cy + 2, 0xFFFFD54A, true);
			dica(g, mx, my, ex, cy, 12, 12, "◆ " + passiva, lado.get("passivaDescricao").getAsString());
			ex += 13;
		}
		final String est = Nomes.estado(lado.get("estado").getAsString());
		if (!est.isEmpty()) {
			final int sw = font.width(est) + 6;
			g.fill(ex, cy, ex + sw, cy + 12, 0xC08A1A14);
			g.drawString(font, est, ex + 3, cy + 2, 0xFFFFD8C8, false);
			dica(g, mx, my, ex, cy, sw, 12, est, lado.get("estadoDescricao").getAsString());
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
			dica(g, mx, my, ex, cy, 12, 12, r.nome + " " + (rompeu ? r.rompida() : r.exposta()),
					rompeu ? r.textoRuptura() + " por " + lado.get("rupturaRestante").getAsInt() + " oportunidade(s)."
							+ (lado.get("finalizador").getAsBoolean() ? " O próximo golpe aqui dá +25% (golpe final)." : "")
							: "Pressão " + pr.get(i).getAsInt() + "/100. Golpes aqui causam +15% de dano. Com 100, rompe: " + r.textoRuptura() + ".");
			ex += 14;
		}
		final JsonArray efeitos = lado.getAsJsonArray("efeitos");
		if (!efeitos.isEmpty() && ex + 12 <= tx + tw) {
			g.drawString(font, "✦", ex + 2, cy + 2, DESTAQUE, true);
			final List<String> ls = new ArrayList<>();
			ls.add("Efeitos ativos");
			for (JsonElement ef : efeitos)
				ls.add("· " + ef.getAsString());
			dica(g, mx, my, ex, cy, 12, 12, ls.toArray(String[]::new));
		}
		cy += 13;

		// Vigor: sigla, trilho e valor na mesma linha
		final int hpMax = Math.max(1, lado.get("hpMax").getAsInt()), hp = lado.get("hp").getAsInt();
		final double visto = adversario ? hpAdvVisto : hpMeuVisto, rastro = adversario ? rastroAdv : rastroMeu;
		final String hpTxt = adversario ? Math.round(100.0 * hp / hpMax) + "%" : hp + "/" + hpMax;
		trilho(g, tx, cy, tw, br.galetocraft.dados.Atributo.HP.sigla, hpTxt, visto / hpMax, Math.max(0, rastro) / hpMax, corHp(visto / hpMax));
		dica(g, mx, my, tx, cy - 1, tw, 10, Nomes.VIGOR, adversario ? "Quanto de vigor o adversário ainda tem." : "Vigor " + hp + " de " + hpMax + ".");
		cy += 10;

		if (adversario) {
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
				dica(g, mx, my, tx, cy - 1, tw, 10, "Último golpe: " + nomeG, ug.get("descricao").getAsString());
			} else
				g.drawString(font, "Ainda não atacou", tx, cy, 0xFFC08878, true);
		}

		if (!adversario) {
			final int en = lado.get("energia").getAsInt();
			trilho(g, tx, cy, tw, Nomes.SIGLA_FOLEGO, String.valueOf(en), enVisto / 100.0, -1, ENERGIA);
			dica(g, mx, my, tx, cy - 1, tw, 10, Nomes.FOLEGO, "Cada golpe gasta fôlego. Ele volta +20 a cada rodada; a Concentração dá +35.");
			cy += 9;
			// XP: um filete roxo no pé do cartão
			final double xp = lado.get("xpFracao").getAsDouble();
			g.fill(tx, cy, tx + tw, cy + 2, 0xFF1A100A);
			g.fill(tx, cy, tx + (int) (tw * Math.max(0, Math.min(1, xp))), cy + 2, ROXO);
			dica(g, mx, my, tx, cy - 1, tw, 4, "Experiência", "Vencer Rinhas dá XP para os galetos que entraram em campo.");
		}

		// bando: ícone oficial de cada galeto pendurado ao lado do cartão
		final int n = equipe.size();
		for (int i = 0; i < n; i++) {
			final int ix = adversario ? x - 16 : x + w + 3, iy = y + 1 + i * 15;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, PLACA, ix - 1, iy - 1, 15, 15);
			if (i >= equipe.size())
				continue;
			final JsonObject m = equipe.get(i).getAsJsonObject();
			if (!icone(g, m.get("especie").getAsString(), ix, iy, 13)) {
				final JsonArray elsM = m.has("elementos") ? m.getAsJsonArray("elementos") : null;
				final Elemento eM = elsM == null || elsM.isEmpty() ? null : elemento(elsM.get(0).getAsString());
				g.fill(ix + 4, iy + 4, ix + 9, iy + 9, eM == null ? DESTAQUE : 0xFF000000 | eM.cor);
			}
			if (m.get("hp").getAsInt() <= 0) {
				g.fill(ix - 1, iy - 1, ix + 14, iy + 14, 0xB0000000);
				g.drawString(font, "✕", ix + 3, iy + 3, VERMELHO, false);
			}
			if (m.get("ativo").getAsBoolean())
				g.renderOutline(ix - 1, iy - 1, 15, 15, DESTAQUE);
			if (!adversario && m.has("nome"))
				dica(g, mx, my, ix, iy, 13, 13, m.get("nome").getAsString() + " · Nv " + m.get("nivel").getAsInt(),
						Nomes.VIGOR + " " + m.get("hp").getAsInt() + " / " + m.get("hpMax").getAsInt());
		}
	}

	/** Flâmula de pano com o texto em letra inteira. */
	private void flamula(GuiGraphics g, int x, int y, int w, int h, int cor, String txt) {
		final int escura = misturar(cor, 0xFF000000, 0.4);
		g.fill(x, y, x + w, y + h, cor);
		g.fill(x, y, x + w, y + 1, misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.fill(x, y, x + 1, y + h, escura);
		g.fill(x + w - 1, y, x + w, y + h, escura);
		g.drawString(font, txt, x + 5, y + 2, 0xFFFFF0D8, true);
	}

	/** Barra num trilho de madeira com ponteiras de latão: sigla, trilho e valor na mesma linha. */
	private void trilho(GuiGraphics g, int x, int y, int w, String sigla, String valor, double fracao, double rastro, int cor) {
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
	}

	// ------------------------------------------------------------------ painel de baixo

	private void painelInferior(GuiGraphics g, int mx, int my) {
		final boolean anatomia = "mira".equals(menu) || "guarda".equals(menu);
		// faixa baixa e centralizada no pé da tela: pergaminho à esquerda, ações à direita
		final int w = Math.min(420, width - 12), h = 84;
		final int x = (width - w) / 2, y = height - 6 - h;
		tabua(g, x, y, w, h, false);
		final int ix = x + 7, iw = (int) ((w - 14) * 0.47), infoH = h - 14;
		final int cx0 = ix + iw + 7, cw = x + w - 6 - cx0;
		final int rodape = anatomia ? 0 : 15;
		final int menuH = h - 12 - rodape;
		final int my0 = y + 6;

		if (golpeSobMouse < 0 && golpeForcado >= 0 && "golpes".equals(menu))
			golpeSobMouse = golpeForcado;
		switch (menu) {
			case "golpes" -> menuGolpes(g, cx0, my0, cw, menuH, mx, my);
			case "galetos" -> menuGaletos(g, cx0, my0, cw, menuH, mx, my);
			case "itens" -> menuItens(g, cx0, my0, cw, menuH, mx, my);
			case "mira" -> menuMira(g, cx0, my0, cw, menuH, mx, my);
			case "guarda" -> menuGuarda(g, cx0, my0, cw, menuH, mx, my);
			default -> menuPrincipal(g, cx0, my0, cw, menuH, mx, my);
		}
		if (aguardando() && aba == null)
			g.fill(cx0 - 1, my0 - 1, cx0 + cw + 1, my0 + menuH + 1, 0x80140A04);
		final boolean narracao = !anatomia && !(golpeSobMouse >= 0 && golpeSobMouse < estado.getAsJsonArray("golpes").size());
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), ix - 2, y + 5, iw + 4, infoH + 4);
		if (narracao) {
			mensagens(g, ix + 3, y + 9, iw - 24, infoH - 4);
			seloTurno(g, ix + iw - 20, y + 3, mx, my);
		} else if ("mira".equals(menu))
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
		final String txtGuarda = guarda < 0 ? "Neutra" : Regiao.values()[guarda].curto;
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
		dica(g, mx, my, fx, fy, gw, fh, "Guarda", "Clique para proteger, em segredo, uma parte do corpo nesta rodada.");
		fx += gw + 3;

		final int pena = estado.get("penaRitmo").getAsInt();
		final boolean podeUsar = pena > 0 && livreParaClicar;
		final String txtPena = penaModo == 1 ? "Ataque" : penaModo == 2 ? "Guarda" : pena + "/1";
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
		dica(g, mx, my, fx, fy, pw, fh, "Pena de Ritmo",
				"Vem da Concentração e vale 2 turnos. Clique para usar: no ataque, +12% de dano; na guarda, +15 de fôlego se acertar.");

		final String det = "ⓘ Ajuda";
		final int dw = font.width(det) + 8, dx = cx0 + cw - dw;
		final boolean sobreDet = mx >= dx && mx < dx + dw && my >= fy && my < fy + fh;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sobreDet ? PLACA_SOBRE : PLACA, dx, fy, dw, fh);
		g.drawString(font, det, dx + 4, fy + 2, DESTAQUE, true);
		areas.add(new Area(dx, fy, dw, fh, () -> aba = "meu"));
		dica(g, mx, my, dx, fy, dw, fh, "Detalhes (tecla D)", "Seu galeto, o adversário e como jogar.");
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
				dicaTopo = "▶▶ acelerar";
		} else if (estado.get("trocaObrigatoria").getAsBoolean())
			dicaTopo = "Quem entra?";
		final int maxLinhas = Math.max(1, h / linhaA);
		final long passou = System.currentTimeMillis() - inicioMensagem;
		final int letras = (int) Math.min(mensagemAtual.length(), passou / 18);
		final List<FormattedCharSequence> atual = font.split(Component.literal(mensagemAtual), w);
		final List<FormattedCharSequence> anterior = todas.size() >= 2 ? font.split(Component.literal(todas.get(todas.size() - 2)), w)
				: List.of();
		final List<FormattedCharSequence> visiveis = font.split(Component.literal(mensagemAtual.substring(0, letras)), w);
		int yl = y;
		if (atual.size() + anterior.size() <= maxLinhas)
			for (FormattedCharSequence l : anterior) {
				g.drawString(font, l, x, yl, suave, false);
				yl += linhaA;
			}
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
		dica(g, mx, my, x, y, 22, 22, "Turno " + t);
	}

	private void linha(GuiGraphics g, FormattedCharSequence l, int x, int y, int cor, float esc) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(esc, esc);
		g.drawString(font, l, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	private void infoGolpe(GuiGraphics g, int x, int y, int w, int h, JsonObject gp) {
		final Elemento e = elemento(gp.get("elemento").getAsString());
		final int corNome = e == null ? LivroAntigo.TINTA : LivroAntigo.tinta(e);
		final String custo = gp.get("energia").getAsInt() + " " + Nomes.SIGLA_FOLEGO;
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
			sb.append(" · poder ").append(gp.get("poder").getAsInt());
		if (gp.get("chanceEstado").getAsDouble() > 0)
			sb.append(" · ").append(Math.round(gp.get("chanceEstado").getAsDouble() * 100)).append("% ")
					.append(Nomes.estado(gp.get("estado").getAsString()));
		g.drawString(font, LivroAntigo.caber(font, sb.toString(), w), x, y + 10, LivroAntigo.TINTA_SUAVE, false);
		int yl = y + 21;
		for (FormattedCharSequence l : font.split(Component.literal(gp.get("descricao").getAsString()), w)) {
			if (yl + 8 > y + h + 2)
				break;
			g.drawString(font, l, x, yl, LivroAntigo.TINTA, false);
			yl += 10;
		}
	}

	private static String categoria(String c) {
		return switch (c) {
			case "fisico" -> "Físico";
			case "magico" -> "Mágico";
			case "cura" -> "Cura";
			case "contra-ataque" -> "Contra-ataque";
			default -> "Suporte";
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
		dica(g, mx, my, x, y, w, h, rotulo, sub + " (tecla " + atalho + ")");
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
		botaoAcao(g, x, y, bw, bh, "RINHA", "Escolher um golpe", "garras", VERMELHO, 1, mx, my, () -> menu = "golpes");
		botaoAcao(g, x + bw + 4, y, bw, bh, "GALETOS", "Trocar de galeto", "galo", AMARELO, 2, mx, my, () -> menu = "galetos");
		botaoAcao(g, x, y + bh + 4, bw, bh, "ITENS", "Pena de Captura", "bolsa", ROXO, 3, mx, my, () -> menu = "itens");
		botaoAcao(g, x + bw + 4, y + bh + 4, bw, bh, "FUGIR", "Sair da Rinha", "fugir", VERDE, 4, mx, my, () -> enviar("fugir", 0));
	}

	private void menuGolpes(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray golpes = estado.getAsJsonArray("golpes");
		final int bw = (w - 3) / 2, bh = (h - 6) / 3;
		for (int i = 0; i < 6; i++) {
			final int bx = x + (i % 2) * (bw + 3), by = y + (i / 2) * (bh + 3);
			if (i == 5 || i >= golpes.size()) {
				botaoSimples(g, bx, by, bw, bh, "← Voltar", true, mx, my, () -> menu = "principal");
				break;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final boolean pode = gp.get("pode").getAsBoolean();
			final Elemento e = elemento(gp.get("elemento").getAsString());
			final int cor = e == null ? 0xFFD8C4A8 : 0xFF000000 | e.cor;
			final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + bh && aba == null;
			if (s)
				golpeSobMouse = i;
			final boolean clicavel = pode && sobre(mx, my, bx, by, bw, bh);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, !pode ? PLACA_OFF : clicavel ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			g.fill(bx + 2, by + 2, bx + 4, by + bh - 2, pode ? cor : APAGADO);
			// custo de fôlego à direita (só o número; "Fôl" aparece no detalhe)
			final String en = gp.get("energia").getAsInt() > 0 ? String.valueOf(gp.get("energia").getAsInt()) : "";
			final int enL = font.width(en);
			g.drawString(font, en, bx + bw - enL - 4, by + (bh - 8) / 2, pode ? ENERGIA : VERMELHO, true);
			final String nome = LivroAntigo.caber(font, gp.get("nome").getAsString(), bw - 13 - enL - 4);
			g.drawString(font, nome, bx + 7, by + (bh - 8) / 2, pode ? (clicavel ? 0xFFFFF4C0 : TEXTO) : APAGADO, true);
			final int k = i;
			final boolean ofensivo = gp.get("poder").getAsInt() > 0
					&& ("fisico".equals(gp.get("categoria").getAsString()) || "magico".equals(gp.get("categoria").getAsString()));
			if (pode)
				areas.add(new Area(bx, by, bw, bh, () -> {
					if (ofensivo) {
						golpeEscolhido = k;
						menu = "mira";
					} else {
						enviar("golpe", k);
					}
				}));
		}
	}

	private void menuGaletos(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final JsonArray equipe = estado.getAsJsonArray("equipe");
		final boolean obrigatoria = estado.get("trocaObrigatoria").getAsBoolean();
		final int bw = (w - 3) / 2, bh = (h - 3) / 2;
		for (int i = 0; i < 4; i++) {
			final int bx = x + (i % 2) * (bw + 3), by = y + (i / 2) * (bh + 3);
			if (i >= equipe.size()) {
				if (!obrigatoria)
					botaoSimples(g, bx, by, bw, bh, "← Voltar", true, mx, my, () -> menu = "principal");
				break;
			}
			final JsonObject m = equipe.get(i).getAsJsonObject();
			final boolean vivo = m.get("hp").getAsInt() > 0, ativo = m.get("ativo").getAsBoolean();
			final boolean pode = vivo && !ativo;
			final boolean s = pode && sobre(mx, my, bx, by, bw, bh);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, !vivo ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, bx, by, bw, bh);
			if (ativo)
				g.renderOutline(bx, by, bw, bh, 0x90FFC23D);
			final String espM = m.get("especie").getAsString();
			final int li = Math.min(18, bh - 4);
			if (!icone(g, espM, bx + 3, by + (bh - li) / 2, li))
				g.drawString(font, "?", bx + 8, by + (bh - 8) / 2, SUAVE, true);
			// nome com a largura toda; ✔/✕ no canto e o nível ao lado da barra
			final String status = ativo ? "✔" : !vivo ? "✕" : "";
			final int sw = status.isEmpty() ? 0 : font.width(status) + 4;
			if (!status.isEmpty())
				g.drawString(font, status, bx + bw - sw, by + 3, ativo ? DESTAQUE : VERMELHO, true);
			g.drawString(font, LivroAntigo.caber(font, m.get("nome").getAsString(), bw - 26 - sw), bx + 23, by + 3, vivo ? TEXTO : APAGADO, true);
			final String nvM = "Nv " + m.get("nivel").getAsInt();
			final int nvW = font.width(nvM);
			g.drawString(font, nvM, bx + bw - nvW - 4, by + bh - 10, SUAVE, true);
			final int hb = bw - 28 - nvW - 4;
			final double fr = m.get("hp").getAsInt() / (double) Math.max(1, m.get("hpMax").getAsInt());
			g.fill(bx + 23, by + bh - 7, bx + 23 + hb, by + bh - 3, 0xFF1A0E07);
			g.fill(bx + 24, by + bh - 6, bx + 24 + (int) ((hb - 2) * fr), by + bh - 4, corHp(fr));
			dica(g, mx, my, bx, by, bw, bh, m.get("nome").getAsString() + " · Nv " + m.get("nivel").getAsInt(),
					ativo ? "Já está em campo." : !vivo ? "Derrotado." : Nomes.VIGOR + " " + m.get("hp").getAsInt() + " / " + m.get("hpMax").getAsInt() + ". Trocar gasta o turno.");
			final int k = i;
			if (pode)
				areas.add(new Area(bx, by, bw, bh, () -> enviar("troca", k)));
		}
	}

	private void menuItens(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bh = (h - 3) / 2;
		final boolean tem = estado.get("temPenaCaptura").getAsBoolean() && estado.get("selvagem").getAsBoolean();
		final boolean s = tem && sobre(mx, my, x, y, w, bh);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !tem ? PLACA_OFF : s ? PLACA_SOBRE : PLACA, x, y, w, bh);
		g.renderItem(new ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), x + 4, y + (bh - 16) / 2);
		g.drawString(font, tem ? "Pena de Captura" : "Sem itens", x + 24, y + (bh - 8) / 2, tem ? TEXTO : APAGADO, true);
		if (tem) {
			final String nv = "Nv " + estado.get("nivelPenaCaptura").getAsInt();
			g.drawString(font, nv, x + w - font.width(nv) - 5, y + (bh - 8) / 2, 0xFFFFB8D0, true);
			dica(g, mx, my, x, y, w, bh, "Pena de Captura · " + nv, "Funciona melhor com o " + Nomes.VIGOR.toLowerCase()
					+ " do indomado baixo. Usar a Pena gasta o turno.");
			areas.add(new Area(x, y, w, bh, () -> enviar("captura", 0)));
		}
		botaoSimples(g, x, y + bh + 3, w, bh, "← Voltar", true, mx, my, () -> menu = "principal");
	}

	// ------------------------------------------------------------------ Mira anatômica: silhueta

	/** Mapa da silhueta (26×26): c = cabeça, a = asas, t = tronco, p = pernas. Igual aos sprites corpo_*.png. */
	private static final String[] MAPA_CORPO = {
			"..........................",
			"..........................",
			"................c.c.......",
			"...............ccccc......",
			"..............ccccccc.....",
			"..............cccccccc....",
			".............cccccccccc...",
			".............ccccccccc....",
			".............ccccccc......",
			"..tt.........tttcccc......",
			".ttt........ttttt.cc......",
			".tttt.....tttttttt........",
			"..tttt..ttttttttttt.......",
			"..ttttttaaaaaaatttt.......",
			"...tttttaaaaaaaattt.......",
			"...ttttaaaaaaaaaatt.......",
			"....tttaaaaaaaaaatt.......",
			"....ttttaaaaaaaatt........",
			".....tttttaaaaattt........",
			"......ttttttttttt.........",
			"........ttttttt...........",
			".........p...p............",
			".........p...p............",
			"........pp..pp............",
			".......ppp.ppp............",
			".........................." };
	/** Centro de cada região na silhueta (para o escudo da Guarda). */
	private static final int[][] CENTRO_REGIAO = { { 17, 5 }, { 12, 15 }, { 5, 12 }, { 11, 22 } };

	private static String cap(String s) {
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	private static int regiaoNoPixel(int px, int py) {
		if (py < 0 || py >= MAPA_CORPO.length || px < 0 || px >= MAPA_CORPO[py].length())
			return -1;
		return switch (MAPA_CORPO[py].charAt(px)) {
			case 'c' -> 0;
			case 'a' -> 1;
			case 't' -> 2;
			case 'p' -> 3;
			default -> -1;
		};
	}

	/** Cinza (0) → amarelo (49) → laranja (exposta, 50+) → vermelho (rompida). */
	private static int corPressao(int p, boolean rompida) {
		return corPressao(p, rompida, -1);
	}

	/** Tons de base levemente diferentes por região, para as partes do corpo se distinguirem mesmo sem pressão. */
	private static final int[] BASE_REGIAO = { 0xFFE6C9A0, 0xFFCDA67A, 0xFFB48A5E, 0xFFDDBE94 };

	private static int corPressao(int p, boolean rompida, int regiao) {
		if (rompida)
			return VERMELHO;
		if (p >= Regiao.EXPOSTA)
			return misturar(0xFFF28C38, 0xFFEA4F2A, (p - 50) / 50.0);
		return misturar(regiao >= 0 ? BASE_REGIAO[regiao] : 0xFFB89A78, 0xFFF2C14E, p / 50.0);
	}

	private static int misturar(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		final int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		final int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		final int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | (r << 16) | (gg << 8) | bb;
	}

	private static int clarear(int cor, double t) {
		return misturar(cor, 0xFFFFFFFF, t);
	}

	private static int[] pressoes(JsonObject lado) {
		final JsonArray a = lado.getAsJsonArray("pressao");
		final int[] v = new int[a.size()];
		for (int i = 0; i < v.length; i++)
			v[i] = a.get(i).getAsInt();
		return v;
	}

	/**
	 * Desenha a silhueta do galo com as 4 regiões coloridas pela pressão. {@code destaque} acende uma região;
	 * {@code protegida} pinta a região da Guarda de ciano com um escudo. Devolve a região sob o mouse (ou −1).
	 */
	private int corpo(GuiGraphics g, int x, int y, int esc, int[] pres, int rompida, int destaque, int protegida, int mx, int my,
			boolean interativo) {
		final int lado = 26 * esc;
		int sob = -1;
		if (interativo && mx >= x && mx < x + lado && my >= y && my < y + lado)
			sob = regiaoNoPixel((mx - x) / esc, (my - y) / esc);
		final long agora = System.currentTimeMillis();
		for (Regiao r : Regiao.values()) {
			final int i = r.ordinal();
			int cor = corPressao(pres[i], i == rompida, i);
			if (i == protegida)
				cor = DESTAQUE;
			if (i == destaque || i == sob)
				cor = clarear(cor, 0.35 + 0.15 * Math.sin(agora / 160.0));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + r.sprite),
					x, y, lado, lado, cor);
		}
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
				x, y, lado, lado, 0xFF1A0F08);
		if (protegida >= 0) {
			final int[] c = CENTRO_REGIAO[protegida];
			g.pose().pushMatrix();
			g.pose().translate(x + c[0] * esc - 4, y + c[1] * esc - 4);
			g.pose().scale(0.5f, 0.5f);
			g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
			g.pose().popMatrix();
		}
		return sob;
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
		final String volta = "← Golpes";
		final int vw = font.width(volta) + 8, vx = x + w - vw;
		final boolean sv = !aguardando() && aba == null && mx >= vx && mx < vx + vw && my >= y - 2 && my < y + 10;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sv ? PLACA_SOBRE : PLACA, vx, y - 2, vw, 12);
		g.drawString(font, volta, vx + 4, y, sv ? 0xFFFFF4C0 : SUAVE, true);
		areas.add(new Area(vx, y - 2, vw, 12, () -> menu = "golpes"));
		g.drawString(font, "Onde mirar?", x, y, LivroAntigo.TINTA_VERMELHA, false);
		final int tw0 = font.width("Onde mirar? ");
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
		g.drawString(font, r.nome, tx, cy, LivroAntigo.TINTA, false);
		cy += 11;
		final int corAcerto = r.precisao >= 1 ? LivroAntigo.TINTA_VERDE : r.precisao >= 0.88 ? 0xFF8A6A10 : 0xFF9A3A10;
		g.drawString(font, "Acerta " + Math.round(r.precisao * 100) + "%", tx, cy, corAcerto, false);
		cy += 10;
		g.drawString(font, LivroAntigo.caber(font, "Rompe: " + r.textoRupturaCurto(), tw), tx, cy, LivroAntigo.TINTA_VERMELHA, false);
		dica(g, mx, my, tx, cy - 1, tw, 10, "Se romper", r.textoRuptura() + " por 2 turnos.");
		cy += 11;
		g.fill(tx, cy, tx + tw, cy + 5, 0x30A0783C);
		g.renderOutline(tx, cy, tw, 5, 0xFFC8AC80);
		g.fill(tx + 1, cy + 1, tx + 1 + (int) ((tw - 2) * pres[i] / 100.0), cy + 4, cor);
		g.fill(tx + tw / 2, cy - 1, tx + tw / 2 + 1, cy + 6, LivroAntigo.TINTA_SUAVE);
		dica(g, mx, my, tx, cy - 1, tw, 7, "Pressão " + pres[i] + "/100", "Com 50 a região fica exposta (+15% de dano). Com 100 ela rompe.");
		cy += 8;
		final String situacao = i == rompida ? (adv.get("finalizador").getAsBoolean() ? cap(r.rompida()) + ": golpe final +25%" : cap(r.rompida()))
				: pres[i] >= Regiao.EXPOSTA ? cap(r.exposta()) + ": +15% de dano" : "Pressão " + pres[i] + "/100";
		if (cy + 8 <= y + h + 2)
			g.drawString(font, LivroAntigo.caber(font, situacao, tw), tx, cy, i == rompida ? LivroAntigo.TINTA_VERMELHA : pres[i] >= 50 ? 0xFF9A3A10 : LivroAntigo.SEPIA, false);
	}

	private void menuGuarda(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bw = (w - 3) / 2, bh = (h - 6) / 3;
		for (int i = -1; i <= Regiao.values().length; i++) {
			final int c = i + 1;
			final int bx = x + (c % 2) * (bw + 3), by = y + (c / 2) * (bh + 3);
			if (i == Regiao.values().length) {
				botaoSimples(g, bx, by, bw, bh, "← Voltar", true, mx, my, () -> menu = "principal");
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
			g.drawString(font, i < 0 ? "Neutra" : Regiao.values()[i].curto, bx + 20, by + (bh - 8) / 2, sel ? 0xFFFFF4C0 : TEXTO, true);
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
		g.drawString(font, "Proteger qual parte?", x, y, LivroAntigo.TINTA_VERMELHA, false);
		final JsonObject meu = estado.getAsJsonObject("meu");
		final int[] pres = pressoes(meu);
		final int mostrar = regiaoSobMouse != -1 ? regiaoSobMouse : guarda;
		corpo(g, x, y + 12, 2, pres, meu.get("rompida").getAsInt(), -1, mostrar, mx, my, false);
		final int tx = x + 58, tw = w - 58;
		int cy = y + 13;
		if (mostrar < 0) {
			g.drawString(font, "Guarda neutra", tx, cy, LivroAntigo.TINTA, false);
			cy += 11;
			g.drawString(font, "Sem risco.", tx, cy, LivroAntigo.TINTA_VERDE, false);
			cy += 10;
			g.drawString(font, LivroAntigo.caber(font, "Boa para começar.", tw), tx, cy, LivroAntigo.SEPIA, false);
			return;
		}
		final Regiao r = Regiao.values()[mostrar];
		g.drawString(font, "Proteger " + r.curto, tx, cy, LivroAntigo.TINTA, false);
		cy += 11;
		g.drawString(font, LivroAntigo.caber(font, "Mirou aqui: 65%", tw), tx, cy, LivroAntigo.TINTA_VERDE, false);
		cy += 10;
		g.drawString(font, LivroAntigo.caber(font, "Mirou em outra: 110%", tw), tx, cy, LivroAntigo.TINTA_VERMELHA, false);
		cy += 10;
		if (cy + 8 <= y + h + 2)
			g.drawString(font, LivroAntigo.caber(font, "Só nesta rodada.", tw), tx, cy, LivroAntigo.SEPIA, false);
		dica(g, mx, my, tx, y + 12, tw, cy - y, "Guarda", "Se ele mirar na parte protegida, você leva só 65% do dano. Se mirar em outra, leva 110%.");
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

	// ------------------------------------------------------------------ janela de Detalhes

	private void janelaDetalhes(GuiGraphics g, int mx, int my) {
		inicioAreasJanela = areas.size();
		g.fill(0, 0, width, height, 0xB0140A05);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, "Rinha");

		// fitas marcadoras: as três abas e fechar
		final String[][] abas = { { "meu", "Seu galeto" }, { "adv", "Adversário" }, { "ajuda", "Como jogar" }, { null, "Fechar ✕" } };
		final int[] cores = { LivroAntigo.FITA_VERDE, LivroAntigo.FITA_VERMELHA, 0xFF2A4E8A, 0xFF5A3A22 };
		int fx = lv.pd() - 6;
		for (int i = abas.length - 1; i >= 0; i--) {
			final int fw = font.width(abas[i][1]) + 12;
			fx -= fw;
			final boolean ativa = abas[i][0] != null && abas[i][0].equals(aba);
			final boolean s = mx >= fx && mx < fx + fw && my >= lv.y() + 2 && my < lv.y() + 22;
			LivroAntigo.fita(g, font, fx, lv.y() + 2, fw, ativa ? 17 : s ? 15 : 13, cores[i], abas[i][1], ativa || s);
			final String id = abas[i][0];
			areas.add(new Area(fx, lv.y() + 2, fw, 20, () -> aba = id));
			fx -= 4;
		}

		final int ex = lv.pe() + 8, ey = lv.py() + 7, ew = lv.meio() - lv.pe() - 16, eh = lv.ph() - 22;
		final int dx = lv.meio() + 8, dw = lv.pd() - lv.meio() - 16;
		switch (aba) {
			case "ajuda" -> {
				comoJogar(g, ex, ey, ew, eh, 0, mx, my);
				comoJogar(g, dx, ey, dw, eh, 5, mx, my);
			}
			case "adv" -> detalhesGaleto(g, estado.getAsJsonObject("adv"), false, ex, ey, ew, dx, dw, eh, mx, my);
			default -> detalhesGaleto(g, estado.getAsJsonObject("meu"), true, ex, ey, ew, dx, dw, eh, mx, my);
		}
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, "ajuda".equals(aba) ? "1" : "Galeto");
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, "ajuda".equals(aba) ? "2" : "Golpes");
	}

	/** Seu galeto ou o adversário como página dupla do livro: prancha e corpo à esquerda, atributos e golpes à direita. */
	private void detalhesGaleto(GuiGraphics g, JsonObject lado, boolean meu, int x, int y, int w, int dx, int dw, int h, int mx, int my) {
		final int tinta = LivroAntigo.TINTA, suave = LivroAntigo.TINTA_SUAVE, vermelha = LivroAntigo.TINTA_VERMELHA;
		// cabeçalho: nível e raridade, nome grande, elementos
		final String nv = "Nv " + lado.get("nivel").getAsInt();
		g.drawString(font, nv, x, y, vermelha, false);
		final String rar = Nomes.raridade(lado.get("raridade").getAsString());
		g.drawString(font, rar, x + w - font.width(rar), y, suave, false);
		final String nome = lado.get("nome").getAsString();
		final int esc = font.width(nome) * 2 <= w - 12 ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(esc, esc);
		g.drawString(font, nome, 0, 0, tinta, false);
		g.pose().popMatrix();
		final String sexo = lado.has("sexo") ? lado.get("sexo").getAsString() : "";
		g.drawString(font, sexo, x + font.width(nome) * esc + 4, y + 12 + 9 * esc - 9, "♂".equals(sexo) ? LivroAntigo.TINTA_AZUL : LivroAntigo.TINTA_ROSA, false);
		int cy = y + 12 + 9 * esc + 4;
		int ix = x;
		for (JsonElement el : lado.getAsJsonArray("elementos")) {
			final Elemento e = elemento(el.getAsString());
			if (e == null)
				continue;
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ix, cy - 2, 12, 12);
				ix += 14;
			}
			g.drawString(font, e.nome, ix, cy, LivroAntigo.tinta(e), false);
			ix += font.width(e.nome) + 8;
		}
		cy += 13;

		// rodapé da página: passiva e estado
		final int yPassiva = y + h - 10;
		final String passiva = "◆ " + lado.get("passiva").getAsString();
		g.drawString(font, LivroAntigo.caber(font, passiva, w), x, yPassiva, vermelha, false);
		dica(g, mx, my, x, yPassiva - 1, w, 10, passiva, lado.get("passivaDescricao").getAsString());
		final String est = Nomes.estado(lado.get("estado").getAsString());
		int baseQuadro = yPassiva - 4;
		if (!est.isEmpty()) {
			g.drawString(font, "Estado: " + est, x, yPassiva - 11, 0xFF9A3A10, false);
			dica(g, mx, my, x, yPassiva - 12, w, 10, est, lado.get("estadoDescricao").getAsString());
			baseQuadro -= 11;
		}

		// prancha com o modelo (metade esquerda) e o corpo com a pressão de cada parte (metade direita)
		final int pw = w - 60;
		LivroAntigo.prancha(g, x, cy, pw, baseQuadro - cy, suave);
		modelo(g, lado.get("especie").getAsString(), x + 3, cy + 3, x + pw - 3, baseQuadro - 3, x + pw / 2, (cy + baseQuadro) / 2, 0.92f);
		final int cx0 = x + pw + 4;
		g.drawString(font, "Corpo", cx0, cy, vermelha, false);
		final int[] pres = pressoes(lado);
		final int sob = corpo(g, cx0, cy + 11, 2, pres, lado.get("rompida").getAsInt(), -1, -1, mx, my, true);
		if (sob >= 0) {
			final Regiao r = Regiao.values()[sob];
			dica(g, mx, my, cx0, cy + 11, 52, 52, r.nome + " · pressão " + pres[sob] + "/100",
					sob == lado.get("rompida").getAsInt() ? cap(r.rompida()) + ": " + r.textoRuptura() + "." : "Com 50 fica exposta (+15% de dano); com 100 rompe: " + r.textoRupturaCurto() + ".");
		}

		// página da direita
		int ry = y;
		if (meu) {
			g.drawString(font, "Atributos", dx, ry, vermelha, false);
			ry += 11;
			final JsonArray atrs = lado.getAsJsonArray("atributos");
			for (int i = 0; i < atrs.size(); i++) {
				final JsonObject a = atrs.get(i).getAsJsonObject();
				final int valor = a.get("valor").getAsInt();
				g.drawString(font, a.get("sigla").getAsString(), dx, ry, tinta, false);
				final String v = String.valueOf(valor);
				g.drawString(font, v, dx + 44 - font.width(v), ry, tinta, false);
				final int bx = dx + 48, bw = dw - 48;
				g.fill(bx, ry + 2, bx + bw, ry + 6, 0x30A0783C);
				g.renderOutline(bx, ry + 2, bw, 4, 0xFFC8AC80);
				g.fill(bx + 1, ry + 3, bx + 1 + (int) ((bw - 2) * Math.min(1, valor / 150.0)), ry + 5, i == 0 ? LivroAntigo.TINTA_VERDE : 0xFFA0521A);
				ry += 10;
			}
			ry += 4;
			g.drawString(font, "Golpes", dx, ry, vermelha, false);
			ry += 11;
			listaGolpes(g, estado.getAsJsonArray("golpes"), -1, dx, ry, dw, y + h, mx, my);
		} else {
			final JsonArray vistos = lado.has("golpesVistos") ? lado.getAsJsonArray("golpesVistos") : new JsonArray();
			final int total = lado.has("totalGolpes") ? lado.get("totalGolpes").getAsInt() : 5;
			g.drawString(font, "Golpes vistos", dx, ry, vermelha, false);
			final String cont = vistos.size() + "/" + total;
			g.drawString(font, cont, dx + dw - font.width(cont), ry, suave, false);
			ry += 11;
			ry = listaGolpes(g, vistos, total, dx, ry, dw, y + h, mx, my) + 6;
			for (FormattedCharSequence l : font.split(Component.literal("Os atributos só aparecem depois da captura."), dw)) {
				g.drawString(font, l, dx, ry, LivroAntigo.SEPIA, false);
				ry += 10;
			}
		}
	}

	/**
	 * Golpes escritos a tinta, um por linha: filete na cor do elemento, nome e fôlego. Com {@code total} maior que a
	 * lista, completa com "????". Detalhe ao passar o mouse. Devolve o y logo abaixo.
	 */
	private int listaGolpes(GuiGraphics g, JsonArray golpes, int total, int x, int y, int w, int limite, int mx, int my) {
		final int n = Math.max(golpes.size(), total), lh = 12;
		for (int i = 0; i < n && y + 10 <= limite; i++, y += lh) {
			final boolean s = mx >= x && mx < x + w && my >= y - 1 && my < y + lh - 1;
			if (i >= golpes.size()) {
				g.fill(x, y, x + 2, y + 8, LivroAntigo.SEPIA_CLARA);
				g.drawString(font, "????", x + 6, y, LivroAntigo.SEPIA, false);
				dica(g, mx, my, x, y - 1, w, lh, "Golpe desconhecido", "Ele ainda não usou este golpe nesta Rinha.");
				continue;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final Elemento e = elemento(gp.get("elemento").getAsString());
			final int cor = e == null ? LivroAntigo.TINTA_SUAVE : LivroAntigo.tinta(e);
			if (s)
				g.fill(x - 2, y - 1, x + w + 2, y + 9, 0x30A0783C);
			g.fill(x, y, x + 2, y + 8, cor);
			final String en = gp.get("energia").getAsInt() > 0 ? gp.get("energia").getAsInt() + " " + Nomes.SIGLA_FOLEGO : "—";
			g.drawString(font, en, x + w - font.width(en), y, LivroAntigo.TINTA_SUAVE, false);
			g.drawString(font, LivroAntigo.caber(font, gp.get("nome").getAsString(), w - 10 - font.width(en)), x + 6, y, cor, false);
			dica(g, mx, my, x, y - 1, w, lh, gp.get("nome").getAsString(),
					(e == null ? "Sem elemento" : e.nome) + " · " + categoria(gp.get("categoria").getAsString())
							+ (gp.get("poder").getAsInt() > 0 ? " · poder " + gp.get("poder").getAsInt() : "") + " · " + en,
					gp.get("descricao").getAsString());
		}
		return y;
	}

	private static final Object[][] DICAS_RINHA = {
			{ "rinha/garras", "Atacar", "Escolha um golpe", "Toque em RINHA (tecla 1). Passe o mouse num golpe para ler o que ele faz. Golpes fortes gastam mais fôlego." },
			{ "corpo", "Mirar", "Tronco nunca erra", "Depois do golpe, escolha Cabeça, Asas, Tronco ou Pernas. Golpes na mesma parte enchem a pressão: com 50 ela fica exposta (+15% de dano), com 100 rompe e o rival perde força." },
			{ new ItemStack(Items.SHIELD), "Proteger", "Adivinhe a mira", "Escolha em segredo uma parte para proteger. Se ele mirar nela, você leva só 65% do dano. Se mirar em outra, 110%. Na dúvida, deixe neutra." },
			{ new ItemStack(Items.WHEAT), Nomes.FOLEGO, "+20 por rodada", "Todo galeto começa com 100 de fôlego. Ele volta +20 a cada rodada, até 100." },
			{ new ItemStack(Items.FEATHER), "Concentrar", "+35 de fôlego", "Concentração não gasta nada, dá +35 de fôlego e cria a Pena de Ritmo: +12% de dano no próximo ataque (ou +15 de fôlego na guarda)." },
			{ new ItemStack(Items.BLAZE_POWDER), "Elementos", "Veja a roda no Galetário", "Cada elemento vence dois e teme dois (tecla H, aba Começo). Com vantagem, um golpe forte decide a Rinha; em desvantagem, troque." },
			{ new ItemStack(Items.SPIDER_EYE), "Estados", "Chamusca, veneno...", "Chamusca, Envenenamento e Afogamento atrapalham por várias rodadas. A Concentração pode curar." },
			{ "rinha/galo", "Trocar", "Gasta o turno", "Toque em GALETOS (tecla 2). Trocar gasta o turno; quem entra começa com 100 de fôlego." },
			{ new ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), "Capturar", "Melhor com Vigor baixo", "Toque em ITENS (tecla 3) e use a Pena de Captura. A chance aumenta quando o Vigor do indomado está baixo." },
			{ "rinha/fugir", "Fugir", "Sempre funciona", "Toque em FUGIR (tecla 4). Contra galetos indomados, a fuga sempre funciona." } };

	/** Como jogar: 5 dicas por página, cada uma com ícone, título e uma frase; o resto ao passar o mouse. */
	private void comoJogar(GuiGraphics g, int x, int y, int w, int h, int inicio, int mx, int my) {
		final int lh = Math.min(34, h / 5);
		for (int k = 0; k < 5 && inicio + k < DICAS_RINHA.length; k++) {
			final Object[] q = DICAS_RINHA[inicio + k];
			final int qy = y + k * lh;
			final boolean s = mx >= x && mx < x + w && my >= qy && my < qy + lh - 2;
			if (s)
				g.fill(x - 3, qy - 2, x + w + 3, qy + lh - 3, 0x30A0783C);
			icone(g, q[0], x, qy + 2, 16);
			g.drawString(font, (String) q[1], x + 22, qy + 1, LivroAntigo.TINTA_VERMELHA, false);
			g.drawString(font, LivroAntigo.caber(font, (String) q[2], w - 22), x + 22, qy + 12, LivroAntigo.TINTA, false);
			if (k < 4)
				g.fill(x + 22, qy + lh - 4, x + w, qy + lh - 3, 0x40A0783C);
			if (s)
				dica(g, mx, my, x, qy, w, lh - 2, (String) q[1], (String) q[3]);
		}
	}

	/** Desenha um ícone: nome de sprite ("rinha/garras"), "corpo" (silhueta do galo) ou um item. */
	private void icone(GuiGraphics g, Object ic, int x, int y, int tam) {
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

	private void textoCentro(GuiGraphics g, String s, float cx, float y, int cor, float esc, boolean sombra) {
		g.pose().pushMatrix();
		g.pose().translate(cx - font.width(s) * esc / 2f, y);
		g.pose().scale(esc, esc);
		g.drawString(font, s, 0, 0, cor, sombra);
		g.pose().popMatrix();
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
		try {
			java.nio.file.Files.writeString(arquivoBoasVindas(), "visto");
		} catch (java.io.IOException | RuntimeException e) {
			// sem problema: só mostraria de novo na próxima Rinha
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
		g.drawString(font, "Bem-vindo à Rinha!", x + 32, y + 12, 0xFFFFF0D8, true);
		// três passos em quadros
		final Object[][] passos = { { "rinha/garras", "1 · Golpe", "Toque RINHA", VERMELHO },
				{ "corpo", "2 · Mira", "Tronco não erra", DESTAQUE }, { "rinha/galo", "3 · Vença!", "Derrube o rival", VERDE } };
		final int esp = 6, qw = (w - 20 - 2 * esp) / 3, qh = 62;
		for (int i = 0; i < passos.length; i++) {
			final Object[] p = passos[i];
			ladrilho(g, x + 10 + i * (qw + esp), y + 32, qw, qh, p[0], (String) p[1], (String) p[2], (Integer) p[3], mx, my);
		}
		g.drawString(font, "Ajuda: tecla D", x + 10, y + h - 17, SUAVE, true);
		final String ok = "Vamos lá!";
		final int bw = font.width(ok) + 20, bx = x + w - bw - 10, by = y + h - 22;
		final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + 16;
		caixa(g, bx, by, bw, 16, s ? 0xFFFFD36B : DESTAQUE);
		g.drawString(font, ok, bx + (bw - font.width(ok)) / 2, by + 4, 0xFF2B1B13, false);
		areas.add(new Area(bx, by, bw, 16, this::fecharBoasVindas));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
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

	@Override
	public boolean keyPressed(KeyEvent evento) {
		final int k = evento.key();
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
		if (k >= 49 && k <= 54) { // 1..6
			final int n = k - 49;
			switch (menu) {
				case "principal" -> {
					switch (n) {
						case 0 -> menu = "golpes";
						case 1 -> menu = "galetos";
						case 2 -> menu = "itens";
						case 3 -> enviar("fugir", 0);
						default -> {
						}
					}
				}
				case "golpes" -> {
					final JsonArray gs = estado.getAsJsonArray("golpes");
					if (n < gs.size() && gs.get(n).getAsJsonObject().get("pode").getAsBoolean()) {
						final JsonObject gp = gs.get(n).getAsJsonObject();
						if (gp.get("poder").getAsInt() > 0 && !"suporte".equals(gp.get("categoria").getAsString())
								&& !"cura".equals(gp.get("categoria").getAsString())) {
							golpeEscolhido = n;
							menu = "mira";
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
				case "galetos" -> enviar("troca", n);
				default -> {
				}
			}
			return true;
		}
		return super.keyPressed(evento);
	}
}
