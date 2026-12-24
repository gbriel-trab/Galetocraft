package br.galetocraft.client.vila.passagem;

import java.util.Set;
import java.util.function.BiConsumer;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.GeoRenderer;
import software.bernie.geckolib.renderer.base.PerBoneRender;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** A manta, os balaios e as panelas por cima do galeto do mascate: presos ao corpo dele, balançam com o passo. O modelo do galeto não muda. */
public final class CargaDoMascate<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
	private static final DataTicket<Peca.Estado> CARGA = DataTicket.create("galetocraft_carga", Peca.Estado.class);
	/** Com o mascate no chão, a mala e os panos estão com ele. */
	private static final Set<String> COM_ELE = Set.of("mala", "panos");
	private static final String CORPO = "corpo";

	private final Peca carga;

	public CargaDoMascate(GeoRenderer<T, Void, LivingEntityRenderState> desenho, EntityRendererProvider.Context contexto) {
		super(desenho);
		this.carga = new Peca(contexto, Peca.CARGA);
	}

	@Override
	public void addRenderData(T animavel, @Nullable Void nada, LivingEntityRenderState estado, float tick) {
		if (!(animavel instanceof GaloEntity galo) || galo.papel() != Papel.CARGUEIRO)
			return;
		final Peca.Estado e = new Peca.Estado();
		e.idade = estado.ageInTicks;
		e.passos = estado.walkAnimationPos;
		e.andando = Math.min(1, estado.walkAnimationSpeed);
		e.some = galo.isVehicle() ? Set.of() : COM_ELE;
		estado.addGeckolibData(CARGA, e);
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		final Peca.Estado e = info.willRender() ? info.getOrDefaultGeckolibData(CARGA, (Peca.Estado) null) : null;
		if (e == null)
			return;
		info.model().getBone(CORPO).ifPresent(corpo -> desenha.accept(corpo, (passe, osso, fila) -> {
			final PoseStack pose = passe.poseStack();
			osso.translateAwayFromPivotPoint(pose); // a carga foi medida no galeto inteiro, e não a partir deste osso
			carga.noModelo(e, "carga", Peca.CARGA_ACESA, pose, fila, passe.packedLight(), passe.renderState().outlineColor);
		}));
	}
}
