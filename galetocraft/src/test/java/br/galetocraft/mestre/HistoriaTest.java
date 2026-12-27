package br.galetocraft.mestre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.imageio.ImageIO;

import com.google.gson.JsonParser;

import br.galetocraft.texto.Textos.Lingua;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

/** "A manhã em que o galo não cantou": as oito folhas, as gravuras, os versos e a chave que as põe no jogo. */
class HistoriaTest {
	private static final Path GRAVURAS = Path.of("src/main/resources/assets/galetocraft/textures/gui/historia");

	@Test
	void umaFolhaDeCadaMestreEOFim() {
		assertEquals(8, Historia.FOLHAS.size());
		assertEquals(Plumas.MESTRES, Historia.FOLHAS.subList(0, 7));
		assertEquals(Historia.FIM, Historia.FOLHAS.getLast());
	}

	@Test
	void cadaFolhaTemGravuraEVersos() throws Exception {
		final Set<String> vistos = new HashSet<>();
		for (String f : Historia.FOLHAS) {
			for (String[] g : new String[][] { { f + ".png", "234", "150" }, { "livro_" + f + ".png", "156", "100" } }) {
				final var im = ImageIO.read(GRAVURAS.resolve(g[0]).toFile());
				assertEquals(List.of(g[1], g[2]), List.of("" + im.getWidth(), "" + im.getHeight()), g[0]);
			}
			final int versos = Historia.FIM.equals(f) ? 8 : 4;
			for (Lingua l : Lingua.values()) {
				for (int i = 1; i <= versos; i++) {
					final String v = l.textos().get("galetocraft.historia." + f + "." + i);
					assertTrue(v != null && !v.isBlank() && !v.contains("%"), l + " " + f + " " + i);
					assertTrue(vistos.add(l + v), "verso repetido: " + v);
				}
				assertFalse(l.textos().containsKey("galetocraft.historia." + f + "." + (versos + 1)), "verso que ninguém lê: " + f);
				assertFalse(l.textos().get("galetocraft.historia." + f + ".arte").isBlank(), f);
			}
		}
		try (var l = Files.list(GRAVURAS)) {
			assertEquals(16, l.count(), "gravura sobrando");
		}
	}

	/** A chave dos dados manda; o teste no jogo troca, e devolve. */
	@Test
	void aChaveEADosDados() throws Exception {
		final boolean dados = JsonParser.parseString(Files.readString(Path.of("src/main/resources/galetocraft_dados/historia.json"), StandardCharsets.UTF_8)).getAsJsonObject().get("vale").getAsBoolean();
		assertEquals(dados, Historia.vale());
		Historia.testeVale(!dados);
		assertEquals(!dados, Historia.vale());
		Historia.testeVale(null);
		assertEquals(dados, Historia.vale());
	}

	@Test
	void osPacotesViajam() {
		for (String f : Historia.FOLHAS) {
			final ByteBuf b = Unpooled.buffer();
			Historia.Contar.CODEC.encode(b, new Historia.Contar(f));
			Historia.Ouviu.CODEC.encode(b, new Historia.Ouviu(f));
			assertEquals(f, Historia.Contar.CODEC.decode(b).folha());
			assertEquals(f, Historia.Ouviu.CODEC.decode(b).folha());
			assertEquals(0, b.readableBytes());
		}
	}
}
