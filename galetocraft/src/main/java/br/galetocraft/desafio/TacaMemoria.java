package br.galetocraft.desafio;

import br.galetocraft.desafio.TacaBlock.Gravado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** O que está gravado na chapa de uma taça da Copa. */
public final class TacaMemoria extends BlockEntity {
	public static BlockEntityType<TacaMemoria> TIPO;

	private Gravado gravado = Gravado.NINGUEM;

	public TacaMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	public Gravado gravado() {
		return gravado;
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter item) {
		super.applyImplicitComponents(item);
		gravado = item.getOrDefault(TacaBlock.GRAVADO, Gravado.NINGUEM);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder item) {
		super.collectImplicitComponents(item);
		if (!gravado.vazio())
			item.set(TacaBlock.GRAVADO, gravado);
	}

	@Override
	public void removeComponentsFromTag(ValueOutput saida) {
		saida.discard("gravado");
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		gravado = entrada.read("gravado", Gravado.CODEC).orElse(Gravado.NINGUEM);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!gravado.vazio())
			saida.store("gravado", Gravado.CODEC, gravado);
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
