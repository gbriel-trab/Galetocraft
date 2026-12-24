package br.galetocraft.client.mapa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeManager;
import org.junit.jupiter.api.Test;

class TintaTest {
	/** O Minecraft embaralha a beira dos biomas e olha até no pedaço ao lado. O que não chegou responde "planícies": água azul no brejo. */
	@Test
	void aCorDaBeiraNaoPerguntaAoVizinho() {
		final ChunkPos pedaco = new ChunkPos(-3, 5);
		for (long semente = 0; semente < 20; semente++) {
			final Set<ChunkPos> perguntou = new HashSet<>();
			final BiomeManager biomas = new BiomeManager(Tinta.soDele(pedaco, (x, y, z) -> {
				perguntou.add(new ChunkPos(QuartPos.toSection(x), QuartPos.toSection(z)));
				return null;
			}), semente);
			for (int i = 0; i < 256; i++)
				biomas.getBiome(pedaco.getBlockAt(i & 15, 63, i >> 4));
			assertEquals(Set.of(pedaco), perguntou);
		}
	}
}
