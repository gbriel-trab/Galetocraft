package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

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
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import org.jspecify.annotations.Nullable;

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

	private final Lingua lingua = Lingua.daTela();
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

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final DadosGaletocraft d = DadosGaletocraft.get();
		final EquipeTreinador.Guardado galeto = atual();
		final Especie esp = d.especie(galeto.especie());
		final Individuo ind = galeto.individuo();
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("especie.livro"));

		// fita "Voltar" no topo
		final String voltar = Textos.s("tela.voltar");
		final int fw = font.width(voltar) + 12, fx = lv.pd() - 6 - fw;
		final boolean sobreVoltar = mx >= fx && mx < fx + fw && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, fx, lv.y() + 2, fw, sobreVoltar ? 17 : 15, LivroAntigo.FITA_VERMELHA, voltar, sobreVoltar);
		fitaVoltar = new int[] { fx, lv.y() + 2, fw, 20 };
		// fita "Golpes": escolher o que ele leva para a Rinha
		final String txtGolpes = Textos.s("tela.golpes");
		final int gw = font.width(txtGolpes) + 12, gx = fx - 4 - gw;
		final boolean sobreGolpes = mx >= gx && mx < gx + gw && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, gx, lv.y() + 2, gw, sobreGolpes ? 17 : 15, LivroAntigo.FITA_VERDE, txtGolpes, sobreGolpes);
		fitaGolpes = new int[] { gx, lv.y() + 2, gw, 20 };
		final List<FormattedCharSequence> dica = new ArrayList<>();
		fitasDosLacos(g, gx - 4, lv.y() + 2, mx, my, dica);

		if (esp == null) {
			g.drawString(font, Textos.s("ficha.desconhecida", galeto.especie()), lv.pe() + 8, lv.py() + 8, TINTA, false);
			return;
		}
		paginaEsquerda(g, esp, ind, galeto.memoria(), lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		paginaDireita(g, d, esp, ind, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		final String pag = String.format("%03d", esp.numero());
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, Textos.s("tela.numero", pag));
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, esp.nome());
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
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

	private double[] peninha;

	/** Para o teste automático: o meio da peninha dourada ao lado do nome, ou null se ele não a tem. */
	public double[] testePena() {
		return peninha;
	}

	// ---------------------------------------------------------------- página da esquerda: a prancha

	private void paginaEsquerda(GuiGraphics g, Especie esp, Individuo ind, Memoria memoria, int x, int y, int w, int h, int mx, int my,
			List<FormattedCharSequence> dica) {
		// cabeçalho: número e raridade
		g.drawString(font, Textos.s("tela.numero", String.format("%03d", esp.numero())), x, y, VERMELHA, false);
		final String raridade = Nomes.raridade(lingua, esp.raridade());
		g.drawString(font, raridade, x + w - font.width(raridade), y, TINTA_SUAVE, false);

		// nome em letra grande (escala inteira, nítida)
		final boolean pena = ind.penaDourada();
		final int escNome = font.width(esp.nome()) * 2 + (pena ? Galinheiro.PENA + 4 : 0) <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(escNome, escNome);
		g.drawString(font, esp.nome(), 0, 0, TINTA, false);
		g.pose().popMatrix();
		peninha = null;
		if (pena) {
			final int px = x + font.width(esp.nome()) * escNome + 4, py = y + 9 + 2 * escNome;
			Galinheiro.sprite(g, "pena_dourada", px, py, Galinheiro.PENA, Galinheiro.PENA);
			peninha = new double[] { px + Galinheiro.PENA / 2.0, py + Galinheiro.PENA / 2.0 };
			if (Galinheiro.sobre(mx, my, px - 2, py - 2, Galinheiro.PENA + 4, Galinheiro.PENA + 4))
				dica.addAll(Galinheiro.dicaDaPena(font));
		}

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
			g.drawString(font, e.nome(lingua), ex, ey, tinta(e), false);
			ex += font.width(e.nome(lingua)) + 8;
		}

		// rodapé da página: passiva, peso e ala
		final String peso = esp.peso(lingua);
		final String alas = esp.alas(lingua);
		final int yRodape = y + h - 10;
		g.drawString(font, peso, x, yRodape, TINTA_SUAVE, false);
		g.drawString(font, alas, x + w - font.width(alas), yRodape, TINTA_SUAVE, false);
		if (mx >= x && mx < x + w && my >= yRodape - 1 && my < yRodape + 9)
			dica.addAll(font.split(Textos.t("ficha.peso.dica"), 200));

		final List<FormattedCharSequence> passiva = font.split(Component.literal("◆ " + (esp.passiva() == null ? "-" : esp.passiva(lingua))), w);
		final int yPassiva = yRodape - 6 - passiva.size() * 10;
		int ly = yPassiva;
		for (FormattedCharSequence l : passiva) {
			g.drawString(font, l, x, ly, VERMELHA, false);
			ly += 10;
		}
		if (mx >= x && mx < x + w && my >= yPassiva - 1 && my < ly && esp.passivaDescricao() != null) {
			dica.addAll(font.split(Component.literal("◆ " + esp.passiva(lingua)), 200));
			dica.addAll(font.split(Component.literal(esp.passivaDescricao(lingua)), 200));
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
		giro.desenhar(g, font, esp.id(), x1, y1, x2, levarL == 0 ? y2 : y2 - BotaoLevar.LADO - 1, y2, 0.94f, mx, my, dica, TINTA_SUAVE);
		if (placaLevar != null && BotaoLevar.desenhar(g, font, atual(), placaLevar[0], placaLevar[1], levarL, mx, my, dicaLevar = new ArrayList<>())) {
			dica.clear();
			dica.addAll(dicaLevar);
		}
		final boolean macho = ind.sexo() == Individuo.Sexo.MACHO;
		g.drawString(font, macho ? "♂ " + Textos.s("sexo.macho") : "♀ " + Textos.s("sexo.femea"), x + 6, topo + 5, macho ? LivroAntigo.TINTA_AZUL : LivroAntigo.TINTA_ROSA, false);
		agrado(g, x + w - 6, topo + 5, mx, my, dica);
	}

	/**
	 * "Leva:" e a medalha da marmita ou do adereço, no canto de cima da prancha; embaixo, a plaquinha "Tirar" (na prancha
	 * baixinha, que não tem embaixo, ela fica no lugar do "Leva:"). Quem não leva nada mostra o aro vazio, e a dica conta como
	 * dar (ou, com um agrado na mão, é só clicar nele).
	 */
	private void agrado(GuiGraphics g, int direita, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final ItemDeRinha i = atual().leva();
		final int l = Medalha.LADO, x = direita - l;
		final InteractionHand mao = maoComAgrado();
		areaMedalha = new int[] { x, y, l, l };
		areaTirar = null;
		final String leva = Textos.s("agrado.leva", "").trim();
		final boolean baixinha = i != null && placaLevar != null && y + l + 14 > placaLevar[1];
		if (!baixinha)
			g.drawString(font, leva, x - 3 - font.width(leva), y + 6, TINTA_SUAVE, false);
		Medalha.desenhar(g, i, x + l / 2f, y + l / 2f, 1, true);
		if (i != null) {
			final String tirar = Textos.s("agrado.tirar");
			final int tw = font.width(tirar) + 8, tx = baixinha ? x - 3 - tw : direita - tw, ty = baixinha ? y + 4 : y + l + 2;
			final boolean sobre = Galinheiro.sobre(mx, my, tx, ty, tw, 12);
			Terreiro.botao(g, font, tx, ty, tw, 12, tirar, sobre, true);
			areaTirar = new int[] { tx, ty, tw, 12 };
			if (sobre) {
				dica.clear(); // aqui o mouse está no botão, e não girando o galeto
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("agrado.volta", i.nome(lingua))));
			}
		} else if (mao != null)
			g.drawCenteredString(font, "+", x + l / 2, y + 6, COR_BORDA);
		final int ate = baixinha ? x : x - 3 - font.width(leva);
		if (!Galinheiro.sobre(mx, my, ate, y, direita - ate, l))
			return;
		dica.clear();
		if (i == null)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, mao == null ? Textos.t("agrado.nada") : Textos.t("agrado.clique", minecraft.player.getItemInHand(mao).getHoverName())));
		else {
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t("agrado.leva", i.nome(lingua))));
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Component.translatable(i.item().getDescriptionId() + ".dica")));
		}
	}

	/** A mão que segura uma marmita ou um adereço, se ele é do Bando e está sem nada; senão, null. */
	private @Nullable InteractionHand maoComAgrado() {
		if (minecraft == null || minecraft.player == null || atual().leva() != null || minecraft.player
				.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe().stream().noneMatch(q -> q.id().equals(galeto.id())))
			return null;
		for (InteractionHand m : InteractionHand.values())
			if (ItemDeRinha.de(minecraft.player.getItemInHand(m)) instanceof ItemDeRinha i && i.agrado())
				return m;
		return null;
	}

	private int[] areaMedalha, areaTirar;

	/** Para o teste automático: o meio da plaquinha "Tirar", ou null se ele não leva nada. */
	public double[] testeTirar() {
		return areaTirar == null ? null : new double[] { areaTirar[0] + areaTirar[2] / 2.0, areaTirar[1] + 6 };
	}

	/** Para o teste automático: o meio da medalha. */
	public double[] testeMedalha() {
		return new double[] { areaMedalha[0] + 10, areaMedalha[1] + 10 };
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
		g.drawString(font, Textos.s("ficha.nivel", nivel), x, y, TINTA, false);
		final String xpTxt;
		double fracao = 1.0;
		if (nivel >= Regras.NIVEL_MAXIMO) {
			xpTxt = Textos.s("ficha.xp_maxima");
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
		final String siglaSg = Textos.s("sangue.sigla"), siglaTp = Textos.s("tempera.sigla");
		g.drawString(font, Textos.s("detalhes.atributos"), x, ly, VERMELHA, false);
		g.drawString(font, siglaSg, colSg - font.width(siglaSg), ly, COR_SANGUE, false);
		g.drawString(font, siglaTp, colTp - font.width(siglaTp), ly, COR_TEMPERA, false);
		final int topoAtr = ly;
		ly += 11;
		for (Atributo a : Atributo.values()) {
			final int valor = ind.atributo(esp, a);
			g.drawString(font, a.sigla(lingua), x, ly, TINTA, false);
			final String v = String.valueOf(valor);
			g.drawString(font, v, x + 44 - font.width(v), ly, TINTA, false);
			barraTinta(g, x + 48, ly + 2, colSg - 26 - (x + 48), 4, valor / ATRIBUTO_REF,
					a == Atributo.HP ? LivroAntigo.TINTA_VERDE : 0xFFA0521A);
			final String sg = String.valueOf(ind.sangue(a)), tp = String.valueOf(ind.tempera(a));
			g.drawString(font, sg, colSg - font.width(sg), ly, TINTA_SUAVE, false);
			g.drawString(font, tp, colTp - font.width(tp), ly, TINTA_SUAVE, false);
			if (my >= ly - 1 && my < ly + 10 && mx >= x && mx < colSg - 24)
				dica.addAll(font.split(Component.literal(a.nome(lingua) + ": " + valor), 200));
			ly += 10;
		}
		if (my >= topoAtr && my < ly) {
			if (mx >= colSg - 20 && mx < colSg + 2) {
				dica.addAll(font.split(Textos.t("ficha.sangue", siglaSg).withColor(0xE5534B), 200));
				dica.addAll(font.split(Textos.t("ficha.sangue.dica"), 200));
			} else if (mx >= colTp - 20 && mx < colTp + 2) {
				dica.addAll(font.split(Textos.t("ficha.tempera", siglaTp).withColor(0xD9A05B), 200));
				dica.addAll(font.split(Textos.t("ficha.tempera.dica", Individuo.TEMPERA_POR_VITORIA, Individuo.TEMPERA_MAXIMA), 200));
			}
		}
		ly += 3;

		// golpes que ele leva para a Rinha, um por linha: filete na cor do elemento, nome a tinta e o custo à direita
		g.drawString(font, Textos.s("vagas.leva"), x, ly, VERMELHA, false);
		final String trocar = Textos.s("ficha.trocar");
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
			g.drawString(font, gp.nome(lingua), qx + 6, qy + 2, c, false);
			final String custo = gp.energia() == null || gp.energia() == 0 ? "—" : Textos.s("tela.folego", gp.energia());
			g.drawString(font, custo, qx + qw - 4 - font.width(custo), qy + 2, TINTA_SUAVE, false);
			final boolean deCompadre = gp.id().equals(ind.golpeDeCompadre());
			if (deCompadre)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), qx + 8 + font.width(gp.nome(lingua)), qy + 1, 9, 9);
			if (sobre) {
				dica.addAll(font.split(Component.literal(gp.nome(lingua)).withColor(gp.elemento() == null || gp.elemento() == Elemento.NEUTRO
						? 0xFFF4E0 : gp.elemento().cor), 200));
				final String sub = (gp.causaDano() ? Nomes.categoria(lingua, gp.categoria()) + " · " + Textos.s("tela.poder", gp.poder()) : Nomes.categoria(lingua, gp.categoria()))
						+ (gp.energia() == null ? "" : " · " + Textos.s("tela.folego", gp.energia()));
				dica.addAll(font.split(Component.literal(sub).withColor(0xDCC3A0), 200));
				if (gp.descricao() != null)
					dica.addAll(font.split(Component.literal(gp.descricao(lingua)), 200));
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
		if (dentro(areaTirar, evento)) {
			ClientPlayNetworking.send(new Itens.Tirar(galeto.id()));
			return true;
		}
		if (dentro(areaMedalha, evento) && maoComAgrado() instanceof InteractionHand mao) {
			ClientPlayNetworking.send(new Itens.Dar(galeto.id(), mao == InteractionHand.OFF_HAND, 0));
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
