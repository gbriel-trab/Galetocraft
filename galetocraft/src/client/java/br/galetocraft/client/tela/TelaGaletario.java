package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.guia.Passo;
import br.galetocraft.itens.Premios;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Proximo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Galetário (tecla H): o livro dos galetos, com estética de livro antigo (pedido do dono, 21/11): capa de couro
 * com cantoneiras douradas, duas páginas de pergaminho com lombada, fitas marcadoras como abas e texto em tinta.
 * <ul>
 * <li><b>Começo</b> (páginas 1–2): {@link PaginaComeco "como se joga"}, passo a passo, a roda dos elementos (setas = ×2, modelo do dono) e,
 * para quem já aprendeu tudo, o "E agora?".</li>
 * <li><b>Espécies</b> (da página 3 em diante): as pranchas numeradas, 24 em cada folha. Só o que já foi capturado mostra o ícone e o
 * nome (status só depois de obter o galeto, pedido do dono); o resto é silhueta em sépia.</li>
 * <li><b>Galolpeteca</b>: os golpes.</li>
 * <li><b>Plumas</b>: o estandarte com as sete plumas dos Mestres e o lugar onde cada um acampa. Abre-se pelas metas ({@link TelaCaderneta}).</li>
 * </ul>
 * Pouco texto: o detalhe aparece ao passar o mouse.
 */
public class TelaGaletario extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, TINTA_VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, SEPIA_CLARA = LivroAntigo.SEPIA_CLARA;

	/** Aba lembrada enquanto o jogo está aberto: 0 = Começo, 1 = Espécies, 2 = Galolpeteca, 3 = Plumas. */
	private static int abaLembrada = 0;
	private int aba;
	/** Pranchas em cada página (3 colunas × 4 linhas), e a folha das espécies em que o livro ficou aberto. */
	private static final int COLUNAS = 3, LINHAS = 4, POR_FOLHA = 2 * COLUNAS * LINHAS, SETA = 12;
	private static int folhaLembrada;
	private final Lingua lingua = Lingua.daTela();
	/** O passo em que o Começo abre; null = o da vez. */
	private @Nullable Passo abre;

	public TelaGaletario() {
		this(abaLembrada);
	}

	/** "Como se joga", aberto neste passo. */
	public static TelaGaletario noPasso(Passo passo) {
		final TelaGaletario t = new TelaGaletario(0);
		t.abre = passo;
		return t;
	}

	/** Abre numa aba específica (0 = Começo, 1 = Espécies, 2 = Galolpeteca, 3 = Plumas). */
	public TelaGaletario(int aba) {
		super(Textos.t("especie.livro"));
		this.aba = aba;
		Agora.olharDeNovo();
	}

	public static void registrar() {
		Achados.registrar();
		Compadre.registrar();
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	/** O que o jogador já descobriu (encontros, capturas, níveis). */
	private br.galetocraft.captura.Descobertas descobertas() {
		return minecraft == null || minecraft.player == null ? br.galetocraft.captura.Descobertas.VAZIA
				: br.galetocraft.captura.Descobertas.de(minecraft.player);
	}

	/** Espécies que o jogador tem (equipe + reservas), na ordem em que aparecem. */
	private Set<String> capturadas() {
		final Set<String> s = new LinkedHashSet<>();
		final EquipeTreinador eq = equipe();
		eq.equipe().forEach(g -> s.add(g.especie()));
		eq.reservas().forEach(g -> s.add(g.especie()));
		return s;
	}

	private static Identifier sprite(String nome) {
		return LivroAntigo.sprite(nome);
	}

	// ---------------------------------------------------------------- o livro

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("especie.livro"));
		final int py = lv.py(), ph = lv.ph(), meio = lv.meio(), pe = lv.pe(), pd = lv.pd();

		if (aba == 0)
			comeco().desenhar(g, pe, meio, pd, py, ph, mx, my);
		else if (aba == 1)
			especies(g, pe, meio, pd, py, ph, mx, my);
		else if (aba == 3)
			plumas().desenhar(g, vencidos(), pe, meio, pd, py, ph, mx, my);
		else
			galolpeteca().desenhar(g, descobertas(), pe, meio, pd, py, ph, mx, my);
		final int pag = 1 + 2 * (aba == 0 ? 0 : aba == 1 ? 1 + folha() : aba - 1 + folhas());
		LivroAntigo.numeroPagina(g, font, (pe + meio) / 2, py + ph - 11, String.valueOf(pag));
		LivroAntigo.numeroPagina(g, font, (meio + pd) / 2, py + ph - 11, String.valueOf(pag + 1));

		// as fitas (abas) penduradas na faixa de couro do topo e as orelhas da beira
		Marcadores.desenhar(g, font, toque, lv, this, aba, null, k -> {
			aba = k;
			abaLembrada = k;
		}, mx, my);
		toque.contorno(g);
	}

	/** Abre o Galetário numa aba, vindo de uma página que é uma tela à parte ({@link TelaDoLivro}). */
	static void abrirNaAba(int aba) {
		abaLembrada = aba;
		Minecraft.getInstance().setScreen(new TelaGaletario(aba));
	}

	// ---------------------------------------------------------------- Espécies (da página 3 em diante)

	/** Quantas folhas (de duas páginas) as espécies ocupam. */
	private static int folhas() {
		return Math.max(1, -Math.floorDiv(-DadosGaletocraft.get().totalEspecies(), POR_FOLHA));
	}

	private static int folha() {
		return Math.clamp(folhaLembrada, 0, folhas() - 1);
	}

	private static void virar(int para) {
		folhaLembrada = Math.clamp(folha() + para, 0, folhas() - 1);
	}

	/** 12 pranchas em cada página. */
	private void especies(GuiGraphics g, int pe, int meio, int pd, int py, int ph, int mx, int my) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int folha = folha(), total = Math.min(d.totalEspecies(), (folha + 1) * POR_FOLHA);
		final br.galetocraft.captura.Descobertas desc = descobertas();
		final int colunas = COLUNAS, linhas = LINHAS, porPagina = colunas * linhas, esp = 3, vao = 1; // quase encostadas: assim cabe "Salambrasa"
		List<FormattedCharSequence> dica = null;
		for (int n = folha * POR_FOLHA + 1; n <= total; n++) {
			final Especie e = d.especie(n);
			if (e == null)
				continue;
			final int i = (n - 1) % porPagina;
			final boolean direita = (n - 1) % POR_FOLHA >= porPagina;
			final int x0 = direita ? meio + 4 : pe + 3, x1 = direita ? pd - 3 : meio - 4;
			final int y0 = py + 5, y1 = py + ph - 14;
			final int cw = (x1 - x0 - (colunas - 1) * vao) / colunas, ch = (y1 - y0 - (linhas - 1) * esp) / linhas;
			final int cx = x0 + (i % colunas) * (cw + vao), cy = y0 + (i / colunas) * (ch + esp);
			final br.galetocraft.captura.Descobertas.Conhecimento con = desc.conhecimento(e.id());
			final boolean capturada = con == br.galetocraft.captura.Descobertas.Conhecimento.CAPTURADA;
			final boolean conhecida = con != br.galetocraft.captura.Descobertas.Conhecimento.DESCONHECIDA, noJogo = EscolhaInicial.disponivel(e);
			final boolean s = conhecida ? toque.por("especie" + n, cx, cy, cw, ch, mx, my, () -> minecraft.setScreen(new TelaEspecie(this, e)))
					: toque.ler("especie" + n, cx, cy, cw, ch, mx, my);
			if (conhecida)
				toque.folha();

			// prancha: moldura fina a tinta com fundo levemente mais escuro
			g.fill(cx, cy, cx + cw, cy + ch, conhecida && s ? 0x30A0783C : 0x18A0783C);
			g.renderOutline(cx, cy, cw, ch, conhecida ? (s ? TINTA : capturada ? TINTA_SUAVE : SEPIA) : SEPIA_CLARA);
			if (conhecida) {
				final int lado = Math.min(cw - 22, ch - 13);
				if (!icone(g, e.id(), cx + (cw - lado) / 2 + 3, cy + 2, lado))
					modelo(g, e.id(), cx + 2, cy + 2, cx + cw - 2, cy + ch - 11, mx, my);
				final int larga = font.width(e.nome());
				if (larga > cw - 3) // "Quetzalcocó": a moldura abre para o nome passar inteiro
					g.fill(cx + (cw - larga) / 2 - 1, cy + ch - 10, cx + (cw + larga) / 2 + 1, cy + ch - 2, LivroAntigo.PERGAMINHO);
				pequeno(g, e.nome(), cx + cw / 2f, cy + ch - 10, capturada ? TINTA : TINTA_SUAVE, true);
				// capturado: a Pena de Captura no canto da prancha
				if (capturada) {
					g.pose().pushMatrix();
					g.pose().translate(cx + cw - 11, cy + 2);
					g.pose().scale(0.5625f, 0.5625f);
					g.renderItem(new net.minecraft.world.item.ItemStack(br.galetocraft.registro.ModItens.PENA_CAPTURA), 0, 0);
					g.pose().popMatrix();
				}
			} else {
				final int lado = Math.min(cw - 22, ch - 13);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/corpo_contorno"),
						cx + (cw - lado) / 2 + 3, cy + 2, lado, lado, noJogo ? SEPIA_CLARA : 0xFFD2BC92);
				pequeno(g, "???", cx + cw / 2f, cy + ch - 10, noJogo ? SEPIA : SEPIA_CLARA, true);
			}
			pequeno(g, String.format("%03d", n), cx + 2, cy + 2, capturada ? TINTA_VERMELHA : conhecida ? TINTA_SUAVE : SEPIA, false);
			if (s) {
				dica = new ArrayList<>();
				if (conhecida) {
					final Elemento el = e.elementos().isEmpty() ? null : e.elementos().get(0);
					dica.addAll(font.split(Component.literal(e.codigo() + " " + e.nome()), 200));
					final StringBuilder els = new StringBuilder();
					for (Elemento x2 : e.elementos())
						els.append(els.length() == 0 ? "" : " · ").append(x2.nome(lingua));
					dica.addAll(font.split(Component.literal(els.toString()).withColor(el == null ? 0xFFC23D : el.cor), 200));
					dica.addAll(font.split(Textos.t(capturada ? "galetario.capturado" : "galetario.encontrado")
							.withColor(capturada ? 0xFFC23D : 0xDCC3A0), 200));
					dica.addAll(font.split(Textos.t("galetario.ver_especie").withColor(0xDCC3A0), 200));
				} else
					dica.addAll(font.split(Textos.t(noJogo ? "galetario.nao_encontrado" : "galetario.em_breve"), 200));
				dica.addAll(DicaPista.linhas(font, desc, e));
			}
		}
		final List<FormattedCharSequence> doPremio = proximoPremio(g, desc.capturadas(), pe + 14 + SETA, py + ph - 15, mx, my);
		if (doPremio != null)
			dica = doPremio;
		if (folha > 0)
			LivroAntigo.seta(g, toque, "antes", pe + 8, py + ph - 13, SETA, -1, mx, my, () -> virar(-1));
		if (folha < folhas() - 1)
			LivroAntigo.seta(g, toque, "depois", pd - 8 - SETA, py + ph - 13, SETA, 1, mx, my, () -> virar(1));
		if (dica != null)
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** No pé da página, o próximo prêmio da coleção: um grão por espécie, e o que vem quando a fileira se encher. */
	private @Nullable List<FormattedCharSequence> proximoPremio(GuiGraphics g, int tem, int x, int y, int mx, int my) {
		final Premios.Proximo p = Premios.proximo(tem);
		final int cada = Premios.cada(), w = cada * 6 + 14;
		final boolean s = toque.ler("premio", x - 2, y - 1, w + 4, 14, mx, my);
		if (s)
			g.fill(x - 2, y - 1, x + w + 2, y + 13, 0x30A0783C);
		for (int i = 0; i < cada; i++) {
			g.fill(x + i * 6, y + 4, x + i * 6 + 5, y + 9, TINTA_SUAVE);
			g.fill(x + i * 6 + 1, y + 5, x + i * 6 + 4, y + 8, i < cada - p.faltam() ? LivroAntigo.TINTA_VERDE : LivroAntigo.PERGAMINHO);
		}
		g.pose().pushMatrix();
		g.pose().translate(x + cada * 6 + 1, y).scale(0.75f, 0.75f);
		g.renderItem(p.pilha(), 0, 0);
		g.pose().popMatrix();
		if (!s)
			return null;
		final List<FormattedCharSequence> dica = new ArrayList<>(font.split(p.pilha().getHoverName().copy().append(p.pilha().getCount() > 1 ? " ×" + p.pilha().getCount() : "").withColor(0xFFC23D), 200));
		dica.addAll(font.split(p.faltam() == 1 ? Textos.t("premio.colecao.falta") : Textos.t("premio.colecao.faltam", p.faltam()), 200));
		return dica;
	}

	// ---------------------------------------------------------------- texto

	/**
	 * Texto em tamanho inteiro (escala fracionada borra a fonte em pixel; pedido do dono: letras bem visíveis),
	 * centrado em cx quando {@code centro}, senão a partir de cx.
	 */
	private void pequeno(GuiGraphics g, String s, float cx, float y, int cor, boolean centro) {
		g.drawString(font, s, Math.round(centro ? cx - font.width(s) / 2f : cx), Math.round(y), cor, false);
	}

	/** Uma linha já quebrada, em tamanho inteiro. */
	private void pequenoSeq(GuiGraphics g, FormattedCharSequence s, int x, int y, int cor) {
		g.drawString(font, s, x, y, cor, false);
	}

	private PaginaComeco comeco;

	private PaginaComeco comeco() {
		if (comeco == null) {
			comeco = new PaginaComeco(this, font, toque);
			if (abre != null)
				comeco.ver(abre);
		}
		return comeco;
	}

	/** Para as cenas: abre este passo em "Como se joga". */
	public void testeVer(Passo passo) {
		comeco().ver(passo);
	}

	/** Para as cenas: abre o "E agora?", mesmo antes de aprender tudo. */
	public void testeVerAgora() {
		comeco().verAgora();
	}

	/** Para as cenas: abre a roda dos elementos. */
	public void testeVerElementos() {
		comeco().verElementos();
	}

	/** Para as cenas: negativo quando a explicação do passo passa por cima do presente. */
	public int testeFolga() {
		return comeco().testeFolga();
	}

	private Galolpeteca galolpeteca;

	private Galolpeteca galolpeteca() {
		if (galolpeteca == null)
			galolpeteca = new Galolpeteca(font, toque);
		return galolpeteca;
	}

	private PaginaPlumas plumas;

	private PaginaPlumas plumas() {
		if (plumas == null)
			plumas = new PaginaPlumas(font, toque);
		return plumas;
	}

	/** Os Mestres que este jogador já venceu. */
	private List<String> vencidos() {
		return minecraft == null || minecraft.player == null ? List.of() : Plumas.de(minecraft.player);
	}

	/** Para o teste automático: o ponto da tela onde fica a pluma {@code i} e o que a página da direita está mostrando (-1 = nenhuma). */
	public int[] testePontoDaPluma(int i) {
		return plumas().ponto(i);
	}

	/** Para o teste automático: o meio do botão "Chamar os sete". */
	public int[] testeBotaoDosSete() {
		return plumas().botao();
	}

	/** Para o teste automático: o que o compadre está apontando. */
	public Proximo testeCompadre() {
		return Compadre.qual(Agora.caminho(minecraft.player));
	}

	public static int testePlumaTocada() {
		return PaginaPlumas.tocada();
	}

	public static String testeDizeresDaPluma(String slug, boolean vencido) {
		return PaginaPlumas.Dizeres.de(slug, vencido).toString();
	}

	public int testeAba() {
		return aba;
	}

	/** Para o teste automático: abre a Galolpeteca na página do golpe. */
	public void selecionarGolpe(String id) {
		aba = 2;
		abaLembrada = 2;
		Galolpeteca.selecionar(id);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (aba != 1 && aba != 2)
			return super.mouseScrolled(mx, my, sx, sy);
		folhear(-(int) Math.signum(sy));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		if (GuiaNaTela.TECLA.matches(evento)) { // a tecla de "Como se joga" vira o livro para lá; de lá, ela o fecha
			if (aba == 0)
				Areas.agir(() -> minecraft.setScreen(null));
			else
				aba = 0;
			return true;
		}
		if (aba != 1 && aba != 2 || evento.key() != InputConstants.KEY_PAGEUP && evento.key() != InputConstants.KEY_PAGEDOWN)
			return super.keyPressed(evento);
		folhear(evento.key() == InputConstants.KEY_PAGEDOWN ? 1 : -1);
		return true;
	}

	private void folhear(int para) {
		if (aba == 1)
			virar(para);
		else
			Galolpeteca.virar(para);
	}

	/** Para o teste automático: a folha das espécies que está aberta, e quantas há. */
	public static int[] testeFolha() {
		return new int[] { folha(), folhas() };
	}

	public static void testeFolha(int qual) {
		folhaLembrada = qual;
	}
}
