package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.BandosProntos;
import br.galetocraft.captura.Caixas;
import br.galetocraft.captura.Capas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.FiltroPlantel;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * A Caixa de Galetos por dentro. Em cima, o Bando no poleiro e os três Bandos prontos; embaixo, uma caixa de trinta ninhos por vez, com
 * uma seta de cada lado e um quadro com todas elas. Cada galeto fica no ninho em que a pessoa o deixou ({@link Caixas}).
 * <p>
 * Mover é pegar e soltar: arraste o galeto, ou clique nele e depois no lugar. Em lugar ocupado, os dois trocam. Segurando um galeto,
 * parar em cima da seta passa para a caixa seguinte, e soltá-lo numa caixa do quadro o põe no primeiro ninho livre dela. Shift + clique
 * leva ou guarda de uma vez. O botão direito abre a ficha. Pelo teclado, o Enter pega e o Enter solta.
 */
public class TelaCaixa extends TelaBase {
	private static final int CELULA = 34, FIGURA = 32, VAGA = 42, VAGA_A = 57, MARGEM = 20;
	private static final int COLUNAS = Caixas.COLUNAS, LINHAS = Caixas.LINHAS, TAMPA = LINHAS * CELULA / 5;
	/** Altura de tudo o que não é ninho: título, poleiro, busca, recado e beiradas; e o que dela fica em cima dos ninhos. */
	private static final int FIXO = 124, ACIMA = 104;
	private static final int PRONTO_L = 120, PRONTO_A = 18, POLEIRO_L = VAGA * EquipeTreinador.VAGAS_EQUIPE;
	private static final int BUSCA_L = 100, LINHA_A = 18;
	/** Do primeiro (todos) ao último, como aparecem ao lado da busca: só os elementos que algum galeto tem. */
	private static final Elemento[] FILTROS = Stream.concat(Stream.of((Elemento) null), DadosGaletocraft.get().elementosDosGaletos().stream()).toArray(Elemento[]::new);
	/** Quem muda de lugar leva este tempo para chegar, em milésimos. */
	private static final int VOO = 240, VIRA = 450;
	private static final int INTEIRO = 0xFFFFFFFF, FANTASMA = 0x46FFFFFF, SEM_LUZ = 0xFF5A4C40;

	private final Screen pai;
	/** Há lugar, ao lado, para quem está embaixo do mouse aparecer grande; e quem é ele. */
	private boolean comPainel;
	private @Nullable UUID deOlho;
	private final PainelDoGaleto painel = new PainelDoGaleto();
	private int x0, y0, largura, altura, topo, poleiroX, prontosX, ninhosX, ninhosY;
	private EditBox busca;
	private String procurado = "";
	private Elemento filtro;
	/** A caixa à vista. Fica a mesma de uma visita para a outra. */
	private static int caixa;
	/** Procurando: a página dos achados. */
	private int pagina;
	/** O quadro com todas as caixas está aberto. */
	private boolean quadro;
	/** A seta em que se parou com um galeto na mão, e desde quando. */
	private int seta;
	private long setaDesde;
	private boolean segurando;

	/** Onde um galeto mora: vaga do Bando (0 a 4) ou −1; nesse caso, {@code casa} é o lugar dele na Caixa. Sem ninguém, quem = null. */
	private record Lugar(int x, int y, int w, int h, int vaga, int casa, Guardado quem) {
		boolean tem(double mx, double my) {
			return Galinheiro.sobre(mx, my, x, y, w, h);
		}

		boolean noBando() {
			return vaga >= 0;
		}

		int figuraX() {
			return x + (w - FIGURA) / 2;
		}

		int figuraY() {
			return y + (noBando() ? 2 : 1);
		}
	}

	private record Voo(double x, double y, long inicio) {}

	/** As cinco vagas do Bando e, depois, os ninhos à vista (ou as caixas do quadro). */
	private List<Lugar> lugares = List.of();
	/** A equipe que esta tela está mostrando e, dela, quem a busca e o filtro deixam ver. */
	private EquipeTreinador vista;
	private List<Guardado> aparecem = List.of();

	/** O galeto preso no mouse (o lugar de onde ele saiu). */
	private Lugar naMao;
	/** O clique de agora veio com o Shift. */
	private boolean comShift;
	/** Solto agora: espera ali a resposta do servidor. */
	private UUID solto;
	private Voo soltoEm;
	private final Map<UUID, Voo> voos = new HashMap<>();
	/** Bando pronto que já tem gente e espera o segundo clique para ser trocado (−1 = nenhum). */
	private int certeza = -1;
	/** Com o mouse nos Bandos prontos, a dica sai embaixo deles, sem tapar quem está em cada um. */
	private boolean dicaEmbaixo;
	/** De quem são os desenhos do que ele sabe fazer, e depois de que linha da dica entram; null = de ninguém. */
	private @Nullable Guardado sabe;
	private int sabeEm;
	/** A paisagem atrás dos ninhos ("" = palha), e a última ordem em que uma caixa foi posta. */
	private String fundo = "";
	private static int ordem = -1;
	/** Por que o último pedido não valeu, e até quando mostrar. */
	private String aviso;
	private long avisoAte;

	public TelaCaixa(Screen pai) {
		super(Textos.t("caixa.titulo"));
		this.pai = pai;
	}

	@Override
	protected void init() {
		largura = COLUNAS * CELULA + 2 * MARGEM;
		altura = FIXO + LINHAS * CELULA;
		comPainel = width >= largura + PainelDoGaleto.LARGURA + 30;
		x0 = (width - largura - (comPainel ? PainelDoGaleto.LARGURA + 8 : 0)) / 2;
		y0 = (height - altura) / 2 + 4;
		topo = y0 + 15;
		ninhosX = x0 + MARGEM;
		ninhosY = y0 + ACIMA;
		poleiroX = ninhosX + (largura - 2 * MARGEM - POLEIRO_L - 12 - PRONTO_L - 2 - LINHA_A) / 2;
		prontosX = poleiroX + POLEIRO_L + 12;
		naMao = null;
		busca = new EditBox(font, ninhosX + 18, linhaY() + 5, BUSCA_L - 32, 9, Textos.t("plantel.buscar"));
		busca.setBordered(false);
		busca.setTextColor(LivroAntigo.TINTA);
		busca.setTextShadow(false);
		busca.setMaxLength(40);
		busca.setValue(procurado);
		busca.setResponder(t -> {
			procurado = t;
			procurou();
		});
		addWidget(busca);
	}

	/** Mudou o que se procura: os achados voltam à primeira página. */
	private void procurou() {
		pagina = 0;
		quadro = false;
		vista = null;
	}

	private boolean procurando() {
		return filtro != null || !procurado.isBlank();
	}

	private int paginas() {
		return procurando() ? Math.max(1, (aparecem.size() + Caixas.LUGARES - 1) / Caixas.LUGARES) : Caixas.quantas(equipe());
	}

	/** Passa para a caixa (ou a página de achados) seguinte ou anterior; da última volta à primeira. */
	private void virar(int quantas) {
		quadro = false;
		if (procurando())
			pagina = Math.floorMod(pagina + quantas, paginas());
		else
			caixa = Math.floorMod(caixa + quantas, paginas());
	}

	/** −1 na seta da esquerda, 1 na da direita, 0 fora delas. */
	private int naSeta(double mx, double my) {
		return my < ninhosY || my >= ninhosY + LINHAS * CELULA ? 0 : mx >= x0 + 3 && mx < ninhosX - 1 ? -1 : mx > ninhosX + COLUNAS * CELULA && mx < x0 + largura - 3 ? 1 : 0;
	}

	/** Altura da busca e dos filtros. */
	private int linhaY() {
		return y0 + 82;
	}

	private int filtroX(int i) {
		return ninhosX + BUSCA_L + 8 + i * (LINHA_A + 2);
	}

	private int prontoY(int i) {
		return topo + i * (PRONTO_A + 2);
	}

	/**
	 * O meio de uma parte da tela, em pontos da interface, para o teste clicar com o mouse de verdade: "vaga" e "ninho" (e a
	 * "estrela" deles, com vaga 0 a 4 ou 5 + ninho), "filtro", "pronto", "guardar", "busca", "limpar", "placa", "antes", "depois", "quadro",
	 * "caixa" (uma das do quadro) e "voltar".
	 */
	public int[] onde(String parte, int i) {
		return switch (parte) {
			case "vaga" -> new int[] { poleiroX + i * VAGA + VAGA / 2, topo + 25 };
			case "ninho" -> new int[] { ninhosX + i % COLUNAS * CELULA + CELULA / 2, ninhosY + i / COLUNAS * CELULA + CELULA / 2 };
			case "estrela" -> i < EquipeTreinador.VAGAS_EQUIPE ? new int[] { poleiroX + i * VAGA + 6, topo + 5 }
					: new int[] { onde("ninho", i - EquipeTreinador.VAGAS_EQUIPE)[0] - 11, onde("ninho", i - EquipeTreinador.VAGAS_EQUIPE)[1] - 11 };
			case "filtro" -> new int[] { filtroX(i) + LINHA_A / 2, linhaY() + LINHA_A / 2 };
			case "pronto" -> new int[] { prontosX + 40, prontoY(i) + PRONTO_A / 2 };
			case "guardar" -> new int[] { prontosX + PRONTO_L + 2 + LINHA_A / 2, prontoY(i) + PRONTO_A / 2 };
			case "busca" -> new int[] { ninhosX + 40, linhaY() + LINHA_A / 2 };
			case "limpar" -> new int[] { ninhosX + BUSCA_L - 8, linhaY() + LINHA_A / 2 };
			case "placa" -> new int[] { ninhosX + 150, linhaY() + LINHA_A / 2 };
			case "voltar" -> new int[] { 13, 13 };
			case "antes" -> new int[] { x0 + 11, ninhosY + LINHAS * CELULA / 2 };
			case "depois" -> new int[] { x0 + largura - 11, ninhosY + LINHAS * CELULA / 2 };
			case "capa" -> new int[] { x0 + largura / 2, y0 + 2 };
			case "ordenar" -> new int[] { ninhosX + COLUNAS * CELULA - 20, linhaY() + LINHA_A / 2 };
			case "quadro" -> new int[] { x0 + largura - 20, y0 + 1 };
			case "caixa" -> new int[] { ninhosX + i % COLUNAS * CELULA + CELULA / 2, ninhosY + i % 50 / COLUNAS * TAMPA + TAMPA / 2 };
			default -> throw new IllegalArgumentException(parte);
		};
	}

	/** Quem está nos ninhos à vista, na ordem da tela. */
	public List<Guardado> visiveis() {
		return quadro ? List.of() : lugares.stream().skip(EquipeTreinador.VAGAS_EQUIPE).map(Lugar::quem).filter(Objects::nonNull).toList();
	}

	/** A caixa à vista, contada do zero; para o teste, também a escolhe. */
	public static int caixa() {
		return caixa;
	}

	public static void testeCaixa(int qual) {
		caixa = qual;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private EquipeTreinador crua, arrumada = EquipeTreinador.VAZIA;

	private EquipeTreinador equipe() {
		final EquipeTreinador agora = minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
		if (agora != crua) {
			crua = agora;
			arrumada = Caixas.arrumar(agora);
		}
		return arrumada;
	}

	// ---------------------------------------------------------------- mover

	/** Manda o pedido ao servidor, se ele vale (a equipe volta sincronizada). */
	public void pedir(String acao, UUID a, UUID b) {
		final OrganizarBando.Pedido p = new OrganizarBando.Pedido(acao, a, b == null ? a : b);
		if (OrganizarBando.aplicar(equipe(), p) != null) {
			ClientPlayNetworking.send(p);
			return;
		}
		avisar("levar".equals(acao) ? "plantel.bando_cheio" : "guardar".equals(acao) ? "plantel.ultimo" : null);
	}

	/** Pede este lugar da Caixa para ele. */
	private void pedirLugar(UUID quem, int casa) {
		if (Caixas.por(equipe(), quem, casa) != null)
			ClientPlayNetworking.send(new Caixas.Pedido(quem, casa));
		else
			avisar("plantel.ultimo");
	}

	private void avisar(@Nullable String qual) {
		solto = null;
		aviso = qual;
		avisoAte = Util.getMillis() + 2500;
	}

	private Lugar lugarEm(double mx, double my) {
		for (Lugar l : lugares)
			if (l.tem(mx, my))
				return l;
		return null;
	}

	/** O clique, ou o Enter, num lugar: pega quem está ali ou solta quem está na mão. */
	private void tocar(Lugar l, int mx, int my) {
		if (naMao != null)
			soltar(l, mx, my);
		else if (l.quem() == null)
			return; // outro clique antes do desenho seguinte: quem estava na mão já foi solto
		else if (comShift && l.noBando())
			pedirLugar(l.quem().id(), Caixas.livre(equipe(), caixa));
		else if (comShift)
			pedir("levar", l.quem().id(), null);
		else
			naMao = l;
	}

	/** Solta quem está no mouse neste lugar (null = fora de tudo: ele volta para onde estava). */
	private void soltar(Lugar onde, double mx, double my) {
		final Lugar de = naMao;
		if (de == null) // a placa, clicada duas vezes antes do desenho seguinte
			return;
		naMao = null;
		final UUID quem = de.quem().id(), outro = onde == null || onde.quem() == null ? null : onde.quem().id();
		// fora de tudo, no próprio lugar, numa vaga do Bando para quem já é dele, numa caixa cheia do quadro ou entre dois achados (que não estão no lugar deles): nada muda
		if (onde == null || quem.equals(outro) || !onde.noBando() && onde.casa() < 0 || !de.noBando() && !onde.noBando() && procurando() || outro == null && de.noBando() && onde.noBando())
			return;
		solto = quem;
		soltoEm = new Voo(mx - FIGURA / 2.0, my - FIGURA / 2.0, Util.getMillis());
		if (!onde.noBando())
			pedirLugar(quem, onde.casa());
		else if (outro != null)
			pedir("trocar", quem, outro);
		else
			pedir("levar", quem, null);
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		dicaEmbaixo = false;
		sabe = null;
		final EquipeTreinador eq = equipe();
		arrumar(eq);
		final boolean guardando = naMao != null && naMao.noBando();
		final List<FormattedCharSequence> dica = new ArrayList<>();

		Terreiro.tabua(g, x0, y0, largura, altura, false);
		final int total = eq.reservas().size();
		titulo(g, total, mx, my, dica);
		Galinheiro.sprite(g, "poleiro", poleiroX - 4, topo + 33, POLEIRO_L + 8, 9);
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++)
			vaga(g, lugares.get(i), "vaga" + i, mx, my, dica);
		prontos(g, eq, mx, my, dica);
		g.fill(ninhosX, y0 + 77, x0 + largura - MARGEM, y0 + 78, 0x70000000);
		g.fill(ninhosX, y0 + 78, x0 + largura - MARGEM, y0 + 79, 0x28FFE8C8);
		if (!guardando) {
			buscaEFiltros(g, eq, mx, my, tick, dica);
			arrumador(g, mx, my, dica);
		} else
			botao(g, "placa", ninhosX, linhaY(), largura - 2 * MARGEM, LINHA_A, Textos.s("plantel.guardar"), eq.equipe().size() > 1, mx, my,
					() -> soltar(lugares.getLast(), mx, my));

		g.renderOutline(ninhosX - 1, ninhosY - 1, COLUNAS * CELULA + 2, LINHAS * CELULA + 2, 0xFF1A0E08);
		fundo = quadro || procurando() ? "" : Capas.de(minecraft.player, caixa).fundo();
		if (!fundo.isEmpty())
			Cenario.lugar(g, fundo, ninhosX, ninhosY, COLUNAS * CELULA, LINHAS * CELULA, ninhosY + LINHAS * CELULA - 12, mx, my);
		if (quadro)
			tampas(g, eq, mx, my, dica);
		else
			for (int i = 0; i < Caixas.LUGARES; i++)
				ninho(g, lugares.get(EquipeTreinador.VAGAS_EQUIPE + i), i, mx, my, dica);
		lado(g, -1, mx, my, dica);
		lado(g, 1, mx, my, dica);
		todas(g, mx, my, dica);
		pe(g);
		if (procurando() ? aparecem.isEmpty() : total == 0 && !quadro)
			recado(g, Textos.s(total == 0 ? "plantel.vazio" : "plantel.ninguem"));
		if (comPainel)
			painel(g, eq, mx, my, dica);
		toque.contorno(g);
		voar(g);

		if (naMao != null) {
			// pelo teclado não há ponteiro à vista: ele flutua por cima do lugar escolhido
			final boolean teclado = !toque.escolhida().isEmpty();
			if (teclado)
				figura(g, naMao.quem().especie(), mx - FIGURA / 2 + 2, my - FIGURA / 2, FIGURA, 0x50000000);
			figura(g, naMao.quem().especie(), mx - FIGURA / 2, my - FIGURA / 2 - (teclado ? 9 + (int) Math.round(1.5 * Math.sin(Util.getMillis() / 160.0)) : 2), FIGURA, INTEIRO);
		} else if (dicaEmbaixo)
			Terreiro.dicaEm(g, font, dica, Math.min(prontosX - 8, width - 20 - dica.stream().mapToInt(font::width).max().orElse(0)), prontoY(BandosProntos.QUANTOS) + 15);
		else if (!dica.isEmpty() && voos.isEmpty() && solto == null && sabe != null) {
			final List<ClientTooltipComponent> partes = new ArrayList<>(dica.stream().map(ClientTooltipComponent::create).toList());
			partes.add(sabeEm, new Oficios.NaDica(sabe));
			Terreiro.dicaComDesenho(g, font, partes, mx, my);
		} else if (!dica.isEmpty() && voos.isEmpty() && solto == null)
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Quem está embaixo do mouse, grande, do lado direito; sem ninguém, o último que esteve. */
	private void painel(GuiGraphics g, EquipeTreinador eq, int mx, int my, List<FormattedCharSequence> dica) {
		final Guardado visto = naMao != null ? naMao.quem() : sabe, quem;
		if (visto != null)
			deOlho = visto.id();
		quem = deOlho != null && eq.achar(deOlho) instanceof Guardado q ? q : Escolhendo.de(minecraft.player);
		if (quem == null)
			return;
		if (sabe != null) { // o painel já conta tudo
			dica.clear();
			sabe = null;
		}
		painel.desenhar(g, font, toque, quem, x0 + largura + 8, y0, altura, mx, my, dica, () -> minecraft.setScreen(new TelaGaleto(this, quem)));
	}

	private void quemE(Guardado quem, List<FormattedCharSequence> dica) {
		dica.addAll(Galinheiro.dicaComPena(font, quem));
		sabe = quem;
		sabeEm = dica.size();
	}

	/** Põe cada um no seu lugar. Se a equipe mudou, quem trocou de lugar (ou ganhou estrela) voa do antigo para o novo. */
	private void arrumar(EquipeTreinador eq) {
		final EquipeTreinador antes = vista;
		if (eq != antes) {
			vista = eq;
			aparecem = procurando() ? FiltroPlantel.ver(eq.reservas(), procurado, filtro, g -> Apelidos.nome(g).getString()) : List.of();
			if (naMao != null && eq.achar(naMao.quem().id()) == null)
				naMao = null;
		}
		caixa = Math.min(caixa, Caixas.quantas(eq) - 1);
		pagina = Math.min(pagina, paginas() - 1);
		final List<Lugar> deAntes = lugares;
		lugares = new ArrayList<>();
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++)
			lugares.add(new Lugar(poleiroX + i * VAGA, topo, VAGA, VAGA_A, i, -1, i < eq.equipe().size() ? eq.equipe().get(i) : null));
		final Map<Integer, Guardado> mora = new HashMap<>();
		eq.reservas().forEach(g -> mora.put(g.memoria().vaga(), g));
		if (quadro)
			for (int i = 0; i < naFolha(); i++) {
				final int livre = Caixas.livre(eq, primeira() + i);
				lugares.add(new Lugar(ninhosX + i % COLUNAS * CELULA, ninhosY + i / COLUNAS * TAMPA, CELULA, TAMPA, -1, livre / Caixas.LUGARES == primeira() + i ? livre : -1, null));
			}
		else
			for (int i = 0; i < Caixas.LUGARES; i++) {
				final int k = pagina * Caixas.LUGARES + i;
				final Guardado quem = !procurando() ? mora.get(caixa * Caixas.LUGARES + i) : k < aparecem.size() ? aparecem.get(k) : null;
				lugares.add(new Lugar(ninhosX + i % COLUNAS * CELULA, ninhosY + i / COLUNAS * CELULA, CELULA, CELULA, -1,
						quem != null ? quem.memoria().vaga() : procurando() ? Caixas.livre(eq, caixa) : caixa * Caixas.LUGARES + i, quem));
			}
		// com um do Bando na mão, a placa "Guardar na Caixa" vale como o primeiro ninho livre
		if (naMao != null && naMao.noBando())
			lugares.add(new Lugar(ninhosX, linhaY(), largura - 2 * MARGEM, LINHA_A, -1, Caixas.livre(eq, caixa), null));
		if (eq != antes && antes != null)
			decolar(antes, deAntes);
		else if (soltoEm != null && Util.getMillis() - soltoEm.inicio() > 600)
			solto = null;
	}

	private void decolar(EquipeTreinador antes, List<Lugar> deAntes) {
		final long agora = Util.getMillis();
		for (Lugar de : deAntes) {
			if (de.quem() == null)
				continue;
			final UUID id = de.quem().id();
			final Guardado g = vista.achar(id);
			if (g == null)
				continue;
			final int vaga = vista.equipe().indexOf(g);
			if (vaga != de.vaga() || !de.noBando() && (g.memoria().vaga() != de.casa() || procurando() && g.memoria().favorito() != de.quem().memoria().favorito()))
				voos.put(id, id.equals(solto) ? new Voo(soltoEm.x(), soltoEm.y(), agora) : new Voo(de.figuraX(), de.figuraY(), agora));
		}
		solto = null;
	}

	/** Os que estão no ar. Quem vai para uma fileira fora da vista some por cima dos ninhos. */
	private void voar(GuiGraphics g) {
		final long agora = Util.getMillis();
		voos.values().removeIf(v -> agora - v.inicio() >= VOO);
		voos.forEach((id, v) -> {
			final Guardado quem = vista.achar(id);
			if (quem == null)
				return;
			final double t = (agora - v.inicio()) / (double) VOO, anda = 1 - Math.pow(1 - t, 3);
			final Lugar para = lugares.stream().filter(l -> l.quem() != null && l.quem().id().equals(id)).findFirst().orElse(null);
			final double x = para == null ? v.x() : para.figuraX(), y = para == null ? ninhosY - FIGURA : para.figuraY();
			figura(g, quem.especie(), (int) Math.round(Mth.lerp(anda, v.x(), x)),
					(int) Math.round(Mth.lerp(anda, v.y(), y) - 10 * Math.sin(Math.PI * t)), FIGURA,
					para == null ? (int) (255 * (1 - t)) << 24 | 0xFFFFFF : INTEIRO);
		});
		if (solto != null && vista.achar(solto) != null)
			figura(g, vista.achar(solto).especie(), (int) soltoEm.x(), (int) soltoEm.y(), FIGURA, INTEIRO);
	}

	/** Fora do lugar (na mão ou solto agora), ou embaixo de quem está na mão e vai entrar ali. */
	private boolean esmaecido(Guardado g, boolean alvo) {
		return alvo || naMao != null && naMao.quem().id().equals(g.id()) || g.id().equals(solto);
	}

	/** Põe o lugar entre o que se toca: quem mora nele ou, com alguém na mão, qualquer um. Aceso, a estrela dele também aparece. */
	private boolean aceso(Lugar l, String nome, int mx, int my) {
		if (l.quem() == null && naMao == null)
			return false;
		final Runnable ficha = naMao != null ? () -> naMao = null : () -> minecraft.setScreen(new TelaGaleto(this, l.quem()));
		return toque.por(nome, l.x(), l.y(), l.w(), l.h(), mx, my, () -> tocar(l, mx, my), ficha) || toque.escolhida("estrela." + nome);
	}

	/** Vaga do poleiro: o galeto em cima da vara e o nível na plaquinha pendurada. */
	private void vaga(GuiGraphics g, Lugar l, String nome, int mx, int my, List<FormattedCharSequence> dica) {
		final Guardado quem = l.quem();
		final boolean sob = aceso(l, nome, mx, my), alvo = naMao != null && (quem != null || !naMao.noBando());
		if (alvo && sob)
			g.renderOutline(l.x() + 1, l.y(), l.w() - 2, l.h(), Terreiro.DOURADO);
		if (quem == null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), l.x() + 8, l.y() + 8, 26, 26,
					alvo ? 0xE0FFC23D : 0x60FFE8C8);
			return;
		}
		final boolean apagado = !FiltroPlantel.passa(quem, procurado, filtro, x -> Apelidos.nome(x).getString());
		if (!voos.containsKey(quem.id()))
			figura(g, quem.especie(), l.figuraX(), l.figuraY() - (sob && naMao == null ? 2 : 0), FIGURA,
					esmaecido(quem, alvo && sob) ? FANTASMA : apagado ? SEM_LUZ : INTEIRO);
		// a plaquinha do nível, pendurada na vara por dois fios
		final String nv = String.valueOf(quem.individuo().nivel());
		final int w = Math.max(16, font.width(nv) + 8), x = l.x() + (l.w() - w) / 2, y = l.y() + 45;
		g.fill(x + 3, y - 4, x + 4, y + 1, 0xFFB08A5A);
		g.fill(x + w - 4, y - 4, x + w - 3, y + 1, 0xFFB08A5A);
		Terreiro.placa(g, x, y, w, 12, sob, true);
		g.drawString(font, nv, x + (w - font.width(nv)) / 2 + (nv.length() == 1 ? 1 : 0), y + 2, Terreiro.TEXTO, true);
		final boolean escolhido = quem == Escolhendo.de(minecraft.player);
		if (escolhido) // a setinha dourada em cima da cabeça dele
			for (int i = 0; i < 5; i++)
				g.fill(l.x() + l.w() / 2 - 4 + i, l.y() - 4 + i, l.x() + l.w() / 2 + 5 - i, l.y() - 3 + i, Terreiro.DOURADO);
		if (!voos.containsKey(quem.id()))
			Galinheiro.pena(g, quem, l.x() + l.w() - Galinheiro.PENA, l.y());
		estrela(g, quem, "estrela." + nome, l.x() + 1, l.y(), sob, mx, my, dica);
		if (sob && dica.isEmpty()) {
			quemE(quem, dica);
			if (escolhido)
				dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t("plantel.escolhido")));
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("plantel.ficha")));
		}
	}

	/** Um caixote de ninho do plantel, com o nível no canto (como a quantidade num espaço do inventário). */
	private void ninho(GuiGraphics g, Lugar l, int k, int mx, int my, List<FormattedCharSequence> dica) {
		if (fundo.isEmpty())
			Galinheiro.sprite(g, "ninho_" + (1 + (k * 7 + k / 5) % 3), l.x(), l.y(), CELULA, CELULA);
		else
			vidro(g, l.x(), l.y(), l.quem() != null);
		final Guardado quem = l.quem();
		final boolean sob = aceso(l, "ninho" + k, mx, my), alvo = sob && (naMao == null || naMao.noBando() || !procurando());
		if (alvo)
			g.renderOutline(l.x(), l.y(), CELULA, CELULA, Terreiro.DOURADO);
		if (quem == null)
			return;
		if (!voos.containsKey(quem.id()))
			figura(g, quem.especie(), l.figuraX(), l.figuraY() - (sob && naMao == null ? 1 : 0), FIGURA, esmaecido(quem, alvo && naMao != null) ? FANTASMA : INTEIRO);
		final String nv = String.valueOf(quem.individuo().nivel());
		final int nx = l.x() + CELULA - 1 - font.width(nv), ny = l.y() + CELULA - 9;
		g.fill(nx - 2, ny - 1, l.x() + CELULA - 1, ny + 8, 0xC0241309);
		g.drawString(font, nv, nx, ny, Terreiro.TEXTO, false);
		if (!voos.containsKey(quem.id()))
			Galinheiro.pena(g, quem, l.x() + CELULA - Galinheiro.PENA - 1, l.y() + 1);
		estrela(g, quem, "estrela.ninho" + k, l.x() + 1, l.y() + 1, sob, mx, my, dica);
		if (sob && dica.isEmpty()) {
			quemE(quem, dica);
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("plantel.ficha")));
		}
	}

	/** Um lugar por cima da paisagem da caixa: a beira marcada, e uma sombra macia onde mora alguém. */
	static void vidro(GuiGraphics g, int x, int y, boolean mora) {
		if (mora)
			g.fill(x + 1, y + 1, x + CELULA - 1, y + CELULA - 1, 0x48140A04);
		g.renderOutline(x, y, CELULA, CELULA, 0x50140A04);
		g.fill(x + 1, y + 1, x + CELULA - 1, y + 2, 0x24FFFFFF);
	}

	/** O nome da caixa à vista na faixa, com o lápis que abre a capa dela ({@link TelaCapa}). */
	private void titulo(GuiGraphics g, int total, int mx, int my, List<FormattedCharSequence> dica) {
		final int cx = x0 + largura / 2;
		if (quadro || procurando()) {
			Terreiro.faixaTitulo(g, font, cx, y0 - 7, quadro ? Textos.s("caixa.todas_elas", total) : Textos.conta("caixa.achados", aparecem.size()).getString(),
					procurando() ? Terreiro.PANO_VERDE : Terreiro.PANO_DOURADO);
			return;
		}
		final String nome = nome(minecraft.player, caixa);
		final int w = font.width(nome) + 12;
		final boolean s = toque.por("capa", cx - w / 2 - 8, y0 - 7, w + 16, 17, mx, my, () -> minecraft.setScreen(new TelaCapa(this, caixa)));
		Terreiro.faixaTitulo(g, font, cx, y0 - 7, nome + "   ", Terreiro.PANO_DOURADO);
		TelaGaleto.lapis(g, cx + w / 2 - 8, y0 - 3, s ? Terreiro.DOURADO : Terreiro.TEXTO);
		if (s && naMao == null)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("caixa.capa.dica")));
	}

	/** O nome que a pessoa deu a esta caixa; sem nome, o número dela. */
	static String nome(net.minecraft.world.entity.player.@Nullable Player p, int qual) {
		final String n = Capas.de(p, qual).nome();
		return n.isEmpty() ? Textos.s("caixa.numero", qual + 1) : n;
	}

	/** Põe a caixa à vista em ordem. Cada clique experimenta a ordem seguinte: pelo número, pelo nível, pelo elemento, pela raridade. */
	private void ordenar() {
		final Capas.Ordem[] todas = Capas.Ordem.values();
		for (int i = 1; i <= todas.length; i++) {
			final int o = (ordem + i) % todas.length;
			if (Capas.ordenar(equipe(), caixa, todas[o]) == null)
				continue;
			ordem = o;
			ClientPlayNetworking.send(new Capas.Arrumar(caixa, o));
			avisar("caixa.ordem." + todas[o].name().toLowerCase(java.util.Locale.ROOT));
			return;
		}
		avisar("caixa.ordem.pronta");
	}

	/** Cheia = favorito. A vazia só aparece com o galeto aceso. */
	private void estrela(GuiGraphics g, Guardado quem, String nome, int x, int y, boolean sob, int mx, int my, List<FormattedCharSequence> dica) {
		final boolean favorito = quem.memoria().favorito();
		final boolean nela = sob && naMao == null && toque.por(nome, x - 1, y - 1, 13, 13, mx, my, () -> pedir("favorito", quem.id(), null));
		if (favorito || sob && naMao == null)
			Galinheiro.sprite(g, favorito != nela ? "estrela" : "estrela_vazia", x, y - (nela ? 1 : 0), 11, 11);
		if (nela)
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t(favorito ? "plantel.favorito" : "plantel.favoritar")));
	}

	/** A primeira caixa da folha do quadro que está à vista, e quantas cabem nela: cinquenta por folha. */
	private static int primeira() {
		return caixa / Caixas.MINIMO * Caixas.MINIMO;
	}

	private int naFolha() {
		return Math.min(Caixas.MINIMO, Caixas.quantas(equipe()) - primeira());
	}

	/** O quadro: todas as caixas de uma vez, cada uma com o número e o tanto que está cheia. */
	private void tampas(GuiGraphics g, EquipeTreinador eq, int mx, int my, List<FormattedCharSequence> dica) {
		final int[] cheias = new int[naFolha()];
		eq.reservas().forEach(x -> {
			final int c = x.memoria().vaga() / Caixas.LUGARES - primeira();
			if (c >= 0 && c < cheias.length)
				cheias[c]++;
		});
		g.fill(ninhosX, ninhosY, ninhosX + COLUNAS * CELULA, ninhosY + LINHAS * CELULA, 0x90140A04);
		for (int i = 0; i < cheias.length; i++) {
			final Lugar l = lugares.get(EquipeTreinador.VAGAS_EQUIPE + i);
			final int n = primeira() + i;
			final boolean s = toque.por("caixa" + n, l.x(), l.y(), l.w(), l.h(), mx, my, naMao != null ? () -> soltar(l, mx, my) : () -> {
				caixa = n;
				quadro = false;
			});
			Galinheiro.sprite(g, cheias[i] == 0 && !s && n != caixa ? "tampa_off" : s || n == caixa ? "tampa_sobre" : "tampa", l.x() + 1, l.y() + 1, CELULA - 2, TAMPA - 2);
			final Regioes.Regiao r = Regioes.de(Capas.de(minecraft.player, n).fundo());
			if (r != null) { // a janelinha da paisagem na tampa
				g.enableScissor(l.x() + 3, l.y() + 3, l.x() + CELULA - 3, l.y() + TAMPA - 3);
				Paisagem.desenhar(g, r, l.x() + (CELULA - Paisagem.L) / 2, l.y() + TAMPA - 3 - Paisagem.A, 1, true);
				g.disableScissor();
			}
			final String num = String.valueOf(n + 1);
			if (r != null) {
				final int nl = font.width(num) + 5;
				g.fill(l.x() + (l.w() - nl) / 2, l.y() + 3, l.x() + (l.w() + nl) / 2, l.y() + 13, 0xC0241309);
			}
			g.drawString(font, num, l.x() + (l.w() - font.width(num)) / 2, l.y() + 4, n == caixa ? Terreiro.DOURADO : cheias[i] > 0 ? Terreiro.TEXTO : Terreiro.SUAVE, true);
			if (cheias[i] > 0)
				g.fill(l.x() + 5, l.y() + 14, l.x() + 5 + Math.max(1, (l.w() - 10) * cheias[i] / Caixas.LUGARES), l.y() + 16, cheias[i] == Caixas.LUGARES ? 0xFFE8663A : 0xFF8FD14F);
			if (s)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("caixa.tampa", nome(minecraft.player, n), cheias[i], Caixas.LUGARES)));
		}
	}

	/** A seta de um lado, da altura dos ninhos. Parar nela com um galeto preso no mouse passa de caixa. */
	private void lado(GuiGraphics g, int para, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = para < 0 ? x0 + 4 : x0 + largura - 18, h = LINHAS * CELULA;
		final boolean s = toque.por(para < 0 ? "antes" : "depois", x, ninhosY, 14, h, mx, my, () -> virar(para));
		Terreiro.placa(g, x, ninhosY, 14, h, s, paginas() > 1);
		for (int i = 0; i < 5; i++) // a ponta
			g.fill(para < 0 ? x + 4 + i : x + 9 - i, ninhosY + h / 2 - i, para < 0 ? x + 5 + i : x + 10 - i, ninhosY + h / 2 + i + 1, s ? Terreiro.DOURADO : Terreiro.TEXTO);
		if (s && naMao == null)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, procurando() ? Textos.t("plantel.quantos", pagina + 1, paginas())
					: net.minecraft.network.chat.Component.literal(nome(minecraft.player, Math.floorMod(caixa + para, paginas())))));
		if (naMao == null || !segurando || naSeta(mx, my) != para) {
			if (seta == para)
				seta = 0;
		} else if (seta != para) {
			seta = para;
			setaDesde = Util.getMillis();
		} else if (Util.getMillis() - setaDesde > VIRA) {
			setaDesde = Util.getMillis();
			virar(para);
		}
	}

	/** A placa que abre e fecha o quadro das caixas. */
	private void todas(GuiGraphics g, int mx, int my, List<FormattedCharSequence> dica) {
		final String t = Textos.s("caixa.todas");
		final int w = font.width(t) + 10, x = x0 + largura - 6 - w, y = y0 - 6;
		final boolean s = toque.por("quadro", x, y, w, 14, mx, my, () -> {
			if (procurando()) {
				filtro = null;
				busca.setValue("");
			}
			quadro = !quadro;
		});
		Terreiro.placa(g, x, y, w, 14, s || quadro, true);
		g.drawString(font, t, x + 5, y + 3, quadro ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		if (s && !quadro)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("caixa.todas.dica")));
	}

	/** O recado do pé: o que não deu certo ou o que fazer agora; do outro lado, quantos moram na caixa à vista. */
	private void pe(GuiGraphics g) {
		final int y = ninhosY + LINHAS * CELULA + 6;
		final boolean avisando = aviso != null && Util.getMillis() < avisoAte;
		g.drawString(font, Textos.s(avisando ? aviso : naMao == null ? "plantel.arraste" : "plantel.na_mao"), ninhosX, y, avisando || naMao != null ? Terreiro.DOURADO : Terreiro.SUAVE, true);
		final String n = quadro ? "" : procurando() ? Textos.s("plantel.quantos", pagina + 1, paginas()) : visiveis().size() + "/" + Caixas.LUGARES;
		g.drawString(font, n, ninhosX + COLUNAS * CELULA - font.width(n), y, Terreiro.TEXTO, true);
	}

	private void buscaEFiltros(GuiGraphics g, EquipeTreinador eq, int mx, int my, float tick, List<FormattedCharSequence> dica) {
		final int y = linhaY();
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), ninhosX, y, BUSCA_L, LINHA_A);
		if (busca.isFocused())
			g.renderOutline(ninhosX, y, BUSCA_L, LINHA_A, Terreiro.DOURADO);
		Galinheiro.sprite(g, "lupa", ninhosX + 3, y + 3, 12, 12);
		if (procurado.isEmpty() && !busca.isFocused())
			g.drawString(font, Textos.s("plantel.buscar"), busca.getX(), busca.getY(), LivroAntigo.SEPIA, false);
		// o papel inteiro é clicável, não só a linha de texto
		toque.por("busca", ninhosX, y, BUSCA_L, LINHA_A, mx, my, () -> setFocused(busca));
		busca.render(g, mx, my, tick);
		if (!procurado.isEmpty()) {
			final int x = ninhosX + BUSCA_L - 12;
			final boolean s = toque.por("limpar", x - 1, y + 2, 11, 14, mx, my, () -> busca.setValue(""));
			g.drawString(font, "×", x + 2, y + 5, s ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA_SUAVE, false);
		}

		for (int i = 0; i < FILTROS.length; i++) {
			final int x = filtroX(i);
			final Elemento e = FILTROS[i];
			final boolean ativo = e == filtro, s = toque.por("filtro" + i, x, y, LINHA_A, LINHA_A, mx, my, () -> {
				filtro = e;
				procurou();
			});
			Terreiro.placa(g, x, y, LINHA_A, LINHA_A, ativo || s, true);
			if (e == null)
				Galinheiro.sprite(g, "tudo", x + 3, y + 3, 12, 12);
			else
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(e)), x + 3, y + 3, 12, 12);
			// o ativo aponta para os ninhos: não é só a cor que o diferencia
			if (ativo)
				for (int k = 0; k < 3; k++)
					g.fill(x + 6 + k, y + LINHA_A + k, x + 12 - k, y + LINHA_A + k + 1, Terreiro.DOURADO);
			if (s)
				dica.addAll(Galinheiro.frase(font, e == null ? 0xFFF4E0 : e.cor, e == null ? Textos.t("plantel.todos")
						: net.minecraft.network.chat.Component.literal(e.nome(Textos.Lingua.daTela()))));
		}
	}

	/** O botão que arruma a caixa à vista, no fim da linha dos filtros. */
	private void arrumador(GuiGraphics g, int mx, int my, List<FormattedCharSequence> dica) {
		final boolean vale = !quadro && !procurando() && !visiveis().isEmpty();
		final int x = filtroX(FILTROS.length) + 2, w = ninhosX + COLUNAS * CELULA - x;
		if (w < 30)
			return;
		if (botao(g, "ordenar", x, linhaY(), w, LINHA_A, Textos.s("caixa.ordenar"), vale, mx, my, this::ordenar))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("caixa.ordenar.dica")));
	}

	/** Os três Bandos prontos: clicar num troca de time; o botão ao lado guarda ali o de agora. */
	private void prontos(GuiGraphics g, EquipeTreinador eq, int mx, int my, List<FormattedCharSequence> dica) {
		final List<UUID> deAgora = eq.equipe().stream().map(Guardado::id).toList();
		boolean naCerteza = false;
		for (int i = 0; i < BandosProntos.QUANTOS; i++) {
			final int n = i, y = prontoY(i), x = prontosX, bx = x + PRONTO_L + 2;
			final List<UUID> ids = minecraft == null || minecraft.player == null ? List.of() : BandosProntos.de(minecraft.player, i);
			final List<Guardado> quem = new ArrayList<>();
			ids.forEach(id -> quem.add(eq.achar(id)));
			final boolean alguem = quem.stream().anyMatch(Objects::nonNull);
			final boolean emUso = alguem && deAgora.equals(quem.stream().filter(Objects::nonNull).map(Guardado::id).toList());
			final boolean s = naMao == null && (ids.isEmpty() || alguem && !emUso
					? toque.por("pronto" + i, x, y, PRONTO_L, PRONTO_A, mx, my, () -> ClientPlayNetworking.send(new BandosProntos.Pedido(ids.isEmpty(), n)))
					: toque.ler("pronto" + i, x, y, PRONTO_L, PRONTO_A, mx, my));
			Terreiro.placa(g, x, y, PRONTO_L, PRONTO_A, emUso || s && alguem, alguem);
			g.drawString(font, String.valueOf(i + 1), x + 6, y + 5, alguem ? Terreiro.DOURADO : Terreiro.APAGADO, true);
			for (int k = 0; k < EquipeTreinador.VAGAS_EQUIPE; k++) {
				final int fx = x + 15 + k * 18;
				final Guardado q = k < quem.size() ? quem.get(k) : null;
				if (q != null) {
					figura(g, q.especie(), fx, y + 1, 16, INTEIRO);
				} else {
					g.fill(fx, y + 2, fx + 15, y + 16, 0x50140A04);
					g.renderOutline(fx, y + 2, 15, 14, 0x40000000);
				}
				if (s && q != null && !toque.escolhida("pronto" + i) && Galinheiro.sobre(mx, my, fx - 1, y, 18, PRONTO_A))
					dica.addAll(Galinheiro.dicaComPena(font, q));
			}
			if (emUso)
				Galinheiro.sprite(g, "certo", x + PRONTO_L - 14, y + 3, 12, 12);
			if (s) {
				if (dica.isEmpty())
					dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("plantel.pronto", i + 1)));
				dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t(ids.isEmpty() ? "plantel.pronto.vazio"
						: !alguem ? "plantel.pronto.ninguem" : emUso ? "plantel.pronto.agora" : "plantel.pronto.trocar")));
			}

			final boolean pode = !deAgora.isEmpty() && !deAgora.equals(ids);
			final boolean sb = naMao == null && pode && toque.por("guardar" + i, bx, y, LINHA_A, PRONTO_A, mx, my, () -> {
				// em cima de um time que ainda tem gente, só no segundo clique
				if (alguem && certeza != n) {
					certeza = n;
					return;
				}
				certeza = -1;
				ClientPlayNetworking.send(new BandosProntos.Pedido(true, n));
			});
			naCerteza |= sb && certeza == n;
			dicaEmbaixo |= s || sb;
			Terreiro.placa(g, bx, y, LINHA_A, PRONTO_A, sb, pode);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Galinheiro.sprite(certeza == n && sb ? "certo" : "guardar"), bx + 3, y + 3, 12, 12, pode ? INTEIRO : 0x70FFFFFF);
			if (sb)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(certeza == n ? "plantel.pronto.certeza" : "plantel.pronto.guardar")));
		}
		if (!naCerteza)
			certeza = -1;
	}

	/** Um recado curto no meio dos ninhos. */
	private void recado(GuiGraphics g, String texto) {
		final int w = font.width(texto) + 20, x = ninhosX + (COLUNAS * CELULA - w) / 2, y = ninhosY + (LINHAS * CELULA - 20) / 2;
		Terreiro.placa(g, x, y, w, 20, false, true);
		g.drawString(font, texto, x + 10, y + 6, Terreiro.TEXTO, true);
	}

	// ---------------------------------------------------------------- mouse e teclado

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final double mx = evento.x(), my = evento.y();
		if (!busca.isMouseOver(mx, my))
			setFocused(null);
		if (naMao != null) {
			// a seta e o quadro viram a caixa sem largar o galeto; o botão direito desiste
			if (evento.button() == 0 && (naSeta(mx, my) != 0 || Galinheiro.sobre(mx, my, x0 + largura - 6 - font.width(Textos.s("caixa.todas")) - 10, y0 - 6, 200, 14)))
				return super.mouseClicked(evento, duplo);
			if (evento.button() == 0)
				soltar(lugarEm(mx, my), mx, my);
			naMao = null;
			return true;
		}
		comShift = evento.hasShiftDown();
		final boolean foi = super.mouseClicked(evento, duplo);
		comShift = false;
		segurando = naMao != null && evento.button() == 0;
		return foi;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		if (naMao != null && evento.button() == 0) {
			final Lugar l = lugarEm(evento.x(), evento.y());
			// solto onde foi pego: era um clique, e ele fica no mouse até o próximo. Na seta, também: a caixa virou com ele na mão
			if (naSeta(evento.x(), evento.y()) == 0 && segurando && (l == null || l.vaga() != naMao.vaga() || l.casa() != naMao.casa()))
				soltar(l, evento.x(), evento.y());
		}
		segurando = false;
		return super.mouseReleased(evento);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (dy != 0)
			virar(dy > 0 ? -1 : 1);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		// Enter acaba de escrever: as teclas de fechar voltam a valer
		if (busca.isFocused() && evento.isConfirmation()) {
			setFocused(null);
			return true;
		}
		// Esc com alguém na mão: ele volta para onde estava
		if (naMao != null && evento.isEscape()) {
			naMao = null;
			return true;
		}
		return super.keyPressed(evento);
	}
}
