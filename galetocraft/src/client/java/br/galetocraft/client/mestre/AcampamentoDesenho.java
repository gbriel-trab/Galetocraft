package br.galetocraft.client.mestre;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import br.galetocraft.mestre.Acampamento;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * As peças do acampamento de um Mestre: fogueira com pedras em volta, banco de tronco, rede armada e um fardo com o lampião.
 * São só desenho (modelos de bloco do jogo): não ocupam lugar no mundo, não queimam e somem com o Mestre. As medidas partem
 * do centro da fogueira; +Z é a direção do banco, como em {@link Acampamento.Campo}.
 */
final class AcampamentoDesenho {
	private static final BlockState FOGO = Blocks.CAMPFIRE.defaultBlockState(), CINZA = FOGO.setValue(CampfireBlock.LIT, false),
			TRONCO = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X),
			ESTACA = Blocks.DARK_OAK_LOG.defaultBlockState(), PEDRA = Blocks.COBBLESTONE.defaultBlockState(), SEIXO = Blocks.STONE.defaultBlockState(),
			FENO = Blocks.HAY_BLOCK.defaultBlockState(), LAMPIAO = Blocks.LANTERN.defaultBlockState(),
			VERMELHO = Blocks.RED_WOOL.defaultBlockState(), CREME = Blocks.WHITE_WOOL.defaultBlockState(), CORDA = Blocks.STRIPPED_BIRCH_LOG.defaultBlockState();
	/** Rede: meio comprimento do pano, altura no meio, quanto sobe até a ponta e largura. */
	private static final float MEIA = 1.12f, BAIXO = 0.42f, SOBE = 0.62f, LARGURA = 0.8f;
	private static final int GOMOS = 9, LISTRAS = 5;

	private AcampamentoDesenho() {}

	static void desenhar(Acampamento.Campo c, boolean aceso, int luz, PoseStack pose, SubmitNodeCollector fila) {
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-c.giro()));
		peca(pose, fila, aceso ? FOGO : CINZA, 0, 0, 0, 1, 1, 1, 0, 0, luz);
		for (int i = 0; i < 9; i++) {
			final double a = i * Math.PI * 2 / 9 + 0.2;
			final float t = 0.2f + (i * 7 % 5) * 0.022f;
			peca(pose, fila, i % 3 == 1 ? SEIXO : PEDRA, (float) Math.cos(a) * 0.74f, -0.02f, (float) Math.sin(a) * 0.74f, t * 1.15f, t * 0.75f, t, i * 47, 0, luz);
		}
		peca(pose, fila, TRONCO, 0, 0, (float) Acampamento.AO_BANCO, 1.95f, 0.45f, 0.45f, 0, 0, luz);
		if (c.tem(Acampamento.FENO)) {
			peca(pose, fila, FENO, 2.0f, 0, 0.1f, 0.86f, 0.8f, 0.86f, 14, 0, luz);
			peca(pose, fila, LAMPIAO, 2.05f, 0.8f, 0.05f, 1, 1, 1, 30, 0, LightTexture.pack(15, LightTexture.sky(luz)));
		}
		if (c.tem(Acampamento.REDE))
			rede(pose, fila, luz);
		pose.popPose();
	}

	/** A rede armada entre duas estacas, do outro lado do fogo: um pano listrado que faz a curva do próprio peso. */
	private static void rede(PoseStack pose, SubmitNodeCollector fila, int luz) {
		final float z = -2.05f;
		for (int lado = -1; lado <= 1; lado += 2) {
			peca(pose, fila, ESTACA, lado * 1.46f, 0, z, 0.15f, 1.42f, 0.15f, 0, lado * -5, luz);
			// a corda, da ponta do pano à estaca
			trecho(pose, fila, CORDA, lado * MEIA, BAIXO + SOBE, lado * 1.5f, 1.3f, z, 0.05f, 0.05f, luz);
		}
		for (int i = 0; i < GOMOS; i++) {
			final float a = -MEIA + 2 * MEIA * i / GOMOS, b = -MEIA + 2 * MEIA * (i + 1) / GOMOS;
			for (int j = 0; j < LISTRAS; j++) {
				final float w = LARGURA / LISTRAS, q = z - LARGURA / 2 + w * (j + 0.5f), beira = Math.abs(j - LISTRAS / 2) == LISTRAS / 2 ? 0.05f : 0;
				trecho(pose, fila, j % 2 == 0 ? VERMELHO : CREME, a, altura(a) + beira, b, altura(b) + beira, q, 0.045f, w, luz);
			}
		}
	}

	private static float altura(float x) {
		return BAIXO + SOBE * (x / MEIA) * (x / MEIA);
	}

	/** Uma barra de {@code (x0, y0)} a {@code (x1, y1)} na profundidade {@code z}. */
	private static void trecho(PoseStack pose, SubmitNodeCollector fila, BlockState b, float x0, float y0, float x1, float y1, float z, float grossura,
			float largura, int luz) {
		final float dx = x1 - x0, dy = y1 - y0, comp = (float) Math.sqrt(dx * dx + dy * dy);
		pose.pushPose();
		pose.translate((x0 + x1) / 2, (y0 + y1) / 2, z);
		pose.mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
		pose.scale(comp * 1.03f, grossura, largura);
		pose.translate(-0.5f, -0.5f, -0.5f);
		fila.submitBlock(pose, b, luz, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	/** Um bloco no tamanho pedido, apoiado em (x, y, z) pelo meio da base. */
	private static void peca(PoseStack pose, SubmitNodeCollector fila, BlockState b, float x, float y, float z, float sx, float sy, float sz, float giro,
			float tomba, int luz) {
		pose.pushPose();
		pose.translate(x, y, z);
		pose.mulPose(Axis.YP.rotationDegrees(giro));
		pose.mulPose(Axis.ZP.rotationDegrees(tomba));
		pose.scale(sx, sy, sz);
		pose.translate(-0.5f, 0, -0.5f);
		fila.submitBlock(pose, b, luz, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}
}
