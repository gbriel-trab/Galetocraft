package br.galetocraft.trabalho.obra;

import org.jspecify.annotations.Nullable;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Quem levanta a casa da prancheta: vai para o pé de onde está o próximo bloco e o joga de lá, um de cada vez. */
final class Construtor implements Servico {
	/** Até onde ele joga um bloco, além da metade do corpo. */
	private static final double JOGA = 4;

	private final Prancheta prancheta;
	private double conta;
	private int gesto, feitos;

	Construtor(Prancheta prancheta) {
		this.prancheta = prancheta;
	}

	@Override
	public boolean andar(ServerLevel mundo, ServerPlayer quem, GaloEntity c, int nivel, double ritmo, boolean chegou) {
		if (!prancheta.temObra() || !prancheta.temServico(mundo))
			return false;
		prancheta.estaAqui(mundo, c);
		if (!chegou && gesto == 0)
			return true;
		conta = Math.min(1, conta + ritmo / prancheta.ticksPorServico());
		if (gesto == 0) {
			if (conta < 1)
				return true;
			conta = 0;
			c.trabalhar(Talento.OBRA);
		}
		if (++gesto == Bicada.PEGA)
			feitos += prancheta.ajudar(mundo, 1, c);
		if (gesto >= Bicada.ENTRE)
			gesto = 0;
		return true;
	}

	@Override
	public BlockPos onde() {
		return BlockPos.containing(prancheta.foco());
	}

	@Override
	public Vec3 foco() {
		return prancheta.foco();
	}

	@Override
	public double braco() {
		return JOGA;
	}

	/** Não há de onde: joga dali mesmo, a obra não espera. */
	@Override
	public void semLugar() {
		gesto = Math.max(gesto, 1);
	}

	@Override
	public int feitos() {
		return feitos;
	}

	@Override
	public void largar(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c) {}
}
