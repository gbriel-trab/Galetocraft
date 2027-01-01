package br.galetocraft.meta;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import javax.imageio.ImageIO;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galista.Pistas;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caminhos.Pergunta;
import br.galetocraft.meta.Caminhos.Que;
import br.galetocraft.meta.Caminhos.Resposta;
import br.galetocraft.texto.Textos;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

/** "Ver o caminho": o que se pergunta ao servidor e o que ele responde, e os desenhos que a página do compadre usa. */
class CaminhosTest {
	private static final Path GUI = Path.of("src/main/resources/assets/galetocraft/textures/gui");

	private static <T> T viaja(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T v) {
		final RegistryFriendlyByteBuf ida = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY), volta = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(ida, v);
		final byte[] antes = ByteBufUtil.getBytes(ida);
		final T veio = codec.decode(ida);
		assertEquals(0, ida.readableBytes(), "leu tudo");
		codec.encode(volta, veio);
		assertArrayEquals(antes, ByteBufUtil.getBytes(volta));
		return veio;
	}

	@Test
	void aPerguntaEARespostaChegamIguais() {
		for (Que q : Que.values()) {
			final Pergunta p = new Pergunta(q, q == Que.ESPECIE ? "quetzalcoco" : "");
			assertEquals(p, viaja(Pergunta.CODEC, p));
			assertEquals(Resposta.nada(p), viaja(Resposta.CODEC, Resposta.nada(p)));
			final Resposta r = new Resposta(p, Optional.of(new BlockPos(-29_000_000, 0, 6400)), "andes", "terreiro", Textos.t("vila.nome.andes.vila.1", "Tayta"));
			assertEquals(r, viaja(Resposta.CODEC, r));
		}
	}

	/** A que ela procura tem sempre uma terra de verdade, e o que é segredo não se responde. */
	@Test
	void todaEspecieTemOndeProcurar() {
		for (Especie e : DadosGaletocraft.get().especies()) {
			assertFalse(Pistas.biomas(e.id()).isEmpty(), e.id());
			assertTrue(e.id().length() <= 32, e.id());
		}
	}

	/** Do mais fácil ao mais difícil, sem empate: a mesma pessoa vê a mesma ideia o dia inteiro. */
	@Test
	void aOrdemDosQueFaltam() {
		final var todas = new java.util.ArrayList<Especie>();
		DadosGaletocraft.get().especies().forEach(todas::add);
		java.util.Collections.shuffle(todas, new java.util.Random(7));
		todas.sort(Pistas.DO_MAIS_FACIL);
		assertEquals("salambrasa", todas.getFirst().id(), "o primeiro Caipira do Galetário");
		assertTrue(Regras.lendario(todas.getLast().raridade()));
		for (int i = 1; i < todas.size(); i++)
			assertTrue(Pistas.DO_MAIS_FACIL.compare(todas.get(i - 1), todas.get(i)) < 0);
	}

	/** Os desenhos que a página pede existem, no tamanho em que ela os corta. */
	@Test
	void osDesenhosExistem() throws Exception {
		for (String m : Plumas.MESTRES)
			tamanho("plumas/em_pe_" + m, 28, 62);
		tamanho("plumas/leque", 90, 47);
		for (Vontade v : Vontade.values())
			tamanho("sprites/galetario/carimbo_" + v.id(), 20, 20);
		for (String s : new String[] { "rinha/galo", "trabalho/lenha" })
			tamanho("sprites/" + s, 16, 16);
		for (String s : new String[] { "lugar_caminho", "lugar_pedido" })
			tamanho("sprites/mapa/" + s, 15, 15);
		tamanho("sprites/mapa/lugar_chefe", 15, 16);
	}

	private static void tamanho(String arquivo, int larg, int alt) throws Exception {
		final Path p = GUI.resolve(arquivo + ".png");
		assertTrue(Files.exists(p), arquivo);
		final var im = ImageIO.read(p.toFile());
		assertEquals(larg + "×" + alt, im.getWidth() + "×" + im.getHeight(), arquivo);
	}
}
