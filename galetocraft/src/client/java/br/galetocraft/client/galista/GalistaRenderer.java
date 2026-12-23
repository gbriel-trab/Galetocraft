package br.galetocraft.client.galista;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Balao;
import br.galetocraft.client.tela.TelaGalista;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.GalistaEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Desenha o galista de passagem ({@link GalistaModelo}) e o balão do que ele está dizendo. */
public class GalistaRenderer extends HumanoidMobRenderer<GalistaEntity, GalistaRenderer.Estado, GalistaModelo> {
	private static final ModelLayerLocation CORPO = new ModelLayerLocation(GaletocraftMod.id("galista"), "main"),
			CORPO_FINO = new ModelLayerLocation(GaletocraftMod.id("galista"), "slim");

	public static class Estado extends HumanoidRenderState {
		public Aparencia aparencia = Aparencia.VAQUEIRO;
		/** Quanto a cabaça já subiu à boca e quanto ele gesticula, de 0 a 1. */
		public float gole, gesto;
		/** O que ele está dizendo, já quebrado em linhas (null = calado), e o nome dele. */
		public List<FormattedCharSequence> fala;
		public Component nome;
		double longe;
	}

	private final GalistaModelo largo, fino;

	public GalistaRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, new GalistaModelo(contexto.bakeLayer(CORPO)), 0.5f);
		this.largo = model;
		this.fino = new GalistaModelo(contexto.bakeLayer(CORPO_FINO));
	}

	public static void registrarCorpos() {
		EntityModelLayerRegistry.registerModelLayer(CORPO, () -> GalistaModelo.criar(false));
		EntityModelLayerRegistry.registerModelLayer(CORPO_FINO, () -> GalistaModelo.criar(true));
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(GalistaEntity g, Estado e, float tick) {
		super.extractRenderState(g, e, tick);
		e.aparencia = g.aparencia();
		e.gole = g.gole(tick);
		e.gesto = g.gesto(tick);
		// com a conversa aberta, o balão ficaria aparecendo por trás da tela
		final Component fala = Minecraft.getInstance().screen instanceof TelaGalista ? null : g.fala();
		e.fala = fala == null ? null : getFont().split(fala, Balao.LARGURA);
		e.nome = g.getCustomName();
		e.longe = Math.sqrt(e.distanceToCameraSq);
		if (fala != null)
			e.nameTag = null; // o nome já está no balão
	}

	@Override
	public Identifier getTextureLocation(Estado e) {
		return GaletocraftMod.id("textures/entity/galista/" + e.aparencia.id() + ".png");
	}

	/** Cada um tem a sua altura (1 = a de um jogador): o moço é o mais alto e a senhora, a mais baixa. */
	public static float altura(Aparencia a) {
		return switch (a) {
			case VAQUEIRO -> 0.93f;
			case FEIRANTE -> 0.96f;
			case TROPEIRA -> 0.92f;
			case MADRINHA -> 0.87f;
		};
	}

	@Override
	protected void scale(Estado e, PoseStack pose) {
		final float k = altura(e.aparencia);
		pose.scale(k, k, k);
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector desenho, CameraRenderState camera) {
		this.model = e.aparencia == Aparencia.TROPEIRA || e.aparencia == Aparencia.MADRINHA ? fino : largo;
		super.submit(e, pose, desenho, camera);
		if (e.fala != null)
			Balao.desenhar(getFont(), e.nome, e.fala, e.boundingBoxHeight, e.longe, pose, desenho, camera);
	}
}
