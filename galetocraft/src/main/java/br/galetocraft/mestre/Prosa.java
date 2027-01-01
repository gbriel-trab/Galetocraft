package br.galetocraft.mestre;

import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** As frases curtas do Mestre, quase todas na cadeira, com o tanto de cada uma ({@code cadeira.fala.<nome>.<n>}). */
enum Prosa {
	CHEGOU(3),
	/** Conversando com o ar... */
	CONVERSA(8),
	/** ...ou com o Mestre da cadeira do lado. */
	RESPOSTA(4), PERDEU(3), GANHOU(3), ADEUS(3),
	/** Os nove se juntaram aqui perto. */
	RODA(2),
	/** Vai contar a folha dele da história ({@link Historia}). */
	CONTA(3);

	final int quantas;

	Prosa(int quantas) {
		this.quantas = quantas;
	}

	/** Uma delas, no jeito em que vai para o cliente. */
	String sortear(RandomSource rnd) {
		return name().toLowerCase(java.util.Locale.ROOT) + "." + (1 + rnd.nextInt(quantas));
	}

	static Component texto(String fala) {
		return Textos.t("cadeira.fala." + fala);
	}
}
