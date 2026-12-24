package br.galetocraft.client.mestre;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Balao;
import br.galetocraft.client.gente.CorpoDeGente;
import br.galetocraft.client.gente.GenteRenderer;
import br.galetocraft.client.gente.ModeloDeGente;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.mestre.Acampamento;
import br.galetocraft.mestre.MestreEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Desenha o Mestre Elemental, cada um com o corpo e a roupa dele (ferramentas/gente_mestres.py), e
 * junto com ele o acampamento ({@link AcampamentoDesenho}).
 */
public class MestreRenderer extends GenteRenderer<MestreEntity, MestreRenderer.Estado, MestreRenderer.Modelo> {
	/** Quanto o corpo desce para a coxa encostar num assento de 0,45 bloco. */
	private static final float DESCE_SENTADO = 0.19f;
	/** Até onde o fogo ilumina quem está perto, em blocos. */
	private static final double LUZ_DO_FOGO = 7;
	/** Onde fica o que ele oferece: entre as mãos estendidas, em blocos. */
	private static final float NAS_MAOS = 1.22f, NA_FRENTE = 0.85f, TAMANHO = 0.72f;

	public static class Estado extends HumanoidRenderState {
		public String slug = "terreiro";
		/** Até onde vai a crista, o chapéu ou a copa dele, de pé, em blocos. */
		public float alto = 2;
		boolean sentado, tocando, acenando, aceso, oferecendo;
		final ItemStackRenderState presente = new ItemStackRenderState();
		/** Na estrada, com a cadeira dele nas costas ({@link CadeiraNasCostas}). */
		boolean comCadeira;
		Acampamento.Campo campo;
		/** Do Mestre até a fogueira. */
		Vec3 ateOFogo = Vec3.ZERO;
		int luz;
		/** O que ele está dizendo na cadeira (null = calado), o nome e a distância da câmera. */
		public List<FormattedCharSequence> fala;
		Component nome;
		double longe;

		/** De pé e calado, sem o acampamento: o retrato das telas. */
		public void paraRetrato() {
			sentado = tocando = acenando = aceso = oferecendo = false;
			campo = null;
			fala = null;
		}
	}

	/** O corpo do Mestre, com o jeito de sentar num tronco baixo e de dar adeus. */
	public static class Modelo extends CorpoDeGente<Estado> {
		Modelo(EntityRendererProvider.Context contexto, ModeloDeGente corpo) {
			super(contexto, corpo);
		}

		private void virar(String osso, float quanto) {
			final ModelPart p = osso(osso);
			if (p != null)
				p.xRot += quanto;
		}

		@Override
		public void setupAnim(Estado e) {
			super.setupAnim(e);
			levarNasCostas(!e.comCadeira && !(e.sentado && e.campo == null)); // a cadeira, nas costas ou atrás dele, ocupa o lugar
			if (e.sentado) {
				rightLeg.xRot = leftLeg.xRot = -0.98f;
				rightLeg.yRot = 0.16f;
				leftLeg.yRot = -0.16f;
				rightLeg.zRot = leftLeg.zRot = 0;
				virar("saia", -0.82f); // a saia vai com as coxas e a barra cai do joelho
				virar("saia_barra", 0.62f);
				if (!e.tocando)
					rightArm.xRot = -0.62f + Mth.sin(e.ageInTicks * 0.05f) * 0.03f;
				leftArm.xRot = -0.62f - Mth.sin(e.ageInTicks * 0.05f) * 0.03f;
				if (e.fala != null && !e.tocando) { // conversa com a mão
					rightArm.xRot = -1.05f + Mth.sin(e.ageInTicks * 0.32f) * 0.28f;
					rightArm.yRot = -0.25f + Mth.sin(e.ageInTicks * 0.21f) * 0.2f;
				}
			}
			if (e.acenando) {
				rightArm.xRot = -2.75f;
				rightArm.yRot = 0;
				rightArm.zRot = 0.35f + Mth.sin(e.ageInTicks * 0.45f) * 0.4f;
			}
			if (e.oferecendo) {
				rightArm.xRot = leftArm.xRot = -1.1f + Mth.sin(e.ageInTicks * 0.12f) * 0.04f;
				rightArm.yRot = -0.22f;
				leftArm.yRot = 0.22f;
				rightArm.zRot = leftArm.zRot = 0;
			}
		}
	}

	private static final Map<String, ModeloDeGente> CORPOS = new HashMap<>();
	private final Map<String, Modelo> corpos = new HashMap<>();

	/** Cada Mestre tem o corpo dele. */
	public static void registrarCorpos() {
		for (Aprendizado.Mestre m : Aprendizado.get().mestres())
			CORPOS.put(m.slug(), ModeloDeGente.registrar("mestre", m.slug()));
	}

	public MestreRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, new Modelo(contexto, CORPOS.get("terreiro")), 0.5f);
		CORPOS.forEach((slug, corpo) -> corpos.put(slug, new Modelo(contexto, corpo)));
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
		estado.alto = Math.max(1.9f, corpo(estado).alto());
		estado.sentado = mestre.sentado();
		estado.tocando = mestre.tocando();
		estado.acenando = mestre.acenando();
		estado.oferecendo = mestre.oferecendo();
		if (estado.oferecendo) { // na mão ele apareceria de perfil: vai desenhado à parte, de frente
			itemModelResolver.updateForLiving(estado.presente, mestre.getMainHandItem(), ItemDisplayContext.GUI, mestre);
			estado.getMainHandItemState().clear();
		}
		estado.comCadeira = CadeiraNasCostas.leva(mestre);
		// com a tela aberta, o balão ficaria aparecendo por trás dela
		final Component fala = Minecraft.getInstance().screen == null ? mestre.fala() : null;
		estado.fala = fala == null ? null : getFont().split(fala, Balao.LARGURA);
		estado.nome = mestre.getCustomName();
		estado.longe = Math.sqrt(estado.distanceToCameraSq);
		if (fala != null)
			estado.nameTag = null; // o nome já está no balão
		else if (mestre.campo() == null && Minecraft.getInstance().crosshairPickEntity != mestre)
			estado.nameTag = null; // nas cadeiras, na roda e na festa eles ficam lado a lado: só aparece o nome de quem se olha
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
	protected Modelo corpo(Estado estado) {
		return corpos.getOrDefault(estado.slug, model);
	}

	@Override
	public void submit(Estado estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(estado, pose, fila, camera);
		if (estado.fala != null)
			Balao.desenhar(getFont(), estado.nome, estado.fala, estado.alto - 0.1f - (estado.sentado ? DESCE_SENTADO : 0), estado.longe, pose, fila, camera);
		if (estado.oferecendo) {
			final float frente = estado.bodyRot * Mth.DEG_TO_RAD;
			pose.pushPose();
			pose.translate(-Mth.sin(frente) * NA_FRENTE, NAS_MAOS + 0.04f * Mth.sin(estado.ageInTicks * 0.12f), Mth.cos(frente) * NA_FRENTE);
			pose.mulPose(camera.orientation);
			pose.scale(TAMANHO, TAMANHO, TAMANHO);
			estado.presente.submit(pose, fila, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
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
	protected HumanoidModel.ArmPose pose(MestreEntity mestre, HumanoidArm braco) {
		return mestre.tocando() && braco == mestre.getMainArm() ? HumanoidModel.ArmPose.TOOT_HORN : super.pose(mestre, braco);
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
