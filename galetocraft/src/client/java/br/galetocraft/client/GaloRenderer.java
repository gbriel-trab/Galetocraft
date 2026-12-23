package br.galetocraft.client;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/**
 * Desenha um galo do Galetocraft com o modelo do GeckoLib:
 * assets/galetocraft/geckolib/models/entity/&lt;id&gt;.geo.json + textures/entity/&lt;id&gt;.png.
 * O brilho (textures/entity/&lt;id&gt;_glowmask.png) só é redesenhado nos ossos '_brilho'.
 * <p>
 * Tamanho: o modelo é escalado para ter a altura da caixa de colisão da espécie (medida na pose de montagem, do
 * chão ao ponto mais alto), então o modelo pode vir em qualquer escala. A caixa de visibilidade cresce para os lados
 * o quanto o modelo passa da caixa de colisão (asas, cauda, leques), para não sumir na borda da tela.
 * <p>
 * Olhar: depois das animações, a cabeça e o pescoço giram na direção em que o galo olha (como o {@code q.look} do
 * Cobblemon): 65% na cabeça e 35% no pescoço, até 60° para os lados, 40° para cima e 50° para baixo. Dormindo,
 * desmaiado ou se levantando, não olha. O corpo não tomba de lado ao morrer: a animação de desmaio faz a queda.
 * <p>
 * LOD (nível de detalhe): o modelo pode separar as peças miúdas em ossos '_lod1', '_lod2' e '_lod3'. De longe elas
 * viram 1 ou 2 pixels, então são escondidas: nível 1 a partir de 16 blocos, 2 a partir de 32, 3 a partir de 48.
 * A distância é corrigida pela resolução e pelo campo de visão (em 4K ou com FOV fechado o galo parece maior,
 * então os detalhes somem mais longe); com a luneta, tudo aparece.
 */
public class GaloRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T, LivingEntityRenderState> {
	private static final double[] DISTANCIA_LOD = {16, 32, 48};
	private static final double TAN_FOV_REFERENCIA = Math.tan(Math.toRadians(70) / 2);
	private static final DataTicket<Boolean> DORMINDO = DataTicket.create("galetocraft_dormindo", Boolean.class);
	private static final float GRAU = (float) (Math.PI / 180);
	private static final float OLHAR_CABECA = 0.65f, OLHAR_PESCOCO = 0.35f;
	private static final float OLHAR_LADO = 60, OLHAR_CIMA = 40, OLHAR_BAIXO = 50;

	private final float alturaCaixa;
	private BakedGeoModel modeloMedido;
	private float escala = 1;
	private double meiaLargura = 1.5;
	private BakedGeoModel modeloLod;
	private List<List<String>> ossosLod = List.of();

	/**
	 * @param especie     id da espécie (nome dos arquivos do modelo, textura e animações)
	 * @param alturaCaixa altura da caixa de colisão (blocos): a altura que o modelo terá no jogo
	 * @param sombra      raio da sombra no chão
	 */
	public GaloRenderer(EntityRendererProvider.Context contexto, String especie, float alturaCaixa, float sombra) {
		super(contexto, new Modelo<>(especie));
		withRenderLayer(BrilhoParcialGeoLayer::new);
		this.alturaCaixa = alturaCaixa;
		this.shadowRadius = sombra;
	}

	/**
	 * Modelo da espécie com dois arquivos de animação: os clipes aprovados em &lt;id&gt;.animation.json e os complementos
	 * (dormir, piscar, desmaio, manias...) em &lt;id&gt;_vida.animation.json, procurados quando o clipe não está no primeiro.
	 */
	private static final class Modelo<T extends GeoAnimatable> extends DefaultedEntityGeoModel<T> {
		private final Identifier[] complementos;

		Modelo(String especie) {
			super(GaletocraftMod.id(especie));
			this.complementos = new Identifier[] {buildFormattedAnimationPath(GaletocraftMod.id(especie + "_vida"))};
		}

		@Override
		public Identifier[] getAnimationResourceFallbacks(T animavel) {
			return this.complementos;
		}
	}

	/**
	 * Só a frente de cada face é desenhada. Os modelos aprovados têm penas e placas finas, com a face da frente e a de
	 * trás quase no mesmo lugar: desenhando as duas (o padrão do GeckoLib), elas disputam a mesma profundidade e aparecem
	 * riscos piscando. As faces do outro lado existem no modelo, então nada fica furado.
	 */
	@Override
	public RenderType getRenderType(LivingEntityRenderState estado, Identifier textura) {
		return RenderTypes.entityCutout(textura);
	}

	@Override
	protected AABB getBoundingBoxForCulling(T entidade) {
		final double folga = Math.max(0.3, this.meiaLargura - entidade.getBbWidth() / 2 + 0.2);
		return super.getBoundingBoxForCulling(entidade).inflate(folga, 0.1, folga);
	}

	@Override
	public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float largura, float altura) {
		medir(info.model());
		super.scaleModelForRender(info, largura * this.escala, altura * this.escala);
	}

	/** Mede o modelo (uma vez por modelo carregado): escala para a altura da caixa e quanto ele se abre para os lados. */
	private void medir(BakedGeoModel modelo) {
		if (modelo == this.modeloMedido)
			return;

		// x mínimo, x máximo, y mínimo, y máximo, z mínimo, z máximo (blocos, pose de montagem)
		final float[] caixa = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};

		for (GeoBone osso : modelo.topLevelBones()) {
			medir(osso, caixa);
		}

		final float alturaModelo = caixa[3] - Math.min(0, caixa[2]);

		if (alturaModelo > 0.01f) {
			this.escala = this.alturaCaixa / alturaModelo;
			this.meiaLargura = Math.max(Math.max(-caixa[0], caixa[1]), Math.max(-caixa[4], caixa[5])) * this.escala;
		}

		this.modeloMedido = modelo;
	}

	private static void medir(GeoBone osso, float[] caixa) {
		if (osso instanceof CuboidGeoBone cubos) {
			for (GeoCube cubo : cubos.cubes) {
				if (cubo.quads() == null)
					continue;

				for (GeoQuad face : cubo.quads()) {
					if (face == null)
						continue;

					for (GeoVertex v : face.vertices()) {
						caixa[0] = Math.min(caixa[0], v.posX());
						caixa[1] = Math.max(caixa[1], v.posX());
						caixa[2] = Math.min(caixa[2], v.posY());
						caixa[3] = Math.max(caixa[3], v.posY());
						caixa[4] = Math.min(caixa[4], v.posZ());
						caixa[5] = Math.max(caixa[5], v.posZ());
					}
				}
			}
		}

		for (GeoBone filho : osso.children()) {
			medir(filho, caixa);
		}
	}

	@Override
	public void addRenderData(T animavel, Void nada, LivingEntityRenderState estado, float partialTick) {
		estado.addGeckolibData(DORMINDO, animavel instanceof GaloEntity galo && (galo.isDormindo() || galo.isDesmaiado() || galo.isLevantando()));
	}

	/** O desmaio é animado: sem o giro de 90° da morte vanilla. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState estado) {
		return 0;
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots ossos) {
		olhar(info, ossos);

		final int nivel = nivelDeDetalhe(info.renderState().distanceToCameraSq);

		if (nivel == 0)
			return;

		final List<List<String>> porNivel = ossosLod(info.model());

		for (int n = 1; n <= nivel && n < porNivel.size(); n++) {
			for (String nome : porNivel.get(n)) {
				ossos.ifPresent(nome, osso -> osso.skipRender(true));
			}
		}
	}

	/** Soma o olhar (inclinação e giro da cabeça em relação ao corpo) à cabeça e ao pescoço já animados. */
	private static void olhar(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots ossos) {
		if (info.getOrDefaultGeckolibData(DORMINDO, false) || info.getOrDefaultGeckolibData(DataTickets.IS_DEAD_OR_DYING, false))
			return;

		final float cima = Math.clamp(info.getOrDefaultGeckolibData(DataTickets.ENTITY_PITCH, 0f), -OLHAR_CIMA, OLHAR_BAIXO) * GRAU;
		final float lado = Math.clamp(info.getOrDefaultGeckolibData(DataTickets.ENTITY_YAW, 0f), -OLHAR_LADO, OLHAR_LADO) * GRAU;

		ossos.ifPresent("pescoco", osso -> {
			osso.setRotX(osso.getRotX() - cima * OLHAR_PESCOCO);
			osso.setRotY(osso.getRotY() - lado * OLHAR_PESCOCO);
		});
		ossos.ifPresent("cabeca", osso -> {
			osso.setRotX(osso.getRotX() - cima * OLHAR_CABECA);
			osso.setRotY(osso.getRotY() - lado * OLHAR_CABECA);
		});
	}

	/** 0 = completo; 1, 2, 3 = esconde os ossos '_lod1', '_lod2', '_lod3' (cumulativo). */
	private static int nivelDeDetalhe(double distanciaAoQuadrado) {
		final Minecraft mc = Minecraft.getInstance();

		if (mc.player != null && mc.player.isScoping())
			return 0;

		final double fov = Math.toRadians(mc.options.fov().get());
		final double altura = Math.max(mc.getWindow().getHeight(), 1);
		// distância "equivalente" num monitor 1080p com FOV 70: o que importa é o tamanho do galo em pixels
		final double distancia = Math.sqrt(distanciaAoQuadrado) * (1080.0 / altura) * (Math.tan(fov / 2) / TAN_FOV_REFERENCIA);
		int nivel = 0;

		for (double limite : DISTANCIA_LOD) {
			if (distancia >= limite)
				nivel++;
		}

		return nivel;
	}

	/** Nomes dos ossos de cada nível de LOD (lidos do modelo uma vez e guardados). */
	private List<List<String>> ossosLod(BakedGeoModel modelo) {
		if (modelo != this.modeloLod) {
			final List<List<String>> porNivel = new ArrayList<>();

			for (int n = 0; n <= DISTANCIA_LOD.length; n++) {
				porNivel.add(new ArrayList<>());
			}

			for (GeoBone osso : modelo.topLevelBones()) {
				coletar(osso, porNivel);
			}

			this.modeloLod = modelo;
			this.ossosLod = porNivel;
		}

		return this.ossosLod;
	}

	private static void coletar(GeoBone osso, List<List<String>> porNivel) {
		final String nome = osso.name();
		final int i = nome.lastIndexOf("_lod");

		if (i >= 0) {
			try {
				final int n = Integer.parseInt(nome.substring(i + 4));

				if (n > 0 && n < porNivel.size())
					porNivel.get(n).add(nome);
			}
			catch (NumberFormatException ignorado) {
				// não é um osso de LOD
			}
		}

		for (GeoBone filho : osso.children()) {
			coletar(filho, porNivel);
		}
	}
}
