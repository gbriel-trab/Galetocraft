package br.galetocraft.balanca;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.client.balanca.BalancaRenderer;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O corpo da balança (ferramentas/gerar_balanca.py) e o que se mexe nela. */
@ExtendWith(MinecraftLigado.class)
class BalancaTest {
	private static final Path RECURSOS = Path.of("src/main/resources/assets/galetocraft");

	private static JsonObject json(String qual) throws Exception {
		try (Reader r = Files.newBufferedReader(RECURSOS.resolve(qual))) {
			return JsonParser.parseReader(r).getAsJsonObject();
		}
	}

	private static double[] tres(JsonElement e) {
		final JsonArray a = e.getAsJsonArray();
		return new double[] { a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble() };
	}

	/** O ponteiro, o quadrinho e o tampo são desenhados à parte: têm de cair no meio do mostrador, da moldura e em cima do estrado do modelo. */
	@Test
	void oQueSeMexeCaiNoLugar() throws Exception {
		final List<double[]> mostrador = new ArrayList<>(), moldura = new ArrayList<>();
		double estrado = 0;
		for (JsonElement x : json("models/block/balanca/balanca.json").getAsJsonArray("elements")) {
			final double[] de = tres(x.getAsJsonObject().get("from")), ate = tres(x.getAsJsonObject().get("to"));
			final double[] meio = { (de[0] + ate[0]) / 2, (de[1] + ate[1]) / 2 };
			if (de[2] == ate[2])
				mostrador.add(meio);
			else if (ate[1] - de[1] == 9 && ate[2] - de[2] == 1)
				moldura.add(meio);
			if (de[0] >= 0)
				estrado = Math.max(estrado, ate[1]);
			assertTrue(Math.min(de[0], Math.min(de[1], de[2])) >= -16 && Math.max(ate[0], Math.max(ate[1], ate[2])) <= 32, "passa do que o Minecraft desenha");
		}
		assertEquals(1, mostrador.size());
		assertEquals(1, moldura.size());
		// no arquivo x cresce para a esquerda de quem olha de frente, a partir da beira do bloco
		assertArrayEquals(new double[] { 8 - BalancaRenderer.MOSTRADOR[0], BalancaRenderer.MOSTRADOR[1] }, mostrador.getFirst(), 1e-6);
		assertArrayEquals(new double[] { 8 - BalancaRenderer.QUADRINHO[0], BalancaRenderer.QUADRINHO[1] }, moldura.getFirst(), 1e-6);
		assertTrue(BalancaBlock.TAMPO * 16 - 1 >= estrado && (BalancaBlock.TAMPO - BalancaBlock.AFUNDA) * 16 - 1 >= estrado, "o tampo afunda sem entrar no estrado (" + estrado + ")");
	}

	/** Passa do ponto, volta e pára em cima do número, sem pulo no fim; e o mais pesado de todos não faz ninguém esperar mais de seis segundos. */
	@Test
	void oPonteiroBalancaEPara() {
		assertEquals(0, BalancaMemoria.anda(0));
		assertEquals(1, BalancaMemoria.anda(1));
		double maior = 0, antes = 0;
		for (int i = 0; i <= 1000; i++) {
			final double t = BalancaMemoria.anda(i / 1000.0);
			maior = Math.max(maior, t);
			assertTrue(Math.abs(t - antes) < 0.02, "pulou em " + i);
			antes = t;
		}
		assertTrue(maior > 1.08 && maior < 1.2, "passa um pouco do ponto: " + maior);
		assertTrue(BalancaMemoria.demora(31) >= 40 && BalancaMemoria.demora(31) < BalancaMemoria.demora(280) && BalancaMemoria.demora(2250) <= 120);
	}

	/** Todo lado e toda parte têm desenho: a parte do estrado leva o modelo inteiro. */
	@Test
	void cadaParteTemDesenho() throws Exception {
		final JsonObject v = json("blockstates/balanca.json").getAsJsonObject("variants");
		assertEquals(12, v.size());
		for (String lado : List.of("north", "south", "east", "west"))
			for (int parte = 0; parte < 3; parte++) {
				final String modelo = v.getAsJsonObject("facing=" + lado + ",parte=" + parte).get("model").getAsString();
				assertEquals("galetocraft:block/balanca/" + (parte == 0 ? "balanca" : "vazio"), modelo);
			}
	}
}
