package br.galetocraft.client.vila.passagem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.gente.Balancos;
import br.galetocraft.client.gente.ModeloDeGente;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * O que a gente de passagem traz: a carga do galeto do mascate, a toalha com as panelas, a canoa e a barraca da feira
 * (ferramentas/gente_de_passagem.py). As peças pulam para o lugar uma por uma, pela ordem do nome, e o que é pendurado balança.
 */
public final class Peca extends Model<Peca.Estado> {
	/** O que muda de um quadro para o outro. O Minecraft só posa o modelo na hora de desenhar, então a pose inteira vai aqui. */
	public static class Estado {
		float idade, passos, andando;
		/** De 0 (nada) a 1 (tudo armado). */
		float armada = 1;
		/** As peças que não aparecem. */
		Set<String> some = Set.of();
		/** Em que ponto da remada está o remo (em voltas) e com que força, de 0 a 1. */
		float remada, forca;
	}

	static final ModeloDeGente CARGA = ModeloDeGente.registrar("passagem", "carga"), PANELAS = ModeloDeGente.registrar("passagem", "panelas"),
			CANOA = ModeloDeGente.registrar("passagem", "canoa"), BARRACA = ModeloDeGente.registrar("passagem", "barraca");
	/** O brilho de cada peça que tem luz. */
	static final Identifier CARGA_ACESA = pele("carga_brilho"), CANOA_ACESA = pele("canoa_brilho"), BARRACA_ACESA = pele("barraca_brilho");
	/** A barraca enrolada, que vai nas costas de quem chega. */
	private static final String TROUXA = "t_trouxa";
	static final Set<String> SO_A_TROUXA = BARRACA.caminhos().keySet().stream().filter(o -> !o.equals(TROUXA)).collect(Collectors.toUnmodifiableSet()), SEM_TROUXA = Set.of(TROUXA);
	/** Quantas peças estão no ar ao mesmo tempo enquanto se arma. */
	private static final float JUNTAS = 2.6f;

	private final Map<String, ModelPart> ossos;
	private final List<ModelPart> emOrdem = new ArrayList<>();
	private final Balancos balancos;

	Peca(EntityRendererProvider.Context contexto, ModeloDeGente modelo) {
		super(contexto.bakeLayer(modelo.lugar()), RenderTypes::entityCutoutNoCull);
		this.ossos = modelo.caminhos().keySet().stream().collect(Collectors.toMap(o -> o, o -> modelo.osso(root(), o)));
		this.balancos = new Balancos(modelo, root());
		modelo.caminhos().entrySet().stream().filter(o -> o.getValue().size() == 1 && !o.getKey().equals(TROUXA)).map(Map.Entry::getKey).sorted().forEach(o -> emOrdem.add(ossos.get(o)));
	}

	/** Só para carregar a classe, que registra os modelos: tem de ser antes de os recursos existirem. */
	public static void registrar() {}

	static Identifier pele(String nome) {
		return GaletocraftMod.id("textures/entity/passagem/" + nome + ".png");
	}

	@Override
	public void setupAnim(Estado e) {
		super.setupAnim(e);
		ossos.forEach((nome, p) -> p.visible = !e.some.contains(nome));
		balancos.mexer(e.idade, e.passos, e.andando);
		if (e.armada < 1)
			for (int i = 0; i < emOrdem.size(); i++) {
				final ModelPart p = emOrdem.get(i);
				final float t = Mth.clamp((e.armada * (emOrdem.size() + JUNTAS - 1) - i) / JUNTAS, 0, 1);
				p.visible &= t > 0;
				p.xScale = p.yScale = p.zScale = pulo(t);
			}
		final ModelPart remo = e.forca > 0 ? ossos.get("remo") : null;
		if (remo != null) { // para trás dentro da água, para a frente por cima dela
			final float volta = (e.remada - 0.5f) * Mth.TWO_PI;
			remo.xRot += 0.5f * Mth.sin(volta) * e.forca;
			remo.y -= 2.4f * (1 - Mth.cos(volta)) * e.forca;
		}
	}

	/** De 0 a 1 passando um pouco do ponto: a peça chega, estica e assenta. */
	static float pulo(float t) {
		final float r = t - 1;
		return 1 + r * r * (2.7f * r + 1.7f);
	}

	/** Desenha a peça de pé neste lugar, virada para {@code giro}. */
	void desenhar(Estado e, String pele, Identifier acesa, float giro, PoseStack pose, SubmitNodeCollector fila, int luz, int contorno) {
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(180 - giro));
		noModelo(e, pele, acesa, pose, fila, luz, contorno);
		pose.popPose();
	}

	/** O mesmo, com a pose já virada para a frente dela: no jogo o y dos modelos desce a partir de um bloco e meio. */
	void noModelo(Estado e, String pele, Identifier acesa, PoseStack pose, SubmitNodeCollector fila, int luz, int contorno) {
		pose.pushPose();
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5f, 0);
		noCorpo(e, pele, acesa, pose, fila, luz, contorno);
		pose.popPose();
	}

	/** O mesmo, com a pose do corpo de uma pessoa. */
	void noCorpo(Estado e, String pele, Identifier acesa, PoseStack pose, SubmitNodeCollector fila, int luz, int contorno) {
		fila.submitModel(this, e, pose, RenderTypes.entityCutoutNoCull(pele(pele)), luz, OverlayTexture.NO_OVERLAY, -1, null, contorno, null);
		if (acesa != null)
			fila.order(1).submitModel(this, e, pose, RenderTypes.eyes(acesa), luz, OverlayTexture.NO_OVERLAY, -1, null, 0, null);
	}
}
