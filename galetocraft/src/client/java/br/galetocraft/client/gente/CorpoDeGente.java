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
	private record Solto(ModelPart parte, ModeloDeGente.Balanco como) {}

	private final ModeloDeGente modelo;
	private final List<Solto> soltos;
	private final List<ModelPart> costas;

	public CorpoDeGente(EntityRendererProvider.Context contexto, ModeloDeGente modelo) {
		super(contexto.bakeLayer(modelo.lugar()));
		this.modelo = modelo;
		this.soltos = modelo.balancos().stream().map(b -> new Solto(osso(b.osso()), b)).toList();
		this.costas = modelo.caminhos().keySet().stream().filter(o -> o.startsWith("costas_")).map(this::osso).toList();
	}

	/** Até onde a pessoa vai de pé, com chapéu, crista e galhos, em blocos. */
	public float alto() {
		return modelo.alto();
	}

	/** O osso com esse nome, ou null se esta pessoa não tem. */
	public @Nullable ModelPart osso(String nome) {
		final List<String> caminho = modelo.caminhos().get(nome);
		if (caminho == null)
			return null;
		ModelPart p = root();
		for (String passo : caminho)
			p = p.getChild(passo);
		return p;
	}

	/** Mostra ou esconde o que a pessoa leva às costas (os ossos {@code costas_...}). */
	protected void levarNasCostas(boolean sim) {
		for (ModelPart p : costas)
			p.visible = sim;
	}

	@Override
	public void setupAnim(E e) {
		super.setupAnim(e);
		final float andando = Math.min(1, e.walkAnimationSpeed);
		for (Solto s : soltos) {
			final ModeloDeGente.Balanco b = s.como;
			// a rajada é a sobra de duas ondas lentas: passa muito tempo parada e de vez em quando sopra
			final float rajada = b.vento() == 0 ? 0 : Math.max(0, Mth.sin(e.ageInTicks * 0.021f + b.fase() * 0.2f) * Mth.sin(e.ageInTicks * 0.013f)) * b.vento();
			final float giro = (b.quanto() * Mth.sin(e.ageInTicks * b.ritmo() + b.fase())
					+ b.passo() * andando * (0.7f + 0.3f * Mth.sin(e.walkAnimationPos * 0.6662f * 2 + b.fase())) + rajada) * Mth.DEG_TO_RAD;
			switch (b.eixo()) {
				case 'x' -> s.parte.xRot += giro;
				case 'y' -> s.parte.yRot += giro;
				default -> s.parte.zRot += giro;
			}
		}
	}
}
