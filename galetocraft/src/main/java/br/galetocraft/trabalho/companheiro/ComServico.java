package br.galetocraft.trabalho.companheiro;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Servico;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Quem anda com a pessoa faz o mesmo {@link Servico} que quem mora na base faria. */
public abstract class ComServico implements Tarefa {
	/** Sem nada para fazer por tanto tempo (ticks), ele volta para o lado da pessoa. */
	private static final int PACIENCIA = 100;

	protected final Servico servico;
	private final int nivel;
	private int aToa;

	protected ComServico(Servico servico, int nivel) {
		this.servico = servico;
		this.nivel = nivel;
	}

	/** O lugar ainda existe e ainda há o que fazer nele, agora ou daqui a pouco? */
	protected abstract boolean vale();

	@Override
	public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
		if (!vale())
			return false;
		final GaloEntity c = Companheiro.corpo(quem);
		if (c == null)
			return true;
		aToa = servico.andar(quem.level(), quem, c, nivel, ritmo, chegou) ? 0 : aToa + 1;
		return aToa < PACIENCIA;
	}

	@Override
	public Vec3 foco() {
		return servico.foco();
	}

	@Override
	public BlockPos onde() {
		return servico.onde();
	}

	@Override
	public double braco() {
		return servico.braco();
	}

	@Override
	public boolean semLugar() {
		servico.semLugar();
		return true;
	}

	@Override
	public int feitos() {
		return servico.feitos();
	}

	@Override
	public boolean bica() {
		return true;
	}

	@Override
	public DeNovo deNovo(BlockPos alvo) {
		return DeNovo.PARA;
	}

	@Override
	public void encerrar(ServerPlayer quem) {
		servico.largar(quem.level(), quem, Companheiro.corpo(quem)); // sem o corpo também: recolhido ou guardado às pressas, o que ele levava não some
	}
}
