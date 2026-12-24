package br.galetocraft.captura;

import br.galetocraft.itens.ItemDoTerreiro;

/** Uma pena especial ({@link PenaEspecial}). Mira e clica como a Pena de Captura. */
public class PenaEspecialItem extends ItemDoTerreiro {
	public final PenaEspecial pena;

	public PenaEspecialItem(PenaEspecial pena, Properties propriedades) {
		super(propriedades);
		this.pena = pena;
	}
}
