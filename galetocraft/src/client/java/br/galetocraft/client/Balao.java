package br.galetocraft.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** O balão de fala das pessoas do mod (o galista, o Mestre na cadeira, a roda da Noite dos Mestres). */
public final class Balao {
	/** Largura do texto, margem e as cores de madeira e creme das telas do mod. */
	public static final int LARGURA = 160;
	private static final int MARGEM = 6, LINHA = 10, CREME = 0xFFFFF1D6, BEIRA = 0xFF5A3A22, TINTA = 0xFF3A2518, NOME = 0xFF9E2A22;

	private Balao() {}

	/** O balão de quem está neste lugar, acima da cabeça; de longe ele cresce um pouco, para dar para ler. */
	public static void desenhar(Font f, Component nome, List<FormattedCharSequence> fala, float altura, double longe, PoseStack pose, SubmitNodeCollector desenho,
			CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, altura + 0.32, 0);
		naPonta(f, nome, fala, 0.025f * (float) Mth.clamp(longe / 6, 0.8, 2.4), false, 0, pose, desenho, camera);
		pose.popPose();
	}

	/**
	 * O balão de fala com a ponta neste lugar, sempre de frente para quem olha.
	 *
	 * @param nome quem fala (nulo = sem o nome)
	 * @param embaixo a caixa fica embaixo da ponta, e não em cima (para quem está no alto da tela)
	 * @param desvio quantos pontos a caixa sai para o lado, com a ponta no mesmo lugar
	 * @param k    o tamanho de um ponto da letra, em blocos: de longe ele cresce um pouco, para dar para ler
	 */
	public static void naPonta(Font f, Component nome, List<FormattedCharSequence> fala, float k, boolean embaixo, float desvio, PoseStack pose, SubmitNodeCollector desenho, CameraRenderState camera) {
		int largura = nome == null ? 0 : f.width(nome);
		for (FormattedCharSequence l : fala)
			largura = Math.max(largura, f.width(l));
		final int cabeca = nome == null ? 0 : LINHA + 1, w = largura + MARGEM * 2, h = cabeca + fala.size() * LINHA + MARGEM * 2 - 2;
		final float x0 = -w / 2f + Mth.clamp(desvio, 9 - w / 2f, w / 2f - 9), y1 = embaixo ? h + 6 : -6, y0 = y1 - h;
		pose.pushPose();
		pose.mulPose(camera.orientation);
		pose.scale(k, -k, k);
		// primeiro a beira, depois o creme, depois as letras: cada camada numa ordem, para não piscarem
		desenho.submitCustomGeometry(pose, RenderTypes.textBackground(), (p, v) -> {
			quadro(p, v, x0 - 1, y0 - 2, x0 + w + 1, y1 + 2, -0.3f, BEIRA);
			quadro(p, v, x0 - 2, y0 - 1, x0 + w + 2, y1 + 1, -0.3f, BEIRA);
			for (int i = 0; i < 5; i++)
				quadro(p, v, -5 + i, embaixo ? y0 - 3 - i : y1 + 2 + i, 5 - i, embaixo ? y0 - 2 - i : y1 + 3 + i, -0.3f, BEIRA);
		});
		desenho.order(1).submitCustomGeometry(pose, RenderTypes.textBackground(), (p, v) -> {
			quadro(p, v, x0, y0, x0 + w, y1, -0.15f, CREME);
			for (int i = 0; i < 4; i++)
				quadro(p, v, -4 + i, embaixo ? y0 - 1 - i : y1 + i, 4 - i, embaixo ? y0 - i : y1 + 1 + i, -0.15f, CREME);
			if (nome != null)
				quadro(p, v, x0 + MARGEM, y0 + MARGEM + LINHA - 1, x0 + w - MARGEM, y0 + MARGEM + LINHA, 0, 0x40703A1C);
		});
		final OrderedSubmitNodeCollector letras = desenho.order(2);
		if (nome != null)
			letras.submitText(pose, x0 + MARGEM, y0 + MARGEM - 1, nome.getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LUZ, NOME, 0, 0);
		for (int i = 0; i < fala.size(); i++)
			letras.submitText(pose, x0 + MARGEM, y0 + MARGEM + 1 + cabeca + i * LINHA, fala.get(i), false, Font.DisplayMode.POLYGON_OFFSET, LUZ, TINTA, 0, 0);
		pose.popPose();
	}

	private static final int LUZ = 15728880;

	private static void quadro(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer v, float x0, float y0, float x1, float y1, float z, int cor) {
		v.addVertex(p, x0, y0, z).setColor(cor).setLight(LUZ);
		v.addVertex(p, x0, y1, z).setColor(cor).setLight(LUZ);
		v.addVertex(p, x1, y1, z).setColor(cor).setLight(LUZ);
		v.addVertex(p, x1, y0, z).setColor(cor).setLight(LUZ);
	}
}
