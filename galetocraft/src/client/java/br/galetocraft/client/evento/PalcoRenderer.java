package br.galetocraft.client.evento;

import br.galetocraft.client.desafio.CopaRenderer;
import br.galetocraft.client.desafio.EscadaRenderer;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.evento.PalcoMemoria;
import br.galetocraft.evento.PalcoMemoria.Campeao;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A tábua do caixote de canto: a cara, o nome e o dono do galeto que ganhou o último concurso dali. */
public final class PalcoRenderer implements BlockEntityRenderer<PalcoMemoria, PalcoRenderer.Estado> {
	private static final float LARGURA = 0.82f, RETRATO = 0.3f;
	/** O meio da frente da tábua, com o caixote olhando para o norte. */
	private static final Vec3 TABUA = new Vec3(0.5, 0.25, -0.004);

	public static final class Estado extends BlockEntityRenderState {
		private Campeao campeao = Campeao.NINGUEM;
		private boolean perto, naMira;
	}

	private final Font font;

	public PalcoRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(PalcoMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.campeao = e.campeao();
		s.perto = camera.closerThan(e.getBlockPos().getCenter(), CopaRenderer.PERTO);
		final Minecraft mc = Minecraft.getInstance();
		s.naMira = mc.screen == null && !mc.options.hideGui && mc.hitResult instanceof BlockHitResult b && b.getBlockPos().equals(e.getBlockPos());
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (!e.perto)
			return;
		if (!e.campeao.vazio()) {
			pose.pushPose();
			EscadaRenderer.girar(e, pose);
			pose.translate(TABUA.x, TABUA.y, TABUA.z);
			pose.scale(-1, -1, 1);
			final float meio = RETRATO / 2, x = -LARGURA / 2, largo = LARGURA - RETRATO - 0.03f, cx = LARGURA / 2 - largo / 2;
			fila.submitCustomGeometry(pose, RenderTypes.text(TelaBase.figuraId(e.campeao.especie())), (p, v) -> {
				v.addVertex(p, x, -meio, 0).setColor(-1).setUv(0, 0).setLight(e.lightCoords);
				v.addVertex(p, x, meio, 0).setColor(-1).setUv(0, 1).setLight(e.lightCoords);
				v.addVertex(p, x + RETRATO, meio, 0).setColor(-1).setUv(1, 1).setLight(e.lightCoords);
				v.addVertex(p, x + RETRATO, -meio, 0).setColor(-1).setUv(1, 0).setLight(e.lightCoords);
			});
			CopaRenderer.linha(font, e, pose, fila, Component.literal(e.campeao.galeto()), cx, -0.06f, 0.0105f, largo);
			CopaRenderer.linha(font, e, pose, fila, Component.literal(e.campeao.dono()), cx, 0.065f, 0.0085f, largo);
			pose.popPose();
		}
		if (e.naMira)
			fila.submitNameTag(pose, new Vec3(0.5, 1.1, 0.5), 0, e.campeao.vazio() ? Textos.t("canto.nome") : Textos.t("canto.placa", e.campeao.pontos()), true, 15728880, 1, camera);
	}
}
