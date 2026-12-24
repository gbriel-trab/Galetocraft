package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.mestre.MestreRenderer;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.NoiteDosSete;
import br.galetocraft.mestre.NoiteRegras;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Antes de cada luta da Noite dos sete: em cima, o trio que o Mestre sorteado trouxe; embaixo, os galetos do jogador (Bando e
 * Plantel), para ele escolher até três, na ordem em que entram. Fechou sem lutar, é só clicar no Mestre para ver de novo.
 */
public final class TelaNoite extends TelaBase {
	private static final int LARGURA = 380, ALTURA = 216, CARTA_L = 94, CARTA_A = 80, CELULA = 28, COLUNAS = 8, LINHAS = 3, VAGA = 33, FIGURA = 24, RETRATO_L = 62;
	private static final float RETRATO_ESCALA = 48;

	private final NoiteDosSete.Escolher convite;
	private final String slug;
	private final List<Especie> trio;
	private final List<UUID> time = new ArrayList<>();
	private int fila;

	public TelaNoite(NoiteDosSete.Escolher convite) {
		super(Textos.t("noite.titulo"));
		this.convite = convite;
		this.trio = convite.trio().stream().map(DadosGaletocraft.get()::especie).toList();
		final Entity m = mestre();
		this.slug = m instanceof br.galetocraft.mestre.MestreEntity x ? x.slug() : "terreiro";
	}

	/** O convite que espera o jogador fechar outra tela (o nome de guerra, o inventário). */
	private static NoiteDosSete.Escolher esperando;

	public static void chamar(NoiteDosSete.Escolher convite) {
		esperando = convite;
	}

	/** A cada tick: quando o jogador sossega, mostra a escolha que chegou. */
	public static void mostrar(Minecraft mc) {
		if (esperando == null || mc.level != null && !Sossego.agora())
			return;
		if (mc.level != null && mc.level.getEntity(esperando.mestre()) != null)
			mc.setScreen(new TelaNoite(esperando));
		esperando = null;
	}

	private Entity mestre() {
		final var mc = Minecraft.getInstance();
		return mc.level == null ? null : mc.level.getEntity(convite.mestre());
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA : EquipeTreinador.de(minecraft.player);
	}

	@Override
	protected void init() {
		// já vem com os três da frente do Bando: quem não quer pensar só confirma
		if (time.isEmpty())
			equipe().equipe().stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).forEach(g -> time.add(g.id()));
	}

	@Override
	public void tick() {
		final EquipeTreinador eq = equipe();
		time.removeIf(id -> eq.achar(id) == null);
		if (mestre() == null || minecraft.player == null || !minecraft.player.isAlive())
			onClose();
	}

	// ---------------------------------------------------------------- onde fica cada coisa

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 6;
	}

	private int cartaX(int i) {
		return x0() + 82 + i * (CARTA_L + 2);
	}

	private int baixo() {
		return y0() + 14 + CARTA_A + 8;
	}

	private int vagaX(int i) {
		return x0() + 14 + i * (VAGA + 2);
	}

	private int vagaY() {
		return baixo() + 12;
	}

	private int botaoY() {
		return vagaY() + VAGA + 24;
	}

	private int gradeX() {
		return x0() + LARGURA - 16 - COLUNAS * CELULA;
	}

	private int gradeY() {
		return baixo() + 12;
	}

	private int filas() {
		return Math.max(0, (equipe().total() + COLUNAS - 1) / COLUNAS - LINHAS);
	}

	/** O galeto debaixo do mouse, na grade ou no time (nulo = nenhum). */
	private Guardado sob(double mx, double my) {
		final EquipeTreinador eq = equipe();
		for (int i = 0; i < time.size(); i++)
			if (Galinheiro.sobre(mx, my, vagaX(i), vagaY(), VAGA, VAGA))
				return eq.achar(time.get(i));
		if (!Galinheiro.sobre(mx, my, gradeX(), gradeY(), COLUNAS * CELULA, LINHAS * CELULA))
			return null;
		final int k = (fila + (int) (my - gradeY()) / CELULA) * COLUNAS + (int) (mx - gradeX()) / CELULA;
		final List<Guardado> todos = eq.todos();
		return k < todos.size() ? todos.get(k) : null;
	}

	/** Para o teste automático: o meio da vaga i do time, da célula i da grade ou do botão de lutar. */
	public int[] testeOnde(String parte, int i) {
		return switch (parte) {
			case "vaga" -> new int[] { vagaX(i) + VAGA / 2, vagaY() + VAGA / 2 };
			case "galeto" -> new int[] { gradeX() + i % COLUNAS * CELULA + CELULA / 2, gradeY() + (i / COLUNAS - fila) * CELULA + CELULA / 2 };
			default -> new int[] { vagaX(1) + VAGA / 2, botaoY() + 10 };
		};
	}

	public List<UUID> testeTime() {
		return List.copyOf(time);
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final Lingua l = Lingua.daTela();
		final int x = x0(), y = y0();
		final Guardado olhado = sob(mx, my);
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final Elemento dele = Aprendizado.get().mestre(slug).elementoBase();
		Terreiro.plumagem(g, x + 14, y + 14, 62, CARTA_A, LivroAntigo.misturar(0xFF2B1B13, 0xFF000000 | (dele == null ? 0x8A5A34 : dele.cor), 0.4));
		retrato(g, x + 14, y + 14, mx, my, tick);
		g.renderOutline(x + 13, y + 13, 64, CARTA_A + 2, COR_BORDA_FRACA);
		for (int i = 0; i < trio.size(); i++)
			carta(g, l, trio.get(i), cartaX(i), y + 14, olhado);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, Textos.s("noite.tela.luta", convite.luta() + 1, NoiteRegras.get().lutas(), Mestres.nome(slug)), Terreiro.PANO_VERMELHO);

		final int b = baixo();
		g.fill(x + 12, b - 5, x + LARGURA - 12, b - 4, 0x70000000);
		g.fill(x + 12, b - 4, x + LARGURA - 12, b - 3, 0x28FFE8C8);
		g.drawString(font, Textos.s("noite.tela.seu_time"), x + 14, b + 1, Terreiro.DOURADO, true);
		final String escolha = Textos.s("noite.tela.escolha");
		g.drawString(font, escolha, x + LARGURA - 16 - font.width(escolha), b + 1, Terreiro.SUAVE, true);
		seuTime(g, mx, my);
		grade(g, mx, my);
		g.drawCenteredString(font, Textos.s("noite.tela.nivel", NoiteRegras.get().nivel()), vagaX(1) + VAGA / 2, vagaY() + VAGA + 8, Terreiro.SUAVE);
		final boolean pode = !time.isEmpty();
		Terreiro.botao(g, font, vagaX(0), botaoY(), 3 * VAGA + 4, 20, Textos.s("noite.tela.lutar"), pode && noBotao(mx, my), pode);
		if (olhado != null)
			Terreiro.dica(g, font, dica(l, olhado), mx, my);
	}

	/** O Mestre sorteado, da cintura para cima, olhando para o mouse. */
	private void retrato(GuiGraphics g, int x, int y, int mx, int my, float tick) {
		final Entity quem = mestre();
		if (quem == null || !(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof LivingEntityRenderState e))
			return;
		final float lado = (float) Math.atan((x + RETRATO_L / 2f - mx) / 60f), altura = (float) Math.atan((y + 26 - my) / 60f);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.walkAnimationSpeed = 0;
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14;
		// a crista, o chapéu ou a copa fica a uns pixels da moldura
		final float alto = e instanceof MestreRenderer.Estado m ? m.alto : 2;
		g.submitEntityRenderState(e, RETRATO_ESCALA, new Vector3f(0, alto - (CARTA_A / 2f - 4) / RETRATO_ESCALA, 0), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(),
				x, y, x + RETRATO_L, y + CARTA_A);
	}

	/** Um dos três do Mestre. Com o mouse num galeto seu, a carta diz quem bate forte em quem. */
	private void carta(GuiGraphics g, Lingua l, Especie e, int x, int y, Guardado olhado) {
		g.fill(x, y, x + CARTA_L, y + CARTA_A, 0x66140A04);
		g.renderOutline(x, y, CARTA_L, CARTA_A, COR_BORDA_FRACA);
		figura(g, e.id(), x + (CARTA_L - 42) / 2, y + 2, 42, 0xFFFFFFFF);
		g.drawCenteredString(font, e.nome(), x + CARTA_L / 2, y + 46, Terreiro.TEXTO);
		int ly = y + (e.elementos().size() == 1 ? 61 : 57);
		for (Elemento el : e.elementos().subList(0, Math.min(2, e.elementos().size()))) {
			final String nome = el.nome(l), sprite = LivroAntigo.spriteElemento(el);
			final int w = font.width(nome) + (sprite == null ? 0 : 14), ex = x + (CARTA_L - w) / 2;
			if (sprite != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sprite), ex, ly - 2, 12, 12);
			g.drawString(font, nome, ex + w - font.width(nome), ly, LivroAntigo.misturar(0xFF000000 | el.cor, 0xFFFFF0D8, 0.35), true);
			ly += 11;
		}
		if (olhado == null)
			return;
		final Especie meu = DadosGaletocraft.get().especie(olhado.especie());
		if (forte(meu, e))
			g.drawString(font, "▲", x + 5, y + 5, 0xFF7DDC5A, true);
		if (forte(e, meu))
			g.drawString(font, "▼", x + CARTA_L - 12, y + 5, 0xFFFF6A4A, true);
	}

	/** Algum elemento de {@code a} bate forte em {@code b}? */
	private static boolean forte(Especie a, Especie b) {
		return a.elementos().stream().anyMatch(e -> Regras.multiplicadorElemental(DadosGaletocraft.get(), e, b) > 1);
	}

	private void seuTime(GuiGraphics g, int mx, int my) {
		final EquipeTreinador eq = equipe();
		for (int i = 0; i < GerenciadorRinhas.TAMANHO_EQUIPE_RINHA; i++) {
			final int vx = vagaX(i), vy = vagaY();
			final Guardado q = i < time.size() ? eq.achar(time.get(i)) : null;
			final boolean sobre = q != null && Galinheiro.sobre(mx, my, vx, vy, VAGA, VAGA);
			g.fill(vx, vy, vx + VAGA, vy + VAGA, sobre ? COR_CARTAO_SOBRE : 0x88140A04);
			g.renderOutline(vx, vy, VAGA, VAGA, q == null ? COR_BORDA_FRACA : COR_BORDA);
			if (q != null)
				figura(g, q.especie(), vx + 3, vy + 3, VAGA - 6, 0xFFFFFFFF);
			g.drawString(font, String.valueOf(i + 1), vx + 3, vy + VAGA - 10, q == null ? Terreiro.APAGADO : Terreiro.DOURADO, true);
		}
	}

	private void grade(GuiGraphics g, int mx, int my) {
		final List<Guardado> todos = equipe().todos();
		fila = Math.clamp(fila, 0, filas());
		final int gx = gradeX(), gy = gradeY(), bando = equipe().equipe().size();
		g.renderOutline(gx - 1, gy - 1, COLUNAS * CELULA + 2, LINHAS * CELULA + 2, 0xFF1A0E08);
		for (int i = 0; i < COLUNAS * LINHAS; i++) {
			final int k = fila * COLUNAS + i, cx = gx + i % COLUNAS * CELULA, cy = gy + i / COLUNAS * CELULA;
			final Guardado q = k < todos.size() ? todos.get(k) : null;
			final int vez = q == null ? -1 : time.indexOf(q.id());
			final boolean sobre = q != null && Galinheiro.sobre(mx, my, cx, cy, CELULA, CELULA);
			// os do Bando moram num pano mais claro; o resto é do Plantel
			g.fill(cx, cy, cx + CELULA - 1, cy + CELULA - 1, sobre ? COR_CARTAO_SOBRE : k < bando ? 0xFF4A3220 : 0x77140A04);
			if (q == null)
				continue;
			figura(g, q.especie(), cx + 1, cy + 1, FIGURA + 1, vez >= 0 ? 0xFF9A8A78 : 0xFFFFFFFF);
			if (vez >= 0) {
				g.renderOutline(cx, cy, CELULA - 1, CELULA - 1, COR_BORDA);
				g.fill(cx + CELULA - 11, cy + CELULA - 12, cx + CELULA - 2, cy + CELULA - 2, 0xFFB07A1E);
				g.drawString(font, String.valueOf(vez + 1), cx + CELULA - 9, cy + CELULA - 11, 0xFFFFF4E0, false);
			}
		}
		if (filas() > 0) {
			final int alto = LINHAS * CELULA, barra = Math.max(12, alto * LINHAS / (LINHAS + filas())), bx = gx + COLUNAS * CELULA + 3;
			g.fill(bx, gy, bx + 3, gy + alto, 0xFF1A100A);
			g.fill(bx, gy + (alto - barra) * fila / filas(), bx + 3, gy + (alto - barra) * fila / filas() + barra, COR_BORDA);
		}
	}

	private List<FormattedCharSequence> dica(Lingua l, Guardado q) {
		final List<FormattedCharSequence> d = new ArrayList<>(Galinheiro.dica(font, q));
		final Especie e = DadosGaletocraft.get().especie(q.especie());
		final Individuo la = q.individuo().copia(); // como ele vai lutar: no nível da Noite e com o golpe do compadre
		la.definirNivel(NoiteRegras.get().nivel());
		final List<Golpe> golpes = Aprendizado.get().equipados(e.numero(), la);
		d.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("noite.tela.golpes",
				golpes.stream().filter(x -> !"concentracao".equals(x.id())).map(x -> x.nome(l)).collect(Collectors.joining(", ")))));
		final String vence = trio.stream().filter(o -> forte(e, o)).map(Especie::nome).collect(Collectors.joining(", ")),
				teme = trio.stream().filter(o -> forte(o, e)).map(Especie::nome).collect(Collectors.joining(", "));
		if (!vence.isEmpty())
			d.addAll(Galinheiro.frase(font, 0x7DDC5A, Component.literal("▲ ").append(Textos.t("noite.tela.vence", vence))));
		if (!teme.isEmpty())
			d.addAll(Galinheiro.frase(font, 0xFF8A6A, Component.literal("▼ ").append(Textos.t("noite.tela.teme", teme))));
		return d;
	}

	// ---------------------------------------------------------------- mouse

	private boolean noBotao(double mx, double my) {
		return Galinheiro.sobre(mx, my, vagaX(0), botaoY(), 3 * VAGA + 4, 20);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (noBotao(evento.x(), evento.y()) && !time.isEmpty()) {
			ClientPlayNetworking.send(new NoiteDosSete.Lutar(List.copyOf(time)));
			onClose();
			return true;
		}
		final Guardado q = sob(evento.x(), evento.y());
		if (q == null)
			return super.mouseClicked(evento, duplo);
		if (!time.remove(q.id()) && time.size() < GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
			time.add(q.id());
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		fila = Math.clamp(fila - (int) Math.signum(sy), 0, filas());
		return true;
	}
}
