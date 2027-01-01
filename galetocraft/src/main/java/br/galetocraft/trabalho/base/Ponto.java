package br.galetocraft.trabalho.base;

import java.util.UUID;
import java.util.function.BiConsumer;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Um lugar em que um galeto trabalha à vista de todos: um posto da base, ou qualquer outro (a banca da vila, o forno do padeiro). */
public interface Ponto {
	Talento talento();

	/** Para onde quem trabalha aqui olha. */
	Vec3 foco();

	/** Perto de onde ele fica. */
	default Vec3 perto() {
		return foco();
	}

	/** O lugar certo de ficar, se há um (null = em volta de {@link #perto}, onde ele couber). */
	default @Nullable Vec3 lugar() {
		return null;
	}

	/** Há o que fazer agora? Senão ele espera ao lado. */
	default boolean trabalhando() {
		return true;
	}

	/** Ele vem correndo? */
	default boolean pressa() {
		return false;
	}

	/** É neste tick que sai um golpe? */
	default boolean golpe(long agora) {
		return agora % 40 == 0;
	}

	/**
	 * Uma coisa que ele leva daqui na cabeça.
	 *
	 * @param ate    para perto de onde
	 * @param chegou o que acontece lá quando ele a põe no chão
	 */
	record Carreto(ItemStack oque, Vec3 ate, BiConsumer<ServerLevel, GaloEntity> chegou) {}

	/** O golpe pegou: é aqui que alguma coisa muda no mundo. Devolve o que ele leva daqui, ou null se continua no lugar. */
	default @Nullable Carreto feito(ServerLevel mundo, GaloEntity quem) {
		return null;
	}

	/** Uma Pancada de Mestre encostou aqui: ela adianta uns serviços. */
	default void pancada(int servicos) {}

	/** Ele não acha caminho a pé até aqui, ou não cabe em volta. True = desiste deste lugar; false = vai de um pulo, com penas. */
	default boolean semCaminho(UUID quem) {
		return false;
	}
}
