package br.galetocraft.client.gente;

import java.util.List;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** O que se mexe sozinho num corpo ou num objeto do mod ({@link ModeloDeGente.Balanco}): capa, saia, chama, panela pendurada. */
public final class Balancos {
	private record Solto(ModelPart parte, ModeloDeGente.Balanco como) {}

	private final List<Solto> soltos;

	public Balancos(ModeloDeGente modelo, ModelPart raiz) {
		this.soltos = modelo.balancos().stream().map(b -> new Solto(modelo.osso(raiz, b.osso()), b)).toList();
	}

	/**
	 * Soma o balanço à pose que as peças já têm.
	 *
	 * @param idade   em ticks
	 * @param passos  quanto já andou, no ritmo das pernas
	 * @param andando de 0 (parado) a 1
	 */
	public void mexer(float idade, float passos, float andando) {
		for (Solto s : soltos) {
			final ModeloDeGente.Balanco b = s.como;
			// a rajada é a sobra de duas ondas lentas: passa muito tempo parada e de vez em quando sopra
			final float rajada = b.vento() == 0 ? 0 : Math.max(0, Mth.sin(idade * 0.021f + b.fase() * 0.2f) * Mth.sin(idade * 0.013f)) * b.vento();
			final float giro = (b.quanto() * Mth.sin(idade * b.ritmo() + b.fase())
					+ b.passo() * andando * (0.7f + 0.3f * Mth.sin(passos * 0.6662f * 2 + b.fase())) + rajada) * Mth.DEG_TO_RAD;
			switch (b.eixo()) {
				case 'x' -> s.parte.xRot += giro;
				case 'y' -> s.parte.yRot += giro;
				default -> s.parte.zRot += giro;
			}
		}
	}
}
