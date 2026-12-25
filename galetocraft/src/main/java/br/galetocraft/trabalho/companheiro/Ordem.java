package br.galetocraft.trabalho.companheiro;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Um serviço que a tecla pode pedir. Quem inventa um novo o registra em {@link Ordens#registrar}. */
public interface Ordem {
	Talento talento();

	/** Este alvo é serviço para esta ordem? Barato e igual nos dois lados: a dica da mira pergunta o tempo todo. */
	boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao);

	/** De que nível do talento este alvo precisa (1 = qualquer um que saiba dá conta). */
	default int nivelPedido(Player quem, BlockPos alvo, ItemStack naMao) {
		return 1;
	}

	/** O serviço em si; null = não deu (e a pessoa já foi avisada). */
	@Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao);
}
