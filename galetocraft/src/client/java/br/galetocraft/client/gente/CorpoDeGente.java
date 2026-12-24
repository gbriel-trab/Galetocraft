package br.galetocraft.client.gente;

import java.util.List;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** O corpo de uma pessoa do mod com as poses de jogador e o que balança nela: capa, lenço, saia, chama. */
public class CorpoDeGente<E extends HumanoidRenderState> extends HumanoidModel<E> {
	private final ModeloDeGente modelo;
	private final Balancos balancos;
	private final List<ModelPart> costas;

	public CorpoDeGente(EntityRendererProvider.Context contexto, ModeloDeGente modelo) {
		super(contexto.bakeLayer(modelo.lugar()));
		this.modelo = modelo;
		this.balancos = new Balancos(modelo, root());
		this.costas = modelo.caminhos().keySet().stream().filter(o -> o.startsWith("costas_")).map(this::osso).toList();
	}

	/** Até onde a pessoa vai de pé, com chapéu, crista e galhos, em blocos. */
	public float alto() {
		return modelo.alto();
	}

	/** O osso com esse nome, ou null se esta pessoa não tem. */
	public @Nullable ModelPart osso(String nome) {
		return modelo.osso(root(), nome);
	}

	/** Mostra ou esconde o que a pessoa leva às costas (os ossos {@code costas_...}). */
	protected void levarNasCostas(boolean sim) {
		for (ModelPart p : costas)
			p.visible = sim;
	}

	/** Dá tchau com este braço: para cima e para o lado de fora, sem a mão passar na frente do rosto nem do chapéu. */
	public static void acenar(ModelPart braco, float idade) {
		braco.xRot = -2.75f;
		braco.yRot = 0;
		braco.zRot = (braco.x < 0 ? -1 : 1) * (0.62f + Mth.sin(idade * 0.45f) * 0.32f);
	}

	@Override
	public void setupAnim(E e) {
		super.setupAnim(e);
		balancos.mexer(e.ageInTicks, e.walkAnimationPos, Math.min(1, e.walkAnimationSpeed));
	}
}
