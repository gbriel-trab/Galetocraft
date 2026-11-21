package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;

/** Um galeto dentro da Rinha: HP, energia e os golpes equipados. */
final class Combatente {
	final Especie especie;
	final Individuo individuo;
	/** null para o selvagem. */
	final EquipeTreinador.Guardado guardado;
	/**
	 * PROVISÓRIO: o banco ainda não liga o aprendizado por nível a cada espécie; os 5 golpes equipados são os
	 * 5 originais da ficha (Concentração entre eles, fixa como manda a regra).
	 */
	final List<Golpe> golpes;
	final int hpMax;
	int hp;
	int energia = Regras.ENERGIA_MAX;
	boolean entrouEmCampo;

	Combatente(Especie especie, Individuo individuo, EquipeTreinador.Guardado guardado) {
		this.especie = especie;
		this.individuo = individuo;
		this.guardado = guardado;
		this.golpes = DadosGaletocraft.get().golpes(especie.numero()).stream().filter(Golpe::original).limit(5).toList();
		this.hpMax = individuo.atributo(especie, Atributo.HP);
		this.hp = hpMax;
	}

	int atr(Atributo a) {
		return individuo.atributo(especie, a);
	}

	boolean vivo() {
		return hp > 0;
	}

	boolean podeUsar(Golpe g) {
		return g.energia() == null || g.energia() <= energia;
	}

	void ganharEnergia(int quanto) {
		energia = Math.min(Regras.ENERGIA_MAX, energia + quanto);
	}

	String nome() {
		return especie.nome();
	}

	static boolean concentracao(Golpe g) {
		return "concentracao".equals(g.id()) || "Concentração".equalsIgnoreCase(g.nome());
	}
}
