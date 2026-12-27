package br.galetocraft.foto;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** O que um pano pintado lembra: a terra que está pintada nele ("edo") e, enquanto o mundo está aberto, de quem é o galeto que posa ali. */
public final class PanoMemoria extends BlockEntity {
	public static BlockEntityType<PanoMemoria> TIPO;

	private String fundo = "";
	private @Nullable UUID quem;

	public PanoMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	/** O nome da pintura, em textures/gui/foto/fundo; vazio = pano liso. */
	public String fundo() {
		return fundo;
	}

	/** De quem é o galeto que está no tapete agora; null = o estúdio está livre. */
	public @Nullable UUID quem() {
		return quem;
	}

	void pintar(String novo) {
		fundo = novo;
		setChanged();
		avisar();
	}

	void usar(@Nullable UUID pessoa) {
		quem = pessoa;
		avisar();
	}

	private void avisar() {
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		fundo = entrada.getStringOr("fundo", "");
		quem = entrada.read("quem", UUIDUtil.CODEC).orElse(null); // só vem pela rede: no mundo gravado não há ninguém posando
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!fundo.isEmpty())
			saida.putString("fundo", fundo);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = saveCustomOnly(registros);
		if (quem != null)
			t.store("quem", UUIDUtil.CODEC, quem);
		return t;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
