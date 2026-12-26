package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.chefe.RuinasRegras;
import br.galetocraft.chefe.VelhoDoFim;
import br.galetocraft.chefe.VelhoDoFim.Acao;
import br.galetocraft.chefe.VelhoDoFim.Vez;
import br.galetocraft.chefe.VelhoEntity;
import br.galetocraft.chefe.VelhoRegras;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.obra.Miniatura;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A conversa com o velho do Fim. Ele fica de costas, com o manto à vista, e ao lado estão as quatro coisas que se faz com ele: a Rinha grande, o
 * pedido do dia, o céu e o prato. Do pedido se passa para quem vai lutar; e, quando há um presente esperando, a escolha vem primeiro.
 */
public class TelaVelho extends TelaBase {
	private static final int LARGURA = 372, ALTURA = 200, MARGEM = 12, TOPO = 14, DELE_L = 100, DELE_A = 114, CARTAO_L = 118, CARTAO_A = 84, VAO = 6, BOTAO_A = 16, VAGA = 34, ESCALA = 46;
	private static final int DE_NOITE = 0xFF0E0A1C, DE_NOITE_EMBAIXO = 0xFF2E2150, CHAO_DO_FIM = 0xFFC9CB92, FEITO = 0xFF9CE07A, FALAS = 6;
	/** Longe disso a conversa acaba. */
	private static final double LONGE = 7.5;

	private enum Folha { CONVERSA, QUEM, PRESENTE }

	/** A conversa que se abre sozinha depois de uma luta, à espera da hora ({@link Sossego}). */
	private static VelhoDoFim.@Nullable Abrir esperando;

	private VelhoDoFim.Abrir a;
	/** Quem vai no pedido, na ordem em que entra. */
	private final List<UUID> vao = new ArrayList<>();
	private Folha folha;

	public TelaVelho(VelhoDoFim.Abrir a) {
		super(Textos.t("velho.nome"));
		this.a = a;
		this.folha = a.presentes().isEmpty() ? Folha.CONVERSA : Folha.PRESENTE;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(VelhoDoFim.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen instanceof TelaVelho aberta) {
				aberta.a = pacote;
				if (aberta.folha == Folha.PRESENTE && pacote.presentes().isEmpty())
					aberta.folha = Folha.CONVERSA;
				return;
			}
			esperando = pacote.vez() == Vez.VOLTOU ? pacote : null;
			if (pacote.vez() == Vez.CLICOU && ctx.client().screen == null)
				ctx.client().setScreen(new TelaVelho(pacote));
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (esperando == null || !Sossego.agora())
				return;
			final VelhoDoFim.Abrir a = esperando;
			esperando = null;
			if (perto(mc, a.entidade()))
				mc.setScreen(new TelaVelho(a));
		});
		AoSair.registrar(() -> esperando = null);
	}

	private static @Nullable VelhoEntity velho(Minecraft mc, int id) {
		return mc.level != null && mc.level.getEntity(id) instanceof VelhoEntity v ? v : null;
	}

	private static boolean perto(Minecraft mc, int id) {
		final VelhoEntity v = velho(mc, id);
		return v != null && mc.player != null && mc.player.position().distanceTo(v.position()) <= LONGE;
	}

	@Override
	public void tick() {
		if (!perto(minecraft, a.entidade()))
			onClose();
	}

	private VelhoRegras.Pedido pedido() {
		return VelhoRegras.N.pedidos().get(a.pedido());
	}

	private VelhoDoFim.Livro livro() {
		return VelhoDoFim.livro(minecraft.player);
	}

	private List<Guardado> bando() {
		return minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe();
	}

	private void fazer(Acao acao, int qual, boolean fecha) {
		ClientPlayNetworking.send(new VelhoDoFim.Fazer(a.entidade(), acao, qual, acao == Acao.PEDIDO ? List.copyOf(vao) : List.of()));
		if (fecha)
			onClose();
	}

	/** Para o teste automático. */
	public String testeFolha() {
		return folha.name();
	}

	public List<UUID> testeVao() {
		return List.copyOf(vao);
	}

	public VelhoDoFim.Abrir testeConversa() {
		return a;
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 4, x0 = x + MARGEM, y0 = y + TOPO;
		final List<Component> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		String titulo = title.getString();
		switch (folha) {
			case CONVERSA -> conversa(g, x0, y0, mx, my, tick, dica);
			case QUEM -> {
				titulo = Textos.s("velho.pedido." + a.pedido());
				quem(g, x0, y0, mx, my, dica);
			}
			case PRESENTE -> {
				titulo = Textos.s("velho.tela.presente");
				presentes(g, x0, y0, mx, my, dica);
			}
		}
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, titulo, Terreiro.PANO_VERMELHO);
		toque.contorno(g);
		if (!dica.isEmpty()) {
			final List<FormattedCharSequence> linhas = new ArrayList<>();
			dica.forEach(d -> linhas.addAll(font.split(d, 190)));
			Terreiro.dica(g, font, linhas, mx, my);
		}
	}

	private void conversa(GuiGraphics g, int x, int y, int mx, int my, float tick, List<Component> dica) {
		ele(g, x, y, DELE_A, mx, tick);
		fala(g, x, y + DELE_A + 4, mx, my);
		final int x1 = x + DELE_L + VAO, x2 = x1 + CARTAO_L + VAO, y2 = y + CARTAO_A + VAO;
		rinhaGrande(g, x1, y, mx, my, dica);
		oPedido(g, x2, y, mx, my, dica);
		oCeu(g, x1, y2, mx, my, dica);
		oPrato(g, x2, y2, mx, my, dica);
	}

	/** Ele, de costas, olhando a noite. */
	private void ele(GuiGraphics g, int x, int y, int alto, int mx, float tick) {
		noite(g, x, y, DELE_L, alto, 30);
		g.fill(x, y + alto - 12, x + DELE_L, y + alto, CHAO_DO_FIM);
		g.fill(x, y + alto - 12, x + DELE_L, y + alto - 11, 0xFFE6E7BC);
		final VelhoEntity quem = velho(minecraft, a.entidade());
		if (quem != null && minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof PovoRenderer.Estado e) {
			final float lado = (float) Math.atan((x + DELE_L / 2f - mx) / 90f);
			e.paraRetrato();
			e.lightCoords = 15728880;
			e.shadowPieces.clear();
			e.outlineColor = 0;
			e.nameTag = null;
			e.walkAnimationSpeed = 0;
			e.bodyRot = lado * 16;
			e.yRot = lado * 14;
			e.xRot = -12;
			g.submitEntityRenderState(e, ESCALA, new Vector3f(0, (alto / 2f - 6) / ESCALA, 0), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x, y, x + DELE_L, y + alto);
		}
		g.renderOutline(x - 1, y - 1, DELE_L + 2, alto + 2, COR_BORDA_FRACA);
	}

	/** Um pedaço do céu do Fim, sempre com as mesmas estrelas. */
	private static void noite(GuiGraphics g, int x, int y, int l, int alto, int estrelas) {
		g.fillGradient(x, y, x + l, y + alto, DE_NOITE, DE_NOITE_EMBAIXO);
		for (int i = 0; i < estrelas; i++) {
			final int ex = x + 2 + Math.floorMod(i * 7919, l - 4), ey = y + 2 + Math.floorMod(i * 104_729 / 7, alto - 14);
			g.fill(ex, ey, ex + 1, ey + 1, i % 5 == 0 ? 0xFFE9DDFF : 0x90B9A8E0);
		}
	}

	/** O que ele diz hoje; com um presente esperando, o botão de ir escolher. */
	private void fala(GuiGraphics g, int x, int y, int mx, int my) {
		final int alto = 2 * CARTAO_A + VAO - DELE_A - 4;
		g.fill(x, y, x + DELE_L, y + alto, 0x66140A04);
		g.renderOutline(x, y, DELE_L, alto, COR_BORDA_FRACA);
		if (!a.presentes().isEmpty()) {
			botao(g, "presentes", x + 5, y + alto - BOTAO_A - 5, DELE_L - 10, BOTAO_A, Textos.s("velho.tela.tem_presente"), true, mx, my, () -> folha = Folha.PRESENTE);
			g.drawCenteredString(font, Textos.s("velho.tela.um_presente"), x + DELE_L / 2, y + 12, Terreiro.DOURADO);
			return;
		}
		final int vitorias = livro().vitorias();
		final String frase = Textos.s(vitorias >= VelhoRegras.N.espelho() ? "velho.fala.igual" : vitorias == 0 ? "velho.fala.primeira" : "velho.fala." + (1 + (vitorias + livro().pratos().size()) % FALAS));
		int ly = y + 5;
		for (FormattedCharSequence l : font.split(Component.literal(frase), DELE_L - 10).stream().limit((alto - 6) / 10).toList()) {
			g.drawString(font, l, x + 6, ly, Terreiro.TEXTO, true);
			ly += 10;
		}
	}

	private void cartao(GuiGraphics g, int x, int y, String titulo) {
		g.fill(x, y, x + CARTAO_L, y + CARTAO_A, 0x66140A04);
		g.renderOutline(x, y, CARTAO_L, CARTAO_A, COR_BORDA_FRACA);
		g.drawString(font, titulo, x + 6, y + 5, Terreiro.DOURADO, true);
	}

	/** O botão do pé do cartão. Devolve se o ponteiro está nele, ativo ou não. */
	private boolean doCartao(GuiGraphics g, String nome, int x, int y, String texto, boolean ativo, int mx, int my, Runnable acao) {
		final boolean sobre = botao(g, nome, x + 5, y + CARTAO_A - BOTAO_A - 5, CARTAO_L - 10, BOTAO_A, texto, ativo, mx, my, acao);
		return ativo ? sobre : toque.ler(nome, x + 5, y + CARTAO_A - BOTAO_A - 5, CARTAO_L - 10, BOTAO_A, mx, my);
	}

	// ---- a Rinha grande ----

	private void rinhaGrande(GuiGraphics g, int x, int y, int mx, int my, List<Component> dica) {
		cartao(g, x, y, Textos.s("velho.tela.rinha"));
		final Mote m = a.riscado().isEmpty() ? null : Mote.valueOf(a.riscado().toUpperCase(java.util.Locale.ROOT));
		if (m != null)
			PlaquinhaDoMote.icone(g, m.id(), null, x + 6, y + 17, 1);
		final int n = VelhoRegras.N.cabem(), vitorias = livro().vitorias();
		g.drawString(font, n + " × " + n, x + (m != null ? 26 : 6), y + 21, Terreiro.TEXTO, true);
		final String quantas = Textos.conta("velho.tela.vitorias", vitorias).getString();
		if (vitorias > 0)
			g.drawString(font, quantas, x + CARTAO_L - 6 - font.width(quantas), y + 21, Terreiro.SUAVE, true);
		for (int i = 0; i < a.bando().size(); i++)
			figura(g, a.bando().get(i), x + 6 + 21 * i, y + 37, 20, 0xFFFFFFFF);
		if (toque.ler("grande", x + 3, y + 15, CARTAO_L - 6, 44, mx, my)) {
			dica.add(Textos.t("velho.tela.rinha.dica", n, VelhoRegras.N.nivel()));
			if (m != null)
				dica.add(Component.literal(m.nome(Textos.Lingua.daTela(), null) + ": " + m.regra(Textos.Lingua.daTela(), null)));
			dica.add(vitorias == 0 ? Textos.t("velho.tela.premio.primeira") : Textos.conta("velho.tela.premio.escolha", VelhoRegras.N.escolha() - vitorias % VelhoRegras.N.escolha()));
		}
		if (doCartao(g, "rinha", x, y, Textos.s("velho.tela.lutar"), true, mx, my, () -> fazer(Acao.RINHA, 0, true)) && a.rendeu())
			dica.add(Textos.t("velho.tela.sem_xp"));
	}

	// ---- o pedido do dia ----

	private void oPedido(GuiGraphics g, int x, int y, int mx, int my, List<Component> dica) {
		final VelhoRegras.Pedido p = pedido();
		cartao(g, x, y, Textos.s("velho.tela.pedido"));
		icone(g, p, x + 6, y + 17);
		int ly = y + 17;
		final List<FormattedCharSequence> nome = font.split(Textos.t("velho.pedido." + p.id()), CARTAO_L - 32).stream().limit(2).toList();
		for (FormattedCharSequence l : nome) {
			g.drawString(font, l, x + 26, ly + (nome.size() == 1 ? 4 : 0), Terreiro.TEXTO, true);
			ly += 9;
		}
		for (int i = 0; i < a.dele().size(); i++)
			figura(g, a.dele().get(i), x + 6 + 21 * i, y + 37, 20, 0xFFFFFFFF);
		premios(g, p, x + CARTAO_L - 6, y + 39);
		if (toque.ler("pedido", x + 3, y + 15, CARTAO_L - 6, 44, mx, my)) {
			dica.add(Textos.t("velho.pedido." + p.id() + ".regra"));
			dica.add(a.cumprido() ? Textos.t("velho.tela.cumprido") : Textos.t("velho.tela.ganha", ganha(p)));
		}
		doCartao(g, "aceitar", x, y, Textos.s(a.cumprido() ? "velho.tela.de_novo" : "velho.tela.aceitar"), true, mx, my, () -> {
			folha = Folha.QUEM;
			vao.clear();
			bando().stream().filter(gd -> vao.size() < p.seus() && podeIr(gd)).forEach(gd -> vao.add(gd.id()));
		});
	}

	private static void icone(GuiGraphics g, VelhoRegras.Pedido p, int x, int y) {
		PlaquinhaDoMote.icone(g, p.mote() != null ? p.mote().id() : p.id(), null, x, y, 1);
	}

	/** As coisas do prêmio, da direita para a esquerda; já ganho, um visto por cima. */
	private void premios(GuiGraphics g, VelhoRegras.Pedido p, int ate, int y) {
		int x = ate;
		for (ItemStack i : coisas(p)) {
			x -= 18;
			g.renderItem(i, x, y);
			g.renderItemDecorations(font, i, x, y);
		}
		if (a.cumprido())
			g.drawString(font, "✔", ate - 8, y - 2, FEITO, true);
	}

	private static List<ItemStack> coisas(VelhoRegras.Pedido p) {
		return p.premio().entrySet().stream().map(e -> e.getKey().equals("prato") ? item(Povos.todos().getFirst().prato().id(), e.getValue()) : item(e.getKey(), e.getValue())).toList();
	}

	private static ItemStack item(String id, int quantos) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)), quantos);
	}

	/** "2 × Pena do Vento", ou os pratos, que são de povos diferentes. */
	private static String ganha(VelhoRegras.Pedido p) {
		return String.join(", ", p.premio().entrySet().stream()
				.map(e -> e.getKey().equals("prato") ? Textos.s("velho.tela.pratos", e.getValue()) : e.getValue() + " × " + item(e.getKey(), 1).getHoverName().getString()).toList());
	}

	/** Este galeto cabe no pedido, com os que já vão? */
	private boolean podeIr(Guardado gd) {
		final VelhoRegras.Pedido p = pedido();
		return !p.sorteia() && !p.empresta() && p.barra(Stream.concat(vao.stream().map(this::doBando), Stream.of(gd)).filter(Objects::nonNull).distinct().map(TelaVelho::especie).toList()) == null;
	}

	private @Nullable Guardado doBando(UUID id) {
		return bando().stream().filter(gd -> gd.id().equals(id)).findFirst().orElse(null);
	}

	private static Especie especie(Guardado gd) {
		return DadosGaletocraft.get().especie(gd.especie());
	}

	/** Quem vai: os que ele emprestou ou sorteou, ou os que a pessoa escolheu. */
	private List<Guardado> time() {
		return (pedido().sorteia() ? a.sorteou() : vao).stream().map(this::doBando).filter(Objects::nonNull).toList();
	}

	/** A folha do pedido: a regra, quem ele manda e quem vai com a pessoa. */
	private void quem(GuiGraphics g, int x, int y, int mx, int my, List<Component> dica) {
		final VelhoRegras.Pedido p = pedido();
		final int largo = LARGURA - 2 * MARGEM, quadro = 84;
		int ly = y + 1;
		for (FormattedCharSequence l : font.split(Textos.t("velho.pedido." + p.id() + ".regra"), largo - 24).stream().limit(2).toList()) {
			g.drawString(font, l, x + 24, ly, Terreiro.TEXTO, true);
			ly += 10;
		}
		icone(g, p, x + 2, y + 2);
		// quem ele manda, na noite dele
		final int qy = y + 24, n = a.dele().size(), nivel = VelhoRegras.N.nivel(p, RuinasRegras.media(time().stream().map(gd -> gd.individuo().nivel()).toList()));
		noite(g, x, qy, largo, quadro, 90);
		g.fill(x, qy + quadro - 10, x + largo, qy + quadro, CHAO_DO_FIM);
		for (int i = 0; i < n; i++) {
			final Especie e = DadosGaletocraft.get().especie(a.dele().get(i));
			final int l = largo / n, px = x + i * l;
			modelo(g, e.id(), px, qy + 2, px + l, qy + quadro - 12, mx, my, 0.9f);
			final String nome = e.nome() + " " + nivel;
			final int larg = font.width(nome) + 11 * e.elementos().size() + 6, nx = px + (l - larg) / 2;
			g.fill(nx, qy + quadro - 13, nx + larg, qy + quadro - 1, 0xD0140A04);
			int ex = nx + 3;
			for (Elemento el : e.elementos()) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(el)), ex, qy + quadro - 12, 10, 10);
				ex += 11;
			}
			g.drawString(font, nome, ex + 1, qy + quadro - 11, 0xFFFFF0D8, true);
		}
		g.renderOutline(x - 1, qy - 1, largo + 2, quadro + 2, COR_BORDA_FRACA);

		final int vy = qy + quadro + 15;
		final boolean fixo = p.sorteia() || p.empresta();
		g.drawString(font, Textos.s(p.empresta() ? "velho.tela.emprestou" : p.sorteia() ? "velho.tela.sorteou" : "cadeira.tela.quem"), x, vy - 11, Terreiro.TEXTO, true);
		if (!fixo)
			g.drawString(font, Textos.s("cadeira.tela.quantos", vao.size(), p.seus()), x + 6 + font.width(Textos.s("cadeira.tela.quem")), vy - 11, Terreiro.DOURADO, true);
		if (p.empresta())
			for (int i = 0; i < a.empresta().size(); i++)
				emprestado(g, a.empresta().get(i), i, x + i * (VAGA + 4), vy, mx, my, dica);
		else {
			final List<Guardado> l = p.sorteia() ? time() : bando();
			for (int i = 0; i < l.size(); i++)
				vaga(g, l.get(i), i, x + i * (VAGA + 4), vy, fixo, mx, my, dica);
		}
		// o prêmio, ao lado de quem vai
		premios(g, p, x + largo - 2, vy + 10);
		if (toque.ler("premio", x + largo - 60, vy, 60, VAGA, mx, my))
			dica.add(a.cumprido() ? Textos.t("velho.tela.cumprido") : Textos.t("velho.tela.ganha", ganha(p)));

		final String falta = p.empresta() ? null : p.barra(time().stream().map(TelaVelho::especie).toList());
		final int by = y + 2 * CARTAO_A + VAO - 18, l = (largo - 6) * 2 / 3;
		botao(g, "lutar", x, by, l, 18, Textos.s("velho.tela.lutar"), falta == null, mx, my, () -> fazer(Acao.PEDIDO, 0, true));
		if (falta != null && toque.ler("lutar", x, by, l, 18, mx, my))
			dica.add(Textos.t("velho.barra." + falta));
		botao(g, "voltar", x + l + 6, by, largo - l - 6, 18, Textos.s("velho.tela.voltar"), true, mx, my, () -> folha = Folha.CONVERSA);
	}

	private void emprestado(GuiGraphics g, String especie, int i, int x, int y, int mx, int my, List<Component> dica) {
		g.fill(x, y, x + VAGA, y + VAGA, 0x90704A1C);
		figura(g, especie, x + 3, y + 3, VAGA - 6, 0xFFFFFFFF);
		g.renderOutline(x, y, VAGA, VAGA, Terreiro.DOURADO);
		if (toque.ler("galeto" + i, x, y, VAGA, VAGA, mx, my))
			dica.add(Component.literal(DadosGaletocraft.get().especie(especie).nome() + " " + VelhoRegras.N.nivel()));
	}

	private void vaga(GuiGraphics g, Guardado gd, int i, int x, int y, boolean fixo, int mx, int my, List<Component> dica) {
		final int ordem = fixo ? i : vao.indexOf(gd.id());
		final boolean cheio = ordem < 0 && vao.size() >= pedido().seus(), serve = ordem >= 0 || podeIr(gd), muda = !fixo && serve && !cheio;
		final boolean sobre = muda ? toque.por("galeto" + i, x, y, VAGA, VAGA, mx, my, () -> {
			if (!vao.remove(gd.id()))
				vao.add(gd.id());
		}) : toque.ler("galeto" + i, x, y, VAGA, VAGA, mx, my);
		g.fill(x, y, x + VAGA, y + VAGA, ordem >= 0 ? 0x90704A1C : sobre ? 0x80563721 : 0x66140A04);
		figura(g, gd.especie(), x + 3, y + 3, VAGA - 6, ordem >= 0 ? 0xFFFFFFFF : serve ? 0xFFB8A898 : 0xFF4E443E);
		g.renderOutline(x, y, VAGA, VAGA, ordem >= 0 ? Terreiro.DOURADO : COR_BORDA_FRACA);
		if (ordem >= 0 && !fixo && pedido().seus() > 1)
			g.drawString(font, "" + (ordem + 1), x + 3, y + 3, Terreiro.DOURADO, true);
		if (!sobre)
			return;
		dica.add(Textos.t("cadeira.tela.galeto", Apelidos.nome(Textos.Lingua.daTela(), gd), gd.individuo().sexo().simbolo, gd.individuo().nivel()));
		if (!serve)
			dica.add(Textos.t("velho.barra." + (pedido().mote() != null ? "mote" : "elemento")));
		else if (cheio)
			dica.add(Textos.t("cadeira.barra.cheio", vao.size()));
	}

	// ---- o céu ----

	private void oCeu(GuiGraphics g, int x, int y, int mx, int my, List<Component> dica) {
		cartao(g, x, y, Textos.s("velho.tela.ceu"));
		noite(g, x + 5, y + 17, CARTAO_L - 10, 42, 0);
		final List<Especie> todas = StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).toList();
		final Descobertas d = Descobertas.de(minecraft.player);
		int tem = 0;
		for (int i = 0; i < todas.size(); i++) {
			final boolean teve = d.conhecimento(todas.get(i).id()) == Conhecimento.CAPTURADA;
			tem += teve ? 1 : 0;
			final int ex = x + 11 + i % 12 * 8 + Math.floorMod(i * 5, 3), ey = y + 22 + i / 12 * 14 + Math.floorMod(i * 7, 8);
			if (teve) {
				final int cor = 0xFF000000 | todas.get(i).elementos().getFirst().cor;
				g.fill(ex - 1, ey, ex + 2, ey + 1, cor);
				g.fill(ex, ey - 1, ex + 1, ey + 2, cor);
				g.fill(ex, ey, ex + 1, ey + 1, 0xFFFFFFFF);
			} else
				g.fill(ex, ey, ex + 1, ey + 1, 0x60CFC6E6);
		}
		if (toque.ler("ceu", x + 5, y + 17, CARTAO_L - 10, 42, mx, my))
			dica.add(Textos.t("velho.tela.ceu.dica", tem, todas.size()));
		doCartao(g, "sentar", x, y, Textos.s("velho.tela.sentar"), true, mx, my, () -> fazer(Acao.CEU, 0, true));
	}

	// ---- o prato ----

	private void oPrato(GuiGraphics g, int x, int y, int mx, int my, List<Component> dica) {
		cartao(g, x, y, Textos.s("velho.tela.prato"));
		final PovoDoMundo quer = a.quer().isEmpty() ? null : Povos.de(a.quer());
		final List<String> acesos = livro().pratos();
		final boolean inteiro = livro().faltam().isEmpty();
		final ItemStack prato = quer == null ? ItemStack.EMPTY : item(quer.prato().id(), 1);
		final boolean tem = quer != null && minecraft.player.getInventory().findSlotMatchingItem(prato) >= 0;
		if (quer != null)
			g.renderItem(prato, x + 6, y + 17);
		int ly = y + 17;
		final List<FormattedCharSequence> nome = font.split(quer != null ? prato.getHoverName() : Textos.t(inteiro ? "velho.prato.inteiro" : "velho.prato.ninguem"), CARTAO_L - (quer != null ? 32 : 12)).stream().limit(2).toList();
		for (FormattedCharSequence l : nome) {
			g.drawString(font, l, x + (quer != null ? 26 : 6), ly + (nome.size() == 1 ? 4 : 0), Terreiro.TEXTO, true);
			ly += 9;
		}
		// um retalho de cada povo, como no manto
		final List<PovoDoMundo> povos = Povos.todos();
		for (int i = 0; i < povos.size(); i++) {
			final String id = povos.get(i).id();
			final int rx = x + 6 + i % 8 * 13, ry = y + 39 + i / 8 * 10;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("velho/retalho_" + id), rx, ry, 12, 9, acesos.contains(id) ? 0xFFFFFFFF : 0xFF453B4C);
		}
		if (toque.ler("prato", x + 3, y + 15, CARTAO_L - 6, 44, mx, my)) {
			dica.add(Textos.t("velho.tela.prato.dica", acesos.size(), povos.size()));
			if (quer != null)
				dica.add(Textos.t("velho.tela.prato.onde", Textos.t("povo." + quer.id())));
			else if (!inteiro)
				dica.add(Textos.t("velho.tela.prato.conheca"));
		}
		if (doCartao(g, "entregar", x, y, Textos.s("velho.tela.entregar"), tem, mx, my, () -> fazer(Acao.PRATO, 0, false)) && quer != null && !tem)
			dica.add(Textos.t("velho.prato.sem", prato.getHoverName()));
	}

	// ---- um presente entre três ----

	private void presentes(GuiGraphics g, int x, int y, int mx, int my, List<Component> dica) {
		final int n = a.presentes().size() + (a.estatua().isEmpty() ? 0 : 1), largo = 110, alto = 136, vao = (LARGURA - 2 * MARGEM - n * largo) / Math.max(1, n - 1);
		for (int i = 0; i < n; i++) {
			final ItemStack s = i < a.presentes().size() ? a.presentes().get(i) : ItemStack.EMPTY;
			final Component nome = s.isEmpty() ? Plantas.nome(Plantas.estatua(a.estatua())) : s.getHoverName();
			final int px = x + i * (largo + vao), qual = i;
			final boolean sobre = toque.ler("coisa" + i, px, y, largo, alto - 26, mx, my);
			g.fill(px, y, px + largo, y + alto, sobre ? 0x80563721 : 0x66140A04);
			g.renderOutline(px, y, largo, alto, sobre ? Terreiro.DOURADO : COR_BORDA_FRACA);
			if (s.isEmpty()) {
				Miniatura.desenhar(g, Plantas.estatua(a.estatua()), "", px + (largo - 72) / 2, y + 4, 72, -1);
			} else {
				g.pose().pushMatrix();
				g.pose().translate(px + largo / 2f - 28, y + 10 + (sobre ? Mth.sin(System.currentTimeMillis() % 6283 / 200f) : 0));
				g.pose().scale(3.5f, 3.5f);
				g.renderItem(s, 0, 0);
				g.pose().popMatrix();
				g.drawString(font, "× " + s.getCount(), px + largo - 8 - font.width("× " + s.getCount()), y + 62, Terreiro.DOURADO, true);
			}
			int ly = y + 78;
			for (FormattedCharSequence l : font.split(nome, largo - 10).stream().limit(2).toList()) {
				g.drawString(font, l, px + (largo - font.width(l)) / 2, ly, Terreiro.TEXTO, true);
				ly += 10;
			}
			botao(g, "levar" + i, px + 6, y + alto - 24, largo - 12, 18, Textos.s("velho.tela.levar"), true, mx, my, () -> fazer(Acao.PRESENTE, qual, false));
			if (sobre)
				dica.addAll(s.isEmpty() ? List.of(nome, Textos.t("velho.tela.estatua").withStyle(ChatFormatting.GRAY)) : getTooltipFromItem(minecraft, s));
		}
		botao(g, "depois", x + (LARGURA - 2 * MARGEM - 120) / 2, y + 2 * CARTAO_A + VAO - 18, 120, 18, Textos.s("velho.tela.depois"), true, mx, my, () -> folha = Folha.CONVERSA);
	}
}
