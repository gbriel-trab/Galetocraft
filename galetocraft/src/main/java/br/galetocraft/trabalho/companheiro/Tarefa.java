package br.galetocraft.trabalho.companheiro;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Um serviço em andamento: anda a cada tick e diz onde é, para o corpo ir e olhar. */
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
	 * @param ritmo quantas vezes mais rápido que um galeto de talento 1 e nível 0
	 */
	boolean andar(ServerPlayer quem, double ritmo);

	/** O lugar em que se está mexendo agora. */
	Vec3 foco();

	/** Para onde ele olha enquanto trabalha, quando não é o próprio {@link #foco}: o tijolo lá em cima da parede. */
	default Vec3 olhar() {
		return foco();
	}

	/** Quantos já fez (toras, minérios, blocos): é o que conta para ele aprender. */
	int feitos();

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
