package br.galetocraft.client.galista;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Balao;
import br.galetocraft.client.gente.CorpoDeGente;
import br.galetocraft.client.gente.GenteRenderer;
import br.galetocraft.client.gente.ModeloDeGente;
import br.galetocraft.client.tela.TelaConversa;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.GalistaEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Desenha o galista de passagem e o balão do que ele está dizendo. Os de sempre têm as peças deles ({@link GalistaModelo}); quem vem de
 * um povo do mundo, o corpo e a roupa da gente de lá.
 */
public class GalistaRenderer extends GenteRenderer<GalistaEntity, GalistaRenderer.Estado, HumanoidModel<GalistaRenderer.Estado>> {
	private static final ModelLayerLocation CORPO = new ModelLayerLocation(GaletocraftMod.id("galista"), "main"),
			CORPO_FINO = new ModelLayerLocation(GaletocraftMod.id("galista"), "slim"), CABACA = new ModelLayerLocation(GaletocraftMod.id("galista"), "cabaca");
	/** Até onde vai o chapéu dos de sempre, em blocos, na altura de um jogador. */
	private static final float CHAPEU = 2.226f;

	public static class Estado extends HumanoidRenderState {
		public Aparencia aparencia = Aparencia.VAQUEIRO;
		/** O desenho de quem vem de um povo do mundo ("povos/estepe_3"); vazio = um dos de sempre. */
		String doMundo = "";
		/** Até onde vai o chapéu, em blocos. */
		public float alto;
		/** Quanto a cabaça já subiu à boca e quanto ele gesticula, de 0 a 1. */
		public float gole, gesto;
		/** O que ele está dizendo, já quebrado em linhas (null = calado), e o nome dele. */
		public List<FormattedCharSequence> fala;
		public Component nome;
		double longe;

		boolean bebendo() {
			return gole > 0.02f;
		}
	}

	/** Quem vem de um povo do mundo. */
	private static final class DoMundo extends CorpoDeGente<Estado> {
		DoMundo(EntityRendererProvider.Context contexto, ModeloDeGente corpo) {
			super(contexto, corpo);
		}

		@Override
		public void setupAnim(Estado e) {
			super.setupAnim(e);
			GalistaModelo.gestos(this, e);
		}
	}

	/** A cabaça na mão de quem vem de um povo do mundo; a dos de sempre já é uma peça do corpo deles. */
	private static final class Cabaca extends RenderLayer<Estado, HumanoidModel<Estado>> {
		private static final Identifier FOLHA = GaletocraftMod.id("textures/entity/galista/vaqueiro.png");
		private final ModelPart cabaca;

		Cabaca(RenderLayerParent<Estado, HumanoidModel<Estado>> pai, ModelPart cabaca) {
			super(pai);
			this.cabaca = cabaca;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, Estado e, float giro, float inclina) {
			if (e.doMundo.isEmpty() || !e.bebendo())
				return;
			pose.pushPose();
			getParentModel().root().translateAndRotate(pose);
			getParentModel().rightArm.translateAndRotate(pose);
			fila.submitModelPart(cabaca, pose, RenderTypes.entityCutoutNoCull(FOLHA), luz, OverlayTexture.NO_OVERLAY, null);
			pose.popPose();
		}
	}

	private final EntityRendererProvider.Context contexto;
	private final HumanoidModel<Estado> largo, fino;
	private final Map<String, DoMundo> doMundo = new HashMap<>();

	public GalistaRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, new GalistaModelo(contexto.bakeLayer(CORPO)), 0.5f);
		this.contexto = contexto;
		this.largo = model;
		this.fino = new GalistaModelo(contexto.bakeLayer(CORPO_FINO));
		addLayer(new Cabaca(this, contexto.bakeLayer(CABACA)));
	}

	public static void registrarCorpos() {
		EntityModelLayerRegistry.registerModelLayer(CORPO, () -> GalistaModelo.criar(false));
		EntityModelLayerRegistry.registerModelLayer(CORPO_FINO, () -> GalistaModelo.criar(true));
		EntityModelLayerRegistry.registerModelLayer(CABACA, GalistaModelo::criarCabaca);
	}

	@Override
	protected HumanoidModel<Estado> corpo(Estado e) {
		if (!e.doMundo.isEmpty())
			return doMundo.computeIfAbsent(e.doMundo, quem -> new DoMundo(contexto, PovoRenderer.modelo(quem)));
		return e.aparencia == Aparencia.TROPEIRA || e.aparencia == Aparencia.MADRINHA ? fino : largo;
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(GalistaEntity g, Estado e, float tick) {
		super.extractRenderState(g, e, tick);
		final ModeloDeGente doPovo = PovoRenderer.modelo(PovoRenderer.doMundo(g.cara()));
		e.aparencia = g.aparencia();
		e.doMundo = doPovo == null ? "" : PovoRenderer.doMundo(g.cara());
		e.alto = doPovo == null ? altura(e.aparencia) * CHAPEU : doPovo.alto();
		e.gole = g.gole(tick);
		e.gesto = g.gesto(tick);
		// com a conversa aberta, o balão ficaria aparecendo por trás da tela
		final Component fala = Minecraft.getInstance().screen instanceof TelaConversa ? null : g.fala();
		e.fala = fala == null ? null : getFont().split(fala, Balao.LARGURA);
		e.nome = g.getCustomName();
		e.longe = Math.sqrt(e.distanceToCameraSq);
		if (fala != null)
			e.nameTag = null; // o nome já está no balão
	}

	@Override
	public Identifier getTextureLocation(Estado e) {
		return GaletocraftMod.id("textures/entity/" + (e.doMundo.isEmpty() ? "galista/" + e.aparencia.id() : e.doMundo) + ".png");
	}

	/** Cada um dos de sempre tem a sua altura (1 = a de um jogador): o moço é o mais alto e a senhora, a mais baixa. */
	private static float altura(Aparencia a) {
		return switch (a) {
			case VAQUEIRO -> 0.93f;
			case FEIRANTE -> 0.96f;
			case TROPEIRA -> 0.92f;
			case MADRINHA -> 0.87f;
		};
	}

	@Override
	protected void scale(Estado e, PoseStack pose) {
		final float k = e.doMundo.isEmpty() ? altura(e.aparencia) : 1;
		pose.scale(k, k, k);
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector desenho, CameraRenderState camera) {
		super.submit(e, pose, desenho, camera);
		if (e.fala != null)
			Balao.desenhar(getFont(), e.nome, e.fala, e.doMundo.isEmpty() ? e.boundingBoxHeight : e.alto - 0.1f, e.longe, pose, desenho, camera);
	}
}
