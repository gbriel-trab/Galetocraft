package br.galetocraft.client.itens;

import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import br.galetocraft.GaletocraftMod;
import br.galetocraft.trabalho.Talento;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import br.galetocraft.client.Ossos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDeRinha;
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
 * O que o galeto leva para a Rinha aparece nele: o chapéu na cabeça, o guizo no peito, as botinas nos pés, a marmita nas costas. É a mesma
 * escultura do item, medida em cada modelo (o tamanho da cabeça manda no tamanho do item) e presa ao osso, para ir junto com o movimento. Ao
 * vestir, ele cresce no lugar; quando acaba o que tinha para fazer, cai. Quem não leva nada não custa nada.
 */
public final class ItemNoCorpo<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
	/** Onde o item fica: em volta da testa, na cara, em cima da cabeça, no pescoço, nas costas e nos pés. */
	private enum Onde { TESTA, CARA, CABECA, PESCOCO, COSTAS, PES }

	/** @param ha há quantos ticks vestiu (ou deixou cair) */
	private record Veste(ItemStackRenderState item, ItemDeRinha qual, float ha, boolean caindo, float balanca) {}

	/** O chapéu do trabalho que está fazendo, a pena de quem é mestre nele e a estrela do galeto do dia (null = não tem). */
	private record Oficio(@Nullable Veste chapeu, @Nullable Veste pena, @Nullable Veste estrela) {}

	/**
	 * No modelo inteiro, em blocos e sem a escala do desenho.
	 * @param lado a largura da cabeça, a medida de tudo
	 * @param cabeca a caixa da cabeça, sem crista nem bico
	 * @param peito quanto há de peito embaixo da cabeça; quem anda de cabeça baixa não tem nenhum, e aí o item fica no queixo
	 * @param costas onde o corpo acaba, saindo do meio dele para trás: a altura, o fundo, o ângulo do corpo (90 em pé, 0 deitado) e a largura
	 * @param peD a caixa do pé, que pode não existir
	 */
	private record Lugares(float lado, float[] cabeca, float cabecaX, float cabecaTopo, float cabecaZ, float peito, float peitoY, float peitoZ, float costasY, float costasZ,
			float[] costas, float @Nullable [] peD, float @Nullable [] peE) {}

	private static final DataTicket<ItemStackRenderState> SELA = DataTicket.create("galetocraft_sela", ItemStackRenderState.class);
	private static final DataTicket<Veste> VESTE = DataTicket.create("galetocraft_veste", Veste.class);
	private static final DataTicket<Oficio> OFICIO = DataTicket.create("galetocraft_oficio", Oficio.class);
	private static final float CRESCE = 7, CAI = 9;
	/** O chapéu do trabalho, em larguras de cabeça, e quanto ele entra nela. */
	private static final float CHAPEU = 1.42f, ENTERRA = 0.07f;
	private static final float[] SEM_PLUMAGEM = { 1, 0 };
	/** Cabeça pequena debaixo de muita pena: o chapéu cresce (vezes) e fica mais para cima (em partes dele). */
	private static final Map<String, float[]> PLUMAGEM = Map.of("renacoco", new float[] { 1.45f, 0.06f });
	/** A estrela, em larguras de cabeça, e onde ela fica na escultura dela: abaixo do meio e na frente, em partes do tamanho. */
	private static final float ESTRELA = 0.95f, ESTRELA_BAIXO = 0.22f, ESTRELA_FRENTE = 0.4f;
	/** Além daqui, em blocos, ele seria um ponto na tela. */
	private static final double LONGE = 48;

	/**
	 * O rosto de quem tem coroa, aba de capuz ou chifre no mesmo osso da cabeça, em pixels do modelo: quanto ele vai para cada lado, o queixo, a
	 * testa, a frente e a nuca. Nos outros, o rosto é a cabeça inteira.
	 */
	private static final Map<String, float[]> ROSTO = Map.of("pirococo", new float[] { 4.6f, 49.2f, 56, -11, -0.5f }, "vesperon", new float[] { 3.6f, 20, 25.4f, -12.3f, -5.8f }, "abissario", new float[] { 3.6f, 21.4f, 27, -7.8f, -1.5f }, "orcarrasco", new float[] { 6.2f, 32.5f, 38.9f, -15, -4.5f },
			"nidharok", new float[] { 7.5f, 38, 49.5f, -56, -41 }, "cocorvolt", new float[] { 4.1f, 34.5f, 42, -9.3f, -1.5f });

	/**
	 * As costas de quem tem corcova torta, uma ilha nelas, asas que se juntam atrás ou a crista até o rabo: a altura e o fundo do meio, quanto elas
	 * descem para trás (graus) e a largura.
	 */
	private static final Map<String, float[]> COSTAS = Map.of("nidharok", new float[] { 60, 5, 30, 32 }, "glacibala", new float[] { 39, 3, 4, 26 },
			"medusiria", new float[] { 22, 4.5f, 75, 10.5f }, "abissolume", new float[] { 16, 4, 20, 14 }, "abissario", new float[] { 18.3f, 5.6f, 64, 9.5f });

	/** As garras de quem tem a pata grande demais para uma bota, em pixels: quanto fica de fora de cada lado e na frente. */
	private static final Map<String, float[]> GARRAS = Map.of("nidharok", new float[] { 7.5f, 7.5f });

	/** O peito de quem anda com a cabeça longe dele, ou com a barbela e o broche na frente do pescoço: a altura e a frente. */
	private static final Map<String, float[]> PEITO = Map.of("nidharok", new float[] { 26, -28 }, "pirococo", new float[] { 44, -9.5f });

	private final String especie;
	private @Nullable BakedGeoModel medido;
	private @Nullable Lugares lugares;

	public ItemNoCorpo(GeoRenderer<T, Void, LivingEntityRenderState> desenho, String especie) {
		super(desenho);
		this.especie = especie;
	}

	private static Onde onde(ItemDeRinha i) {
		return switch (i) {
			case CHAPEU_DE_PALHA, SOMBRINHA -> Onde.CABECA;
			case OCULOS_DE_AVIADOR, ANTOLHOS -> Onde.TESTA;
			case MASCARA_DE_BAILE -> Onde.CARA;
			case BOTINA, CANELEIRA -> Onde.PES;
			case MATRACA, TAIKO, PONCHO, GONGO, CATAVENTO, PIPA, BUMERANGUE, LUNETA, PEDRA_DE_AMOLAR, CAIXINHA_DE_MUSICA -> Onde.COSTAS;
			default -> i.uso == ItemDeRinha.Uso.MARMITA ? Onde.COSTAS : Onde.PESCOCO;
		};
	}

	/** Fica na cabeça: some enquanto ele usa o chapéu do trabalho. */
	private static boolean naCabeca(ItemDeRinha i) {
		return onde(i) == Onde.CABECA || onde(i) == Onde.TESTA || onde(i) == Onde.CARA;
	}

	/** Até onde vai o chapéu deste trabalho, em dezesseis avos do tamanho dele: o que se leva em cima assenta ali. */
	private static float alto(Talento t) {
		return switch (t) {
			case OBRA, LENHA, PLANTIO -> 8;
			case REGA, ENERGIA -> 7;
			case MINA, CUIDADO -> 6;
			case FOGO, PESCA -> 5;
			case CARGA -> 3;
		};
	}

	/** O alto do chapéu deste trabalho na cabeça deste modelo, em blocos e sem a escala do desenho. */
	public static float altoDoChapeu(BakedGeoModel modelo, String especie, Talento t) {
		final Lugares l = medir(modelo, especie);
		final float[] pluma = PLUMAGEM.getOrDefault(especie, SEM_PLUMAGEM);
		return l == null ? -Float.MAX_VALUE : l.cabecaTopo + (alto(t) / 16 - ENTERRA + pluma[1]) * CHAPEU * pluma[0] * l.lado;
	}

	private static ItemStackRenderState oficio(GaloEntity galo, String qual) {
		final ItemStack s = new ItemStack(Items.PAPER);
		s.set(DataComponents.ITEM_MODEL, GaletocraftMod.id("oficio/" + qual));
		final ItemStackRenderState item = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForTopItem(item, s, ItemDisplayContext.NONE, galo.level(), galo, galo.getId());
		return item;
	}

	/** Fica nas costas: é de trás que se vê. */
	public static boolean atras(ItemDeRinha i) {
		return onde(i) == Onde.COSTAS;
	}

	/** Chato, ele se deita nas costas, seja qual for o jeito do corpo; o que tem pé ou tampa fica sempre em pé. */
	private static boolean deitado(ItemDeRinha i) {
		return i == ItemDeRinha.PONCHO || i == ItemDeRinha.PIPA || i == ItemDeRinha.BUMERANGUE || i == ItemDeRinha.LUNETA;
	}

	/** Meia altura e meio fundo da escultura, para ele encostar nas costas sem entrar nelas. */
	private static float[] meio(ItemDeRinha i) {
		return switch (i) {
			case TAIKO, PEDRA_DE_AMOLAR -> new float[] { 0.42f, 0.36f };
			case CAIXINHA_DE_MUSICA -> new float[] { 0.38f, 0.31f };
			case GONGO -> new float[] { 0.48f, 0.22f };
			case PIPA, BUMERANGUE -> new float[] { 0.45f, 0.04f };
			case CATAVENTO -> new float[] { 0.48f, 0.12f };
			case PONCHO -> new float[] { 0.44f, 0.12f };
			case LUNETA -> new float[] { 0.45f, 0.22f };
			case MATRACA -> new float[] { 0.45f, 0.18f };
			default -> new float[] { 0.26f, 0.33f };
		};
	}

	/** De que tamanho ele é, em larguras de cabeça; o que vai nas costas, em larguras delas. */
	private static float tamanho(ItemDeRinha i) {
		return switch (i) {
			case CHAPEU_DE_PALHA -> 1.5f;
			case LENCO_NO_PESCOCO -> 1.15f;
			case LACO_DO_NINHO -> 0.9f;
			case GUIZO, COFRINHO -> 0.72f;
			case CHIFRE_DE_BANQUETE, GONGO, LUNETA -> 0.95f;
			case CATAVENTO, BUMERANGUE -> 1.15f;
			case SOMBRINHA -> 1.7f;
			case PONCHO -> 1.15f;
			case PIPA -> 1.3f;
			default -> 0.8f;
		};
	}

	@Override
	public void addRenderData(T animavel, @Nullable Void nada, LivingEntityRenderState estado, float parcial) {
		if (!(animavel instanceof GaloEntity galo))
			return;
		if (galo.selado()) {
			final ItemStackRenderState sela = new ItemStackRenderState();
			Minecraft.getInstance().getItemModelResolver().updateForTopItem(sela, new ItemStack(br.galetocraft.registro.ModItens.SELA), ItemDisplayContext.NONE, galo.level(), null, 0);
			estado.addGeckolibData(SELA, sela);
		}
		if (estado.distanceToCameraSq > LONGE * LONGE)
			return;
		final boolean noMundo = galo.level().getEntity(galo.getId()) == galo; // o boneco das telas não faz a cena de vestir
		final float trabalhaHa = noMundo ? galo.oficioHa(parcial) : 1000;
		final boolean tira = galo.oficio() == null && trabalhaHa < CAI && galo.oficioAntes() != null;
		final Talento oficio = tira ? galo.oficioAntes() : galo.oficio();
		final ItemDeRinha veste = oficio != null && galo.vestindo() != null && naCabeca(galo.vestindo()) ? null : galo.vestindo();
		if (oficio != null || galo.doDia())
			estado.addGeckolibData(OFICIO, new Oficio(oficio == null ? null : new Veste(oficio(galo, oficio.id()), ItemDeRinha.CHAPEU_DE_PALHA, trabalhaHa, tira, 0),
					oficio == null || tira || !galo.mestreNoOficio() ? null : new Veste(oficio(galo, "pena"), ItemDeRinha.CHAPEU_DE_PALHA, trabalhaHa, false, 0),
					!galo.doDia() || veste != null && onde(veste) == Onde.PESCOCO ? null : new Veste(oficio(galo, "estrela"), ItemDeRinha.GUIZO, 1000, false, 4 * Mth.sin(estado.ageInTicks * 0.1f))));
		final float ha = noMundo ? galo.vestiuHa(parcial) : 1000;
		final boolean caindo = veste == null && oficio == null && ha < CAI && galo.vestiaAntes() != null;
		if (veste == null && !caindo)
			return;
		final ItemDeRinha qual = caindo ? galo.vestiaAntes() : veste;
		final ItemStackRenderState item = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForTopItem(item, new ItemStack(qual.item()), ItemDisplayContext.NONE, galo.level(), galo, galo.getId());
		final float anda = Math.min(1, estado.walkAnimationSpeed);
		estado.addGeckolibData(VESTE, new Veste(item, qual, ha, caindo, (2 + 7 * anda) * Mth.sin(estado.ageInTicks * (0.12f + 0.25f * anda))));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha) {
		final Veste v = info.willRender() ? info.getOrDefaultGeckolibData(VESTE, (Veste) null) : null;
		final ItemStackRenderState sela = info.willRender() ? info.getOrDefaultGeckolibData(SELA, (ItemStackRenderState) null) : null;
		final Oficio trabalho = info.willRender() ? info.getOrDefaultGeckolibData(OFICIO, (Oficio) null) : null;
		if (v == null && sela == null && trabalho == null)
			return;
		if (info.model() != this.medido) {
			this.medido = info.model();
			this.lugares = medir(info.model(), this.especie);
		}
		final Lugares l = this.lugares;
		if (l == null)
			return;
		if (sela != null) // debaixo de quem monta: comprida para trás, do tamanho da cabeça dele
			por(info, desenha, "peito", new Veste(sela, ItemDeRinha.MATRACA, 1000, false, 0), 0, l.costasY + 0.12f * l.lado, l.costasZ, 1.25f * l.lado, 1.05f * l.lado, 1.25f * l.lado, 90, 0);
		if (trabalho != null)
			trabalho(info, desenha, l, trabalho, this.especie);
		if (v == null)
			return;
		float t = l.lado * tamanho(v.qual);
		final Onde onde = onde(v.qual) == Onde.PES && (l.peD == null || l.peE == null) ? Onde.PESCOCO : onde(v.qual);
		switch (onde) {
			// a Sombrinha tem cabo: ele é que encosta na cabeça
			case CABECA -> por(info, desenha, "cabeca", v, l.cabecaX, l.cabecaTopo + (v.qual == ItemDeRinha.SOMBRINHA ? 0.36f : -0.06f) * t, l.cabecaZ, t, t, t, 0,
					v.qual == ItemDeRinha.SOMBRINHA ? v.balanca * 0.6f : 0);
			case TESTA -> { // a tira de couro dá a volta na cabeça, do tamanho dela
				final float[] c = l.cabeca;
				final boolean oculos = v.qual == ItemDeRinha.OCULOS_DE_AVIADOR;
				final float volta = oculos ? 1.42f : 1.62f, tx = (c[1] - c[0]) * volta, tz = (c[5] - c[4]) * volta, ty = Math.min(tx, tz) * (oculos ? 0.85f : 0.7f);
				por(info, desenha, "cabeca", v, l.cabecaX, c[2] + (oculos ? 0.8f : 0.55f) * (c[3] - c[2]), l.cabecaZ - (oculos ? 0.09f : 0.06f) * tz, tx, ty, tz, 180, 0);
			}
			case CARA -> {
				final float[] c = l.cabeca;
				t = Math.min((c[1] - c[0]) * 1.18f, (c[3] - c[2]) * 2.6f); // na cabeça larga e baixa, ela não pode tapar o corpo
				por(info, desenha, "cabeca", v, l.cabecaX, c[2] + 0.72f * (c[3] - c[2]), c[4] - 0.03f * t, t, t, t, 180, 0);
			}
			case PESCOCO -> {
				final boolean queixo = l.peito < 0.22f * l.lado;
				t *= queixo ? 0.6f : Math.clamp(1.5f * l.peito / t, 0.62f, 1);
				por(info, desenha, queixo ? "cabeca" : "peito", v, queixo ? l.cabecaX : 0, l.peitoY + Math.max(-0.3f * t, 0.5f * t - l.peito), l.peitoZ - 0.26f * t, t, t, t, 180, v.balanca);
			}
			case COSTAS -> {
				final float[] c = l.costas, m = meio(v.qual);
				t = c[3] * tamanho(v.qual);
				final float cos = Mth.cos(c[2] * Mth.DEG_TO_RAD), sen = Mth.sin(c[2] * Mth.DEG_TO_RAD);
				final boolean deitado = deitado(v.qual);
				final float sai = 0.85f * t * (deitado ? m[1] : m[0] * cos + m[1] * sen);
				por(info, desenha, "peito", v, 0, c[0] + sai * cos, c[1] + sai * sen, t, t, t, 0, v.balanca * 0.3f, deitado ? c[2] - 90 : 0);
			}
			case PES -> {
				// o bico da bota aponta para +x na escultura: vira para a frente, do comprimento do pé e com folga para os lados
				calcar(info, desenha, "pe_d", v, l.peD);
				calcar(info, desenha, "pe_e", v, l.peE);
			}
		}
	}

	/** O chapéu e a pena em cima da cabeça, com a frente para a frente, e a estrela como uma medalha no peito. */
	private static void trabalho(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha, Lugares l, Oficio o, String especie) {
		final float[] pluma = PLUMAGEM.getOrDefault(especie, SEM_PLUMAGEM);
		final float c = CHAPEU * pluma[0] * l.lado, y = l.cabecaTopo + (0.5f - ENTERRA + pluma[1]) * c;
		if (o.chapeu != null)
			por(info, desenha, "cabeca", o.chapeu, l.cabecaX, y, l.cabecaZ, c, c, c, 180, 0);
		if (o.pena != null)
			por(info, desenha, "cabeca", o.pena, l.cabecaX, y, l.cabecaZ, c, c, c, 180, 0);
		if (o.estrela == null)
			return;
		final boolean queixo = l.peito < 0.22f * l.lado;
		final float t = ESTRELA * l.lado * (queixo ? 0.7f : 1);
		por(info, desenha, queixo ? "cabeca" : "peito", o.estrela, queixo ? l.cabecaX : 0, l.peitoY + (ESTRELA_BAIXO - 0.3f) * t, l.peitoZ + (ESTRELA_FRENTE - 0.04f) * t, t, t, t, 180, o.estrela.balanca);
	}

	private void calcar(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha, String osso, Veste v, float[] pe) {
		final float comprido = Math.max(pe[5] - pe[4], 0.7f * (pe[1] - pe[0])) * 1.05f * 16 / 13, largo = (pe[1] - pe[0]) * 1.12f * 16 / 6;
		por(info, desenha, osso, v, (pe[0] + pe[1]) / 2, pe[2] + 0.35f * comprido, (pe[4] + pe[5]) / 2, comprido, comprido * 0.9f, largo, 90, 0);
	}

	/** Põe o item com o meio neste ponto do modelo inteiro, preso a este osso. @param vira graus em volta dele mesmo */
	private static void por(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha, String osso, Veste v, float x, float y, float z,
			float tx, float ty, float tz, float vira, float balanca) {
		por(info, desenha, osso, v, x, y, z, tx, ty, tz, vira, balanca, 0);
	}

	/** @param deita graus para a frente ou para trás: com menos de zero, a face de trás dele olha para cima */
	private static void por(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> desenha, String osso, Veste v, float x, float y, float z,
			float tx, float ty, float tz, float vira, float balanca, float deita) {
		info.model().getBone(osso(info.model(), osso)).ifPresent(b -> desenha.accept(b, (passe, este, fila) -> {
			final PoseStack pose = passe.poseStack();
			final float f = v.caindo ? Math.min(1, v.ha / CAI) : Math.min(1, v.ha / CRESCE);
			final float cresce = v.caindo ? 1 - 0.5f * f * f : f >= 1 ? 1 : Mth.sin(f * Mth.PI * 0.62f) / Mth.sin(Mth.PI * 0.62f);
			pose.pushPose();
			este.translateAwayFromPivotPoint(pose); // daqui em diante, as medidas do modelo inteiro
			if (v.caindo)
				pose.translate(0, (0.5f * Mth.sin(f * Mth.PI) - 1.6f * f * f) * tx, -0.9f * f * tx);
			pose.translate(x, y, z);
			if (v.caindo)
				pose.mulPose(Axis.XP.rotationDegrees(-200 * f));
			pose.mulPose(Axis.XP.rotationDegrees(deita));
			pose.mulPose(Axis.ZP.rotationDegrees(balanca));
			pose.mulPose(Axis.YP.rotationDegrees(vira));
			pose.scale(tx * cresce, ty * cresce, tz * cresce);
			v.item.submit(pose, fila, passe.packedLight(), OverlayTexture.NO_OVERLAY, passe.renderState().outlineColor);
			pose.popPose();
		}));
	}

	/** Nem todo corpo tem o peito separado: aí vale o corpo inteiro. */
	private static String osso(BakedGeoModel modelo, String qual) {
		return Ossos.nome(modelo, qual);
	}

	// ---------------------------------------------------------------- medir

	/** Uma vez por modelo: a cabeça, a frente do peito logo abaixo dela, o alto das costas e os pés. */
	private static @Nullable Lugares medir(BakedGeoModel modelo, String especie) {
		final float[] cabeca = vazia(), tronco = vazia();
		final GeoBone dele = Ossos.de(modelo, "cabeca"), raiz = Ossos.de(modelo, "corpo");
		if (dele == null || raiz == null)
			return null;
		final boolean soCabeca = Ossos.soCabeca(modelo); // polvo e baiacu: as costas e o pescoço deles também são a cabeça
		so(dele, cabeca);
		for (String n : soCabeca ? new String[] { dele.name() } : new String[] { "corpo", "tronco", "peito", "peitoral" })
			modelo.getBone(n).ifPresent(b -> so(b, tronco));
		if (cabeca[0] > cabeca[1] || tronco[0] > tronco[1])
			return null;
		final float[] rosto = ROSTO.get(especie), ascostas = COSTAS.get(especie), opeito = PEITO.get(especie);
		if (rosto != null)
			for (int i = 0; i < 6; i++)
				cabeca[i] = (i == 0 ? -rosto[0] : rosto[i - 1]) / 16;
		final float lado = Math.min(cabeca[1] - cabeca[0], 1.25f * (cabeca[5] - cabeca[4])) * (soCabeca ? 0.66f : 1), alto = cabeca[3] - cabeca[2];
		final float cx = (cabeca[0] + cabeca[1]) / 2, cz = (cabeca[4] + cabeca[5]) / 2;
		// uma crista fina fura o chapéu e fica bem assim; topete cheio, folhagem ou outro chapéu, não: ele sobe até quase tudo ficar embaixo
		final List<float[]> penteado = new ArrayList<>();
		tudo(dele, penteado);
		float topo = cabeca[3];
		while (topo < cabeca[3] + 2 * alto && emCima(penteado, topo, cx, cz, lado) > 0.05f * lado * lado * lado)
			topo += 0.05f * alto;
		final float fundo = tronco[5] - tronco[4], peito = cabeca[2] - tronco[2];
		final float[] frente = { Float.MAX_VALUE };
		naFrente(raiz, cabeca[2] - 0.4f * lado, cabeca[2], 0.22f * lado, frente);
		final float costasZ = tronco[4] + 0.62f * fundo;
		final float costas = coluna(raiz, 0, costasZ, 0.2f * lado);
		final boolean queixo = peito < 0.22f * lado;
		return new Lugares(lado, cabeca, cx, topo, cz, peito, opeito != null ? opeito[0] / 16 : cabeca[2],
				opeito != null ? opeito[1] / 16 : queixo ? cabeca[4] : frente[0] == Float.MAX_VALUE ? tronco[4] : frente[0], costas == -Float.MAX_VALUE ? tronco[3] : costas, costasZ,
				ascostas != null ? new float[] { ascostas[0] / 16, ascostas[1] / 16, ascostas[2], ascostas[3] / 16 } : costas(raiz, tronco, cabeca, lado), pe(modelo, especie, "pe_d"), pe(modelo, especie, "pe_e"));
	}

	/**
	 * As costas de verdade: do meio do corpo, um pouco para o lado da cabeça, anda-se para trás até o corpo acabar. "Para trás" é de atravessado na
	 * linha que vai do corpo à cabeça: quem anda em pé tem as costas atrás, e quem anda deitado, em cima.
	 */
	private static float[] costas(GeoBone raiz, float[] tronco, float[] cabeca, float lado) {
		final float cy = (tronco[2] + tronco[3]) / 2, cz = (tronco[4] + tronco[5]) / 2, alto = tronco[3] - tronco[2];
		final float angulo = Math.clamp((float) Mth.atan2((cabeca[2] + cabeca[3]) / 2 - cy, cz - (cabeca[4] + cabeca[5]) / 2) * Mth.RAD_TO_DEG, 15, 80);
		final float cos = Mth.cos(angulo * Mth.DEG_TO_RAD), sen = Mth.sin(angulo * Mth.DEG_TO_RAD);
		final float y = cy + 0.18f * alto * sen, z = cz - 0.18f * alto * cos;
		final List<float[]> cubos = new ArrayList<>();
		semMembros(raiz, cubos);
		float sai = 0;
		for (float s = 0; s - sai < 0.35f; s += 0.02f) {
			final float py = y + s * cos, pz = z + s * sen;
			if (cubos.stream().anyMatch(c -> c[0] < 0.1f && c[1] > -0.1f && c[2] <= py && c[3] >= py && c[4] <= pz && c[5] >= pz))
				sai = s;
		}
		return new float[] { y + sai * cos, z + sai * sen, angulo, Math.max(0.75f * lado, Math.min(tronco[1] - tronco[0], 0.8f * alto)) };
	}

	/** O corpo com a capa, sem cabeça, asas, cauda e pernas. */
	private static void semMembros(GeoBone osso, List<float[]> cubos) {
		if (osso instanceof CuboidGeoBone dele)
			for (GeoCube cubo : dele.cubes)
				cubos.add(caixa(cubo));
		for (GeoBone filho : osso.children())
			if (!solto(filho.name()) || filho.name().startsWith("capa") || filho.name().startsWith("manto"))
				semMembros(filho, cubos);
	}

	/** Quanto do penteado passa desta altura, em volta da cabeça (o que cai para trás não conta). */
	private static float emCima(List<float[]> cubos, float y, float x, float z, float lado) {
		float quanto = 0;
		for (float[] c : cubos)
			if (c[3] > y) {
				final float largo = Math.min(c[1], x + 0.6f * lado) - Math.max(c[0], x - 0.6f * lado), fundo = Math.min(c[5], z + 0.5f * lado) - Math.max(c[4], z - 0.6f * lado);
				if (largo > 0 && fundo > 0)
					quanto += largo * fundo * (c[3] - Math.max(y, c[2]));
			}
		return quanto;
	}

	private static void tudo(GeoBone osso, List<float[]> cubos) {
		if (osso instanceof CuboidGeoBone dele)
			for (GeoCube cubo : dele.cubes)
				cubos.add(caixa(cubo));
		for (GeoBone filho : osso.children())
			tudo(filho, cubos);
	}

	private static float @Nullable [] pe(BakedGeoModel modelo, String especie, String qual) {
		final float[] c = vazia(), garras = GARRAS.get(especie);
		modelo.getBone(Ossos.nome(modelo, qual)).ifPresent(b -> so(b, c));
		if (c[0] > c[1])
			return null;
		if (garras != null) {
			c[0] += garras[0] / 16;
			c[1] -= garras[0] / 16;
			c[4] += garras[1] / 16;
		}
		return c;
	}

	/** Asas, cauda, pernas e cabeça não são tronco: mexem-se por conta própria. */
	private static boolean solto(String osso) {
		return osso.startsWith("cabeca") || osso.startsWith("asa") || osso.startsWith("cauda") || osso.startsWith("rabo") || osso.startsWith("perna") || osso.startsWith("coxa")
				|| osso.startsWith("pe_") || osso.startsWith("canela") || osso.startsWith("pata") || osso.startsWith("capa") || osso.startsWith("manto")
				|| osso.startsWith("braco") || osso.startsWith("aleta") || osso.startsWith("defesa") || osso.startsWith("fita");
	}

	/** A face mais à frente do tronco nesta faixa de altura, bem no meio. */
	private static void naFrente(GeoBone osso, float de, float ate, float perto, float[] z) {
		if (osso instanceof CuboidGeoBone cubos)
			for (GeoCube cubo : cubos.cubes) {
				final float[] c = caixa(cubo);
				if (c[0] <= perto && c[1] >= -perto && c[2] <= ate && c[3] >= de)
					z[0] = Math.min(z[0], c[4]);
			}
		for (GeoBone filho : osso.children())
			if (!solto(filho.name()))
				naFrente(filho, de, ate, perto, z);
	}

	/** O ponto mais alto deste osso (e dos filhos) em cima deste lugar. */
	private static float coluna(GeoBone osso, float x, float z, float perto) {
		float alto = -Float.MAX_VALUE;
		if (osso instanceof CuboidGeoBone cubos)
			for (GeoCube cubo : cubos.cubes) {
				final float[] c = caixa(cubo);
				if (c[0] <= x + perto && c[1] >= x - perto && c[4] <= z + perto && c[5] >= z - perto)
					alto = Math.max(alto, c[3]);
			}
		for (GeoBone filho : osso.children())
			if (!solto(filho.name()))
				alto = Math.max(alto, coluna(filho, x, z, perto));
		return alto;
	}

	private static void so(GeoBone osso, float[] junta) {
		if (osso instanceof CuboidGeoBone cubos)
			for (GeoCube cubo : cubos.cubes) {
				final float[] c = caixa(cubo);
				for (int i = 0; i < 6; i += 2) {
					junta[i] = Math.min(junta[i], c[i]);
					junta[i + 1] = Math.max(junta[i + 1], c[i + 1]);
				}
			}
	}

	private static float[] vazia() {
		return new float[] { Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE };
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
}
