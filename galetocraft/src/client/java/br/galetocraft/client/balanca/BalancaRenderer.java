package br.galetocraft.client.balanca;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.balanca.BalancaBlock;
import br.galetocraft.balanca.BalancaMemoria;
import br.galetocraft.balanca.BalancaMemoria.Quadrinho;
import br.galetocraft.client.desafio.CopaRenderer;
import br.galetocraft.client.desafio.EscadaRenderer;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.galo.Peso;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que se mexe na balança: o tampo, que afunda, o ponteiro, uma volta a cada dez quilos, e o número que sobe com ele por cima do mostrador;
 * e o quadrinho, com o último recorde batido ali. O resto dela é o modelo do bloco.
 */
public final class BalancaRenderer implements BlockEntityRenderer<BalancaMemoria, BalancaRenderer.Estado> {
	private static final Identifier TEXTURA = GaletocraftMod.id("textures/entity/balanca.png");
	/** O meio do mostrador e do quadrinho, em pixels, contados do meio do bloco do estrado e do chão: os de ferramentas/gerar_balanca.py. */
	public static final double[] MOSTRADOR = { 16, 22.5 }, QUADRINHO = { 16, 10.5 };
	/** A frente do quadrinho e o lado de dentro da moldura, em blocos. */
	private static final float FRENTE = -3.06f / 16, LARGURA = 12 / 16f, RETRATO = 7 / 16f;
	/** Quanto pesa uma volta do ponteiro, em cem gramas. */
	private static final double VOLTA = 100;

	public static final class Estado extends BlockEntityRenderState {
		private @Nullable Quadrinho quadrinho;
		private boolean perto, naMira, emCima, parou;
		private double marca, afunda;
	}

	private final Font font;
	private final ModelPart tampo, ponteiro;

	public BalancaRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
		final MeshDefinition malha = new MeshDefinition();
		final double alto = BalancaBlock.TAMPO * 16;
		malha.getRoot().addOrReplaceChild("tampo", CubeListBuilder.create().texOffs(0, 0).addBox(-7, 0, -7, 14, 1, 14).texOffs(0, 16).addBox(-2, 1, -2, 4, 2, 4), PartPose.offset(0, (float) -alto, 0));
		malha.getRoot().addOrReplaceChild("ponteiro", CubeListBuilder.create().texOffs(18, 16).addBox(-0.5f, -5, -3.2f, 1, 5, 1).texOffs(24, 16).addBox(-1, -1, -3.3f, 2, 2, 1),
				PartPose.offset((float) MOSTRADOR[0], (float) -MOSTRADOR[1], 0));
		final ModelPart raiz = LayerDefinition.create(malha, 64, 32).bakeRoot();
		tampo = raiz.getChild("tampo");
		ponteiro = raiz.getChild("ponteiro");
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(BalancaMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		final double agora = e.getLevel() == null ? 0 : e.getLevel().getGameTime() + parcial;
		s.quadrinho = e.quadrinho();
		s.marca = e.marca(agora);
		s.afunda = e.afunda(agora);
		s.parou = e.parou(agora);
		s.perto = camera.closerThan(e.getBlockPos().getCenter(), CopaRenderer.PERTO);
		final Minecraft mc = Minecraft.getInstance();
		s.emCima = e.peso() > 0 && !mc.options.hideGui; // quem está com a tela dela aberta lê o peso na faixa
		s.naMira = false;
		if (mc.screen == null && !mc.options.hideGui && mc.hitResult instanceof BlockHitResult b) {
			final BlockState mirado = mc.level.getBlockState(b.getBlockPos());
			s.naMira = mirado.is(BalancaBlock.BALANCA) && BalancaBlock.estrado(b.getBlockPos(), mirado).equals(e.getBlockPos());
		}
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		pose.pushPose();
		EscadaRenderer.girar(e, pose);
		pose.translate(0.5, 0, 0.5);
		pose.scale(-1, -1, 1); // daqui em diante x é para a direita de quem olha e y para baixo, como em todo corpo do Minecraft
		pose.pushPose();
		pose.translate(0, e.afunda * BalancaBlock.AFUNDA, 0);
		fila.submitModelPart(tampo, pose, RenderTypes.entityCutout(TEXTURA), e.lightCoords, OverlayTexture.NO_OVERLAY, null);
		pose.popPose();
		pose.pushPose();
		pose.translate(MOSTRADOR[0] / 16, -MOSTRADOR[1] / 16, 0);
		pose.mulPose(Axis.ZP.rotation((float) (e.marca / VOLTA * Mth.TWO_PI)));
		pose.translate(-MOSTRADOR[0] / 16, MOSTRADOR[1] / 16, 0);
		fila.submitModelPart(ponteiro, pose, RenderTypes.entityCutout(TEXTURA), e.lightCoords, OverlayTexture.NO_OVERLAY, null);
		pose.popPose();
		if (e.perto) {
			pose.translate(QUADRINHO[0] / 16, -QUADRINHO[1] / 16, FRENTE);
			quadrinho(e, pose, fila);
		}
		pose.popPose();
		if (!e.emCima && !e.naMira)
			return;
		// por cima da crista, no meio do bloco da coluna
		final Direction lado = e.blockState.getValue(BlocoDoTerreiro.FACING).getCounterClockWise();
		final Vec3 onde = new Vec3(0.5 + lado.getStepX(), 2.02, 0.5 + lado.getStepZ());
		final Component texto = e.emCima ? Peso.texto((int) Math.max(0, Math.round(e.marca))).withStyle(e.parou ? ChatFormatting.GOLD : ChatFormatting.WHITE)
				: e.quadrinho == null ? Textos.t("balanca.nome") : Textos.t("balanca.placa", e.quadrinho.galeto(), e.quadrinho.dono(), Peso.texto(e.quadrinho.peso()));
		fila.submitNameTag(pose, onde, 0, texto, true, 15728880, 1, camera);
	}

	private void quadrinho(Estado e, PoseStack pose, SubmitNodeCollector fila) {
		if (e.quadrinho == null) {
			CopaRenderer.linha(font, e, pose, fila, Component.literal("kg"), 0, 0, 0.026f, LARGURA);
			return;
		}
		final float meio = RETRATO / 2, x = -LARGURA / 2, largo = LARGURA - RETRATO - 0.05f, cx = LARGURA / 2 - largo / 2 - 0.03f;
		fila.submitCustomGeometry(pose, RenderTypes.text(TelaBase.figuraId(e.quadrinho.especie())), (p, v) -> {
			v.addVertex(p, x, -meio, 0).setColor(-1).setUv(0, 0).setLight(e.lightCoords);
			v.addVertex(p, x, meio, 0).setColor(-1).setUv(0, 1).setLight(e.lightCoords);
			v.addVertex(p, x + RETRATO, meio, 0).setColor(-1).setUv(1, 1).setLight(e.lightCoords);
			v.addVertex(p, x + RETRATO, -meio, 0).setColor(-1).setUv(1, 0).setLight(e.lightCoords);
		});
		CopaRenderer.linha(font, e, pose, fila, Component.literal(e.quadrinho.maior() ? "▲" : "▼"), cx, -0.08f, 0.018f, largo);
		CopaRenderer.linha(font, e, pose, fila, Peso.texto(e.quadrinho.peso()), cx, 0.09f, 0.0115f, largo);
	}
}
