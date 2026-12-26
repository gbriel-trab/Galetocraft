package br.galetocraft.balanca;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * O que uma balança lembra: o último recorde batido nela, para o quadrinho, e de que largo ela é. O peso que está em cima agora vai para
 * quem está vendo, mas não é gravado: ao reabrir o mundo ela está vazia.
 */
public final class BalancaMemoria extends BlockEntity {
	public static BlockEntityType<BalancaMemoria> TIPO;

	/** O recorde do quadrinho. */
	public record Quadrinho(String especie, boolean maior, int peso, String galeto, String dono) {
		static final Codec<Quadrinho> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Quadrinho::especie), Codec.BOOL.fieldOf("maior").forGetter(Quadrinho::maior),
				Codec.INT.fieldOf("peso").forGetter(Quadrinho::peso), Codec.STRING.fieldOf("galeto").forGetter(Quadrinho::galeto), Codec.STRING.fieldOf("dono").forGetter(Quadrinho::dono))
				.apply(i, Quadrinho::new));
	}

	private @Nullable BlockPos praca;
	private @Nullable Quadrinho quadrinho;
	/** O que está em cima, em cem gramas, o que o mostrador marcava antes, quando ele começou a andar e quem está pesando. */
	private int peso, antes;
	private long desde;
	private @Nullable UUID quem;
	/** Só no cliente: o último quilo que o ponteiro passou, e quantos estalos já deu. */
	private int quilo, estalos;

	public BalancaMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	/** Esta é a do largo de uma vila. */
	public void nasceu(BlockPos praca) {
		this.praca = praca;
		mudou();
	}

	/** O meio do largo de que ela é; null = alguém a fez e pôs aqui. */
	public @Nullable BlockPos praca() {
		return praca;
	}

	public @Nullable Quadrinho quadrinho() {
		return quadrinho;
	}

	void quadrinho(Quadrinho novo) {
		quadrinho = novo;
		mudou();
	}

	/** Quem está usando agora; null = está livre. */
	public @Nullable UUID quem() {
		return quem;
	}

	/** Alguém chamou um galeto: a balança é dessa pessoa até ele descer. */
	void chamou(UUID quem) {
		this.quem = quem;
		mudou();
	}

	/** O ponteiro sai de onde está e vai até este peso. Zero = ele desceu, e ela está livre. */
	void pesar(int novo) {
		antes = (int) Math.round(marca(level.getGameTime()));
		peso = novo;
		desde = level.getGameTime();
		if (novo == 0)
			quem = null;
		mudou();
	}

	public int peso() {
		return peso;
	}

	/** O que o mostrador marca neste instante, em cem gramas. */
	public double marca(double agora) {
		return Mth.lerp(anda((agora - desde) / demora(Math.max(peso, antes))), antes, peso);
	}

	/** Quanto o tampo já desceu, de 0 a 1. */
	public double afunda(double agora) {
		return Mth.clamp(marca(agora) / Math.max(1, Math.max(peso, antes)), 0, 1);
	}

	/** No cliente, a cada tick: um estalo por quilo que o ponteiro passa. */
	void estalar() {
		final long agora = level.getGameTime();
		final int novo = (int) Math.floor(marca(agora) / 10);
		if (novo != quilo && peso > 0 && !parou(agora)) {
			estalos++;
			level.playLocalSound(worldPosition, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.3f, 1.1f + 0.7f * (float) afunda(agora), false);
		}
		quilo = novo;
	}

	/** O ponteiro já parou no peso de quem está em cima? */
	public boolean parou(double agora) {
		return peso > 0 && agora - desde >= demora(Math.max(peso, antes));
	}

	/** Em quantos ticks o ponteiro pára: quem dá mais voltas demora mais. */
	static int demora(int peso) {
		return Math.min(120, 44 + peso / 25);
	}

	/** De 0 a 1, com o balanço de uma balança de mola: passa do ponto, volta e vai parando. */
	static double anda(double t) {
		return t <= 0 ? 0 : t >= 1 ? 1 : 1 - (1 - t) * Math.exp(-5 * t) * Math.cos(9 * t);
	}

	/** Só para as provas: a máquina de teste não tem placa de som. */
	public int testeEstalos() {
		return estalos;
	}

	private void mudou() {
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		praca = entrada.read("praca", BlockPos.CODEC).orElse(null);
		quadrinho = entrada.read("quadrinho", Quadrinho.CODEC).orElse(null);
		peso = entrada.getIntOr("peso", 0);
		antes = entrada.getIntOr("antes", 0);
		desde = entrada.getLongOr("desde", 0);
		quem = entrada.read("quem", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("praca", BlockPos.CODEC, praca);
		saida.storeNullable("quadrinho", Quadrinho.CODEC, quadrinho);
	}

	/** Para quem está vendo vai também o que está em cima dela agora. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = saveCustomOnly(registros);
		t.putInt("peso", peso);
		t.putInt("antes", antes);
		t.putLong("desde", desde);
		Optional.ofNullable(quem).ifPresent(q -> t.store("quem", UUIDUtil.CODEC, q));
		return t;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
