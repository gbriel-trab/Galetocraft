package br.galetocraft.client;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.captura.FeixeDaPena;
import br.galetocraft.client.golpe.Corpo;
import br.galetocraft.client.golpe.Evoluindo;
import br.galetocraft.client.corrida.Sombra;
import br.galetocraft.client.movimento.Maciez;
import br.galetocraft.client.tela.MostraOMundo;
import br.galetocraft.client.trabalho.CargaNaCabeca;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.animation.state.ControllerState;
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
 * Movimento: entre os clipes e o olhar passa a {@link Maciez}, que emenda um movimento no outro sem pulo e faz rabo, crista e panos
 * sentirem o caminho dele.
 * <p>
 * Rival de topete: o nome sobre a cabeça tem o mesmo tamanho a qualquer distância, para ser lido de longe, e quem perdeu a revanche baixa a
 * cabeça, deita a crista e solta a cauda e as asas (por cima da animação de ficar parado, que continua respirando).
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
	private static final DataTicket<Boolean> RIVAL = DataTicket.create("galetocraft_rival", Boolean.class);
	/** Está na mira do jogador: o nome e o nível aparecem em cima dele, sem atravessar parede. */
	private static final DataTicket<Boolean> NA_MIRA = DataTicket.create("galetocraft_na_mira", Boolean.class);
	/** Quanto o gesto de trabalho manda na cabeça: enquanto bica, ele não vira o pescoço para olhar. */
	private static final DataTicket<Float> ATENTO = DataTicket.create("galetocraft_atento", Float.class);
	private static final DataTicket<Float> CRISTA_BAIXA = DataTicket.create("galetocraft_crista_baixa", Float.class);
	/** O feixe de uma Pena o segura. */
	private static final DataTicket<FeixeDaPena.Preso> PRESO = DataTicket.create("galetocraft_preso", FeixeDaPena.Preso.class);
	/** Está evoluindo: de quantas vezes é o tamanho dele neste quadro. */
	private static final DataTicket<Float> EVOLUI = DataTicket.create("galetocraft_evolui", Float.class);
	/** A montaria de alguém: o desenho devolve a ela o quanto o passo balança o assento. */
	private static final DataTicket<GaloEntity> MONTARIA = DataTicket.create("galetocraft_montaria", GaloEntity.class);
	/** Onde ele está neste quadro, para o corpo sentir o caminho ({@link Maciez}). */
	private static final DataTicket<Maciez.Quadro> QUADRO = DataTicket.create("galetocraft_quadro", Maciez.Quadro.class);
	/** A pele do disfarce; sem ela, a da espécie. */
	private static final DataTicket<Identifier> PELE = DataTicket.create("galetocraft_pele", Identifier.class);
	/** Este é a sombra de uma corrida, e não um galeto: azulada, transparente e sem sombra no chão. */
	private static final DataTicket<Boolean> SOMBRA = DataTicket.create("galetocraft_sombra", Boolean.class);
	/** A luz própria de quem cruza o céu numa cena, de 0 a 15. */
	private static final int LUZ_NO_CEU = 14;
	private static final int AZUL = 0xA6C8FF;
	private static final ControllerState[] SEM_CLIPES = {};
	private static final float GRAU = (float) (Math.PI / 180);
	private static final float OLHAR_CABECA = 0.65f, OLHAR_PESCOCO = 0.35f;
	/** O tamanho da pálpebra das primeiras formas com o olho fechado, nos clipes aprovados. */
	private static final float OLHO_FECHADO = 1.0638f;
	private static final float OLHAR_LADO = 60, OLHAR_CIMA = 40, OLHAR_BAIXO = 50;

	private final float alturaCaixa;
	private BakedGeoModel modeloMedido;
	private float escala = 1;
	private double meiaLargura = 1.5;
	private Rosto rosto;
	private BakedGeoModel modeloLod;
	private List<List<String>> ossosLod = List.of();

	/**
	 * @param especie     id da espécie (nome dos arquivos do modelo, textura e animações)
	 * @param alturaCaixa altura da caixa de colisão (blocos): a altura que o modelo terá no jogo
	 * @param sombra      raio da sombra no chão
	 */
	public GaloRenderer(EntityRendererProvider.Context contexto, String especie, float alturaCaixa, float sombra) {
		super(contexto, new DefaultedEntityGeoModel<>(GaletocraftMod.id(especie)));
		withRenderLayer(BrilhoParcialGeoLayer::new);
		withRenderLayer(desenho -> new CargaNaCabeca<>(desenho, especie, alturaCaixa, () -> this.escala));
		withRenderLayer(br.galetocraft.client.ninho.AnilhaNoPe::new);
		withRenderLayer(desenho -> new br.galetocraft.client.itens.ItemNoCorpo<>(desenho, especie));
		withRenderLayer(CoroaAcesa::new);
		withRenderLayer(br.galetocraft.client.golpe.Pontas::new);
		if (especie.equals(br.galetocraft.vila.passagem.Passagem.galetoDoMascate()))
			withRenderLayer(desenho -> new br.galetocraft.client.vila.passagem.CargaDoMascate<>(desenho, contexto));
		this.alturaCaixa = alturaCaixa;
		this.shadowRadius = sombra;
		this.rosto = new Rosto(0.74f * alturaCaixa, 0, 0.4f * alturaCaixa);
	}

	/** Onde olhar para ver o rosto, em blocos: a altura do meio da cabeça, quanto ela avança do eixo do corpo e o lado do quadro. */
	public record Rosto(float alto, float frente, float quadro) {}

	public Rosto rosto(LivingEntityRenderState estado) {
		medir(getGeoModel().getBakedModel(getGeoModel().getModelResource(estado)));
		return this.rosto;
	}

	/**
	 * Só a frente de cada face é desenhada. Os modelos aprovados têm penas e placas finas, com a face da frente e a de
	 * trás quase no mesmo lugar: desenhando as duas (o padrão do GeckoLib), elas disputam a mesma profundidade e aparecem
	 * riscos piscando. As faces do outro lado existem no modelo, então nada fica furado.
	 */
	@Override
	public RenderType getRenderType(LivingEntityRenderState estado, Identifier textura) {
		return estado.getOrDefaultGeckolibData(SOMBRA, false) ? RenderTypes.itemEntityTranslucentCull(textura) : RenderTypes.entityCutout(textura);
	}

	@Override
	public Identifier getTextureLocation(LivingEntityRenderState estado) {
		final Identifier pele = estado.getOrDefaultGeckolibData(PELE, (Identifier) null);
		return pele != null ? pele : super.getTextureLocation(estado);
	}

	@Override
	public int getRenderColor(T animavel, @Nullable Void nada, float parcial) {
		if (animavel instanceof Sombra s)
			return ARGB.color(Math.round(255 * s.vista(parcial)), AZUL);
		if (animavel instanceof GaloEntity g && g.bravo()) { // corado de raiva, num vaivém como quem bufa
			final int frio = Math.round(195 + 30 * Mth.sin((g.tickCount + parcial) * 0.35f));
			return ARGB.color(255, frio, frio);
		}
		if (animavel instanceof GaloEntity g) {
			final int tinta = Corpo.cor(g, parcial);
			if (tinta != -1)
				return tinta;
		}
		return super.getRenderColor(animavel, nada, parcial);
	}

	@Override
	protected float getShadowRadius(LivingEntityRenderState estado) {
		return estado.getOrDefaultGeckolibData(SOMBRA, false) ? 0 : super.getShadowRadius(estado);
	}

	@Override
	protected AABB getBoundingBoxForCulling(T entidade) {
		final double folga = Math.max(0.3, this.meiaLargura * entidade.getScale() - entidade.getBbWidth() / 2 + 0.2);
		// a asa erguida do Nidhárok passa da caixa dele: olhando só para ela, ele tem de continuar ali
		return super.getBoundingBoxForCulling(entidade).inflate(folga, 0.1, folga).expandTowards(0, Math.max(0, this.alturaCaixa * entidade.getScale() - entidade.getBbHeight()), 0);
	}

	@Override
	public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float largura, float altura) {
		medir(info.model());
		final FeixeDaPena.Preso preso = info.getOrDefaultGeckolibData(PRESO, (FeixeDaPena.Preso) null);
		final float estica = preso == null ? 1 : preso.estica(), cresce = this.escala * info.getOrDefaultGeckolibData(EVOLUI, 1f);
		super.scaleModelForRender(info, largura * cresce * (2 - estica), altura * cresce * estica);
	}

	/** Mede o modelo (uma vez por modelo carregado): escala para a altura da caixa, quanto ele se abre para os lados e o rosto. */
	private void medir(BakedGeoModel modelo) {
		if (modelo == this.modeloMedido)
			return;

		final float[] caixa = caixaVazia(), cabeca = caixaVazia();

		for (GeoBone osso : modelo.topLevelBones()) {
			medir(osso, caixa);
		}

		final float alturaModelo = caixa[3] - Math.min(0, caixa[2]);

		if (alturaModelo > 0.01f) {
			this.escala = this.alturaCaixa / alturaModelo;
			this.meiaLargura = Math.max(Math.max(-caixa[0], caixa[1]), Math.max(-caixa[4], caixa[5])) * this.escala;
			// só a cabeça mesmo: a crista, o topete e as orelhas são ossos presos nela e puxariam o quadro para longe dos olhos
			final GeoBone dele = Ossos.de(modelo, "cabeca");
			if (dele != null)
				medirCubos(dele, cabeca);
			final float maior = Math.max(cabeca[1] - cabeca[0], Math.max(cabeca[3] - cabeca[2], cabeca[5] - cabeca[4]));
			if (maior > 0)
				this.rosto = peloOlho(modelo, new Rosto((cabeca[2] + cabeca[3]) / 2 * this.escala, -(cabeca[4] + cabeca[5]) / 2 * this.escala,
						Math.clamp(1.4f * maior * this.escala, 0.4f * this.alturaCaixa, 0.72f * this.alturaCaixa)));
		}

		this.modeloMedido = modelo;
	}

	/**
	 * A cabeça do baiacu é quase o corpo todo, a da morsa leva a barba até a barriga e a da tartaruga sai muito para a frente: nelas o
	 * meio da cabeça fica longe dos olhos, e o retrato cortaria o rosto. Ali quem manda no quadro são os olhos.
	 */
	private Rosto peloOlho(BakedGeoModel modelo, Rosto cabeca) {
		final GeoBone palpebras = Ossos.de(modelo, "palpebras");
		if (palpebras == null)
			return cabeca;
		final float[] olhos = caixaVazia();
		medirCubos(palpebras, olhos);
		final float alto = (olhos[2] + olhos[3]) / 2 * this.escala, frente = -(olhos[4] + olhos[5]) / 2 * this.escala;
		final boolean longe = alto - cabeca.alto() > 0.2f * cabeca.quadro() || frente - cabeca.frente() > 0.25f * cabeca.quadro();
		return longe ? new Rosto(alto - 0.05f * cabeca.quadro(), frente, cabeca.quadro()) : cabeca;
	}

	/** x mínimo, x máximo, y mínimo, y máximo, z mínimo, z máximo (blocos, pose de montagem), ainda sem nada dentro. */
	private static float[] caixaVazia() {
		return new float[] {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
	}

	private static void medir(GeoBone osso, float[] caixa) {
		medirCubos(osso, caixa);

		for (GeoBone filho : osso.children()) {
			medir(filho, caixa);
		}
	}

	private static void medirCubos(GeoBone osso, float[] caixa) {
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
	}

	@Override
	public void addRenderData(T animavel, Void nada, LivingEntityRenderState estado, float partialTick) {
		estado.addGeckolibData(DORMINDO, animavel instanceof GaloEntity galo && (galo.isDormindo() || galo.isDeitado() || galo.isDesmaiado() || galo.isLevantando() || galo.feitoCasa() != GaloEntity.FeitoCasa.NAO));
		estado.addGeckolibData(BrilhoParcialGeoLayer.APAGADO, animavel instanceof GaloEntity galo && galo.feitoCasa() == GaloEntity.FeitoCasa.APAGADA);
		estado.addGeckolibData(RIVAL, animavel instanceof GaloEntity galo && galo.papel().rival());
		// quem anda com a pessoa e ganhou nome dela usa o mesmo letreiro de quem está na mira
		estado.addGeckolibData(NA_MIRA, animavel == NivelNaMira.alvo() || animavel instanceof GaloEntity galo && !galo.papel().rival() && galo.isCustomNameVisible());
		estado.addGeckolibData(ATENTO, animavel instanceof GaloEntity galo ? galo.atento(estado.getAnimatableAge()) : 0f);
		estado.addGeckolibData(CRISTA_BAIXA, animavel instanceof GaloEntity galo ? galo.cristaBaixa(partialTick) : 0f);
		estado.addGeckolibData(MONTARIA, animavel instanceof GaloEntity galo && galo.montaria() ? galo : null);
		if (animavel instanceof GaloEntity galo && !galo.soDesenho && !galo.isVehicle() && !galo.isPassenger()) {
			final float corpo = Maciez.de(galo).virar(estado.ageInTicks, estado.bodyRot);
			estado.yRot = Maciez.volta(estado.yRot + estado.bodyRot - corpo);
			estado.bodyRot = corpo;
		}
		estado.addGeckolibData(QUADRO, animavel instanceof GaloEntity galo ? new Maciez.Quadro(Maciez.de(galo), estado.ageInTicks, estado.x, estado.y, estado.z, estado.bodyRot,
				galo.onGround(), galo.emRinha(), galo.soDesenho || galo.isDormindo() || galo.isDeitado() || galo.isPassenger(), this.escala * estado.scale) : null);
		estado.addGeckolibData(SOMBRA, animavel instanceof Sombra);
		estado.addGeckolibData(PELE, animavel instanceof GaloEntity galo && galo.disfarce() != null
				? GaletocraftMod.id("textures/entity/" + galo.especie() + "_" + galo.disfarce() + ".png") : null);
		estado.addGeckolibData(BrilhoParcialGeoLayer.SEM_BRILHO, animavel instanceof Sombra);
		if (animavel instanceof GaloEntity galo && galo.papel() == Papel.NO_CEU)
			estado.lightCoords = LightTexture.pack(Math.max(LUZ_NO_CEU, LightTexture.block(estado.lightCoords)), LightTexture.sky(estado.lightCoords));
		if (animavel instanceof GaloEntity galo) { // a luz da pancada bate nele
			final float evolui = Evoluindo.claro(galo, partialTick), clareia = Math.max(evolui, Corpo.clareia(galo, partialTick));
			final int luz = Math.max(Math.round(15 * evolui), Corpo.luz(galo, partialTick));
			estado.addGeckolibData(EVOLUI, Evoluindo.tamanho(galo, partialTick));
			if (luz > 0)
				estado.lightCoords = LightTexture.pack(Math.max(LightTexture.block(estado.lightCoords), luz), LightTexture.sky(estado.lightCoords));
			if (clareia > 0)
				estado.addGeckolibData(DataTickets.PACKED_OVERLAY, OverlayTexture.pack(clareia, false));
		}
		final FeixeDaPena.Preso preso = animavel instanceof GaloEntity galo ? FeixeDaPena.preso(galo, partialTick) : null;
		estado.addGeckolibData(PRESO, preso);
		if (preso != null) {
			estado.x += preso.treme();
			estado.y += preso.sobe();
			estado.lightCoords = LightTexture.pack(Math.max(LightTexture.block(estado.lightCoords), Math.min(15, preso.luz())), LightTexture.sky(estado.lightCoords));
			estado.addGeckolibData(DataTickets.PACKED_OVERLAY, OverlayTexture.pack(preso.clareia(), false));
		}
	}

	/** Quem a Pena pegou some daqui na hora: o que se vê é o que o feixe puxa. E some quem tapa o que uma tela está mostrando. */
	@Override
	public boolean shouldRender(T animavel, Frustum vista, double x, double y, double z) {
		if (animavel instanceof Sombra s && s.vista(1) < 0.04f)
			return false;
		final FeixeDaPena.Preso preso = animavel instanceof GaloEntity galo ? FeixeDaPena.preso(galo, 1) : null;
		return (preso == null || !preso.some()) && !MostraOMundo.some(animavel) && super.shouldRender(animavel, vista, x, y, z);
	}

	/** Quem está na mira mostra nome e nível, mesmo sem etiqueta; com a interface escondida (F1), nada. */
	@Override
	public boolean shouldShowName(T animavel, double distanciaAoQuadrado) {
		if (animavel instanceof Sombra s)
			return Minecraft.renderNames() && s.vista(1) > 0.15f;
		if (animavel != NivelNaMira.alvo())
			return super.shouldShowName(animavel, distanciaAoQuadrado);
		final Minecraft mc = Minecraft.getInstance();
		return Minecraft.renderNames() && mc.player != null && !animavel.isInvisibleTo(mc.player);
	}

	@Override
	protected Component getNameTag(T animavel) {
		if (!(animavel instanceof GaloEntity galo))
			return super.getNameTag(animavel);
		return galo.papel().rival() ? NivelNaMira.comNivel(super.getNameTag(animavel), galo)
				: galo == NivelNaMira.alvo() ? NivelNaMira.rotulo(galo) : super.getNameTag(animavel);
	}

	/**
	 * O nome do rival, o de quem está na mira e o que a pessoa deu a quem anda com ela são um letreiro: letra com contorno escuro, acesa também à noite, do mesmo
	 * tamanho das letras da tela a qualquer distância. O do rival aparece atrás de blocos, apagado, como os nomes do Minecraft; o de quem está
	 * na mira, não. O nome dos outros é o do próprio Minecraft.
	 */
	@Override
	protected void submitNameTag(LivingEntityRenderState estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		final boolean rival = estado.getOrDefaultGeckolibData(RIVAL, false), sombra = estado.getOrDefaultGeckolibData(SOMBRA, false);
		if (estado.nameTag == null || estado.nameTagAttachment == null || !rival && !sombra && !estado.getOrDefaultGeckolibData(NA_MIRA, false)) {
			super.submitNameTag(estado, pose, fila, camera);
			return;
		}
		letreiro(pose, fila, camera, estado.nameTagAttachment.add(0, 0.1, 0), estado.nameTag, sombra ? AZUL : 0xFFFFFF, rival || sombra);
	}

	/** Letras no mundo do mesmo tamanho das da tela, a qualquer distância, com contorno escuro e acesas também à noite. */
	public static void letreiro(PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera, Vec3 onde, Component texto, int cor, boolean atrasDeBlocos) {
		// um pontinho da letra = os pontinhos da tela que a interface usa: nem borra de longe nem vira cartaz de perto
		final Vector3f daCamera = pose.last().pose().transformPosition((float) onde.x, (float) onde.y, (float) onde.z, new Vector3f());
		final float longe = Math.max(0.5f, -camera.orientation.transformInverse(daCamera).z), letra = longe * pontinho();
		final FormattedCharSequence linha = texto.getVisualOrderText();
		final float x = -Minecraft.getInstance().font.width(linha) / 2f;
		pose.pushPose();
		pose.translate(onde.x, onde.y + 12 * letra, onde.z);
		pose.mulPose(camera.orientation);
		pose.scale(letra, -letra, letra);
		if (atrasDeBlocos)
			fila.submitText(pose, x, 0, linha, false, Font.DisplayMode.SEE_THROUGH, LightTexture.FULL_BRIGHT, 0x60000000 | cor, 0, 0);
		fila.submitText(pose, x, 0, linha, false, Font.DisplayMode.NORMAL, LightTexture.FULL_BRIGHT, 0xFF000000 | cor, 0, 0xFF24140A);
		// de novo, um fio à frente: só com o do Minecraft o contorno às vezes engole pedaços das letras
		pose.translate(0, 0, 0.3f);
		fila.submitText(pose, x, 0, linha, false, Font.DisplayMode.NORMAL, LightTexture.FULL_BRIGHT, 0xFF000000 | cor, 0, 0);
		pose.popPose();
	}

	/** Quanto mede, a um bloco de distância, um pontinho de letra da interface. */
	private static float pontinho() {
		final Minecraft mc = Minecraft.getInstance();
		final double zoom = mc.player == null ? 1 : mc.player.getFieldOfViewModifier(mc.options.getCameraType().isFirstPerson(), mc.options.fovEffectScale().get().floatValue());
		return (float) (2 * Math.tan(Math.toRadians(mc.options.fov().get() * zoom) / 2) * mc.getWindow().getGuiScale() / Math.max(1, mc.getWindow().getHeight()));
	}

	/** O desmaio é animado: sem o giro de 90° da morte vanilla. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState estado) {
		return 0;
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots ossos) {
		final Maciez.Quadro quadro = info.getOrDefaultGeckolibData(QUADRO, (Maciez.Quadro) null);
		final double longe = info.renderState().distanceToCameraSq;
		if (quadro != null)
			quadro.dele().passar(info.model(), quadro, longe, info.getOrDefaultGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES, SEM_CLIPES), ossos);
		olhar(info, ossos);
		if (quadro != null)
			quadro.dele().balancar(info.model(), quadro, longe, ossos);
		baixarCrista(info.model(), info.getOrDefaultGeckolibData(CRISTA_BAIXA, 0f), ossos);
		balancar(info, ossos);
		debater(info, ossos);
		ossos.ifPresent("piscar", GaloRenderer::noTamanho);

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

	/**
	 * A pálpebra das primeiras formas se esconde encolhendo até quase nada. Se ele pisca bem na hora em que outro clipe também fecha os
	 * olhos dele, os dois tamanhos se multiplicam: aqui ela para no de olho fechado, em vez de tapar a tela.
	 */
	private static void noTamanho(BoneSnapshot palpebra) {
		palpebra.setScale(Math.min(palpebra.getScaleX(), OLHO_FECHADO), Math.min(palpebra.getScaleY(), OLHO_FECHADO), Math.min(palpebra.getScaleZ(), OLHO_FECHADO));
	}

	/** Soma o olhar (inclinação e giro da cabeça em relação ao corpo) à cabeça e ao pescoço já animados. */
	private static void olhar(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots ossos) {
		if (info.getOrDefaultGeckolibData(DORMINDO, false) || info.getOrDefaultGeckolibData(DataTickets.IS_DEAD_OR_DYING, false))
			return;

		final float olha = (1 - 0.85f * info.getOrDefaultGeckolibData(ATENTO, 0f)) * GRAU;
		final float cima = Math.clamp(info.getOrDefaultGeckolibData(DataTickets.ENTITY_PITCH, 0f), -OLHAR_CIMA, OLHAR_BAIXO) * olha;
		final float lado = Math.clamp(info.getOrDefaultGeckolibData(DataTickets.ENTITY_YAW, 0f), -OLHAR_LADO, OLHAR_LADO) * olha;

		ossos.ifPresent("pescoco", osso -> {
			osso.setRotX(osso.getRotX() - cima * OLHAR_PESCOCO);
			osso.setRotY(osso.getRotY() - lado * OLHAR_PESCOCO);
		});
		// quem é só cabeça vira o corpo todo: a metade já basta
		final float quanto = Ossos.soCabeca(info.model()) ? OLHAR_CABECA * 0.6f : OLHAR_CABECA;
		ossos.ifPresent(Ossos.nome(info.model(), "cabeca"), osso -> {
			osso.setRotX(osso.getRotX() - cima * quanto);
			osso.setRotY(osso.getRotY() - lado * quanto);
		});
	}

	/** Quanto o corpo (ou a nuvem) da montaria subiu ou desceu neste quadro: quem está sentado nela vai junto. */
	private void balancar(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots ossos) {
		final GaloEntity galo = info.getOrDefaultGeckolibData(MONTARIA, (GaloEntity) null);
		final var sela = galo == null ? null : br.galetocraft.casa.ColoFichas.sela(galo.especie());
		if (sela == null)
			return;
		final float[] sobe = {0};
		ossos.ifPresent(galo.especie(), osso -> sobe[0] += osso.getTranslateY());
		ossos.ifPresent(sela.osso(), osso -> sobe[0] += osso.getTranslateY());
		galo.balanco = sobe[0] / 16 * this.escala;
		sela.abre().forEach((parte, graus) -> girar(ossos, parte, -graus, 0));
		// quem monta, em primeira pessoa, não fica com a nuca dele na frente da mira
		final var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() != null && mc.getCameraEntity().getVehicle() == galo && (sela.nado() == null || !galo.deitadoNaAgua()))
			for (String parte : sela.some())
				ossos.ifPresent(parte, osso -> osso.skipRender(true).skipChildrenRender(true));
	}

	/** Preso no feixe da Pena, ele bate as asas e sacode a cabeça, por cima da animação que estiver tocando. */
	private static void debater(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots ossos) {
		final FeixeDaPena.Preso preso = info.getOrDefaultGeckolibData(PRESO, (FeixeDaPena.Preso) null);
		if (preso == null || preso.asas() <= 0)
			return;
		final float t = info.renderState().ageInTicks, bate = preso.asas() * (24 + 20 * (float) Math.sin(t * 1.5f));
		final String cabeca = Ossos.nome(info.model(), "cabeca");
		girar(ossos, Ossos.nome(info.model(), "asa_e"), 0, -bate);
		girar(ossos, Ossos.nome(info.model(), "asa_d"), 0, bate);
		girar(ossos, cabeca, preso.asas() * 5 * (float) Math.sin(t * 0.8f), preso.asas() * 7 * (float) Math.sin(t * 1.1f));
		ossos.ifPresent(cabeca, osso -> osso.setRotY(osso.getRotY() + preso.asas() * 15 * (float) Math.sin(t * 1.3f) * GRAU));
		girar(ossos, Ossos.nome(info.model(), "cauda"), preso.asas() * 10 * (float) Math.sin(t * 1.2f), 0);
	}

	/** Pose de quem perdeu a revanche, com peso de 0 (nada) a 1: cabeça baixa, crista deitada, cauda e asas caídas. */
	private static void baixarCrista(BakedGeoModel modelo, float peso, BoneSnapshots ossos) {
		if (peso <= 0)
			return;
		girar(ossos, "peito", -10 * peso, 0);
		girar(ossos, "pescoco", -14 * peso, 0);
		girar(ossos, Ossos.nome(modelo, "cabeca"), (Ossos.soCabeca(modelo) ? -18 : -34) * peso, 0);
		girar(ossos, "crista", 38 * peso, 0);
		girar(ossos, Ossos.nome(modelo, "cauda"), 30 * peso, 0);
		girar(ossos, Ossos.nome(modelo, "asa_e"), 0, 10 * peso);
		girar(ossos, Ossos.nome(modelo, "asa_d"), 0, -10 * peso);
	}

	/** Soma um giro (graus) ao osso, se o modelo tem esse osso. */
	private static void girar(BoneSnapshots ossos, String nome, float x, float z) {
		ossos.ifPresent(nome, osso -> {
			osso.setRotX(osso.getRotX() + x * GRAU);
			osso.setRotZ(osso.getRotZ() + z * GRAU);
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
