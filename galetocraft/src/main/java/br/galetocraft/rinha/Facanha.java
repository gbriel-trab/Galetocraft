package br.galetocraft.rinha;

import java.util.Locale;

import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;

/**
 * O que um galeto faz numa Rinha e a Torcida não esquece (ideia 8). Cada façanha vale um nome de guerra: o nome sai de
 * {@code apelido.<id>.m|f} e o que ele fez, de {@code facanha.<id>}. Os limites (quanto é "por um fio", quantas
 * esquivas...) moram em {@code galetocraft_dados/facanhas.json}; quem conta é {@link Feitos}.
 * <p>
 * A ordem é da mais rara para a mais comum, medida com {@code ferramentas/simular_rinha.sh facanhas}: se um galeto fez mais
 * de uma na mesma Rinha, vale a que vem primeiro aqui.
 */
public enum Facanha {
	/** Venceu a revanche contra o rival do jogador. */
	BAIXA_CRISTA,
	/** Quase caiu, curou-se e virou. */
	VOLTA_POR_CIMA,
	/** O adversário caiu do próprio golpe (espinhos, armadilha, devolução). */
	BATEU_LEVOU,
	/** Esquivou três vezes na mesma Rinha. */
	SABONETE,
	/** Derrubou alguém muitos níveis acima, e o estrago foi quase todo dele. */
	ATREVIDO,
	/** Venceu um duelo comprido. */
	SETE_FOLEGOS,
	/** Foi atacado e venceu sem perder Vigor. */
	ENGOMADINHO,
	/** O resto do bando caiu, e ele derrubou os que faltavam. */
	QUEBRA_GALHO,
	/** Derrubou os três do outro lado sem ninguém mais do bando lutar. */
	RAPA_TUDO,
	/** Levou mais de um golpe super eficaz pesado e ficou de pé até vencer. */
	DURO_NA_QUEDA,
	/** Nas últimas, derrubou com o golpe embalado pela Torcida. */
	QUERIDINHO,
	/** Derrubou num golpe só alguém do nível dele. */
	PE_DE_RAIO,
	/** Venceu por um fio de Vigor. */
	TEIMOSO;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Como o nome desta façanha fica guardado na memória do galeto: "#teimoso". */
	public String apelido() {
		return "#" + id();
	}

	/** O que ele fez ("Venceu por um fio."), para cada um ler na língua dele. */
	public Component historia() {
		return Textos.t("facanha." + id(), switch (this) {
			case SABONETE -> Feitos.ESQUIVAS;
			case RAPA_TUDO -> Feitos.NOCAUTES;
			default -> 0; // o texto das outras não tem número
		});
	}

	/** A façanha deste id, ou null. */
	public static Facanha de(String id) {
		for (Facanha f : values())
			if (f.id().equals(id))
				return f;
		return null;
	}
}
