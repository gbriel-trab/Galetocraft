package br.galetocraft.client.foto;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.desafio.EscadaRenderer;
import br.galetocraft.foto.PanoMemoria;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A pintura do pano do fotógrafo: a terra do povo dali desce do rolo e continua no chão, debaixo do tapete, para quem posa não ter um risco
 * atrás dos pés. A armação é o modelo do bloco (ferramentas/gerar_fotografo.py).
 */
public final class PanoRenderer implements BlockEntityRenderer<PanoMemoria, PanoRenderer.Estado> {
	/** A largura do pano e o alto dele, do chão ao rolo, em pontos (16 por bloco); e a face da lona, contada do meio do bloco para trás. */
	public static final int LARGO = 42, ALTO = 42;
	public static final double LONA = 1;
	/** Até onde ele vai pelo chão, em pontos, contados da lona. */
	private static final int NO_CHAO = 24;
	/** Que parte da pintura aparece de lado a lado, e em que altura dela o pano dobra para o chão. */
	private static final float DE = 20 / 160f, ATE = 140 / 160f, DOBRA = 98 / 120f;

	public static final class Estado extends BlockEntityRenderState {
		private @Nullable Identifier pintura;
	}

	public PanoRenderer(BlockEntityRendererProvider.Context contexto) {}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(PanoMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.pintura = e.fundo().isEmpty() ? null : pintura(e.fundo());
	}

	/** A terra pintada, à luz do dia. */
	public static Identifier pintura(String fundo) {
		return GaletocraftMod.id("textures/gui/foto/fundo/" + fundo + "_dia.png");
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.pintura == null)
			return;
		pose.pushPose();
		EscadaRenderer.girar(e, pose);
		pose.translate(0.5, 0, 0.5);
		pose.scale(-1, -1, 1); // x para a direita de quem olha, y para baixo; o chão do pano está um bloco abaixo deste
		final float x = LARGO / 32f, fundo = (float) (LONA - 0.15) / 16, chao = 1 - 0.3f / 16, alto = 1 - ALTO / 16f, frente = fundo - NO_CHAO / 16f;
		final int luz = e.lightCoords;
		fila.submitCustomGeometry(pose, RenderTypes.text(e.pintura), (p, v) -> {
			canto(p, v, -x, alto, fundo, DE, 0, luz);
			canto(p, v, -x, chao, fundo, DE, DOBRA, luz);
			canto(p, v, x, chao, fundo, ATE, DOBRA, luz);
			canto(p, v, x, alto, fundo, ATE, 0, luz);
			canto(p, v, -x, chao, fundo, DE, DOBRA, luz);
			canto(p, v, -x, chao, frente, DE, 1, luz);
			canto(p, v, x, chao, frente, ATE, 1, luz);
			canto(p, v, x, chao, fundo, ATE, DOBRA, luz);
		});
		pose.popPose();
	}

	private static void canto(PoseStack.Pose p, VertexConsumer v, float x, float y, float z, float u, float w, int luz) {
		v.addVertex(p, x, y, z).setColor(-1).setUv(u, w).setLight(luz);
	}
}
