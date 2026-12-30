package br.galetocraft.dados;

import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

/** Contra quem um galeto vai bem ou mal, contando só os elementos: é o que a barra do time, a mira e o Bando mostram em desenho. */
public final class Vantagem {
	private Vantagem() {}

	/** Os elementos em que um golpe dele bate em dobro. */
	public static List<Elemento> bomContra(Especie dele) {
		return Stream.of(Elemento.values()).filter(e -> dele.elementos().stream().anyMatch(meu -> fortes(meu).contains(e))).toList();
	}

	/** Os elementos em que um golpe deste elemento bate mais forte. */
	public static List<Elemento> fortes(@Nullable Elemento golpe) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return golpe == null ? List.of() : Stream.of(Elemento.values()).filter(d.emJogo()::contains).filter(e -> d.multiplicador(golpe, e) > 1).toList();
	}

	/** Os elementos que batem mais forte nele. */
	public static List<Elemento> cuidadoCom(Especie dele) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return Stream.of(Elemento.values()).filter(d.emJogo()::contains).filter(e -> Regras.multiplicadorElemental(d, e, dele) > 1).toList();
	}

	/** 1 = ele leva vantagem, -1 = é o outro que leva, 0 = nenhum dos dois. */
	public static int contra(@Nullable Especie meu, @Nullable Especie outro) {
		if (meu == null || outro == null)
			return 0;
		return Integer.signum((int) Math.signum(maior(meu, outro) - 1) - (int) Math.signum(maior(outro, meu) - 1));
	}

	/** O golpe mais forte que os elementos de um dão no outro. */
	private static double maior(Especie quem, Especie noOutro) {
		return quem.elementos().stream().mapToDouble(e -> Regras.multiplicadorElemental(DadosGaletocraft.get(), e, noOutro)).max().orElse(1);
	}
}
