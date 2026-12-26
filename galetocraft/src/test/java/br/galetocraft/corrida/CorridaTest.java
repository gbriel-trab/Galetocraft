package br.galetocraft.corrida;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.client.corrida.PorteiraRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** A corrida da porteira: passar por ela, contar o tempo, montar a pista, as marcas de cada espécie e o caminho que a sombra refaz. */
@ExtendWith(MinecraftLigado.class)
class CorridaTest {
	private static final UUID ANA = new UUID(1, 1), BIA = new UUID(2, 2);

	private static Porteira porteira(int n, int x, int z, int giro) {
		return new Porteira(n, new BlockPos(x, 64, z), giro, DyeColor.RED);
	}

	private static Pista pista(UUID dono) {
		return new Pista(UUID.randomUUID(), Level.OVERWORLD, dono, "Ana", null);
	}

	/** Um quadrado de 40 por 40 com uma porteira em cada canto, virada para a diagonal da curva. */
	private static Pista quadrada() {
		final Pista p = pista(ANA);
		p.por(porteira(1, 0, 0, 10));
		p.por(porteira(2, 40, 0, 14));
		p.por(porteira(3, 40, 40, 2));
		p.por(porteira(4, 0, 40, 6));
		return p;
	}

	/** O ponto a tantos blocos da largada, para quem vai em linha reta de uma porteira à outra. */
	private static Vec3 noCaminho(List<Porteira> fila, double longe) {
		for (int i = 0; ; i = (i + 1) % fila.size()) {
			final Vec3 a = fila.get(i).meio(), b = fila.get((i + 1) % fila.size()).meio();
			final double trecho = a.distanceTo(b);
			if (longe <= trecho)
				return a.lerp(b, longe / trecho);
			longe -= trecho;
		}
	}

	private static Volta volta(UUID quem, int tempo, int desenho) {
		return new Volta(quem, quem.equals(ANA) ? "Ana" : "Bia", "Pirococó", tempo, List.of(tempo / 2, tempo), desenho, new byte[] { 0, 0, 0, 0, 0, 0, 0, 0, 16, 0, 0, 0, 0, 64 });
	}

	// ---------------------------------------------------------------- passar por uma porteira

	@Test
	void soPassaQuemVaiPorBaixoDoArco() {
		final Porteira q = porteira(1, 0, 0, 0); // olha para o sul
		final Vec3 c = q.meio();
		assertEquals(0.5, q.cruza(c.add(0, 0, -1.5), c.add(0, 0, 1.5)), 1e-9, "no meio do passo");
		assertEquals(0.25, q.cruza(c.add(1, 0, 0.5), c.add(1, 0, -1.5)), 1e-9, "vale de lá para cá também");
		assertTrue(q.cruza(c.add(2.3, 0, -1), c.add(2.3, 0, 1)) > 0, "raspando no mastro");
		assertEquals(-1, q.cruza(c.add(2.5, 0, -1), c.add(2.5, 0, 1)), "por fora não passa");
		assertTrue(q.cruza(c.add(0, 5, -1), c.add(0, 5, 1)) > 0 && q.cruza(c.add(0, -3.5, -1), c.add(0, -3.5, 1)) > 0, "pulando, ou num chão mais baixo");
		assertTrue(q.cruza(c.add(0, 6, -1), c.add(0, 6, 1)) < 0 && q.cruza(c.add(0, -4.5, -1), c.add(0, -4.5, 1)) < 0, "por cima do arco ou por um túnel, não");
		assertEquals(-1, q.cruza(c.add(-2, 0, 1), c.add(2, 0, 1)), "ao lado dela");
		assertEquals(-1, q.cruza(c, c.add(0, 0, 1)), "quem sai de cima da linha não passou");
		assertEquals(1, q.cruza(c.add(0, 0, -1), c), "quem pára em cima dela, sim");
		assertEquals(-1, q.cruza(c, c), "parado");
		// a linha torta: o que vale é onde o passo corta a linha, não onde ele termina
		assertTrue(q.cruza(c.add(2, 0, -0.1), c.add(3, 0, 1.9)) > 0);
		assertEquals(-1, q.cruza(c.add(2, 0, -1.9), c.add(3, 0, 0.1)));
	}

	/** Em todos os dezesseis rumos passa quem vai para onde o arco olha, e não passa quem vai rente aos mastros. */
	@Test
	void valeEmTodosOsRumos() {
		for (int giro = 0; giro < Porteira.RUMOS; giro++) {
			final Porteira q = porteira(3, -20, 7, giro);
			final Vec3 frente = Vec3.directionFromRotation(0, q.graus()), lado = Vec3.directionFromRotation(0, q.graus() + 90), c = q.meio();
			for (double fora : new double[] { -2.3, 0, 2.3 })
				assertEquals(0.5, q.cruza(c.add(lado.scale(fora)).subtract(frente.scale(0.2)), c.add(lado.scale(fora)).add(frente.scale(0.2))), 0.002, "giro " + giro + " a " + fora);
			assertEquals(-1, q.cruza(c.add(lado.scale(2.6)).subtract(frente), c.add(lado.scale(2.6)).add(frente)), "giro " + giro);
			assertEquals(-1, q.cruza(c.add(frente).subtract(lado.scale(3)), c.add(frente).add(lado.scale(3))), "giro " + giro);
		}
	}

	// ---------------------------------------------------------------- o relógio

	/** O tempo é o do caminho, em qualquer velocidade, mesmo quando a linha fica no meio de um passo. */
	@Test
	void oTempoSaiDosPassos() {
		final List<Porteira> fila = quadrada().porteiras();
		for (double v : new double[] { 0.325, 0.37, 0.44, 0.5, 0.575 }) {
			final Cronometro c = new Cronometro(fila, fila.getFirst().meio(), 0);
			int passo = 0;
			while (!c.acabou()) {
				c.passo(noCaminho(fila, ++passo * v), 0);
				assertTrue(passo < 1000, "a volta não acaba");
			}
			assertEquals(4, c.passagens().size());
			for (int i = 0; i < 4; i++)
				assertEquals(40 * (i + 1) / v * Volta.DO_PASSO, c.passagens().get(i), 1, "a " + v + ", porteira " + (i + 2));
			assertEquals(c.passagens().getLast(), c.tempo());
		}
	}

	@Test
	void aOrdemVale() {
		final List<Porteira> fila = quadrada().porteiras();
		final Cronometro c = new Cronometro(fila, fila.getFirst().meio(), 0);
		assertEquals(2, c.daVez().numero());
		// da 1 para a 4 e para a 3, ao contrário: nenhuma conta
		for (double la = 0; la < 80; la += 0.5)
			assertFalse(c.passo(noCaminho(List.of(fila.get(0), fila.get(3), fila.get(2), fila.get(1)), la), 0), "a " + la);
		assertEquals(2, c.daVez().numero());
		assertTrue(c.desdeAUltima() > 150);
		// e da 3 para a 2: agora sim
		boolean passou = false;
		for (double la = 80; la <= 121 && !passou; la += 0.5)
			passou = c.passo(noCaminho(List.of(fila.get(0), fila.get(3), fila.get(2), fila.get(1)), la), 0);
		assertTrue(passou);
		assertEquals(3, c.daVez().numero());
		assertEquals(0, c.desdeAUltima());
		assertFalse(c.acabou());
	}

	/** A ficha promete: uma volta de 300 blocos leva de 26 a 46 segundos, conforme o galeto. */
	@Test
	void trezentosBlocos() {
		double menor = 1000, maior = 0;
		for (Especie e : DadosGaletocraft.get().especies())
			if (ColoFichas.sela(e.id()) != null) {
				final double segundos = 300 / ColoFichas.velocidade(e.id());
				menor = Math.min(menor, segundos);
				maior = Math.max(maior, segundos);
			}
		assertTrue(menor >= 25.5 && maior <= 46.5 && maior - menor > 10, menor + " a " + maior);
	}

	// ---------------------------------------------------------------- o caminho da sombra

	@Test
	void aSombraRefazOCaminho() {
		final Vec3 meio = new Vec3(30, 0, 0);
		final Rastro.Caneta caneta = new Rastro.Caneta(Vec3.ZERO, 180);
		final List<Vec3> caminho = new ArrayList<>(List.of(Vec3.ZERO));
		final List<Float> giros = new ArrayList<>(List.of(180f));
		for (int i = 1; i <= 800; i++) {
			// em roda, a 9 blocos por segundo, com um pulo a cada dois segundos
			final double a = i * 0.45 / 30, pulo = i % 40 < 12 ? 1.25 * (1 - Mth.square((i % 40 - 6) / 6.0)) : 0;
			final Vec3 aqui = meio.add(-30 * Math.cos(a), pulo + i * 0.01, -30 * Math.sin(a));
			final float giro = Mth.wrapDegrees((float) (180 + a * Mth.RAD_TO_DEG));
			caneta.passo(aqui, giro);
			caminho.add(aqui);
			giros.add(giro);
		}
		final Rastro r = new Rastro(caneta.fechar());
		assertEquals(201, r.quantos());
		assertEquals(800, r.fim());
		for (int i = 0; i <= 800; i++) {
			final Vec3 la = r.longe(i);
			assertEquals(0, la.subtract(caminho.get(i)).horizontalDistance(), i < 4 || i > 796 ? 0.2 : 0.06, "no passo " + i); // na largada ela sai do lugar devagar, como quem corre
			assertEquals(caminho.get(i).y, la.y, 0.35, "a altura no passo " + i);
			assertEquals(0, Mth.degreesDifference(giros.get(i), r.giro(i)), 3, "o giro no passo " + i);
		}
		assertEquals(r.longe(800), r.longe(5000), "depois do fim ela pára");
		// de um passo para o outro ela não dá pulo
		for (double p = 0; p < 800; p += 0.25)
			assertTrue(r.longe(p).distanceTo(r.longe(p + 0.25)) < 0.3, "pulou no passo " + p);
	}

	@Test
	void oRastroTemLimite() {
		final Rastro.Caneta c = new Rastro.Caneta(new Vec3(5000, 300, -5000), 0);
		for (int i = 0; i < 5000; i++)
			c.passo(new Vec3(i, 0, -i), i);
		final byte[] folha = c.fechar();
		assertTrue(folha.length <= Rastro.MAIOR, folha.length + " bytes");
		assertEquals(Rastro.LIMITE, new Rastro(folha).fim(), "noventa segundos");
		assertEquals(new Vec3(2047.9375, 300, -2048), new Rastro(folha).longe(0), "longe demais não dá a volta no número");
		assertEquals(0, new Rastro(new byte[0]).quantos());
		assertEquals(Vec3.ZERO, new Rastro(new byte[0]).longe(3), "um rastro vazio não quebra nada");
		assertEquals(0, new Rastro(new byte[0]).fim());
	}

	// ---------------------------------------------------------------- montar a pista

	@Test
	void osNumerosSeguemAOrdem() {
		final Pista p = pista(ANA);
		assertEquals(1, p.proximoNumero());
		assertEquals(new Pista.Conferida(Pista.Estado.POUCAS, 4, 0, 0), p.conferir());
		p.por(porteira(1, 0, 0, 0));
		p.por(porteira(2, 30, 0, 0));
		p.por(porteira(3, 30, 30, 0));
		assertEquals(new Pista.Conferida(Pista.Estado.POUCAS, 1, 0, 0), p.conferir());
		assertEquals(4, p.proximoNumero());
		p.por(porteira(4, 0, 30, 0));
		assertTrue(p.conferir().pronta());
		assertEquals(120, Pista.comprimento(p.porteiras()));
		// tirou a 2: é ela a próxima que se põe
		assertFalse(p.tirar(new BlockPos(30, 64, 0)));
		assertEquals(new Pista.Conferida(Pista.Estado.BURACO, 2, 0, 0), p.conferir());
		assertEquals(2, p.proximoNumero());
		assertNull(p.em(new BlockPos(30, 64, 0)));
		// ou a fila anda
		p.fecharFila();
		assertEquals(List.of(1, 2, 3), p.porteiras().stream().map(Porteira::numero).toList());
		assertEquals(List.of(new BlockPos(0, 64, 0), new BlockPos(30, 64, 30), new BlockPos(0, 64, 30)), p.porteiras().stream().map(Porteira::onde).toList());
		assertEquals(Pista.Estado.POUCAS, p.conferir().estado());
		for (Porteira q : p.porteiras().subList(1, 3))
			assertFalse(p.tirar(q.onde()));
		assertTrue(p.tirar(new BlockPos(0, 64, 0)), "sem nenhuma, a pista acaba");
	}

	@Test
	void nemPertoNemLonge() {
		final Pista p = pista(ANA);
		assertNull(p.impede(new BlockPos(0, 64, 0)), "a primeira vai em qualquer lugar");
		p.por(porteira(1, 0, 0, 0));
		assertEquals(1, p.impede(new BlockPos(7, 64, 0)).numero(), "colada");
		assertNull(p.impede(new BlockPos(8, 64, 0)));
		assertNull(p.impede(new BlockPos(64, 64, 0)));
		assertEquals(1, p.impede(new BlockPos(65, 64, 0)).numero(), "longe demais da anterior");
		p.por(porteira(2, 60, 0, 0));
		assertNull(p.impede(new BlockPos(120, 64, 0)), "da 3 em diante, longe da 1 pode");
		p.por(porteira(3, 120, 0, 0));
		p.por(porteira(4, 180, 0, 0));
		assertEquals(new Pista.Conferida(Pista.Estado.LONGE, 4, 1, 180), p.conferir(), "mas a volta à largada também tem limite");
		// num buraco valem os dois lados
		p.tirar(new BlockPos(60, 64, 0));
		assertNull(p.impede(new BlockPos(62, 64, 5)));
		assertEquals(3, p.impede(new BlockPos(30, 64, 0)).numero());
		p.por(porteira(2, 60, 0, 0));
		for (int n = 5; n <= Pista.MAXIMO; n++) {
			assertFalse(p.cheia());
			p.por(porteira(n, 180 - (n - 4) * 20, 20, 0));
		}
		assertTrue(p.cheia());
		assertTrue(p.conferir().pronta(), "" + p.conferir());
	}

	@Test
	void aPorteiraNovaEntraNaPistaMaisPerto() {
		final Pistas livro = new Pistas();
		final Pista perto = livro.nova(pista(ANA)), longe = livro.nova(pista(ANA)), dela = livro.nova(pista(BIA));
		perto.por(porteira(1, 0, 0, 0));
		longe.por(porteira(1, 100, 0, 0));
		dela.por(porteira(1, 40, 0, 0));
		assertSame(perto, livro.daVez(ANA, Level.OVERWORLD, new BlockPos(30, 64, 0)));
		assertSame(longe, livro.daVez(ANA, Level.OVERWORLD, new BlockPos(60, 64, 0)));
		assertSame(dela, livro.daVez(BIA, Level.OVERWORLD, new BlockPos(30, 64, 0)));
		assertNull(livro.daVez(ANA, Level.OVERWORLD, new BlockPos(0, 64, 65)), "longe de todas, começa outra");
		assertNull(livro.daVez(ANA, Level.NETHER, new BlockPos(30, 64, 0)));
		assertSame(dela, livro.daPorteira(Level.OVERWORLD, new BlockPos(40, 64, 0)));
		assertNull(livro.daPorteira(Level.OVERWORLD, new BlockPos(40, 65, 0)));
		livro.tirar(dela);
		assertNull(livro.daPorteira(Level.OVERWORLD, new BlockPos(40, 64, 0)));
	}

	/** A seta da chapa aponta a porteira seguinte, e a da última, a largada. */
	@Test
	void aSetaApontaASeguinte() {
		final List<Porteira> fila = quadrada().porteiras();
		for (int i = 0; i < 4; i++) {
			final Vec3 la = fila.get((i + 1) % 4).meio().subtract(fila.get(i).meio()).normalize(), seta = Vec3.directionFromRotation(0, Corrida.rumo(fila.get(i), fila));
			assertEquals(0, la.distanceTo(seta), 1e-3, "da " + (i + 1));
		}
		final Porteira so = porteira(1, 0, 0, 5);
		assertEquals(so.graus(), Corrida.rumo(so, List.of(so)), "sozinha, ela aponta para a frente");
	}

	// ---------------------------------------------------------------- as marcas

	@Test
	void ficamAsCincoMelhoresDeCadaEspecie() {
		final Pista p = quadrada();
		final int d = p.desenho();
		assertEquals(1, p.correu("pirococo", volta(ANA, 3000, d)));
		assertEquals(2, p.correu("pirococo", volta(BIA, 3200, d)));
		assertEquals(0, p.correu("pirococo", volta(ANA, 3100, d)), "pior que a dela mesma");
		assertEquals(3000, p.marca("pirococo", ANA).tempo());
		assertEquals(0, p.correu("pirococo", volta(BIA, 3200, d)), "igual à dela mesma também não muda");
		assertEquals(2, p.correu("pirococo", volta(BIA, 3000, d)), "quem empata não passa na frente");
		assertEquals(1, p.correu("pirococo", volta(BIA, 2999, d)));
		assertEquals(List.of(2999, 3000), p.marcas("pirococo").stream().map(Volta::tempo).toList(), "uma marca por pessoa");
		assertEquals(1, p.correu("cabacoco", volta(ANA, 5000, d)), "cada espécie tem as suas");
		assertEquals(List.of("cabacoco", "pirococo"), p.especies());
		for (int i = 0; i < 3; i++)
			assertEquals(3 + i, p.correu("pirococo", volta(new UUID(7, i), 4000 + i, d)));
		assertEquals(0, p.correu("pirococo", volta(new UUID(7, 9), 4500, d)), "a sexta não entra");
		assertEquals(Pista.MELHORES, p.marcas("pirococo").size());
		assertEquals(5, p.correu("pirococo", volta(new UUID(7, 9), 4001, d)), "e quando entra, a mais lenta sai");
		assertNull(p.marca("pirococo", new UUID(7, 2)));
		assertNull(p.marca("cocorak", ANA));
	}

	/** Mudou a pista, as marcas de antes não valem; voltou ao que era, elas voltam; correram no desenho novo, somem de vez. */
	@Test
	void aMarcaEDoDesenho() {
		final Pista p = quadrada();
		final int d = p.desenho();
		p.correu("pirococo", volta(ANA, 3000, d));
		p.correu("cabacoco", volta(ANA, 5000, d));
		p.por(new Porteira(2, new BlockPos(40, 64, 0), 14, DyeColor.BLUE));
		assertEquals(d, p.desenho(), "a cor não muda a pista");
		p.tirar(new BlockPos(40, 64, 0));
		p.por(porteira(2, 41, 0, 14));
		assertNotEquals(d, p.desenho());
		assertTrue(p.marcas("pirococo").isEmpty() && p.especies().isEmpty() && p.marca("pirococo", ANA) == null);
		p.por(porteira(2, 40, 0, 14));
		assertEquals(1, p.marcas("pirococo").size(), "voltou ao lugar");
		p.por(porteira(2, 40, 0, 13));
		assertTrue(p.marcas("pirococo").isEmpty(), "o giro também conta");
		assertEquals(1, p.correu("pirococo", volta(BIA, 4000, p.desenho())));
		p.por(porteira(2, 40, 0, 14));
		assertTrue(p.marcas("pirococo").isEmpty() && p.marcas("cabacoco").isEmpty(), "as de antes sumiram de vez");
	}

	/** Quem joga só também tem a sombra de outra pessoa para vencer: ela vem de manhã, e corre pelo mesmo caminho. */
	@Test
	void umVizinhoCorreNaPista() {
		final Pista p = quadrada();
		assertNull(p.vizinho("pirococo", 8, "Abiba", "Pirococó"), "sem marca do dono ninguém vem");
		p.correu("pirococo", volta(BIA, 2500, p.desenho()));
		assertNull(p.vizinho("pirococo", 8, "Abiba", "Pirococó"), "nem se só outra pessoa correu");
		// a volta do dono: 160 blocos a 8 por segundo são vinte segundos; ele fez vinte e quatro
		final Pista q = quadrada();
		final Rastro.Caneta c = new Rastro.Caneta(Vec3.ZERO, 0);
		for (int i = 1; i <= 480; i++)
			c.passo(noCaminho(q.porteiras(), i / 3.0).subtract(q.porteiras().getFirst().meio()), i);
		q.correu("pirococo", new Volta(ANA, "Ana", "Brasa", 2400, List.of(600, 1200, 1800, 2400), q.desenho(), c.fechar()));
		final Volta um = q.vizinho("pirococo", 8, "Abiba", "Pirococó");
		assertEquals(2325, um.tempo(), "três por cento mais depressa, em passos inteiros");
		assertEquals(List.of(581, 1163, 1744, 2325), um.passagens());
		final Rastro dela = new Rastro(q.marca("pirococo", ANA).rastro()), dele = new Rastro(um.rastro());
		assertTrue(Math.abs(dele.fim() - 465) <= 4, "o rastro acaba com a volta: " + dele.fim());
		for (int i = 4; i < 460; i += 7)
			assertEquals(0, dele.longe(i).distanceTo(dela.longe(i / 0.96875)), 0.25, "o mesmo caminho, no passo " + i);
		assertEquals(1, q.correu("pirococo", um), "e ele passa na frente");
		assertNull(q.vizinho("pirococo", 8, "Kofi", "Pirococó"), "enquanto há quem vencer, não vem mais ninguém");
		// o dono vence, e vem outro; no terceiro acabou a graça
		q.correu("pirococo", volta(ANA, 2200, q.desenho()));
		assertNull(q.vizinho("pirococo", 8, "Abiba", "Pirococó"), "o mesmo não vem duas vezes");
		assertEquals(2130, q.vizinho("pirococo", 8, "Kofi", "Pirococó").tempo());
		q.correu("pirococo", q.vizinho("pirococo", 8, "Kofi", "Pirococó"));
		q.correu("pirococo", volta(ANA, 2040, q.desenho()));
		assertNull(q.vizinho("pirococo", 8, "Noor", "Pirococó"), "quase em linha reta não dá para baixar mais");
		assertEquals(3, q.marcas("pirococo").size());
		// o primeiro vem até quando não dá para ser mais rápido: mais devagar, mas há de quem ganhar
		q.correu("cabacoco", volta(ANA, 2050, q.desenho()));
		assertEquals(2500, q.vizinho("cabacoco", 6.53, "Noor", "Cabacocó").tempo(), 5);
		// com três na lista, chega
		final Pista r = quadrada();
		int t = 9000;
		for (String nome : List.of("Abiba", "Kofi", "Noor")) {
			r.correu("pirococo", volta(ANA, t, r.desenho()));
			r.correu("pirococo", r.vizinho("pirococo", 8, nome, "Pirococó"));
			t -= 1000;
		}
		r.correu("pirococo", volta(ANA, t, r.desenho()));
		assertNull(r.vizinho("pirococo", 8, "Tupaq", "Pirococó"));
		// a pista de uma vila não é de ninguém
		final Pista vila = new Pista(new UUID(5, 5), Level.OVERWORLD, null, "", BlockPos.ZERO);
		quadrada().porteiras().forEach(vila::por);
		vila.correu("pirococo", volta(ANA, 2400, vila.desenho()));
		assertNull(vila.vizinho("pirococo", 8, "Abiba", "Pirococó"));
	}

	@Test
	void osVizinhosVemUmaVezPorDia() {
		final Pistas livro = new Pistas();
		assertFalse(livro.outroDia(7), "no dia em que o livro começa ninguém vem");
		assertFalse(livro.outroDia(7));
		assertTrue(livro.outroDia(8));
		assertFalse(livro.outroDia(8));
		final Pistas lido = Pistas.CODEC.parse(NbtOps.INSTANCE, Pistas.CODEC.encodeStart(NbtOps.INSTANCE, livro).getOrThrow()).getOrThrow();
		assertFalse(lido.outroDia(8), "fechar e abrir o mundo não é outro dia");
		assertTrue(lido.outroDia(9));
	}

	// ---------------------------------------------------------------- gravar e mandar

	@Test
	void oLivroSeGrava() {
		final Pistas livro = new Pistas();
		final Pista p = livro.nova(quadrada());
		p.por(new Porteira(3, new BlockPos(40, 70, 40), 2, DyeColor.LIGHT_BLUE));
		p.correu("pirococo", volta(ANA, 3000, p.desenho()));
		p.correu("pirococo", volta(BIA, 3100, p.desenho()));
		p.correu("cabacoco", volta(BIA, 5100, p.desenho()));
		final Pista daVila = livro.nova(new Pista(new UUID(5, 5), Level.OVERWORLD, null, "", new BlockPos(300, 70, 300)));
		daVila.por(porteira(1, 300, 330, 4));
		assertTrue(livro.isDirty());
		final Pistas lido = Pistas.CODEC.parse(NbtOps.INSTANCE, Pistas.CODEC.encodeStart(NbtOps.INSTANCE, livro).getOrThrow()).getOrThrow();
		assertEquals(2, lido.todas().size());
		final Pista q = lido.pista(p.id);
		assertEquals(p.porteiras(), q.porteiras());
		assertEquals(p.desenho(), q.desenho(), "o mesmo desenho em outro dia: as marcas continuam valendo");
		assertTrue(q.de(ANA) && !q.de(BIA) && q.nome().equals("Ana"));
		assertEquals(p.especies(), q.especies());
		final Volta a = p.marca("pirococo", ANA), b = q.marca("pirococo", ANA);
		assertArrayEquals(a.rastro(), b.rastro());
		assertEquals(List.of(a.nome(), a.galeto(), a.tempo(), a.passagens(), a.desenho()), List.of(b.nome(), b.galeto(), b.tempo(), b.passagens(), b.desenho()));
		final Pista v = lido.pista(daVila.id);
		assertNull(v.dono);
		assertEquals(new BlockPos(300, 70, 300), v.praca);
		// e a lista lida continua podendo crescer
		assertEquals(1, q.correu("pirococo", volta(new UUID(3, 3), 2000, q.desenho())));
	}

	private static <T> T viaja(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T pacote) {
		final RegistryFriendlyByteBuf fio = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY), outro = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(fio, pacote);
		final byte[] foi = ByteBufUtil.getBytes(fio);
		final T veio = codec.decode(fio);
		assertEquals(0, fio.readableBytes(), "sobrou no fio: " + pacote);
		codec.encode(outro, veio);
		assertArrayEquals(foi, ByteBufUtil.getBytes(outro), "" + pacote);
		return veio;
	}

	@Test
	void osPacotesChegamInteiros() {
		final List<Porteira> fila = quadrada().porteiras();
		final Corrida.Acabou deu = new Corrida.Acabou(ANA, 3142, 3200, 3150, 1);
		final Corrida.Abrir abrir = new Corrida.Abrir(new UUID(4, 4), Component.literal("Pista de Ana"), true, 3, fila, Pista.Estado.LONGE, 4, 1, 80,
				List.of(new Corrida.Placar("pirococo", List.of(new Corrida.Marca(ANA, "Ana", "Pirococó", 3142)))), Optional.of(deu));
		assertEquals(abrir, viaja(Corrida.Abrir.CODEC, abrir));
		assertEquals(deu, viaja(Corrida.Acabou.CODEC, deu));
		assertTrue(deu.venceuASombra() && !new Corrida.Acabou(ANA, 3142, 0, 0, 1).venceuASombra() && !new Corrida.Acabou(ANA, 3142, 0, 3142, 1).venceuASombra(), "empatar não é vencer");
		final byte[] maior = new byte[Rastro.MAIOR];
		maior[7] = 5;
		final Corrida.Largada l = viaja(Corrida.Largada.CODEC, new Corrida.Largada(fila, Optional.of(new Corrida.Sombra("Bia", false, "pirococo", 3150, List.of(900, 3150), maior))));
		assertArrayEquals(maior, l.sombra().orElseThrow().rastro());
		assertTrue(viaja(Corrida.Largada.CODEC, new Corrida.Largada(fila, Optional.empty())).sombra().isEmpty());
		viaja(Corrida.Passou.CODEC, new Corrida.Passou(3, 1200));
		viaja(Corrida.Parou.CODEC, new Corrida.Parou(Component.literal("Você desceu")));
		viaja(Corrida.Correr.CODEC, new Corrida.Correr(ANA, BIA, Optional.of(ANA)));
		viaja(Corrida.Correr.CODEC, new Corrida.Correr(ANA, BIA, Optional.empty()));
		viaja(Corrida.Fila.CODEC, new Corrida.Fila(ANA));
		viaja(Corrida.Valendo.CODEC, new Corrida.Valendo());
	}

	private static List<Object> partes(MutableComponent c) {
		return List.of(((TranslatableContents) c.getContents()).getArgs());
	}

	@Test
	void oTempoSeLeEmCentesimos() {
		assertEquals(List.of(0, "31", "42"), partes(Volta.texto(3142)));
		assertEquals(List.of(1, "05", "07"), partes(Volta.texto(6507)));
		assertEquals(List.of(0, "00", "00"), partes(Volta.texto(0)));
		assertEquals(List.of(0, "42"), partes(Volta.diferenca(42)));
		assertEquals(List.of(12, "05"), partes(Volta.diferenca(-1205)));
		assertTrue(((TranslatableContents) Volta.diferenca(-1).getContents()).getKey().endsWith("menos") && ((TranslatableContents) Volta.diferenca(1).getContents()).getKey().endsWith("mais"));
	}

	// ---------------------------------------------------------------- a arte

	/** O arco é um modelo (ferramentas/gerar_porteira.py), e o número, a estaca e a linha de chegada são contas daqui: têm de combinar. */
	@Test
	void oDesenhoCombinaComAsContas() throws Exception {
		final Map<String, List<double[]>> caixas = new HashMap<>();
		try (Reader r = Files.newBufferedReader(Path.of("src/main/resources/assets/galetocraft/gente/corrida/porteira.geo.json"))) {
			final JsonObject geo = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
			for (JsonElement b : geo.getAsJsonArray("bones"))
				for (JsonElement c : b.getAsJsonObject().getAsJsonArray("cubes")) {
					final double[] v = new double[6];
					for (int i = 0; i < 3; i++) {
						v[i] = c.getAsJsonObject().getAsJsonArray("origin").get(i).getAsDouble();
						v[i + 3] = c.getAsJsonObject().getAsJsonArray("size").get(i).getAsDouble();
					}
					caixas.computeIfAbsent(b.getAsJsonObject().get("name").getAsString(), n -> new ArrayList<>()).add(v);
				}
		}
		for (double[] m : caixas.get("mastros"))
			assertEquals(PorteiraRenderer.MASTRO, Math.abs(m[0] + m[3] / 2), "o meio do mastro");
		assertEquals((PorteiraRenderer.MASTRO + 2) / 16.0, Porteira.VAO - 0.15, 1e-9, "quem raspa na beira de fora do mastro ainda passa, e um palmo além, não");
		for (double[] m : caixas.get("medalha"))
			assertEquals(PorteiraRenderer.MEDALHA, m[1] + m[4] / 2, "o meio da medalha");
		for (double[] f : caixas.get("largada"))
			assertEquals(PorteiraRenderer.FAIXA, f[4], "a faixa");
		final double[] estaca = caixas.get("estaca").getFirst();
		assertTrue(caixas.get("estaca").size() == 1 && estaca[1] == -16 && estaca[4] == 16 && estaca[0] == -2, "a estaca desce um bloco");
		// quem vai montado no mais alto passa por baixo do pano
		double pano = 1000, cabeca = 0;
		for (int i = 0; i < 4; i++)
			pano = Math.min(pano, caixas.get("tinta_pano" + i).getFirst()[1] / 16);
		for (Especie e : DadosGaletocraft.get().especies())
			if (ColoFichas.sela(e.id()) != null)
				cabeca = Math.max(cabeca, ColoFichas.sela(e.id()).alto() + 1.25);
		assertTrue(cabeca < pano, "a cabeça vai a " + cabeca + ", e o pano desce até " + pano);
	}
}
