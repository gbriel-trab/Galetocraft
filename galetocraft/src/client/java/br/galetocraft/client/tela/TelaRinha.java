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
	private int colX, colW, yAdv, hAdv = 44, yMeu, hMeu = 54;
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

	private static void cartao(GuiGraphics g, int x, int y, int w, int h, int fundo, int borda) {
		caixa(g, x + 1, y + 2, w, h, SOMBRA);
		caixa(g, x, y, w, h, fundo);
		g.fill(x + 2, y + 1, x + w - 2, y + 2, BRILHO);
		g.fill(x + 1, y + 2, x + w - 1, y + 3, 0x14FFE8C8);
		contorno(g, x, y, w, h, borda);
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

	/** Etiqueta arredondada com texto pequeno. Devolve a largura usada. */
	private int etiqueta(GuiGraphics g, String s, int x, int y, int corTexto, int corFundo) {
		final int w = larguraTexto(s, 0.7f) + 6;
		caixa(g, x, y, w, 8, corFundo);
		texto(g, s, x + 3, y + 1.5f, corTexto, 0.7f);
		return w;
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
		colW = Math.min(196, (int) (width * 0.46));
		colX = width - colW - 6;
		yAdv = 13;
		yMeu = yAdv + hAdv + 14;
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
		final int w = colW, h = adversario ? hAdv : hMeu, ret = 38;
		int x = colX;
		final int y = adversario ? yAdv : yMeu;
		final long agora = System.currentTimeMillis();
		if (agora < (adversario ? tremerAdvAte : tremerMeuAte))
			x += (int) (Math.sin(agora / 18.0) * 2);

		final String titulo = adversario ? "ADVERSÁRIO" : "SEU GALETO";
		final int tl = larguraTexto(titulo, 0.7f) + 8;
		final int tX = adversario ? x + w - tl - 6 : x + 6;
		caixa(g, tX, y - 11, tl, 10, adversario ? 0xE09A1F1A : 0xE07A5410);
		texto(g, titulo, tX + 4, y - 8.5f, adversario ? 0xFFFFE0D0 : 0xFFFFF0C0, 0.7f);
		cartao(g, x, y, w, h, PAINEL, BORDA);

		// retrato com anel na cor do elemento
		final JsonArray els = lado.getAsJsonArray("elementos");
		final Elemento e0 = els.isEmpty() ? null : elemento(els.get(0).getAsString());
		final int corEl = e0 == null ? DESTAQUE : 0xFF000000 | e0.cor;
		final int rx = adversario ? x + w - ret - 4 : x + 4, ry = y + (h - ret) / 2;
		caixa(g, rx, ry, ret, ret, 0xFF1E130C);
		contorno(g, rx, ry, ret, ret, corEl);
		// retrato 3D (o dono preferiu o modelo ao ícone 2D nos cartões da Rinha, 21/11)
		retrato(g, lado.get("especie").getAsString(), rx + 2, ry + 2, rx + ret - 2, ry + ret - 2,
				adversario ? -400 : width + 400, ry + 10);

		final int tx = adversario ? x + 6 : x + ret + 9;
		final int tw = w - ret - 15;
		int cy = y + 4;

		// nome, sexo e nível
		final String nome = lado.get("nome").getAsString();
		g.drawString(font, nome, tx, cy, TEXTO, true);
		final String sexo = lado.has("sexo") ? lado.get("sexo").getAsString() : "";
		g.drawString(font, sexo, tx + font.width(nome) + 3, cy, "♂".equals(sexo) ? 0xFF6EC8FF : 0xFFFF8AD8, false);
		final String nv = "Nv " + lado.get("nivel").getAsInt();
		final int nvL = larguraTexto(nv, 0.75f) + 6;
		caixa(g, tx + tw - nvL, cy - 1, nvL, 10, 0x40FFEBCC);
		texto(g, nv, tx + tw - nvL + 3, cy + 1, TEXTO, 0.75f);
		cy += 12;

		// etiquetas: elementos, passiva, estado e efeitos
		int ex = tx;
		for (JsonElement el : els) {
			final Elemento e = elemento(el.getAsString());
			if (e != null)
				ex += etiqueta(g, e.nome, ex, cy, 0xFF000000 | e.cor, comAlfa(e.cor, 0x38)) + 2;
		}
		final String passiva = lado.get("passiva").getAsString();
		if (!passiva.isEmpty()) {
			final int pw = etiqueta(g, "◆ Passiva", ex, cy, 0xFFFFE08A, 0x30FFD54A);
			dica(g, mx, my, ex, cy, pw, 8, "◆ " + passiva, lado.get("passivaDescricao").getAsString());
			ex += pw + 2;
		}
		final String est = Nomes.estado(lado.get("estado").getAsString());
		if (!est.isEmpty()) {
			final int sw = etiqueta(g, est, ex, cy, 0xFFFFB089, 0x45E8413A);
			dica(g, mx, my, ex, cy, sw, 8, est, lado.get("estadoDescricao").getAsString());
			ex += sw + 2;
		}
		final JsonArray pr = lado.getAsJsonArray("pressao");
		final int rompida = lado.get("rompida").getAsInt();
		for (int i = 0; i < pr.size(); i++) {
			final Regiao r = Regiao.values()[i];
			final boolean rompeu = i == rompida, exposta = pr.get(i).getAsInt() >= Regiao.EXPOSTA;
			if (!rompeu && !exposta)
				continue;
			final String t = r.curto + " " + (rompeu ? r.rompida() : r.exposta());
			if (ex + larguraTexto(t, 0.7f) + 6 > tx + tw)
				break;
			final int aw = etiqueta(g, t, ex, cy, rompeu ? 0xFFFFC2C2 : 0xFFFFD2A8, rompeu ? 0x60E8413A : 0x45F28C38);
			dica(g, mx, my, ex, cy, aw, 8, r.nome + " " + (rompeu ? r.rompida() : r.exposta()),
					rompeu ? r.textoRuptura() + " por " + lado.get("rupturaRestante").getAsInt() + " oportunidade(s)."
							+ (lado.get("finalizador").getAsBoolean() ? " O próximo golpe aqui dá +25% (golpe final)." : "")
							: "Pressão " + pr.get(i).getAsInt() + "/100. Golpes aqui causam +15% de dano. Com 100, rompe: " + r.textoRuptura() + ".");
			ex += aw + 2;
		}
		for (JsonElement ef : lado.getAsJsonArray("efeitos")) {
			final String t = ef.getAsString();
			if (ex + larguraTexto(t, 0.7f) + 6 > tx + tw) {
				final int mw = etiqueta(g, "+", ex, cy, 0xFFFFE6A8, 0x40FFC23D);
				dica(g, mx, my, ex, cy, mw, 8, "Efeitos ativos", t);
				break;
			}
			ex += etiqueta(g, t, ex, cy, 0xFFFFE6A8, 0x40FFC23D) + 2;
		}
		cy += 11;

		// Vigor (HP do banco)
		final int hpMax = Math.max(1, lado.get("hpMax").getAsInt()), hp = lado.get("hp").getAsInt();
		final double visto = adversario ? hpAdvVisto : hpMeuVisto, rastro = adversario ? rastroAdv : rastroMeu;
		texto(g, Nomes.VIGOR, tx, cy, SUAVE, 0.7f);
		final String hpTxt = adversario ? Math.round(100.0 * hp / hpMax) + "%" : hp + " / " + hpMax;
		texto(g, hpTxt, tx + tw - larguraTexto(hpTxt, 0.7f), cy, TEXTO, 0.7f);
		cy += 7;
		caixa(g, tx, cy, tw, 5, 0xFF1A100A);
		g.fill(tx + 1, cy + 1, tx + 1 + (int) ((tw - 2) * Math.max(0, rastro) / hpMax), cy + 4, 0xFFF5E6C8);
		final int fill = (int) ((tw - 2) * Math.max(0, visto) / hpMax);
		g.fill(tx + 1, cy + 1, tx + 1 + fill, cy + 4, corHp(visto / hpMax));
		g.fill(tx + 1, cy + 1, tx + 1 + fill, cy + 2, 0x40FFEBCC);
		cy += 7;

		if (!adversario) {
			// fôlego (energia do banco)
			final int en = lado.get("energia").getAsInt();
			texto(g, Nomes.SIGLA_FOLEGO, tx, cy, SUAVE, 0.7f);
			final String enTxt = en + " / 100";
			texto(g, enTxt, tx + tw - larguraTexto(enTxt, 0.7f), cy, TEXTO, 0.7f);
			final int rotulo = Math.max(12, larguraTexto(Nomes.SIGLA_FOLEGO, 0.7f) + 3);
			final int bx = tx + rotulo, bw = tw - rotulo - larguraTexto(enTxt, 0.7f) - 4;
			caixa(g, bx, cy + 1, bw, 4, 0xFF1A100A);
			g.fill(bx + 1, cy + 2, bx + 1 + (int) ((bw - 2) * enVisto / 100.0), cy + 4, ENERGIA);
			dica(g, mx, my, tx, cy - 1, tw, 7, Nomes.FOLEGO, "Cada golpe gasta fôlego. Ele volta +20 a cada rodada; a Concentração dá +35.");
			cy += 8;
			// XP
			final double xp = lado.get("xpFracao").getAsDouble();
			g.fill(tx, cy, tx + tw, cy + 2, 0xFF1A100A);
			g.fill(tx, cy, tx + (int) (tw * Math.max(0, Math.min(1, xp))), cy + 2, ROXO);
			dica(g, mx, my, tx, cy - 1, tw, 4, "Experiência", "Vencer Rinhas dá XP para os galetos que entraram em campo.");
		}

		// equipe: ícone oficial de cada galeto (sem ícone, bolinha na cor do elemento)
		final int n = Math.max(3, equipe.size());
		for (int i = 0; i < n; i++) {
			final int ix = x - 15, iy = y + 2 + i * 14;
			caixa(g, ix, iy, 12, 12, 0xC02B1B13);
			if (i >= equipe.size())
				continue;
			final JsonObject m = equipe.get(i).getAsJsonObject();
			if (!icone(g, m.get("especie").getAsString(), ix, iy, 12)) {
				final JsonArray elsM = m.has("elementos") ? m.getAsJsonArray("elementos") : null;
				final Elemento eM = elsM == null || elsM.isEmpty() ? null : elemento(elsM.get(0).getAsString());
				caixa(g, ix + 3, iy + 3, 6, 6, eM == null ? DESTAQUE : 0xFF000000 | eM.cor);
			}
			if (m.get("hp").getAsInt() <= 0) {
				caixa(g, ix, iy, 12, 12, 0xB0000000);
				texto(g, "✕", ix + 3, iy + 2, VERMELHO, 1f);
			}
			if (m.get("ativo").getAsBoolean())
				contorno(g, ix, iy, 12, 12, DESTAQUE);
			if (!adversario && m.has("nome"))
				dica(g, mx, my, ix, iy, 12, 12, m.get("nome").getAsString() + " · Nv " + m.get("nivel").getAsInt(),
						"HP " + m.get("hp").getAsInt() + " / " + m.get("hpMax").getAsInt());
		}
	}

	// ------------------------------------------------------------------ painel de baixo

	private void painelInferior(GuiGraphics g, int mx, int my) {
		final boolean anatomia = "mira".equals(menu) || "guarda".equals(menu);
		final int x = colX, w = colW;
		final int livre = height - (yMeu + hMeu) - 10;
		final int h = anatomia ? Math.max(livre, 128) : Math.max(livre, 100);
		final int y = height - 6 - h;
		cartao(g, x, y, w, h, PAINEL, BORDA);
		final int menuH = 48, rodape = anatomia ? 0 : 14;
		final int ix = x + 6, iw = w - 12;
		final int infoH = h - menuH - rodape - 14;
		final int my0 = y + 6 + infoH + 3;

		// área de informação: detalhes do golpe sob o mouse, mira, guarda ou as mensagens
		if (golpeSobMouse < 0 && golpeForcado >= 0 && "golpes".equals(menu))
			golpeSobMouse = golpeForcado;
		switch (menu) {
			case "golpes" -> menuGolpes(g, x + 5, my0, w - 10, menuH, mx, my);
			case "galetos" -> menuGaletos(g, x + 5, my0, w - 10, menuH, mx, my);
			case "itens" -> menuItens(g, x + 5, my0, w - 10, menuH, mx, my);
			case "mira" -> menuMira(g, x + 5, my0, w - 10, menuH, mx, my);
			case "guarda" -> menuGuarda(g, x + 5, my0, w - 10, menuH, mx, my);
			default -> menuPrincipal(g, x + 5, my0, w - 10, menuH, mx, my);
		}
		if (aguardando() && aba == null)
			caixa(g, x + 4, my0 - 1, w - 8, menuH + 2, 0x70000000);
		g.fill(ix, my0 - 3, ix + iw, my0 - 2, BORDA);
		if ("mira".equals(menu))
			infoMira(g, ix, y + 6, iw, infoH, mx, my);
		else if ("guarda".equals(menu))
			infoGuarda(g, ix, y + 6, iw, infoH, mx, my);
		else if (golpeSobMouse >= 0 && golpeSobMouse < estado.getAsJsonArray("golpes").size())
			infoGolpe(g, ix, y + 6, iw, infoH, estado.getAsJsonArray("golpes").get(golpeSobMouse).getAsJsonObject());
		else
			mensagens(g, ix, y + 6, iw, infoH);
		if (anatomia)
			return;

		// rodapé: Guarda, Pena de Ritmo e Detalhes
		final int fy = y + h - 12;
		int fx = ix;
		final String txtGuarda = "Guarda: " + (guarda < 0 ? "neutra" : Regiao.values()[guarda].curto);
		final int gw = larguraTexto(txtGuarda, 0.7f) + 13;
		final boolean podeGuarda = !aguardando() && aba == null;
		final boolean sobreG = podeGuarda && mx >= fx - 2 && mx < fx + gw && my >= fy - 3 && my < fy + 9;
		caixa(g, fx - 2, fy - 3, gw + 2, 12, sobreG ? 0x35FFEBCC : guarda >= 0 ? 0x35FFC23D : 0x18FFEBCC);
		g.pose().pushMatrix();
		g.pose().translate(fx - 1, fy - 1);
		g.pose().scale(0.6f, 0.6f);
		g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
		g.pose().popMatrix();
		texto(g, txtGuarda, fx + 9, fy + 1.5f, guarda >= 0 ? DESTAQUE : TEXTO, 0.7f);
		if (podeGuarda)
			areas.add(new Area(fx - 2, fy - 3, gw + 2, 12, () -> menu = "guarda"));
		dica(g, mx, my, fx - 2, fy - 3, gw + 2, 12, "Guarda", "Clique para proteger, em segredo, uma parte do corpo nesta rodada.");
		fx += gw + 3;

		final int pena = estado.get("penaRitmo").getAsInt();
		g.pose().pushMatrix();
		g.pose().translate(fx - 1, fy - 1);
		g.pose().scale(0.6f, 0.6f);
		g.renderItem(new ItemStack(Items.FEATHER), 0, 0);
		g.pose().popMatrix();
		final boolean podeUsar = pena > 0 && !aguardando() && aba == null;
		final String txtPena = penaModo == 1 ? "Pena: ataque" : penaModo == 2 ? "Pena: guarda" : "Pena " + pena + "/1";
		final int pw = larguraTexto(txtPena, 0.7f) + 10;
		if (podeUsar) {
			final boolean sobreP = mx >= fx - 2 && mx < fx + pw && my >= fy - 3 && my < fy + 9;
			caixa(g, fx - 2, fy - 3, pw + 3, 12, penaModo > 0 ? 0x60FFC23D : sobreP ? 0x30FFEBCC : 0x18FFEBCC);
			areas.add(new Area(fx - 2, fy - 3, pw + 3, 12, () -> penaModo = (penaModo + 1) % 3));
		}
		texto(g, txtPena, fx + 9, fy + 1.5f, penaModo > 0 ? DESTAQUE : pena > 0 ? 0xFFFFE08A : SUAVE, 0.7f);
		dica(g, mx, my, fx - 2, fy - 3, pw + 3, 12, "Pena de Ritmo",
				"Vem da Concentração e vale 2 turnos. Clique para usar: no ataque, +12% de dano; na guarda, +15 de fôlego se acertar.");

		// Detalhes
		final String det = "ⓘ Ajuda";
		final int dw = larguraTexto(det, 0.75f) + 8, dx = ix + iw - dw;
		final boolean sobreDet = mx >= dx && mx < dx + dw && my >= fy - 3 && my < fy + 9;
		caixa(g, dx, fy - 3, dw, 12, sobreDet ? 0x55FFC23D : 0x30FFC23D);
		texto(g, det, dx + 4, fy, DESTAQUE, 0.75f);
		areas.add(new Area(dx, fy - 3, dw, 12, () -> aba = "meu"));
		dica(g, mx, my, dx, fy - 3, dw, 12, "Detalhes (tecla D)", "Seu galeto, o adversário e como jogar.");
	}

	private void mensagens(GuiGraphics g, int x, int y, int w, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x, y - 2, 9, 9);
		texto(g, "TURNO " + estado.get("turno").getAsInt(), x + 11, y, DESTAQUE, 0.7f);
		final float esc = 0.85f;
		final int linhaA = 8, larg = (int) (w / esc);
		final JsonArray log = estado.getAsJsonArray("log");
		final List<String> todas = new ArrayList<>();
		for (JsonElement l : log)
			todas.add(l.getAsString());
		final boolean reproduzindo = estado.get("reproduzindo").getAsBoolean();
		final boolean comDica = !reproduzindo && h >= 44;
		final int maxLinhas = (h - 9 - (comDica ? 9 : 0)) / linhaA;
		// mensagem atual aparecendo aos poucos; a anterior, apagada, acima (se couber)
		final long passou = System.currentTimeMillis() - inicioMensagem;
		final int letras = (int) Math.min(mensagemAtual.length(), passou / 18);
		final List<FormattedCharSequence> atual = font.split(Component.literal(mensagemAtual), larg);
		final List<FormattedCharSequence> anterior = todas.size() >= 2 ? font.split(Component.literal(todas.get(todas.size() - 2)), larg)
				: List.of();
		final List<FormattedCharSequence> visiveis = font.split(Component.literal(mensagemAtual.substring(0, letras)), larg);
		int yl = y + 9;
		if (atual.size() + anterior.size() <= maxLinhas)
			for (FormattedCharSequence l : anterior) {
				linha(g, l, x, yl, APAGADO, esc);
				yl += linhaA;
			}
		for (int i = 0; i < Math.min(visiveis.size(), maxLinhas); i++) {
			linha(g, visiveis.get(i), x, yl, TEXTO, esc);
			yl += linhaA;
		}
		final float yDica = y + h - 7;
		if (!comDica && !reproduzindo)
			return;
		if (reproduzindo) {
			if ((System.currentTimeMillis() / 300) % 2 == 0)
				texto(g, "▶▶ clique para acelerar", x + w - larguraTexto("▶▶ clique para acelerar", 0.6f), yDica, SUAVE, 0.6f);
		} else if (estado.get("trocaObrigatoria").getAsBoolean()) {
			texto(g, "Escolha quem entra na Rinha.", x, yDica, AMARELO, 0.7f);
		} else if ("principal".equals(menu)) {
			texto(g, estado.get("turno").getAsInt() == 1 ? "Dica: escolha RINHA para atacar." : "O que o seu galeto vai fazer?",
					x, yDica, SUAVE, 0.7f);
		} else if ("golpes".equals(menu)) {
			texto(g, "Passe o mouse num golpe para ler o que ele faz.", x, yDica, SUAVE, 0.7f);
		}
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
		g.drawString(font, gp.get("nome").getAsString(), x, y, e == null ? TEXTO : 0xFF000000 | e.cor, true);
		int ex = x;
		final int cy = y + 11;
		ex += etiqueta(g, e == null ? "Sem elemento" : e.nome, ex, cy, e == null ? SUAVE : 0xFF000000 | e.cor,
				e == null ? 0x20FFEBCC : comAlfa(e.cor, 0x38)) + 2;
		ex += etiqueta(g, categoria(gp.get("categoria").getAsString()), ex, cy, TEXTO, 0x28FFEBCC) + 2;
		if (gp.get("poder").getAsInt() > 0)
			ex += etiqueta(g, "Poder " + gp.get("poder").getAsInt(), ex, cy, 0xFFFFC9A0, 0x30E8413A) + 2;
		ex += etiqueta(g, gp.get("energia").getAsInt() + " " + Nomes.SIGLA_FOLEGO, ex, cy, gp.get("pode").getAsBoolean() ? ENERGIA : VERMELHO, 0x30FF9F2E) + 2;
		if (gp.get("chanceEstado").getAsDouble() > 0)
			etiqueta(g, Math.round(gp.get("chanceEstado").getAsDouble() * 100) + "% " + Nomes.estado(gp.get("estado").getAsString()), ex, cy,
					0xFFFFB089, 0x40E8413A);
		// descrição curta: no máximo 2 linhas
		int yl = cy + 12;
		int n = 0;
		for (FormattedCharSequence l : font.split(Component.literal(gp.get("descricao").getAsString()), (int) (w / 0.8f))) {
			if (n++ >= 2 || yl + 7 > y + h)
				break;
			linha(g, l, x, yl, 0xFFF2E2C8, 0.8f);
			yl += 8;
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

	/** Botão grande do menu principal: faixa colorida, ícone, nome, explicação e atalho. */
	private void botaoAcao(GuiGraphics g, int x, int y, int w, int h, String rotulo, String sub, String icone, int cor,
			int atalho, int mx, int my, Runnable acao) {
		final boolean s = sobre(mx, my, x, y, w, h);
		caixa(g, x, y, w, h, s ? PAINEL_SOBRE : PAINEL_2);
		contorno(g, x, y, w, h, s ? cor : 0x30FFEBCC);
		g.fill(x + 1, y + 3, x + 3, y + h - 3, cor);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + icone),
				x + 6, y + (h - 16) / 2, 16, 16);
		g.drawString(font, rotulo, x + 26, y + h / 2 - 8, TEXTO, true);
		texto(g, sub, x + 26, y + h / 2 + 2, SUAVE, 0.65f);
		final String k = String.valueOf(atalho);
		caixa(g, x + w - 10, y + 3, 7, 8, 0x30FFEBCC);
		texto(g, k, x + w - 8, y + 4.5f, SUAVE, 0.65f);
		areas.add(new Area(x, y, w, h, acao));
	}

	private void botaoSimples(GuiGraphics g, int x, int y, int w, int h, String rotulo, boolean ativo, int mx, int my,
			Runnable acao) {
		final boolean s = ativo && sobre(mx, my, x, y, w, h);
		caixa(g, x, y, w, h, s ? PAINEL_SOBRE : PAINEL_2);
		contorno(g, x, y, w, h, s ? DESTAQUE : 0x30FFEBCC);
		g.drawCenteredString(font, rotulo, x + w / 2, y + (h - 8) / 2, ativo ? SUAVE : APAGADO);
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
			caixa(g, bx, by, bw, bh, clicavel ? PAINEL_SOBRE : PAINEL_2);
			contorno(g, bx, by, bw, bh, clicavel ? cor : 0x30FFEBCC);
			g.fill(bx + 1, by + 2, bx + 3, by + bh - 2, pode ? cor : APAGADO);
			String nome = gp.get("nome").getAsString();
			final String en = gp.get("energia").getAsInt() + " " + Nomes.SIGLA_FOLEGO;
			final int enL = larguraTexto(en, 0.65f) + 4;
			final float escNome = 0.8f;
			while (larguraTexto(nome, escNome) > bw - 10 - enL && nome.length() > 4)
				nome = nome.substring(0, nome.length() - 2) + "…";
			texto(g, nome, bx + 6, by + (bh - 7) / 2f, pode ? TEXTO : APAGADO, escNome);
			caixa(g, bx + bw - enL - 2, by + (bh - 8) / 2, enL, 8, pode ? 0x30FFC23D : 0x30E8413A);
			texto(g, en, bx + bw - enL, by + (bh - 8) / 2f + 1.5f, pode ? DESTAQUE : VERMELHO, 0.65f);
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
			caixa(g, bx, by, bw, bh, s ? PAINEL_SOBRE : PAINEL_2);
			contorno(g, bx, by, bw, bh, s ? AMARELO : ativo ? 0x60FFC23D : 0x30FFEBCC);
			final String espM = m.get("especie").getAsString();
			final int li = Math.min(18, bh - 4);
			if (!icone(g, espM, bx + 2, by + (bh - li) / 2, li))
				texto(g, "?", bx + 8, by + (bh - 7) / 2f, SUAVE, 1f);
			texto(g, m.get("nome").getAsString(), bx + 22, by + 3, vivo ? TEXTO : APAGADO, 0.8f);
			texto(g, ativo ? "em campo" : !vivo ? "derrotado" : "Nv " + m.get("nivel").getAsInt(), bx + bw - 4
					- larguraTexto(ativo ? "em campo" : !vivo ? "derrotado" : "Nv " + m.get("nivel").getAsInt(), 0.6f), by + 4, SUAVE, 0.6f);
			final int hb = bw - 26;
			final double fr = m.get("hp").getAsInt() / (double) Math.max(1, m.get("hpMax").getAsInt());
			caixa(g, bx + 22, by + bh - 9, hb, 4, 0xFF1A100A);
			g.fill(bx + 23, by + bh - 8, bx + 23 + (int) ((hb - 2) * fr), by + bh - 6, corHp(fr));
			final int k = i;
			if (pode)
				areas.add(new Area(bx, by, bw, bh, () -> enviar("troca", k)));
		}
	}

	private void menuItens(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final int bh = (h - 3) / 2;
		final boolean tem = estado.get("temPenaCaptura").getAsBoolean() && estado.get("selvagem").getAsBoolean();
		final boolean s = tem && sobre(mx, my, x, y, w, bh);
		caixa(g, x, y, w, bh, s ? PAINEL_SOBRE : PAINEL_2);
		contorno(g, x, y, w, bh, s ? ROXO : 0x30FFEBCC);
		g.renderItem(new ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), x + 4, y + (bh - 16) / 2);
		g.drawString(font, tem ? "Pena de Captura" : "Sem itens", x + 24, y + 4, tem ? TEXTO : APAGADO, true);
		if (tem) {
			int ex = x + 24;
			ex += etiqueta(g, "Nv " + estado.get("nivelPenaCaptura").getAsInt(), ex, y + bh - 11, 0xFFFFB8D0, 0x40E0115F) + 2;
			ex += etiqueta(g, "melhor com Vigor baixo", ex, y + bh - 11, 0xFFB8F0A0, 0x307BCB45) + 2;
			etiqueta(g, "gasta o turno", ex, y + bh - 11, SUAVE, 0x20FFEBCC);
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
			final boolean compacto = bh < 30;
			final int mini = Math.min(26, bh - 2);
			final int corMini = pres[i] == 0 && i != rompida ? (s || sel ? 0xFFFFFFFF : 0xFFFFF0D8) : clarear(cor, s ? 0.3 : 0);
			caixa(g, bx, by, bw, bh, s ? PAINEL_SOBRE : PAINEL_2);
			contorno(g, bx, by, bw, bh, s ? cor : sel ? 0x90FFC23D : 0x30FFEBCC);
			// miniatura da região
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + r.sprite),
					bx + 2, by + (bh - mini) / 2, mini, mini, corMini);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
					bx + 2, by + (bh - mini) / 2, mini, mini, 0xFF5A3A22);
			final int tx = bx + mini + 5, tw = bw - mini - 9;
			g.drawString(font, r.curto, tx, by + (compacto ? 2 : 4), TEXTO, true);
			final String prec = Math.round(r.precisao * 100) + "%";
			texto(g, prec, bx + bw - 4 - larguraTexto(prec, 0.65f), by + (compacto ? 3 : 5), r.precisao >= 1 ? VERDE : r.precisao >= 0.88 ? AMARELO : 0xFFFFA070, 0.65f);
			final String estadoR = i == rompida ? r.rompida().toUpperCase() : pres[i] >= Regiao.EXPOSTA ? r.exposta().toUpperCase() + " +15%" : i == Regiao.TRONCO.ordinal() ? "nunca erra" : "precisão";
			if (!compacto)
				texto(g, estadoR, tx, by + 15, i == rompida ? VERMELHO : pres[i] >= Regiao.EXPOSTA ? 0xFFF28C38 : SUAVE, 0.6f);
			caixa(g, tx, by + bh - 6, tw, 4, 0xFF1A100A);
			g.fill(tx + 1, by + bh - 5, tx + 1 + (int) ((tw - 2) * pres[i] / 100.0), by + bh - 3, cor);
			g.fill(tx + tw / 2, by + bh - 6, tx + tw / 2 + 1, by + bh - 2, 0x80FFEBCC); // marca dos 50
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
		texto(g, "ONDE MIRAR?", x, y, DESTAQUE, 0.7f);
		texto(g, nomeGolpe, x + larguraTexto("ONDE MIRAR?", 0.7f) + 5, y, 0xFFFFE08A, 0.7f);
		final String volta = "← golpes";
		final int vw = larguraTexto(volta, 0.7f) + 6, vx = x + w - vw;
		final boolean sv = mx >= vx && mx < vx + vw && my >= y - 2 && my < y + 8;
		caixa(g, vx, y - 2, vw, 10, sv ? 0x35FFEBCC : 0x18FFEBCC);
		texto(g, volta, vx + 3, y, SUAVE, 0.7f);
		areas.add(new Area(vx, y - 2, vw, 10, () -> menu = "golpes"));

		final JsonObject adv = estado.getAsJsonObject("adv");
		final int[] pres = pressoes(adv);
		final int rompida = adv.get("rompida").getAsInt();
		final int sy = y + 9;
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
		int cy = sy + 2;
		g.drawString(font, r.nome, tx, cy, TEXTO, true);
		cy += 12;
		// etiquetas: acerto, ruptura e situação
		int ex = tx;
		final int corAcerto = r.precisao >= 1 ? 0xFFB8F0A0 : r.precisao >= 0.88 ? 0xFFFFE08A : 0xFFFFB089;
		ex += etiqueta(g, "Acerta " + Math.round(r.precisao * 100) + "%", ex, cy, corAcerto, 0x28FFEBCC) + 2;
		final int rw = etiqueta(g, "Rompe: " + r.textoRupturaCurto(), ex, cy, 0xFFFFC2C2, 0x38E8413A);
		dica(g, mx, my, ex, cy, rw, 8, "Se romper", r.textoRuptura() + " por 2 turnos.");
		cy += 12;
		// pressão
		caixa(g, tx, cy, tw, 6, 0xFF1A100A);
		g.fill(tx + 1, cy + 1, tx + 1 + (int) ((tw - 2) * pres[i] / 100.0), cy + 5, cor);
		g.fill(tx + tw / 2, cy, tx + tw / 2 + 1, cy + 6, 0x90FFEBCC);
		dica(g, mx, my, tx, cy - 1, tw, 8, "Pressão " + pres[i] + "/100", "Com 50 a região fica exposta (+15% de dano). Com 100 ela rompe.");
		cy += 9;
		final String situacao = i == rompida ? (adv.get("finalizador").getAsBoolean() ? r.rompida().toUpperCase() + " · golpe final +25%" : r.rompida().toUpperCase())
				: pres[i] >= Regiao.EXPOSTA ? r.exposta().toUpperCase() + " · +15% de dano" : "pressão " + pres[i] + "/100";
		texto(g, situacao, tx, cy, i == rompida ? 0xFFFFB0B0 : pres[i] >= 50 ? 0xFFFFD2A8 : SUAVE, 0.65f);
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
			caixa(g, bx, by, bw, bh, sel ? 0x507A5410 : s ? PAINEL_SOBRE : PAINEL_2);
			contorno(g, bx, by, bw, bh, sel ? DESTAQUE : s ? 0x80FFEBCC : 0x30FFEBCC);
			if (i < 0) {
				g.pose().pushMatrix();
				g.pose().translate(bx + 4, by + (bh - 10) / 2f);
				g.pose().scale(0.65f, 0.65f);
				g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
				g.pose().popMatrix();
			} else {
				final int lado = Math.min(20, bh - 2);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID,
						"rinha/" + Regiao.values()[i].sprite), bx + 1, by + (bh - lado) / 2, lado, lado, sel ? DESTAQUE : s ? 0xFFFFFFFF : 0xFFFFF0D8);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						bx + 1, by + (bh - lado) / 2, lado, lado, 0xFF5A3A22);
			}
			g.drawString(font, i < 0 ? "Neutra" : Regiao.values()[i].curto, bx + 23, by + (bh - 8) / 2, sel ? TEXTO : 0xFFF2E2C8, false);
			if (sel)
				texto(g, "✔", bx + bw - 9, by + (bh - 6) / 2f, DESTAQUE, 0.8f);
			final int k = i;
			areas.add(new Area(bx, by, bw, bh, () -> {
				guarda = k;
				menu = "principal";
			}));
		}
	}

	private void infoGuarda(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		texto(g, "PROTEGER QUAL PARTE?", x, y, DESTAQUE, 0.7f);
		final JsonObject meu = estado.getAsJsonObject("meu");
		final int[] pres = pressoes(meu);
		final int mostrar = regiaoSobMouse != -1 ? regiaoSobMouse : guarda;
		corpo(g, x, y + 9, 2, pres, meu.get("rompida").getAsInt(), -1, mostrar, mx, my, false);
		final int tx = x + 58;
		int cy = y + 11;
		if (mostrar < 0) {
			g.drawString(font, "Guarda neutra", tx, cy, TEXTO, true);
			cy += 12;
			etiqueta(g, "sem risco", tx, cy, 0xFFB8F0A0, 0x307BCB45);
			cy += 12;
			texto(g, "Boa para começar.", tx, cy, SUAVE, 0.65f);
			return;
		}
		final Regiao r = Regiao.values()[mostrar];
		g.drawString(font, "Proteger " + r.curto, tx, cy, DESTAQUE, true);
		cy += 12;
		etiqueta(g, "Ele mira aqui: 65% do dano", tx, cy, 0xFFB8F0A0, 0x307BCB45);
		cy += 11;
		etiqueta(g, "Mira em outra: 110%", tx, cy, 0xFFFFC2C2, 0x38E8413A);
		cy += 12;
		texto(g, "É segredo! Vale só nesta rodada.", tx, cy, SUAVE, 0.65f);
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
			final float fx = colX - 44;
			final float fy = (f.meu() ? yMeu + 26 : yAdv + 24) - t * 14;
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
		final int w = Math.min(width - 24, 400), h = Math.min(height - 20, 230);
		final int x = (width - w) / 2, y = (height - h) / 2;
		cartao(g, x, y, w, h, 0xF52B1B13, 0x60FFC23D);

		// abas
		final String[][] abas = { { "meu", "Seu galeto" }, { "adv", "Adversário" }, { "ajuda", "Como jogar" } };
		int ax = x + 8;
		for (String[] a : abas) {
			final int aw = font.width(a[1]) + 12;
			final boolean sel = a[0].equals(aba);
			final boolean s = mx >= ax && mx < ax + aw && my >= y + 6 && my < y + 20;
			caixa(g, ax, y + 6, aw, 14, sel ? 0x60FFC23D : s ? 0x30FFEBCC : 0x18FFEBCC);
			g.drawString(font, a[1], ax + 6, y + 9, sel ? TEXTO : SUAVE, false);
			final String id = a[0];
			areas.add(new Area(ax, y + 6, aw, 14, () -> aba = id));
			ax += aw + 4;
		}
		final String fechar = "Fechar ✕";
		final int fw = font.width(fechar) + 10;
		final boolean sf = mx >= x + w - fw - 8 && mx < x + w - 8 && my >= y + 6 && my < y + 20;
		caixa(g, x + w - fw - 8, y + 6, fw, 14, sf ? 0x50E8413A : 0x25E8413A);
		g.drawString(font, fechar, x + w - fw - 3, y + 9, TEXTO, false);
		areas.add(new Area(x + w - fw - 8, y + 6, fw, 14, () -> aba = null));
		g.fill(x + 6, y + 23, x + w - 6, y + 24, BORDA);

		final int cy = y + 28, ch = h - 34;
		switch (aba) {
			case "adv" -> detalhesGaleto(g, estado.getAsJsonObject("adv"), false, x + 8, cy, w - 16, ch, mx, my);
			case "ajuda" -> comoJogar(g, x + 10, cy, w - 20, ch, mx, my);
			default -> detalhesGaleto(g, estado.getAsJsonObject("meu"), true, x + 8, cy, w - 16, ch, mx, my);
		}
	}

	private void detalhesGaleto(GuiGraphics g, JsonObject lado, boolean meu, int x, int y, int w, int h, int mx, int my) {
		final int mw = 84;
		caixa(g, x, y, mw, h, 0xFF1E130C);
		modelo(g, lado.get("especie").getAsString(), x + 4, y + 6, x + mw - 4, y + h - 64, mx, my);
		// anatomia: silhueta com a pressão de cada região (detalhe ao passar o mouse)
		texto(g, "CORPO", x + 4, y + h - 58, SUAVE, 0.6f);
		final int[] pres = pressoes(lado);
		final int sob = corpo(g, x + 4, y + h - 52, 2, pres, lado.get("rompida").getAsInt(), -1, -1, mx, my, true);
		if (sob >= 0) {
			final Regiao r = Regiao.values()[sob];
			dica(g, mx, my, x + 4, y + h - 52, 52, 52, r.nome + " · pressão " + pres[sob] + "/100",
					sob == lado.get("rompida").getAsInt() ? cap(r.rompida()) + ": " + r.textoRuptura() + "." : "Com 100, rompe: " + r.textoRupturaCurto() + ".");
		}
		for (int i = 0; i < pres.length; i++) {
			final int by = y + h - 48 + i * 12;
			barra(g, x + 60, by, 20, 4, pres[i] / 100.0, i == lado.get("rompida").getAsInt() ? VERMELHO : corPressao(pres[i], false, i));
		}

		final int tx = x + mw + 8, tw = w - mw - 8;
		int cy = y + 2;
		// cabeçalho: nome, sexo, nível e raridade
		g.drawString(font, lado.get("nome").getAsString(), tx, cy, TEXTO, true);
		final String sexo = lado.has("sexo") ? lado.get("sexo").getAsString() : "";
		g.drawString(font, sexo, tx + font.width(lado.get("nome").getAsString()) + 3, cy, "♂".equals(sexo) ? 0xFF6EC8FF : 0xFFFF8AD8, false);
		final String rar = lado.get("raridade").getAsString();
		final String rarNome = Nomes.raridade(rar);
		final int rw = larguraTexto(rarNome, 0.7f) + 6;
		etiqueta(g, rarNome, tx + tw - rw, cy, corRaridade(rar), comAlfa(corRaridade(rar), 0x38));
		final String nv = "Nv " + lado.get("nivel").getAsInt();
		etiqueta(g, nv, tx + tw - rw - larguraTexto(nv, 0.7f) - 8, cy, TEXTO, 0x30FFEBCC);
		cy += 12;

		// etiquetas: elementos, passiva e estado (descrição ao passar o mouse)
		int ex = tx;
		for (JsonElement el : lado.getAsJsonArray("elementos")) {
			final Elemento e = elemento(el.getAsString());
			if (e != null)
				ex += etiqueta(g, e.nome, ex, cy, 0xFF000000 | e.cor, comAlfa(e.cor, 0x38)) + 2;
		}
		final String passiva = "◆ " + lado.get("passiva").getAsString();
		final int pw = etiqueta(g, passiva, ex, cy, 0xFFFFE08A, 0x30FFD54A);
		dica(g, mx, my, ex, cy, pw, 8, passiva, lado.get("passivaDescricao").getAsString());
		ex += pw + 2;
		final String est = Nomes.estado(lado.get("estado").getAsString());
		if (!est.isEmpty()) {
			final int sw = etiqueta(g, est, ex, cy, 0xFFFFB089, 0x45E8413A);
			dica(g, mx, my, ex, cy, sw, 8, est, lado.get("estadoDescricao").getAsString());
		}
		cy += 14;

		if (meu) {
			// atributos em barras (3 colunas × 2 linhas)
			final JsonArray atrs = lado.getAsJsonArray("atributos");
			final int cw = (tw - 8) / 3;
			for (int i = 0; i < atrs.size(); i++) {
				final JsonObject a = atrs.get(i).getAsJsonObject();
				final int ax = tx + (i % 3) * (cw + 4), ay = cy + (i / 3) * 14;
				final int valor = a.get("valor").getAsInt();
				texto(g, a.get("sigla").getAsString(), ax, ay, SUAVE, 0.7f);
				final String v = String.valueOf(valor);
				texto(g, v, ax + cw - larguraTexto(v, 0.8f), ay - 0.5f, TEXTO, 0.8f);
				barra(g, ax, ay + 7, cw, 3, valor / 150.0, CORES_ATRIBUTO[i % CORES_ATRIBUTO.length]);
			}
			cy += 30;
			quadrosGolpes(g, estado.getAsJsonArray("golpes"), -1, tx, cy, tw, mx, my);
		} else {
			final JsonArray vistos = lado.has("golpesVistos") ? lado.getAsJsonArray("golpesVistos") : new JsonArray();
			final int total = lado.has("totalGolpes") ? lado.get("totalGolpes").getAsInt() : 5;
			texto(g, "GOLPES VISTOS", tx, cy, DESTAQUE, 0.7f);
			final String cont = vistos.size() + " de " + total;
			texto(g, cont, tx + tw - larguraTexto(cont, 0.7f), cy, SUAVE, 0.7f);
			cy += 10;
			final int fim = quadrosGolpes(g, vistos, total, tx, cy, tw, mx, my);
			final String trava = "Atributos: só depois da captura";
			etiqueta(g, trava, tx, fim + 6, SUAVE, 0x20FFEBCC);
		}
	}

	private static final int[] CORES_ATRIBUTO = { 0xFF7BCB45, 0xFFE8413A, 0xFFE0115F, 0xFFC49A6C, 0xFFFFC23D, 0xFFFF9F2E };

	private static int corRaridade(String r) {
		if (r == null)
			return 0xFFDCC3A0;
		if (r.startsWith("Lendário"))
			return 0xFFFF9F2E;
		return switch (r) {
			case "Mítico" -> 0xFFFFC23D;
			case "Épico" -> 0xFFE0115F;
			case "Raro" -> 0xFF7BCB45;
			default -> 0xFFDCC3A0;
		};
	}

	/**
	 * Golpes em quadros (2 colunas): faixa na cor do elemento, nome, poder e energia. A descrição aparece ao passar o
	 * mouse. Com {@code total} &gt; quantidade, completa com quadros "???". Devolve o y logo abaixo dos quadros.
	 */
	private int quadrosGolpes(GuiGraphics g, JsonArray golpes, int total, int x, int y, int w, int mx, int my) {
		final int qw = (w - 4) / 2, qh = 18;
		final int n = Math.max(golpes.size(), total);
		for (int i = 0; i < n; i++) {
			final int qx = x + (i % 2) * (qw + 4), qy = y + (i / 2) * (qh + 3);
			if (i >= golpes.size()) {
				caixa(g, qx, qy, qw, qh, 0x18FFEBCC);
				texto(g, "???", qx + 7, qy + 6, APAGADO, 0.8f);
				dica(g, mx, my, qx, qy, qw, qh, "Golpe desconhecido", "Ele ainda não usou este golpe nesta Rinha.");
				continue;
			}
			final JsonObject gp = golpes.get(i).getAsJsonObject();
			final Elemento e = elemento(gp.get("elemento").getAsString());
			final int cor = e == null ? 0xFFD8C4A8 : 0xFF000000 | e.cor;
			final boolean s = mx >= qx && mx < qx + qw && my >= qy && my < qy + qh;
			caixa(g, qx, qy, qw, qh, s ? PAINEL_SOBRE : PAINEL_2);
			contorno(g, qx, qy, qw, qh, s ? cor : 0x28FFEBCC);
			g.fill(qx + 1, qy + 2, qx + 3, qy + qh - 2, cor);
			String nome = gp.get("nome").getAsString();
			final String en = gp.get("energia").getAsInt() + " " + Nomes.SIGLA_FOLEGO;
			final int enL = larguraTexto(en, 0.6f) + 4;
			while (larguraTexto(nome, 0.75f) > qw - 12 - enL && nome.length() > 4)
				nome = nome.substring(0, nome.length() - 2) + "…";
			texto(g, nome, qx + 6, qy + 3, cor == 0xFFD8C4A8 ? TEXTO : cor, 0.75f);
			final String sub = categoria(gp.get("categoria").getAsString()) + (gp.get("poder").getAsInt() > 0 ? " · " + gp.get("poder").getAsInt() : "");
			texto(g, sub, qx + 6, qy + 11, SUAVE, 0.6f);
			caixa(g, qx + qw - enL - 3, qy + 5, enL, 8, 0x30FF9F2E);
			texto(g, en, qx + qw - enL - 1, qy + 6.5f, ENERGIA, 0.6f);
			final List<String> dicaG = new ArrayList<>();
			dicaG.add(gp.get("nome").getAsString());
			dicaG.add((e == null ? "Sem elemento" : e.nome) + " · " + categoria(gp.get("categoria").getAsString())
					+ (gp.get("poder").getAsInt() > 0 ? " · Poder " + gp.get("poder").getAsInt() : "") + " · " + en);
			dicaG.add(gp.get("descricao").getAsString());
			dica(g, mx, my, qx, qy, qw, qh, dicaG.toArray(String[]::new));
		}
		return y + ((n + 1) / 2) * (qh + 3);
	}

	private int paragrafo(GuiGraphics g, String s, int x, int y, int w, int cor, float esc) {
		if (s == null || s.isEmpty())
			return y;
		for (FormattedCharSequence l : font.split(Component.literal(s), (int) (w / esc))) {
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(esc, esc);
			g.drawString(font, l, 0, 0, cor, false);
			g.pose().popMatrix();
			y += (int) Math.ceil(9 * esc);
		}
		return y;
	}

	private void comoJogar(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
		final Object[][] quadros = {
				{ "rinha/garras", "Atacar", "Escolha um golpe", VERMELHO,
						"Toque em RINHA (tecla 1). Passe o mouse num golpe para ler o que ele faz. Golpes fortes gastam mais fôlego." },
				{ "corpo", "Mirar", "Tronco nunca erra", DESTAQUE,
						"Depois do golpe, escolha Cabeça, Asas, Tronco ou Pernas. Golpes na mesma parte enchem a pressão: com 50 ela fica exposta (+15% de dano), com 100 rompe e o rival perde força." },
				{ new ItemStack(Items.SHIELD), "Proteger", "Adivinhe a mira", AMARELO,
						"Escolha em segredo uma parte para proteger. Se ele mirar nela, você leva só 65% do dano. Se mirar em outra, 110%. Na dúvida, deixe neutra." },
				{ new ItemStack(Items.WHEAT), Nomes.FOLEGO, "+20 por rodada", ENERGIA,
						"Todo galeto começa com 100 de fôlego. Ele volta +20 a cada rodada, até 100." },
				{ new ItemStack(Items.FEATHER), "Concentrar", "+35 de fôlego", 0xFFFFE08A,
						"Concentração não gasta nada, dá +35 de fôlego e cria a Pena de Ritmo: +12% de dano no próximo ataque (ou +15 de fôlego na guarda)." },
				{ new ItemStack(Items.BLAZE_POWDER), "Elementos", "Forte e fraco", 0xFFFF6A2A,
						"Cada elemento é forte contra alguns e fraco contra outros. As mensagens avisam quando é super eficaz." },
				{ new ItemStack(Items.SPIDER_EYE), "Estados", "Queima, veneno...", 0xFF9D6BF0,
						"Chamusca, Envenenamento e Afogamento atrapalham por várias rodadas. A Concentração pode curar." },
				{ "rinha/galo", "Trocar", "Até 3 por Rinha", AMARELO,
						"Toque em GALETOS (tecla 2). Trocar gasta o turno; quem entra começa com 100 de fôlego." },
				{ new ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), "Capturar", "Melhor com Vigor baixo", ROXO,
						"Toque em ITENS (tecla 3) e use a Pena de Captura. A chance aumenta quando o Vigor do indomado está baixo." },
				{ "rinha/fugir", "Fugir", "Sempre funciona", VERDE, "Toque em FUGIR (tecla 4). Contra galetos indomados, a fuga sempre funciona." } };
		final int col = 5, lin = 2, esp = 5;
		final int qw = (w - (col - 1) * esp) / col, qh = (h - 14 - (lin - 1) * esp) / lin;
		for (int i = 0; i < quadros.length; i++) {
			final Object[] q = quadros[i];
			final int qx = x + (i % col) * (qw + esp), qy = y + (i / col) * (qh + esp);
			ladrilho(g, qx, qy, qw, qh, q[0], (String) q[1], (String) q[2], (Integer) q[3], mx, my, (String) q[1], (String) q[4]);
		}
		final String rodape = "Passe o mouse num quadro para saber mais";
		texto(g, rodape, x + (w - larguraTexto(rodape, 0.7f)) / 2f, y + lin * (qh + esp) + 2, SUAVE, 0.7f);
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

	/** Quadro ilustrado: faixa de cor, ícone grande, título e uma frase curta; o resto aparece ao passar o mouse. */
	private void ladrilho(GuiGraphics g, int x, int y, int w, int h, Object ic, String titulo, String frase, int cor, int mx, int my,
			String... dicaLinhas) {
		final boolean s = mx >= x && mx < x + w && my >= y && my < y + h;
		caixa(g, x, y, w, h, s ? PAINEL_SOBRE : PAINEL_2);
		contorno(g, x, y, w, h, s ? cor : 0x30FFEBCC);
		g.fill(x + 2, y + 1, x + w - 2, y + 3, cor);
		final int tam = Math.max(16, Math.min(32, h / 3));
		icone(g, ic, x + (w - tam) / 2, y + 7, tam);
		textoCentro(g, titulo, x + w / 2f, y + 10 + tam, TEXTO, 0.9f, true);
		textoCentro(g, frase, x + w / 2f, y + 20 + tam, SUAVE, 0.65f, false);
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
		final int w = Math.min(width - 30, 270), h = 132, x = (width - w) / 2, y = (height - h) / 2 - 10;
		cartao(g, x, y, w, h, 0xF52B1B13, DESTAQUE);
		// faixa do título com o galo
		caixa(g, x + 6, y + 6, w - 12, 20, 0xE07A5410);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 10, y + 8, 16, 16);
		g.drawString(font, "Bem-vindo à Rinha!", x + 30, y + 12, 0xFFFFF0C0, true);
		// três passos em quadros
		final Object[][] passos = { { "rinha/garras", "1 · Golpe", "Toque em RINHA", VERMELHO },
				{ "corpo", "2 · Mira", "Tronco nunca erra", DESTAQUE }, { "rinha/galo", "3 · Vença!", "Derrube o rival", VERDE } };
		final int esp = 6, qw = (w - 20 - 2 * esp) / 3, qh = 62;
		for (int i = 0; i < passos.length; i++) {
			final Object[] p = passos[i];
			ladrilho(g, x + 10 + i * (qw + esp), y + 32, qw, qh, p[0], (String) p[1], (String) p[2], (Integer) p[3], mx, my);
		}
		texto(g, "Ajuda a qualquer hora: tecla D", x + 10, y + h - 18, SUAVE, 0.65f);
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
