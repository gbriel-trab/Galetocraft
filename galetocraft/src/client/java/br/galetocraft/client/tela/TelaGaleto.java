package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Peso;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.ninho.Anilha;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.Turma;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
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

	private final Lingua lingua = Lingua.daTela();
	private final Screen pai;
	private final EquipeTreinador.Guardado galeto;
	/** Arrastar o modelo 3D gira o galeto. */
	private final GiroModelo giro = new GiroModelo();
	/** Onde começa a placa de levar no braço, no pé da prancha. */
	private int placaLevar;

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
			case GELO -> "gelo";
			case ESCURIDAO -> "escuridao";
			default -> null;
		};
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final DadosGaletocraft d = DadosGaletocraft.get();
		final EquipeTreinador.Guardado galeto = atual();
		final Especie esp = d.especie(galeto.especie());
		final Individuo ind = galeto.individuo();
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("especie.livro"));

		// fitas no topo: voltar, escolher os golpes que ele leva para a Rinha, e as dos laços
		final int fx = LivroAntigo.fita(g, font, toque, "voltar", lv.pd() - 6, lv.y() + 2, 12, LivroAntigo.FITA_VERMELHA, Textos.s("tela.voltar"), false, mx, my, this::onClose);
		final int gx = LivroAntigo.fita(g, font, toque, "golpes", fx - 4, lv.y() + 2, 12, LivroAntigo.FITA_VERDE, Textos.s("tela.golpes"), false, mx, my, this::abrirGolpes);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		int lx = gx - 4;
		if (atual().linhagem().doNinho())
			lx = LivroAntigo.fita(g, font, toque, "linhagem", lx, lv.y() + 2, 12, 0xFF2E5C8A, Textos.s("linhagem.fita"), false, mx, my,
					() -> minecraft.setScreen(new TelaLinhagem(this, atual()))) - 4;
		if (toque.acesa("linhagem", mx, my))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("linhagem.fita.dica")));
		if (Evolucao.pronto(atual()))
			lx = LivroAntigo.fita(g, font, toque, "evoluir", lx, lv.y() + 2, 12, LivroAntigo.FITA_DOURADA, Textos.s("evolucao.botao"), true, mx, my,
					() -> minecraft.setScreen(new TelaEvolucao(this, atual()))) - 4;
		fitasDosLacos(g, lx, lv.y() + 2, mx, my, dica);

		if (esp == null) {
			g.drawString(font, Textos.s("ficha.desconhecida", galeto.especie()), lv.pe() + 8, lv.py() + 8, TINTA, false);
			return;
		}
		paginaEsquerda(g, esp, ind, galeto.memoria(), lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		paginaDireita(g, d, esp, ind, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		final String pag = String.format("%03d", esp.numero());
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, Textos.s("tela.numero", pag));
		// no pé da página da direita, embaixo dos cinco golpes, no que ele ajuda
		Oficios.fila(g, font, toque, esp.id(), atual(), lv.meio() + 8, lv.py() + lv.ph() - 16, mx, my, dica);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** As fitas "Compadre" e "Soltar", da direita para a esquerda a partir de {@code fim}. */
	private void fitasDosLacos(GuiGraphics g, int fim, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final EquipeTreinador eq = minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
		if (eq.achar(galeto.id()) == null)
			return;
		final boolean noBando = eq.equipe().stream().anyMatch(q -> q.id().equals(galeto.id()));
		int x = fim;
		for (String nome : new String[] { "compadres", "mato" }) {
			final String txt = Textos.s(nome + ".fita");
			final int ate = x;
			final boolean pode = noBando || nome.equals("mato");
			if (pode)
				x = LivroAntigo.fita(g, font, toque, nome, ate, y, 12, nome.equals("mato") ? 0xFF6A4526 : LivroAntigo.FITA_DOURADA, txt, false, mx, my,
						() -> minecraft.setScreen(nome.equals("mato") ? new TelaSoltar(this, atual()) : new TelaCompadres(this, galeto.id())));
			else {
				x -= font.width(txt) + 12;
				toque.ler(nome + ".fora", x, y, ate - x, 20, mx, my);
				LivroAntigo.fita(g, font, x, y, ate - x, 12, 0xFF6A5A44, txt, false);
			}
			if (toque.acesa(pode ? nome : nome + ".fora", mx, my))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(nome + ".fita." + (pode ? "dica" : "fora"))));
			x -= 4;
		}
	}

	/** O meio da fita ("compadres" ou "mato"), ou null se ela não está acesa. */
	public double[] testeFita(String nome) {
		return toque.meio(nome);
	}

	/** O lado do lapisinho ao lado do nome. */
	private static final int LAPIS = 9;

	private static void lapis(GuiGraphics g, int x, int y, int cor) {
		for (int i = 0; i < 6; i++)
			g.fill(x + 2 + i, y + 5 - i, x + 4 + i, y + 7 - i, cor);
		g.fill(x + 1, y + 7, x + 2, y + 8, cor);
	}

	/** Ele é do jogador (e não alguém que se está só olhando). */
	private boolean meu() {
		return minecraft != null && minecraft.player != null && EquipeTreinador.de(minecraft.player).achar(galeto.id()) != null;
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
		final String chamado = Apelidos.chamado(galeto);
		final int enfeites = LAPIS + 4 + (pena ? Galinheiro.PENA + 2 : 0) + (Anilha.de(ind.anilha()) != null ? 14 : 0);
		final int escNome = font.width(chamado) * 2 + enfeites <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(escNome, escNome);
		g.drawString(font, chamado, 0, 0, TINTA, false);
		g.pose().popMatrix();
		// o nome é dele, e muda com um clique: o lapisinho ao lado conta isso
		final int nomeL = font.width(chamado) * escNome, lx = x + nomeL + 3, lapisY = y + 9 + 3 * escNome;
		if (meu()) {
			final boolean sobre = toque.por("nome", x - 2, y + 10, nomeL + 6 + LAPIS, 9 * escNome + 2, mx, my, () -> minecraft.setScreen(new TelaRenomear(this, atual())));
			lapis(g, lx, lapisY, sobre ? VERMELHA : TINTA_SUAVE);
			if (sobre) {
				g.fill(x, y + 11 + 8 * escNome, x + nomeL, y + 12 + 8 * escNome, VERMELHA);
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("renomear.dica")));
			}
		}
		final int depois = x + nomeL + 4 + (meu() ? LAPIS + 2 : 0);
		peninha = null;
		if (pena) {
			final int px = depois, py = y + 9 + 2 * escNome;
			Galinheiro.sprite(g, "pena_dourada", px, py, Galinheiro.PENA, Galinheiro.PENA);
			peninha = new double[] { px + Galinheiro.PENA / 2.0, py + Galinheiro.PENA / 2.0 };
			if (toque.ler("pena", px - 2, py - 2, Galinheiro.PENA + 4, Galinheiro.PENA + 4, mx, my))
				dica.addAll(Galinheiro.dicaDaPena(font));
		}

		final Anilha anel = Anilha.de(ind.anilha());
		if (anel != null) {
			final int ax = depois + (pena ? Galinheiro.PENA + 2 : 0), ay = y + 9 + 2 * escNome;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Galinheiro.sprite("anilha"), ax, ay, 12, 12, LivroAntigo.misturar(anel.cor, TINTA, 0.25));
			if (toque.ler("anilha", ax - 1, ay - 1, 14, 14, mx, my))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ficha.anilha")));
		}

		// embaixo, a espécie de quem tem nome próprio, e o nome de guerra: "Taturico" / "o Teimoso"
		int ey = y + 12 + 9 * escNome;
		if (!memoria.nomeProprio().isEmpty()) {
			g.drawString(font, esp.nome(), x, ey, TINTA_SUAVE, false);
			ey += 10;
		}
		if (!memoria.guerra().isEmpty()) {
			g.drawString(font, Textos.s("apelido.artigo." + Apelidos.sexo(ind), Apelidos.apelido(ind, memoria.apelido())), x, ey, VERMELHA, false);
			ey += 10;
		}

		final Familia familia = galeto.linhagem().familia();
		if (familia.tem()) {
			g.drawString(font, familia.completo(lingua), x, ey, LivroAntigo.misturar(familia.tinta(), TINTA, 0.45), false);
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

		// rodapé da página: passiva, quanto ele pesa e a ala
		final String peso = Peso.escrito(lingua, Peso.de(esp, ind));
		final String alas = esp.alas(lingua);
		final int yRodape = y + h - 10;
		g.drawString(font, peso, x, yRodape, TINTA_SUAVE, false);
		g.drawString(font, alas, x + w - font.width(alas), yRodape, TINTA_SUAVE, false);
		if (toque.ler("peso", x, yRodape - 1, w, 10, mx, my))
			dica.addAll(font.split(Textos.t("ficha.peso.dica", esp.nome(), esp.peso(lingua), Peso.texto(Peso.menor(esp)), Peso.texto(Peso.maior(esp))), 200));

		final List<FormattedCharSequence> passiva = font.split(Component.literal("◆ " + (esp.passiva() == null ? "-" : esp.passiva(lingua))), w);
		final int yPassiva = yRodape - 6 - passiva.size() * 10;
		int ly = yPassiva;
		for (FormattedCharSequence l : passiva) {
			g.drawString(font, l, x, ly, VERMELHA, false);
			ly += 10;
		}
		if (toque.ler("passiva", x, yPassiva - 1, w, ly - yPassiva, mx, my) && esp.passivaDescricao() != null) {
			dica.addAll(font.split(Component.literal("◆ " + esp.passiva(lingua)), 200));
			dica.addAll(font.split(Component.literal(esp.passivaDescricao(lingua)), 200));
		}

		// a história dele, a lápis, como a legenda da prancha
		final List<FormattedCharSequence> legenda = new ArrayList<>();
		for (Component l : historia(memoria, galeto.linhagem()))
			legenda.addAll(font.split(l, w));
		final String trabalha = minecraft.player == null ? null : Turma.onde(minecraft.player, galeto.id());
		if (trabalha != null)
			legenda.addAll(font.split(Textos.t("historia.trabalha", Talento.de(trabalha) != null ? Talento.de(trabalha).nome() : Component.translatable("block.galetocraft." + trabalha)), w));
		if (Evolucao.adulta(atual()) != null)
			legenda.addAll(font.split(ind.nivel() >= Evolucao.NIVEL ? Textos.t("evolucao.pronto") : Textos.t("evolucao.no_nivel", Evolucao.NIVEL), w));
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
		placaLevar = levarL == 0 ? Integer.MAX_VALUE : y2 - BotaoLevar.LADO;
		giro.desenhar(g, font, toque, esp.id(), x1, y1, x2, levarL == 0 ? y2 : placaLevar - 1, y2, 0.94f, mx, my, dica, TINTA_SUAVE);
		if (levarL > 0)
			BotaoLevar.desenhar(g, font, toque, "levar", atual(), x + (w - levarL) / 2, placaLevar, levarL, mx, my, dica);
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
		medalha = new double[] { x + l / 2.0, y + l / 2.0 };
		final String leva = Textos.s("agrado.leva", "").trim();
		final boolean baixinha = i != null && y + l + 14 > placaLevar;
		final int de = baixinha ? x : x - 3 - font.width(leva);
		final boolean aqui = mao == null ? toque.ler("leva", de, y, direita - de, l, mx, my)
				: toque.por("dar", de, y, direita - de, l, mx, my, () -> ClientPlayNetworking.send(new Itens.Dar(galeto.id(), mao == InteractionHand.OFF_HAND, 0)));
		if (!baixinha)
			g.drawString(font, leva, de, y + 6, TINTA_SUAVE, false);
		Medalha.desenhar(g, i, x + l / 2f, y + l / 2f, 1, true);
		if (i != null) {
			final String tirar = Textos.s("agrado.tirar");
			final int tw = font.width(tirar) + 8, tx = baixinha ? x - 3 - tw : direita - tw, ty = baixinha ? y + 4 : y + l + 2;
			final boolean sobre = toque.por("tirar", tx, ty, tw, 12, mx, my, () -> ClientPlayNetworking.send(new Itens.Tirar(galeto.id())));
			Terreiro.botao(g, font, tx, ty, tw, 12, tirar, sobre, true);
			if (sobre) {
				dica.clear(); // aqui o mouse está no botão, e não girando o galeto
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("agrado.volta", i.nome(lingua))));
			}
		} else if (mao != null)
			g.drawCenteredString(font, "+", x + l / 2, y + 6, COR_BORDA);
		if (!aqui)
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
			if (ItemDeRinha.de(minecraft.player.getItemInHand(m)) instanceof ItemDeRinha i && i.agrado() && i.serve(galeto))
				return m;
		return null;
	}

	private double[] medalha;

	/** Para o teste automático: o meio da plaquinha "Tirar", ou null se ele não leva nada. */
	public double[] testeTirar() {
		return toque.meio("tirar");
	}

	/** Para o teste automático: o meio da medalha. */
	public double[] testeMedalha() {
		return medalha;
	}

	/**
	 * O que se sabe da vida dele: "Savana, dia 3", "12 Rinhas, 9 vitórias", "Primeiro dono: Zeca". O que não foi anotado (galeto
	 * de antes deste registro, bioma sem nome) não aparece.
	 */
	private static List<Component> historia(Memoria m, Linhagem linhagem) {
		final List<Component> l = new ArrayList<>();
		final String bioma = m.lugar().isEmpty() ? "" : "biome." + m.lugar().replace(':', '.').replace('/', '.');
		final String mestre = Linhagem.veioDe(linhagem.origem(), Linhagem.DO_MESTRE);
		if (!linhagem.presente().isEmpty())
			l.add(Textos.t("historia.presente", linhagem.presente(), m.dia() + 1));
		else if (mestre != null)
			l.add(Textos.t("historia.mestre", Textos.t("mestres.do." + mestre), m.dia() + 1));
		else if (linhagem.doNinho())
			l.add(Textos.t(linhagem.origem().isEmpty() ? "historia.nasceu" : "historia.achado", m.dia() + 1));
		else if (m.dia() >= 0)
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
			xpTxt = Simples.ligado() ? "" : "XP " + (ind.xp() - ini) + " / " + (fim - ini);
		}
		g.drawString(font, xpTxt, x + w - font.width(xpTxt), y, TINTA_SUAVE, false);
		if (nivel < ind.pressa()) {
			final String vezes = Textos.s("ficha.depressa", ind.pressa());
			final int vx = x + font.width(Textos.s("ficha.nivel", nivel)) + 8;
			g.drawString(font, vezes, vx, y, LivroAntigo.TINTA_VERDE, false);
			if (toque.ler("depressa", vx - 2, y - 1, font.width(vezes) + 4, 10, mx, my))
				dica.addAll(font.split(Textos.t("ficha.depressa.dica", ind.pressa()), 200));
		}
		barraTinta(g, x, y + 11, w, 4, fracao, LivroAntigo.TINTA_VERDE);
		int ly = y + 20;
		LivroAntigo.ornamento(g, x, ly, w);
		ly += 5;

		if (Simples.ligado()) {
			g.drawString(font, Textos.s("simples.jeito"), x, ly, VERMELHA, false);
			detalhes(g, x + w, ly, mx, my);
			ly += 12;
			for (Simples.Jeito j : Simples.Jeito.values()) {
				Simples.linha(g, font, j, j.estrelas(esp), x, ly, w);
				ly += Simples.LINHA;
			}
			ly += 4;
		} else
			ly = atributos(g, esp, ind, x, ly, w, mx, my, dica);
		leva(g, d, esp, ind, x, ly, w, y + h, mx, my, dica);
	}

	/** "mais ›" mostra todos os números; "menos ›" volta às estrelas. */
	private void detalhes(GuiGraphics g, int direita, int y, int mx, int my) {
		final String t = Textos.s(Simples.ligado() ? "simples.mais" : "simples.menos");
		final int tw = font.width(t), tx = direita - tw;
		g.drawString(font, t, tx, y, toque.por("detalhes", tx - 2, y - 1, tw + 2, 10, mx, my, () -> br.galetocraft.client.Opcoes.detalhes(Simples.ligado())) ? VERMELHA : LivroAntigo.TINTA_VERDE, false);
	}

	/** Atributos: sigla, valor, barra a tinta, Sangue e Têmpera. Devolve onde acaba. */
	private int atributos(GuiGraphics g, Especie esp, Individuo ind, int x, int de, int w, int mx, int my, List<FormattedCharSequence> dica) {
		int ly = de;
		final int colSg = x + w - 22, colTp = x + w;
		final String siglaSg = Textos.s("sangue.sigla"), siglaTp = Textos.s("tempera.sigla");
		g.drawString(font, Textos.s("detalhes.atributos"), x, ly, VERMELHA, false);
		detalhes(g, x + font.width(Textos.s("detalhes.atributos")) + 8 + font.width(Textos.s("simples.menos")), ly, mx, my);
		g.drawString(font, siglaSg, colSg - font.width(siglaSg), ly, COR_SANGUE, false);
		g.drawString(font, siglaTp, colTp - font.width(siglaTp), ly, COR_TEMPERA, false);
		final int topoAtr = ly;
		ly += 11;
		for (Atributo a : Atributo.values()) {
			final int valor = ind.atributo(esp, a);
			g.drawString(font, a.sigla(lingua), x, ly, TINTA, false);
			final String v = String.valueOf(valor);
			g.drawString(font, v, x + 44 - font.width(v), ly, TINTA, false);
			barraTinta(g, x + 48, ly + 2, colSg - 26 - (x + 48), 4, valor / ATRIBUTO_CHEIO,
					a == Atributo.HP ? LivroAntigo.TINTA_VERDE : 0xFFA0521A);
			final String sg = String.valueOf(ind.sangue(a)), tp = String.valueOf(ind.tempera(a));
			g.drawString(font, sg, colSg - font.width(sg), ly, TINTA_SUAVE, false);
			g.drawString(font, tp, colTp - font.width(tp), ly, TINTA_SUAVE, false);
			if (toque.ler("atributo." + a.name(), x, ly - 1, colSg - 24 - x, 10, mx, my))
				dica.addAll(font.split(Component.literal(a.nome(lingua) + ": " + valor), 200));
			ly += 10;
		}
		if (toque.ler("sangue", colSg - 20, topoAtr - 1, 21, ly - topoAtr + 1, mx, my)) {
			dica.addAll(font.split(Textos.t("ficha.sangue", siglaSg).withColor(0xE5534B), 200));
			dica.addAll(font.split(Textos.t("ficha.sangue.dica"), 200));
		}
		if (toque.ler("tempera", colTp - 20, topoAtr - 1, 21, ly - topoAtr + 1, mx, my)) {
			dica.addAll(font.split(Textos.t("ficha.tempera", siglaTp).withColor(0xD9A05B), 200));
			dica.addAll(font.split(Textos.t("ficha.tempera.dica", Individuo.TEMPERA_POR_VITORIA, Individuo.TEMPERA_MAXIMA), 200));
		}
		return ly + 3;
	}

	/** Os golpes que ele leva para a Rinha, um por linha: filete na cor do elemento, nome a tinta e o custo à direita. */
	private void leva(GuiGraphics g, DadosGaletocraft d, Especie esp, Individuo ind, int x, int de, int w, int ate, int mx, int my, List<FormattedCharSequence> dica) {
		int ly = de;
		g.drawString(font, Textos.s("vagas.leva"), x, ly, VERMELHA, false);
		final String trocar = Textos.s("ficha.trocar");
		final int tw = font.width(trocar), tx = x + w - tw;
		g.drawString(font, trocar, tx, ly, toque.por("trocar", tx - 2, ly - 1, tw + 2, 10, mx, my, this::abrirGolpes) ? VERMELHA : LivroAntigo.TINTA_VERDE, false);
		ly += 10;
		final List<Golpe> daGrade = br.galetocraft.dados.Aprendizado.get().equipados(esp.numero(), ind);
		final List<Golpe> golpes = !daGrade.isEmpty() ? daGrade : d.golpes(esp.numero()).stream().filter(Golpe::original).toList();
		final int qw = w, qh = 12;
		for (int i = 0; i < golpes.size(); i++) {
			final Golpe gp = golpes.get(i);
			final int qx = x, qy = ly + i * (qh + 1);
			if (qy + qh > ate)
				break;
			final boolean sobre = toque.ler("golpe" + i, qx, qy, qw, qh, mx, my);
			final int c = tinta(gp.elemento());
			g.fill(qx, qy, qx + qw, qy + qh, sobre ? 0x38A0783C : 0x1CA0783C);
			g.renderOutline(qx, qy, qw, qh, sobre ? c : LivroAntigo.misturar(PERGAMINHO, c, 0.5));
			g.fill(qx + 1, qy + 1, qx + 3, qy + qh - 1, c);
			g.drawString(font, gp.nome(lingua), qx + 6, qy + 2, c, false);
			if (Simples.ligado()) {
				final int gasta = gp.energia() == null ? 0 : gp.energia();
				Simples.folego(g, qx + qw - 4 - Simples.larguraDoFolego(gasta), qy + 3, gasta, true);
			} else {
				final String custo = custo(gp.energia(), "—");
				g.drawString(font, custo, qx + qw - 4 - font.width(custo), qy + 2, TINTA_SUAVE, false);
			}
			final boolean deCompadre = gp.id().equals(ind.golpeDeCompadre());
			if (deCompadre)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), qx + 8 + font.width(gp.nome(lingua)), qy + 1, 9, 9);
			if (sobre) {
				dica.addAll(font.split(Component.literal(gp.nome(lingua)).withColor(gp.elemento() == null || gp.elemento() == Elemento.NEUTRO
						? 0xFFF4E0 : gp.elemento().cor), 200));
				final String sub = fatos(gp.causaDano() && Simples.ligado() ? "" : Nomes.categoria(lingua, gp.categoria()), gp.causaDano() ? poder(gp.poder()) : "", custo(gp.energia(), ""));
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

	/** Abre a escolha de golpes deste galeto (o teste também chama). */
	public TelaGolpes abrirGolpes() {
		final TelaGolpes t = new TelaGolpes(this, atual());
		if (minecraft != null)
			minecraft.setScreen(t);
		return t;
	}

	/** Para o teste automático: o meio do "mais ›" (ou "menos ›"). */
	public double[] testeDetalhes() {
		return toque.meio("detalhes");
	}

	/** Para o teste automático: gira o modelo (graus). */
	public void girar(float graus, float inclinacao) {
		giro.definir(graus, inclinacao);
	}
}
