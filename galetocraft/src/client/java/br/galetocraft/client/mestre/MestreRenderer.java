package br.galetocraft.client.mestre;

import com.mojang.blaze3d.vertex.PoseStack;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mestre.Acampamento;
import br.galetocraft.mestre.MestreEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Desenha o Mestre Elemental com o modelo humano do jogo e a aparência de cada um (textures/entity/mestre/&lt;id&gt;.png), e
 * junto com ele o acampamento ({@link AcampamentoDesenho}).
 */
public class MestreRenderer extends HumanoidMobRenderer<MestreEntity, MestreRenderer.Estado, MestreRenderer.Modelo> {
	/** Quanto o corpo desce para a coxa encostar num assento de 0,45 bloco. */
	private static final float DESCE_SENTADO = 0.19f;
	/** Até onde o fogo ilumina quem está perto, em blocos. */
	private static final double LUZ_DO_FOGO = 7;

	public static class Estado extends HumanoidRenderState {
		public String slug = "terreiro";
		boolean sentado, tocando, acenando, aceso;
		/** Na estrada, com a cadeira dele nas costas ({@link CadeiraNasCostas}). */
		boolean comCadeira;
		Acampamento.Campo campo;
		/** Do Mestre até a fogueira. */
		Vec3 ateOFogo = Vec3.ZERO;
		int luz;
	}

	/** O corpo humano do jogo, com o jeito de sentar num tronco baixo e de dar adeus. */
	public static class Modelo extends HumanoidModel<Estado> {
		Modelo(ModelPart raiz) {
			super(raiz);
		}

		@Override
		public void setupAnim(Estado e) {
			super.setupAnim(e);
			if (e.sentado) {
				rightLeg.xRot = leftLeg.xRot = -0.98f;
				rightLeg.yRot = 0.16f;
				leftLeg.yRot = -0.16f;
				rightLeg.zRot = leftLeg.zRot = 0;
				if (!e.tocando)
					rightArm.xRot = -0.62f + Mth.sin(e.ageInTicks * 0.05f) * 0.03f;
				leftArm.xRot = -0.62f - Mth.sin(e.ageInTicks * 0.05f) * 0.03f;
			}
			if (e.acenando) {
				rightArm.xRot = -2.75f;
				rightArm.yRot = 0;
				rightArm.zRot = 0.35f + Mth.sin(e.ageInTicks * 0.45f) * 0.4f;
			}
		}
	}

	public MestreRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, new Modelo(contexto.bakeLayer(ModelLayers.PLAYER)), 0.5f);
		addLayer(new CadeiraNasCostas(this));
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(MestreEntity mestre, Estado estado, float tick) {
		super.extractRenderState(mestre, estado, tick);
		estado.slug = mestre.slug();
		estado.sentado = mestre.sentado();
		estado.tocando = mestre.tocando();
		estado.acenando = mestre.acenando();
		estado.comCadeira = CadeiraNasCostas.leva(mestre);
		estado.campo = mestre.campoAVista();
		if (estado.campo == null)
			return;
		estado.aceso = mestre.fogoAceso();
		estado.ateOFogo = estado.campo.fogo().subtract(estado.x, estado.y, estado.z);
		final BlockPos p = estado.campo.fogueira();
		estado.luz = LightTexture.pack(Math.max(estado.aceso ? 13 : 0, mestre.level().getBrightness(LightLayer.BLOCK, p)),
				mestre.level().getBrightness(LightLayer.SKY, p));
	}

	@Override
	public void submit(Estado estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(estado, pose, fila, camera);
		if (estado.campo == null)
			return;
		pose.pushPose();
		pose.translate(estado.ateOFogo.x, estado.ateOFogo.y, estado.ateOFogo.z);
		AcampamentoDesenho.desenhar(estado.campo, estado.aceso, estado.luz, pose, fila);
		pose.popPose();
	}

	@Override
	protected void setupRotations(Estado estado, PoseStack pose, float giro, float escala) {
		super.setupRotations(estado, pose, giro, escala);
		if (estado.sentado)
			pose.translate(0, -DESCE_SENTADO, 0);
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(MestreEntity mestre, HumanoidArm braco) {
		return mestre.tocando() && braco == mestre.getMainArm() ? HumanoidModel.ArmPose.TOOT_HORN : super.getArmPose(mestre, braco);
	}

	/** O fogo ilumina quem senta em volta dele. */
	@Override
	protected int getBlockLightLevel(MestreEntity mestre, BlockPos p) {
		final int luz = super.getBlockLightLevel(mestre, p);
		if (!mestre.fogoAceso())
			return luz;
		final double d = mestre.campo().fogo().distanceTo(mestre.position());
		return Math.max(luz, (int) Math.round(14 * (1 - d / LUZ_DO_FOGO * 0.6)) * (d < LUZ_DO_FOGO ? 1 : 0));
	}

	/** O acampamento aparece mesmo quando o Mestre está fora da vista. */
	@Override
	protected AABB getBoundingBoxForCulling(MestreEntity mestre) {
		final AABB dele = super.getBoundingBoxForCulling(mestre);
		final Acampamento.Campo c = mestre.campoAVista();
		return c == null ? dele : dele.minmax(c.caixa());
	}

	@Override
	public Identifier getTextureLocation(Estado estado) {
		return GaletocraftMod.id("textures/entity/mestre/" + estado.slug + ".png");
	}
}
