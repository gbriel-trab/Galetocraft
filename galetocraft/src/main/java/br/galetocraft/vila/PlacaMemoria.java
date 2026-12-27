package br.galetocraft.vila;

import java.util.List;

import com.mojang.serialization.Codec;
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

/** O que está escrito na placa: o nome da vila em que ela está e o de quem já a ajudou. Fora de uma vila, a tábua fica em branco. */
public final class PlacaMemoria extends BlockEntity {
	static BlockEntityType<PlacaMemoria> TIPO;
	private static final Codec<List<String>> NOMES = Codec.STRING.listOf();

	/** De quantos em quantos ticks ela olha se alguém entrou para a lista. */
	private static final int OLHA = 100;

	private @Nullable Component nome;
	private List<String> ajudaram = List.of();
	private @Nullable Vila vila;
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

	/** Quem já ajudou esta vila, do mais novo ao mais velho. */
	public List<String> ajudaram() {
		return ajudaram;
	}

	void tick(ServerLevel mundo) {
		if (procurou && (vila == null || Math.floorMod(mundo.getGameTime() + getBlockPos().asLong(), (long) OLHA) != 0))
			return;
		if (!procurou)
			vila = Vilas.daqui(mundo, getBlockPos());
		procurou = true;
		if (vila == null)
			return;
		final LivroDeVilas.Pagina pagina = LivroDeVilas.de(mundo).pagina(vila.praca());
		final List<String> agora = pagina == null ? List.of() : List.copyOf(pagina.nomes());
		if (vila.nome().equals(nome) && agora.equals(ajudaram))
			return;
		nome = vila.nome();
		ajudaram = agora;
		setChanged();
		mundo.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		nome = entrada.read("nome", ComponentSerialization.CODEC).orElse(null);
		ajudaram = entrada.read("ajudaram", NOMES).orElse(List.of());
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("nome", ComponentSerialization.CODEC, nome);
		if (!ajudaram.isEmpty())
			saida.store("ajudaram", NOMES, ajudaram);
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
