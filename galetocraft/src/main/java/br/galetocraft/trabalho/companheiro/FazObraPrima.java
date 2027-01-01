package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.obraprima.ObraPrima;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** O companheiro virou mestre no ofício: ali mesmo, ao lado da pessoa, ele faz a obra-prima dele. */
final class FazObraPrima implements Tarefa {
	private final GaloEntity corpo;
	private final Guardado g;
	private final Talento t;
	private final BlockPos onde;
	private final Vec3 foco;
	private int quando;
	private boolean acabou;

	FazObraPrima(GaloEntity corpo, Guardado g, Talento t) {
		this.corpo = corpo;
		this.g = g;
		this.t = t;
		this.onde = corpo.blockPosition();
		this.foco = corpo.position().add(Vec3.directionFromRotation(0, corpo.getYRot()).scale(0.6 + corpo.getBbWidth() / 2)).add(0, 0.3, 0);
	}

	@Override
	public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
		if (corpo.isRemoved() || Companheiro.corpo(quem) != corpo)
			return false;
		acabou = !ObraPrima.cena(quem.level(), quem, corpo, g, t, quando++, List.of());
		return !acabou;
	}

	@Override
	public Vec3 foco() {
		return foco;
	}

	@Override
	public BlockPos onde() {
		return onde;
	}

	@Override
	public int feitos() {
		return 0;
	}

	@Override
	public boolean bica() {
		return true;
	}

	@Override
	public boolean ensina() {
		return false;
	}

	@Override
	public void encerrar(ServerPlayer quem) {
		if (!acabou && !corpo.isRemoved())
			corpo.levar(ItemStack.EMPTY);
	}
}
