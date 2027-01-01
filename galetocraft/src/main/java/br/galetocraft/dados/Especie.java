package br.galetocraft.dados;

import java.util.EnumMap;
import java.util.List;

import br.galetocraft.galo.Peso;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Ficha de uma espécie, como está no banco vigente (current_species + v_current_galeria).
 *
 * @param numero           o número de criação (o da pasta dos modelos aprovados), que guarda os golpes dela e não muda; o do Galetário é o {@link #lugar}
 * @param id               id da espécie no mod ("pirococo"), igual ao id do tipo de entidade
 * @param passivaId        qual passiva ele tem: o id dela se é dividida ("casca_grossa"), ou o da própria espécie se é só dele
 * @param atributosNivel50 os seis atributos-base, definidos no nível 50
 * @param habito           o jeito de brigar dos indomados dela (null = ataca ao acaso)
 * @param probabilidadeMacho 0 = só fêmeas (Esporocó, Sirenocó), 1 = só machos (Cocórion, Cocórvolt)
 * @param formaAdulta      a espécie de quem esta é a primeira forma ("pirococo", para o Cinerim); null = ela já é a adulta
 */
public record Especie(int numero, String id, String nome, String raridade, List<Elemento> elementos,
		EnumMap<Atributo, Integer> atributosNivel50, double pesoKg, String passivaId, String passiva,
		String alaPrincipal, String alaSecundaria, double probabilidadeMacho, String passivaDescricao, Habito habito, String formaAdulta) {

	public int base(Atributo atributo) {
		return atributosNivel50.getOrDefault(atributo, 1);
	}

	/** Esta é a primeira forma de outra espécie? Mora no mato e nasce no ninho; nos times de quem não é jogador e nas coleções de antes, só entram as adultas. */
	public boolean primeiraForma() {
		return formaAdulta != null;
	}

	/** Nome da passiva na língua de quem lê. */
	public String passiva(Lingua l) {
		return Textos.dado(l, "passiva." + passivaId, passiva);
	}

	/** O que a passiva faz, na língua de quem lê. */
	public String passivaDescricao(Lingua l) {
		return Textos.dado(l, "passiva." + passivaId + ".texto", passivaDescricao);
	}

	/** O jeito de brigar da espécie, na língua de quem lê ("" se ela não tem hábito). */
	public String habito(Lingua l) {
		return habito == null ? "" : Textos.dado(l, "habito." + id, habito.texto());
	}

	/** "5,8 kg" (em inglês, "5.8 kg"). */
	public String peso(Lingua l) {
		return Peso.escrito(l, (int) Math.round(pesoKg * 10));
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

	/** O lugar dela no Galetário, de 1 em diante: o número que a pessoa vê. */
	public int lugar() {
		return DadosGaletocraft.get().lugar(id);
	}

	/** O número dela no Galetário: "001" */
	public String noGaletario() {
		return String.format("%03d", lugar());
	}

	/** "#001" */
	public String codigo() {
		return "#" + noGaletario();
	}
}
