package br.galetocraft.client.desafio;

import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.desafio.CopaBlock;
import br.galetocraft.desafio.CopaMemoria;
import br.galetocraft.desafio.TacaBlock.Gravado;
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
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A plaqueta da chave da Copa: o nome dela ou, depois da primeira, quem ganhou por último ali e o galeto do último golpe. */
public final class CopaRenderer implements BlockEntityRenderer<CopaMemoria, CopaRenderer.Estado> {
	/** De mais longe a letra vira um borrão. */
	public static final double PERTO = 24;
	private static final int TINTA = 0xFF3A2216;
	private static final float LARGURA = 1.4f, RETRATO = 0.34f;
	/** O meio da frente da plaqueta, a partir do bloco do meio, com ele olhando para o norte. */
	private static final Vec3 PLAQUETA = new Vec3(0.5, -0.775, 0.294);

	public static final class Estado extends BlockEntityRenderState {
		private Gravado campeao = Gravado.NINGUEM;
		private boolean perto, naMira;
	}

	private final Font font;

	public CopaRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(CopaMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.campeao = e.campeao();
		s.perto = camera.closerThan(e.getBlockPos().getCenter(), PERTO);
		final Minecraft mc = Minecraft.getInstance();
		s.naMira = false;
		if (mc.screen == null && !mc.options.hideGui && mc.hitResult instanceof BlockHitResult b) {
			final BlockState mirado = mc.level.getBlockState(b.getBlockPos());
			s.naMira = mirado.is(CopaBlock.COPA) && CopaBlock.meio(b.getBlockPos(), mirado).equals(e.getBlockPos());
		}
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (!e.perto)
			return;
		pose.pushPose();
		EscadaRenderer.girar(e, pose);
		pose.translate(PLAQUETA.x, PLAQUETA.y, PLAQUETA.z);
		pose.scale(-1, -1, 1);
		if (e.campeao.vazio())
			linha(font, e, pose, fila, Textos.t("copa.nome"), 0, 0, 0.0135f, LARGURA - 0.25f); // longe da palha das pontas
		else {
			final float meio = RETRATO / 2, x = -LARGURA / 2, largo = LARGURA - RETRATO - 0.05f;
			fila.submitCustomGeometry(pose, RenderTypes.text(TelaBase.figuraId(e.campeao.especie())), (p, v) -> {
				v.addVertex(p, x, -meio, 0).setColor(-1).setUv(0, 0).setLight(e.lightCoords);
				v.addVertex(p, x, meio, 0).setColor(-1).setUv(0, 1).setLight(e.lightCoords);
				v.addVertex(p, x + RETRATO, meio, 0).setColor(-1).setUv(1, 1).setLight(e.lightCoords);
				v.addVertex(p, x + RETRATO, -meio, 0).setColor(-1).setUv(1, 0).setLight(e.lightCoords);
			});
			final float cx = LARGURA / 2 - largo / 2;
			linha(font, e, pose, fila, Component.literal("★ " + e.campeao.dono()), cx, -0.068f, 0.0125f, largo);
			linha(font, e, pose, fila, Component.literal(e.campeao.galeto()), cx, 0.075f, 0.0105f, largo);
		}
		pose.popPose();
		if (e.naMira)
			fila.submitNameTag(pose, new Vec3(0.5, 2.2, 0.5), 0, e.campeao.vazio() ? Textos.t("copa.nome") : Textos.t("copa.placa", e.campeao.dono(), e.campeao.galeto()), true, 15728880, 1, camera);
	}

	/** Uma linha com o meio neste ponto, encolhida só se for comprida demais. */
	public static void linha(Font font, BlockEntityRenderState e, PoseStack pose, SubmitNodeCollector fila, Component texto, float x, float y, float maior, float largura) {
		final FormattedCharSequence l = texto.getVisualOrderText();
		final float letra = Math.min(maior, largura / font.width(l));
		pose.pushPose();
		pose.translate(x, y, 0);
		pose.scale(letra, letra, letra);
		fila.submitText(pose, -font.width(l) / 2f + 0.5f, -3.5f, l, false, Font.DisplayMode.POLYGON_OFFSET, e.lightCoords, TINTA, 0, 0);
		pose.popPose();
	}
}
