package br.galetocraft.client.gente;

import java.util.List;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;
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

	/** {@link ModeloDeGente#livre} */
	public ModeloDeGente.@Nullable Mao livre() {
		return modelo.livre();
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

	/**
	 * Dá tchau com este braço: para cima e para o lado de fora do rosto, esteja ele virado para onde estiver. Assim quem recebe o
	 * aceno não vê a mão passar na frente do rosto nem do chapéu, nem quando o corpo está de lado, na sela ou na canoa.
	 *
	 * @param rosto quantos graus a cabeça está virada em relação ao corpo
	 */
	public static void acenar(ModelPart braco, float idade, float rosto) {
		final float vira = rosto * Mth.DEG_TO_RAD, abre = 0.62f + 0.3f * Math.abs(Mth.sin(vira)) + Mth.sin(idade * 0.45f) * 0.32f;
		final Vector3f giro = new Matrix3f().rotationY(vira).rotateZ(braco.x < 0 ? -abre : abre).rotateX(-2.75f).getEulerAnglesZYX(new Vector3f());
		braco.setRotation(giro.x, giro.y, giro.z);
	}

	@Override
	public void setupAnim(E e) {
		super.setupAnim(e);
		balancos.mexer(e.ageInTicks, e.walkAnimationPos, Math.min(1, e.walkAnimationSpeed));
	}
}
