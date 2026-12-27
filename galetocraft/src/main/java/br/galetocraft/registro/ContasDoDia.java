package br.galetocraft.registro;

/** As contas dos enfeites que acompanham o dia ({@link EnfeitesDoDia}). */
final class ContasDoDia {
	private ContasDoDia() {}

	/** Do fim do pôr do sol ao começo do amanhecer. A trovoada escurece o céu, mas não é noite. */
	static boolean noite(long ticksDoDia) {
		final long t = Math.floorMod(ticksDoDia, 24_000L);
		return t >= 12_700 && t < 23_300;
	}

	/** A hora que a sombra marca, das 6 às 18, ou 0 sem sol. */
	static int sombra(long ticksDoDia, boolean sol) {
		final int hora = 6 + (int) Math.round(Math.floorMod(ticksDoDia, 24_000L) / 1000.0);
		return sol && hora <= 18 ? hora : 0;
	}

	/** @param texto o fim da chave do texto: firme, vem_chuva, vem_trovoada, chuva ou trovoada */
	record Previsao(String texto, int minutos) {}

	/**
	 * O que vem por aí, contado em ticks pelo próprio jogo.
	 *
	 * @param firme  quanto falta do tempo firme mandado por comando
	 * @param chuva  quanto falta para a chuva começar, ou acabar
	 * @param trovao quanto falta para o trovão começar, ou acabar
	 */
	static Previsao previsao(boolean chove, boolean troveja, int firme, int chuva, int trovao) {
		if (chove && troveja)
			return new Previsao("trovoada", minutos(Math.min(chuva, trovao)));
		if (chove)
			return trovao < chuva ? new Previsao("vem_trovoada", minutos(trovao)) : new Previsao("chuva", minutos(chuva));
		if (firme > 0 || chuva <= 0)
			return new Previsao("firme", minutos(firme));
		return new Previsao((troveja ? trovao > chuva : trovao < chuva) ? "vem_trovoada" : "vem_chuva", minutos(chuva));
	}

	private static int minutos(int ticks) {
		return Math.max(1, Math.round(ticks / 1200F));
	}
}
