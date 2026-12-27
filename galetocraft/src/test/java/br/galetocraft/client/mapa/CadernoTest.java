package br.galetocraft.client.mapa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** O chão guardado: sem abrir o jogo, com a linha do cliente imitada por uma fila que o teste esvazia. */
class CadernoTest {
	@TempDir
	Path pasta;

	private final BlockingQueue<Runnable> linha = new LinkedBlockingQueue<>();

	/** Espera o disco responder tudo o que falta: enquanto uma folha está vindo, guardar devolve falso. */
	private void guardar(Caderno c, int cx, int cz, int[] cores) throws InterruptedException {
		while (!c.guardar(cx, cz, cores)) {
			final Runnable r = linha.poll(10, TimeUnit.SECONDS);
			assertTrue(r != null, "o disco não respondeu");
			r.run();
		}
	}

	private int ler(Caderno c, int x, int z) throws InterruptedException {
		final Folha f = c.folha(x >> 8, z >> 8);
		while (f.lendo)
			linha.poll(10, TimeUnit.SECONDS).run();
		return c.cor(x, z);
	}

	/** Uma cor diferente em cada pedaço, como no jogo: sempre opaca. */
	private static int[] cores(int cx, int cz) {
		final int[] c = new int[256];
		for (int i = 0; i < 256; i++)
			c[i] = 0xFF000000 | (cx * 31 + cz * 17 + i & 0xFF) << 16 | (cx * 7 & 0xFF) << 8 | cz * 13 & 0xFF;
		return c;
	}

	private static void esperar(Path arquivo, boolean existe) throws InterruptedException {
		for (int i = 0; i < 500 && Files.isRegularFile(arquivo) != existe; i++)
			Thread.sleep(10);
		assertEquals(existe, Files.isRegularFile(arquivo), arquivo.toString());
	}

	/** De outra altura, uma coluna pode não ter chão para mostrar (o teto do Nether, o vazio do Fim): o que já se viu ali fica. */
	@Test
	void oQueNaoSeVeNaoApaga() throws Exception {
		final Caderno c = new Caderno(pasta, linha::add);
		guardar(c, 0, 0, cores(0, 0));
		final int[] furada = cores(1, 0);
		furada[18] = 0;
		guardar(c, 0, 0, furada);
		assertEquals(cores(0, 0)[18], ler(c, 2, 1), "a coluna sem chão guarda a cor de antes");
		assertEquals(cores(1, 0)[19], ler(c, 3, 1), "e a do lado muda");
		c.fechar();
	}

	/** O disco encheu, ou o antivírus segurou o arquivo: a folha continua por gravar, e vai quando der. */
	@Test
	void oQueNaoGravouVaiNaProxima() throws Exception {
		final Path casa = pasta.resolve("mundo");
		Files.writeString(casa, "no lugar da pasta há um arquivo: nada se grava aqui");
		final Caderno c = new Caderno(casa, linha::add);
		guardar(c, 0, 0, cores(0, 0));
		c.salvar();
		for (Runnable r = linha.poll(2, TimeUnit.SECONDS); r != null; r = linha.poll(200, TimeUnit.MILLISECONDS))
			r.run();
		Files.delete(casa); // agora há espaço
		c.salvar();
		esperar(casa.resolve("0_0.png"), true);
		c.fechar();
		assertEquals(cores(0, 0)[18], ler(new Caderno(casa, linha::add), 2, 1), "e volta do disco com a mesma cor");
	}

	/** Cortado no meio, vazio ou de outro tamanho: a folha começa em branco, e a próxima gravação conserta. */
	@Test
	void arquivoEstragadoNaoDerruba() throws Exception {
		final Caderno antes = new Caderno(pasta, linha::add);
		for (int i = 0; i < 4; i++)
			guardar(antes, i << 4, 0, cores(i, 0));
		antes.fechar();
		for (int i = 0; i < 4; i++)
			esperar(pasta.resolve(i + "_0.png"), true);
		Thread.sleep(300);
		final byte[] boa = Files.readAllBytes(pasta.resolve("0_0.png"));
		Files.write(pasta.resolve("0_0.png"), Arrays.copyOf(boa, boa.length / 2));
		Files.write(pasta.resolve("1_0.png"), new byte[0]);
		Files.write(pasta.resolve("2_0.png"), new byte[] { 1, 2, 3, 4, 5 });
		final Caderno depois = new Caderno(pasta, linha::add);
		for (int i = 0; i < 3; i++)
			assertEquals(0, ler(depois, i * 256 + 2, 1), "a folha " + i + " está em branco");
		assertEquals(cores(3, 0)[18], ler(depois, 3 * 256 + 2, 1), "e a boa continua boa");
		for (int i = 0; i < 3; i++)
			guardar(depois, i << 4, 0, cores(i, 0));
		depois.fechar();
		Thread.sleep(500);
		final Caderno fim = new Caderno(pasta, linha::add);
		for (int i = 0; i < 4; i++)
			assertEquals(cores(i, 0)[18], ler(fim, i * 256 + 2, 1), "a folha " + i + " voltou");
	}

	/** Uma viagem de 12 mil blocos: a memória tem teto, o que sai dela volta do disco igual, e nada disso pesa na linha do jogo. */
	@Test
	void viagemLonga() throws Exception {
		final Caderno c = new Caderno(pasta, linha::add);
		int pedacos = 0, naMemoria = 0;
		long pior = 0, soma = 0;
		for (int cx = 0; cx < 750; cx++) {
			for (int cz = -12; cz <= 12; cz++) {
				final int[] cores = cores(cx, cz);
				while (!c.guardar(cx, cz, cores))
					linha.poll(10, TimeUnit.SECONDS).run();
				pedacos++;
			}
			final long t = System.nanoTime();
			c.tique(false);
			if (cx % 60 == 59)
				c.salvar();
			final long durou = System.nanoTime() - t;
			soma += durou;
			pior = Math.max(pior, durou);
			naMemoria = Math.max(naMemoria, c.naMemoria());
		}
		assertTrue(naMemoria <= Caderno.JOGANDO, naMemoria + " folhas na memória");
		c.fechar();
		Thread.sleep(1500);
		final Caderno volta = new Caderno(pasta, linha::add);
		for (int cx = 0; cx < 750; cx += 7)
			for (int cz = -12; cz <= 12; cz += 5) {
				assertEquals(cores(cx, cz)[18], ler(volta, cx * 16 + 2, cz * 16 + 1), "o pedaço " + cx + " " + cz);
				volta.tique(false);
			}
		volta.fechar();
		long bytes = 0;
		int arquivos = 0;
		try (Stream<Path> l = Files.list(pasta)) {
			for (Path f : l.toList()) {
				bytes += Files.size(f);
				arquivos++;
				assertTrue(f.toString().endsWith(".png"), "sobrou " + f);
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		System.out.printf("[mapa] %d pedaços: até %d folhas na memória, %d arquivos com %d KB, manter e gravar %.3f ms por tique, pior %.2f ms%n", pedacos, naMemoria, arquivos,
				bytes / 1024, soma / 750e6, pior / 1e6);
	}
}
