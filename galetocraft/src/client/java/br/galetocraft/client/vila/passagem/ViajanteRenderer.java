package br.galetocraft.client.vila.passagem;

import br.galetocraft.client.gente.CorpoDeGente;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.passagem.ViajanteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Desenha quem está de passagem: montado no galeto, remando na popa da canoa ou a pé com a barraca enrolada nas costas. */
public final class ViajanteRenderer extends PovoRenderer {
	/** O lugar de quem rema, em blocos: a altura do assento e quanto ele fica para a popa. */
	private static final float ASSENTO = -2 / 16f, POPA = 15 / 16f;
	/** Até onde a cabeça vira sem o corpo ir junto, montado. */
	private static final float OLHA = 75;

	private static final class Viajante extends Estado {
		boolean montado, naCanoa, trouxa;
		/** Sentada de lado para quem fica, ela acena com o braço que se vê. */
		boolean acenaEsquerdo;
		final Peca.Estado peca = new Peca.Estado();

		@Override
		protected void ajeitar(Modelo corpo) {
			if (montado) {
				pernas(corpo, -66, 22, 5);
				bracos(corpo, -40, -10, -40, 10);
			} else if (naCanoa) {
				final float vai = Mth.sin((peca.remada - 0.5f) * Mth.TWO_PI) * peca.forca * 17;
				pernas(corpo, -56, 9, 0);
				bracos(corpo, -50 + vai, -10, -40 + vai * 0.7f, 20);
				corpo.virar("saia", -0.82f);
				corpo.virar("saia_barra", 0.62f);
				corpo.virar("avental", -0.70f);
			}
			if (acenaEsquerdo)
				CorpoDeGente.acenar(corpo.leftArm, ageInTicks, yRot);
		}

		private static void pernas(Modelo m, float sobe, float abre, float tomba) {
			m.rightLeg.xRot = m.leftLeg.xRot = sobe * Mth.DEG_TO_RAD;
			m.leftLeg.yRot = -(m.rightLeg.yRot = abre * Mth.DEG_TO_RAD);
			m.leftLeg.zRot = -(m.rightLeg.zRot = tomba * Mth.DEG_TO_RAD);
		}

		private static void bracos(Modelo m, float direito, float giraDireito, float esquerdo, float giraEsquerdo) {
			m.rightArm.xRot = direito * Mth.DEG_TO_RAD;
			m.rightArm.yRot = giraDireito * Mth.DEG_TO_RAD;
			m.leftArm.xRot = esquerdo * Mth.DEG_TO_RAD;
			m.leftArm.yRot = giraEsquerdo * Mth.DEG_TO_RAD;
		}
	}

	/** A barraca enrolada, presa nas costas. */
	private static final class Trouxa extends RenderLayer<Estado, Modelo> {
		private final Peca barraca;

		Trouxa(RenderLayerParent<Estado, Modelo> pai, EntityRendererProvider.Context contexto) {
			super(pai);
			this.barraca = new Peca(contexto, Peca.BARRACA);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, Estado e, float giro, float inclina) {
			if (e instanceof Viajante v && v.trouxa)
				barraca.noCorpo(v.peca, "barraca_" + e.quem.substring(0, e.quem.lastIndexOf('_')), null, pose, fila, luz, e.outlineColor);
		}
	}

	private final Peca canoa;

	public ViajanteRenderer(EntityRendererProvider.Context contexto) {
		super(contexto);
		this.canoa = new Peca(contexto, Peca.CANOA);
		addLayer(new Trouxa(this, contexto));
	}

	@Override
	public Estado createRenderState() {
		return new Viajante();
	}

	@Override
	public void extractRenderState(PovoEntity pessoa, Estado estado, float tick) {
		super.extractRenderState(pessoa, estado, tick);
		if (!(estado instanceof Viajante e) || !(pessoa instanceof ViajanteEntity v))
			return;
		e.naCanoa = v.naCanoa();
		e.trouxa = v.comTrouxa();
		e.montado = v.getVehicle() instanceof GaloEntity;
		// no galeto e na canoa a mala e o remo já estão desenhados; no chão, a mala do mascate está aberta na frente dele
		e.semCarga = e.montado || e.naCanoa || e.trouxa || v.noPosto() && v.oficio() == Oficio.MASCATE;
		e.peca.idade = e.ageInTicks;
		e.peca.passos = e.walkAnimationPos;
		e.peca.andando = Math.min(1, e.walkAnimationSpeed);
		if (e.trouxa)
			e.peca.some = Peca.SO_A_TROUXA;
		if (v.getVehicle() instanceof GaloEntity g) { // sentado reto na sela, sobe e desce com o passo
			final float cabeca = e.bodyRot + e.yRot;
			e.y += g.balanco;
			e.bodyRot = Mth.rotLerp(tick, g.yBodyRotO, g.yBodyRot);
			e.yRot = Mth.clamp(Mth.wrapDegrees(cabeca - e.bodyRot), -OLHA, OLHA);
		}
		e.acenaEsquerdo = e.acenando && (e.montado || e.naCanoa) && e.yRot < 0;
		e.acenando &= !e.acenaEsquerdo;
		if (e.naCanoa) {
			e.peca.remada = Mth.frac(e.ageInTicks / ViajanteEntity.REMADA);
			e.peca.forca = v.remo(tick);
			e.peca.andando = e.peca.forca;
			e.walkAnimationSpeed = 0;
			e.desvio = Vec3.directionFromRotation(0, e.bodyRot).scale(-POPA).add(0, ASSENTO, 0);
			if (e.nameTagAttachment != null)
				e.nameTagAttachment = e.desvio.add(0, e.alto - 0.1, 0);
		}
	}

	@Override
	public void submit(Estado estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(estado, pose, fila, camera);
		if (!(estado instanceof Viajante e) || !e.naCanoa)
			return;
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(180 - e.bodyRot));
		boiar(e, pose);
		canoa.noModelo(e.peca, "canoa", Peca.CANOA_ACESA, pose, fila, e.lightCoords, e.outlineColor);
		pose.popPose();
	}

	/** A água nunca está parada: a canoa sobe, desce e tomba um tico, com quem está nela. */
	private static void boiar(Viajante e, PoseStack pose) {
		final float t = e.ageInTicks;
		pose.translate(0, Mth.sin(t * 0.07f) * 0.02f, 0);
		pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.055f) * 1.4f));
		pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 0.041f) * 0.9f));
	}

	@Override
	protected void setupRotations(Estado estado, PoseStack pose, float giro, float escala) {
		super.setupRotations(estado, pose, giro, escala);
		if (estado instanceof Viajante e && e.naCanoa) {
			boiar(e, pose);
			pose.translate(0, ASSENTO, POPA);
			// o corpo vai e volta com o remo
			pose.mulPose(Axis.XP.rotationDegrees(-3.5f * Mth.sin((e.peca.remada - 0.5f) * Mth.TWO_PI) * e.peca.forca));
		}
	}

	@Override
	protected float getShadowRadius(Estado e) {
		return e instanceof Viajante v && (v.montado || v.naCanoa) ? 0 : super.getShadowRadius(e);
	}

	@Override
	protected AABB getBoundingBoxForCulling(PovoEntity pessoa) {
		final AABB dela = super.getBoundingBoxForCulling(pessoa);
		return pessoa instanceof ViajanteEntity v && v.naCanoa() ? dela.inflate(2, 0.8, 2) : dela.inflate(0.4, 0.3, 0.4);
	}
}
