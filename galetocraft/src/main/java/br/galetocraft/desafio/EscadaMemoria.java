package br.galetocraft.desafio;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** De quem é a escada: é o recorde dele que fica amarrado nela, à vista de quem passa. */
public final class EscadaMemoria extends BlockEntity {
	private UUID dono;
	/** O que quem olha vê: só o cliente usa. */
	private int recorde;

	public EscadaMemoria(BlockPos onde, BlockState estado) {
		super(Escada.MEMORIA, onde, estado);
	}

	void doDono(Player quem) {
		dono = quem.getUUID();
		mudou();
	}

	boolean de(UUID jogador) {
		return jogador.equals(dono);
	}

	/** O recorde do dono (0 = ainda no chão, sem fita). */
	public int recorde() {
		return recorde;
	}

	void mudou() {
		setChanged();
		if (level instanceof ServerLevel)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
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
		recorde = entrada.getIntOr("recorde", 0);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = new CompoundTag();
		if (level instanceof ServerLevel mundo && dono != null)
			t.putInt("recorde", Optional.ofNullable(Escada.recordes(mundo.getServer()).get(dono)).map(Escada.Recorde::degrau).orElse(0));
		return t;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
