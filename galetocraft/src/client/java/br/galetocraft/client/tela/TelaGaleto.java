package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Ficha completa de um galeto capturado, como uma página dupla do livro antigo do Galetário (pedido do dono,
 * 21/11): à esquerda a prancha com o modelo 3D de frente, nome e nome de guerra, elementos, sexo, a história dele (de onde
 * veio, em que dia, quantas Rinhas), passiva, peso e ala; à direita,
 * escritos a tinta, nível e XP, os 6 atributos (com SG = Sangue e TP = Têmpera) e os golpes que ele leva para a Rinha
 * (fita "Golpes" abre a escolha).
 * Esc ou a fita "Voltar" voltam para a tela de onde veio (Galetário ou Bando).
 */
public class TelaGaleto extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, PERGAMINHO = LivroAntigo.PERGAMINHO;
	/** Sangue em tinta vermelha; Têmpera em tinta bronze. */
	private static final int COR_SANGUE = 0xFFA82018, COR_TEMPERA = 0xFF8A5A18;
	/** Referência das barras de atributo (o maior atributo-base de Mítico/Lendário ×1,5 fica perto disto). */
	private static final double ATRIBUTO_REF = 300.0;

	private final Screen pai;
	private final EquipeTreinador.Guardado galeto;
	private int[] fitaVoltar, fitaGolpes;
	/** Arrastar o modelo 3D gira o galeto. */
	private final GiroModelo giro = new GiroModelo();

	public TelaGaleto(Screen pai, EquipeTreinador.Guardado galeto) {
		super(Component.literal("Galeto"));
		this.pai = pai;
		this.galeto = galeto;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	/** Cor do elemento escurecida como tinta, para ler bem no pergaminho. */
	private static int tinta(Elemento e) {
		return e == null || e == Elemento.NEUTRO ? TINTA_SUAVE : LivroAntigo.misturar(0xFF000000 | e.cor, TINTA, 0.35);
	}

	private static String spriteElemento(Elemento e) {
		return switch (e) {
			case FOGO -> "fogo";
			case AGUA -> "agua";
			case PLANTA -> "planta";
			case TERRA -> "terra";
			case AR -> "ar";
			case ELETRICO -> "eletrico";
			default -> null;
		};
	}

	private static String nomeAtributo(Atributo a) {
		return switch (a) {
			case HP -> Nomes.VIGOR;
			case ATAQUE_FISICO -> "Ataque Físico";
			case ATAQUE_MAGICO -> "Ataque Mágico";
			case DEFESA_FISICA -> "Defesa Física";
			case DEFESA_MAGICA -> "Defesa Mágica";
			case VELOCIDADE -> Nomes.AGILIDADE;
		};
	}

	private static String categoria(String c) {
		if (c == null)
			return "Suporte";
		return Character.toUpperCase(c.charAt(0)) + c.substring(1);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final DadosGaletocraft d = DadosGaletocraft.get();
		final EquipeTreinador.Guardado galeto = atual();
		final Especie esp = d.especie(galeto.especie());
		final Individuo ind = galeto.individuo();
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, "Galetário");

		// fita "Voltar" no topo
		final String voltar = "‹ Voltar";
		final int fw = font.width(voltar) + 12, fx = lv.pd() - 6 - fw;
		final boolean sobreVoltar = mx >= fx && mx < fx + fw && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, fx, lv.y() + 2, fw, sobreVoltar ? 17 : 15, LivroAntigo.FITA_VERMELHA, voltar, sobreVoltar);
		fitaVoltar = new int[] { fx, lv.y() + 2, fw, 20 };
		// fita "Golpes": escolher o que ele leva para a Rinha
		final String txtGolpes = "Golpes";
		final int gw = font.width(txtGolpes) + 12, gx = fx - 4 - gw;
		final boolean sobreGolpes = mx >= gx && mx < gx + gw && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, gx, lv.y() + 2, gw, sobreGolpes ? 17 : 15, LivroAntigo.FITA_VERDE, txtGolpes, sobreGolpes);
		fitaGolpes = new int[] { gx, lv.y() + 2, gw, 20 };
		final List<FormattedCharSequence> dica = new ArrayList<>();
		fitasDosLacos(g, gx - 4, lv.y() + 2, mx, my, dica);

		if (esp == null) {
			g.drawString(font, "Espécie desconhecida: " + galeto.especie(), lv.pe() + 8, lv.py() + 8, TINTA, false);
			return;
		}
		paginaEsquerda(g, esp, ind, galeto.memoria(), lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		paginaDireita(g, d, esp, ind, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		final String pag = String.format("%03d", esp.numero());
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, "Nº " + pag);
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, esp.nome());
		if (!dica.isEmpty())
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	/** As fitas "Compadre" e "Soltar", da direita para a esquerda a partir de {@code fim}. */
	private void fitasDosLacos(GuiGraphics g, int fim, int y, int mx, int my, List<FormattedCharSequence> dica) {
		fitasLacos.clear();
		final EquipeTreinador eq = minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
		if (eq.achar(galeto.id()) == null)
			return;
		final boolean noBando = eq.equipe().stream().anyMatch(q -> q.id().equals(galeto.id()));
		int x = fim;
		for (String nome : new String[] { "compadres", "mato" }) {
			final String txt = Textos.s(nome + ".fita");
			final boolean pode = noBando || nome.equals("mato");
			final int w = font.width(txt) + 12;
			x -= w;
			final boolean sobre = Galinheiro.sobre(mx, my, x, y, w, 20);
			LivroAntigo.fita(g, font, x, y, w, sobre && pode ? 17 : pode ? 15 : 12, !pode ? 0xFF6A5A44 : nome.equals("mato") ? 0xFF6A4526 : LivroAntigo.FITA_DOURADA, txt,
					sobre && pode);
			if (sobre)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(nome + ".fita." + (pode ? "dica" : "fora"))));
			if (pode)
				fitasLacos.put(nome, new int[] { x, y, w, 20 });
			x -= 4;
		}
	}

	private final java.util.Map<String, int[]> fitasLacos = new java.util.HashMap<>();

	/** Para o teste automático: o meio da fita ("compadres" ou "mato"), ou null se ela não está acesa. */
	public double[] testeFita(String nome) {
		final int[] r = fitasLacos.get(nome);
		return r == null ? null : new double[] { r[0] + r[2] / 2.0, r[1] + 7 };
	}

	// ---------------------------------------------------------------- página da esquerda: a prancha

	private void paginaEsquerda(GuiGraphics g, Especie esp, Individuo ind, Memoria memoria, int x, int y, int w, int h, int mx, int my,
			List<FormattedCharSequence> dica) {
		// cabeçalho: número e raridade
		g.drawString(font, "Nº " + String.format("%03d", esp.numero()), x, y, VERMELHA, false);
		final String raridade = Nomes.raridade(esp.raridade());
		g.drawString(font, raridade, x + w - font.width(raridade), y, TINTA_SUAVE, false);

		// nome em letra grande (escala inteira, nítida)
		final int escNome = font.width(esp.nome()) * 2 <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(escNome, escNome);
		g.drawString(font, esp.nome(), 0, 0, TINTA, false);
		g.pose().popMatrix();

		// nome de guerra na linha de baixo: "Taturico" / "o Teimoso"
		int ey = y + 12 + 9 * escNome;
		if (!memoria.apelido().isEmpty()) {
			g.drawString(font, Textos.s("apelido.artigo." + Apelidos.sexo(ind), Apelidos.apelido(ind, memoria.apelido())), x, ey, VERMELHA, false);
			ey += 10;
		}

		// elementos com ícone
		int ex = x;
		ey += 4;
		for (Elemento e : esp.elementos()) {
			final String sp = spriteElemento(e);
			if (sp != null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, ey - 2, 12, 12);
				ex += 14;
			}
			g.drawString(font, e.nome, ex, ey, tinta(e), false);
			ex += font.width(e.nome) + 8;
		}

		// rodapé da página: passiva, peso e ala
		final String peso = String.format(Locale.ROOT, "%.1f kg", esp.pesoKg()).replace('.', ',');
		final String alas = esp.alaPrincipal() == null ? "" : esp.alaPrincipal() + (esp.alaSecundaria() == null ? "" : " / " + esp.alaSecundaria());
		final int yRodape = y + h - 10;
		g.drawString(font, peso, x, yRodape, TINTA_SUAVE, false);
		g.drawString(font, alas, x + w - font.width(alas), yRodape, TINTA_SUAVE, false);
		if (mx >= x && mx < x + w && my >= yRodape - 1 && my < yRodape + 9)
			dica.addAll(font.split(Component.literal("Peso natural e ala da Galeria (a ala decide com quem ele pode cruzar)."), 200));

		final List<FormattedCharSequence> passiva = font.split(Component.literal("◆ " + (esp.passiva() == null ? "-" : esp.passiva())), w);
		final int yPassiva = yRodape - 6 - passiva.size() * 10;
		int ly = yPassiva;
		for (FormattedCharSequence l : passiva) {
			g.drawString(font, l, x, ly, VERMELHA, false);
			ly += 10;
		}
		if (mx >= x && mx < x + w && my >= yPassiva - 1 && my < ly && esp.passivaDescricao() != null) {
			dica.addAll(font.split(Component.literal("◆ " + esp.passiva()), 200));
			dica.addAll(font.split(Component.literal(Nomes.texto(esp.passivaDescricao())), 200));
		}

		// a história dele, a lápis, como a legenda da prancha
		final List<FormattedCharSequence> legenda = new ArrayList<>();
		for (Component l : historia(memoria))
			legenda.addAll(font.split(l, w));
		int yLegenda = yPassiva - 5 - legenda.size() * 10;
		final int base = legenda.isEmpty() ? yPassiva - 5 : yLegenda - 3;
		for (FormattedCharSequence l : legenda) {
			g.drawString(font, l, x + (w - font.width(l)) / 2, yLegenda, TINTA_SUAVE, false);
			yLegenda += 10;
		}

		// prancha com o modelo 3D de frente; o sexo fica no canto de dentro da prancha
		final int topo = ey + 13;
		LivroAntigo.prancha(g, x, topo, w, base - topo, TINTA_SUAVE);
		final int x1 = x + 3, y1 = topo + 3, x2 = x + w - 3, y2 = base - 3;
		// no pé da prancha, a placa de levar no braço ou montar (só para quem é do Bando)
		final int levarL = BotaoLevar.largura(font, atual());
		placaLevar = levarL == 0 ? null : new int[] { x + (w - levarL) / 2, y2 - BotaoLevar.LADO, levarL, BotaoLevar.LADO };
		giro.desenhar(g, font, esp.id(), x1, y1, x2, levarL == 0 ? y2 : y2 - BotaoLevar.LADO - 1, 0.94f, mx, my, dica, TINTA_SUAVE);
		if (placaLevar != null && BotaoLevar.desenhar(g, font, atual(), placaLevar[0], placaLevar[1], levarL, mx, my, dicaLevar = new ArrayList<>())) {
			dica.clear();
			dica.addAll(dicaLevar);
		}
		final boolean macho = ind.sexo() == Individuo.Sexo.MACHO;
		g.drawString(font, macho ? "♂ Macho" : "♀ Fêmea", x + 6, topo + 5, macho ? LivroAntigo.TINTA_AZUL : LivroAntigo.TINTA_ROSA, false);
	}

	/**
	 * O que se sabe da vida dele: "Savana, dia 3", "12 Rinhas, 9 vitórias", "Primeiro dono: Zeca". O que não foi anotado (galeto
	 * de antes deste registro, bioma sem nome) não aparece.
	 */
	private static List<Component> historia(Memoria m) {
		final List<Component> l = new ArrayList<>();
		final String bioma = m.lugar().isEmpty() ? "" : "biome." + m.lugar().replace(':', '.').replace('/', '.');
		if (m.dia() >= 0)
			l.add(I18n.exists(bioma) ? Textos.t("historia.veio_de", Component.translatable(bioma), m.dia() + 1) : Textos.t("historia.dia", m.dia() + 1));
		if (m.rinhas() > 0)
			l.add(Component.empty().append(m.rinhas() == 1 ? Textos.t("historia.rinhas.1") : Textos.t("historia.rinhas.n", m.rinhas())).append(", ")
					.append(m.vitorias() < 2 ? Textos.t("historia.vitorias." + m.vitorias()) : Textos.t("historia.vitorias.n", m.vitorias())));
		else if (m.dia() >= 0) // num galeto antigo, zero quer dizer "ninguém contou"
			l.add(Textos.t("historia.nao_lutou"));
		if (!m.primeiroDono().isEmpty())
			l.add(Textos.t("historia.primeiro_dono", m.primeiroDono()));
		return l;
	}

	// ---------------------------------------------------------------- página da direita: a tinta

	private void paginaDireita(GuiGraphics g, DadosGaletocraft d, Especie esp, Individuo ind, int x, int y, int w, int h, int mx, int my,
			List<FormattedCharSequence> dica) {
		// nível e XP
		final int nivel = ind.nivel();
		g.drawString(font, "Nível " + nivel, x, y, TINTA, false);
		final String xpTxt;
		double fracao = 1.0;
		if (nivel >= Regras.NIVEL_MAXIMO) {
			xpTxt = "XP máxima";
		} else {
			final long ini = d.xpTotal(nivel), fim = d.xpTotal(nivel + 1);
			fracao = (ind.xp() - ini) / (double) Math.max(1, fim - ini);
			xpTxt = "XP " + (ind.xp() - ini) + " / " + (fim - ini);
		}
		g.drawString(font, xpTxt, x + w - font.width(xpTxt), y, TINTA_SUAVE, false);
		barraTinta(g, x, y + 11, w, 4, fracao, LivroAntigo.TINTA_VERDE);
		int ly = y + 20;
		LivroAntigo.ornamento(g, x, ly, w);
		ly += 5;

		// atributos: sigla, valor, barra a tinta, Sangue e Têmpera
		final int colSg = x + w - 22, colTp = x + w;
		g.drawString(font, "Atributos", x, ly, VERMELHA, false);
		g.drawString(font, Individuo.SIGLA_SANGUE, colSg - font.width(Individuo.SIGLA_SANGUE), ly, COR_SANGUE, false);
		g.drawString(font, Individuo.SIGLA_TEMPERA, colTp - font.width(Individuo.SIGLA_TEMPERA), ly, COR_TEMPERA, false);
		final int topoAtr = ly;
		ly += 11;
		for (Atributo a : Atributo.values()) {
			final int valor = ind.atributo(esp, a);
			g.drawString(font, a.sigla, x, ly, TINTA, false);
			final String v = String.valueOf(valor);
			g.drawString(font, v, x + 44 - font.width(v), ly, TINTA, false);
			barraTinta(g, x + 48, ly + 2, colSg - 26 - (x + 48), 4, valor / ATRIBUTO_REF,
					a == Atributo.HP ? LivroAntigo.TINTA_VERDE : 0xFFA0521A);
			final String sg = String.valueOf(ind.sangue(a)), tp = String.valueOf(ind.tempera(a));
			g.drawString(font, sg, colSg - font.width(sg), ly, TINTA_SUAVE, false);
			g.drawString(font, tp, colTp - font.width(tp), ly, TINTA_SUAVE, false);
			if (my >= ly - 1 && my < ly + 10 && mx >= x && mx < colSg - 24)
				dica.addAll(font.split(Component.literal(nomeAtributo(a) + ": " + valor), 200));
			ly += 10;
		}
		if (my >= topoAtr && my < ly) {
			if (mx >= colSg - 20 && mx < colSg + 2) {
				dica.addAll(font.split(Component.literal("Sangue (" + Individuo.SIGLA_SANGUE + ")").withColor(0xE5534B), 200));
				dica.addAll(font.split(Component.literal("Genética da linhagem. Vem dos pais, vai de 1 a 40 e passa para os filhotes."), 200));
			} else if (mx >= colTp - 20 && mx < colTp + 2) {
				dica.addAll(font.split(Component.literal("Têmpera (" + Individuo.SIGLA_TEMPERA + ")").withColor(0xD9A05B), 200));
				dica.addAll(font.split(Component.literal("Cada galeto derrotado dá +" + Individuo.TEMPERA_POR_VITORIA + " no atributo mais alto dele a quem lutou. Vai até " + Individuo.TEMPERA_MAXIMA + "."), 200));
			}
		}
		ly += 3;

		// golpes que ele leva para a Rinha, um por linha: filete na cor do elemento, nome a tinta e o custo à direita
		g.drawString(font, "Leva para a Rinha", x, ly, VERMELHA, false);
		final String trocar = "trocar ›";
		final int tw = font.width(trocar), tx = x + w - tw;
		final boolean sobreTrocar = mx >= tx - 2 && mx < x + w && my >= ly - 1 && my < ly + 9;
		g.drawString(font, trocar, tx, ly, sobreTrocar ? VERMELHA : LivroAntigo.TINTA_VERDE, false);
		fitaTrocar = new int[] { tx - 2, ly - 1, tw + 2, 10 };
		ly += 10;
		final List<Golpe> daGrade = br.galetocraft.dados.Aprendizado.get().equipados(esp.numero(), ind);
		final List<Golpe> golpes = !daGrade.isEmpty() ? daGrade : d.golpes(esp.numero()).stream().filter(Golpe::original).toList();
		final int qw = w, qh = 12;
		for (int i = 0; i < golpes.size(); i++) {
			final Golpe gp = golpes.get(i);
			final int qx = x, qy = ly + i * (qh + 1);
			if (qy + qh > y + h)
				break;
			final boolean sobre = mx >= qx && mx < qx + qw && my >= qy && my < qy + qh;
			final int c = tinta(gp.elemento());
			g.fill(qx, qy, qx + qw, qy + qh, sobre ? 0x38A0783C : 0x1CA0783C);
			g.renderOutline(qx, qy, qw, qh, sobre ? c : LivroAntigo.misturar(PERGAMINHO, c, 0.5));
			g.fill(qx + 1, qy + 1, qx + 3, qy + qh - 1, c);
			g.drawString(font, gp.nome(), qx + 6, qy + 2, c, false);
			final String custo = gp.energia() == null || gp.energia() == 0 ? "—" : gp.energia() + " " + Nomes.SIGLA_FOLEGO;
			g.drawString(font, custo, qx + qw - 4 - font.width(custo), qy + 2, TINTA_SUAVE, false);
			final boolean deCompadre = gp.id().equals(ind.golpeDeCompadre());
			if (deCompadre)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), qx + 8 + font.width(gp.nome()), qy + 1, 9, 9);
			if (sobre) {
				dica.addAll(font.split(Component.literal(gp.nome()).withColor(gp.elemento() == null || gp.elemento() == Elemento.NEUTRO
						? 0xFFF4E0 : gp.elemento().cor), 200));
				final String sub = (gp.causaDano() ? categoria(gp.categoria()) + " · poder " + gp.poder() : categoria(gp.categoria()))
						+ (gp.energia() == null ? "" : " · " + gp.energia() + " " + Nomes.SIGLA_FOLEGO);
				dica.addAll(font.split(Component.literal(sub).withColor(0xDCC3A0), 200));
				if (gp.descricao() != null)
					dica.addAll(font.split(Component.literal(Nomes.texto(gp.descricao())), 200));
				if (deCompadre)
					dica.addAll(Galinheiro.frase(font, 0xB8F0A0, Textos.t("compadres.quem_ensinou", br.galetocraft.lacos.Compadres.quemEnsinou(Textos.Lingua.daTela(), ind))));
			}
		}
	}

	/** Barra fina desenhada a tinta: trilho em sépia e preenchimento na cor da tinta. */
	private static void barraTinta(GuiGraphics g, int x, int y, int w, int h, double fracao, int cor) {
		g.fill(x, y, x + w, y + h, 0x30A0783C);
		g.renderOutline(x, y, w, h, LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.6));
		final int f = (int) Math.round((w - 2) * Math.max(0, Math.min(1, fracao)));
		if (f > 0)
			g.fill(x + 1, y + 1, x + 1 + f, y + h - 1, cor);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (dentro(placaLevar, evento)) {
			BotaoLevar.apertar(atual());
			return true;
		}
		if (giro.clicar(evento.x(), evento.y()))
			return true;
		if (dentro(fitasLacos.get("compadres"), evento) || dentro(fitasLacos.get("mato"), evento)) {
			minecraft.setScreen(dentro(fitasLacos.get("mato"), evento) ? new TelaSoltar(this, atual()) : new TelaCompadres(this, galeto.id()));
			return true;
		}
		if (dentro(fitaGolpes, evento) || dentro(fitaTrocar, evento)) {
			if (minecraft != null)
				minecraft.setScreen(new TelaGolpes(this, atual()));
			return true;
		}
		if (fitaVoltar != null && evento.x() >= fitaVoltar[0] && evento.x() < fitaVoltar[0] + fitaVoltar[2]
				&& evento.y() >= fitaVoltar[1] && evento.y() < fitaVoltar[1] + fitaVoltar[3]) {
			onClose();
			return true;
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		return giro.arrastar(dx, dy) || super.mouseDragged(evento, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		return giro.soltar() || super.mouseReleased(evento);
	}

	private int[] fitaTrocar;
	/** A placa de levar no braço ou montar e a dica dela. */
	private int[] placaLevar;
	private List<FormattedCharSequence> dicaLevar;

	private static boolean dentro(int[] r, MouseButtonEvent e) {
		return r != null && e.x() >= r[0] && e.x() < r[0] + r[2] && e.y() >= r[1] && e.y() < r[1] + r[3];
	}

	/** O galeto como está agora na equipe sincronizada (depois de trocar golpes ou subir de nível). */
	private EquipeTreinador.Guardado atual() {
		if (minecraft != null && minecraft.player != null) {
			final EquipeTreinador eq = minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
			for (EquipeTreinador.Guardado g : eq.equipe())
				if (g.id().equals(galeto.id()))
					return g;
			for (EquipeTreinador.Guardado g : eq.reservas())
				if (g.id().equals(galeto.id()))
					return g;
		}
		return galeto;
	}

	/** Para o teste automático: abre a tela de golpes deste galeto. */
	public TelaGolpes abrirGolpes() {
		final TelaGolpes t = new TelaGolpes(this, atual());
		if (minecraft != null)
			minecraft.setScreen(t);
		return t;
	}

	/** Para o teste automático: gira o modelo (graus). */
	public void girar(float graus, float inclinacao) {
		giro.definir(graus, inclinacao);
	}
}
