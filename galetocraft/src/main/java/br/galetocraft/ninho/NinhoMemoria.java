package br.galetocraft.ninho;

import java.util.UUID;

import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** O que o ninho de choco lembra: de quem ele é e o retrato do ovo que está nele, para se ver o ovo com o dono fora do jogo. */
public final class NinhoMemoria extends BlockEntity {
	private static BlockEntityType<NinhoMemoria> tipo;

	/**
	 * O ovo como ele se vê no mundo.
	 *
	 * @param especie quem vai sair dele ("" = o ninho está vazio)
	 * @param pronto  o tick em que ele fica pronto: daí em diante ele treme
	 * @param abrindo o tick em que começou a se partir (0 = ainda não)
	 */
	public record Visto(String especie, long pronto, long abrindo) {
		public static final Visto NENHUM = new Visto("", 0, 0);

		public boolean vazio() {
			return especie.isEmpty();
		}
	}

	private @Nullable UUID dono;
	private String nomeDoDono = "";
	private Visto ovo = Visto.NENHUM;

	public NinhoMemoria(BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	static void registrar(NinhoDeChocoBlock bloco) {
		tipo = ModBlocos.memoria("ninho_de_choco", NinhoMemoria::new, bloco);
	}

	public static BlockEntityType<NinhoMemoria> tipo() {
		return tipo;
	}

	public @Nullable UUID dono() {
		return dono;
	}

	public String nomeDoDono() {
		return nomeDoDono;
	}

	public boolean ehDe(Player jogador) {
		return jogador.getUUID().equals(dono);
	}

	public Visto ovo() {
		return ovo;
	}

	void tomarPosse(ServerPlayer jogador) {
		dono = jogador.getUUID();
		nomeDoDono = jogador.getPlainTextName();
		mudou();
	}

	GlobalPos lugar() {
		return GlobalPos.of(level.dimension(), worldPosition);
	}

	/** O ovo que se vê no ninho passa a ser este. */
	void mostrar(Visto novo) {
		if (novo.equals(ovo))
			return;
		ovo = novo;
		mudou();
	}

	private void mudou() {
		setChanged();
		if (level instanceof ServerLevel mundo)
			mundo.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Quebraram o ninho: o ovo fica guardado com o dono, se ele está no jogo (senão {@link Ninhada} acerta quando ele voltar). */
	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level instanceof ServerLevel mundo && dono != null && mundo.getServer().getPlayerList().getPlayer(dono) instanceof ServerPlayer p)
			Ninhada.perdeuONinho(p, lugar());
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		nomeDoDono = entrada.getStringOr("nome_do_dono", "");
		ovo = new Visto(entrada.getStringOr("ovo", ""), entrada.getLongOr("pronto", 0), entrada.getLongOr("abrindo", 0));
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("nome_do_dono", nomeDoDono);
		if (!ovo.vazio()) {
			saida.putString("ovo", ovo.especie());
			saida.putLong("pronto", ovo.pronto());
			saida.putLong("abrindo", ovo.abrindo());
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		return saveCustomOnly(registros);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
