package br.galetocraft.dados;

import java.util.EnumMap;
import java.util.List;

/**
 * Ficha de uma espécie, como está no banco vigente (current_species + v_current_galeria).
 *
 * @param id               id da espécie no mod ("pirococo"), igual ao id do tipo de entidade
 * @param atributosNivel50 os seis atributos-base, definidos no nível 50
 * @param probabilidadeMacho 0 = só fêmeas (Esporocó, Sirenocó), 1 = só machos (Cocórion, Cocórvolt)
 */
public record Especie(int numero, String id, String nome, String raridade, List<Elemento> elementos,
		EnumMap<Atributo, Integer> atributosNivel50, double pesoKg, String passiva,
		String alaPrincipal, String alaSecundaria, double probabilidadeMacho, String passivaDescricao) {

	public int base(Atributo atributo) {
		return atributosNivel50.getOrDefault(atributo, 1);
	}

	/** "#001" */
	public String codigo() {
		return String.format("#%03d", numero);
	}
}
