package br.galetocraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.GeoRenderer;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Camada de brilho otimizada.
 * <p>
 * A {@link AutoGlowingGeoLayer} padrão do GeckoLib redesenha o modelo INTEIRO uma segunda vez com a textura
 * {@code _glowmask}. Esta versão percorre os mesmos ossos (para pegar as mesmas poses e animações), mas só manda
 * para a placa de vídeo os cubos dos ossos terminados em {@value #SUFIXO}: chamas, gemas e pontas de fogo.
 * O modelo põe as peças que brilham nesses ossos (ver docs/animacao/CONTRATO_RIG.md).
 * <p>
 * A máscara é opcional: espécie sem {@code <id>_glowmask.png} não desenha esta camada (o GeckoLib desenharia a
 * textura "faltando" por cima do modelo).
 */
public class BrilhoParcialGeoLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends AutoGlowingGeoLayer<T, O, R> {
	public static final String SUFIXO = "_brilho";
	/** A casa que anda de luzes apagadas: em vez de brilhar, a janela e os lampiões ficam escuros. O modelo é o mesmo. */
	public static final DataTicket<Boolean> APAGADO = DataTicket.create("galetocraft_apagado", Boolean.class);
	/** Uma sombra não brilha. */
	public static final DataTicket<Boolean> SEM_BRILHO = DataTicket.create("galetocraft_sem_brilho", Boolean.class);
	/** A cor que tira a luz do vidro amarelo. */
	private static final int SEM_LUZ = 0xFF2A33E0;

	public BrilhoParcialGeoLayer(GeoRenderer<T, O, R> renderer) {
		super(renderer);
	}

	@Override
	public void submitRenderTask(RenderPassInfo<R> info, SubmitNodeCollector tarefas) {
		if (!info.willRender() || info.renderState().getOrDefaultGeckolibData(SEM_BRILHO, false) || !temMascara(getTextureResource(info.renderState())))
			return;

		if (!temOssosDeBrilho(info.model())) {      // modelo exportado sem otimizar: brilho no modelo inteiro (como antes)
			super.submitRenderTask(info, tarefas);
			return;
		}

		final boolean apagado = info.renderState().getOrDefaultGeckolibData(APAGADO, false);
		final RenderType tipo = apagado ? RenderTypes.entityCutoutNoCull(this.renderer.getTextureLocation(info.renderState())) : semOrdenar(info.renderState());

		if (tipo == null)
			return;

		final int luz = apagado ? info.packedLight() : getBrightness(info.renderState());
		final int overlay = info.packedOverlay();
		final int cor = apagado ? ARGB.multiply(info.renderColor(), SEM_LUZ) : info.renderColor();

		tarefas.order(1).submitCustomGeometry(info.poseStack(), tipo, (pose, vertices) -> {
			final PoseStack pilha = info.poseStack();

			pilha.pushPose();
			pilha.last().set(pose);
			info.renderPosed(() -> {
				for (GeoBone osso : info.model().topLevelBones()) {
					desenhar(info, pilha, osso, vertices, luz, overlay, cor);
				}
			});
			pilha.popPose();
		});
	}

	/**
	 * A mesma luz do GeckoLib, mas sem pôr as faces em ordem a cada galeto. A ordem só faria diferença entre duas faces transparentes à
	 * vista no mesmo ponto; aqui o corpo já foi pintado, e só passa a face que está na frente dele.
	 */
	private static final Map<Identifier, RenderType> SEM_ORDENAR = new HashMap<>();
	private static boolean ordenando;

	/** Para a prova comparar: com {@code true}, volta a pôr as faces em ordem, como o GeckoLib faz. */
	public static void testeOrdenar(boolean sim) {
		ordenando = sim;
	}

	private RenderType semOrdenar(R estado) {
		final RenderType tipo = getRenderType(estado);
		if (tipo == null || ordenando || estado instanceof EntityRenderState e && (e.isInvisible || e.appearsGlowing()) || shouldRespectWorldLighting(estado) || shouldAddZOffset(estado))
			return tipo;
		return SEM_ORDENAR.computeIfAbsent(getTextureResource(estado), textura -> RenderType.create("galetocraft_brilho", RenderSetup.builder(tipo.pipeline()).withTexture("Sampler0", textura).createRenderSetup()));
	}

	/** A textura _glowmask existe? (consultado uma vez por textura). */
	private final Map<Identifier, Boolean> mascaras = new HashMap<>();

	private boolean temMascara(Identifier mascara) {
		return this.mascaras.computeIfAbsent(mascara, id -> Minecraft.getInstance().getResourceManager().getResource(id).isPresent());
	}

	private BakedGeoModel ultimoModelo;
	private boolean ultimoTemBrilho;

	private boolean temOssosDeBrilho(BakedGeoModel modelo) {
		if (modelo != this.ultimoModelo) {
			this.ultimoModelo = modelo;
			this.ultimoTemBrilho = false;
			for (GeoBone osso : modelo.topLevelBones()) {
				if (procurar(osso)) {
					this.ultimoTemBrilho = true;
					break;
				}
			}
		}
		return this.ultimoTemBrilho;
	}

	private static boolean procurar(GeoBone osso) {
		if (osso.name().contains(SUFIXO))
			return true;
		for (GeoBone filho : osso.children()) {
			if (procurar(filho))
				return true;
		}
		return false;
	}

	/** Mesma ordem de transformações do GeckoLib, mas só desenha os cubos dos ossos de brilho. */
	private static <R extends GeoRenderState> void desenhar(RenderPassInfo<R> info, PoseStack pilha, GeoBone osso,
			VertexConsumer vertices, int luz, int overlay, int cor) {
		pilha.pushPose();
		RenderUtil.prepMatrixForBone(pilha, osso);

		if (osso.name().contains(SUFIXO))
			osso.render(info, pilha, vertices, luz, overlay, cor);

		if (osso.frameSnapshot == null || !osso.frameSnapshot.areChildrenHidden()) {
			for (GeoBone filho : osso.children()) {
				desenhar(info, pilha, filho, vertices, luz, overlay, cor);
			}
		}

		pilha.popPose();
	}
}
