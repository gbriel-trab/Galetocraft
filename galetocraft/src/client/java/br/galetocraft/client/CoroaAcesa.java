package br.galetocraft.client;

import java.util.function.BiConsumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Elemento;
import br.galetocraft.entidade.GaloEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.GeoRenderer;
import software.bernie.geckolib.renderer.base.PerBoneRender;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * A coroa do Alectarion acesa na Rinha: cada pedra é um elemento, na ordem da roda do Galetário, e brilha na cor dele quando ele se
 * adapta: fraca com 25%, forte e com clarão com 50%. O desenho vai por cima do modelo aprovado.
 */
public final class CoroaAcesa<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
	private static final DataTicket<Integer> PEDRAS = DataTicket.create("galetocraft_coroa", Integer.class);
	/** Quanto a luz fica à frente da pedra, em blocos, para as duas não brigarem. */
	private static final float FRENTE = 0.004f;

	private static final Identifier PEDRA = GaletocraftMod.id("textures/entity/coroa/pedra.png"), CLARAO = GaletocraftMod.id("textures/entity/coroa/pedra_clarao.png");
	/** Quantas vezes o clarão passa da pedra: ela tem 11 por 9 pontos, e ele 4 a mais de cada lado. */
	private static final float LARGO = 19 / 11f, ALTO = 17 / 9f;

	public CoroaAcesa(GeoRenderer<T, Void, LivingEntityRenderState> desenho) {
		super(desenho);
	}

	@Override
	public void addRenderData(T animavel, @Nullable Void nada, LivingEntityRenderState estado, float parcial) {
		if (animavel instanceof GaloEntity galo && galo.coroa() != 0)
			estado.addGeckolibData(PEDRAS, galo.coroa());
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		final int acesas = info.willRender() ? info.getOrDefaultGeckolibData(PEDRAS, 0) : 0;
		if (acesas == 0)
			return;
		for (Elemento e : Elemento.RODA) {
			final int vezes = acesas >> 2 * e.ordinal() & 3;
			if (vezes > 0)
				info.model().getBone("selo_" + (Elemento.RODA.indexOf(e) + 1)).ifPresent(osso -> acender(osso, e.cor, vezes > 1, desenha));
		}
	}

	private static void acender(GeoBone osso, int cor, boolean forte, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		if (!(osso instanceof CuboidGeoBone pedra))
			return;
		desenha.accept(osso, (passe, o, fila) -> {
			final PoseStack pose = passe.poseStack();
			pose.pushPose();
			o.translateAwayFromPivotPoint(pose);
			// order: depois do corpo do galeto; sem isso ele é desenhado por cima da luz
			for (GeoCube lamina : pedra.cubes) { // cada lâmina tem o giro dela
				pose.pushPose();
				lamina.translateToPivotPoint(pose);
				lamina.rotate(pose);
				lamina.translateAwayFromPivotPoint(pose);
				fila.order(1).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(PEDRA), (p, tinta) -> faces(lamina, p, tinta, ARGB.color(forte ? 255 : 150, cor), 1, 1, FRENTE));
				if (forte)
					fila.order(2).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(CLARAO), (p, tinta) -> faces(lamina, p, tinta, ARGB.color(255, cor), LARGO, ALTO, 2 * FRENTE));
				pose.popPose();
			}
			pose.popPose();
		});
	}

	/** Uma das lâminas cruzadas da pedra, esticada a partir do meio e um fio à frente de cada lado. */
	private static void faces(GeoCube lamina, PoseStack.Pose pose, VertexConsumer tinta, int cor, float largo, float alto, float frente) {
		for (GeoQuad q : lamina.quads()) {
			if (q == null)
				continue;
			final GeoVertex[] v = q.vertices();
			float x = 0, y = 0, z = 0, u0 = 9, u1 = -9, v0 = 9, v1 = -9;
			for (GeoVertex c : v) {
				x += c.posX() / 4;
				y += c.posY() / 4;
				z += c.posZ() / 4;
				u0 = Math.min(u0, c.texU());
				u1 = Math.max(u1, c.texU());
				v0 = Math.min(v0, c.texV());
				v1 = Math.max(v1, c.texV());
			}
			final float nx = q.normalX(), ny = q.normalY(), nz = q.normalZ();
			for (GeoVertex c : v)
				tinta.addVertex(pose, x + (c.posX() - x) * largo + nx * frente, y + (c.posY() - y) * alto + ny * frente, z + (c.posZ() - z) * largo + nz * frente)
						.setColor(cor).setUv((c.texU() - u0) / (u1 - u0), (c.texV() - v0) / (v1 - v0)).setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
		}
	}
}
