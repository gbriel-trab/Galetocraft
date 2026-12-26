package br.galetocraft.corrida;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * O que quem está vendo precisa saber de uma porteira: o número, a cor e para que lado fica a seguinte. No servidor ela não lembra de nada
 * disso (quem sabe é {@link Pistas}): a cada vez que alguém a vê, a resposta vem de lá. Só fica gravado se ela é de uma vila.
 */
public final class PorteiraMemoria extends BlockEntity {
	public static BlockEntityType<PorteiraMemoria> TIPO;

	private int numero;
	private DyeColor cor = DyeColor.RED;
	/** O giro de quem olha para a seguinte. */
	private float rumo;
	private boolean daVila;

	public PorteiraMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	/** 0 = ela ficou fora de toda pista (alguém a pôs por comando). */
	public int numero() {
		return numero;
	}

	public DyeColor cor() {
		return cor;
	}

	public float rumo() {
		return rumo;
	}

	public boolean daVila() {
		return daVila;
	}

	void nasceuNaVila() {
		daVila = true;
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (daVila)
			saida.putBoolean("da_vila", true);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		daVila = entrada.getBooleanOr("da_vila", false);
		numero = entrada.getIntOr("numero", 0);
		cor = DyeColor.byId(entrada.getIntOr("cor", DyeColor.RED.getId()));
		rumo = entrada.getFloatOr("rumo", 0);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = saveCustomOnly(registros);
		if (level instanceof ServerLevel mundo) {
			final Pista pista = Pistas.de(mundo.getServer()).daPorteira(mundo.dimension(), worldPosition);
			final Porteira eu = pista == null ? null : pista.em(worldPosition);
			if (eu != null) {
				t.putInt("numero", eu.numero());
				t.putInt("cor", eu.cor().getId());
				t.putFloat("rumo", Corrida.rumo(eu, pista.porteiras()));
			}
		}
		return t;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
