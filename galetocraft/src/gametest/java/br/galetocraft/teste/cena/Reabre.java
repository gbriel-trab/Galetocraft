package br.galetocraft.teste.cena;

/**
 * Uma cena que também prova o mundo fechado no meio: monta alguma coisa, o mundo fecha, abre de novo, e a coisa tem de estar lá. O que se
 * quer lembrar de um lado para o outro fica num campo estático. GALETO_REABRE=Nome (o da classe, sem "Cena").
 */
public interface Reabre {
	void antesDeFechar(Palco palco);

	/** O mundo acabou de abrir, com o jogador onde ficou. */
	void depoisDeAbrir(Palco palco);
}
