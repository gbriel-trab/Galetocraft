package br.galetocraft.dados;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Ficha de uma espécie, como está no banco vigente (current_species + v_current_galeria).
 *
 * @param id               id da espécie no mod ("pirococo"), igual ao id do tipo de entidade
 * @param atributosNivel50 os seis atributos-base, definidos no nível 50
 * @param habito           o jeito de brigar dos indomados dela (null = ataca ao acaso)
 * @param probabilidadeMacho 0 = só fêmeas (Esporocó, Sirenocó), 1 = só machos (Cocórion, Cocórvolt)
 */
public record Especie(int numero, String id, String nome, String raridade, List<Elemento> elementos,
		EnumMap<Atributo, Integer> atributosNivel50, double pesoKg, String passiva,
		String alaPrincipal, String alaSecundaria, double probabilidadeMacho, String passivaDescricao, Habito habito) {

	public int base(Atributo atributo) {
		return atributosNivel50.getOrDefault(atributo, 1);
	}

	/** Nome da passiva na língua de quem lê. */
	public String passiva(Lingua l) {
		return Textos.dado(l, "passiva." + id, passiva);
	}

	/** O que a passiva faz, na língua de quem lê. */
	public String passivaDescricao(Lingua l) {
		return Textos.dado(l, "passiva." + id + ".texto", passivaDescricao);
	}

	/** O jeito de brigar da espécie, na língua de quem lê ("" se ela não tem hábito). */
	public String habito(Lingua l) {
		return habito == null ? "" : Textos.dado(l, "habito." + id, habito.texto());
	}

	/** "5,8 kg" (em inglês, "5.8 kg"). */
	public String peso(Lingua l) {
		final String kg = String.format(Locale.ROOT, "%.1f kg", pesoKg);
		return l == Lingua.PT ? kg.replace('.', ',') : kg;
	}

	/** As alas da Galeria, na língua de quem lê ("Hidromorfos / Colossais"); vazio para quem não tem. */
	public String alas(Lingua l) {
		return alaPrincipal == null ? "" : Nomes.ala(l, alaPrincipal) + (alaSecundaria == null ? "" : " / " + Nomes.ala(l, alaSecundaria));
	}

	/** O atributo mais alto da ficha (no empate, o primeiro da lista): é nele que a vitória contra a espécie dá Têmpera. */
	public Atributo maiorAtributo() {
		Atributo m = Atributo.values()[0];
		for (Atributo a : Atributo.values())
			if (base(a) > base(m))
				m = a;
		return m;
	}

	/** "#001" */
	public String codigo() {
		return String.format("#%03d", numero);
	}
}
