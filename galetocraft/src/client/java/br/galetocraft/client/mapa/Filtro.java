package br.galetocraft.client.mapa;

import java.util.List;
import java.util.Locale;

import br.galetocraft.client.Opcoes;

/** O que a pessoa escolhe ver, no mapinha e no mapa grande. A ordem é a dos bits guardados em {@link Opcoes}: não mude. */
public enum Filtro {
	/** Os galetos por perto, a revoada e o lugar onde o rival espera. */
	GALETOS("rival", Marco.REVOADA),
	/** Mestres e gente de passagem. */
	GENTE("mestre", "cadeira", "galista", "mascate"),
	/** Vilas, e as maravilhas, terras e casas de Mestre que a pessoa já achou. */
	VILAS("vila", "comerciante", "maravilha", "terra", "casa_de_mestre"),
	/** O que é da pessoa: poleiros, redutos e ninhos com ovo. */
	CASA("poleiro", "reduto", "ninho"),
	/** As marcas que ela pôs, onde caiu e os pedidos que pegou. */
	MARCAS("nota", "queda", "pedido", "xis");

	private final List<String> tipos;

	Filtro(String... tipos) {
		this.tipos = List.of(tipos);
	}

	/** O filtro que cuida deste tipo de lugar; tipo que o mapa ainda não conhece vai com a gente de passagem. */
	static Filtro de(String tipo) {
		final String qual = tipo.startsWith(Marco.REVOADA) ? Marco.REVOADA : tipo;
		for (Filtro f : values())
			if (f.tipos.contains(qual))
				return f;
		return GENTE;
	}

	public boolean ligado() {
		return (Opcoes.mapaMostra() >> ordinal() & 1) == 1;
	}

	public void mudar() {
		Opcoes.mapaMostra(Opcoes.mapaMostra() ^ 1 << ordinal());
	}

	public String nome() {
		return name().toLowerCase(Locale.ROOT);
	}
}
