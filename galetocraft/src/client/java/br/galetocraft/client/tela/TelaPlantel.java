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
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.FiltroPlantel;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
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
 * Plantel: o galinheiro inteiro em figuras (cartão 30). Em cima, o bando no poleiro e os três Bandos prontos; em baixo, um
 * ninho por galeto guardado, com busca por nome, filtro por elemento e a estrela de favorito.
 * <p>
 * Mover é pegar e soltar: arraste o galeto, ou clique nele e depois no lugar. No poleiro ele entra no bando (e troca com quem
 * estava na vaga); do poleiro para um ninho ocupado os dois trocam; para um ninho vazio, ou para a placa que aparece, ele é
 * guardado. Shift + clique faz isso de uma vez. O botão direito abre a ficha. Pelo teclado, o Enter pega e o Enter solta.
 */
public class TelaPlantel extends TelaBase {
	private static final int CELULA = 34, FIGURA = 32, VAGA = 42, VAGA_A = 57, MARGEM = 12, BARRA = 12;
	/** Altura de tudo o que não é ninho: título, poleiro, busca e beiradas. */
	private static final int FIXO = 113;
	private static final int PRONTO_L = 120, PRONTO_A = 18, POLEIRO_L = VAGA * EquipeTreinador.VAGAS_EQUIPE;
	private static final int BUSCA_L = 100, LINHA_A = 18;
	/** Do primeiro (todos) ao último, como aparecem ao lado da busca: só os elementos que algum galeto tem. */
	private static final Elemento[] FILTROS = Stream.concat(Stream.of((Elemento) null), DadosGaletocraft.get().elementosDosGaletos().stream()).toArray(Elemento[]::new);
	/** Quem muda de lugar leva este tempo para chegar, em milésimos. */
	private static final int VOO = 240;
	private static final int INTEIRO = 0xFFFFFFFF, FANTASMA = 0x46FFFFFF, SEM_LUZ = 0xFF5A4C40;

	private final Screen pai;
	private int x0, y0, largura, altura, colunas, linhas, topo, poleiroX, prontosX, ninhosX, ninhosY;
	private EditBox busca;
	private String procurado = "";
	private Elemento filtro;
	/** Primeira fileira de ninhos à vista. */
	private int fila;

	/** Onde um galeto mora: vaga do bando (0 a 4) ou ninho (−1). Sem ninguém, quem = null. */
	private record Lugar(int x, int y, int w, int h, int vaga, Guardado quem) {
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
	/** Por que o último pedido não valeu, e até quando mostrar. */
	private String aviso;
	private long avisoAte;

	public TelaPlantel(Screen pai) {
		super(Textos.t("plantel.titulo"));
		this.pai = pai;
	}

	@Override
	protected void init() {
		colunas = Math.clamp((width - 16 - 2 * MARGEM - BARRA) / CELULA, 10, 14);
		linhas = Math.clamp((height - 10 - FIXO) / CELULA, 2, 8);
		largura = colunas * CELULA + 2 * MARGEM + BARRA;
		altura = FIXO + linhas * CELULA;
		x0 = (width - largura) / 2;
		y0 = (height - altura) / 2 + 4;
		topo = y0 + 15;
		ninhosX = x0 + MARGEM;
		ninhosY = y0 + FIXO - 9;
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
			rolagem.topo();
			vista = null;
		});
		addWidget(busca);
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
	 * "estrela" deles, com vaga 0 a 4 ou 5 + ninho), "filtro", "pronto", "guardar", "busca", "limpar", "placa", "milho" e "voltar".
	 */
	public int[] onde(String parte, int i) {
		return switch (parte) {
			case "vaga" -> new int[] { poleiroX + i * VAGA + VAGA / 2, topo + 25 };
			case "ninho" -> new int[] { ninhosX + i % colunas * CELULA + CELULA / 2, ninhosY + i / colunas * CELULA + CELULA / 2 };
			case "estrela" -> i < EquipeTreinador.VAGAS_EQUIPE ? new int[] { poleiroX + i * VAGA + 6, topo + 5 }
					: new int[] { onde("ninho", i - EquipeTreinador.VAGAS_EQUIPE)[0] - 11, onde("ninho", i - EquipeTreinador.VAGAS_EQUIPE)[1] - 11 };
			case "filtro" -> new int[] { filtroX(i) + LINHA_A / 2, linhaY() + LINHA_A / 2 };
			case "pronto" -> new int[] { prontosX + 40, prontoY(i) + PRONTO_A / 2 };
			case "guardar" -> new int[] { prontosX + PRONTO_L + 2 + LINHA_A / 2, prontoY(i) + PRONTO_A / 2 };
			case "busca" -> new int[] { ninhosX + 40, linhaY() + LINHA_A / 2 };
			case "limpar" -> new int[] { ninhosX + BUSCA_L - 8, linhaY() + LINHA_A / 2 };
			case "placa" -> new int[] { ninhosX + 150, linhaY() + LINHA_A / 2 };
			case "voltar" -> new int[] { x0 + 16, y0 + 1 };
			case "milho" -> new int[] { ninhosX + colunas * CELULA + 8, ninhosY + 8 + i };
			default -> throw new IllegalArgumentException(parte);
		};
	}

	/** Quem a busca e o filtro deixam ver, na ordem da tela, a partir do primeiro ninho à vista. */
	public List<Guardado> visiveis() {
		return aparecem.stream().skip((long) fila * colunas).limit((long) linhas * colunas).toList();
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	// ---------------------------------------------------------------- mover

	/** Manda o pedido ao servidor, se ele vale (a equipe volta sincronizada). */
	public void pedir(String acao, UUID a, UUID b) {
		final OrganizarBando.Pedido p = new OrganizarBando.Pedido(acao, a, b == null ? a : b);
		if (OrganizarBando.aplicar(equipe(), p) != null) {
			ClientPlayNetworking.send(p);
			return;
		}
		solto = null;
		aviso = "levar".equals(acao) ? "plantel.bando_cheio" : "guardar".equals(acao) ? "plantel.ultimo" : null;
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
		else if (comShift)
			pedir(l.noBando() ? "guardar" : "levar", l.quem().id(), null);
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
		if (onde == null || quem.equals(outro) || !de.noBando() && !onde.noBando())
			return;
		solto = quem;
		soltoEm = new Voo(mx - FIGURA / 2.0, my - FIGURA / 2.0, Util.getMillis());
		if (outro != null)
			pedir("trocar", quem, outro);
		else
			pedir(onde.noBando() ? "levar" : "guardar", quem, null);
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
		Terreiro.faixaTitulo(g, font, x0 + largura / 2, y0 - 7, Textos.s("plantel.titulo") + "  " + eq.reservas().size(), Terreiro.PANO_DOURADO);
		Galinheiro.sprite(g, "poleiro", poleiroX - 4, topo + 33, POLEIRO_L + 8, 9);
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++)
			vaga(g, lugares.get(i), "vaga" + i, mx, my, dica);
		prontos(g, eq, mx, my, dica);
		g.fill(ninhosX, y0 + 77, x0 + largura - MARGEM, y0 + 78, 0x70000000);
		g.fill(ninhosX, y0 + 78, x0 + largura - MARGEM, y0 + 79, 0x28FFE8C8);
		if (!guardando)
			buscaEFiltros(g, eq, mx, my, tick, dica);
		else
			botao(g, "placa", ninhosX, linhaY(), largura - 2 * MARGEM, LINHA_A, Textos.s("plantel.guardar"), eq.equipe().size() > 1, mx, my,
					() -> soltar(lugares.getLast(), mx, my));

		g.renderOutline(ninhosX - 1, ninhosY - 1, colunas * CELULA + 2, linhas * CELULA + 2, 0xFF1A0E08);
		toque.lista(rolagem);
		for (int i = 0; i < colunas * linhas; i++)
			ninho(g, lugares.get(EquipeTreinador.VAGAS_EQUIPE + i), fila * colunas + i, mx, my, dica);
		toque.lista(null);
		rolagem.espiga(g, toque, ninhosX + colunas * CELULA + 4, ninhosY, linhas * CELULA);
		voltar(g, mx, my, dica);
		if (aparecem.isEmpty())
			recado(g, Textos.s(eq.reservas().isEmpty() ? "plantel.vazio" : "plantel.ninguem"));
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
			aparecem = FiltroPlantel.ver(eq.reservas(), procurado, filtro, g -> Apelidos.nome(g).getString());
			if (naMao != null && eq.achar(naMao.quem().id()) == null)
				naMao = null;
		}
		fila = rolagem.medir((aparecem.size() + colunas - 1) / colunas, linhas);
		final List<Lugar> deAntes = lugares;
		lugares = new ArrayList<>();
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++)
			lugares.add(new Lugar(poleiroX + i * VAGA, topo, VAGA, VAGA_A, i, i < eq.equipe().size() ? eq.equipe().get(i) : null));
		for (int i = 0; i < colunas * linhas; i++) {
			final int k = fila * colunas + i;
			lugares.add(new Lugar(ninhosX + i % colunas * CELULA, ninhosY + i / colunas * CELULA, CELULA, CELULA, -1,
					k < aparecem.size() ? aparecem.get(k) : null));
		}
		// com um do bando no mouse, a placa "Guardar no Plantel" vale como um ninho vazio
		if (naMao != null && naMao.noBando())
			lugares.add(new Lugar(ninhosX, linhaY(), largura - 2 * MARGEM, LINHA_A, -1, null));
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
			if (vaga != de.vaga() || g.memoria().favorito() != de.quem().memoria().favorito() && !de.noBando())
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
		if (l.vaga() == 0) {
			final String um = Textos.s("plantel.1");
			g.drawString(font, um, l.x() + l.w() - font.width(um), l.y() + 1, Terreiro.DOURADO, true);
		}
		if (!voos.containsKey(quem.id())) // no canto de cima; no primeiro, embaixo do "1º"
			Galinheiro.pena(g, quem, l.x() + l.w() - Galinheiro.PENA, l.y() + (l.vaga() == 0 ? 11 : 0));
		estrela(g, quem, "estrela." + nome, l.x() + 1, l.y(), sob, mx, my, dica);
		if (sob && dica.isEmpty()) {
			quemE(quem, dica);
			if (l.vaga() == 0)
				dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t("plantel.primeiro")));
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("plantel.ficha")));
		}
	}

	/** Um caixote de ninho do plantel, com o nível no canto (como a quantidade num espaço do inventário). */
	private void ninho(GuiGraphics g, Lugar l, int k, int mx, int my, List<FormattedCharSequence> dica) {
		Galinheiro.sprite(g, "ninho_" + (1 + (k * 7 + k / 5) % 3), l.x(), l.y(), CELULA, CELULA);
		final Guardado quem = l.quem();
		final boolean sob = aceso(l, "ninho" + k, mx, my), alvo = sob && (naMao == null || naMao.noBando());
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

	/** Cheia = favorito. A vazia só aparece com o galeto aceso. */
	private void estrela(GuiGraphics g, Guardado quem, String nome, int x, int y, boolean sob, int mx, int my, List<FormattedCharSequence> dica) {
		final boolean favorito = quem.memoria().favorito();
		final boolean nela = sob && naMao == null && toque.por(nome, x - 1, y - 1, 13, 13, mx, my, () -> pedir("favorito", quem.id(), null));
		if (favorito || sob && naMao == null)
			Galinheiro.sprite(g, favorito != nela ? "estrela" : "estrela_vazia", x, y - (nela ? 1 : 0), 11, 11);
		if (nela)
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t(favorito ? "plantel.favorito" : "plantel.favoritar")));
	}

	private void voltar(GuiGraphics g, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = x0 + 6, y = y0 - 5, w = 21, h = 13;
		final boolean s = toque.por("voltar", x, y, w, h, mx, my, this::onClose);
		Terreiro.placa(g, x, y, w, h, s, true);
		Galinheiro.sprite(g, "voltar", x + 7, y + 3, 7, 7);
		if (s)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("plantel.voltar")));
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
				rolagem.topo();
				vista = null;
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
		final boolean filtrando = filtro != null || !procurado.isBlank(), avisando = aviso != null && Util.getMillis() < avisoAte;
		if (avisando || !eq.reservas().isEmpty()) {
			final String t = avisando ? Textos.s(aviso)
					: filtrando ? Textos.s("plantel.quantos", aparecem.size(), eq.reservas().size()) : Textos.s(naMao == null ? "plantel.arraste" : "plantel.na_mao");
			g.drawString(font, t, x0 + largura - MARGEM - font.width(t), y + 5, avisando || naMao != null && !filtrando ? Terreiro.DOURADO : filtrando ? Terreiro.TEXTO : Terreiro.SUAVE, true);
		}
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
		final int w = font.width(texto) + 20, x = ninhosX + (colunas * CELULA - w) / 2, y = ninhosY + (linhas * CELULA - 20) / 2;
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
			// botão direito desiste
			if (evento.button() == 0)
				soltar(lugarEm(mx, my), mx, my);
			naMao = null;
			return true;
		}
		comShift = evento.hasShiftDown();
		final boolean foi = super.mouseClicked(evento, duplo);
		comShift = false;
		return foi;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		if (naMao != null && evento.button() == 0) {
			final Lugar l = lugarEm(evento.x(), evento.y());
			// solto onde foi pego: era um clique, e ele fica no mouse até o próximo
			if (l == null || l.x() != naMao.x() || l.y() != naMao.y())
				soltar(l, evento.x(), evento.y());
		}
		return super.mouseReleased(evento);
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
