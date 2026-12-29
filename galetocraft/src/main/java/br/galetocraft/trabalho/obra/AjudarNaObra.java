package br.galetocraft.trabalho.obra;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.Postos;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.trabalho.companheiro.Ordem;
import br.galetocraft.trabalho.companheiro.Ordens;
import br.galetocraft.trabalho.companheiro.Tarefa;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O companheiro ajuda a levantar a casa de uma prancheta da pessoa, com ou sem base por perto: basta apontar para a prancheta ou para a
 * obra. Soma o ritmo dele ao de quem já trabalha nela.
 */
public final class AjudarNaObra implements Ordem {
	/** Até onde se procura a prancheta da casa para que se aponta. */
	private static final int PROCURA = Custos.LONGE + 16;
	private static final AjudarNaObra ESTA = new AjudarNaObra();

	private AjudarNaObra() {}

	static void registrar() {
		Ordens.registrar(7, ESTA);
	}

	/** A pessoa acaba de encaixar uma casa: o construtor que está à toa do lado dela já começa. Sem base por perto, o do Bando sai para isso. */
	static void chamar(ServerPlayer quem, Prancheta prancheta) {
		Companheiro.mandar(quem, ESTA, prancheta.getBlockPos(), !prancheta.naBase(quem.level()));
	}

	@Override
	public Talento talento() {
		return Talento.OBRA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return prancheta(quem, alvo) != null;
	}

	/** A prancheta em obra desta pessoa para que ela aponta, direto ou pela casa que está subindo. */
	private static @Nullable Prancheta prancheta(Player quem, BlockPos alvo) {
		final Level mundo = quem.level();
		if (mundo.getBlockEntity(alvo) instanceof Prancheta p)
			return emObra(p, quem) ? p : null;
		return (mundo instanceof ServerLevel s ? Postos.perto(s, alvo, PROCURA, PROCURA, quem.getUUID()) : Postos.noCliente()).stream()
				.filter(p -> p instanceof Prancheta o && emObra(o, quem) && o.vista().casa().caixa().isInside(alvo)).map(p -> (Prancheta) p).findFirst().orElse(null);
	}

	private static boolean emObra(Prancheta p, Player quem) {
		return p.ehDe(quem) && p.vista() != null && p.vista().fase().emObra() && p.ligado();
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		final Prancheta p = prancheta(quem, alvo);
		return p == null ? null : new Ajudar(p);
	}

	private static final class Ajudar implements Tarefa {
		/** Até onde ele joga um bloco, além da metade do corpo. */
		private static final double JOGA = 4;
		private final Prancheta prancheta;
		private double conta;
		private int feitos;

		Ajudar(Prancheta prancheta) {
			this.prancheta = prancheta;
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
			if (prancheta.isRemoved() || !prancheta.temObra())
				return false;
			if (!chegou)
				return true;
			conta += ritmo / prancheta.ticksPorServico();
			if (conta < 1)
				return true;
			final int quer = (int) conta, fez = prancheta.ajudar(quem.level(), quer, ColoEMontaria.corpo(quem));
			feitos += fez;
			conta = fez < quer ? 0 : conta - fez;
			return true;
		}

		@Override
		public Vec3 foco() {
			return prancheta.foco();
		}

		/** Ele joga o bloco de alguns passos, sempre do pé da parede em que está. */
		@Override
		public double braco() {
			return JOGA;
		}

		@Override
		public int feitos() {
			return feitos;
		}

		@Override
		public int total() {
			final Prancheta.Vista v = prancheta.vista();
			return v == null || v.fase() != Fase.LEVANTAR ? feitos : feitos + v.total() - v.prontas();
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return DeNovo.PARA;
		}
	}
}
