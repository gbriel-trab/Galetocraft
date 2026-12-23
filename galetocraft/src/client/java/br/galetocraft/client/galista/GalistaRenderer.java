package br.galetocraft.client.galista;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaGalista;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.GalistaEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Desenha o galista de passagem ({@link GalistaModelo}) e o balão do que ele está dizendo. */
public class GalistaRenderer extends HumanoidMobRenderer<GalistaEntity, GalistaRenderer.Estado, GalistaModelo> {
	private static final ModelLayerLocation CORPO = new ModelLayerLocation(GaletocraftMod.id("galista"), "main"),
			CORPO_FINO = new ModelLayerLocation(GaletocraftMod.id("galista"), "slim");
	/** Balão: largura do texto, margem e as cores de madeira e creme das telas do mod. */
	private static final int LARGURA = 160, MARGEM = 6, LINHA = 10, CREME = 0xFFFFF1D6, BEIRA = 0xFF5A3A22, TINTA = 0xFF3A2518, NOME = 0xFF9E2A22;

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
		e.fala = fala == null ? null : getFont().split(fala, LARGURA);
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
			balao(e, pose, desenho, camera);
	}

	private void balao(Estado e, PoseStack pose, SubmitNodeCollector desenho, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, e.boundingBoxHeight + 0.32, 0);
		balao(getFont(), e.nome, e.fala, 0.025f * (float) Mth.clamp(e.longe / 6, 0.8, 2.4), false, 0, pose, desenho, camera);
		pose.popPose();
	}

	/**
	 * O balão de fala com a ponta neste lugar, sempre de frente para quem olha.
	 *
	 * @param nome quem fala (nulo = sem o nome)
	 * @param embaixo a caixa fica embaixo da ponta, e não em cima (para quem está no alto da tela)
	 * @param desvio quantos pontos a caixa sai para o lado, com a ponta no mesmo lugar
	 * @param k    o tamanho de um ponto da letra, em blocos: de longe ele cresce um pouco, para dar para ler
	 */
	public static void balao(Font f, Component nome, List<FormattedCharSequence> fala, float k, boolean embaixo, float desvio, PoseStack pose, SubmitNodeCollector desenho, CameraRenderState camera) {
		int largura = nome == null ? 0 : f.width(nome);
		for (FormattedCharSequence l : fala)
			largura = Math.max(largura, f.width(l));
		final int cabeca = nome == null ? 0 : LINHA + 1, w = largura + MARGEM * 2, h = cabeca + fala.size() * LINHA + MARGEM * 2 - 2;
		final float x0 = -w / 2f + Mth.clamp(desvio, 9 - w / 2f, w / 2f - 9), y1 = embaixo ? h + 6 : -6, y0 = y1 - h;
		pose.pushPose();
		pose.mulPose(camera.orientation);
		pose.scale(k, -k, k);
		// primeiro a beira, depois o creme, depois as letras: cada camada numa ordem, para não piscarem
		desenho.submitCustomGeometry(pose, RenderTypes.textBackground(), (p, v) -> {
			quadro(p, v, x0 - 1, y0 - 2, x0 + w + 1, y1 + 2, -0.3f, BEIRA);
			quadro(p, v, x0 - 2, y0 - 1, x0 + w + 2, y1 + 1, -0.3f, BEIRA);
			for (int i = 0; i < 5; i++)
				quadro(p, v, -5 + i, embaixo ? y0 - 3 - i : y1 + 2 + i, 5 - i, embaixo ? y0 - 2 - i : y1 + 3 + i, -0.3f, BEIRA);
		});
		desenho.order(1).submitCustomGeometry(pose, RenderTypes.textBackground(), (p, v) -> {
			quadro(p, v, x0, y0, x0 + w, y1, -0.15f, CREME);
			for (int i = 0; i < 4; i++)
				quadro(p, v, -4 + i, embaixo ? y0 - 1 - i : y1 + i, 4 - i, embaixo ? y0 - i : y1 + 1 + i, -0.15f, CREME);
			if (nome != null)
				quadro(p, v, x0 + MARGEM, y0 + MARGEM + LINHA - 1, x0 + w - MARGEM, y0 + MARGEM + LINHA, 0, 0x40703A1C);
		});
		final OrderedSubmitNodeCollector letras = desenho.order(2);
		if (nome != null)
			letras.submitText(pose, x0 + MARGEM, y0 + MARGEM - 1, nome.getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LUZ, NOME, 0, 0);
		for (int i = 0; i < fala.size(); i++)
			letras.submitText(pose, x0 + MARGEM, y0 + MARGEM + 1 + cabeca + i * LINHA, fala.get(i), false, Font.DisplayMode.POLYGON_OFFSET, LUZ, TINTA, 0, 0);
		pose.popPose();
	}

	private static final int LUZ = 15728880;

	private static void quadro(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer v, float x0, float y0, float x1, float y1, float z, int cor) {
		v.addVertex(p, x0, y0, z).setColor(cor).setLight(LUZ);
		v.addVertex(p, x0, y1, z).setColor(cor).setLight(LUZ);
		v.addVertex(p, x1, y1, z).setColor(cor).setLight(LUZ);
		v.addVertex(p, x1, y0, z).setColor(cor).setLight(LUZ);
	}
}
