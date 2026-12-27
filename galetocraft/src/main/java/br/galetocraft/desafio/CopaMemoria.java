package br.galetocraft.desafio;

import br.galetocraft.desafio.TacaBlock.Gravado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** O que a chave de uma cidade lembra: quem foi o último campeão ali, e com que galeto. */
public final class CopaMemoria extends BlockEntity {
	public static BlockEntityType<CopaMemoria> TIPO;

	private Gravado campeao = Gravado.NINGUEM;

	public CopaMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	public Gravado campeao() {
		return campeao;
	}

	void campeao(Gravado novo) {
		campeao = novo;
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		campeao = entrada.read("campeao", Gravado.CODEC).orElse(Gravado.NINGUEM);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!campeao.vazio())
			saida.store("campeao", Gravado.CODEC, campeao);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		return saveCustomOnly(registros);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
