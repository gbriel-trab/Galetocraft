package br.galetocraft.vila;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** O nome escrito na placa: o da vila em que ela está. Fora de uma vila, a tábua fica em branco. */
public final class PlacaMemoria extends BlockEntity {
	static BlockEntityType<PlacaMemoria> TIPO;

	private @Nullable Component nome;
	private boolean procurou;

	public PlacaMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	public static BlockEntityType<PlacaMemoria> tipo() {
		return TIPO;
	}

	/** O que está escrito (null = nada). */
	public @Nullable Component nome() {
		return nome;
	}

	void tick(ServerLevel mundo) {
		if (procurou)
			return;
		procurou = true;
		final Vila v = Vilas.daqui(mundo, getBlockPos());
		if (v == null || v.nome().equals(nome))
			return;
		nome = v.nome();
		setChanged();
		mundo.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		nome = entrada.read("nome", ComponentSerialization.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("nome", ComponentSerialization.CODEC, nome);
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
