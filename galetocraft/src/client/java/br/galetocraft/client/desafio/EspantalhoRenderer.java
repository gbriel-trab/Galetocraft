package br.galetocraft.client.desafio;

import br.galetocraft.desafio.EspantalhoBlock;
import br.galetocraft.desafio.EspantalhoMemoria;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A placa no peito do espantalho (o dono e o nível) e, para quem está com a mira nele, o letreiro em cima do chapéu. */
public final class EspantalhoRenderer implements BlockEntityRenderer<EspantalhoMemoria, EspantalhoRenderer.Estado> {
	/** De mais longe a letra da placa vira um borrão. */
	private static final double PERTO = 24;
	private static final float NOME = 0.0115f, NIVEL = 0.0105f;
	private static final int TINTA = 0xFF3A2216;

	public static final class Estado extends BlockEntityRenderState {
		String nome = "";
		int nivel;
		boolean perto, naMira;
	}

	private final Font font;

	public EspantalhoRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(EspantalhoMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.nome = e.nome();
		s.nivel = e.nivel();
		s.perto = camera.closerThan(e.getBlockPos().getCenter(), PERTO);
		final Minecraft mc = Minecraft.getInstance();
		final BlockPos mira = mc.hitResult instanceof BlockHitResult b ? b.getBlockPos() : null;
		s.naMira = mc.screen == null && !mc.options.hideGui && (e.getBlockPos().equals(mira) || e.getBlockPos().above().equals(mira));
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.nome.isEmpty() || !e.perto)
			return;
		final Component nivel = e.nivel > 0 ? Textos.t("desafio.nivel", e.nivel) : Textos.t("espantalho.sem_galetos");
		pose.pushPose();
		EscadaRenderer.girar(e, pose);
		pose.translate(EspantalhoBlock.PLACA.x, EspantalhoBlock.PLACA.y, EspantalhoBlock.PLACA.z - 0.006);
		pose.scale(-1, -1, 1);
		linha(e, pose, fila, Component.literal(e.nome), -0.022f, NOME);
		linha(e, pose, fila, nivel, 0.076f, NIVEL);
		pose.popPose();
		if (e.naMira)
			fila.submitNameTag(pose, new Vec3(0.5, 2.55, 0.5), 0, Textos.t("espantalho.titulo", e.nome).append(" · ").append(nivel), true, 15728880, 1, camera);
	}

	/** Uma linha da placa, no meio, encolhida só se o nome for comprido demais para a madeira. */
	private void linha(Estado e, PoseStack pose, SubmitNodeCollector fila, Component texto, float y, float maior) {
		final FormattedCharSequence l = texto.getVisualOrderText();
		final float letra = Math.min(maior, (float) EspantalhoBlock.PLACA_LARGURA / font.width(l));
		pose.pushPose();
		pose.translate(0, y, 0);
		pose.scale(letra, letra, letra);
		fila.submitText(pose, -font.width(l) / 2f + 0.5f, -3.5f, l, false, Font.DisplayMode.POLYGON_OFFSET, e.lightCoords, TINTA, 0, 0);
		pose.popPose();
	}
}
