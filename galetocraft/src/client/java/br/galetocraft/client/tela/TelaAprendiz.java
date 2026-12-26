package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galista.Galistas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A conversa com o aprendiz de uma vila: ele, com a roupa de agora, o que diz, os galetos que traz e, embaixo dele, uma pluma para cada
 * Rinha dos dois até ele virar Galista (dourada = o jogador venceu). Se ele ainda está treinando, no lugar dos galetos há uma lua para
 * cada noite que falta. Fechar sem responder não é um não.
 */
public class TelaAprendiz extends TelaBase {
	private static final int LARGURA = 268, RETRATO_L = 88, RETRATO_A = 112, LADO = 108, LADO_L = 148, BALAO_A = 46, FICHA_A = 26, BOTAO_A = 18, LUA = 27;
	private static final int PLUMA_L = 11, PLUMA_A = 18, PLUMA_PASSO = 16;
	/** Longe disso a conversa acaba (o servidor aceita até 12 blocos). */
	private static final double LONGE = 11;
	/** Pixels por bloco no retrato. */
	private static final float ESCALA = 64;
	private static final int TINTA = 0xFF4A2A16;
	private static final Identifier BALAO = GaletocraftMod.id("loja/balao"), RABO = GaletocraftMod.id("loja/rabo"), NOITE = GaletocraftMod.id("loja/lua"),
			PLUMA = GaletocraftMod.id("casa/pluma"), SEM_PLUMA = GaletocraftMod.id("casa/pluma_presa");

	private final Aprendizes.Abrir a;

	public TelaAprendiz(Aprendizes.Abrir a) {
		super(nome(a.entidade()));
		this.a = a;
	}

	private static Component nome(int entidade) {
		final PovoEntity p = pessoa(entidade);
		return p == null || p.getCustomName() == null ? Component.empty() : p.getCustomName();
	}

	private static @Nullable PovoEntity pessoa(int entidade) {
		final Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getEntity(entidade) instanceof PovoEntity p && !p.isRemoved() ? p : null;
	}

	private boolean treinando() {
		return a.falta() > 0;
	}

	private int altura() {
		return Math.max(162, 66 + a.galetos().size() * (FICHA_A + 2) + 2 * (BOTAO_A + 2) + 10);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - altura()) / 2 + 4;
	}

	private void responder(boolean aceita) {
		ClientPlayNetworking.send(new Aprendizes.Responder(a.entidade(), aceita));
		onClose();
	}

	@Override
	public void tick() {
		final PovoEntity p = pessoa(a.entidade());
		if (p == null || minecraft.player == null || p.distanceTo(minecraft.player) > LONGE)
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0(), fundo = y + altura() - 10;
		Terreiro.tabua(g, x, y, LARGURA, altura(), false);
		Terreiro.plumagem(g, x + 12, y + 16, RETRATO_L, RETRATO_A, 0xFF2B5633);
		retrato(g, x + 12, y + 16, mx, my, tick);
		g.renderOutline(x + 11, y + 15, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		plumas(g, x + 12 + (RETRATO_L - (Aprendizes.ENCONTROS - 1) * PLUMA_PASSO - PLUMA_L) / 2, y + 16 + RETRATO_A + 6);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		dizer(g, x + LADO, y + 16);
		if (treinando()) {
			final int meio = x + LADO + LADO_L / 2 - (a.falta() * (LUA + 8) - 8) / 2, alto = (y + 16 + BALAO_A + fundo - BOTAO_A - LUA) / 2;
			for (int i = 0; i < a.falta(); i++)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, NOITE, meio + i * (LUA + 8), alto, LUA, LUA);
			botao(g, "ate_logo", x + LADO, fundo - BOTAO_A, LADO_L, BOTAO_A, Textos.s("aprendiz.tela.ate_logo"), true, mx, my, this::onClose);
		} else {
			for (int i = 0; i < a.galetos().size(); i++)
				ficha(g, a.galetos().get(i), x + LADO, y + 66 + i * (FICHA_A + 2));
			botao(g, "aceitar", x + LADO, fundo - 2 * BOTAO_A - 2, LADO_L, BOTAO_A, Textos.s("galista.tela.aceitar"), true, mx, my, () -> responder(true));
			botao(g, "agora_nao", x + LADO, fundo - BOTAO_A, LADO_L, BOTAO_A, Textos.s("galista.tela.agora_nao"), true, mx, my, () -> responder(false));
		}
		toque.contorno(g);
	}

	private void dizer(GuiGraphics g, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, BALAO, x, y, LADO_L, BALAO_A);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, RABO, x - 8, y + 12, 9, 11);
		final List<FormattedCharSequence> linhas = font.split(a.fala(), LADO_L - 14);
		int ly = y + (BALAO_A - linhas.size() * 10) / 2 + 1;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, x + 7, ly, TINTA, false);
			ly += 10;
		}
	}

	/** Um galeto dele: o retrato, o nome e o nível. */
	private void ficha(GuiGraphics g, Galistas.Galeto gd, int x, int y) {
		g.fill(x, y, x + LADO_L, y + FICHA_A, 0x66140A04);
		g.renderOutline(x, y, LADO_L, FICHA_A, COR_BORDA_FRACA);
		figura(g, gd.especie(), x + 2, y + 1, FICHA_A - 2, 0xFFFFFFFF);
		final var especie = DadosGaletocraft.get().especie(gd.especie());
		g.drawString(font, especie == null ? gd.especie() : especie.nome(), x + FICHA_A + 4, y + 4, Terreiro.TEXTO, true);
		g.drawString(font, Textos.t("galista.tela.nivel", gd.nivel()), x + FICHA_A + 4, y + 14, Terreiro.SUAVE, true);
	}

	/** Uma pluma por Rinha: dourada se o jogador venceu, escura se perdeu, e só a sombra das que ainda vêm. */
	private void plumas(GuiGraphics g, int x, int y) {
		for (int i = 0; i < Aprendizes.ENCONTROS; i++)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, i < a.vitorias() ? PLUMA : SEM_PLUMA, x + i * PLUMA_PASSO, y, PLUMA_L, PLUMA_A, i < a.encontros() ? 0xFFFFFFFF : 0x50FFFFFF);
	}

	/** Ele, do chapéu à cintura, olhando para o mouse. */
	private void retrato(GuiGraphics g, int x, int y, int mx, int my, float tick) {
		final PovoEntity quem = pessoa(a.entidade());
		if (quem == null || !(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof PovoRenderer.Estado e))
			return;
		final float lado = (float) Math.atan((x + RETRATO_L / 2f - mx) / 60f), altura = (float) Math.atan((y + 40 - my) / 60f);
		e.paraRetrato();
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14 - (e.quem.endsWith("_0") ? 18 : 0); // o chapéu emprestado tapa os olhos de quem não levanta a cabeça
		// o topo do chapéu fica a uns pixels da moldura, para qualquer altura de pessoa
		final float meio = e.alto - (RETRATO_A / 2f - 6) / ESCALA;
		g.submitEntityRenderState(e, ESCALA, new Vector3f(0, meio, 0), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x, y, x + RETRATO_L, y + RETRATO_A);
	}
}
