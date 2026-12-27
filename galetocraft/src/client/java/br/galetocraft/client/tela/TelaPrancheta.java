package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.obra.CasaNaTela;
import br.galetocraft.client.obra.Encaixar;
import br.galetocraft.client.obra.Miniatura;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.obra.Custos;
import br.galetocraft.trabalho.obra.Fase;
import br.galetocraft.trabalho.obra.Livro;
import br.galetocraft.trabalho.obra.Material;
import br.galetocraft.trabalho.obra.ObraNaTela;
import br.galetocraft.trabalho.obra.ObraNaTela.Acao;
import br.galetocraft.trabalho.obra.ObraNaTela.Estado;
import br.galetocraft.trabalho.obra.Planta;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.trabalho.obra.Prancheta;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Prancheta de Obra aberta. À esquerda, o livro de plantas, com uma aba para as casas, um povo por página, e outra para as estátuas; à
 * direita, a escolhida, em 3D, e o material que ela pede. Com uma obra em andamento, mostra como ela está. Sem prancheta nenhuma, é o Livro
 * de Plantas que o Galetário abre.
 */
public final class TelaPrancheta extends TelaBase {
	private static final int LARGURA = 376, BEIRA = 12, ESQUERDA = 138, CASA = 44, PASSO = 47, POR_FILA = 3, POR_PAGINA = 9, ALTO = 15;
	/** O que vai embaixo da casa em 3D: a fila dos materiais e os botões. */
	private static final int MATERIAIS = 32, BOTOES = 20, SETA = 14;
	/** De quantos em quantos ticks a tela pergunta ao servidor, e quantos um botão espera pelo segundo toque. */
	private static final int PERGUNTA = 20, CERTEZA = 60;
	private static final double LONGE = 7.5, GRAUS_POR_MILI = 0.018;
	private static final float INCLINA = 24;
	private static final int FUNDO = 0xFF1A0E08, CHEIO = 0xFFFFFFFF, SOMBRA = 0xFF140A05, CEU = 0xFF5A7A86, VERDE = 0xFF8FD08A, FALTA = 0xFFF2A65A;

	/** Uma página do livro: as casas de um povo ou as estátuas, de nove em nove. */
	private record Pagina(String povo, int desde) {
		private boolean estatuas() {
			return povo.equals(Plantas.ESTATUA);
		}

		private List<Plantas.Folha> folhas() {
			return Plantas.todas().stream().filter(f -> f.povo().equals(povo)).skip(desde).limit(POR_PAGINA).toList();
		}
	}

	/** A página e a casa em que o livro foi fechado: ele abre nelas de novo. */
	private static Pagina pagina = new Pagina(Plantas.BASE, 0);
	private static String planta = "", variante = "";

	private final @Nullable BlockPos onde;
	/** De onde o livro foi aberto: é para lá que ele volta. */
	private final @Nullable Screen volta;
	private final List<FormattedCharSequence> dica = new ArrayList<>();
	private @Nullable Estado estado;
	private int x0, y0, altura, desde;
	/** Com uma casa pronta na prancheta, a pessoa quer escolher outra. */
	private boolean outra;
	/** O botão que espera o segundo toque, e por quantos ticks. */
	private String certeza = "";
	private int resta;

	private float giro = 28, inclina = INCLINA;
	private double @Nullable [] puxada;
	private boolean parada;
	private long antes = Util.getMillis();
	/** A casa que está na tela: enquanto a escolhida se monta, a de antes continua. */
	private Plantas.@Nullable Qual naTela;

	private TelaPrancheta(@Nullable BlockPos onde) {
		super(onde == null ? Textos.t("plantas.titulo") : PostosDaBase.PRANCHETA.getName());
		this.onde = onde;
		this.volta = onde == null ? Minecraft.getInstance().screen : null;
		if (Plantas.folha(planta) == null)
			escolher(Plantas.todas().iterator().next());
	}

	/** O Livro de Plantas, sem prancheta por perto. */
	public static TelaPrancheta livro() {
		return new TelaPrancheta(null);
	}

	/** O servidor contou como está uma prancheta: abre a tela ou atualiza a que está aberta. */
	public static void chegou(Minecraft mc, Estado e) {
		if (e.abre() && mc.screen == null)
			mc.setScreen(new TelaPrancheta(e.onde()));
		if (mc.screen instanceof TelaPrancheta t && e.onde().equals(t.onde))
			t.estado = e;
	}

	@Override
	protected void init() {
		altura = TelaPoleiro.altura(height);
		x0 = (width - LARGURA) / 2;
		y0 = (height - altura) / 2 + 4;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(volta);
	}

	private void pedir(Acao acao) {
		desde = 0;
		if (onde != null)
			ClientPlayNetworking.send(new ObraNaTela.Pedido(onde, acao));
	}

	@Override
	public void tick() {
		if (resta > 0 && --resta == 0)
			certeza = "";
		if (onde == null)
			return;
		if (!minecraft.player.position().closerThan(Vec3.atCenterOf(onde), LONGE) || prancheta() == null)
			onClose();
		else if (++desde >= PERGUNTA)
			pedir(Acao.OLHAR);
	}

	private @Nullable Prancheta prancheta() {
		return onde != null && minecraft.level.getBlockEntity(onde) instanceof Prancheta p ? p : null;
	}

	/** As páginas de uma das abas, na ordem do livro. */
	private static List<Pagina> paginas(boolean estatuas) {
		final List<Pagina> l = new ArrayList<>();
		for (String povo : Plantas.povos())
			for (int i = 0; povo.equals(Plantas.ESTATUA) == estatuas && !new Pagina(povo, i).folhas().isEmpty(); i += POR_PAGINA)
				l.add(new Pagina(povo, i));
		return l;
	}

	private static Pagina paginaDe(Plantas.Folha f) {
		return paginas(f.deQuem() != null).stream().filter(p -> p.folhas().contains(f)).findFirst().orElseThrow();
	}

	private void escolher(Plantas.Folha f) {
		pagina = paginaDe(f);
		planta = f.id();
		variante = Minecraft.getInstance().player == null ? f.variantes().getFirst() : Livro.variante(Minecraft.getInstance().player, f.id());
		giro = 28;
		inclina = INCLINA;
		parada = false;
	}

	/** Abre o livro nesta página, na primeira planta dela que a pessoa conhece. */
	private void abrir(Pagina p) {
		pagina = p;
		p.folhas().stream().filter(f -> Livro.pode(minecraft.player, f.id())).findFirst().ifPresent(this::escolher);
	}

	private void virarPagina(int passo) {
		final List<Pagina> l = paginas(pagina.estatuas());
		abrir(l.get(Math.floorMod(l.indexOf(pagina) + passo, l.size())));
	}

	private void mudarDeCor(Plantas.Folha f, int passo) {
		variante = f.variantes().get(Math.floorMod(f.variantes().indexOf(variante) + passo, f.variantes().size()));
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (!escolhendo() || dy == 0)
			return super.mouseScrolled(mx, my, dx, dy);
		virarPagina(dy > 0 ? -1 : 1);
		return true;
	}

	/** A tela mostra o livro, e não a obra? */
	private boolean escolhendo() {
		final Prancheta p = prancheta();
		return p == null || p.vista() == null || outra && !p.vista().fase().emObra();
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		dica.clear();
		if (minecraft.player == null || minecraft.level == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		if (escolhendo())
			abas(g, mx, my);
		Terreiro.tabua(g, x0, y0, LARGURA, altura, false);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 7, title.getString(), Terreiro.PANO_VERMELHO);
		final Prancheta p = prancheta();
		if (escolhendo()) {
			livro(g, mx, my);
			escolhida(g, p, mx, my);
		} else {
			obra(g, p, p.vista(), mx, my);
		}
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void ler(Component frase, int cor) {
		dica.addAll(Galinheiro.frase(font, cor, frase));
	}

	private static void caixa(GuiGraphics g, int x, int y, int w, int h, boolean acesa) {
		g.fill(x, y, x + w, y + h, acesa ? 0x90402818 : 0x66140A04);
		g.renderOutline(x, y, w, h, FUNDO);
	}

	private void seta(GuiGraphics g, String nome, int x, int y, boolean direita, int mx, int my, Runnable acao) {
		final boolean acesa = toque.por(nome, x, y, SETA, SETA, mx, my, acao);
		toque.folha();
		Terreiro.placa(g, x, y, SETA, SETA, acesa, true);
		for (int i = 0; i < 4; i++) // um triângulo que aponta para o lado
			g.fill(direita ? x + 5 + i : x + 8 - i, y + 3 + i, direita ? x + 6 + i : x + 9 - i, y + SETA - 3 - i, acesa ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO);
	}

	/** "Da Praia": o nome do povo no começo de uma linha. */
	private static String deQuem(String povo) {
		final String s = Plantas.povo(povo).getString();
		return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
	}

	// ---------------------------------------------------------------- escolher uma casa

	/** As orelhas do livro, por trás da tábua: as casas e as estátuas. */
	private void abas(GuiGraphics g, int mx, int my) {
		int x = x0 + 6;
		for (boolean estatuas : new boolean[] { false, true }) {
			final String nome = Textos.s(estatuas ? "povo." + Plantas.ESTATUA : "plantas.casas");
			final int w = font.width(nome) + 9, y = y0 - 11;
			final boolean acesa = toque.por(estatuas ? "aba_estatuas" : "aba_casas", x, y, w, y0 - y, mx, my, () -> {
				if (pagina.estatuas() != estatuas)
					abrir(paginas(estatuas).getFirst());
			}) || pagina.estatuas() == estatuas;
			Terreiro.placa(g, x, y, w, 18, acesa, true);
			g.drawCenteredString(font, nome, x + w / 2, y + 2, acesa ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO);
			x += w + 1;
		}
	}

	/** A página do livro: as casas de um povo ou as estátuas, em miniatura. As que a pessoa ainda não tem aparecem só em sombra. */
	private void livro(GuiGraphics g, int mx, int my) {
		final int x = x0 + BEIRA, y = y0 + ALTO, meio = x + ESQUERDA / 2;
		seta(g, "povo_antes", x, y, false, mx, my, () -> virarPagina(-1));
		seta(g, "povo_depois", x + ESQUERDA - SETA, y, true, mx, my, () -> virarPagina(1));
		g.drawCenteredString(font, deQuem(pagina.povo), meio, y - 1, Terreiro.DOURADO);
		final int todas = Livro.todas(pagina.povo);
		if (todas > 0)
			g.drawCenteredString(font, Livro.quantas(minecraft.player, pagina.povo) + "/" + todas, meio, y + 9, Terreiro.SUAVE);

		final List<Plantas.Folha> l = pagina.folhas();
		for (int i = 0; i < l.size(); i++) {
			final Plantas.Folha f = l.get(i);
			final boolean sabe = Livro.pode(minecraft.player, f.id()), esta = f.id().equals(planta);
			final int cx = x + i % POR_FILA * PASSO, cy = y + 21 + i / POR_FILA * PASSO;
			final boolean acesa = sabe ? toque.por("planta" + i, cx, cy, CASA, CASA, mx, my, () -> escolher(f)) : toque.ler("planta" + i, cx, cy, CASA, CASA, mx, my);
			caixa(g, cx, cy, CASA, CASA, acesa || esta);
			Miniatura.desenhar(g, f.id(), Livro.variante(minecraft.player, f.id()), cx + 1, cy + 1, CASA - 2, sabe ? CHEIO : SOMBRA);
			if (!sabe)
				g.drawCenteredString(font, "?", cx + CASA / 2, cy + CASA / 2 - 4, Terreiro.SUAVE);
			if (esta)
				g.renderOutline(cx, cy, CASA, CASA, Terreiro.DOURADO);
			if (acesa) {
				ler(sabe || f.deQuem() == null || Descobertas.de(minecraft.player).conhecimento(f.deQuem()) != Descobertas.Conhecimento.DESCONHECIDA ? f.nome() : Component.literal("???"), 0xFFF4E0);
				if (!sabe && f.deQuem() != null) {
					ler(Textos.t("plantas.estatua.como"), 0xFFC23D);
				} else if (!sabe) {
					ler(Textos.t("obra.desconhecida", Plantas.povo(pagina.povo)), 0xFFC23D);
					ler(Textos.t("obra.como_aprende"), Galinheiro.DICA_SUAVE);
				}
			}
		}
		construtores(g, x, y0 + altura - 42, mx, my);
	}

	/** Quem, dos galetos da pessoa, sabe construir. Sem nenhum, a cara de quem procurar. */
	private void construtores(GuiGraphics g, int x, int y, int mx, int my) {
		final List<Guardado> l = minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).todos().stream().filter(q -> Talentos.nivel(q, Talento.OBRA) > 0)
				.sorted(Comparator.comparingInt((Guardado q) -> -Talentos.nivel(q, Talento.OBRA))).limit(4).toList();
		g.drawString(font, Textos.s("obra.quem_constroi"), x, y, Terreiro.SUAVE, true);
		if (l.isEmpty()) {
			figura(g, "castoroco", x, y + 10, 22, 0xFF3A2A1E);
			int fy = y + 11;
			for (FormattedCharSequence f : font.split(Textos.t("obra.ninguem_constroi"), ESQUERDA - 28)) {
				g.drawString(font, f, x + 27, fy, Terreiro.TEXTO, true);
				fy += 10;
			}
			return;
		}
		for (int i = 0; i < l.size(); i++) {
			final Guardado q = l.get(i);
			final int cx = x + i * 34;
			figura(g, q.especie(), cx, y + 9, 22, CHEIO);
			for (int k = 0; k < Talentos.nivel(q, Talento.OBRA); k++)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, br.galetocraft.GaletocraftMod.id("trabalho/ponto"), cx + 23, y + 24 - k * 6, 5, 5);
			if (toque.ler("construtor" + i, cx, y + 9, 30, 22, mx, my)) {
				ler(Apelidos.nome(q), 0xFFF4E0);
				ler(Textos.t("posto.nivel", Talento.OBRA.nome(), Talentos.nivel(q, Talento.OBRA)), Galinheiro.DICA_SUAVE);
			}
		}
	}

	/** A casa escolhida, o material que ela pede e o botão de a pôr no terreno. */
	private void escolhida(GuiGraphics g, @Nullable Prancheta p, int mx, int my) {
		final int x = x0 + BEIRA + ESQUERDA + BEIRA, y = y0 + ALTO, w = x0 + LARGURA - BEIRA - x, pe = y0 + altura - 10;
		final Plantas.Folha f = Plantas.folha(planta);
		final int h = pe - BOTOES - 4 - MATERIAIS - 4 - y;
		vista(g, planta, variante, x, y, w, h, f.deQuem() == null ? 1 : 27, mx, my); // a estátua é alta: fica abaixo das duas linhas
		g.drawString(font, font.plainSubstrByWidth(f.nome().getString(), w - 10), x + 5, y + 5, Terreiro.DOURADO, true);
		final Planta casa = Plantas.ler(planta, variante);
		if (casa == null)
			return;
		g.drawString(font, Textos.s("obra.tamanho", casa.largura(), casa.fundo(), casa.altura()), x + 5, y + 16, Terreiro.TEXTO, true);
		if (f.variantes().size() > 1) {
			final String cor = Textos.s("obra.cor", f.variantes().indexOf(variante) + 1, f.variantes().size());
			final int cw = font.width(cor), cx = x + w / 2, cy = y + h - SETA - 3;
			g.fill(cx - cw / 2 - 4, cy, cx + cw / 2 + 4, cy + SETA, 0xA0140A04);
			g.drawCenteredString(font, cor, cx, cy + 3, Terreiro.TEXTO);
			seta(g, "cor_antes", cx - cw / 2 - 5 - SETA, cy, false, mx, my, () -> mudarDeCor(f, -1));
			seta(g, "cor_depois", cx + cw / 2 + 5, cy, true, mx, my, () -> mudarDeCor(f, 1));
		}
		materiais(g, casa, x, y + h + 4, w, mx, my);

		final int by = pe - BOTOES;
		if (p == null) { // só o livro: o que falta para construir é a prancheta
			g.renderItem(new ItemStack(PostosDaBase.PRANCHETA), x, by + 2);
			int fy = by + 1;
			for (FormattedCharSequence frase : font.split(Textos.t("plantas.precisa"), w - 22)) {
				g.drawString(font, frase, x + 22, fy, Terreiro.SUAVE, true);
				fy += 10;
			}
		} else if (!p.ehDe(minecraft.player)) {
			g.drawCenteredString(font, Textos.s("obra.do_dono", p.nomeDoDono()), x + w / 2, by + 6, Terreiro.SUAVE);
		} else {
			botao(g, "encaixar", x, by, w, BOTOES, Textos.s("obra.encaixar"), Livro.pode(minecraft.player, planta), mx, my, () -> {
				final BlockPos aqui = onde;
				onClose();
				Encaixar.comecar(aqui, planta, variante);
			});
		}
	}

	/** Uma casa em 3D que gira devagar, {@code topo} abaixo do alto da caixa; arrastando, a pessoa a vira como quiser. */
	private void vista(GuiGraphics g, String id, String cor, int x, int y, int w, int h, int topo, int mx, int my) {
		g.fillGradient(x, y, x + w, y + h, CEU, 0xFF9AA88C);
		g.renderOutline(x, y, w, h, FUNDO);
		final long agora = Util.getMillis();
		if (!toque.puxando("girar"))
			puxada = null;
		if (!parada)
			giro += (float) ((agora - antes) * GRAUS_POR_MILI);
		antes = agora;
		final Plantas.Qual quer = new Plantas.Qual(id, cor);
		if (CasaNaTela.desenhar(g, id, cor, giro, inclina, x + 1, y + topo, x + w - 1, y + h - 1))
			naTela = quer;
		else if (naTela != null)
			CasaNaTela.desenhar(g, naTela.id(), naTela.variante(), giro, inclina, x + 1, y + topo, x + w - 1, y + h - 1);
		toque.puxavel("girar", x, y, w, h, (px, py) -> {
			if (puxada != null) {
				giro += (float) (px - puxada[0]) * 1.5f;
				inclina = Mth.clamp(inclina + (float) (py - puxada[1]), 0, 80);
			}
			parada = true;
			puxada = new double[] { px, py };
		});
	}

	private static int inteiro(int decimos) {
		return Math.ceilDiv(decimos, Custos.UM);
	}

	/** Os materiais da casa: quanto ela pede de cada um e, com a prancheta, quanto disso já está nos baús. */
	private void materiais(GuiGraphics g, Planta casa, int x, int y, int w, int mx, int my) {
		final List<Material> l = java.util.Arrays.stream(Material.values()).filter(m -> casa.custo(m) > 0).toList();
		final int cada = Math.min(40, w / Math.max(1, l.size())), inicio = x + (w - cada * l.size()) / 2;
		final boolean gratis = minecraft.player.hasInfiniteMaterials();
		for (int i = 0; i < l.size(); i++) {
			final Material m = l.get(i);
			final int precisa = inteiro(casa.custo(m)), tem = estado == null || m.ordinal() >= estado.estoque().size() ? 0 : estado.estoque().get(m.ordinal()) / Custos.UM;
			final int cx = inicio + i * cada, meio = cx + cada / 2;
			final boolean chega = tem >= precisa, conta = onde != null && !gratis;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, m.desenho(), meio - 8, y, 16, 16, CHEIO);
			g.drawCenteredString(font, Integer.toString(precisa), meio, y + 17, !conta ? Terreiro.TEXTO : chega ? VERDE : FALTA);
			if (conta)
				barra(g, meio - 11, y + 27, 22, 3, tem / (double) precisa, chega ? 0xFF3F8F4C : 0xFFB07A22);
			if (toque.ler("material" + i, cx, y, cada, MATERIAIS, mx, my)) {
				ler(Textos.t("obra.precisa", m.nome(), precisa), 0xFFF4E0);
				if (gratis)
					ler(Textos.t("obra.criativo"), 0xFFC23D);
				else if (conta)
					ler(Textos.t("obra.tem", tem), chega ? 0x8FD08A : 0xFFC23D);
				ler(Textos.t("obra.vale." + m.id()), Galinheiro.DICA_SUAVE);
			}
		}
	}

	// ---------------------------------------------------------------- a obra

	private void obra(GuiGraphics g, Prancheta p, Prancheta.Vista v, int mx, int my) {
		final int x = x0 + BEIRA, dx = x + ESQUERDA + BEIRA, y = y0 + ALTO, w = x0 + LARGURA - BEIRA - dx, pe = y0 + altura - 10;
		final Planta casa = v.casa().planta();
		vista(g, casa.id(), casa.variante(), dx, y, w, pe - BOTOES - 5 - y, 1, mx, my);

		int fy = y;
		for (FormattedCharSequence f : font.split(Plantas.nome(casa.id()), ESQUERDA)) {
			g.drawString(font, f, x, fy, Terreiro.DOURADO, true);
			fy += 10;
		}
		g.drawString(font, deQuem(casa.id().substring(0, casa.id().indexOf('/'))), x, fy, Terreiro.SUAVE, true);
		fy += 16;
		g.drawString(font, Textos.s("obra.fase." + v.fase().name().toLowerCase(java.util.Locale.ROOT)), x, fy, v.fase() == Fase.PRONTA ? VERDE : Terreiro.TEXTO, true);
		barra(g, x, fy + 11, ESQUERDA, 12, v.prontas() / (double) Math.max(1, v.total()), v.fase() == Fase.PRONTA ? 0xFF3F8F4C : 0xFFB07A22);
		g.drawCenteredString(font, Textos.s("obra.blocos", v.prontas(), v.total()), x + ESQUERDA / 2, fy + 13, Terreiro.TEXTO);
		fy += 30;
		if (v.fase() == Fase.LIMPAR || v.fase() == Fase.LEVANTAR)
			falta(g, v, x, fy, mx, my);
		if (v.fase().emObra())
			gente(g, p, x, pe - 30, mx, my);
		if (p.ehDe(minecraft.player))
			botoes(g, v, dx, pe - BOTOES, w, mx, my);
		else
			g.drawCenteredString(font, Textos.s("obra.do_dono", p.nomeDoDono()), dx + w / 2, pe - BOTOES + 6, Terreiro.SUAVE);
	}

	/** O que ainda não está nos baús, de quatro em quatro. */
	private void falta(GuiGraphics g, Prancheta.Vista v, int x, int y, int mx, int my) {
		final List<Material> l = java.util.Arrays.stream(Material.values()).filter(m -> v.falta(m) > 0).toList();
		g.drawString(font, Textos.s(l.isEmpty() ? "obra.nao_falta" : "obra.falta"), x, y, l.isEmpty() ? VERDE : Terreiro.SUAVE, true);
		final int cada = ESQUERDA / 4;
		for (int i = 0; i < l.size(); i++) {
			final Material m = l.get(i);
			final int cx = x + i % 4 * cada, cy = y + 11 + i / 4 * 28, meio = cx + cada / 2;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, m.desenho(), meio - 8, cy, 16, 16, CHEIO);
			g.drawCenteredString(font, Integer.toString(inteiro(v.falta(m))), meio, cy + 17, FALTA);
			if (toque.ler("falta" + i, cx, cy, cada, 27, mx, my)) {
				ler(Textos.t("obra.precisa", m.nome(), inteiro(v.falta(m))), 0xFFF4E0);
				ler(Textos.t("obra.vale." + m.id()), Galinheiro.DICA_SUAVE);
			}
		}
	}

	/** Quem trabalha nela agora, ou por que ninguém trabalha. */
	private void gente(GuiGraphics g, Prancheta p, int x, int y, int mx, int my) {
		final List<PostoMemoria.Escalado> l = p.turma();
		for (int i = 0; i < l.size(); i++) {
			figura(g, l.get(i).especie(), x + i * 28, y, 26, CHEIO);
			if (toque.ler("gente" + i, x + i * 28, y, 26, 26, mx, my)) {
				ler(TelaPosto.nome(minecraft.player, l.get(i)), 0xFFF4E0);
				ler(Textos.t("posto.nivel", Talento.OBRA.nome(), l.get(i).nivel()), Galinheiro.DICA_SUAVE);
			}
		}
		final Parado porque = p.porQueParou();
		if (porque == null || estado == null)
			return;
		final int fx = x + l.size() * 28;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, porque.desenho(), fx, y + 5, 16, 16, CHEIO);
		final Component frase = porque == Parado.SEM_GENTE && !estado.naBase() ? Textos.t("obra.sem_base", br.galetocraft.client.trabalho.Ajuda.TECLA.getTranslatedKeyMessage()) : porque.frase();
		if (l.isEmpty()) {
			final List<FormattedCharSequence> linhas = font.split(frase, ESQUERDA - 20);
			for (int i = 0; i < linhas.size(); i++)
				g.drawString(font, linhas.get(i), fx + 20, y + 13 - linhas.size() * 5 + i * 10, Terreiro.TEXTO, true);
		} else if (toque.ler("parado", fx, y + 5, 16, 16, mx, my))
			ler(frase, 0xFFC23D);
	}

	private void botoes(GuiGraphics g, Prancheta.Vista v, int x, int y, int w, int mx, int my) {
		if (v.fase() == Fase.PRONTA) {
			final int bw = (w - 6) / 2;
			botao(g, "nova", x, y, bw, BOTOES, Textos.s("obra.nova"), true, mx, my, () -> outra = true);
			comCerteza(g, "desfazer", x + bw + 6, y, w - bw - 6, mx, my, Acao.DESFAZER);
		} else if (v.fase() == Fase.DESFAZER) {
			comCerteza(g, "largar", x, y, w, mx, my, Acao.LARGAR);
		} else {
			final int bw = (w - 10) / 3;
			final boolean traz = v.falta().stream().anyMatch(n -> n > 0) && traz(v);
			botao(g, "entregar", x, y, bw, BOTOES, Textos.s("obra.entregar"), traz, mx, my, () -> pedir(Acao.ENTREGAR));
			if (traz ? toque.acesa("entregar", mx, my) : toque.ler("entregar", x, y, bw, BOTOES, mx, my))
				ler(Textos.t(traz ? "obra.entregar.dica" : "obra.entregar.nada"), 0xFFF4E0);
			comCerteza(g, "desfazer", x + bw + 5, y, bw, mx, my, Acao.DESFAZER);
			comCerteza(g, "largar", x + 2 * (bw + 5), y, w - 2 * (bw + 5), mx, my, Acao.LARGAR);
		}
	}

	/** Há na mochila alguma coisa que faz falta na obra? */
	private boolean traz(Prancheta.Vista v) {
		for (ItemStack s : minecraft.player.getInventory()) {
			final Custos.Valor vale = Custos.valor(s);
			if (vale != null && v.falta(vale.material()) > 0)
				return true;
		}
		return false;
	}

	/** Um botão que pede um segundo toque: o que ele faz não se desfaz com um toque. */
	private void comCerteza(GuiGraphics g, String nome, int x, int y, int w, int mx, int my, Acao acao) {
		final boolean segundo = certeza.equals(nome);
		if (botao(g, nome, x, y, w, BOTOES, Textos.s(segundo ? "obra.certeza" : "obra." + nome), true, mx, my, () -> {
			if (segundo)
				pedir(acao);
			certeza = segundo ? "" : nome;
			resta = segundo ? 0 : CERTEZA;
		}))
			ler(Textos.t("obra." + nome + ".dica"), 0xFFF4E0);
	}

	/** Para as cenas de teste: abre o livro nesta casa. */
	public static void testeEscolher(String id, String cor) {
		pagina = paginaDe(Plantas.folha(id));
		planta = id;
		variante = cor;
	}

	/** Para as cenas de teste: a casa em 3D na tela é a escolhida? */
	public boolean testePronta() {
		return Optional.ofNullable(naTela).filter(q -> escolhendo() ? q.id().equals(planta) && q.variante().equals(variante) : true).isPresent();
	}
}
