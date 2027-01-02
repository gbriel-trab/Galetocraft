package br.galetocraft.mestre;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** O que uma cadeira lembra: quem a pôs ali e, enquanto o mundo está aberto, o Mestre que está nela. */
public class CadeiraMemoria extends BlockEntity {
	private UUID dono;
	/** O Mestre que veio esta noite (não é salvo: se o lugar descarregar, ele volta a sentar quando carregar). */
	MestreEntity visita;
	/** Quem está sentado já foi avisado de que o Mestre quer a cadeira. */
	boolean avisou;
	/** Ele se levantou para ir à Noite dos Mestres: se ainda for noite, volta andando. */
	boolean naRoda;

	public CadeiraMemoria(BlockPos onde, BlockState estado) {
		super(CadeiraBlock.MEMORIA, onde, estado);
	}

	public UUID dono() {
		return dono;
	}

	void definirDono(UUID quem) {
		dono = quem;
		setChanged();
	}

	/** Uma vez por segundo, cada cadeira na sua hora. */
	void tick(ServerLevel mundo) {
		if (Math.floorMod(mundo.getGameTime() + getBlockPos().hashCode(), 20L) == 0)
			Cadeiras.vigiar(mundo, this);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
	}
}
