package br.galetocraft.foto;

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

/** O que um pano pintado lembra: a terra que está pintada nele ("edo"). */
public final class PanoMemoria extends BlockEntity {
	public static BlockEntityType<PanoMemoria> TIPO;

	private String fundo = "";

	public PanoMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	/** O nome da pintura, em textures/gui/foto/fundo; vazio = pano liso. */
	public String fundo() {
		return fundo;
	}

	void pintar(String novo) {
		fundo = novo;
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		fundo = entrada.getStringOr("fundo", "");
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!fundo.isEmpty())
			saida.putString("fundo", fundo);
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
