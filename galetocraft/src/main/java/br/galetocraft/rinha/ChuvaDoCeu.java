package br.galetocraft.rinha;

import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Choveu, molhou a Rinha: se está chovendo na roda, a luta já começa com Chuva, pelas rodadas de sempre. É só leitura: a Rinha
 * nunca muda o tempo do mundo. Neve, deserto e telhado não valem, e a primeira Rinha da vida do jogador começa sempre seca.
 */
final class ChuvaDoCeu {
	/** De quantos blocos de fundo um galeto na água ainda conta como quem está na superfície. */
	private static final int FUNDO = 8;

	private ChuvaDoCeu() {}

	static boolean molha(ServerPlayer jogador, GaloEntity meu, GaloEntity adv) {
		return adv.papel() != Papel.ESTREIA && !primeira(EquipeTreinador.de(jogador)) && naRoda(jogador.level(), meu.position(), adv.position());
	}

	/** Nenhum galeto dele lutou uma Rinha até o fim ainda? (Fugir não conta.) */
	static boolean primeira(EquipeTreinador equipe) {
		return equipe.todos().stream().allMatch(g -> g.memoria().rinhas() == 0);
	}

	/** Chove em pelo menos dois destes três: debaixo de cada galeto e no meio da roda. Uma copa em cima de um deles não seca a luta. */
	static boolean naRoda(Level mundo, Vec3 meu, Vec3 adv) {
		return mundo.isRaining() && Stream.of(meu, adv, meu.lerp(adv, 0.5)).filter(p -> chove(mundo, p)).count() >= 2;
	}

	private static boolean chove(Level mundo, Vec3 p) {
		// meio bloco acima: em cima de laje ou de caminho batido, o pé fica dentro do bloco do chão
		BlockPos b = BlockPos.containing(p.x, p.y + 0.5, p.z);
		for (int i = 0; i < FUNDO && !mundo.getFluidState(b).isEmpty(); i++)
			b = b.above();
		return mundo.isRainingAt(b);
	}
}
