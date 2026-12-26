package br.galetocraft.chefe;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Um tipo de chefe que se encontra andando pelo mundo: o Dono de um pedaço, a casa que anda, o teimoso da estrada, o que não dorme. O corpo
 * é um {@link GaloEntity} comum com o papel {@link br.galetocraft.entidade.Papel#CHEFE CHEFE} e um texto que diz quem ele é ("dono:vagalo"):
 * a primeira parte escolhe o tipo ({@link ChefesNoMundo#registrar}), e o texto inteiro chega aqui em {@code quem}.
 *
 * <p>O corpo nunca é salvo no mundo. O tipo guarda o que precisa (onde ele mora, quem já o venceu) e traz o corpo de novo quando alguém
 * chega perto ({@link Presenca}).
 */
public interface ChefeNoMundo {
	/** O nome dele. O cliente também pergunta: nada aqui pode depender do servidor. */
	Component nome(String quem);

	/** Servidor: alguém jogou um galeto contra ele. */
	void lancar(ServerPlayer jogador, GaloEntity corpo, String quem);

	/** Servidor: alguém tocou nele com a mão. */
	default void tocar(ServerPlayer jogador, GaloEntity corpo, String quem) {
		lancar(jogador, corpo, quem);
	}

	/** Diz o nome a quem o mira? Quem vive escondido, não. */
	default boolean visivel(String quem) {
		return true;
	}

	/** O corpo dele aparece no mapa? Quem mora num lugar que já tem marca própria, não: um desenho taparia o outro. */
	default boolean noMapa(String quem) {
		return visivel(quem);
	}

	/** Canta de manhã com os outros? */
	default boolean canta(String quem) {
		return true;
	}

	/** Quem o mira lê também o nível dele? Quem luta no nível de cada um não tem um. */
	default boolean comNivel(String quem) {
		return true;
	}

	/** Dorme na hora em que os da espécie dele dormem? */
	default boolean dorme(String quem) {
		return false;
	}
}
