package br.galetocraft.client.ninho;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Ossos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.ninho.Anilha;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.model.BakedGeoModel;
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

/** A anilha no pé direito do galeto: um anel em volta da canela, na cor do metal, que anda junto com a perna. Quem não tem perna não a mostra. */
public final class AnilhaNoPe<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
	/** O anel em volta da canela, em blocos do modelo inteiro: o meio, para onde a canela aponta e as três medidas dele. */
	private record Lugar(Vector3f meio, Quaternionf vira, float largo, float alto, float fundo) {}

	private static final DataTicket<Anilha> QUAL = DataTicket.create("galetocraft_anilha", Anilha.class);
	private static final Identifier METAL = GaletocraftMod.id("textures/entity/anilha.png");
	/** A que altura da canela ela fica, de baixo para cima, e quanto é mais larga que ela. */
	private static final float ALTURA = 0.3f, FOLGA = 1.28f;
	/** A caixa do desenho, em pixels. */
	private static final int LADO = 4, ALTO = 2;

	private static final ModelPart ANEL = anel();
	private @Nullable BakedGeoModel medido;
	private @Nullable Lugar lugar;

	public AnilhaNoPe(GeoRenderer<T, Void, LivingEntityRenderState> desenho) {
		super(desenho);
	}

	private static ModelPart anel() {
		final MeshDefinition malha = new MeshDefinition();
		malha.getRoot().addOrReplaceChild("anel", CubeListBuilder.create().texOffs(0, 0).addBox(-LADO / 2f, -ALTO / 2f, -LADO / 2f, LADO, ALTO, LADO), PartPose.ZERO);
		return LayerDefinition.create(malha, 16, 16).bakeRoot();
	}

	@Override
	public void addRenderData(T animavel, @Nullable Void nada, LivingEntityRenderState estado, float parcial) {
		if (animavel instanceof GaloEntity galo && galo.anilha() != null)
			estado.addGeckolibData(QUAL, galo.anilha());
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		final Anilha qual = info.willRender() ? info.getOrDefaultGeckolibData(QUAL, (Anilha) null) : null;
		final GeoBone canela = qual == null ? null : Ossos.de(info.model(), "canela_d");
		if (canela == null)
			return;
		if (info.model() != this.medido) {
			this.medido = info.model();
			this.lugar = canela.name().equals("canela_d") || canela.name().equals("perna_d") ? medir(canela) : medirDeitado(canela);
		}
		final Lugar l = this.lugar;
		if (l == null)
			return;
		desenha.accept(canela, (passe, osso, fila) -> {
			final PoseStack pose = passe.poseStack();
			pose.pushPose();
			osso.translateAwayFromPivotPoint(pose); // daqui em diante, as medidas do modelo inteiro
			pose.translate(l.meio.x, l.meio.y, l.meio.z);
			pose.mulPose(l.vira);
			pose.scale(l.largo * 16 / LADO, l.alto * 16 / ALTO, l.fundo * 16 / LADO);
			fila.submitModelPart(ANEL, pose, RenderTypes.entityCutoutNoCull(METAL), passe.packedLight(), OverlayTexture.NO_OVERLAY, null, false, false, qual.cor, null,
					passe.renderState().outlineColor);
			pose.popPose();
		});
	}

	/** A canela é a primeira caixa do osso: os quatro cantos de baixo e os quatro de cima dizem onde o anel vai e quanto ele se inclina. */
	private static @Nullable Lugar medir(GeoBone osso) {
		if (!(osso instanceof CuboidGeoBone cubos) || cubos.cubes.length == 0)
			return null;
		final List<Vector3f> cantos = cantos(cubos.cubes[0]);
		if (cantos.size() != 8)
			return null;
		cantos.sort(Comparator.comparingDouble(v -> v.y));
		final List<Vector3f> baixo = cantos.subList(0, 4), cima = cantos.subList(4, 8);
		final Vector3f pe = meio(baixo), sobe = meio(cima).sub(pe);
		final float comprido = sobe.length();
		// os lados da caixa: do primeiro canto aos dois vizinhos dele
		final Vector3f a = baixo.getFirst();
		final List<Vector3f> lados = baixo.stream().skip(1).map(v -> new Vector3f(v).sub(a)).sorted(Comparator.comparingDouble(Vector3f::length)).limit(2).toList();
		final boolean primeiroEhLargo = Math.abs(lados.get(0).x) >= Math.abs(lados.get(0).z);
		final float largo = lados.get(primeiroEhLargo ? 0 : 1).length(), fundo = lados.get(primeiroEhLargo ? 1 : 0).length();
		return new Lugar(new Vector3f(pe).add(new Vector3f(sobe).mul(ALTURA)), new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(sobe).normalize()),
				largo * FOLGA, Math.min(0.24f * comprido, 0.6f * Math.max(largo, fundo)), fundo * FOLGA);
	}

	/** Nadadeira, tentáculo e rabo não ficam em pé como uma canela: o anel vai em volta do lado mais comprido da caixa, perto da raiz do osso. */
	private static @Nullable Lugar medirDeitado(GeoBone osso) {
		if (!(osso instanceof CuboidGeoBone cubos) || cubos.cubes.length == 0)
			return null;
		final List<Vector3f> cantos = cantos(cubos.cubes[0]);
		if (cantos.size() != 8)
			return null;
		// as três arestas que saem de um canto: as menores que fazem ângulo reto entre si
		final Vector3f a = cantos.getFirst();
		final List<Vector3f> arestas = new ArrayList<>();
		cantos.stream().skip(1).map(v -> new Vector3f(v).sub(a)).sorted(Comparator.comparingDouble(Vector3f::length))
				.filter(v -> arestas.size() < 3 && arestas.stream().allMatch(w -> Math.abs(w.dot(v)) < 0.01f * w.length() * v.length())).forEach(arestas::add);
		if (arestas.size() < 3)
			return null;
		final Vector3f comprida = arestas.removeLast(), meio = meio(cantos);
		final Vector3f raiz = new Vector3f(osso.pivotX() / 16, osso.pivotY() / 16, osso.pivotZ() / 16);
		if (new Vector3f(raiz).sub(meio).dot(comprida) < 0)
			comprida.negate(); // aponta para a raiz, como a canela aponta para o joelho
		final boolean primeiroEhLargo = Math.abs(arestas.get(0).x) / arestas.get(0).length() >= Math.abs(arestas.get(1).x) / arestas.get(1).length();
		final float largo = arestas.get(primeiroEhLargo ? 0 : 1).length(), fundo = arestas.get(primeiroEhLargo ? 1 : 0).length();
		return new Lugar(meio.add(new Vector3f(comprida).mul(0.1f)), new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(comprida).normalize()),
				largo * FOLGA, Math.min(0.24f * comprida.length(), 0.45f * Math.max(largo, fundo)), fundo * FOLGA);
	}

	private static Vector3f meio(List<Vector3f> pontos) {
		final Vector3f m = new Vector3f();
		pontos.forEach(m::add);
		return m.div(pontos.size());
	}

	/** Os cantos de uma caixa, sem repetir. */
	private static List<Vector3f> cantos(GeoCube cubo) {
		final List<Vector3f> l = new ArrayList<>();
		if (cubo.quads() != null)
			Stream.of(cubo.quads()).filter(java.util.Objects::nonNull).map(GeoQuad::vertices).flatMap(Stream::of).map(AnilhaNoPe::ponto)
					.filter(p -> l.stream().noneMatch(q -> q.distance(p) < 1e-4f)).forEach(l::add);
		return l;
	}

	private static Vector3f ponto(GeoVertex v) {
		return new Vector3f(v.posX(), v.posY(), v.posZ());
	}
}
