package br.galetocraft.client.vila.passagem;

import br.galetocraft.vila.BancaBlock;
import br.galetocraft.vila.Vilas;
import br.galetocraft.vila.passagem.TendaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A toalha do mascate e as barracas da feira. O balcão da barraca é o mesmo modelo das bancas das vilas; o resto é a {@link Peca}. */
public final class TendaRenderer extends EntityRenderer<TendaEntity, TendaRenderer.Estado> {
	/** Em que ponto da armação o balcão já está de pé, e quando a mercadoria sai de debaixo do pano. */
	private static final float BALCAO = 0.16f, ABRE = 0.9f;

	public static final class Estado extends EntityRenderState {
		final Peca.Estado peca = new Peca.Estado();
		float giro;
		/** null = a toalha do mascate. */
		@Nullable BlockState balcao;
		float balcaoDePe;
		String oficio = "";
	}

	private final Peca panelas, barraca;

	public TendaRenderer(EntityRendererProvider.Context contexto) {
		super(contexto);
		this.panelas = new Peca(contexto, Peca.PANELAS);
		this.barraca = new Peca(contexto, Peca.BARRACA);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(TendaEntity tenda, Estado e, float tick) {
		super.extractRenderState(tenda, e, tick);
		final float armada = tenda.armada(tick);
		e.giro = tenda.getYRot();
		e.oficio = tenda.oficio().id();
		e.peca.idade = e.ageInTicks;
		e.peca.some = Peca.SEM_TROUXA;
		e.balcao = null;
		if (tenda.barraca()) {
			e.balcao = Vilas.blocos()[0].defaultBlockState().setValue(BancaBlock.OFICIO, tenda.oficio()).setValue(BancaBlock.FACING, Direction.NORTH)
					.setValue(BancaBlock.ABERTA, armada > ABRE);
			e.balcaoDePe = Mth.clamp(armada / BALCAO, 0, 1);
			e.peca.armada = Mth.clamp((armada - BALCAO / 2) / (ABRE - BALCAO / 2), 0, 1);
		} else
			e.peca.armada = armada;
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(e, pose, fila, camera);
		if (e.balcao == null) {
			panelas.desenhar(e.peca, "panelas", null, e.giro, pose, fila, e.lightCoords, e.outlineColor);
			return;
		}
		if (e.balcaoDePe > 0) {
			final float s = Peca.pulo(e.balcaoDePe);
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(180 - e.giro));
			pose.scale(s, s, s);
			pose.translate(-0.5f, 0, -0.5f);
			fila.submitBlock(pose, e.balcao, e.lightCoords, OverlayTexture.NO_OVERLAY, e.outlineColor);
			pose.popPose();
		}
		barraca.desenhar(e.peca, "barraca_" + e.oficio, Peca.BARRACA_ACESA, e.giro, pose, fila, e.lightCoords, e.outlineColor);
	}

	/** O desenho é bem maior que o balcão: não some quando só o toldo está na tela. */
	@Override
	protected AABB getBoundingBoxForCulling(TendaEntity tenda) {
		return super.getBoundingBoxForCulling(tenda).inflate(1, 0, 1).expandTowards(0, tenda.barraca() ? 2.3 : 0.4, 0);
	}
}
