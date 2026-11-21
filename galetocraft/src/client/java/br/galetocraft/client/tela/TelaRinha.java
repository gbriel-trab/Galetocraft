package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Elemento;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.rinha.Regiao;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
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
		final int w = 176, h = adversario ? 44 : 58, ret = 38;
		int x = adversario ? width - 6 - w : 6;
		final int y = 12;
		final long agora = System.currentTimeMillis();
		if (agora < (adversario ? tremerAdvAte : tremerMeuAte))
			x += (int) (Math.sin(agora / 18.0) * 2);

		final String titulo = adversario ? "ADVERSÁRIO" : "SEU GALETO";
		final int tl = larguraTexto(titulo, 0.7f) + 8;
		final int tX = adversario ? x + w - tl - 6 : x + 6;
		caixa(g, tX, 2, tl, 10, adversario ? 0xE09A1F1A : 0xE07A5410);
		texto(g, titulo, tX + 4, 4.5f, adversario ? 0xFFFFE0D0 : 0xFFFFF0C0, 0.7f);
		cartao(g, x, y, w, h, PAINEL, BORDA);

		// retrato com anel na cor do elemento
		final JsonArray els = lado.getAsJsonArray("elementos");
		final Elemento e0 = els.isEmpty() ? null : elemento(els.get(0).getAsString());
		final int corEl = e0 == null ? DESTAQUE : 0xFF000000 | e0.cor;
		final int rx = adversario ? x + w - ret - 4 : x + 4, ry = y + (h - ret) / 2;
		caixa(g, rx, ry, ret, ret, 0xFF1E130C);
		contorno(g, rx, ry, ret, ret, corEl);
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
		final String est = lado.get("estado").getAsString();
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

		// HP
		final int hpMax = Math.max(1, lado.get("hpMax").getAsInt()), hp = lado.get("hp").getAsInt();
		final double visto = adversario ? hpAdvVisto : hpMeuVisto, rastro = adversario ? rastroAdv : rastroMeu;
		texto(g, "HP", tx, cy, SUAVE, 0.7f);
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
			// energia
			final int en = lado.get("energia").getAsInt();
			texto(g, "EN", tx, cy, SUAVE, 0.7f);
			final String enTxt = en + " / 100";
			texto(g, enTxt, tx + tw - larguraTexto(enTxt, 0.7f), cy, TEXTO, 0.7f);
			final int bx = tx + 12, bw = tw - 12 - larguraTexto(enTxt, 0.7f) - 4;
			caixa(g, bx, cy + 1, bw, 4, 0xFF1A100A);
			g.fill(bx + 1, cy + 2, bx + 1 + (int) ((bw - 2) * enVisto / 100.0), cy + 4, ENERGIA);
			dica(g, mx, my, tx, cy - 1, tw, 7, "Energia", "Cada golpe gasta energia. Ela volta +20 a cada rodada; a Concentração dá +35.");
			cy += 8;
			// XP
			final double xp = lado.get("xpFracao").getAsDouble();
			g.fill(tx, cy, tx + tw, cy + 2, 0xFF1A100A);
			g.fill(tx, cy, tx + (int) (tw * Math.max(0, Math.min(1, xp))), cy + 2, ROXO);
			dica(g, mx, my, tx, cy - 1, tw, 4, "Experiência", "Vencer Rinhas dá XP para os galetos que entraram em campo.");
		}

		// equipe (bolinhas)
		final int n = Math.max(3, equipe.size());
		final int ix0 = adversario ? x + w - 4 - n * 14 : x + 4;
		for (int i = 0; i < n; i++) {
			final int ix = ix0 + i * 14, iy = y + h + 3;
			caixa(g, ix, iy, 12, 12, 0xC02B1B13);
			if (i >= equipe.size())
				continue;
			final JsonObject m = equipe.get(i).getAsJsonObject();
			final var item = BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(m.get("especie").getAsString() + "_spawn_egg"));
			g.pose().pushMatrix();
			g.pose().translate(ix + 1, iy + 1);
			g.pose().scale(0.625f, 0.625f);
			g.renderItem(new ItemStack(item), 0, 0);
			g.pose().popMatrix();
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
		final int x = 8, w = width - 16, h = anatomia ? 82 : 66, y = height - 40 - h;
		cartao(g, x, y, w, h, PAINEL, BORDA);
		final int esqL = Math.min(206, (int) (w * 0.48));
		final int ix = x + esqL + 6, iw = w - esqL - 12;
		g.fill(ix - 4, y + 6, ix - 3, y + h - 6, BORDA);

		switch (menu) {
			case "golpes" -> menuGolpes(g, x + 5, y + 5, esqL - 6, h - 10, mx, my);
			case "galetos" -> menuGaletos(g, x + 5, y + 5, esqL - 6, h - 10, mx, my);
			case "itens" -> menuItens(g, x + 5, y + 5, esqL - 6, h - 10, mx, my);
			case "mira" -> menuMira(g, x + 5, y + 5, esqL - 6, h - 10, mx, my);
			case "guarda" -> menuGuarda(g, x + 5, y + 5, esqL - 6, h - 10, mx, my);
			default -> menuPrincipal(g, x + 5, y + 5, esqL - 6, h - 10, mx, my);
		}
		if (aguardando() && aba == null)
			caixa(g, x + 4, y + 4, esqL - 4, h - 8, 0x70000000);

		// área de informação: detalhes do golpe sob o mouse ou as mensagens
		if (golpeSobMouse < 0 && golpeForcado >= 0 && "golpes".equals(menu))
			golpeSobMouse = golpeForcado;
		if ("mira".equals(menu))
			infoMira(g, ix, y + 6, iw, h - 22, mx, my);
		else if ("guarda".equals(menu))
			infoGuarda(g, ix, y + 6, iw, h - 22, mx, my);
		else if (golpeSobMouse >= 0)
			infoGolpe(g, ix, y + 6, iw, h - 22, estado.getAsJsonArray("golpes").get(golpeSobMouse).getAsJsonObject());
		else
			mensagens(g, ix, y + 6, iw, h - 22);

		// rodapé: Mira anatômica (Guarda e Pena de Ritmo) e Detalhes
		final int fy = y + h - 14;
		g.fill(ix, fy - 3, ix + iw, fy - 2, BORDA);
		int fx = ix;
		final String txtGuarda = "Guarda: " + (guarda < 0 ? "neutra" : Regiao.values()[guarda].curto);
		final int gw = larguraTexto(txtGuarda, 0.7f) + 16;
		final boolean podeGuarda = !aguardando() && aba == null;
		final boolean sobreG = podeGuarda && mx >= fx - 2 && mx < fx + gw && my >= fy - 3 && my < fy + 9;
		caixa(g, fx - 2, fy - 3, gw + 2, 12, "guarda".equals(menu) ? 0x60FFC23D : sobreG ? 0x35FFEBCC : guarda >= 0 ? 0x35FFC23D : 0x18FFEBCC);
		g.pose().pushMatrix();
		g.pose().translate(fx, fy - 1);
		g.pose().scale(0.6f, 0.6f);
		g.renderItem(new ItemStack(Items.SHIELD), 0, 0);
		g.pose().popMatrix();
		texto(g, txtGuarda, fx + 11, fy + 1.5f, guarda >= 0 ? DESTAQUE : TEXTO, 0.7f);
		if (podeGuarda)
			areas.add(new Area(fx - 2, fy - 3, gw + 2, 12, () -> menu = "guarda".equals(menu) ? "principal" : "guarda"));
		dica(g, mx, my, fx - 2, fy - 3, gw + 2, 12, "Guarda (Mira anatômica)",
				"Clique para escolher, em segredo, a região que o seu galeto protege nesta rodada.");
		fx += gw + 4;

		final int pena = estado.get("penaRitmo").getAsInt();
		g.pose().pushMatrix();
		g.pose().translate(fx, fy - 1);
		g.pose().scale(0.6f, 0.6f);
		g.renderItem(new ItemStack(Items.FEATHER), 0, 0);
		g.pose().popMatrix();
		final boolean podeUsar = pena > 0 && !aguardando() && aba == null;
		final String modo = penaModo == 1 ? " · ataque" : penaModo == 2 ? " · guarda" : podeUsar ? " · usar?" : "";
		final String txtPena = "Pena " + pena + "/1" + modo;
		final int pw = larguraTexto(txtPena, 0.7f) + 12;
		if (podeUsar) {
			final boolean sobreP = mx >= fx - 2 && mx < fx + pw && my >= fy - 3 && my < fy + 9;
			caixa(g, fx - 2, fy - 3, pw + 3, 12, penaModo > 0 ? 0x60FFC23D : sobreP ? 0x30FFEBCC : 0x18FFEBCC);
			areas.add(new Area(fx - 2, fy - 3, pw + 3, 12, () -> penaModo = (penaModo + 1) % 3));
		}
		texto(g, txtPena, fx + 11, fy + 1.5f, penaModo > 0 ? DESTAQUE : pena > 0 ? 0xFFFFE08A : SUAVE, 0.7f);
		dica(g, mx, my, fx - 2, fy - 3, pw + 3, 12, "Pena de Ritmo",
				"Ganhe uma usando Concentração (vale 2 turnos). Clique para escolher: no ataque, +12% de dano e +6 de pressão; "
						+ "na guarda, +15 de energia se a Guarda acertar.");

		// Detalhes
		final String det = "ⓘ Detalhes (D)";
		final int dw = larguraTexto(det, 0.75f) + 8, dx = ix + iw - dw;
		final boolean sobreDet = mx >= dx && mx < dx + dw && my >= fy - 3 && my < fy + 9;
		caixa(g, dx, fy - 3, dw, 12, sobreDet ? 0x55FFC23D : 0x30FFC23D);
		texto(g, det, dx + 4, fy, DESTAQUE, 0.75f);
		areas.add(new Area(dx, fy - 3, dw, 12, () -> aba = "meu"));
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
		final boolean comDica = !reproduzindo;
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
		if (reproduzindo) {
			if ((System.currentTimeMillis() / 300) % 2 == 0)
				texto(g, "▼", x + w - 6, yDica, SUAVE, 0.7f);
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
		final int cy = y + 10;
		ex += etiqueta(g, e == null ? "Sem elemento" : e.nome, ex, cy, e == null ? SUAVE : 0xFF000000 | e.cor,
				e == null ? 0x20FFEBCC : comAlfa(e.cor, 0x38)) + 2;
		ex += etiqueta(g, categoria(gp.get("categoria").getAsString()), ex, cy, TEXTO, 0x28FFEBCC) + 2;
		if (gp.get("poder").getAsInt() > 0)
			ex += etiqueta(g, "Poder " + gp.get("poder").getAsInt(), ex, cy, 0xFFFFC9A0, 0x30E8413A) + 2;
		ex += etiqueta(g, gp.get("energia").getAsInt() + " de energia", ex, cy, gp.get("pode").getAsBoolean() ? DESTAQUE : VERMELHO,
				0x30FFC23D) + 2;
		int yl = cy + 11;
		for (FormattedCharSequence l : font.split(Component.literal(gp.get("descricao").getAsString()), (int) (w / 0.8f))) {
			if (yl > y + h - 6)
				break;
			g.pose().pushMatrix();
			g.pose().translate(x, yl);
			g.pose().scale(0.8f, 0.8f);
			g.drawString(font, l, 0, 0, 0xFFF2E2C8, false);
			g.pose().popMatrix();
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
			final String en = gp.get("energia").getAsInt() + " EN";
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
			final var item = BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(m.get("especie").getAsString() + "_spawn_egg"));
			g.renderItem(new ItemStack(item), bx + 3, by + (bh - 16) / 2);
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
		g.drawString(font, tem ? "Pena de Captura · Nv " + estado.get("nivelPenaCaptura").getAsInt() : "Sem itens", x + 24,
				y + bh / 2 - 8, tem ? TEXTO : APAGADO, false);
		texto(g, "A chance aumenta quando o HP do selvagem está baixo. Gasta o turno.", x + 24, y + bh / 2 + 2, SUAVE, 0.6f);
		if (tem)
			areas.add(new Area(x, y, w, bh, () -> enviar("captura", 0)));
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
			final int corMini = pres[i] == 0 && i != rompida ? (s || sel ? 0xFFFFFFFF : 0xFFFFF0D8) : clarear(cor, s ? 0.3 : 0);
			caixa(g, bx, by, bw, bh, s ? PAINEL_SOBRE : PAINEL_2);
			contorno(g, bx, by, bw, bh, s ? cor : sel ? 0x90FFC23D : 0x30FFEBCC);
			// miniatura da região
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + r.sprite),
					bx + 3, by + (bh - 26) / 2, 26, 26, corMini);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
					bx + 3, by + (bh - 26) / 2, 26, 26, 0xFF5A3A22);
			final int tx = bx + 32, tw = bw - 36;
			g.drawString(font, r.curto, tx, by + 4, TEXTO, true);
			final String prec = Math.round(r.precisao * 100) + "%";
			texto(g, prec, bx + bw - 4 - larguraTexto(prec, 0.65f), by + 5, r.precisao >= 1 ? VERDE : r.precisao >= 0.88 ? AMARELO : 0xFFFFA070, 0.65f);
			final String estadoR = i == rompida ? r.rompida().toUpperCase() : pres[i] >= Regiao.EXPOSTA ? r.exposta().toUpperCase() + " +15%" : i == Regiao.TRONCO.ordinal() ? "nunca erra" : "precisão";
			texto(g, estadoR, tx, by + 15, i == rompida ? VERMELHO : pres[i] >= Regiao.EXPOSTA ? 0xFFF28C38 : SUAVE, 0.6f);
			caixa(g, tx, by + bh - 8, tw, 4, 0xFF1A100A);
			g.fill(tx + 1, by + bh - 7, tx + 1 + (int) ((tw - 2) * pres[i] / 100.0), by + bh - 5, cor);
			g.fill(tx + tw / 2, by + bh - 8, tx + tw / 2 + 1, by + bh - 4, 0x80FFEBCC); // marca dos 50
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
		final int tx = x + 58, tw = w - 58;
		int cy = sy + 1;
		g.drawString(font, r.nome, tx, cy, corPressao(pres[i], i == rompida) == 0xFFB89A78 ? TEXTO : clarear(corPressao(pres[i], i == rompida), 0.2), true);
		cy += 11;
		texto(g, "Precisão " + Math.round(r.precisao * 100) + "%  ·  Pressão ×" + String.valueOf(r.fatorPressao).replace('.', ','), tx, cy, SUAVE, 0.65f);
		cy += 8;
		caixa(g, tx, cy, tw, 5, 0xFF1A100A);
		g.fill(tx + 1, cy + 1, tx + 1 + (int) ((tw - 2) * pres[i] / 100.0), cy + 4, corPressao(pres[i], i == rompida));
		g.fill(tx + tw / 2, cy, tx + tw / 2 + 1, cy + 5, 0x90FFEBCC);
		cy += 7;
		final String situacao = i == rompida ? (adv.get("finalizador").getAsBoolean() ? cap(r.rompida()) + "! Golpe final aqui: +25% de dano." : cap(r.rompida()) + ".")
				: pres[i] >= Regiao.EXPOSTA ? cap(r.exposta()) + ": golpes aqui causam +15% de dano." : "Pressão " + pres[i] + "/100 (50 expõe, 100 rompe).";
		cy = paragrafo(g, situacao, tx, cy, tw, i == rompida ? 0xFFFFB0B0 : pres[i] >= 50 ? 0xFFFFD2A8 : 0xFFF2E2C8, 0.65f);
		paragrafo(g, "Se romper: " + r.textoRuptura() + " por 2 turnos.", tx, cy + 1, tw, SUAVE, 0.65f);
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
		texto(g, "PROTEGER QUAL REGIÃO?", x, y, DESTAQUE, 0.7f);
		final JsonObject meu = estado.getAsJsonObject("meu");
		final int[] pres = pressoes(meu);
		final int mostrar = regiaoSobMouse != -1 ? regiaoSobMouse : guarda;
		corpo(g, x, y + 9, 2, pres, meu.get("rompida").getAsInt(), -1, mostrar, mx, my, false);
		final int tx = x + 58, tw = w - 58;
		int cy = y + 10;
		if (mostrar < 0) {
			g.drawString(font, "Guarda neutra", tx, cy, TEXTO, true);
			cy += 11;
			paragrafo(g, "Nada muda: sem risco e sem bônus. A escolha mais segura para quem está começando.", tx, cy, tw, 0xFFF2E2C8, 0.65f);
			return;
		}
		final Regiao r = Regiao.values()[mostrar];
		g.drawString(font, "Proteger " + r.curto, tx, cy, DESTAQUE, true);
		cy += 11;
		cy = paragrafo(g, "Se o adversário mirar aqui: você leva só 65% do dano e quase nenhuma pressão.", tx, cy, tw, 0xFFB8F0C8, 0.65f) + 1;
		cy = paragrafo(g, "Se ele mirar em outra região: 110% do dano e +10 de pressão.", tx, cy, tw, 0xFFFFC2C2, 0.65f) + 1;
		paragrafo(g, "A escolha é secreta e vale só para esta rodada.", tx, cy, tw, SUAVE, 0.65f);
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
			final float fx = f.meu() ? 6 + 176 + 6 : width - 6 - 176 - 22;
			final float fy = 34 - t * 14;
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
			case "ajuda" -> comoJogar(g, x + 10, cy, w - 20, ch);
			default -> detalhesGaleto(g, estado.getAsJsonObject("meu"), true, x + 8, cy, w - 16, ch, mx, my);
		}
	}

	private void detalhesGaleto(GuiGraphics g, JsonObject lado, boolean meu, int x, int y, int w, int h, int mx, int my) {
		final int mw = 84;
		caixa(g, x, y, mw, h, 0xFF1E130C);
		modelo(g, lado.get("especie").getAsString(), x + 4, y + 6, x + mw - 4, y + h - 64, mx, my);
		// anatomia: silhueta com a pressão de cada região
		texto(g, "Pressão no corpo", x + 4, y + h - 58, SUAVE, 0.6f);
		final int[] pres = pressoes(lado);
		corpo(g, x + 4, y + h - 52, 2, pres, lado.get("rompida").getAsInt(), -1, -1, mx, my, false);
		for (int i = 0; i < pres.length; i++) {
			final Regiao r = Regiao.values()[i];
			final int by = y + h - 50 + i * 12;
			texto(g, r.curto, x + 58, by, TEXTO, 0.55f);
			barra(g, x + 58, by + 5, 22, 3, pres[i] / 100.0, i == lado.get("rompida").getAsInt() ? VERMELHO : corPressao(pres[i], false));
		}
		final int tx = x + mw + 8, tw = w - mw - 8;
		int cy = y;
		g.drawString(font, lado.get("nome").getAsString() + "  " + (lado.has("sexo") ? lado.get("sexo").getAsString() : ""), tx, cy,
				TEXTO, true);
		final String nv = "Nv " + lado.get("nivel").getAsInt() + " · " + lado.get("raridade").getAsString();
		texto(g, nv, tx + tw - larguraTexto(nv, 0.75f), cy + 1, SUAVE, 0.75f);
		cy += 11;
		int ex = tx;
		for (JsonElement el : lado.getAsJsonArray("elementos")) {
			final Elemento e = elemento(el.getAsString());
			if (e != null)
				ex += etiqueta(g, e.nome, ex, cy, 0xFF000000 | e.cor, comAlfa(e.cor, 0x38)) + 2;
		}
		final String est = lado.get("estado").getAsString();
		if (!est.isEmpty())
			etiqueta(g, est, ex, cy, 0xFFFFB089, 0x45E8413A);
		cy += 11;

		if (meu) {
			// atributos atuais (com bônus e redutores)
			final JsonArray atrs = lado.getAsJsonArray("atributos");
			for (int i = 0; i < atrs.size(); i++) {
				final JsonObject a = atrs.get(i).getAsJsonObject();
				final int col = i % 3, lin = i / 3;
				texto(g, a.get("sigla").getAsString() + " " + a.get("valor").getAsInt(), tx + col * (tw / 3f), cy + lin * 8, TEXTO, 0.75f);
			}
			cy += 18;
		}

		texto(g, "◆ " + lado.get("passiva").getAsString(), tx, cy, 0xFFFFE08A, 0.8f);
		cy += 8;
		cy = paragrafo(g, lado.get("passivaDescricao").getAsString(), tx, cy, tw, 0xFFEAD8BE, 0.7f) + 3;
		if (!est.isEmpty()) {
			texto(g, est, tx, cy, 0xFFFFB089, 0.8f);
			cy += 8;
			cy = paragrafo(g, lado.get("estadoDescricao").getAsString(), tx, cy, tw, 0xFFEAD8BE, 0.7f) + 3;
		}

		if (meu) {
			g.fill(tx, cy, tx + tw, cy + 1, BORDA);
			cy += 3;
			for (JsonElement el : estado.getAsJsonArray("golpes")) {
				final JsonObject gp = el.getAsJsonObject();
				final Elemento e = elemento(gp.get("elemento").getAsString());
				texto(g, gp.get("nome").getAsString(), tx, cy, e == null ? TEXTO : 0xFF000000 | e.cor, 0.8f);
				final String info = categoria(gp.get("categoria").getAsString())
						+ (gp.get("poder").getAsInt() > 0 ? " · Poder " + gp.get("poder").getAsInt() : "") + " · "
						+ gp.get("energia").getAsInt() + " EN";
				texto(g, info, tx + tw - larguraTexto(info, 0.65f), cy + 0.5f, SUAVE, 0.65f);
				cy += 8;
				cy = paragrafo(g, gp.get("descricao").getAsString(), tx + 4, cy, tw - 4, 0xFFE0CCAE, 0.65f) + 2;
				if (cy > y + h - 6)
					break;
			}
		} else {
			// golpes que o jogador já viu o selvagem usar nesta Rinha; os outros continuam um mistério
			final JsonArray vistos = lado.has("golpesVistos") ? lado.getAsJsonArray("golpesVistos") : new JsonArray();
			final int total = lado.has("totalGolpes") ? lado.get("totalGolpes").getAsInt() : 5;
			g.fill(tx, cy, tx + tw, cy + 1, BORDA);
			cy += 3;
			final String titulo = "Golpes que você já viu";
			texto(g, titulo, tx, cy, DESTAQUE, 0.8f);
			final String cont = vistos.size() + " de " + total;
			texto(g, cont, tx + tw - larguraTexto(cont, 0.65f), cy + 0.5f, SUAVE, 0.65f);
			cy += 9;
			for (JsonElement el : vistos) {
				final JsonObject gp = el.getAsJsonObject();
				final Elemento e = elemento(gp.get("elemento").getAsString());
				texto(g, gp.get("nome").getAsString(), tx, cy, e == null ? TEXTO : 0xFF000000 | e.cor, 0.8f);
				final String info = categoria(gp.get("categoria").getAsString())
						+ (gp.get("poder").getAsInt() > 0 ? " · Poder " + gp.get("poder").getAsInt() : "") + " · "
						+ gp.get("energia").getAsInt() + " EN";
				texto(g, info, tx + tw - larguraTexto(info, 0.65f), cy + 0.5f, SUAVE, 0.65f);
				cy += 8;
				cy = paragrafo(g, gp.get("descricao").getAsString(), tx + 4, cy, tw - 4, 0xFFE0CCAE, 0.65f) + 2;
				if (cy > y + h - 20)
					break;
			}
			for (int i = vistos.size(); i < total && cy <= y + h - 20; i++) {
				caixa(g, tx, cy, tw, 9, 0x18FFEBCC);
				texto(g, "???", tx + 4, cy + 1.5f, APAGADO, 0.7f);
				texto(g, "ainda não usado", tx + tw - larguraTexto("ainda não usado", 0.6f) - 4, cy + 2, APAGADO, 0.6f);
				cy += 11;
			}
			cy += 2;
			paragrafo(g, vistos.size() < total ? "Ele vai revelando os golpes conforme luta. Atributos e IVs só aparecem depois da captura."
					: "Você já viu todos os golpes dele! Atributos e IVs só aparecem depois da captura.", tx, cy, tw, SUAVE, 0.65f);
		}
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

	private void comoJogar(GuiGraphics g, int x, int y, int w, int h) {
		final String[][] itens = {
				{ "Turnos", "Você escolhe uma ação e o adversário também. O galeto mais rápido age primeiro." },
				{ "RINHA (1)", "Escolha um golpe. Passe o mouse para ler o que ele faz. Golpes fortes gastam mais energia." },
				{ "Energia", "Todo galeto começa com 100. Volta +20 por rodada. Concentração não gasta nada e dá +35." },
				{ "Pena de Ritmo", "Usar Concentração dá uma Pena de Ritmo (vale 2 turnos): no ataque, +12% de dano; na guarda, +15 de energia se acertar." },
				{ "Mira", "Depois de escolher o golpe, escolha onde acertar: Cabeça, Asas, Tronco ou Pernas. Cada golpe ali enche a pressão: com 50 a região fica exposta (+15% de dano), com 100 ela rompe e o alvo perde força. O Tronco nunca erra." },
				{ "Guarda", "Em segredo, proteja uma região. Se o inimigo mirar nela, você leva só 65% do dano; se mirar em outra, 110%. Na dúvida, deixe neutra." },
				{ "Elementos", "Cada elemento é forte contra alguns e fraco contra outros. Aprenda jogando: as mensagens avisam quando é super eficaz." },
				{ "Estados", "Queimadura, Envenenamento e Afogamento ficam até a Concentração curar ou o galeto sair da Rinha." },
				{ "GALETOS (2)", "Trocar gasta o turno; quem entra começa com 100 de energia. Até 3 galetos lutam por Rinha." },
				{ "ITENS (3)", "A Pena de Captura funciona melhor quando o HP do selvagem está baixo." },
				{ "FUGIR (4)", "Contra galetos selvagens, a fuga sempre funciona." } };
		int cy = y;
		for (String[] it : itens) {
			texto(g, it[0], x, cy, DESTAQUE, 0.8f);
			cy = paragrafo(g, it[1], x + 70, cy, w - 70, 0xFFF2E2C8, 0.7f) + 3;
			if (cy > y + h - 4)
				break;
		}
	}

	// ================================================================== entrada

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
		final int w = Math.min(width - 30, 300), h = 150, x = (width - w) / 2, y = (height - h) / 2 - 10;
		cartao(g, x, y, w, h, 0xF52B1B13, DESTAQUE);
		// faixa do título com o galo
		caixa(g, x + 6, y + 6, w - 12, 20, 0xE07A5410);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 10, y + 8, 16, 16);
		g.drawString(font, "Bem-vindo à Rinha!", x + 30, y + 12, 0xFFFFF0C0, true);
		final String[][] passos = {
				{ "1", "garras", "Toque em RINHA e escolha um golpe. Passe o mouse para ler o que cada um faz." },
				{ "2", "galo", "Escolha onde mirar. O Tronco nunca erra; as outras partes valem mais." },
				{ "3", "bolsa", "Golpes gastam energia (EN). Sem energia? Use Concentração para recuperar." } };
		int cy = y + 34;
		for (String[] ps : passos) {
			caixa(g, x + 10, cy, 14, 14, DESTAQUE);
			g.drawString(font, ps[0], x + 17 - font.width(ps[0]) / 2, cy + 3, 0xFF2B1B13, false);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + ps[1]), x + 28, cy - 1, 16, 16);
			paragrafo(g, ps[2], x + 48, cy + 1, w - 58, TEXTO, 0.8f);
			cy += 24;
		}
		paragrafo(g, "Dúvidas? Aperte D a qualquer momento para ver os Detalhes e o guia \"Como jogar\".", x + 10, cy + 2, w - 20, SUAVE, 0.7f);
		final String ok = "Vamos lá!";
		final int bw = font.width(ok) + 24, bx = x + (w - bw) / 2, by = y + h - 22;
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
