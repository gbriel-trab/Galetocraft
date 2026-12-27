package br.galetocraft.rasgado;

import java.nio.ByteBuffer;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O que o papel desta pessoa mostra: o chão de verdade de um quadrado de 128 por 128 blocos, e onde está o X. Quem o transforma em desenho é o
 * cliente. A pessoa só fica sabendo que quadrado do mundo é este quando o encaixa no mapa ({@link Mesa#encaixe}).
 *
 * @param origem  onde se usou o primeiro pedaço
 * @param canto   o canto noroeste do quadrado, no mundo
 * @param xis     o X, contado do canto (0 a 127 em x e em z)
 * @param casa    o meio do largo de uma vila que caiu dentro do quadrado, contado do canto
 * @param desenho a altura do chão em relação ao mar (64 por 64, um byte cada), a água (um bit por bloco) e o jeito do chão (32 por 32, dois em
 *                cada byte)
 * @param ordem   em que ordem os pedaços aparecem: o primeiro é o mais fácil de reconhecer
 * @param liso    não há beira de água nem mudança de mata no papel: ele se encaixa sozinho, porque ninguém o reconheceria
 */
public record Rascunho(long semente, BlockPos origem, BlockPos canto, BlockPos xis, Optional<BlockPos> casa, byte[] desenho, int ordem, int tesouro, boolean liso) {
	/** Blocos de cada lado do quadrado; e de cada lado das grades de altura e de jeito. */
	public static final int LADO = 128, ALTURAS = 64, JEITOS = 32;
	private static final int BYTES = ALTURAS * ALTURAS + LADO * LADO / 8 + JEITOS * JEITOS / 2;

	static final Codec<Rascunho> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("semente").forGetter(Rascunho::semente), BlockPos.CODEC.fieldOf("origem").forGetter(Rascunho::origem),
			BlockPos.CODEC.fieldOf("canto").forGetter(Rascunho::canto), BlockPos.CODEC.fieldOf("xis").forGetter(Rascunho::xis), BlockPos.CODEC.optionalFieldOf("casa").forGetter(Rascunho::casa),
			Codec.BYTE_BUFFER.xmap(Rascunho::bytes, ByteBuffer::wrap).fieldOf("desenho").forGetter(Rascunho::desenho), Codec.INT.optionalFieldOf("ordem", 0b11100100).forGetter(Rascunho::ordem),
			Codec.INT.optionalFieldOf("tesouro", 0).forGetter(Rascunho::tesouro), Codec.BOOL.optionalFieldOf("liso", false).forGetter(Rascunho::liso)).apply(i, Rascunho::new));

	/** Para a dona: tudo, menos onde é e o que há lá. */
	static final StreamCodec<ByteBuf, Rascunho> REDE = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Rascunho::semente, BlockPos.STREAM_CODEC, Rascunho::origem, BlockPos.STREAM_CODEC, Rascunho::xis,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Rascunho::casa, ByteBufCodecs.byteArray(BYTES), Rascunho::desenho,
			(semente, origem, xis, casa, desenho) -> new Rascunho(semente, origem, BlockPos.ZERO, xis, casa, desenho, 0, 0, false));

	private static byte[] bytes(ByteBuffer b) {
		final byte[] r = new byte[b.remaining()];
		b.duplicate().get(r);
		return r;
	}

	/** Junta as três grades no desenho. */
	static byte[] juntar(byte[] altura, boolean[] agua, RasgadoRegras.Jeito[] jeito) {
		final byte[] d = new byte[BYTES];
		System.arraycopy(altura, 0, d, 0, ALTURAS * ALTURAS);
		for (int i = 0; i < agua.length; i++)
			if (agua[i])
				d[ALTURAS * ALTURAS + (i >> 3)] |= (byte) (1 << (i & 7));
		for (int i = 0; i < jeito.length; i++)
			d[BYTES - JEITOS * JEITOS / 2 + (i >> 1)] |= (byte) (jeito[i].ordinal() << 4 * (i & 1));
		return d;
	}

	Rascunho com(int tesouro) {
		return new Rascunho(semente, origem, canto, xis, casa, desenho, ordem, tesouro, liso);
	}

	/** O papel veio inteiro? Um mundo mexido por fora pode trazer um que não é. */
	public boolean inteiro() {
		return desenho.length == BYTES;
	}

	public byte[] altura() {
		return java.util.Arrays.copyOf(desenho, ALTURAS * ALTURAS);
	}

	public byte[] agua() {
		return java.util.Arrays.copyOfRange(desenho, ALTURAS * ALTURAS, ALTURAS * ALTURAS + LADO * LADO / 8);
	}

	public byte[] jeito() {
		final byte[] j = new byte[JEITOS * JEITOS];
		for (int i = 0; i < j.length; i++)
			j[i] = (byte) (desenho[BYTES - JEITOS * JEITOS / 2 + (i >> 1)] >> 4 * (i & 1) & 15);
		return j;
	}

	/** O X, no mundo (só no servidor: o cliente não recebe o canto). A altura não quer dizer nada: o chão se olha quando a pessoa chega perto. */
	BlockPos xisNoMundo() {
		return canto.offset(xis.getX(), 0, xis.getZ());
	}

	/** Em que pedaço está o X. */
	public int pedacoDoXis() {
		return (xis.getZ() >= LADO / 2 ? 2 : 0) + (xis.getX() >= LADO / 2 ? 1 : 0);
	}
}
