package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.Test;

/** As vilas que o jogador já viu vão inteiras para o jogo dele cada vez que ele acha mais uma. */
class VilasTest {
	/** O Fabric mede o balde e não o que há nele, e o balde dobra de tamanho: acima disto ele vira 32768, e o Fabric recusa mais de 32 mil. */
	private static final int CABE = 16_384;

	private static GlobalPos vila(String mundo, int i) {
		return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, Identifier.parse(mundo)), new BlockPos(i * 512, 70, -i * 512));
	}

	@Test
	void quemViuVilaDemaisContinuaNoMundo() {
		List<GlobalPos> vistas = List.of();
		for (int i = 0; i < 2 * Vilas.CABEM; i++) {
			vistas = Vilas.comMais(vistas, vila("um_mod_de_nome_comprido:um_mundo_tambem", i));
			assertEquals(vila("um_mod_de_nome_comprido:um_mundo_tambem", i), vistas.getLast(), "a que ele acabou de achar entra");
		}
		assertEquals(Vilas.CABEM, vistas.size());
		assertEquals(vila("um_mod_de_nome_comprido:um_mundo_tambem", 0), vistas.getFirst(), "a primeira, a de perto de casa, nunca sai do mapa");

		final ByteBuf fio = Unpooled.buffer();
		fio.writeBoolean(true);
		GlobalPos.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(fio, vistas);
		assertTrue(fio.array().length <= CABE, "com " + vistas.size() + " vilas ele não entraria mais no mundo: " + fio.readableBytes() + " bytes");
	}

	@Test
	void umaListaVelhaGrandeDemaisEncolhe() {
		final List<GlobalPos> velha = java.util.stream.IntStream.range(0, 700).mapToObj(i -> vila("minecraft:overworld", i)).toList();
		assertEquals(Vilas.CABEM, Vilas.comMais(velha, vila("minecraft:overworld", 700)).size());
	}
}
