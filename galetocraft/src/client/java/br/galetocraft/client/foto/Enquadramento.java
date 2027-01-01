package br.galetocraft.client.foto;

/**
 * De onde a tela do estúdio vê quem posa. Quem cabe é visto pela própria lente, que se abre mais ou menos; para os grandes, a câmera sai por
 * cima da máquina e vai para trás dela. As distâncias são em blocos, contadas do meio do tapete; os ângulos, em graus. Em toda conta,
 * {@code pes} é quanto a linha dos pés fica abaixo do meio da janela (1 = na beira de baixo).
 *
 * @param atras ela vai para trás da máquina
 * @param longe a que distância ela fica lá atrás
 * @param campo o campo de visão
 */
public record Enquadramento(boolean atras, double longe, double campo) {
	/** Logo à frente da ponta da lente. */
	static final double LENTE = 2.25, ALTURA = 1.2;
	/** Atrás da máquina: de onde até onde a câmera recua, e quanto ela sobe a cada bloco: o bastante para a máquina não tapar os pés de quem posa. */
	public static final double ATRAS = 3.7, LONGE = 4.8;
	/** Até onde ela recua por causa do Nidhárok, do tamanho de uma casa: nem com a lente toda aberta ele cabe dali. */
	public static final double LONGISSIMO = 7.6;
	static final double SOBE = 0.72;
	private static final double FECHADO = 48, DE_TRAS = 60, ABERTO = 76;
	/** Até que parte da metade de cima da janela a crista pode chegar. */
	private static final double MARGEM = 0.92;

	private static double meia(double campo) {
		return Math.tan(Math.toRadians(campo / 2));
	}

	/** Quanto a câmera olha para baixo, para os pés de quem posa ficarem na linha deles. */
	public static double desce(double longe, double alto, double campo, double pes) {
		return Math.toDegrees(Math.atan2(alto, longe) - Math.atan(pes * meia(campo)));
	}

	/** Dali, quem está no tapete aparece inteiro até esta altura. */
	static double cabe(double longe, double alto, double campo, double pes) {
		return alto + longe * Math.tan(Math.atan(MARGEM * meia(campo)) - Math.toRadians(desce(longe, alto, campo, pes)));
	}

	/** O melhor lugar para ver alguém desta altura. */
	public static Enquadramento para(double altura, double pes) {
		for (double c = FECHADO; c <= ABERTO; c++)
			if (cabe(LENTE, ALTURA, c, pes) >= altura)
				return new Enquadramento(false, ATRAS, c);
		double d = ATRAS, c = DE_TRAS;
		while (d < LONGE && cabe(d, d * SOBE, c, pes) < altura)
			d += 0.05;
		while (c < ABERTO && cabe(d, d * SOBE, c, pes) < altura)
			c++;
		while (d < LONGISSIMO && cabe(d, d * SOBE, c, pes) < altura)
			d += 0.05;
		return new Enquadramento(true, d, c);
	}

	/** O caminho da lente ({@code s} = 0) até lá atrás ({@code s} = 1): primeiro ela sobe, depois recua, e nunca encosta na máquina. */
	public static double longe(double s, double atras) {
		return LENTE + (atras - LENTE) * s * s * s;
	}

	public static double alto(double s, double atras) {
		return ALTURA + (atras * SOBE - ALTURA) * (1 - (1 - s) * (1 - s));
	}
}
