package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.vila.DadosDaVila.Horario;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** O relógio das bancas, os nomes das vilas e os lugares que a gente conhece. */
class DadosDaVilaTest {
	@Test
	void aBancaAbreEFecha() {
		final Horario dia = new Horario(1000, 11000), madruga = new Horario(23500, 14000), sempre = new Horario(0, 24000);
		assertFalse(dia.aberto(999));
		assertTrue(dia.aberto(1000));
		assertTrue(dia.aberto(10999));
		assertFalse(dia.aberto(11000));
		assertFalse(madruga.aberto(23499)); // antes de amanhecer
		assertTrue(madruga.aberto(23500));
		assertTrue(madruga.aberto(0));
		assertFalse(madruga.aberto(14000));
		for (int h = 0; h < 24000; h += 500)
			assertTrue(sempre.aberto(h));
	}

	@Test
	void aComidaMadrugaEOBotequimViraANoite() {
		assertTrue(DadosDaVila.horario(Oficio.QUITUTES).aberto(23600), "quem viaja cedo já acha o que comer");
		assertTrue(DadosDaVila.horario(Oficio.QUITUTES).aberto(12500));
		assertTrue(DadosDaVila.horario(Oficio.BOTEQUIM).aberto(18000));
		assertFalse(DadosDaVila.horario(Oficio.FERRARIA).aberto(18000));
	}

	@Test
	void aHoraEAQueSeLe() {
		// sem o mod ligado a língua devolve a chave; aqui interessa só qual dos dois jeitos e quais números
		assertEquals("galetocraft.vila.hora", chave(1000));
		assertEquals("galetocraft.vila.hora.e", chave(23500));
	}

	private static String chave(int tick) {
		return ((net.minecraft.network.chat.contents.TranslatableContents) DadosDaVila.hora(tick).getContents()).getKey();
	}

	@Test
	void oNomeESempreOMesmoEVariaDeVilaParaVila() {
		final BlockPos aqui = new BlockPos(812, 70, -340);
		assertEquals(DadosDaVila.nome("fazenda", "vila", aqui, 42), DadosDaVila.nome("fazenda", "vila", aqui.above(9), 42), "a altura não conta");
		assertNotEquals(DadosDaVila.nome("fazenda", "vila", aqui, 42), DadosDaVila.nome("fazenda", "vila", aqui, 43), "outro mundo, outro nome");
		final Set<Object> nomes = new HashSet<>();
		for (int i = 0; i < 200; i++)
			nomes.add(DadosDaVila.nome("fazenda", "vila", new BlockPos(i * 700, 64, i * 331), 42).toString());
		assertTrue(nomes.size() > 40, "só " + nomes.size() + " nomes diferentes em 200 vilas");
	}

	@Test
	void osGaletosDaTerraExistem() {
		for (String estilo : DadosDaVila.estilos())
			for (String g : DadosDaVila.galetos(estilo))
				assertTrue(DadosGaletocraft.get().especie(g) != null, estilo + ": " + g);
		assertEquals(DadosDaVila.galetos("fazenda"), DadosDaVila.galetos("lugar_que_nao_existe"), "estilo novo sem lista usa a da fazenda");
	}

	/** Cada quantidade de vilas.json é a dos textos que existem, nas duas línguas: nem falta um, nem sobra um que ninguém diz. */
	@Test
	void asQuantidadesSaoAsDosTextos() {
		final JsonObject dados = json("/galetocraft_dados/vilas.json");
		for (String lingua : new String[] { "pt_br", "en_us" }) {
			final JsonObject textos = json("/assets/galetocraft/lang/" + lingua + ".json");
			dados.getAsJsonObject("oi").entrySet().forEach(e -> quantos(textos, "vila.oi." + e.getKey() + ".%d", e.getValue().getAsInt()));
			dados.getAsJsonObject("nomes").entrySet().forEach(e -> quantos(textos, (Set.of("sitio", "vila", "cidade").contains(e.getKey()) ? "vila.nome." : "vila.lugar.") + e.getKey() + ".%d", e.getValue().getAsInt()));
			quantos(textos, "vila.prosa.%d.a", dados.get("prosas").getAsInt());
			quantos(textos, "vila.prosa.%d.b", dados.get("prosas").getAsInt());
		}
	}

	private static void quantos(JsonObject textos, String chave, int n) {
		for (int i = 0; i <= n; i++)
			assertEquals(i < n, textos.has("galetocraft." + String.format(chave, i)), String.format(chave, i) + " de " + n);
	}

	private static JsonObject json(String onde) {
		try (Reader r = new InputStreamReader(DadosDaVilaTest.class.getResourceAsStream(onde), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Test
	void oLargoPedeGenteEmTodoTamanho() {
		for (String t : new String[] { "sitio", "vila", "cidade" })
			assertTrue(DadosDaVila.noLargo(t) >= 2, t);
	}

	/** A marca é escrita como se o bloco olhasse para o norte, e gira com ele. */
	@Test
	void aMarcaGiraComABloco() {
		final Marca m = new Marca("banco", 2, 1, -3, Direction.WEST);
		final BlockPos casa = new BlockPos(100, 64, 100);
		assertEquals(new Marca.Lugar("banco", new BlockPos(102, 65, 97), Direction.WEST), m.noMundo(casa, Direction.NORTH));
		assertEquals(new Marca.Lugar("banco", new BlockPos(103, 65, 102), Direction.NORTH), m.noMundo(casa, Direction.EAST));
		assertEquals(new Marca.Lugar("banco", new BlockPos(98, 65, 103), Direction.EAST), m.noMundo(casa, Direction.SOUTH));
		assertEquals(new Marca.Lugar("banco", new BlockPos(97, 65, 98), Direction.SOUTH), m.noMundo(casa, Direction.WEST));
	}
}
