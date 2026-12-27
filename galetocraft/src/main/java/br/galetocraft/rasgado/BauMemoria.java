package br.galetocraft.rasgado;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** De quem é o baú enterrado, o que há nele e quando a tampa começou a subir. */
public final class BauMemoria extends BlockEntity {
	public static BlockEntityType<BauMemoria> TIPO;

	private @Nullable UUID quem;
	private String dono = "";
	private int tesouro;
	private long semente, desde;
	private boolean entregue;

	public BauMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	void enterrado(ServerPlayer p, int tesouro, long semente) {
		quem = p.getUUID();
		dono = p.getScoreboardName();
		this.tesouro = tesouro;
		this.semente = semente;
		mudou();
	}

	/** Sem dono (posto no modo criativo), é de quem o abrir. */
	boolean ehDe(Player p) {
		return quem == null || quem.equals(p.getUUID());
	}

	String dono() {
		return dono;
	}

	int tesouro() {
		return tesouro;
	}

	boolean aberto() {
		return desde > 0;
	}

	boolean entregue() {
		return entregue;
	}

	void abrir() {
		desde = Math.max(1, level.getGameTime());
		mudou();
	}

	void fechar() {
		desde = 0;
		mudou();
	}

	/** A pessoa a quem dar o que há aqui, uma vez só; null = já foi dado, ou ela não está por perto. */
	@Nullable ServerPlayer entregar(ServerLevel mundo) {
		final ServerPlayer p = entregue ? null : quem == null ? (ServerPlayer) mundo.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 8, false)
				: mundo.getPlayerByUUID(quem) instanceof ServerPlayer q ? q : null;
		if (p != null) {
			entregue = true;
			setChanged();
		}
		return p;
	}

	/** Quanto a tampa já subiu, de 0 a 1. */
	public double tampa(double agora) {
		if (desde <= 0)
			return 0;
		final double t = Math.clamp((agora - desde) / BauBlock.SOBE, 0, 1);
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	public long semente() {
		return semente;
	}

	private void mudou() {
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		quem = entrada.read("quem", UUIDUtil.CODEC).orElse(null);
		dono = entrada.getStringOr("dono", "");
		tesouro = entrada.getIntOr("tesouro", 0);
		semente = entrada.getLongOr("semente", 0);
		desde = entrada.getLongOr("desde", 0);
		entregue = entrada.getBooleanOr("entregue", false);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("quem", UUIDUtil.CODEC, quem);
		saida.putString("dono", dono);
		saida.putInt("tesouro", tesouro);
		saida.putLong("semente", semente);
		saida.putLong("desde", desde);
		saida.putBoolean("entregue", entregue);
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
