package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.client.galista.GalistaRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A conversa com o galista de passagem: o retrato dele, os dois galetos e a resposta. Fechar sem responder não é um não. */
public class TelaGalista extends TelaBase {
	private static final int LARGURA = 252, ALTURA = 140, RETRATO_L = 88, RETRATO_A = 112, FICHA_L = 128, FICHA_A = 34, BOTAO_A = 18;
	/** Longe disso a conversa acaba (o servidor aceita até 12 blocos). */
	private static final double LONGE = 11;

	/** Pixels por bloco no retrato. */
	private static final float ESCALA = 64;

	private final int entidade;
	private final List<Galistas.Galeto> galetos;

	public TelaGalista(int entidade, List<Galistas.Galeto> galetos) {
		super(nome(entidade));
		this.entidade = entidade;
		this.galetos = galetos;
	}

	private static Component nome(int entidade) {
		final GalistaEntity g = galista(entidade);
		return g == null || g.getCustomName() == null ? Component.empty() : g.getCustomName();
	}

	private static GalistaEntity galista(int entidade) {
		final Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getEntity(entidade) instanceof GalistaEntity g && !g.isRemoved() ? g : null;
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private int fichaX() {
		return x0() + LARGURA - 12 - FICHA_L;
	}

	/** 0 = Aceitar a Rinha, 1 = Agora não. */
	private int botaoY(int i) {
		return y0() + 16 + 2 * (FICHA_A + 3) + i * (BOTAO_A + 2);
	}

	private int botao(double mx, double my) {
		for (int i = 0; i < 2; i++)
			if (mx >= fichaX() && mx < fichaX() + FICHA_L && my >= botaoY(i) && my < botaoY(i) + BOTAO_A)
				return i;
		return -1;
	}

	/** O meio do botão i, para o teste automático clicar nele. */
	public double[] testeBotao(int i) {
		return new double[] { fichaX() + FICHA_L / 2.0, botaoY(i) + BOTAO_A / 2.0 };
	}

	private void responder(boolean aceita) {
		ClientPlayNetworking.send(new Galistas.Responder(entidade, aceita));
		onClose();
	}

	@Override
	public void tick() {
		final GalistaEntity g = galista(entidade);
		if (g == null || g.bebendo() || minecraft.player == null || g.distanceTo(minecraft.player) > LONGE)
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final int x = x0(), y = y0(), rx = x + 12, ry = y + 16;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, rx, ry, RETRATO_L, RETRATO_A, 0xFF2B5633);
		retrato(g, rx, ry, mx, my, tick);
		g.renderOutline(rx - 1, ry - 1, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);

		for (int i = 0; i < galetos.size(); i++) {
			final Galistas.Galeto gd = galetos.get(i);
			final int fx = fichaX(), fy = y + 16 + i * (FICHA_A + 3);
			g.fill(fx, fy, fx + FICHA_L, fy + FICHA_A, 0x66140A04);
			g.renderOutline(fx, fy, FICHA_L, FICHA_A, COR_BORDA_FRACA);
			if (!icone(g, gd.especie(), fx + 2, fy + 2, FICHA_A - 4))
				modelo(g, gd.especie(), fx + 2, fy + 2, fx + FICHA_A - 2, fy + FICHA_A - 2, mx, my);
			final var especie = DadosGaletocraft.get().especie(gd.especie());
			g.drawString(font, especie == null ? gd.especie() : especie.nome(), fx + FICHA_A + 4, fy + 8, Terreiro.TEXTO, true);
			g.drawString(font, Textos.t("galista.tela.nivel", gd.nivel()), fx + FICHA_A + 4, fy + 19, Terreiro.SUAVE, true);
		}
		final int sobre = botao(mx, my);
		Terreiro.botao(g, font, fichaX(), botaoY(0), FICHA_L, BOTAO_A, Textos.s("galista.tela.aceitar"), sobre == 0, true);
		Terreiro.botao(g, font, fichaX(), botaoY(1), FICHA_L, BOTAO_A, Textos.s("galista.tela.agora_nao"), sobre == 1, true);
	}

	/** Ele, do chapéu à cintura, olhando para o mouse. */
	private void retrato(GuiGraphics g, int x, int y, int mx, int my, float tick) {
		final GalistaEntity quem = galista(entidade);
		if (quem == null || !(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof GalistaRenderer.Estado e))
			return;
		final float lado = (float) Math.atan((x + RETRATO_L / 2f - mx) / 60f), altura = (float) Math.atan((y + 40 - my) / 60f);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.fala = null;
		e.gesto = 0;
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14;
		final Quaternionf camera = new Quaternionf(), pose = new Quaternionf().rotateZ((float) Math.PI);
		// o topo do chapéu fica a uns pixels da moldura, para qualquer altura de pessoa
		final float meio = GalistaRenderer.altura(e.aparencia) * 2.226f - (RETRATO_A / 2f - 6) / ESCALA;
		g.submitEntityRenderState(e, ESCALA, new Vector3f(0, meio, 0), pose, camera, x, y, x + RETRATO_L, y + RETRATO_A);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final int b = botao(evento.x(), evento.y());
		if (b < 0)
			return super.mouseClicked(evento, duplo);
		responder(b == 0);
		return true;
	}
}
