package br.galetocraft.client.corrida;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.desafio.CopaRenderer;
import br.galetocraft.client.gente.ModeloDeGente;
import br.galetocraft.client.gente.ModeloDeGente.Balanco;
import br.galetocraft.corrida.PorteiraBlock;
import br.galetocraft.corrida.PorteiraMemoria;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O arco da porteira: os mastros, que descem até o chão de cada lado, o pano na cor que a pessoa escolheu, balançando, e o número na
 * medalha. A 1 leva a faixa quadriculada, e a próxima de quem corre acende os lampiões e um facho que se vê de longe. Nada disso tem corpo.
 */
public final class PorteiraRenderer implements BlockEntityRenderer<PorteiraMemoria, PorteiraRenderer.Estado> {
	private static final Identifier TEXTURA = GaletocraftMod.id("textures/entity/corrida/porteira.png"), SETA = GaletocraftMod.id("textures/entity/corrida/seta.png");
	/** Do meio aos mastros, onde fica a medalha e quanto a crista sobe na largada: os de ferramentas/gerar_porteira.py, em pixels. */
	public static final int MASTRO = 34, MEDALHA = 85, FAIXA = 6;
	/** Até quantos blocos abaixo da chapa um mastro procura o chão. */
	private static final int FUNDO = 8;
	private static final int FACHO = 0xFFFFC861;

	private static final String[] FIRMES = { "mastros", "travessa", "medalha" }, PANOS = { "tinta_pano0", "tinta_pano1", "tinta_pano2", "tinta_pano3", "tinta_flamula0", "tinta_flamula1" };
	private static ModeloDeGente modelo;

	public static final class Estado extends BlockEntityRenderState {
		private int numero, cor;
		private float giro, rumo, hora;
		private boolean acesa;
		/** Quanto o chão está abaixo da chapa ao pé de cada mastro, em blocos. */
		private final float[] desce = new float[2];
	}

	private final Font font;
	private final ModelPart raiz;

	public PorteiraRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
		raiz = contexto.bakeLayer(modelo.lugar());
	}

	/** Na inicialização do cliente, antes de os desenhos se montarem. */
	public static void registrarModelo() {
		modelo = ModeloDeGente.registrar("corrida", "porteira");
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	/** Ela tem seis blocos de altura: aparece mesmo quando o bloco da chapa está fora da vista. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 192;
	}

	@Override
	public void extractRenderState(PorteiraMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		final Level mundo = e.getLevel();
		s.numero = e.numero();
		s.cor = e.cor().getTextureDiffuseColor();
		s.giro = e.getBlockState().getValue(PorteiraBlock.GIRO) * 22.5f;
		s.rumo = e.rumo();
		s.hora = mundo == null ? 0 : mundo.getGameTime() % 24000 + parcial;
		s.acesa = e.getBlockPos().equals(CorridaNaTela.proxima());
		if (mundo == null)
			return;
		final int luz = LevelRenderer.getLightColor(mundo, e.getBlockPos().above(2));
		s.lightCoords = s.acesa ? LightTexture.pack(Math.max(13, LightTexture.block(luz)), LightTexture.sky(luz)) : luz; // a da vez aparece de noite, com os lampiões
		for (int i = 0; i < 2; i++)
			s.desce[i] = desce(mundo, e.getBlockPos(), Vec3.atBottomCenterOf(e.getBlockPos()).add(Vec3.directionFromRotation(0, s.giro - 90).scale((i == 0 ? -1 : 1) * MASTRO / 16.0)));
	}

	private static float desce(Level mundo, BlockPos chapa, Vec3 pe) {
		for (int d = 0; d <= FUNDO; d++) {
			final BlockPos b = BlockPos.containing(pe.x, chapa.getY() - d, pe.z);
			final VoxelShape f = mundo.getBlockState(b).getCollisionShape(mundo, b);
			if (!f.isEmpty())
				return Math.max(0, d - (float) f.max(Direction.Axis.Y));
		}
		return FUNDO;
	}

	private void parte(String nome, int cor, Estado e, PoseStack pose, SubmitNodeCollector fila, int luz) {
		fila.submitModelPart(raiz.getChild(nome), pose, RenderTypes.entityCutoutNoCull(TEXTURA), luz, OverlayTexture.NO_OVERLAY, null, false, false, cor, null, 0);
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.acesa)
			BeaconRenderer.submitBeaconBeam(pose, fila, BeaconRenderer.BEAM_LOCATION, 1, e.hora, 7, 40, FACHO, 0.08f, 0.14f);
		if (e.numero > 0)
			seta(e, pose, fila);
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - e.giro));
		pose.scale(-1, -1, 1); // daqui em diante x é para a direita de quem olha e y para baixo, como em todo corpo do Minecraft
		pose.pushPose();
		pose.translate(0, -1.5, 0);
		for (String nome : FIRMES)
			parte(nome, -1, e, pose, fila, e.lightCoords);
		parte("tinta_mastros", e.cor, e, pose, fila, e.lightCoords);
		for (String nome : PANOS)
			pano(nome, e, pose, fila);
		if (e.numero == 1)
			parte("largada", -1, e, pose, fila, e.lightCoords);
		if (e.acesa)
			parte("lampiao", -1, e, pose, fila, LightTexture.FULL_BRIGHT);
		pose.translate(0, e.numero == 1 ? -FAIXA / 16f : 0, 0);
		parte("crista", -1, e, pose, fila, e.lightCoords);
		pose.popPose();
		for (int i = 0; i < 2; i++)
			for (int d = 0; d < e.desce[i]; d++) {
				pose.pushPose();
				pose.translate((i == 0 ? -1 : 1) * MASTRO / 16f, d - 1.5, 0);
				parte("estaca", -1, e, pose, fila, e.lightCoords);
				pose.popPose();
			}
		if (e.numero > 0)
			for (int lado = 0; lado < 2; lado++) {
				pose.pushPose();
				pose.mulPose(Axis.YP.rotationDegrees(180 * lado));
				pose.translate(0, -MEDALHA / 16f, -1.4f / 16);
				CopaRenderer.linha(font, e, pose, fila, Component.literal(String.valueOf(e.numero)), 0, 0, 0.125f, 1.05f);
				pose.popPose();
			}
		pose.popPose();
	}

	/** Um pano preso por cima (ou uma flâmula, pelo mastro) balança no vento dele. */
	private void pano(String nome, Estado e, PoseStack pose, SubmitNodeCollector fila) {
		final ModelPart p = raiz.getChild(nome);
		pose.pushPose();
		pose.translate(p.x / 16, p.y / 16, 0);
		for (Balanco b : modelo.balancos())
			if (b.osso().equals(nome)) {
				final float t = e.hora * b.ritmo() + b.fase() + (e.blockPos.getX() + e.blockPos.getZ()) * 0.35f, rajada = Math.max(0, Mth.sin(t * 0.23f)) * b.vento();
				pose.mulPose((b.eixo() == 'x' ? Axis.XP : Axis.YP).rotationDegrees(Mth.sin(t) * b.quanto() + (Mth.sin(t * 2.7f) * 0.4f + 0.6f) * rajada));
			}
		pose.translate(-p.x / 16, -p.y / 16, 0);
		parte(nome, e.cor, e, pose, fila, e.lightCoords);
		pose.popPose();
	}

	/** Na chapa, a seta para a porteira seguinte. */
	private static void seta(Estado e, PoseStack pose, SubmitNodeCollector fila) {
		pose.pushPose();
		pose.translate(0.5, 1.2 / 16, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - e.rumo));
		final float l = 5.5f / 16;
		fila.submitCustomGeometry(pose, RenderTypes.text(SETA), (p, v) -> {
			v.addVertex(p, -l, 0, -l).setColor(-1).setUv(0, 0).setLight(e.lightCoords);
			v.addVertex(p, -l, 0, l).setColor(-1).setUv(0, 1).setLight(e.lightCoords);
			v.addVertex(p, l, 0, l).setColor(-1).setUv(1, 1).setLight(e.lightCoords);
			v.addVertex(p, l, 0, -l).setColor(-1).setUv(1, 0).setLight(e.lightCoords);
		});
		pose.popPose();
	}
}
