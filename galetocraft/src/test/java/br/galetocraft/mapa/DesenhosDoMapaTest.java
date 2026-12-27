package br.galetocraft.mapa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import org.junit.jupiter.api.Test;

/** O que o mapa desenha existe: a figurinha de cada galeto em todos os tamanhos e o desenho de cada tipo de lugar. */
class DesenhosDoMapaTest {
	private static final Path TEXTURAS = Path.of("src/main/resources/assets/galetocraft/textures/gui");
	private static final int COLUNAS = 8, DE_GALETOS = 5, LINHAS = 2 * DE_GALETOS + 3, SINAIS = 11;

	@Test
	void cadaGaletoTemFigurinhaEVultoSoDele() throws IOException {
		final int especies = DadosGaletocraft.get().totalEspecies();
		final List<Path> folhas;
		try (Stream<Path> l = Files.list(TEXTURAS.resolve("mapa"))) {
			folhas = l.filter(p -> p.getFileName().toString().matches("galetos_\\d+\\.png")).toList();
		}
		assertTrue(folhas.size() >= 9, "folhas: " + folhas);
		for (Path p : folhas) {
			final BufferedImage folha = ImageIO.read(p.toFile());
			final int lado = folha.getWidth() / COLUNAS, medalhao = Integer.parseInt(p.getFileName().toString().replaceAll("\\D", ""));
			assertEquals(LINHAS * lado, folha.getHeight(), p.toString());
			final Set<Integer> desenhos = new HashSet<>();
			// as figurinhas ficam nas cinco primeiras linhas, e os vultos nas cinco seguintes
			assertTrue(especies <= COLUNAS * DE_GALETOS, "não cabem na folha: a figura de um seria o vulto de outro");
			for (int i = 0; i < 2 * especies; i++) {
				final int linha = i % especies / COLUNAS + i / especies * DE_GALETOS;
				final int[] c = folha.getRGB(i % especies % COLUNAS * lado, linha * lado, lado, lado, null, 0, lado);
				assertTrue(Arrays.stream(c).filter(cor -> cor >>> 24 > 200).count() > medalhao * medalhao / 2, p + ": desenho " + i + " vazio");
				assertTrue(desenhos.add(Arrays.hashCode(c)), p + ": desenho " + i + " repetido");
			}
			// e as duas últimas, os sinais: mais acima, mais abaixo e quantos são
			for (int i = 0; i < SINAIS; i++) {
				final int[] c = folha.getRGB(i % COLUNAS * lado, (LINHAS - 2 + i / COLUNAS) * lado, lado, lado, null, 0, lado);
				assertTrue(Arrays.stream(c).anyMatch(cor -> cor >>> 24 > 200) && desenhos.add(Arrays.hashCode(c)), p + ": sinal " + i + " vazio ou repetido");
			}
		}
	}

	/** A Revoada é de Caipiras, e o mapa a mostra com a figura de quem veio. */
	@Test
	void cadaCaipiraTemAFigurinhaDaRevoada() {
		for (Especie e : DadosGaletocraft.get().especies())
			assertEquals(e.raridade().equals("Comum"), Files.exists(TEXTURAS.resolve("sprites/mapa/lugar_revoada_" + e.id() + ".png")), e.id());
	}

	/** Quem criar um tipo de lugar novo tem de pôr o desenho dele e escolher o filtro. */
	@Test
	void cadaTipoDeLugarTemDesenhoEFiltro() throws IOException {
		final Set<String> tipos = new TreeSet<>(Set.of("vila", "comerciante", "mascate"));
		try (Stream<Path> l = Files.walk(Path.of("src/main/java"))) {
			for (Path p : l.filter(f -> f.toString().endsWith(".java")).toList()) {
				final Matcher m = Pattern.compile("new Lugar\\(\\s*\"([a-z_]+)\"").matcher(Files.readString(p));
				while (m.find())
					tipos.add(m.group(1));
			}
		}
		assertTrue(tipos.containsAll(Set.of("mestre", "cadeira", "galista", "rival", "reduto", "poleiro", "queda")), "achou só " + tipos);
		final String filtros = Files.readString(Path.of("src/client/java/br/galetocraft/client/mapa/Filtro.java"));
		for (String t : tipos) {
			assertTrue(Files.exists(TEXTURAS.resolve("sprites/mapa/lugar_" + t + ".png")), "sem desenho: " + t);
			assertTrue(filtros.contains('"' + t + '"'), "sem filtro: " + t);
		}
		for (int i = 0; i < Notas.DESENHOS; i++)
			assertTrue(Files.exists(TEXTURAS.resolve("sprites/mapa/nota_" + i + ".png")), "sem desenho: nota " + i);
	}

	@Test
	void osNumerosCabemNoJogo() {
		final DadosMapa d = DadosMapa.get();
		assertTrue(d.alcance() > 0 && d.alcance() <= 128, "o jogo só conta os galetos até 128 blocos");
		assertTrue(d.chegou() < d.mestreVisto() && d.chegou() < d.galistaVisto(), "chega-se ao lugar depois de vê-lo");
		assertEquals(50, d.notas());
	}
}
