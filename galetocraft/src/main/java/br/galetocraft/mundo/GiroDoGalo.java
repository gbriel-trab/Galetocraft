package br.galetocraft.mundo;

import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * O movimento do cata-vento, contado a cada tick no computador de quem olha: pega velocidade, gira solto, perde força e se ajeita no
 * rumo como um pêndulo. Parte sempre de onde está, então nunca dá um salto.
 */
public final class GiroDoGalo {
	/** Graus por tick girando a toda; abaixo de {@link #LEVE} o rumo começa a puxar. */
	private static final double TODA = 30, LEVE = 9;

	private double angulo, antes, velocidade;

	/** Já parado neste rumo: o lugar acabou de carregar. */
	void parar(double rumo) {
		angulo = antes = rumo;
		velocidade = 0;
	}

	/**
	 * Um tick.
	 *
	 * @param girando a procurar o rumo, ou acabou de ser tocado
	 * @param rumo    para onde aponta quando para; null = só o vento manda
	 * @param vento   graus por tick em que o vento o leva
	 * @param tempo   o relógio do mundo, para o balanço
	 */
	void tick(boolean girando, @Nullable Float rumo, double vento, long tempo) {
		antes = angulo;
		if (girando)
			velocidade += (TODA - velocidade) * 0.15;
		else if (rumo == null) {
			// o vento vai e vem: ora empurra mais, ora quase para
			final double rajada = 1 + 0.6 * Math.sin(tempo * 0.021) + 0.35 * Math.sin(tempo * 0.057);
			velocidade += (vento * rajada - velocidade) * 0.04;
		} else if (velocidade > LEVE)
			velocidade *= 0.955;
		else {
			final double balanco = (1.6 + vento * 0.5) * Math.sin(tempo * 0.07) * Math.sin(tempo * 0.011);
			velocidade = (velocidade + Mth.wrapDegrees(rumo + balanco - angulo) * 0.02) * 0.88;
		}
		angulo += velocidade;
	}

	public double velocidade() {
		return velocidade;
	}

	/** O ângulo neste instante entre dois ticks, em graus a partir do norte, no sentido do relógio. */
	public float angulo(float parcial) {
		return (float) Mth.lerp(parcial, antes, angulo);
	}

	/** Passou por uma volta inteira neste tick? É quando o ferro range. */
	boolean deuUmaVolta() {
		return Math.floor(angulo / 360) != Math.floor(antes / 360);
	}
}
