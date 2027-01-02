package br.galetocraft.client.trabalho;

import net.minecraft.client.renderer.SubmitNodeCollector;
import br.galetocraft.trabalho.Talento;
import java.util.Map;
import java.util.EnumMap;
import java.util.function.BiConsumer;
import java.util.function.DoubleSupplier;

import br.galetocraft.client.Ossos;
import br.galetocraft.entidade.GaloEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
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

/**
 * O que o galeto leva em cima da cabeça. O item pula do bico para o alto (é a segunda metade do gesto da carga), assenta com o peso, vai junto
 * com a cabeça e, na hora de guardar, escorrega para a frente, dentro do baú. Quem não leva nada não custa nada.
 */
public final class CargaNaCabeca<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
	/** desde = há quantos ticks subiu (ou caiu); balanca = o vaivém de quem equilibra, em graus; quantos = a altura da pilha; soOUltimo = ela cresceu: só o de cima pula. */
	private record Carga(ItemStackRenderState item, float desde, boolean caindo, float balanca, int quantos, boolean soOUltimo, @Nullable Talento chapeu) {}

	/** No modelo inteiro, em blocos e sem a escala do desenho: o alto da cabeça e a ponta do bico. */
	private record Lugar(float x, float topo, float z, float bicoY, float bicoZ) {}

	private static final DataTicket<Carga> CARGA = DataTicket.create("galetocraft_na_cabeca", Carga.class);
	private static final String CABECA = "cabeca";
	/** Quantos ticks o item leva do bico ao alto da cabeça, para assentar e para cair. */
	private static final float SOBE = 6, ASSENTA = 5, CAI = 5;

	private final float tamanho;
	private final String especie;
	private final DoubleSupplier escala;
	private @Nullable BakedGeoModel medido;
	private Lugar lugar = new Lugar(0, 1, 0, 0.8f, -0.5f);
	/** O alto de cada chapéu do trabalho nesta cabeça. */
	private final Map<Talento, Float> chapeus = new EnumMap<>(Talento.class);

	/** @param altura a altura do galeto no jogo, em blocos; @param escala quanto o desenho encolhe ou aumenta o modelo */
	public CargaNaCabeca(GeoRenderer<T, Void, LivingEntityRenderState> desenho, String especie, float altura, DoubleSupplier escala) {
		super(desenho);
		this.especie = especie;
		this.tamanho = Math.clamp(0.16f * altura + 0.18f, 0.36f, 0.6f);
		this.escala = escala;
	}

	@Override
	public void addRenderData(T animavel, @Nullable Void nada, LivingEntityRenderState estado, float parcial) {
		if (!(animavel instanceof GaloEntity galo))
			return;
		final ItemStack leva = galo.levando();
		final float ha = galo.cargaHa(parcial);
		final boolean caindo = leva.isEmpty() && ha < CAI && !galo.levavaAntes().isEmpty();
		if (leva.isEmpty() && !caindo)
			return;
		final ItemStackRenderState item = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForTopItem(item, caindo ? galo.levavaAntes() : leva, ItemDisplayContext.NONE, galo.level(), galo, galo.getId());
		final ItemStack antes = galo.levavaAntes();
		estado.addGeckolibData(CARGA, new Carga(item, ha, caindo, 2.5f * Mth.sin(estado.ageInTicks * 0.17f), caindo ? antes.getCount() : leva.getCount(),
				!caindo && leva.getCount() > antes.getCount() && ItemStack.isSameItemSameComponents(leva, antes), galo.oficio()));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		final Carga c = info.willRender() ? info.getOrDefaultGeckolibData(CARGA, (Carga) null) : null;
		if (c == null)
			return;
		medir(info.model());
		info.model().getBone(Ossos.nome(info.model(), CABECA)).ifPresent(cabeca -> desenha.accept(cabeca, (passe, osso, fila) -> {
			for (int i = 0; i < c.quantos; i++)
				umDaPilha(passe, osso, fila, c, i);
		}));
	}

	/** O item deste andar da pilha. Quanto mais alto, mais ele balança; e cada um cai um pouquinho depois do de baixo. */
	private void umDaPilha(RenderPassInfo<LivingEntityRenderState> passe, GeoBone osso, SubmitNodeCollector fila, Carga c, int andar) {
		final PoseStack pose = passe.poseStack();
		final float desde = c.caindo ? c.desde - 0.5f * (c.quantos - 1 - andar) : c.soOUltimo && andar < c.quantos - 1 ? 1000 : c.desde - 1.5f * (c.soOUltimo ? 0 : andar);
		if (desde < 0 && !c.caindo)
			return; // ainda está no bico
		final float t = this.tamanho / Math.max(0.01f, (float) this.escala.getAsDouble());
		final boolean bloco = c.item.usesBlockLight();
		final float meia = (bloco ? 0.46f : 0.38f) * t; // o item assenta na metade da altura dele
		final float torto = Mth.sin(andar * 2.4f + 0.6f) * 0.06f * t * Math.min(1, andar), vento = c.balanca * Mth.DEG_TO_RAD * andar * 2 * meia;
		final Lugar l = this.lugar;
		final float chao = topo(passe.model(), c.chapeu);
		float x = l.x + torto + vento, y = chao + meia + andar * (bloco ? 0.94f : 0.42f) * t, z = l.z, vira = 0, achata = 1, cresce = 1;
		if (c.caindo) {
			final float f = Math.clamp(desde / CAI, 0, 1);
			y += (0.25f * Mth.sin(f * Mth.PI) - 0.9f * f * f) * t;
			z -= (1.9f * f) * t;
			vira = 70 * f;
			cresce = 1 - 0.55f * f * f;
		} else if (desde < SOBE) {
			final float f = 1 - (1 - desde / SOBE) * (1 - desde / SOBE);
			x = Mth.lerp(f, 0, x);
			y = Mth.lerp(f, l.bicoY, y) + 0.9f * t * Mth.sin(f * Mth.PI);
			z = Mth.lerp(f, l.bicoZ, z);
			vira = 180 * (1 - f);
			cresce = 0.55f + 0.45f * f;
		} else if (desde < SOBE + ASSENTA)
			achata = 1 - 0.22f * Mth.sin((desde - SOBE) / ASSENTA * Mth.PI);
		pose.pushPose();
		osso.translateAwayFromPivotPoint(pose); // daqui em diante, as medidas do modelo inteiro
		pose.translate(l.x, chao, l.z);
		aprumar(pose);
		pose.translate(x - l.x, y - (1 - achata) * meia - chao, z - l.z);
		if (!bloco)
			encarar(pose);
		else
			pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(andar * 2.4f) * 17)); // cada bloco foi posto de um jeito
		pose.mulPose(Axis.ZP.rotationDegrees(c.balanca));
		pose.mulPose(Axis.XP.rotationDegrees(-vira));
		pose.scale(t * cresce * (2 - achata), t * cresce * achata, t * cresce * (2 - achata));
		c.item.submit(pose, fila, passe.packedLight(), OverlayTexture.NO_OVERLAY, passe.renderState().outlineColor);
		pose.popPose();
		}

	/** Onde a pilha assenta: no alto da cabeça, ou do chapéu. */
	private float topo(BakedGeoModel modelo, @Nullable Talento chapeu) {
		return chapeu == null ? this.lugar.topo : Math.max(this.lugar.topo, this.chapeus.computeIfAbsent(chapeu, t -> br.galetocraft.client.itens.ItemNoCorpo.altoDoChapeu(modelo, this.especie, t)));
	}

	/** Quem carrega uma pilha equilibra: a cabeça vira para um lado e a pilha quase não sai do prumo. */
	private static void aprumar(PoseStack pose) {
		final Matrix4f aqui = pose.last().pose();
		final Vector3f pe = aqui.getTranslation(new Vector3f()), cima = aqui.transformDirection(0, 1, 0, new Vector3f()).normalize();
		if (cima.y < -0.2f)
			return; // de cabeça para baixo não há prumo
		final Quaternionf gira = new Quaternionf().rotationTo(cima, new Vector3f(cima).lerp(new Vector3f(0, 1, 0), 0.75f).normalize());
		aqui.set(new Matrix4f().translation(pe).rotate(gira).translate(-pe.x, -pe.y, -pe.z).mul(aqui));
		pose.last().normal().rotateLocal(gira);
	}

	/** Um item é fino e sumiria visto de lado: fica no lugar e do tamanho em que está, em pé e virado para quem olha. */
	private static void encarar(PoseStack pose) {
		final Matrix4f aqui = pose.last().pose();
		final Vector3f onde = aqui.getTranslation(new Vector3f());
		final float tamanho = aqui.getScale(new Vector3f()).x;
		aqui.translation(onde).scale(tamanho);
		pose.last().normal().identity();
		pose.mulPose(Axis.YP.rotationDegrees(180 - Minecraft.getInstance().gameRenderer.getMainCamera().yRot()));
	}

	/** Uma vez por modelo: o meio da cabeça, a ponta do bico e o que há de mais alto bem em cima dela (a crista, o chapéu, a folhagem). */
	private void medir(BakedGeoModel modelo) {
		if (modelo == this.medido)
			return;
		this.medido = modelo;
		this.chapeus.clear();
		final GeoBone cabeca = Ossos.de(modelo, CABECA);
		if (cabeca == null)
			return;
		final float[] so = vazia(), alto = {-Float.MAX_VALUE};
		if (cabeca instanceof CuboidGeoBone cubos)
			for (GeoCube cubo : cubos.cubes)
				juntar(so, caixa(cubo));
		if (so[0] > so[1])
			return;
		final float x = (so[0] + so[1]) / 2, z = (so[4] + so[5]) / 2, perto = 0.09f;
		porCima(cabeca, x, z, perto, alto);
		this.lugar = new Lugar(x, alto[0] == -Float.MAX_VALUE ? so[3] : alto[0], z, (so[2] + so[3]) / 2, so[4]);
	}

	private static void porCima(GeoBone osso, float x, float z, float perto, float[] alto) {
		if (osso instanceof CuboidGeoBone cubos)
			for (GeoCube cubo : cubos.cubes) {
				final float[] c = caixa(cubo);
				if (c[0] <= x + perto && c[1] >= x - perto && c[4] <= z + perto && c[5] >= z - perto)
					alto[0] = Math.max(alto[0], c[3]);
			}
		for (GeoBone filho : osso.children())
			porCima(filho, x, z, perto, alto);
	}

	private static float[] vazia() {
		return new float[] {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
	}

	/** x, y e z, o menor e o maior de cada um. */
	private static float[] caixa(GeoCube cubo) {
		final float[] c = vazia();
		if (cubo.quads() != null)
			for (GeoQuad face : cubo.quads())
				if (face != null)
					for (GeoVertex v : face.vertices()) {
						c[0] = Math.min(c[0], v.posX());
						c[1] = Math.max(c[1], v.posX());
						c[2] = Math.min(c[2], v.posY());
						c[3] = Math.max(c[3], v.posY());
						c[4] = Math.min(c[4], v.posZ());
						c[5] = Math.max(c[5], v.posZ());
					}
		return c;
	}

	private static void juntar(float[] a, float[] b) {
		for (int i = 0; i < 6; i += 2) {
			a[i] = Math.min(a[i], b[i]);
			a[i + 1] = Math.max(a[i + 1], b[i + 1]);
		}
	}
}
