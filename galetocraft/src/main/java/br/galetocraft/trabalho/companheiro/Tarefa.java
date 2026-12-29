package br.galetocraft.trabalho.companheiro;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.AteOBloco;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Um serviço em andamento: diz a cada tick de que bloco ele precisa chegar perto, e só anda com ele lá. */
public interface Tarefa {
	/** O que a tecla quer dizer quando a pessoa a aperta de novo com este serviço andando. */
	enum DeNovo {
		/** É outro lugar: ele larga este e vai. */
		OUTRO,
		/** É este mesmo, e ele já acaba logo: continua. */
		MESMO,
		/** É este mesmo, e a pessoa quer que ele pare. */
		PARA
	}

	/**
	 * Mais um tick de serviço. False = acabou.
	 *
	 * @param ritmo  quantas vezes mais rápido que um galeto de talento 1 e nível 0
	 * @param chegou ele está ao lado de {@link #onde}, de frente? Sem isto nada se quebra, se põe nem se colhe
	 */
	boolean andar(ServerPlayer quem, double ritmo, boolean chegou);

	/** O lugar em que se está mexendo agora: é para lá que ele olha. */
	Vec3 foco();

	/** O bloco de que ele chega perto. */
	default BlockPos onde() {
		return BlockPos.containing(foco());
	}

	/** Até onde ele alcança dali, além da metade do corpo. */
	default double braco() {
		return AteOBloco.BRACO;
	}

	/** A que distância da pessoa ele ainda trabalha. */
	default double longe() {
		return Medidas.LONGE_DO_SERVICO;
	}

	/** Não há de onde alcançar {@link #onde}. True = há outro lugar para tentar. */
	default boolean semLugar() {
		return false;
	}

	/** Quantos já fez (toras, minérios, blocos): é o que conta para ele aprender. */
	int feitos();

	/** Ele mesmo faz o gesto na hora de cada bicada? Senão, é um {@link #gesto} a cada um que fica pronto. */
	default boolean bica() {
		return false;
	}

	/** O que ele faz com o corpo toda vez que mais um fica pronto. */
	default void gesto(GaloEntity corpo, Talento talento) {
		corpo.trabalhar(talento);
	}

	/** O que ele já fez conta para ele aprender o trabalho? */
	default boolean ensina() {
		return true;
	}

	/** Quantos são ao todo, para a barrinha (0 = não dá para saber). */
	default int total() {
		return 0;
	}

	/** A tecla de novo, para o mesmo trabalho, olhando para este bloco. */
	default DeNovo deNovo(BlockPos alvo) {
		return DeNovo.OUTRO;
	}

	/** Acabou, foi mandado parar ou a pessoa foi embora: o que estiver pela metade se resolve aqui. */
	default void encerrar(ServerPlayer quem) {}
}
