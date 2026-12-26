package br.galetocraft.evento;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
import org.jspecify.annotations.Nullable;

/** O que o palco de uma vila lembra: de que largo ele é, quem cantou melhor da última vez, e se hoje tem concurso. */
public final class PalcoMemoria extends BlockEntity {
	public static BlockEntityType<PalcoMemoria> TIPO;

	/**
	 * @param dono   de quem é o galeto
	 * @param dia    quando ele ganhou, em {@link br.galetocraft.mundo.Dia}
	 * @param pontos os das três rodadas, somados
	 */
	public record Campeao(String especie, String galeto, String dono, long dia, int pontos) {
		public static final Campeao NINGUEM = new Campeao("", "", "", -1, 0);
		static final Codec<Campeao> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Campeao::especie), Codec.STRING.fieldOf("galeto").forGetter(Campeao::galeto),
				Codec.STRING.fieldOf("dono").forGetter(Campeao::dono), Codec.LONG.optionalFieldOf("dia", -1L).forGetter(Campeao::dia), Codec.INT.optionalFieldOf("pontos", 0).forGetter(Campeao::pontos))
				.apply(i, Campeao::new));

		public boolean vazio() {
			return especie.isEmpty();
		}
	}

	private Campeao campeao = Campeao.NINGUEM;
	/** O meio do largo; null = alguém pôs este palco à mão, e ninguém canta nele. */
	private @Nullable BlockPos praca;
	private boolean hoje;

	public PalcoMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	void nasceu(BlockPos praca) {
		this.praca = praca;
		setChanged();
	}

	public @Nullable BlockPos praca() {
		return praca;
	}

	public Campeao campeao() {
		return campeao;
	}

	/** É dia de concurso e o palco ainda recebe quem queira cantar? */
	public boolean hoje() {
		return hoje;
	}

	/** Um concurso acabou aqui. No mesmo dia, só troca de nome quem fez mais pontos. */
	void campeao(Campeao novo) {
		if (novo.dia() == campeao.dia() && novo.pontos() <= campeao.pontos())
			return;
		campeao = novo;
		mudou();
	}

	/** Uma vez por segundo, com gente por perto: o cliente só fica sabendo quando muda. */
	public void hoje(boolean sim) {
		if (sim == hoje)
			return;
		hoje = sim;
		mudou();
	}

	private void mudou() {
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		campeao = entrada.read("campeao", Campeao.CODEC).orElse(Campeao.NINGUEM);
		praca = entrada.read("praca", BlockPos.CODEC).orElse(null);
		hoje = entrada.getBooleanOr("hoje", false);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		if (!campeao.vazio())
			saida.store("campeao", Campeao.CODEC, campeao);
		if (praca != null)
			saida.store("praca", BlockPos.CODEC, praca);
		saida.putBoolean("hoje", hoje);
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
