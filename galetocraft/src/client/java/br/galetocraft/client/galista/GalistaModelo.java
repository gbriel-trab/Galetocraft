package br.galetocraft.client.galista;

import br.galetocraft.galista.Aparencia;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Mth;

/**
 * O corpo de um galista de sempre: o de um jogador com chapéu, cabelo preso, saia, alforje e cabaça em volume. Cada aparência
 * mostra as peças dela. As posições na textura são as de CAIXAS em ferramentas/gerar_skins_galistas.py.
 */
public class GalistaModelo extends HumanoidModel<GalistaRenderer.Estado> {
	/** A pose de beber: braço direito e cabeça (radianos). A cabaça da mão já nasce virada para a boca nesta pose. */
	private static final float BRACO_X = -2.146f, BRACO_Y = -0.563f, CABECA_X = -0.35f;

	private final ModelPart chapeuCouro, chapeuPalha, cacho, coque, saia, saiaMeio, saiaBarra, cabacaCinto, cabacaMao;

	public GalistaModelo(ModelPart raiz) {
		super(raiz);
		this.chapeuCouro = head.getChild("chapeu_couro");
		this.chapeuPalha = head.getChild("chapeu_palha");
		this.cacho = head.getChild("cacho");
		this.coque = head.getChild("coque");
		this.saia = body.getChild("saia");
		this.saiaMeio = saia.getChild("saia_meio");
		this.saiaBarra = saia.getChild("saia_barra");
		this.cabacaCinto = body.getChild("cabaca_cinto");
		this.cabacaMao = rightArm.getChild("cabaca_mao");
	}

	/** @param fino braços de 3 pixels, para as mulheres */
	public static LayerDefinition criar(boolean fino) {
		final MeshDefinition malha = PlayerModel.createMesh(CubeDeformation.NONE, fino);
		final PartDefinition cabeca = malha.getRoot().getChild("head"), corpo = malha.getRoot().getChild("body"), braco = malha.getRoot().getChild("right_arm");
		// a aba são três caixas em cruz, uma quase nada maior que a outra para as faces iguais não brigarem
		cabeca.addOrReplaceChild("chapeu_couro", CubeListBuilder.create()
				.texOffs(64, 0).addBox(-6.5f, -7.3f, -3.5f, 13, 1, 7)
				.texOffs(64, 9).addBox(-5.5f, -7.3f, -5.5f, 11, 1, 11, new CubeDeformation(0.01f))
				.texOffs(64, 22).addBox(-3.5f, -7.3f, -6.5f, 7, 1, 13, new CubeDeformation(0.02f))
				.texOffs(64, 39).addBox(-4.5f, -11, -4.5f, 9, 4, 9, new CubeDeformation(0.06f))
				.texOffs(100, 39).addBox(-3.5f, -11.9f, -3.5f, 7, 1, 7)
				.texOffs(100, 47).addBox(-7, -8.1f, -3.5f, 1, 1, 7, new CubeDeformation(0.03f))
				.texOffs(100, 47).addBox(6, -8.1f, -3.5f, 1, 1, 7, new CubeDeformation(0.03f)), PartPose.ZERO);
		cabeca.addOrReplaceChild("chapeu_palha", CubeListBuilder.create()
				.texOffs(64, 0).addBox(-8, -7.2f, -4, 16, 1, 8)
				.texOffs(64, 9).addBox(-6, -7.2f, -6, 12, 1, 12, new CubeDeformation(0.01f))
				.texOffs(64, 22).addBox(-4, -7.2f, -8, 8, 1, 16, new CubeDeformation(0.02f))
				.texOffs(64, 39).addBox(-4.5f, -10.8f, -4.5f, 9, 4, 9, new CubeDeformation(0.06f))
				.texOffs(100, 39).addBox(-3.5f, -11.6f, -3.5f, 7, 1, 7), PartPose.ZERO);
		cabeca.addOrReplaceChild("cacho", CubeListBuilder.create()
				.texOffs(64, 52).addBox(-3.5f, -5.2f, 3.6f, 7, 5, 4)
				.texOffs(86, 57).addBox(-2.5f, -0.6f, 3.4f, 5, 3, 3), PartPose.ZERO);
		cabeca.addOrReplaceChild("coque", CubeListBuilder.create().texOffs(64, 52).addBox(-2, -4.6f, 4, 4, 4, 3), PartPose.ZERO);

		final PartDefinition saia = corpo.addOrReplaceChild("saia", CubeListBuilder.create().texOffs(0, 64).addBox(-4.5f, 9.4f, -2.5f, 9, 4, 5), PartPose.ZERO);
		saia.addOrReplaceChild("saia_meio", CubeListBuilder.create().texOffs(0, 73).addBox(-5, 0, -3.5f, 10, 4, 7), PartPose.offset(0, 13.4f, 0));
		saia.addOrReplaceChild("saia_barra", CubeListBuilder.create().texOffs(0, 84).addBox(-5.5f, 0, -4, 11, 4, 8), PartPose.offset(0, 17.4f, 0));

		// alforje no ombro esquerdo: uma bolsa na frente e outra atrás
		final CubeListBuilder alforje = CubeListBuilder.create().texOffs(88, 64).addBox(1.5f, -0.7f, -2.5f, 2, 1, 5, new CubeDeformation(0.05f, 0, 0.35f));
		for (float z : new float[] { -2.95f, 1.95f })
			alforje.texOffs(102, 64).addBox(1.5f, -0.2f, z, 2, 6, 1);
		for (float z : new float[] { -4.3f, 2.3f })
			alforje.texOffs(64, 64).addBox(-0.2f, 5.4f, z, 4, 5, 2).texOffs(76, 64).addBox(-0.2f, 5.2f, z, 4, 2, 2, new CubeDeformation(0.2f));
		corpo.addOrReplaceChild("alforje", alforje, PartPose.ZERO);

		corpo.addOrReplaceChild("cabaca_cinto", cabaca().texOffs(84, 72).addBox(-0.5f, -5.6f, -0.5f, 1, 1, 1), PartPose.offsetAndRotation(-2.6f, 12.6f, 3.7f, 0.12f, 0, -0.1f));
		cabacaNaMao(braco);
		return LayerDefinition.create(malha, 128, 128);
	}

	/** Só a cabaça da mão, para quem tem outro corpo: o lugar dela sai do ombro direito. */
	static LayerDefinition criarCabaca() {
		final MeshDefinition malha = new MeshDefinition();
		cabacaNaMao(malha.getRoot());
		return LayerDefinition.create(malha, 128, 128);
	}

	private static void cabacaNaMao(PartDefinition braco) {
		braco.addOrReplaceChild("cabaca_mao", cabaca(), PartPose.offsetAndRotation(-0.24f, 11.2f, -1.33f, -0.061f, -0.29f, 0.613f));
	}

	private static CubeListBuilder cabaca() {
		return CubeListBuilder.create().texOffs(64, 72).addBox(-1.5f, -3, -1.5f, 3, 3, 3).texOffs(76, 72).addBox(-1, -4.8f, -1, 2, 2, 2);
	}

	@Override
	public void setupAnim(GalistaRenderer.Estado e) {
		super.setupAnim(e);
		final Aparencia a = e.aparencia;
		chapeuCouro.visible = a == Aparencia.VAQUEIRO || a == Aparencia.TROPEIRA;
		chapeuPalha.visible = !chapeuCouro.visible;
		cacho.visible = a == Aparencia.TROPEIRA;
		coque.visible = saia.visible = a == Aparencia.MADRINHA;
		if (saia.visible) {
			// passo curto, e a barra acompanha a perna para ela não furar o pano
			rightLeg.xRot *= 0.6f;
			leftLeg.xRot *= 0.6f;
			final float passo = Math.abs(rightLeg.xRot);
			saiaMeio.zScale = 1 + 0.8f * passo;
			saiaBarra.zScale = 1 + 1.3f * passo;
		}

		gestos(this, e);
		cabacaMao.visible = e.bebendo();
		cabacaCinto.visible = !cabacaMao.visible;
	}

	/** Falando, ele abre a mão direita; bebendo, a cabaça vai à boca. */
	static void gestos(HumanoidModel<?> corpo, GalistaRenderer.Estado e) {
		final ModelPart braco = corpo.rightArm, cabeca = corpo.head;
		final float gesto = suave(e.gesto) * (1 - e.gole);
		if (gesto > 0) {
			braco.xRot = Mth.lerp(gesto, braco.xRot, -0.95f + Mth.sin(e.ageInTicks * 0.32f) * 0.16f);
			braco.yRot = Mth.lerp(gesto, braco.yRot, 0.25f + Mth.sin(e.ageInTicks * 0.21f) * 0.12f);
			braco.zRot = Mth.lerp(gesto, braco.zRot, 0.12f);
		}
		final float gole = suave(e.gole);
		if (gole > 0) {
			final float goela = gole * Mth.sin(e.ageInTicks * 0.7f) * 0.03f;
			braco.xRot = Mth.lerp(gole, braco.xRot, BRACO_X) + goela;
			braco.yRot = Mth.lerp(gole, braco.yRot, BRACO_Y);
			braco.zRot = Mth.lerp(gole, braco.zRot, 0);
			cabeca.xRot = Mth.lerp(gole, cabeca.xRot, CABECA_X) + goela;
			cabeca.yRot = Mth.lerp(gole, cabeca.yRot, 0);
		}
	}

	private static float suave(float k) {
		return k * k * (3 - 2 * k);
	}
}
