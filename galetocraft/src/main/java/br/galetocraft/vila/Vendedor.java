package br.galetocraft.vila;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Quem vende: sai de casa na hora de abrir, fica atrás do balcão e volta quando fecha. */
final class Vendedor extends Rotina {
	private boolean noBalcao;

	Vendedor(PovoEntity eu, LugarMemoria casa, int vaga) {
		super(eu, casa, vaga);
	}

	/** Abriu a hora: quem já encontra a banca aberta acha a pessoa nela; quem está vendo a vê chegar de casa. */
	static void chamar(ServerLevel mundo, LugarMemoria banca, boolean chegou) {
		final BlockPos posto = BancaBlock.posto(banca.getBlockPos(), banca.getBlockState());
		final var portas = Povo.portas(mundo, banca, 0);
		final boolean direto = chegou || portas.isEmpty() || !Povo.acordado(mundo, portas.getFirst().batente());
		if (!direto && Povo.naPorta(mundo, portas.getFirst()))
			return;
		final Vec3 onde = direto ? Vec3.atBottomCenterOf(posto) : dentro(portas.getFirst());
		final PovoEntity p = Povo.trazer(mundo, banca, 0, onde, banca.frente().toYRot());
		if (p == null)
			return;
		final Vendedor v = (Vendedor) p.rotina;
		if (direto)
			v.assumir();
		else
			v.sair(mundo, portas.getFirst(), v::irAoBalcao);
	}

	boolean noBalcao() {
		return noBalcao;
	}

	private BlockPos posto() {
		return BancaBlock.posto(casa.getBlockPos(), casa.getBlockState());
	}

	private float frente() {
		return casa.frente().toYRot();
	}

	private void irAoBalcao() {
		irAoLado(posto(), () -> encostar(posto(), frente(), this::assumir));
	}

	private void assumir() {
		noBalcao = true;
		parou(posto());
		virar(frente());
		if (eu.level() instanceof ServerLevel mundo)
			Povo.abrir(mundo, casa, true);
		ficar(60 + sorte.nextInt(120));
	}

	@Override
	void decidir(ServerLevel mundo, int hora) {
		if (!noBalcao) { // o caminho não deu: aparece no posto quando ninguém está vendo, ou depois de um tempo
			if (!alguemVe(mundo) || eu.tickCount > 1200) {
				final Vec3 p = Vec3.atBottomCenterOf(posto());
				eu.snapTo(p.x, p.y, p.z, frente(), 0);
				assumir();
			} else
				irAoBalcao();
			return;
		}
		eu.trabalhar(!eu.trabalhando());
		ficar(eu.trabalhando() ? 80 + sorte.nextInt(80) : 160 + sorte.nextInt(200));
	}

	@Override
	boolean acabouODia(ServerLevel mundo, int hora) {
		final boolean acabou = !DadosDaVila.horario(casa.oficio()).aberto(hora);
		if (acabou) {
			noBalcao = false;
			eu.trabalhar(false);
			Povo.abrir(mundo, casa, false);
		}
		return acabou;
	}

	/** Quem vende só acena: o que tem a dizer é com o comércio. */
	@Override
	@Nullable String oi(ServerLevel mundo, int hora) {
		return null;
	}
}
