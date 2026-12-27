package br.galetocraft.corrida;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/**
 * Uma porteira da pista. O arco é só desenho: o que vale é passar por cima da chapa, entre os mastros, para um lado ou para o outro.
 *
 * @param onde o bloco da chapa
 * @param giro para onde o arco olha, em dezesseis rumos, como a placa do Minecraft
 * @param cor  a do pano
 */
public record Porteira(int numero, BlockPos onde, int giro, DyeColor cor) {
	public static final int RUMOS = 16;
	/** Do meio até onde vale passar, em blocos: os mastros começam a dois, e quem raspa neles passou. */
	public static final double VAO = 2.4;
	/** Quanto abaixo e acima da chapa ainda vale: o chão pode ser torto, e há quem passe pulando. */
	public static final double ABAIXO = 4, ACIMA = 5.5;

	static final Codec<Porteira> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("numero").forGetter(Porteira::numero), BlockPos.CODEC.fieldOf("onde").forGetter(Porteira::onde),
			Codec.intRange(0, RUMOS - 1).fieldOf("giro").forGetter(Porteira::giro), DyeColor.CODEC.optionalFieldOf("cor", DyeColor.RED).forGetter(Porteira::cor)).apply(i, Porteira::new));
	public static final StreamCodec<ByteBuf, Porteira> REDE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Porteira::numero, BlockPos.STREAM_CODEC, Porteira::onde, ByteBufCodecs.VAR_INT,
			Porteira::giro, DyeColor.STREAM_CODEC, Porteira::cor, Porteira::new);

	/** Onde se pisa nela. */
	public Vec3 meio() {
		return Vec3.atBottomCenterOf(onde).add(0, 1 / 16.0, 0);
	}

	/** Para onde o arco olha, no giro de quem olha para o mesmo lado. */
	public float graus() {
		return giro * 360f / RUMOS;
	}

	Porteira comNumero(int novo) {
		return new Porteira(novo, onde, giro, cor);
	}

	/** Em que parte deste passo, de 0 a 1, alguém passou por baixo do arco; -1 = não passou. Quem começa em cima da linha não passou ainda. */
	public double cruza(Vec3 de, Vec3 ate) {
		final Vec3 n = Vec3.directionFromRotation(0, graus()), c = meio();
		final double antes = de.subtract(c).multiply(1, 0, 1).dot(n), depois = ate.subtract(c).multiply(1, 0, 1).dot(n);
		if (antes == 0 || antes > 0 == depois > 0 && depois != 0)
			return -1;
		final double parte = antes / (antes - depois);
		final Vec3 la = de.lerp(ate, parte).subtract(c);
		return Math.abs(la.z * n.x - la.x * n.z) <= VAO && la.y >= -ABAIXO && la.y <= ACIMA ? parte : -1;
	}
}
