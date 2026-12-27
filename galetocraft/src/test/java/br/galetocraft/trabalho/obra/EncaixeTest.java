package br.galetocraft.trabalho.obra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import br.galetocraft.vila.ConferirVilasTest;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Para onde a casa vai quando se aponta, e o que viaja entre quem encaixa e o servidor. */
class EncaixeTest {
	private static final int CHAO = TerrenoDeMentira.CHAO;
	private static Planta abrigo, ponte;

	@BeforeAll
	static void ligar() {
		ConferirVilasTest.ligarEtiquetas();
		abrigo = Plantas.ler("base/abrigo", "");
		ponte = Plantas.ler("base/ponte", "");
	}

	private final TerrenoDeMentira mundo = new TerrenoDeMentira();

	private void nasce(Block qual, int altura) {
		mundo.set(new BlockPos(10, altura, 20), qual);
	}

	/** O meio da casa cai no bloco para onde se olha, com a camada do chão no lugar da grama. */
	private void assenta(int altura, Planta planta, Rotation giro) {
		for (int de = altura; de <= CHAO + 8; de++) {
			final Encaixe e = Encaixe.em(mundo, planta, new BlockPos(10, de, 20), giro);
			assertEquals(altura, e.canto().getY(), "apontando para a altura " + de);
			assertEquals(10 - e.emX() / 2, e.canto().getX());
			assertEquals(20 - e.emZ() / 2, e.canto().getZ());
			assertTrue(e.caixa().isInside(new BlockPos(10, altura, 20)));
		}
	}

	@Test
	void aCasaVaiParaOndeSeOlha() {
		for (Rotation giro : Rotation.values()) {
			assenta(CHAO, abrigo, giro);
			assenta(CHAO, ponte, giro);
		}
	}

	@Test
	void matoTroncoECopaNaoSaoChao() {
		nasce(Blocks.TALL_GRASS, CHAO + 1);
		assenta(CHAO, abrigo, Rotation.NONE);
		for (int y = 1; y < 6; y++)
			nasce(y < 4 ? Blocks.OAK_LOG : Blocks.OAK_LEAVES, CHAO + y);
		assenta(CHAO, abrigo, Rotation.NONE);
	}

	@Test
	void naAguaAPlantaFicaNaFlorDela() {
		nasce(Blocks.WATER, CHAO + 1);
		nasce(Blocks.WATER, CHAO + 2);
		assenta(CHAO + 2, ponte, Rotation.CLOCKWISE_90);
	}

	@Test
	void aFrenteOlhaParaQuemEncaixa() {
		for (Direction d : Direction.Plane.HORIZONTAL)
			assertEquals(d, new Encaixe(abrigo, BlockPos.ZERO, Encaixe.giroPara(d)).frente());
	}

	/** A casa virada quatro vezes para o mesmo lado volta a ser a mesma, e cada lugar dela continua dentro da caixa. */
	@Test
	void virarNaoPerdeNenhumBloco() {
		Rotation giro = Rotation.NONE;
		for (int i = 0; i < 4; i++) {
			final Encaixe e = new Encaixe(ponte, new BlockPos(3, 64, -7), giro);
			final BoundingBox c = e.caixa();
			assertEquals(ponte.lugares(), java.util.stream.IntStream.range(0, ponte.lugares()).mapToObj(e::onde).peek(p -> assertTrue(c.isInside(p), "" + p)).distinct().count());
			giro = giro.getRotated(Rotation.CLOCKWISE_90);
		}
		assertEquals(Rotation.NONE, giro);
	}

	private static <T> void viaja(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T pacote) {
		final RegistryFriendlyByteBuf fio = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(fio, pacote);
		assertTrue(fio.readableBytes() < 400, pacote + " tem " + fio.readableBytes() + " bytes");
		assertEquals(pacote, codec.decode(fio));
		assertEquals(0, fio.readableBytes());
	}

	@Test
	void osPacotesChegamIguais() {
		final BlockPos onde = new BlockPos(-300, 70, 41);
		viaja(ObraNaTela.Estado.CODEC, new ObraNaTela.Estado(onde, List.of(0, 10, 25, 30000, 0, 7, 1), true, false));
		viaja(ObraNaTela.Resposta.CODEC, new ObraNaTela.Resposta(onde, Optional.empty()));
		for (Vistoria.Nao n : Vistoria.Nao.values())
			viaja(ObraNaTela.Resposta.CODEC, new ObraNaTela.Resposta(onde, Optional.of(n)));
		viaja(ObraNaTela.Voo.CODEC, new ObraNaTela.Voo(onde, new Vec3(1.5, 70.25, -3), Blocks.OAK_STAIRS.defaultBlockState(), true));
		for (ObraNaTela.Acao a : ObraNaTela.Acao.values())
			viaja(ObraNaTela.Pedido.CODEC, new ObraNaTela.Pedido(onde, a));
		for (Rotation r : Rotation.values())
			viaja(ObraNaTela.Pedido.CODEC, new ObraNaTela.Pedido(onde, ObraNaTela.Acao.COMECAR, Optional.of(ObraNaTela.Lugar.de(new Encaixe(abrigo, onde, r)))));
		viaja(Livro.Aprendeu.CODEC, new Livro.Aprendeu("praia/rede", "2d"));
		viaja(Medicao.Mira.CODEC, Medicao.Mira.NADA);
		viaja(Medicao.Mira.CODEC, new Medicao.Mira(Optional.of(new BoundingBox(1, 2, 3, 14, 15, 16)), "praia/rede", "2d", false));
	}

	/** O que um pacote de fora traz de errado não derruba ninguém: um número que não existe vira um que existe. */
	@Test
	void umNumeroErradoNaoDerruba() {
		final RegistryFriendlyByteBuf fio = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		BlockPos.STREAM_CODEC.encode(fio, BlockPos.ZERO);
		fio.writeVarInt(-77);
		fio.writeBoolean(false);
		assertTrue(List.of(ObraNaTela.Acao.values()).contains(ObraNaTela.Pedido.CODEC.decode(fio).acao()));
	}
}
