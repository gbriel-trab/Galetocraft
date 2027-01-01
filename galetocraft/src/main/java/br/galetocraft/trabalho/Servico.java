package br.galetocraft.trabalho;

import org.jspecify.annotations.Nullable;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * O que um galeto faz com o próprio corpo num lugar, um bloco de cada vez. É o mesmo para quem anda com a pessoa e para quem mora na
 * base: quem o leva até {@link #onde} é o {@link AteOBloco} de cada um.
 */
public interface Servico {
	/**
	 * Mais um tick. False = agora não há nada para ele aqui.
	 *
	 * @param quem   em nome de quem ele mexe no mundo
	 * @param nivel  o nível dele neste trabalho, de 1 a 4
	 * @param ritmo  quantas vezes mais rápido que um galeto de talento 1 e nível 0
	 * @param chegou ele está ao lado de {@link #onde}, de frente? Sem isto nada muda no mundo
	 */
	boolean andar(ServerLevel mundo, ServerPlayer quem, GaloEntity c, int nivel, double ritmo, boolean chegou);

	/** O bloco de que ele chega perto. */
	BlockPos onde();

	/** Para onde ele olha. */
	Vec3 foco();

	/** Até onde ele alcança dali, além da metade do corpo. */
	default double braco() {
		return AteOBloco.BRACO;
	}

	/** Não há de onde alcançar {@link #onde}: que procure outro. */
	void semLugar();

	/** Quantos blocos já fez. */
	int feitos();

	/** Ele vai embora: o que estava pela metade se resolve aqui, e nada se perde. {@code c} null = o corpo dele já saiu do mundo. */
	void largar(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c);
}
