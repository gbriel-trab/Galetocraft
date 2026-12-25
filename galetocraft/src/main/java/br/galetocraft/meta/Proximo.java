package br.galetocraft.meta;

import java.util.Locale;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.rinha.GerenciadorRinhas;

/**
 * "Agora": o próximo passo de quem joga, para ninguém ficar sem saber o que fazer. Lê só o que o jogo já sabe dele, e vale o
 * primeiro da lista que ainda não aconteceu. Achar uma vila e montar o poleiro são convites do começo: quem segue em frente sem
 * eles não fica preso neles. A Lenda vem por último, e só enquanto não é de ninguém: num servidor ela pode já ser de outro.
 */
public enum Proximo {
	/** Escolher o parceiro. */
	INICIAL,
	/** Vencer a primeira Rinha. */
	RINHA,
	/** Pedir ajuda a um galeto pela primeira vez. */
	AJUDA,
	/** Encher o Bando. */
	BANDO,
	/** Achar uma vila. */
	VILA,
	/** Montar um poleiro. */
	POLEIRO,
	/** A primeira pluma. */
	MESTRE,
	/** As que faltam. */
	PLUMAS,
	/** Chamar os sete. */
	NOITE,
	/** Capturar um de cada, fora a Lenda. */
	GALETARIO,
	/** O alto da escada do galinheiro. */
	ESCADA,
	/** O galeto que é único no mundo. */
	LENDA,
	/** Fez de tudo. */
	FESTA;

	/** O Bando que um Mestre já respeita, e o Bando cheio. */
	public static final int BANDO_DO_MESTRE = GerenciadorRinhas.TAMANHO_EQUIPE_RINHA, BANDO_CHEIO = EquipeTreinador.VAGAS_EQUIPE;
	private static final int PLUMAS_TODAS = 7;
	/** Com esta quantidade de plumas a pessoa já mostrou que segue sem vila e sem poleiro. */
	private static final int SEM_VILA = 3, SEM_POLEIRO = 2;

	/**
	 * O que o jogo sabe de quem joga.
	 *
	 * @param ajuda   já usou a tecla da ajuda, ou não a quer
	 * @param vila    já pisou numa vila, ou não sabe de nenhuma: o bilhete não manda procurar o que talvez nem exista neste mundo
	 * @param faltam  quantas espécies ele ainda não capturou, fora a Lenda
	 * @param recorde o degrau mais alto dele na escada do galinheiro
	 * @param ultimo  o degrau da última fita
	 * @param lenda   a Lenda já tem dono, ele ou outra pessoa deste mundo
	 */
	public record Caminho(boolean escolheu, boolean venceu, boolean ajuda, int bando, boolean vila, boolean poleiro, int plumas, boolean noite, int faltam, int recorde,
			int ultimo, boolean lenda) {}

	public static Proximo de(Caminho c) {
		if (!c.escolheu)
			return INICIAL;
		if (!c.venceu && c.bando < BANDO_DO_MESTRE) // quem junta três só capturando já lutou: não fica preso aqui
			return RINHA;
		if (!c.ajuda)
			return AJUDA;
		if (c.bando < BANDO_DO_MESTRE)
			return BANDO;
		if (!c.vila && c.plumas < SEM_VILA)
			return VILA;
		if (!c.poleiro && c.plumas < SEM_POLEIRO)
			return POLEIRO;
		if (c.bando < BANDO_CHEIO)
			return BANDO;
		if (c.plumas < PLUMAS_TODAS)
			return c.plumas == 0 ? MESTRE : PLUMAS;
		if (!c.noite)
			return NOITE;
		if (c.faltam > 0)
			return GALETARIO;
		if (c.recorde < c.ultimo)
			return ESCADA;
		return c.lenda ? FESTA : LENDA;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
