package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static br.galetocraft.client.tela.RinhaSilhueta.misturar;

/**
 * A plaquinha de madeira que flutua em cima de cada galeto: a cara, o nome, o nível e a barra de vida; na do jogador, também o fôlego.
 * Ela acompanha o lugar do galeto na tela, para onde quer que a câmera olhe, sem tapar os painéis, o outro galeto nem a outra plaquinha; se
 * ele sai de vista, ela espera na borda.
 */
final class RinhaPlacas {
	/** Um retângulo da tela. */
	record Caixa(int x, int y, int w, int h) {
		boolean bate(Caixa o) {
			return x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h;
		}
	}

	private static final int CARA = 21, MENOR = 92, MAIOR = 146, BORDA = 4, SINAIS = 15, AVISO = 17, VAI_USAR = 18;
	private static final int FITA_DESCE_MS = 170, FITA_A = 14;

	/** Uma plaquinha: o tamanho dela neste quadro e onde está. */
	private static final class Placa {
		int largura, altura, emCima, embaixo;
		/** O canto de cima à esquerda do bloco inteiro (com a flâmula e os sinais), devagar até onde ele deve ficar. */
		double x = Double.NaN, y;
		/** Onde o galeto está na tela. */
		double ancoraX, ancoraY;

		int bloco() {
			return emCima + altura + embaixo;
		}
	}

	/** O que um golpe tirou ou uma cura devolveu, subindo da cabeça do galeto. */
	private record Numero(boolean adversario, String texto, int cor, long desde) {}

	private static final long SOBE = 1300;
	private final List<Numero> numeros = new ArrayList<>();

	private final TelaRinha tela;
	private final Placa minha = new Placa(), dele = new Placa();
	private long antes;

	// animação das barras
	private double hpMeuVisto = -1, hpDeleVisto = -1, rastroMeu = -1, rastroDele = -1, enVisto = -1;
	private String especieMeuVisto = "";

	RinhaPlacas(TelaRinha tela) {
		this.tela = tela;
	}

	private JsonObject lado(boolean adversario) {
		return tela.estado.getAsJsonObject(adversario ? "adv" : "meu");
	}

	private JsonArray bando(boolean adversario) {
		return tela.estado.getAsJsonArray(adversario ? "equipeAdv" : "equipe");
	}

	// ---------------------------------------------------------------- onde

	/** As duas plaquinhas, fora do caminho do que já ocupa a tela: {@code emCima} fica no alto dela, {@code embaixo} no pé. */
	void desenhar(GuiGraphics g, Font font, List<Caixa> emCima, List<Caixa> embaixo, int mx, int my) {
		animarBarras(lado(false), lado(true));
		medir(font, minha, false);
		medir(font, dele, true);
		final long agora = System.nanoTime();
		final double dt = antes == 0 ? 1 : Math.min(0.1, (agora - antes) / 1e9);
		antes = agora;
		mirar(minha, false);
		mirar(dele, true);
		final double[] a = lugar(minha, emCima, embaixo), b = lugar(dele, emCima, embaixo);
		separar(a, b);
		// ao se afastarem, uma delas pode ter ido parar em cima do clima ou da Torcida
		descer(minha, a, emCima);
		descer(dele, b, emCima);
		andar(minha, a, dt);
		andar(dele, b, dt);
		// a de quem está mais longe primeiro
		placa(g, font, dele, true, mx, my);
		placa(g, font, minha, false, mx, my);
		numeros(g, font);
	}

	void numero(boolean adversario, String texto, int cor) {
		numeros.add(new Numero(adversario, texto, cor, System.currentTimeMillis()));
	}

	/** Os números, bem grandes, na frente de tudo: quem olha de qualquer ângulo vê quanto foi. */
	private void numeros(GuiGraphics g, Font font) {
		final long agora = System.currentTimeMillis();
		numeros.removeIf(n -> agora - n.desde > SOBE);
		for (Numero n : numeros) {
			final long t = agora - n.desde;
			final Placa p = n.adversario ? dele : minha;
			final int esc = t < 110 ? 4 : t < SOBE - 250 ? 3 : 2, w = font.width(n.texto) * esc;
			final double sobe = 26 * (1 - Math.pow(1 - t / (double) SOBE, 3));
			final int x = (int) Math.clamp(p.ancoraX - w / 2.0, 2.0, Math.max(2.0, tela.width - 2.0 - w)), y = (int) Math.clamp(p.ancoraY + 34 - sobe, 24.0, Math.max(24.0, tela.height - 70.0));
			tela.textoImpresso(g, n.texto, x, y, n.cor, 0xFF000000, 0xFF1A0E07, esc);
		}
	}

	private void medir(Font font, Placa p, boolean adversario) {
		final JsonObject l = lado(adversario);
		final String nv = nivel(l);
		p.largura = Math.clamp(CARA + 13 + font.width(l.get("nome").getAsString()) + 4 + font.width(nv), MENOR, MAIOR);
		p.altura = adversario ? 27 : 32;
		p.emCima = titulo(font, adversario, MAIOR).isEmpty() ? 0 : 10;
		p.embaixo = (temSinais(adversario) ? SINAIS : 2) + (adversario && tela.estado.has("treino") ? 14 : 0) + (l.has("chefe") && l.getAsJsonObject("chefe").has("aviso") ? AVISO : 0)
				+ (l.has("vaiUsar") ? VAI_USAR : 0);
	}

	private boolean temSinais(boolean adversario) {
		final JsonObject l = lado(adversario);
		return l.has("agrado") || !l.get("estado").getAsString().isEmpty() || !l.getAsJsonArray("efeitos").isEmpty() || bando(adversario).size() > 1;
	}

	/** Acha o galeto na tela. Atrás da câmera, ele fica na borda do lado em que está. */
	private void mirar(Placa p, boolean adversario) {
		final Minecraft mc = Minecraft.getInstance();
		final Vec3 onde = tela.camara.cabeca(adversario);
		final Camera c = mc.gameRenderer.getMainCamera();
		if (onde == null || !c.isInitialized()) {
			p.ancoraX = tela.width * (adversario ? 0.7 : 0.3);
			p.ancoraY = tela.height * 0.35;
			return;
		}
		final Vector3f v = onde.subtract(c.position()).toVector3f();
		if (v.dot(c.forwardVector()) < 0.05f) {
			p.ancoraX = v.dot(c.leftVector()) > 0 ? 0 : tela.width;
			p.ancoraY = tela.height * 0.4;
			return;
		}
		final Vec3 q = mc.gameRenderer.projectPointToScreen(onde);
		p.ancoraX = Math.clamp((q.x + 1) / 2 * tela.width, -200.0, tela.width + 200.0);
		p.ancoraY = Math.clamp((1 - q.y) / 2 * tela.height, -200.0, tela.height + 200.0);
	}

	private double[] lugar(Placa p, List<Caixa> emCima, List<Caixa> embaixo) {
		final double x = Math.clamp(p.ancoraX - p.largura / 2.0, BORDA, Math.max(BORDA, tela.width - BORDA - p.largura));
		double y = Math.clamp(p.ancoraY - p.bloco(), BORDA, Math.max(BORDA, tela.height - BORDA - p.bloco()));
		for (Caixa c : embaixo)
			if (bate(x, y, p, c))
				y = Math.max(BORDA, c.y - 3 - p.bloco());
		final double[] onde = { x, y };
		descer(p, onde, emCima);
		return onde;
	}

	private static void descer(Placa p, double[] onde, List<Caixa> emCima) {
		for (Caixa c : emCima)
			if (bate(onde[0], onde[1], p, c))
				onde[1] = c.y + c.h + 3;
	}

	private static boolean bate(double x, double y, Placa p, Caixa c) {
		return x < c.x + c.w + 2 && c.x - 2 < x + p.largura && y < c.y + c.h + 2 && c.y - 2 < y + p.bloco();
	}

	/** Uma em cima da outra: cada uma cede metade para o seu lado; se a borda não deixa, a de baixo desce. */
	private void separar(double[] a, double[] b) {
		if (a[1] >= b[1] + dele.bloco() || b[1] >= a[1] + minha.bloco())
			return;
		final boolean minhaAntes = minha.ancoraX <= dele.ancoraX;
		final double[] e = minhaAntes ? a : b, d = minhaAntes ? b : a;
		final int le = minhaAntes ? minha.largura : dele.largura, ld = minhaAntes ? dele.largura : minha.largura;
		final double falta = e[0] + le + 4 - d[0];
		if (falta <= 0)
			return;
		e[0] = Math.max(BORDA, e[0] - falta / 2);
		d[0] = Math.min(tela.width - BORDA - ld, Math.max(d[0], e[0] + le + 4));
		e[0] = Math.max(BORDA, Math.min(e[0], d[0] - 4 - le));
	}

	private static void andar(Placa p, double[] para, double dt) {
		if (Double.isNaN(p.x)) {
			p.x = para[0];
			p.y = para[1];
			return;
		}
		final double k = 1 - Math.exp(-16 * dt);
		// menos de um ponto não vale o tremor
		if (Math.abs(para[0] - p.x) > 0.8)
			p.x += (para[0] - p.x) * k;
		if (Math.abs(para[1] - p.y) > 0.8)
			p.y += (para[1] - p.y) * k;
	}

	/** O retângulo da plaquinha, sem a flâmula nem os sinais (para os testes). */
	Caixa caixa(boolean adversario) {
		final Placa p = adversario ? dele : minha;
		return new Caixa((int) Math.round(p.x), (int) Math.round(p.y) + p.emCima, p.largura, p.altura);
	}

	/** Onde o galeto está na tela (para os testes). */
	double[] ancora(boolean adversario) {
		final Placa p = adversario ? dele : minha;
		return new double[] { p.ancoraX, p.ancoraY };
	}

	// ---------------------------------------------------------------- a plaquinha

	private static String nivel(JsonObject lado) {
		return Textos.s("tela.nivel", lado.get("nivel").getAsInt());
	}

	/** Na flâmula em cima da plaquinha: quem desafia, ou o nome de guerra do galeto. */
	private String titulo(Font font, boolean adversario, int largura) {
		final JsonObject l = lado(adversario);
		if (adversario && tela.estado.has("desafio")) {
			final JsonObject d = tela.estado.getAsJsonObject("desafio");
			final String nome = d.get("nome").getAsString();
			return LivroAntigo.caber(font, font.width(nome) <= largura ? nome : d.get("curto").getAsString(), largura);
		}
		if (!l.has("apelido"))
			return "";
		final String completo = l.get("nomeCompleto").getAsString();
		return LivroAntigo.caber(font, font.width(completo) <= largura ? completo : l.get("apelido").getAsString(), largura);
	}

	private void placa(GuiGraphics g, Font font, Placa p, boolean adversario, int mx, int my) {
		final JsonObject lado = lado(adversario);
		final int w = p.largura, h = p.altura, y = (int) Math.round(p.y) + p.emCima;
		int x = (int) Math.round(p.x);
		final long agora = System.currentTimeMillis();
		if (agora < tela.tremeAte(adversario))
			x += (int) (Math.sin(agora / 18.0) * 2);
		final String titulo = titulo(font, adversario, w - 16);
		if (!titulo.isEmpty()) {
			final int tl = font.width(titulo) + 10;
			tela.flamula(g, adversario ? x + w - tl - 5 : x + 5, y - 9, tl, 12, adversario ? 0xFF9E2A22 : 0xFF2F6B3A, titulo);
		}
		TelaRinha.tabua(g, x, y, w, h, adversario);

		// a cara, numa moldura com a cor do elemento, e o desenho do elemento no canto dela
		final JsonArray els = lado.getAsJsonArray("elementos");
		final Elemento e0 = els.isEmpty() ? null : TelaRinha.elemento(els.get(0).getAsString());
		final int ry = y + (h - CARA) / 2, rx = adversario ? x + w - CARA - 3 : x + 3;
		g.fill(rx, ry, rx + CARA, ry + CARA, 0xFF1A0E07);
		g.renderOutline(rx, ry, CARA, CARA, e0 == null ? TelaRinha.DESTAQUE : 0xFF000000 | e0.cor);
		TelaBase.figura(g, lado.get("especie").getAsString(), rx + 1, ry + 1, CARA - 2, -1);
		int ey = ry + CARA - 7;
		for (JsonElement el : els) {
			final Elemento e = TelaRinha.elemento(el.getAsString());
			final String sp = e == null ? null : LivroAntigo.spriteElemento(e);
			if (sp == null)
				continue;
			final int ex = adversario ? rx - 3 : rx + CARA - 7;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, ey, 10, 10);
			tela.dica(g, mx, my, ex, ey, 10, 10, e.nome(Textos.Lingua.daTela()));
			ey -= 10;
		}

		// o nome e o nível, e embaixo a vida
		final int tx = adversario ? x + 5 : x + CARA + 8, tw = w - CARA - 13;
		int cy = y + 4;
		final String nv = nivel(lado);
		g.drawString(font, nv, tx + tw - font.width(nv), cy, TelaRinha.DESTAQUE, true);
		g.drawString(font, LivroAntigo.caber(font, lado.get("nome").getAsString(), tw - font.width(nv) - 3), tx, cy, TelaRinha.TEXTO, true);
		cy += 11;
		final int hpMax = Math.max(1, lado.get("hpMax").getAsInt()), hp = lado.get("hp").getAsInt(), alta = adversario ? 8 : 9;
		final double visto = (adversario ? hpDeleVisto : hpMeuVisto) / hpMax, rastro = Math.max(0, adversario ? rastroDele : rastroMeu) / hpMax;
		final int[] barra = barraGrossa(g, tx, cy, tw, alta, visto, rastro, TelaRinha.corHp(visto));
		if (lado.has("chefe"))
			doChefe(g, font, lado.getAsJsonObject("chefe"), barra, cy, alta, x, y + h + (temSinais(true) ? SINAIS : 0), w, mx, my);
		if (!adversario) {
			final String n = hp + "/" + hpMax;
			g.drawString(font, n, tx + (tw - font.width(n)) / 2, cy + 1, 0xFFFFFFFF, true);
		}
		tela.dica(g, mx, my, tx, cy, tw, alta, Textos.s("atributo.hp") + " " + (adversario ? Math.round(100.0 * hp / hpMax) + "%" : hp + "/" + hpMax),
				adversario ? Textos.s("rinha.tela.vigor.adversario") : Textos.s("rinha.tela.vigor.meu", hp, hpMax));
		if (!adversario) {
			// fôlego: dez grãos de milho
			cy += alta + 1;
			final int cheios = (int) Math.round(enVisto / 10.0);
			for (int i = 0; i < 10; i++) {
				final int px = tx + i * tw / 10, pw = (i + 1) * tw / 10 - i * tw / 10 - 1;
				g.fill(px, cy, px + pw, cy + 4, 0xFF1A0E07);
				if (i < cheios) {
					g.fill(px, cy, px + pw, cy + 4, TelaRinha.ENERGIA);
					g.fill(px, cy, px + pw, cy + 1, 0x60FFFFFF);
				}
			}
			tela.dica(g, mx, my, tx, cy, tw, 5, Textos.s("rinha.tela.folego") + " " + lado.get("energia").getAsInt(), Textos.s("rinha.tela.folego.dica", Regras.ENERGIA_CONCENTRACAO));
		}
		sinais(g, font, lado, bando(adversario), adversario, x, y + h + 2, w, mx, my);
		if (lado.has("vaiUsar"))
			vaiUsar(g, font, lado.getAsJsonObject("vaiUsar"), x, y + h + p.embaixo - VAI_USAR, w, mx, my);
		fitaDaPassiva(g, font, adversario, x, y + h, w);
	}

	/** Embaixo da plaquinha, só o que há para mostrar: o que ele leva, o estado, os efeitos e as figuras do bando. */
	private void sinais(GuiGraphics g, Font font, JsonObject lado, JsonArray equipe, boolean adversario, int x, int y, int w, int mx, int my) {
		int sx = x + 2;
		if (lado.has("agrado")) {
			tela.itens.medalha(g, font, lado, sx - 2, y - 2, mx, my);
			sx += Medalha.LADO;
		}
		final String doenca = lado.get("estado").getAsString();
		final Textos.Lingua lingua = Textos.Lingua.daTela();
		if (!doenca.isEmpty()) {
			final String est = Nomes.estadoCurto(lingua, doenca);
			final int sw = font.width(est) + 6;
			g.fill(sx, y, sx + sw, y + 12, 0xD08A1A14);
			g.drawString(font, est, sx + 3, y + 2, 0xFFFFD8C8, true);
			tela.dica(g, mx, my, sx, y, sw, 12, Nomes.estado(lingua, doenca), lado.get("estadoDescricao").getAsString());
			sx += sw + 2;
		}
		final JsonArray efeitos = lado.getAsJsonArray("efeitos");
		if (!efeitos.isEmpty()) {
			g.fill(sx, y, sx + 12, y + 12, 0xA0140A04);
			g.drawString(font, "✦", sx + 3, y + 2, TelaRinha.DESTAQUE, true);
			final List<String> ls = new ArrayList<>();
			ls.add(Textos.s("rinha.tela.efeitos"));
			for (JsonElement ef : efeitos)
				ls.add("· " + ef.getAsString());
			tela.dica(g, mx, my, sx, y, 12, 12, ls.toArray(String[]::new));
			tela.lugar(adversario ? "efeitos_adv" : "efeitos_meu", sx, y, 12, 12);
			sx += 14;
		}
		if (equipe.size() > 1)
			for (int i = 0; i < equipe.size() && sx + 13 <= x + w + 16; i++, sx += 14) {
				final JsonObject m = equipe.get(i).getAsJsonObject();
				final boolean caiu = m.get("hp").getAsInt() <= 0;
				g.fill(sx, y, sx + 13, y + 13, 0xA0140A04);
				TelaBase.figura(g, m.get("especie").getAsString(), sx + 1, y + 1, 11, caiu ? 0xFF5A4A40 : -1);
				if (caiu)
					g.drawString(font, "✕", sx + 4, y + 3, TelaRinha.VERMELHO, true);
				if (m.get("ativo").getAsBoolean())
					g.renderOutline(sx, y, 13, 13, TelaRinha.DESTAQUE);
				if (!adversario && m.has("nome"))
					tela.dica(g, mx, my, sx, y, 13, 13, Textos.s("rinha.tela.nome_nivel", m.get("nome").getAsString(), m.get("nivel").getAsInt()),
							Textos.s("atributo.hp") + " " + m.get("hp").getAsInt() + " / " + m.get("hpMax").getAsInt() + RinhaItens.leva(m));
			}
		if (adversario && tela.estado.has("treino")) {
			// treino com Mestre: o golpe que ele ensina e se a demonstração já valeu
			final JsonObject treino = tela.estado.getAsJsonObject("treino");
			final boolean ok = treino.get("demonstrado").getAsBoolean();
			final String golpe = treino.get("golpe").getAsString(), txt = LivroAntigo.caber(font, ok ? "✔ " + golpe : Textos.s("rinha.tela.ensina", golpe), w - 8);
			final int ty = y + (temSinais(true) ? SINAIS - 1 : 0), tl = font.width(txt) + 8;
			g.fill(x + w - tl, ty, x + w, ty + 12, 0xA0140A04);
			g.drawString(font, txt, x + w - tl + 4, ty + 2, ok ? 0xFFB8F0A0 : 0xFFFFE2C0, true);
			tela.dica(g, mx, my, x + w - tl, ty, tl, 12, Textos.s("rinha.tela.treino", golpe),
					Textos.s("rinha.tela.treino." + (treino.get("ofensivo").getAsBoolean() ? ok ? "ja.levou" : "precisa.levar" : ok ? "ja.viu" : "precisa.ver"),
							treino.get("aprendiz").getAsString()));
		}
	}

	/** O que ele vai fazer nesta rodada, pendurado na plaquinha dele: a lente da Luneta (ou o Disco Riscado), o elemento e o nome do golpe. */
	private void vaiUsar(GuiGraphics g, Font font, JsonObject j, int x, int y, int w, int mx, int my) {
		final boolean golpe = j.has("id"), forte = golpe && j.get("vantagem").getAsInt() > 0;
		final String txt = LivroAntigo.caber(font, golpe ? j.get("nome").getAsString() : Textos.s(j.has("troca") ? "rinha.tela.vai_usar.troca" : "rinha.tela.vai_usar.quieto"), MAIOR);
		final Elemento e = golpe ? TelaRinha.elemento(j.get("elemento").getAsString()) : null;
		final String sp = e == null ? null : LivroAntigo.spriteElemento(e);
		final int icone = sp == null ? 0 : 12, pw = 18 + icone + font.width(txt) + (forte ? 11 : 0) + 5, px = Math.clamp(x + w - pw, 2, Math.max(2, tela.width - 2 - pw)), a = 14;
		g.fill(px + 5, y + 1, px + pw + 1, y + a + 2, 0xFF1A0E07);
		g.fill(px + 6, y + 2, px + pw, y + a + 1, forte ? 0xFF7E2018 : 0xFF3A2A1C);
		g.fill(px + 6, y + 2, px + pw, y + 3, 0x40FFFFFF);
		// a lente: aro de latão, vidro azul e um brilho que passa
		final int cx = px + 8, cy = y + 8;
		for (int i = -8; i < 8; i++) {
			final int fora = (int) Math.round(Math.sqrt(64 - (i + 0.5) * (i + 0.5))), meio = Math.abs(i + 0.5) < 6 ? (int) Math.round(Math.sqrt(36 - (i + 0.5) * (i + 0.5))) : 0;
			g.fill(cx - fora, cy + i, cx + fora, cy + i + 1, 0xFF1A0E07);
			g.fill(cx - fora + 1, cy + i, cx + fora - 1, cy + i + 1, i < 0 ? 0xFFE8B84A : 0xFFB9852A);
			if (meio > 0)
				g.fill(cx - meio, cy + i, cx + meio, cy + i + 1, 0xFF24465A);
		}
		final int brilho = (int) (System.currentTimeMillis() / 90 % 26) - 6;
		for (int i = -4; i < 4; i++)
			if (Math.abs(brilho - i) < 5)
				g.fill(cx + brilho - i - 1, cy + i, cx + brilho - i + 1, cy + i + 1, 0x90DDF4FF);
		g.fill(cx - 3, cy - 4, cx - 1, cy - 2, 0xFFDDF4FF);
		if (sp != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), px + 18, y + 3, 10, 10);
		g.drawString(font, txt, px + 18 + icone, y + 4, forte ? 0xFFFFD8C8 : 0xFFFFF0D8, true);
		if (forte)
			TelaRinha.seta(g, px + pw - 11, y + 5, true, 0xFFFF9A7A);
		tela.lugar("vai_usar", px, y, pw, a + 2);
		tela.dica(g, mx, my, px, y, pw, a + 2, Textos.s("rinha.tela.vai_usar", txt), golpe ? j.get("descricao").getAsString() : "");
	}

	/** A barra de vida, com o rastro claro do que acabou de sair. Devolve onde ela começa e quanto mede. */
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

	/** A passiva agiu: a fita com o nome dela desce de trás da plaquinha de quem a tem, espera e volta. */
	private void fitaDaPassiva(GuiGraphics g, Font font, boolean adversario, int x, int pe, int w) {
		final String nome = tela.fitaDaPassiva(adversario);
		if (nome == null)
			return;
		final double fora = Math.min(1, tela.fitaMeio(adversario) / (double) FITA_DESCE_MS);
		final String txt = LivroAntigo.caber(font, "◆ " + nome, tela.width / 2 - 20);
		final int fw = font.width(txt) + 10, fx = Math.clamp(x + (w - fw) / 2, 2, Math.max(2, tela.width - 2 - fw));
		g.enableScissor(fx, pe, fx + fw, pe + FITA_A);
		tela.flamula(g, fx, pe - FITA_A + (int) Math.round(FITA_A * fora), fw, FITA_A, 0xFF8A5A14, txt);
		g.disableScissor();
	}

	/** O que é só de chefe: os riscos que nenhum golpe passa, na barra, e a tabuleta com o que vale agora, pendurada na plaquinha. */
	private void doChefe(GuiGraphics g, Font font, JsonObject chefe, int[] barra, int yBarra, int alta, int x, int y, int w, int mx, int my) {
		for (JsonElement r : chefe.getAsJsonArray("riscos")) {
			final int rx = barra[0] + (int) Math.round(barra[1] * r.getAsDouble());
			g.fill(rx - 1, yBarra, rx + 2, yBarra + alta, 0xFF1A0E07);
			g.fill(rx, yBarra, rx + 1, yBarra + alta, 0xFFFFE9A8);
		}
		if (!chefe.has("aviso"))
			return;
		final boolean cuidado = chefe.get("cuidado").getAsBoolean();
		final String txt = LivroAntigo.caber(font, chefe.get("aviso").getAsString(), MAIOR);
		final int pw = font.width(txt) + 12, py = y + 4;
		int px = x + (w - pw) / 2;
		// a tabuleta é mais larga que a plaquinha: se a do meu galeto está do lado, ela chega para lá em vez de ficar tapada
		final Caixa c = caixa(false);
		if (c.y < py + 13 && py < c.y + c.h)
			px = minha.ancoraX <= dele.ancoraX ? Math.max(px, c.x + c.w + 3) : Math.min(px, c.x - 3 - pw);
		px = Math.clamp(px, 2, Math.max(2, tela.width - 2 - pw));
		for (int cx : new int[] {px + 6, px + pw - 8})
			g.fill(cx, y, cx + 2, py, 0xFF6B4A24);
		g.fill(px - 1, py - 1, px + pw + 1, py + 13, 0xFF1A0E07);
		g.fill(px, py, px + pw, py + 12, cuidado ? 0xFF9E2A22 : 0xFF2F6B3A);
		g.fill(px, py, px + pw, py + 1, 0x50FFFFFF);
		g.drawString(font, txt, px + 6, py + 2, 0xFFFFF0D8, true);
		if (!chefe.getAsJsonArray("riscos").isEmpty())
			tela.dica(g, mx, my, px, py, pw, 12, chefe.get("aviso").getAsString(), Textos.s("rinha.tela.riscos"));
	}

	private void animarBarras(JsonObject meu, JsonObject adv) {
		final double hm = meu.get("hp").getAsInt(), ha = adv.get("hp").getAsInt(), en = meu.get("energia").getAsInt();
		if (!meu.get("especie").getAsString().equals(especieMeuVisto) || hpMeuVisto < 0) {
			especieMeuVisto = meu.get("especie").getAsString();
			hpMeuVisto = rastroMeu = hm;
		}
		if (hpDeleVisto < 0)
			hpDeleVisto = rastroDele = ha;
		if (enVisto < 0)
			enVisto = en;
		hpMeuVisto += (hm - hpMeuVisto) * 0.12;
		hpDeleVisto += (ha - hpDeleVisto) * 0.12;
		enVisto += (en - enVisto) * 0.15;
		// o "rastro" claro desce mais devagar, mostrando quanto foi perdido
		rastroMeu = hm > rastroMeu ? hm : rastroMeu + (hpMeuVisto - rastroMeu) * 0.04;
		rastroDele = ha > rastroDele ? ha : rastroDele + (hpDeleVisto - rastroDele) * 0.04;
	}
}
