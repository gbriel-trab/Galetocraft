package br.galetocraft.casa;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/** Abre às cenas de teste o que o poleiro guarda para si. */
public final class AcessoPoleiro {
	private AcessoPoleiro() {}

	/** O poleiro passa a ser deste jogador, que pode nem estar na lista de quem joga (o dono fora do ar). */
	public static void dono(PoleiroMemoria p, ServerPlayer novo) {
		p.tomarPosse(novo);
		p.atualizar(novo);
	}

	/** A distância de meio a meio que estes dois pedem no arrasta-pé. */
	public static double distanciaDaDanca(br.galetocraft.entidade.GaloEntity a, br.galetocraft.entidade.GaloEntity b) {
		return Danca.distancia(a.clipes().danca(), b.clipes().danca());
	}

	public static double distanciaDaDanca(String a, String b) {
		return Danca.distancia(br.galetocraft.dados.Animacoes.de(a).danca(), br.galetocraft.dados.Animacoes.de(b).danca());
	}

	/** O que sobra do poleiro depois de salvar e abrir o mundo. */
	public static PoleiroMemoria salvarELer(PoleiroMemoria p) {
		final var registros = p.getLevel().registryAccess();
		final CompoundTag salvo = p.saveWithoutMetadata(registros);
		final PoleiroMemoria novo = new PoleiroMemoria(p.getBlockPos(), p.getBlockState());
		novo.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registros, salvo));
		return novo;
	}
}
