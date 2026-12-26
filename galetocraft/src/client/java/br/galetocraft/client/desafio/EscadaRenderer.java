package br.galetocraft.client.desafio;

import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.desafio.EscadaMemoria;
import br.galetocraft.desafio.Fita;
import br.galetocraft.registro.BlocoDoTerreiro;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A fita do recorde do dono, amarrada na travessa: até o décimo degrau ela sobe a escada; dali em diante conta a cor e o número. */
public final class EscadaRenderer implements BlockEntityRenderer<EscadaMemoria, EscadaRenderer.Estado> {
	/** O laço fica na ponta da travessa, um pouco menor do que foi modelado. */
	private static final double PARA_O_LADO = 0.25;
	private static final float TAMANHO = 0.9f, LETRA = 0.017f;

	public static final class Estado extends BlockEntityRenderState {
		int recorde;
	}

	private final Font font;

	public EscadaRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(EscadaMemoria escada, Estado e, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(escada, e, parcial, camera, rachadura);
		e.recorde = escada.recorde();
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.recorde <= 0)
			return;
		final Vec3 t = EscadaBlock.travessa(Math.min(e.recorde, EscadaBlock.TRAVESSAS));
		pose.pushPose();
		girar(e, pose);
		pose.translate(t.x - PARA_O_LADO, t.y, t.z - 0.03);
		pose.scale(-TAMANHO / 16, -TAMANHO / 16, TAMANHO / 16);
		pose.mulPose(Axis.XP.rotationDegrees(-EscadaBlock.INCLINACAO * 0.6f));
		// o modelo conta em blocos: volta de pixels para blocos
		pose.pushPose();
		pose.scale(16, 16, 16);
		Laco.desenhar(Fita.de(e.recorde), pose, fila, e.lightCoords);
		pose.popPose();
		final FormattedCharSequence numero = Component.literal(Integer.toString(e.recorde)).getVisualOrderText();
		pose.translate(0, Laco.ETIQUETA_Y, Laco.ETIQUETA_Z);
		final float letra = Math.min(LETRA * 16, 4.4f / Math.max(1, font.width(numero)));
		pose.scale(letra, letra, letra);
		fila.submitText(pose, -font.width(numero) / 2f + 0.5f, -3.5f, numero, false, Font.DisplayMode.POLYGON_OFFSET, e.lightCoords, 0xFF3A2216, 0, 0);
		pose.popPose();
	}

	/** Vira o desenho, medido para o norte, para onde o bloco olha. */
	public static void girar(BlockEntityRenderState e, PoseStack pose) {
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - e.blockState.getValue(BlocoDoTerreiro.FACING).toYRot()));
		pose.translate(-0.5, 0, -0.5);
	}
}
