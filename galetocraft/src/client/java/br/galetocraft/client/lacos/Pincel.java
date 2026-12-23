package br.galetocraft.client.lacos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Desenha o mesmo cartão na tela e no ar: quadros, letras e figuras, em pontos, com y para baixo. */
public interface Pincel {
	void quadro(int x, int y, int w, int h, int cor);

	void texto(String t, int x, int y, int cor);

	/** Uma textura inteira, esticada nesta caixa. */
	void figura(Identifier textura, int x, int y, int w, int h);

	static Pincel naTela(GuiGraphics g, Font font) {
		return new Pincel() {
			@Override
			public void quadro(int x, int y, int w, int h, int cor) {
				g.fill(x, y, x + w, y + h, cor);
			}

			@Override
			public void texto(String t, int x, int y, int cor) {
				g.drawString(font, t, x, y, cor, false);
			}

			@Override
			public void figura(Identifier textura, int x, int y, int w, int h) {
				g.blit(RenderPipelines.GUI_TEXTURED, textura, x, y, 0, 0, w, h, w, h);
			}
		};
	}

	/** No mundo: cada pincelada numa ordem e um fio à frente da outra, para não piscarem no mesmo plano. */
	static Pincel noAr(PoseStack pose, SubmitNodeCollector desenho) {
		return new Pincel() {
			private static final int LUZ = 15728880;
			private int ordem;
			private float z;

			private void proxima() {
				ordem++;
				z += 0.04f;
			}

			private static void canto(PoseStack.Pose p, VertexConsumer v, float x, float y, float z, int cor, float u, float vv) {
				v.addVertex(p, x, y, z).setColor(cor).setUv(u, vv).setLight(LUZ);
			}

			@Override
			public void quadro(int x, int y, int w, int h, int cor) {
				proxima();
				final float fundo = z;
				desenho.order(ordem).submitCustomGeometry(pose, RenderTypes.textBackground(), (p, v) -> {
					canto(p, v, x, y, fundo, cor, 0, 0);
					canto(p, v, x, y + h, fundo, cor, 0, 1);
					canto(p, v, x + w, y + h, fundo, cor, 1, 1);
					canto(p, v, x + w, y, fundo, cor, 1, 0);
				});
			}

			@Override
			public void texto(String t, int x, int y, int cor) {
				proxima();
				pose.pushPose();
				pose.translate(0, 0, z);
				desenho.order(ordem).submitText(pose, x, y, Component.literal(t).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LUZ, cor, 0, 0);
				pose.popPose();
			}

			@Override
			public void figura(Identifier textura, int x, int y, int w, int h) {
				proxima();
				final float fundo = z;
				desenho.order(ordem).submitCustomGeometry(pose, RenderTypes.text(textura), (p, v) -> {
					canto(p, v, x, y, fundo, -1, 0, 0);
					canto(p, v, x, y + h, fundo, -1, 0, 1);
					canto(p, v, x + w, y + h, fundo, -1, 1, 1);
					canto(p, v, x + w, y, fundo, -1, 1, 0);
				});
			}
		};
	}
}
