package br.galetocraft.client.tela;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Um item em 3D numa caixa da tela, do maior tamanho que couber: a mesma escultura que aparece na mão e no chão. O que é chapado (as penas)
 * balança de um lado para o outro, para nunca ficar de perfil.
 *
 * @param giro quantos graus ele virou
 */
public record ItemGirando(ItemStackRenderState item, Medida medida, float giro, int x0, int y0, int x1, int y1, float scale) implements PictureInPictureRenderState {
	/** De cima: um pouquinho, para se ver a tampa das coisas. */
	private static final float INCLINA = 20;
	private static final int CLARO = 15728880;
	/** O espaço que cada item ocupa; esquecido quando os modelos são recarregados. */
	private static final Map<Object, Medida> MEDIDAS = new HashMap<>();
	private static @Nullable Object modelos;

	/** @param meio o centro dele @param raio o quanto ele ocupa para os lados, girando @param alto a altura inteira @param chapado fino como uma folha */
	record Medida(Vector3f meio, float raio, float alto, boolean chapado) {
		static Medida de(ItemStackRenderState item) {
			final Vector3f de = new Vector3f(Float.MAX_VALUE), ate = new Vector3f(-Float.MAX_VALUE);
			item.visitExtents(p -> {
				de.min(p);
				ate.max(p);
			});
			if (de.x > ate.x)
				return new Medida(new Vector3f(), 0.5f, 1, false);
			final Vector3f meio = new Vector3f(de).add(ate).mul(0.5f);
			final float[] raio = { 0.01f };
			item.visitExtents(p -> raio[0] = Math.max(raio[0], Mth.sqrt(Mth.square(p.x() - meio.x) + Mth.square(p.z() - meio.z))));
			return new Medida(meio, raio[0], Math.max(0.01f, ate.y - de.y), ate.z - de.z < 0.16f * Math.max(ate.x - de.x, ate.y - de.y));
		}
	}

	static void registrar() {
		SpecialGuiElementRegistry.register(c -> new Desenho(c.vertexConsumers()));
	}

	/** Desenha o item no meio desta caixa. */
	static void desenhar(GuiGraphics g, ItemStack pilha, int x0, int y0, int x1, int y1) {
		desenhar(g, pilha, x0, y0, x1, y1, false);
	}

	/** @param deFrente não dá a volta: só balança, sem nunca mostrar as costas */
	static void desenhar(GuiGraphics g, ItemStack pilha, int x0, int y0, int x1, int y1, boolean deFrente) {
		final Minecraft mc = Minecraft.getInstance();
		if (pilha.isEmpty() || x1 <= x0 || y1 <= y0)
			return;
		final ItemStackRenderState item = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(item, pilha, ItemDisplayContext.GROUND, mc.level, null, 0);
		if (item.isEmpty())
			return;
		if (modelos != mc.getModelManager().getMissingBlockStateModel()) {
			modelos = mc.getModelManager().getMissingBlockStateModel();
			MEDIDAS.clear();
		}
		final Medida m = MEDIDAS.computeIfAbsent(java.util.List.of(pilha.getItem(), pilha.getComponentsPatch()), k -> Medida.de(item));
		final float t = (System.currentTimeMillis() % 3_600_000L) / 1000f, giro = deFrente ? 180 + 24 * Mth.sin(t * 1.1f) : m.chapado ? 34 * Mth.sin(t * 1.5f) : t * 42 % 360;
		final float seno = Mth.sin(INCLINA * Mth.DEG_TO_RAD), alto = m.alto * Mth.cos(INCLINA * Mth.DEG_TO_RAD) + 2 * m.raio * seno;
		g.guiRenderState.submitPicturesInPictureState(new ItemGirando(item, m, giro, x0, y0, x1, y1, Math.min((x1 - x0 - 2) / (2 * m.raio), (y1 - y0 - 2) / alto)));
	}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	public @Nullable ScreenRectangle bounds() {
		return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null);
	}

	private static final class Desenho extends PictureInPictureRenderer<ItemGirando> {
		private Desenho(MultiBufferSource.BufferSource fila) {
			super(fila);
		}

		@Override
		public Class<ItemGirando> getRenderStateClass() {
			return ItemGirando.class;
		}

		@Override
		protected String getTextureLabel() {
			return "galetocraft item";
		}

		@Override
		protected float getTranslateY(int altura, int escala) {
			return altura / 2f;
		}

		@Override
		protected void renderToTexture(ItemGirando i, PoseStack pose) {
			final Minecraft mc = Minecraft.getInstance();
			mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			pose.mulPose(Axis.XP.rotationDegrees(-INCLINA));
			pose.mulPose(Axis.YP.rotationDegrees(i.giro));
			pose.translate(-i.medida.meio.x, -i.medida.meio.y, -i.medida.meio.z);
			final FeatureRenderDispatcher desenho = mc.gameRenderer.getFeatureRenderDispatcher();
			i.item.submit(pose, desenho.getSubmitNodeStorage(), CLARO, OverlayTexture.NO_OVERLAY, 0);
			desenho.renderAllFeatures();
		}
	}
}
