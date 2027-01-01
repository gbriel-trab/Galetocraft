package br.galetocraft.trabalho.obra;

import org.jspecify.annotations.Nullable;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Labuta;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Toada;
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
	private int feitos;
	/** Em que tick do mundo o gesto de agora solta o bloco (0 = nenhum), até quando ele ainda está no ar, e se é uma Pancada de Mestre. */
	private long encosta, livre;
	private boolean mestre, dali;

	Construtor(Prancheta prancheta) {
		this.prancheta = prancheta;
	}

	@Override
	public boolean andar(ServerLevel mundo, ServerPlayer quem, GaloEntity c, int nivel, double ritmo, boolean chegou) {
		if (!prancheta.temObra() || !prancheta.temServico(mundo))
			return false;
		prancheta.estaAqui(mundo, c);
		final long agora = mundo.getGameTime();
		if (!chegou && encosta == 0 && !dali)
			return true;
		conta = Math.min(1, conta + ritmo / prancheta.ticksPorServico());
		if (encosta == 0) {
			if (conta < 1 || agora < livre || !Toada.vez(agora, c.getId()))
				return true;
			conta = 0;
			dali = false;
			mestre = c.labuta().golpear(Talento.OBRA);
			encosta = agora + (mestre ? Labuta.PANCADA : Bicada.PEGA);
			livre = agora + (mestre ? Labuta.PANCADA_INTEIRA : Bicada.ENTRE);
		} else if (agora >= encosta) {
			encosta = 0;
			if (mestre)
				c.labuta().pancada(mundo, c.position().add(c.getLookAngle().multiply(1, 0, 1).normalize().scale(0.5 + c.getBbWidth() / 2)).add(0, 0.2, 0));
			else
				c.labuta().bateu(mundo, Talento.OBRA, c.position());
			feitos += prancheta.ajudar(mundo, mestre ? 1 + Toada.emenda(c.labuta().jeito()) : 1, c);
		}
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
		dali = true;
	}

	@Override
	public int feitos() {
		return feitos;
	}

	@Override
	public void largar(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c) {}
}
